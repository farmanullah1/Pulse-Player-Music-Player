package com.pulse.player.data.scan

import android.app.RecoverableSecurityException
import android.content.Context
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import java.io.File

data class StorageDeleteTarget(
    val trackId: String,
    val uri: String,
    val dataPath: String,
    val sourceType: String
)

sealed interface StorageDeletePlan {
    data class Ready(
        val deletedIds: List<String>,
        val failedIds: List<String>
    ) : StorageDeletePlan

    data class NeedsSystemConsent(
        val intentSender: IntentSender,
        val pendingIds: List<String>,
        val alreadyDeletedIds: List<String>
    ) : StorageDeletePlan
}

object StorageDeleteHelper {
    fun deleteOrPrepare(ctx: Context, targets: List<StorageDeleteTarget>): StorageDeletePlan {
        if (targets.isEmpty()) return StorageDeletePlan.Ready(emptyList(), emptyList())

        val deletedIds = mutableListOf<String>()
        val failedIds = mutableListOf<String>()
        val mediaStorePending = mutableListOf<StorageDeleteTarget>()

        for (target in targets) {
            when {
                target.sourceType.equals("COPIED", ignoreCase = true) -> {
                    val ok = deleteLocalFile(target.dataPath, target.uri)
                    if (ok) deletedIds += target.trackId else failedIds += target.trackId
                }

                target.sourceType.equals("SAF", ignoreCase = true) -> {
                    val ok = runCatching {
                        DocumentsContract.deleteDocument(ctx.contentResolver, Uri.parse(target.uri))
                    }.getOrDefault(false)
                    if (ok) deletedIds += target.trackId else failedIds += target.trackId
                }

                target.uri.startsWith("content://") -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        mediaStorePending += target
                    } else {
                        try {
                            val rows = ctx.contentResolver.delete(Uri.parse(target.uri), null, null)
                            if (rows > 0) {
                                deletedIds += target.trackId
                            } else {
                                val fileDeleted = target.dataPath.takeIf { it.isNotBlank() }?.let { File(it).delete() } == true
                                if (fileDeleted) deletedIds += target.trackId else failedIds += target.trackId
                            }
                        } catch (sec: SecurityException) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && sec is RecoverableSecurityException) {
                                return StorageDeletePlan.NeedsSystemConsent(
                                    intentSender = sec.userAction.actionIntent.intentSender,
                                    pendingIds = listOf(target.trackId),
                                    alreadyDeletedIds = deletedIds.toList()
                                )
                            }
                            failedIds += target.trackId
                        } catch (_: Exception) {
                            failedIds += target.trackId
                        }
                    }
                }

                target.uri.startsWith("file:") || target.dataPath.isNotBlank() -> {
                    val ok = deleteLocalFile(target.dataPath, target.uri)
                    if (ok) deletedIds += target.trackId else failedIds += target.trackId
                }

                else -> deletedIds += target.trackId
            }
        }

        if (mediaStorePending.isNotEmpty() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val validPairs = mediaStorePending.mapNotNull { target ->
                runCatching { Uri.parse(target.uri) }.getOrNull()
                    ?.takeIf { it.scheme == "content" }
                    ?.let { target to it }
            }
            val invalidIds = mediaStorePending.map { it.trackId }.toSet() - validPairs.map { it.first.trackId }.toSet()
            failedIds += invalidIds

            if (validPairs.isNotEmpty()) {
                val uris = validPairs.map { it.second }
                val pi = runCatching { MediaStore.createDeleteRequest(ctx.contentResolver, uris) }.getOrNull()
                if (pi != null) {
                    return StorageDeletePlan.NeedsSystemConsent(
                        intentSender = pi.intentSender,
                        pendingIds = validPairs.map { it.first.trackId },
                        alreadyDeletedIds = deletedIds.toList()
                    )
                }
                for ((target, uri) in validPairs) {
                    val stillExists = runCatching {
                        ctx.contentResolver.query(
                            uri,
                            arrayOf(MediaStore.MediaColumns._ID),
                            null,
                            null,
                            null
                        )?.use { it.moveToFirst() } ?: false
                    }.getOrDefault(true)
                    if (!stillExists) {
                        deletedIds += target.trackId
                    } else {
                        failedIds += target.trackId
                    }
                }
            }
        }

        return StorageDeletePlan.Ready(deletedIds = deletedIds, failedIds = failedIds)
    }

    private fun deleteLocalFile(dataPath: String, uri: String): Boolean {
        val file = dataPath.takeIf { it.isNotBlank() }?.let(::File)
            ?: runCatching { Uri.parse(uri).path?.let(::File) }.getOrNull()
            ?: runCatching { java.net.URI(uri).path?.let(::File) }.getOrNull()
        return file == null || !file.exists() || file.delete()
    }
}
