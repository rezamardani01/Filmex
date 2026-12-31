"""Device checks on a fresh CI emulator. Never store provider responses or request URLs."""
import os
import subprocess as sp
from pathlib import Path
import time

suite = os.environ["SUITE"]
out = Path("build/next")
out.mkdir(parents=True, exist_ok=True)
src = Path("app/src/main/java/com/filmex/app")

def run(*args):
    sp.run(args, check=True)

def adb(*args):
    return sp.check_output(["adb", *args], timeout=300).decode().strip()

if suite == "catalog":
    # Count field availability in the app's normal responses, on the disposable build only.
    for name in ("Movie", "Series", "Seasons", "Genre"):
        f = src / "data/repository" / (name+"Repository.kt")
        s = f.read_text()
        hook = "val jsonArray = JSONArray(jsonData)"
        assert hook in s
        f.write_text(s.replace(hook,hook+r"""
        val fields = (0 until jsonArray.length()).mapNotNull { jsonArray.optJSONObject(it) }
        val names = fields.flatMap { it.keys().asSequence().filter { key -> key.matches(Regex("[a-zA-Z_]{1,28}")) && !it.isNull(key) }.toList() }.groupingBy { it }.eachCount()
        val durations = fields.mapNotNull { it.optString("duration").takeIf { text -> text.matches(Regex("[۰-۹٠-٩0-9: .a-zA-Zآ-ی]{1,28}")) } }.distinct().take(4)
        if (this.javaClass.simpleName == "GenreRepository") {
            val genres = fields.map { it.optString("title") }.filter { it.length < 45 && "/" !in it && ":" !in it }
            android.util.Log.i("FilmexData","categories=" + genres)
        }
        android.util.Log.i("FilmexData", this.javaClass.simpleName + " count=" + fields.size + " fields=" + names + " duration=" + durations)
""",1))
if suite == "preview":
    import hashlib
    import shutil
    run("./gradlew", ":app:assembleRelease", "-PfilmexUniversalDebug", "-PfilmexEmulatorOnly", "-PfilmexPreview", "--console=plain")
    package = "com.filmex.app.preview"
    preview = Path("build/Filmex-preview.apk")
    shutil.copyfile(next(Path("app/build/outputs/apk/release").glob("*.apk")),preview)
    for _ in range(90):
        if adb("shell","getprop","sys.boot_completed")=="1": break
        time.sleep(2)
    for _ in range(2):
        run("adb", "install", "-r", str(preview))
        result = adb("shell","am","start","-W","-n",package+"/com.filmex.app.MainActivity")
        assert "Status: ok" in result
        time.sleep(7)
        assert adb("shell","pidof",package)
    # Run a separate disposable build, never ship test hooks in the preview artifact.
    import http.server, threading
    fixture = Path("build/fixture")
    fixture.mkdir(exist_ok=True)
    run("ffmpeg","-v","error","-y","-f","lavfi","-i","testsrc2=s=320x180:r=24","-t","12",
        "-c:v","libx264","-preset","veryfast","-pix_fmt","yuv420p","-movflags","+faststart",str(fixture/"clip.mp4"))
    class Clip(http.server.SimpleHTTPRequestHandler):
        def __init__(self, *args):
            super().__init__(*args,directory=str(fixture))
        def do_GET(self):
            if self.path == "/passed":
                passed.set()
                self.send_response(204)
                self.end_headers()
            else:
                super().do_GET()
    passed = threading.Event()
    with http.server.ThreadingHTTPServer(("127.0.0.1",0),Clip) as server:
        threading.Thread(target=server.serve_forever,daemon=True).start()
        run("adb","reverse","tcp:18971","tcp:"+str(server.server_port))
        activity = src/"MainActivity.kt"
        marker = "super.onCreate(savedInstanceState)"
        source = activity.read_text()
        assert source.count(marker) == 1
        activity.write_text(source.replace(marker, marker + """
        val policy = android.security.NetworkSecurityPolicy.getInstance()
        for (host in listOf("peer.tci.229.cdnzo.com","new-provider.invalid","127.0.0.1"))
            check(policy.isCleartextTrafficPermitted(host))
        val api = nonMediaClientBuilder().build()
        check(api.connectionSpecs.all { it.isTls } && !api.followSslRedirects)
        check(!MediaRoutes().mayUseHttp(okhttp3.Request.Builder().url("http://new-provider.invalid/m").build()))
        val root = "http://127.0.0.1:18971/"
        val probe = androidx.media3.exoplayer.ExoPlayer.Builder(this)
            .setMediaSourceFactory(platformPlayback(this)).build()
        probe.setMediaItem(androidx.media3.common.MediaItem.fromUri(root+"clip.mp4"))
        probe.prepare()
        probe.play()
        window.decorView.postDelayed({
            if (probe.currentPosition > 500) {
                probe.seekTo(6000)
                window.decorView.postDelayed({
                    if (probe.currentPosition > 6500) Thread {
                        java.net.URL(root+"passed").openStream().close()
                    }.start()
                    probe.release()
                }, 3500)
            }
        }, 4500)
    """))
        run("./gradlew",":app:assembleRelease","-PfilmexUniversalDebug","-PfilmexEmulatorOnly","-PfilmexPreview","--console=plain")
        run("adb","install","-r",str(next(Path("app/build/outputs/apk/release").glob("*.apk"))))
        run("adb","shell","am","start","-W","-n",package+"/com.filmex.app.MainActivity")
        assert passed.wait(30), "Preview playback did not progress after seek"
        print("PASS arbitrary HTTP playback and seek, TLS-only non-media clients, unchanged transfer policy")
        server.shutdown()
    print("PREVIEW",preview.stat().st_size,hashlib.sha256(preview.read_bytes()).hexdigest())
    shutil.copyfile(preview,out/preview.name)
    raise SystemExit(0)

