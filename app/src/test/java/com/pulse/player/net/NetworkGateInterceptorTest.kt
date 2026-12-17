package com.pulse.player.net

import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkGateInterceptorTest {

    @Test
    fun `throws SecurityException when networkFeaturesIncluded is false`() {
        val client = OkHttpClient.Builder()
            .addInterceptor(
                NetworkGateInterceptor(
                    networkFeaturesIncluded = { false },
                    onlineEnabled = { true },
                    offlineOnly = { false }
                )
            )
            .build()

        val request = Request.Builder().url("https://127.0.0.1:1/blocked").build()
        val result = runCatching { client.newCall(request).execute() }
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is SecurityException)
    }

    @Test
    fun `throws SecurityException when onlineEnabled is false`() {
        val client = OkHttpClient.Builder()
            .addInterceptor(
                NetworkGateInterceptor(
                    networkFeaturesIncluded = { true },
                    onlineEnabled = { false },
                    offlineOnly = { false }
                )
            )
            .build()

        val request = Request.Builder().url("https://127.0.0.1:1/blocked").build()
        val result = runCatching { client.newCall(request).execute() }
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is SecurityException)
    }

    @Test
    fun `throws SecurityException when offlineOnly is true`() {
        val client = OkHttpClient.Builder()
            .addInterceptor(
                NetworkGateInterceptor(
                    networkFeaturesIncluded = { true },
                    onlineEnabled = { true },
                    offlineOnly = { true }
                )
            )
            .build()

        val request = Request.Builder().url("https://127.0.0.1:1/blocked").build()
        val result = runCatching { client.newCall(request).execute() }
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is SecurityException)
    }
}
