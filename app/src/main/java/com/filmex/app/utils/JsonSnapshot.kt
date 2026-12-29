package com.filmex.app.utils

import android.content.Context
import android.util.AtomicFile
import android.util.Log
import java.io.File
import java.io.FileNotFoundException
import java.util.concurrent.Executor
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer

internal class JsonSnapshot<T : Any>(
    private val name: String,
    private val writer: Executor,
    private val codec: KSerializer<T>,
    private val default: (Context) -> T
) {
    private var current: T? = null
    @Volatile private var version = 0L
    @Volatile private var failed = false

    @Synchronized fun read(context: Context): T {
        current?.let { return it }
        val file = AtomicFile(File(context.filesDir, name))
        return try {
            Json.decodeFromString(codec, file.readFully().decodeToString())
        } catch (_: FileNotFoundException) {
            default(context)
        } catch (_: Exception) {
            Log.w("Filmex", "Cannot read local settings")
            return default(context)
        }.also { current = it }
    }

    @Synchronized fun update(context: Context, change: (T) -> T) {
        val next = change(read(context))
        if (next == current && !failed) return
        current = next
        val ticket = ++version
        val app = context.applicationContext
        writer.execute {
            if (version != ticket) return@execute
            val file = AtomicFile(File(app.filesDir, name))
            try {
                val bytes = Json.encodeToString(codec, next).encodeToByteArray()
                val output = file.startWrite()
                try {
                    output.write(bytes)
                    file.finishWrite(output)
                } catch (error: Exception) {
                    file.failWrite(output)
                    throw error
                }
                failed = false
            } catch (_: Exception) {
                failed = true
                Log.e("Filmex", "Local write failed")
            }
        }
    }
}

internal inline fun <reified T : Any> jsonSnapshot(name: String, writer: Executor, noinline default: (Context) -> T) =
    JsonSnapshot(name, writer, serializer<T>(), default)
