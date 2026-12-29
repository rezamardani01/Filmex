"""Capture the installed app on a fresh CI emulator."""
import re
import subprocess
import struct
import time
import xml.etree.ElementTree as ET
from pathlib import Path

OUT = Path("build/screenshots")
OUT.mkdir(parents=True, exist_ok=True)
APP = "com.filmex.app"


def adb(*args):
    return subprocess.check_output(["adb", *map(str, args)], timeout=25)


def shell(*args):
    return adb("shell", *args).decode().strip()


def ui():
    shell("uiautomator", "dump", "/sdcard/window.xml")
    xml = ET.fromstring(adb("exec-out", "cat", "/sdcard/window.xml"))
    return [(n.get("text") or n.get("content-desc"), list(map(int, re.findall(r"\d+", n.get("bounds")))))
            for n in xml.iter("node") if n.get("package") == APP]


def find(label, attempts=3, bottom=False):
    for _ in range(attempts):
        for text, box in ui():
            if text == label and (not bottom or box[1] > HEIGHT * .86):
                return box
        time.sleep(1)


def tap(box):
    x, y, right, bottom = box
    shell("input", "tap", (x + right) // 2, (y + bottom) // 2)
    time.sleep(2)


def capture(name, delay=2):
    time.sleep(delay)
    window = shell("dumpsys", "window", "windows")
    if not any(APP in line and "mCurrentFocus" in line for line in window.splitlines()):
        if APP not in shell("dumpsys", "activity", "top"):
            raise RuntimeError("Filmex is not foreground")
    png = adb("exec-out", "screencap", "-p")
    assert png.startswith(b"\x89PNG")
    (OUT / (name + ".png")).write_bytes(png)
    print(name, len(png), flush=True)


def launch(delay=6):
    shell("am", "force-stop", APP)
    shell("am", "start", "-W", "-n", APP + "/.MainActivity")
    time.sleep(delay)


def details():
    button = find("مشاهده جزئیات", 2)
    if not button:
        print("No featured title available")
        return
    tap(button)
    capture("movie-details")
    scroll(420)
    capture("movie-metadata")
    scroll(575)
    capture("movie-qualities")
    scroll(460)
    capture("quality-rows")
    assert not any(t and re.search(r"زیر[ ‌]?نویس\s*چسبیده\s*[فپ]ارسی", t) and len(t) > 60
                   for t, _ in ui()), "Subtitle label in synopsis"
    scroll(-460)
    scroll(-575)
    scroll(-410)
    download = find("دانلود", 1)
    if download:
        tap(download)
        capture("download-choice")
        if find("کیفیت دانلود", 1):
            option = next((b for t,b in ui() if t and ("480" in t or "720" in t)), None)
            if option:
                tap(option)
                capture("download-options")
        shell("input", "keyevent", 4)
        time.sleep(2)
    heart = find("علاقه‌مندی", 1)
    if heart:
        tap(heart)
    for _ in range(3):
        play = find("پخش و انتخاب کیفیت", 1) or find("پخش", 1)
        if play:
            multiple = bool(find("پخش و انتخاب کیفیت", 1))
            tap(play)
            if multiple:
                capture("play-quality", 1)
                source = next((b for t, b in ui() if t and re.search(r"(480|720|1080)p", t)), None)
                if source:
                    tap(source)
            time.sleep(4)
            if "VideoPlayerActivity" in shell("dumpsys", "activity", "top"):
                w, h = struct.unpack(">II", adb("exec-out", "screencap", "-p")[16:24])
                capture("player", .2)
                for name, x in [("volume", .78), ("brightness", .22)]:
                    shell("input", "swipe", int(w*x), int(h*.60), int(w*x), int(h*.30), 520)
                    capture(name, .16)
                time.sleep(10)
                shell("input", "keyevent", 127)
                capture("player-paused", .6)
                shell("input", "tap", 950, 330)
                capture("controls", .6)
                settings = find("تنظیمات", 1)
                if not settings:
                    shell("input", "tap", w // 2, h // 3)
                    settings = find("تنظیمات", 1)
                if settings:
                    tap(settings)
                    captions = find("زیرنویس‌ها", 1)
                    if captions:
                        capture("player-audio", .2)
                        tap(captions)
                        capture("player-subtitles", .2)
                        shell("input", "keyevent", 4)
                        time.sleep(1)
                shell("input", "keyevent", 4)
                time.sleep(2)
            break
        shell("input", "swipe", 550, 1700, 550, 850, 500)
        time.sleep(1)
    launch()


def scroll(distance=800):
    start = 1450 if distance >= 0 else 680
    shell("input", "swipe", 514, start, 514, start - distance, 680)
    time.sleep(1)


def inspect_series():
    shell("input", "tap", int(WIDTH*.72), int(HEIGHT*.36))
    time.sleep(6)
    capture("series-details")
    if find("دانلود", 1):
        print("Episode controls visible")
    scroll(735)
    capture("seasons")
    scroll(680)
    capture("episodes")
    shell("input", "keyevent", 4)
    time.sleep(2)


def inspect_search():
    field = find("نام فیلم یا سریال", 1)
    if field:
        tap(field)
    else:
        shell("input", "tap", 500, 310)
    shell("input", "text", "Love")
    time.sleep(5)
    if "mInputShown=true" in shell("dumpsys", "input_method"):
        shell("input", "keyevent", 4)
    capture("results")
    filters = next((b for t, b in ui() if t and t.startswith("فیلترها")), None)
    if filters:
        tap(filters)
        capture("filters")


launch(0.45)
capture("launch", 0)
time.sleep(9)
WIDTH, HEIGHT = struct.unpack(">II", adb("exec-out", "screencap", "-p")[16:24])
print("Display", WIDTH, HEIGHT, flush=True)
capture("home")
empty_tab = find("علاقه‌ها", 1, bottom=True)
if empty_tab:
    tap(empty_tab)
    capture("favorites-empty")
    launch(9)
    capture("home-fresh")
try:
    details()
except AssertionError:
    raise
except Exception as error:
    print("Details unavailable", type(error).__name__)
    launch()
time.sleep(4)
scroll(722)
capture("genres")
scroll(414)
capture("countries")
country = next((b for t,b in ui() if t in ("آلمان", "آرژانتین", "آفریقای جنوبی", "آمریکا", "آذربایجان")
                and 70 < b[1] < HEIGHT * .85), None)
if country:
    tap(country)
    capture("country-results", 5)
    shell("input", "keyevent", 4)
    time.sleep(2)
if find("ادامهٔ تماشا", 1):
    capture("continue")
scroll(610)
capture("collections")
more = find("مشاهده همه", 1)
if more:
    tap(more)
    capture("collection")
    shell("input", "keyevent", 4)
    time.sleep(2)
for step in range(3):
    scroll(740)
    time.sleep(2)
capture("home-more")

for name, label, slot in [("movies", "فیلم‌ها", 4), ("series", "سریال‌ها", 3),
                          ("favorites", "علاقه‌ها", 1), ("settings", "تنظیمات", 0),
                          ("genre-browser", "ژانرها", 2), ("search", "جستجو", 2)]:
    try:
        tab = find(label, attempts=1, bottom=name != "search")
        if tab:
            tap(tab)
        else:
            shell("input", "tap", round(WIDTH * (slot + .5) / 6), HEIGHT - 113)
            time.sleep(2)
        if name == "search" and "mInputShown=true" in shell("dumpsys", "input_method"):
            shell("input", "keyevent", 4)
        time.sleep(4)
        capture(name)
        if name == "movies":
            button = next((b for t,b in ui() if t and t.startswith("فیلترها")), None)
            if button:
                tap(button)
                capture("movie-filters")
                shell("input", "keyevent", 4)
                time.sleep(2)
        if name == "series":
            inspect_series()
        if name == "genre-browser":
            scroll(825)
            capture("more-genres")
        if name == "settings":
            scroll(480)
            capture("settings-actions")
            scroll(-480)
            for name_part, heading in [("display", "نمایش"), ("playback", "پخش"), ("storage", "مدیریت حافظه"), ("history", "سابقه تماشا")]:
                part = find(heading, 1)
                if part:
                    tap(part)
                    capture("settings-" + name_part, 1)
                    shell("input", "keyevent", 4)
                    time.sleep(1)
            downloads = find("دانلودها", 1)
            if downloads:
                tap(downloads)
                capture("downloads")
                shell("input", "keyevent", 4)
                time.sleep(2)
            for _ in range(3):
                about = find("دربارهٔ فیلمکس", 1)
                if about:
                    tap(about)
                    capture("about")
                    shell("input", "keyevent", 4)
                    time.sleep(2)
                    break
                scroll(595)
        if name == "search":
            inspect_search()
    except Exception as error:
        print(name, type(error).__name__, flush=True)
        launch()

launch()
for label in ("فیلم‌ها", "سریال‌ها", "ژانرها", "علاقه‌ها", "تنظیمات"):
    tab = find(label, bottom=True)
    assert tab, label
    tap(tab)
    home = find("خانه", bottom=True)
    assert home, label
    tap(home)
    assert find("جستجو"), label
    print("Returned from", label, flush=True)
capture("returned-home")
shell("dumpsys", "gfxinfo", APP, "reset")
for _ in range(4):
    scroll(690)
stats = shell("dumpsys", "gfxinfo", APP)
for line in stats.splitlines():
    if any(t in line for t in ("Total frames rendered", "Janky frames:", "90th percentile", "95th percentile")):
        print(line)
for line in shell("dumpsys", "meminfo", APP).splitlines():
    if "TOTAL PSS" in line:
        print(line)
# Only capture the app drawer on this fresh, dedicated CI emulator.
shell("input", "keyevent", 3)
time.sleep(2)
shell("input", "swipe", 540, 1730, 540, 250, 420)
time.sleep(2)
shell("uiautomator", "dump", "/sdcard/window.xml")
drawer = ET.fromstring(adb("exec-out", "cat", "/sdcard/window.xml"))
if any("launcher" in n.get("package", "") and
       any(label in (n.get("text", "") + n.get("content-desc", "")).lower()
           for label in ("filmex", "فیلمکس", "فیلمِکس")) for n in drawer.iter("node")):
    (OUT / "launcher.png").write_bytes(adb("exec-out", "screencap", "-p"))

for width, height, density in [(720, 1280, 360), (1920, 1200, 240)]:
    shell("wm", "size", f"{width}x{height}")
    shell("wm", "density", density)
    launch(8)
    capture(f"home-{width}")
