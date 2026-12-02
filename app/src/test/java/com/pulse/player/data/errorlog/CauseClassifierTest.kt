package com.pulse.player.data.errorlog

import com.pulse.player.data.ErrorCategory
import org.junit.Assert.assertEquals
import org.junit.Test

class CauseClassifierTest {

    @Test
    fun classifiesNetworkTimeoutsAndDnsFailures() {
        val result = CauseClassifier.classify(
            category = ErrorCategory.NETWORK,
            title = "Request Failed",
            message = "java.net.UnknownHostException: unable to resolve host",
            stackTrace = "java.net.UnknownHostException: host\n\tat okhttp3.Dns.lookup(Dns.java:10)"
        )
        assertEquals(LikelyCause.NETWORK, result.cause)
    }

    @Test
    fun classifiesAudioHardwareAndMemoryAsDevice() {
        val halResult = CauseClassifier.classify(
            category = ErrorCategory.AUDIO_FX,
            title = "Equalizer Init Failed",
            message = "AudioEffect initialization rejected by device HAL"
        )
        assertEquals(LikelyCause.DEVICE, halResult.cause)

        val oomResult = CauseClassifier.classify(
            category = ErrorCategory.CRASH,
            title = "java.lang.OutOfMemoryError",
            message = "Failed to allocate bitmap",
            isFatal = true
        )
        assertEquals(LikelyCause.DEVICE, oomResult.cause)
    }

    @Test
    fun classifiesExternalServiceQuotaAndMedia3PipelineAsThirdParty() {
        val apiResult = CauseClassifier.classify(
            category = ErrorCategory.NETWORK,
            title = "Transcription Failed",
            message = "HTTP 429 quota exceeded from generativelanguage.googleapis.com"
        )
        assertEquals(LikelyCause.THIRD_PARTY, apiResult.cause)

        val exoResult = CauseClassifier.classify(
            category = ErrorCategory.PLAYBACK,
            title = "Decoder Error",
            message = "Internal error",
            stackTrace = "java.lang.IllegalStateException: codec\n\tat androidx.media3.exoplayer.ExoPlayerImpl.foo(ExoPlayerImpl.java:42)"
        )
        assertEquals(LikelyCause.THIRD_PARTY, exoResult.cause)
    }

    @Test
    fun classifiesAppStackFramesAsApp() {
        val appResult = CauseClassifier.classify(
            category = ErrorCategory.CRASH,
            title = "java.lang.NullPointerException",
            message = "Attempt to invoke virtual method",
            stackTrace = "java.lang.NullPointerException\n\tat com.pulse.player.playback.PlaybackEngine.start(PlaybackEngine.kt:99)",
            isFatal = true
        )
        assertEquals(LikelyCause.APP, appResult.cause)
    }

    @Test
    fun classifiesUnattributedGenericErrorAsUnknown() {
        val unknownResult = CauseClassifier.classify(
            category = ErrorCategory.GENERAL,
            title = "Unexpected notice",
            message = "Something happened",
            stackTrace = null,
            technicalDetails = null
        )
        assertEquals(LikelyCause.UNKNOWN, unknownResult.cause)
    }
}
