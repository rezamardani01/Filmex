package com.filmex.app.data.repository

import kotlinx.coroutines.*
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.*
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.TimeUnit

class CatalogRequestsTest {
    @Test fun cancelOneReaderAndRetryAfterError() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setBody("first").setBodyDelay(200, TimeUnit.MILLISECONDS))
            server.enqueue(MockResponse().setResponseCode(503))
            server.enqueue(MockResponse().setBody("fresh"))
            val requests = CatalogRequests(OkHttpClient())
            val request = Request.Builder().url(server.url("/list")).build()
            val one = async(start = CoroutineStart.UNDISPATCHED) { requests.get(request) }
            val two = async(start = CoroutineStart.UNDISPATCHED) { requests.get(request) }
            one.cancelAndJoin()
            assertEquals("first", two.await())
            assertEquals(1, server.requestCount)
            val error = runCatching { requests.get(request) }.exceptionOrNull()
            assertEquals(503, (error as CatalogStatus).code)
            assertEquals("fresh", requests.get(request))
            assertEquals(3, server.requestCount)
        }
    }
}
