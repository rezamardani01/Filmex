package com.filmex.app.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import com.filmex.app.nonMediaClientBuilder
import okhttp3.Request
import java.util.concurrent.TimeUnit

open class BaseRepository {
    private companion object {
        val client = nonMediaClientBuilder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .callTimeout(25, TimeUnit.SECONDS)
            .readTimeout(18, TimeUnit.SECONDS)
            .build()
        val requests = CatalogRequests(client)
    }

    protected val API_KEY = "4F5A9C3D9A86FA54EACEDDD635185"

    // Helper servers array
    protected val helperServers = arrayOf(
        "https://hostinnegar.com",
        "https://windowsdiba.info"
    )

    private suspend fun fetch(request: Request) = requests.get(request)

    protected suspend fun executeRequest(
        primaryUrl: String,
        requestBuilder: (String) -> Request
    ): String = withContext(Dispatchers.IO) {
        try {
            fetch(requestBuilder(primaryUrl))
        } catch (primary: Exception) {
            ensureActive()
            if (primary is CatalogStatus && primary.code in 400..499) throw primary
            for ((index, host) in helperServers.withIndex()) {
                kotlinx.coroutines.delay(150L shl index.coerceAtMost(3))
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
