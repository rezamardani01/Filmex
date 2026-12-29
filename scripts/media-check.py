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
                val response = (cause as? androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException)?.responseCode
                android.util.Log.i("FilmexTest", "failure code=${error.errorCode} http=$response reason=${cause?.javaClass?.simpleName} detail=${cause?.cause?.javaClass?.simpleName} scheme=${target.scheme} host=${target.host} port=${target.port}")
""").replace("fun checkpoint() {", """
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
        # Check the real pager before opening whichever recommendation is visible.
        def hero_labels():
            return {t for t, b in ui() if t and 150 < b[1] < 650}
        previous = hero_labels()
        shell("input", "swipe", 170, 415, 940, 415, 550)
        time.sleep(2)
        print("Recommendation changed", previous != hero_labels(), flush=True)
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
    for _ in range(10):
        time.sleep(5)
        if "playing ms=" in shell("logcat", "-d", "-s", "FilmexTest:I", "*:S"):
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