if suite not in ("comparison", "catalog"):
    assets = Path("app/src/androidTest/assets")
    assets.mkdir(parents=True,exist_ok=True)
    run("ffmpeg","-v","error","-f","lavfi","-i","testsrc2=s=640x360:r=24","-t","45",
        "-c:v","libx264","-preset","veryfast","-pix_fmt","yuv420p","-g","48","-an","-movflags","+faststart",str(assets/"feature.mp4"))
    if suite == "features":
        base = ["ffmpeg","-v","error","-i",str(assets/"feature.mp4"),"-t","10","-c","copy"]
        run(*base,"-f","hls","-hls_time","2","-hls_playlist_type","vod",str(assets/"stream.m3u8"))
        run(*base,"-f","dash","-seg_duration","2",str(assets/"stream.mpd"))
tasks = [":app:assembleRelease","-PfilmexEmulatorOnly"] if suite == "comparison" else [
    ":app:assembleDebug", ":app:assembleDebugAndroidTest"]
run("./gradlew", *tasks, "-PfilmexUniversalDebug", "--console=plain")
for _ in range(90):
    if adb("shell","getprop","sys.boot_completed")=="1": break
    time.sleep(2)
adb("shell","svc","power","stayon","true")
adb("shell","input","keyevent","KEYCODE_WAKEUP")
adb("shell","wm","dismiss-keyguard")
adb("shell","input","keyevent","82")
if suite == "tv":
    assert "android.software.leanback" in adb("shell","pm","list","features")
    adb("shell","wm","size","1920x1080")
    adb("shell","wm","density","320")
else:
    size, density = {"tablet":("1920x1200","240"), "legacy":("720x1280","360")}.get(suite, ("1080x1920","400"))
    adb("shell","wm","size",size)
    adb("shell","wm","density",density)
if suite == "features":
    overlays = adb("shell","cmd","overlay","list")
    gesture = "com.android.internal.systemui.navbar.gestural"
    if gesture in overlays:
        adb("shell","cmd","overlay","enable-exclusive","--category",gesture)
    time.sleep(2)
    print("NAVIGATION",adb("shell","settings","get","secure","navigation_mode"))
if suite == "legacy":
    adb("shell","settings","put","system","font_scale","1.3")
if suite == "comparison":
    run("python3","scripts/next-compare.py")
    raise SystemExit(0)
for folder in ("debug", "androidTest/debug"):
    run("adb","install",str(next(Path("app/build/outputs/apk",folder).glob("*.apk"))))
