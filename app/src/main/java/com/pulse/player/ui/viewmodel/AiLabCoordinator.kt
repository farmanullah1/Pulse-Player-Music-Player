package com.pulse.player.ui.viewmodel

import android.app.Application
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.pulse.player.data.ErrorCategory
import com.pulse.player.data.ErrorDispatcher
import com.pulse.player.data.db.PulseDb
import com.pulse.player.data.db.TrackEntity
import com.pulse.player.data.db.TrackWithFav
import com.pulse.player.data.scan.norm
import com.pulse.player.data.settings.SettingsStore
import com.pulse.player.net.NetworkGateway
import com.pulse.player.playback.Track
import com.pulse.player.playback.toTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar

class AiLabCoordinator(
    private val app: Application,
    private val db: PulseDb,
    private val settings: SettingsStore,
    private val networkGateway: NetworkGateway,
    private val scope: CoroutineScope
) {
    val transcriptionState = MutableStateFlow<TranscriptionState>(TranscriptionState.Idle)
    val musicGenState = MutableStateFlow<MusicGenState>(MusicGenState.Idle)

    fun resetTranscriptionState() {
        transcriptionState.value = TranscriptionState.Idle
    }

    fun resetMusicGenState() {
        musicGenState.value = MusicGenState.Idle
    }

    fun transcribeTrack(track: Track, customPrompt: String? = null) = scope.launch {
        transcriptionState.value = TranscriptionState.Transcribing("Transcribing '${track.title}'...")
        val apiKey = settings.effectiveGeminiApiKey()
        val tempFile = File(app.cacheDir, "track_transcribe_${System.currentTimeMillis()}.mp3")
        try {
            val copied = withContext(Dispatchers.IO) {
                runCatching {
                    app.cacheDir.listFiles { f -> f.name.startsWith("track_transcribe_") }?.forEach { old ->
                        if (System.currentTimeMillis() - old.lastModified() > 30 * 60_000L) old.delete()
                    }
                }
                runCatching {
                    app.contentResolver.openInputStream(Uri.parse(track.uri))?.use { input ->
                        tempFile.outputStream().use { output -> input.copyTo(output) }
                    }
                    tempFile.exists() && tempFile.length() > 0
                }.getOrDefault(false)
            }
            if (!copied) {
                runCatching { tempFile.delete() }
                val msg = "Unable to read audio file for ${track.title}."
                transcriptionState.value = TranscriptionState.Error(msg)
                ErrorDispatcher.post(ErrorCategory.STORAGE, "Audio Read Failed", msg)
                return@launch
            }
            val res = networkGateway.transcribeAudio(tempFile, apiKey, customPrompt)
            if (res.isSuccess) {
                transcriptionState.value = TranscriptionState.Success(res.getOrThrow(), tempFile)
            } else {
                runCatching { tempFile.delete() }
                val ex = res.exceptionOrNull()
                val msg = ex?.message ?: "Transcription failed"
                transcriptionState.value = TranscriptionState.Error(msg)
                ErrorDispatcher.post(ErrorCategory.NETWORK, "Transcription Failed", msg, ex?.stackTraceToString())
            }
        } catch (ce: CancellationException) {
            runCatching { tempFile.delete() }
            throw ce
        }
    }

    fun generateMusic(prompt: String, model: String = "lyria-3-clip-preview") = scope.launch {
        musicGenState.value = MusicGenState.Generating(prompt, model)
        val apiKey = settings.effectiveGeminiApiKey()
        val res = networkGateway.generateMusic(app, prompt, model, apiKey)
        if (res.isSuccess) {
            val genResult = res.getOrThrow()
            val entity = withContext(Dispatchers.IO) {
                val mmr = MediaMetadataRetriever()
                val durationMs = try {
                    runCatching {
                        mmr.setDataSource(genResult.file.absolutePath)
                        mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 30_000L
                    }.getOrDefault(30_000L)
                } finally {
                    runCatching { mmr.release() }
                }
                val now = System.currentTimeMillis()
                val item = TrackEntity(
                    id = "gen:${genResult.file.name}",
                    uri = Uri.fromFile(genResult.file).toString(),
                    displayName = genResult.file.name,
                    title = genResult.title,
                    artist = "Google Lyria ($model)",
                    album = "AI Generated Tracks",
                    albumArtist = "Google Lyria",
                    durationMs = durationMs,
                    sizeBytes = genResult.file.length(),
                    mimeType = "audio/mp3",
                    folderPath = genResult.file.parent ?: "ai_music",
                    dateAddedMs = now,
                    dateModifiedMs = now,
                    trackNumber = 1,
                    year = Calendar.getInstance().get(Calendar.YEAR),
                    normTitle = norm(genResult.title),
                    normArtist = norm("Google Lyria"),
                    normAlbum = norm("AI Generated Tracks"),
                    available = true,
                    dataPath = genResult.file.absolutePath
                )
                db.tracks().upsertAll(listOf(item))
                item
            }
            musicGenState.value = MusicGenState.Success(genResult, TrackWithFav(entity, false).toTrack())
        } else {
            val ex = res.exceptionOrNull()
            val err = ex?.message ?: "Music generation failed"
            musicGenState.value = MusicGenState.Error(err)
            ErrorDispatcher.post(ErrorCategory.NETWORK, "Music Generation Failed", err, ex?.stackTraceToString())
        }
    }
}
