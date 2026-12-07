package com.pulse.player.data.scan

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.pulse.player.app
import com.pulse.player.data.ErrorCategory
import com.pulse.player.data.errorlog.ErrorLogStore
import com.pulse.player.data.errorlog.ErrorSeverity
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class StorageReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_MEDIA_MOUNTED ||
            action == Intent.ACTION_MEDIA_UNMOUNTED ||
            action == Intent.ACTION_MEDIA_EJECT
        ) {
            val pendingResult = goAsync()
            val app = context.app
            val handler = CoroutineExceptionHandler { _, throwable ->
                runCatching {
                    ErrorLogStore.recordThrowable(
                        category = ErrorCategory.SCAN,
                        title = "Storage Change Rescan Error",
                        message = throwable.message ?: "Failed to rescan after storage event",
                        throwable = throwable,
                        severity = ErrorSeverity.WARNING
                    )
                }
            }
            CoroutineScope(SupervisorJob() + Dispatchers.IO + handler).launch {
                try {
                    val excluded = app.settings.excludedFolders.first()
                    val minDurMs = runCatching { app.settings.minDurationSec.first().coerceAtLeast(0) * 1000L }.getOrDefault(0L)
                    val minSizeBytes = runCatching { app.settings.minFileSizeKb.first().coerceAtLeast(0) * 1024L }.getOrDefault(0L)
                    app.scanner.scanDevice(excluded, minDurationMs = minDurMs, minSizeBytes = minSizeBytes)
                } finally {
                    runCatching { pendingResult.finish() }
                }
            }
        }
    }
}
