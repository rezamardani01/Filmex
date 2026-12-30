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
run("./gradlew", ":app:assembleDebug", ":app:assembleDebugAndroidTest", "-PfilmexUniversalDebug", "--console=plain")
for _ in range(90):
    if adb("shell","getprop","sys.boot_completed")=="1": break
    time.sleep(2)
adb("shell","svc","power","stayon","true")
adb("shell","input","keyevent","82")
for folder in ("debug", "androidTest/debug"):
    run("adb","install",str(next(Path("app/build/outputs/apk",folder).glob("*.apk"))))
if suite == "catalog":
    result = adb("shell","am","instrument","-w","-e","catalogSample","true","-e","class","com.filmex.app.CatalogEvidenceTest","com.filmex.app.test/androidx.test.runner.AndroidJUnitRunner")
    report = adb("logcat","-d","-v","raw","-s","FilmexData:I","*:S")
    (out/"fields.txt").write_text(report)
    print(report)
    assert "OK (1 test)" in result, "The catalogue did not provide a complete sample"
