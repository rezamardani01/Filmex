"""Temporary telemetry only for a throwaway checkout on a CI emulator."""
import os
import re
import statistics
import sys
import time
from pathlib import Path
from phase4 import APP, OUT, shell, swipe, tap, report

ROOT = Path("subject/app/src/main/java/com/filmex/app")
P = "com.filmex.app.TrialProbe"


def insert(path, old, new):
    file = ROOT / path
    text = file.read_text()
    assert text.count(old) == 1, (path, old)
    file.write_text(text.replace(old, new))


def prepare():
    assert os.environ.get("GITHUB_ACTIONS") == "true"
    (ROOT / "TrialProbe.kt").write_text("""
package com.filmex.app

import android.net.TrafficStats
import android.os.Process
import android.os.SystemClock
import java.util.concurrent.atomic.AtomicInteger

object TrialProbe {
    val home = AtomicInteger()
    val cards = AtomicInteger()
    val requests = AtomicInteger()
    val posters = AtomicInteger()
    val clock get() = SystemClock.elapsedRealtime()
    private val start = Process.getStartElapsedRealtime()
    private val cpu = Process.getElapsedCpuTime()
    private val uid = Process.myUid()
    private val rx = TrafficStats.getUidRxBytes(uid)
    private val tx = TrafficStats.getUidTxBytes(uid)
    private var drawn = false
    var touch = 0L
    var nextDraw = 0L
    private fun emit(data: String) {
        android.util.Log.i("FilmexProbe", data)
    }
    fun snapshot() {
        emit("counts " + listOf(home.get(), cards.get(), requests.get(), posters.get(),
            TrafficStats.getUidRxBytes(uid) - rx, TrafficStats.getUidTxBytes(uid) - tx,
            Process.getElapsedCpuTime() - cpu, clock - start).joinToString(" "))
    }
    fun hero(context: android.content.Context) {
        if (drawn) return
        drawn = true
        android.view.Choreographer.getInstance().postFrameCallback {
            emit("hero " + (clock - start))
            (context as? android.app.Activity)?.reportFullyDrawn()
        }
    }
    fun draw() {
        if (nextDraw > 0) {
            emit("draw " + (clock - nextDraw))
            nextDraw = 0
        }
    }
    fun destination() {
        val previous = touch
        if (previous == 0L) return
        touch = 0L
        android.view.Choreographer.getInstance().postFrameCallback {
            emit("destination " + (clock - previous))
        }
    }
    fun poster(began: Long) {
        posters.incrementAndGet()
        emit("poster " + (clock - began))
    }
}
""")
    insert("MainActivity.kt", "class MainActivity : ComponentActivity() {", """
class MainActivity : ComponentActivity() {
    override fun dispatchTouchEvent(e: android.view.MotionEvent): Boolean {
        if (e.actionMasked == android.view.MotionEvent.ACTION_UP) {
            TrialProbe.touch = TrialProbe.clock
            TrialProbe.nextDraw = TrialProbe.clock
        }
        return super.dispatchTouchEvent(e)
    }

    override fun onPause() {
        TrialProbe.snapshot()
        super.onPause()
    }
""")
    insert("MainActivity.kt", "        setContent {", """
        window.decorView.viewTreeObserver.addOnDrawListener { TrialProbe.draw() }
        setContent {""")
    insert("data/repository/BaseRepository.kt", "OkHttpClient.Builder()",
           "OkHttpClient.Builder().addInterceptor { chain -> " + P +
           ".requests.incrementAndGet(); chain.proceed(chain.request()) }")
    insert("screens/HomeScreen.kt", "    val movies = films.movies",
           "    androidx.compose.runtime.SideEffect { " + P + ".home.incrementAndGet() }\n    val movies = films.movies")
    insert("screens/HomeScreen.kt", "null, Modifier.matchParentSize(),\n                        error",
           "null, Modifier.matchParentSize(), onSuccess = { " + P + ".hero(context) },\n                        error")
    insert("screens/ContentCard.kt", "    val poster = remember", "    androidx.compose.runtime.SideEffect { " +
           P + ".cards.incrementAndGet() }\n    val poster = remember")
    insert("screens/ContentCard.kt", "ImageRequest.Builder(context).data(movie.image)",
           "val began = " + P + ".clock\n        ImageRequest.Builder(context).data(movie.image).listener(onSuccess = { _, _ -> " +
           P + ".poster(began) })")
    for route in ["Movies", "Series", "Genres", "Favorites", "Settings", "Home"]:
        pattern = "composable(route = AppScreens." + route + ".route) {"
        insert("navigation/AppNavigation.kt", pattern, pattern + "\n            androidx.compose.runtime.LaunchedEffect(Unit) { " + P + ".destination() }")


def run():
    for trial in range(3):
        shell("am", "force-stop", APP)
        shell("logcat", "-c")
        shell("am", "start", "-W", "-n", APP + "/.MainActivity")
        time.sleep(8)
        for _ in range(4):
            swipe()
            time.sleep(1)
        for x in (810, 630, 450, 270, 90, 990):
            tap(x, 1800, 1.5)
        shell("input", "keyevent", 3)
        time.sleep(2)
        log = shell("logcat", "-d", "-s", "FilmexProbe:I")
        data = {}
        for tag in ["hero", "poster", "draw", "destination"]:
            samples = [int(x) for x in re.findall(r": " + tag + r" (\d+)", log)]
            data[tag] = [len(samples), statistics.median(samples)] if samples else None
        counts = re.findall(r": counts ([0-9 -]+)", log)
        assert counts, "Missing telemetry"
        report(trial=trial, counts=list(map(int, counts[-1].split())), **data)


if __name__ == "__main__":
    prepare() if sys.argv[1] == "prepare" else run()
