package com.filmex.app.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

open class BaseRepository {
    private companion object {
        val client = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }
    
    protected val API_KEY = "4F5A9C3D9A86FA54EACEDDD635185"
    
    // Helper servers array
    protected val helperServers = arrayOf(
        "https://hostinnegar.com",
        "https://windowsdiba.info"
    )
    
    private suspend fun fetch(request: Request): String =
        kotlinx.coroutines.suspendCancellableCoroutine { continuation ->
            val call = client.newCall(request)
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object : okhttp3.Callback {
                override fun onFailure(call: okhttp3.Call, e: java.io.IOException) {
                    continuation.resumeWith(Result.failure(e))
                }

                override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                    continuation.resumeWith(runCatching {
                        response.use {
                            check(it.isSuccessful) { "HTTP ${it.code}" }
                            checkNotNull(it.body?.string()) { "Empty response" }
                        }
                    })
                }
            })
        }

    protected suspend fun executeRequest(
        primaryUrl: String,
        requestBuilder: (String) -> Request
    ): String = withContext(Dispatchers.IO) {
        try {
            fetch(requestBuilder(primaryUrl))
        } catch (primary: Exception) {
            ensureActive()
            for (host in helperServers) {
                try {
                    return@withContext fetch(requestBuilder(primaryUrl.replace(Regex("^https?://[^/]+"), host)))
                } catch (failure: Exception) {
                    ensureActive()
                }
            }
            throw primary
        }
    }
}