if suite == "catalog":
    result = adb("shell","am","instrument","-w","-e","catalogSample","true","-e","class","com.filmex.app.CatalogEvidenceTest","com.filmex.app.test/androidx.test.runner.AndroidJUnitRunner")
    report = adb("logcat","-d","-v","raw","-s","FilmexData:I","*:S")
    (out/"fields.txt").write_text(report)
    print(report)
    assert "OK (1 test)" in result, "The catalogue did not provide a complete sample"

else:
    import re
    app = "com.filmex.app"
    if int(adb("shell","getprop","ro.build.version.sdk")) >= 33:
        adb("shell","pm","grant",app,"android.permission.POST_NOTIFICATIONS")
    failures = []
    methods = ["archive","floating"]
    if suite == "features":
        methods += ["invalidCertificate","adaptiveAndRetry","following","rapidFilters","noPermission","restored"]
    for method in methods:
        print("CHECK",suite,method,flush=True)
        if method == "noPermission":
            # A failed online case must not contaminate the offline permission + restore pair.
            # Only the disposable AVD created by this workflow is a valid test target.
            assert os.environ.get("GITHUB_ACTIONS") == "true" and adb("get-serialno").startswith("emulator-")
            assert "Success" in adb("shell","pm","clear",app)
            adb("shell","pm","revoke",app,"android.permission.POST_NOTIFICATIONS")
        if method == "restored":
            run("adb","install","-r",str(next(Path("app/build/outputs/apk/debug").glob("*.apk"))))
        try:
            result = adb("shell","am","instrument","-w","-e","featureGallery",suite,"-e","class",
                         app+".NextDeviceTest#"+method,app+".test/androidx.test.runner.AndroidJUnitRunner")
        except sp.CalledProcessError as error:
            result = error.output.decode(errors="replace")
            failures.append(method)
            print("Instrumentation exit", error.returncode, method, flush=True)
            events = adb("logcat","-b","crash","-d","-v","raw")
            for entry in events.splitlines():
                if re.fullmatch(r"\s*at (?:com[.]filmex|androidx[.]navigation|androidx[.]lifecycle)[\w.$]+\([\w.]+:\d+\)",entry):
                    print(entry.strip(), flush=True)
        if method == "adaptiveAndRetry":
            for entry in adb("logcat","-d","-v","raw","-s","FilmexRoute:I","*:S").splitlines():
                if entry.startswith("PASS platform=") or entry.startswith("initial=https://localhost "):
                    print(entry,flush=True)
        if method in ("floating", "invalidCertificate"):
            print(adb("logcat","-d","-v","raw","-s","FilmexDevice:I","*:S"))
        if "OK (1 test)" not in result:
            failures.append(method)
            # Do not publish arbitrary exceptions or network responses.
            stack = [line for line in result.splitlines() if re.search(r"NextDeviceTest.kt:\d+",line)]
            problem = re.findall(r"^([a-zA-Z0-9.]+(?:Exception|Error)):", result, re.M)
            print("FAILED",method,problem,stack[:4],flush=True)
            frames = [line.strip() for line in result.splitlines()
                      if re.fullmatch(r"\s*at (?:com[.]filmex|androidx[.]navigation|androidx[.]lifecycle)[\w.$]+\([\w.]+:\d+\)", line)]
            print(frames[:12])
            print([line[:145] for line in result.splitlines() if line.startswith((
                "java.lang.IllegalStateException: ", "java.lang.AssertionError: ")) and "://" not in line][:2])
            (out/("failed-"+method+".png")).write_bytes(sp.check_output(["adb","exec-out","screencap","-p"]))
        else:
            print("PASS",method,flush=True)
            if method == "adaptiveAndRetry":
                print("PASS inline series trailer extracted from a separate episode row",flush=True)
        for name in adb("shell","run-as",app,"ls","files").splitlines():
            if re.fullmatch(r"[a-z-]+\.png",name):
                (out/name).write_bytes(sp.check_output(["adb","exec-out","run-as",app,"cat","files/"+name]))
    if failures:
        raise RuntimeError("Device checks failed: "+str(failures))
