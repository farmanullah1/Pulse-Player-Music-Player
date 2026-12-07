package com.pulse.player

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.room.Room
import androidx.room.RoomDatabase
import com.pulse.player.data.CrashLogStore
import com.pulse.player.data.ErrorCategory
import com.pulse.player.data.ErrorDispatcher
import com.pulse.player.data.backup.classic.FavoritesRepository
import com.pulse.player.data.db.PulseDb
import com.pulse.player.data.scan.ArtworkLoader
import com.pulse.player.data.scan.LibraryScanner
import com.pulse.player.data.scan.MediaStoreContentObserver
import com.pulse.player.data.settings.SettingsStore
import com.pulse.player.playback.AudioDeviceMonitor
import com.pulse.player.playback.PlayerController
import com.pulse.player.data.backup.ArchiveBackupService
import com.pulse.player.data.backup.ArchiveRestoreService
import com.pulse.player.net.NetworkGateway
import com.pulse.player.net.NetworkGatewayFactory
import com.pulse.player.data.errorlog.ErrorLogStore
import com.pulse.player.data.errorlog.ErrorSeverity
import com.pulse.player.data.waveform.WaveformRepository
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

open class PulseApp : Application() {
    lateinit var db: PulseDb
        private set
    lateinit var settings: SettingsStore
        private set
    lateinit var scanner: LibraryScanner
        private set
    lateinit var player: PlayerController
        private set
    lateinit var favoritesRepo: com.pulse.player.data.favorites.FavoritesRepository
        private set
    lateinit var archiveBackup: ArchiveBackupService
        private set
    lateinit var archiveRestore: ArchiveRestoreService
        private set
    lateinit var networkGateway: NetworkGateway
        private set
    lateinit var waveforms: WaveformRepository
        private set

    lateinit var mediaStoreObserver: MediaStoreContentObserver
        private set

    private val backgroundExceptionHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e("PulseApp", "Uncaught background coroutine exception", throwable)
        runCatching {
            ErrorLogStore.recordThrowable(
                category = ErrorCategory.GENERAL,
                title = "Uncaught Background Error",
                message = throwable.message ?: throwable::class.java.simpleName,
                throwable = throwable,
                severity = ErrorSeverity.ERROR
            )
        }
    }

    private val appInitScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + backgroundExceptionHandler)

    override fun onCreate() {
        super.onCreate()
        CrashLogStore.install(this)
        // Only copy the DB if an older schema version exists on disk and actually needs migration.
        try {
            PulseDb.backupDatabaseIfMigrationNeeded(this, targetVersion = 7)
        } catch (e: Exception) {
            Log.w("PulseApp", "Could not create the pre-migration database backup", e)
            ErrorDispatcher.post(
                ErrorCategory.STORAGE,
                "Database Backup Warning",
                "Pre-migration safety backup could not be created.",
                e.stackTraceToString()
            )
        }
        db = Room.databaseBuilder(this, PulseDb::class.java, "pulse.db")
            .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
            .setQueryExecutor(Executors.newFixedThreadPool(4))
            .addMigrations(
                PulseDb.MIGRATION_1_2,
                PulseDb.MIGRATION_2_3,
                PulseDb.MIGRATION_3_4,
                PulseDb.MIGRATION_4_5,
                PulseDb.MIGRATION_5_6,
                PulseDb.MIGRATION_6_7
            )
            .build()
        settings = SettingsStore(this)
        networkGateway = NetworkGatewayFactory.create(this, settings)
        waveforms = WaveformRepository(this, db.waveforms())
        scanner = LibraryScanner(this, db, settings)
        player = PlayerController(this)
        favoritesRepo = com.pulse.player.data.favorites.FavoritesRepository(this, db)
        archiveBackup = ArchiveBackupService(this, db, settings)
        archiveRestore = ArchiveRestoreService(this, db, settings)
        AudioDeviceMonitor.start(this)
        mediaStoreObserver = MediaStoreContentObserver(this, appInitScope, scanner, settings).apply {
            register()
        }
        appInitScope.launch {
            delay(350L)
            runCatching { ArtworkLoader.trimDiskCacheOnStartup(this@PulseApp) }
            runCatching { FavoritesRepository.ensureDefaultPulseFolder(this@PulseApp) }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        ArtworkLoader.trim(level)
        com.pulse.player.ui.theme.immersive.BlurCache.clear()
        if (::waveforms.isInitialized) waveforms.clearMemoryCache()
    }
}

val Context.app: PulseApp
    get() = applicationContext as PulseApp
