package com.filmex.app.data.repository

import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.*
import java.io.IOException

internal class CatalogStatus(val code: Int) : IOException("HTTP $code")

// Only identical, anonymous catalogue GETs share an in-flight call. Never cache bodies here.
internal class CatalogRequests(private val client: OkHttpClient) {
    private class Pending(val call: Call) {
        val listeners = mutableSetOf<CancellableContinuation<String>>()
    }
    private val pending = mutableMapOf<Pair<HttpUrl, Headers>, Pending>()

    suspend fun get(request: Request): String = suspendCancellableCoroutine { listener ->
        require(request.method == "GET")
        val key = request.url to request.headers
        val (entry, first) = synchronized(pending) {
            val existing = pending[key]
            val active = existing ?: Pending(client.newCall(request)).also { pending[key] = it }
            active.listeners.add(listener)
            active to (existing == null)
        }
        listener.invokeOnCancellation {
            val cancel = synchronized(pending) {
                entry.listeners.remove(listener)
                if (entry.listeners.isEmpty() && pending[key] === entry) {
                    pending.remove(key)
                    true
                } else false
            }
            if (cancel) entry.call.cancel()
        }
        if (first) entry.call.enqueue(object : Callback {
            private fun complete(result: Result<String>) {
                val targets = synchronized(pending) {
                    if (pending[key] === entry) pending.remove(key)
                    entry.listeners.toList().also { entry.listeners.clear() }
                }
                targets.forEach { it.resumeWith(result) }
            }
            override fun onFailure(call: Call, e: IOException) = complete(Result.failure(e))
            override fun onResponse(call: Call, response: Response) = complete(runCatching {
                response.use {
                    if (!it.isSuccessful) throw CatalogStatus(it.code)
                    checkNotNull(it.body?.string()) { "Empty response" }
                }
            })
        })
    }
}
