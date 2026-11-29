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
            val uris = mediaStorePending.map { Uri.parse(it.uri) }
            val pi = MediaStore.createDeleteRequest(ctx.contentResolver, uris)
            return StorageDeletePlan.NeedsSystemConsent(
                intentSender = pi.intentSender,
                pendingIds = mediaStorePending.map { it.trackId },
                alreadyDeletedIds = deletedIds.toList()
            )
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
