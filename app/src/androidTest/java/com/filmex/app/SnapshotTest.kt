package com.filmex.app

import androidx.test.platform.app.InstrumentationRegistry
import com.filmex.app.utils.jsonSnapshot
import java.io.File
import java.util.concurrent.Executor
import org.junit.Assert.*
import org.junit.Test

class SnapshotTest {
    @Test fun previousJsonAndRapidUpdates() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File.createTempFile("settings-test", ".json", app.filesDir)
        try {
            file.writeText("[1,2]")
            val pending = mutableListOf<Runnable>()
            fun open() = jsonSnapshot<List<Int>>(file.name, Executor { pending.add(it) }) { emptyList() }
            val snapshot = open()
            assertEquals(listOf(1,2), snapshot.read(app))
            snapshot.update(app) { it + 3 }
            snapshot.update(app) { it + 4 }
            snapshot.update(app) { it }
            assertEquals(2, pending.size)
            assertEquals(listOf(1,2,3,4), snapshot.read(app))
            pending.forEach { it.run() }
            assertEquals(listOf(1,2,3,4), open().read(app))
        } finally {
            file.delete()
        }
    }
}
