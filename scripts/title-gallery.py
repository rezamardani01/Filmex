"""Capture the installable preview in an isolated emulator."""
import sys
from pathlib import Path
exec(Path("scripts/capture.py").read_text().split("launch(0.45)")[0].replace('APP + "/.MainActivity"', 'APP + "/com.filmex.app.MainActivity"'))
APP = "com.filmex.app.preview"
tv = sys.argv[1] == "tv"


def device(w, h, density, prefix):
    global WIDTH, HEIGHT
    WIDTH, HEIGHT = w, h
    shell("wm", "size", f"{w}x{h}")
    shell("wm", "density", density)
    launch(10)
    capture(prefix + "home")
    if not prefix:
        def labels():
            return {t for t, b in ui() if t and 150 < b[1] < 680}
        original = labels()
        shell("dumpsys", "gfxinfo", APP, "reset")
        for start, end in [(130, 970), (970, 130)]:
            shell("input", "swipe", start, 408, end, 408, 820)
            time.sleep(2)
            if labels() != original:
                break
        capture("swiped")
        assert original and labels() != original, "No new recommendation after swiping"
        for line in shell("dumpsys", "gfxinfo", APP).splitlines():
            if "Janky frames:" in line or "Total frames rendered" in line:
                print("Hero", line)
        launch(9)
        capture("home")
    tap(find("مشاهده جزئیات"))
    capture(prefix + "movie-details", 3)
    if prefix:
        return
    tap(find("علاقه‌مندی"))
    launch()
    tap(find("فیلم‌ها", bottom=True))
    capture("movies", 4)
    tap(find("سریال‌ها", bottom=True))
    capture("series", 4)
    shell("input", "tap", 778, 691)
    capture("series-details", 6)
    launch()
    tap(find("علاقه‌ها", bottom=True))
    capture("favorites")
    tap(find("خانه", bottom=True))
    tap(find("جستجو"))
    capture("search")
    inspect_search()
    launch()
    shell("dumpsys", "gfxinfo", APP, "reset")
    for _ in range(4):
        scroll(690)
    for line in (shell("dumpsys", "gfxinfo", APP) + "\n" + shell("dumpsys", "meminfo", APP)).splitlines():
        if any(t in line for t in ("Total frames rendered", "Janky frames:", "95th percentile", "TOTAL PSS")):
            print(line)


if tv:
    print("TV feature", "android.software.leanback" in shell("pm", "list", "features"))
    device(1920, 1080, 320, "tv-")
else:
    device(1080, 1920, 400, "")
    device(720, 1280, 360, "small-")
    device(1920, 1200, 240, "tablet-")
