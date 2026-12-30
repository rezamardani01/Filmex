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
                val trail = generateSequence<Throwable>(error) { it.cause }.take(12).joinToString("/") { it.javaClass.simpleName }
                val kind = explainFailure(error.errorCode,error,online(context)).kind
                android.util.Log.i("FilmexTest","kind=$kind causes=$trail")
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
    # Inspect only the schemes and DNS suffixes already returned to the installed app.
    # Do not log paths, queries, credentials or catalogue payloads.
    for name in ("MovieRepository", "SeasonsRepository"):
        repository = file.parent / "data/repository" / (name + ".kt")
        source = repository.read_text()
        marker = "        return sources"
        assert marker in source
        repository.write_text(source.replace(marker, """
        sources.mapNotNull { item ->
            val uri = android.net.Uri.parse(item.url)
            val host = uri.host ?: return@mapNotNull null
            if (uri.scheme != "http" || !host.matches(Regex("[a-zA-Z0-9.-]{1,253}"))) return@mapNotNull null
            val legacy = android.security.NetworkSecurityPolicy.getInstance().isCleartextTrafficPermitted(host)
            val domain = host.split('.').takeLast(2).joinToString(".")
            "domain=$domain legacy=$legacy"
        }.distinct().forEach { android.util.Log.i("FilmexRoute", it) }
""" + marker))
    sys.exit()

exec(Path("scripts/capture.py").read_text().split("launch(0.45)")[0])
WIDTH, HEIGHT = 1080, 1920
passed = []
for kind in ["movie", "series"]:
    shell("logcat", "-c")
    launch(10)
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
        # Select a visible episode action, not an inert title or the trailer.
        for _ in range(6):
            rows = ui()
            button = next((b for t,b in rows if t == "پخش" and b[0] < 300
                           and 120 < b[1] < HEIGHT-160
                           and any(s == "دانلود" and abs(a[1]-b[1]) < 45 for s,a in rows)), None)
            if button:
                tap(button)
                break
            scroll(480)
        source = next((b for t,b in ui() if t and t.startswith("پخش ") and any(ch.isdigit() for ch in t)), None)
        if source:
            tap(source)
    routes = shell("logcat", "-d", "-s", "FilmexRoute:I", "*:S")
    print(kind, "observed routes", sorted(set(re.findall(r"domain=[A-Za-z0-9.-]+ legacy=(?:true|false)", routes))))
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
