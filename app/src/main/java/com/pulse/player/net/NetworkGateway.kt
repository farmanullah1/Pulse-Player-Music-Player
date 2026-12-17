package com.pulse.player.net

import android.content.Context
import java.io.File

data class TranscriptionResult(
    val text: String,
    val modelUsed: String
)

data class GeneratedMusicResult(
    val file: File,
    val title: String,
    val description: String,
    val prompt: String,
    val model: String
)

data class GeneratedArtworkResult(
    val imageBytes: ByteArray,
    val mimeType: String,
    val model: String
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is GeneratedArtworkResult) return false
        return imageBytes.contentEquals(other.imageBytes) && mimeType == other.mimeType && model == other.model
    }

    override fun hashCode(): Int {
        var result = imageBytes.contentHashCode()
        result = 31 * result + mimeType.hashCode()
        result = 31 * result + model.hashCode()
        return result
    }
}

/** The only application boundary for optional network-backed features. */
interface NetworkGateway {
    suspend fun transcribeAudio(
        audioFile: File,
        apiKey: String,
        customPrompt: String? = null
    ): Result<TranscriptionResult>

    suspend fun generateMusic(
        context: Context,
        prompt: String,
        modelName: String,
        apiKey: String
    ): Result<GeneratedMusicResult>

    suspend fun generateArtwork(
        prompt: String,
        aspectRatio: String = "1:1",
        apiKey: String
    ): Result<GeneratedArtworkResult>
}

/** Used by the offline flavor and by builds where online access is disabled. */
class OfflineNetworkGateway : NetworkGateway {
    private fun unavailable(): Result<Nothing> = Result.failure(
        UnsupportedOperationException("Online features are not included in the offline build.")
    )

    override suspend fun transcribeAudio(
        audioFile: File,
        apiKey: String,
        customPrompt: String?
    ): Result<TranscriptionResult> = unavailable()

    override suspend fun generateMusic(
        context: Context,
        prompt: String,
        modelName: String,
        apiKey: String
    ): Result<GeneratedMusicResult> = unavailable()

    override suspend fun generateArtwork(
        prompt: String,
        aspectRatio: String,
        apiKey: String
    ): Result<GeneratedArtworkResult> = unavailable()
}
