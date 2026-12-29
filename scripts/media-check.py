"""Exercise Filmex UI. Only record transport metadata in the disposable test build."""
from pathlib import Path
import sys

if sys.argv[1] == "instrument":
    file = Path("app/src/main/java/com/filmex/app/VideoPlayerActivity.kt")
    code = file.read_text()
    hook = "override fun onPlayerError(error: androidx.media3.common.PlaybackException) {"
    assert hook in code
    file.write_text(code.replace(hook, hook + """
                val target = android.net.Uri.parse(selected?.url ?: videoUrl)
                val cause = error.cause
                val phase = (cause as? androidx.media3.datasource.HttpDataSource.HttpDataSourceException)?.type
                val connect = cause?.cause?.stackTrace?.any { it.methodName.contains("connect", true) }
                val response = (cause as? androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException)?.responseCode
                android.util.Log.i("FilmexTest", "failure phase=$phase connect=$connect code=${error.errorCode} http=$response reason=${cause?.javaClass?.simpleName} detail=${cause?.cause?.javaClass?.simpleName} scheme=${target.scheme} host=${target.host} port=${target.port}")
""").replace("fun checkpoint() {", """
    // CCloud 965b0fa used Media3 1.4.1, DefaultTrackSelector and the raw source URL.
    // Compare that exact player configuration on the same emulator and media item.
    LaunchedEffect(exoPlayer) {
        val hosts = choices.mapNotNull { android.net.Uri.parse(it.url).host }.distinct()
        android.util.Log.i("FilmexTest", "choices=${choices.size} hosts=$hosts")
        val reference = ExoPlayer.Builder(context).setTrackSelector(DefaultTrackSelector(context)).build()
        try {
            reference.volume = 0f
            reference.setMediaItem(MediaItem.fromUri(Uri.parse(videoUrl)))
            reference.prepare()
            reference.playWhenReady = true
            for (second in 1..70) {
                delay(1000)
                val failure = reference.playerError
                if (failure != null || reference.currentPosition > 500) {
                    android.util.Log.i("FilmexTest", "CCloud-config code=${failure?.errorCode} ms=${reference.currentPosition} cause=${failure?.cause?.cause?.javaClass?.simpleName}")
                    break
                }
            }
        } finally { reference.release() }
    }
    LaunchedEffect(exoPlayer) {
        while (true) {
            delay(1000)
            val uri = android.net.Uri.parse(selected?.url ?: videoUrl)
            if (exoPlayer?.playbackState != androidx.media3.common.Player.STATE_IDLE)
                android.util.Log.i("FilmexTest", "state=${exoPlayer?.playbackState} host=${uri.host} scheme=${uri.scheme} ready=${exoPlayer?.playWhenReady}")
            if ((exoPlayer?.currentPosition ?: 0L) > 500 && exoPlayer?.isPlaying == true)
                android.util.Log.i("FilmexTest", "playing ms=${exoPlayer?.currentPosition}")
        }
    }
    fun checkpoint() {"""))
    sys.exit()

exec(Path("scripts/capture.py").read_text().split("launch(0.45)")[0])
WIDTH, HEIGHT = 1080, 1920
passed = []
for kind in ["movie", "series"]:
    launch(10)
    shell("logcat", "-c")
    if kind == "movie":
        tap(find("مشاهده جزئیات"))
        option = find("پخش و انتخاب کیفیت", 1)
        if option:
            tap(option)
            tap(next(b for t,b in ui() if t and re.search(r"(480|720|1080)p", t)))
        else:
            tap(find("پخش"))
    else:
        tap(find("سریال‌ها", bottom=True))
        shell("input", "tap", 778, 691)
        time.sleep(6)
        scroll(735)
        scroll(680)
        button = next((b for t,b in ui() if t and "پخش" in t and b[0] < 300), None)
        if button:
            tap(button)
        else:
            tap(next(b for t,b in ui() if t and t.startswith("قسمت ") and b[1] > 100))
        if "VideoPlayerActivity" not in shell("dumpsys", "activity", "top"):
            source = next((b for t,b in ui() if t and t.startswith("پخش ")), None)
            if source:
                tap(source)
    for _ in range(15):
        time.sleep(5)
        sample = shell("logcat", "-d", "-s", "FilmexTest:I", "*:S")
        if "CCloud-config" in sample and ("playing ms=" in sample or "failure phase=" in sample):
            break
    events = shell("logcat", "-d", "-s", "FilmexTest:I", "*:S")
    print(kind, "player opened", "VideoPlayerActivity" in shell("dumpsys", "activity", "top"), flush=True)
    for line in events.splitlines():
        if "state=" in line:
            continue
        if "FilmexTest" in line:
            print(kind, line.split("FilmexTest")[-1], flush=True)
    passed.append("playing ms=" in events)
assert all(passed), "No verified playback progress"
