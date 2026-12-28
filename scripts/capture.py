"""Capture the installed app on a fresh 1080 x 2340 CI emulator."""
import re
import subprocess
import time
import xml.etree.ElementTree as ET
from pathlib import Path

OUT = Path("docs/screenshots")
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
            if text == label and (not bottom or box[1] > 1900):
                return box
        time.sleep(1)


def tap(box):
    x, y, right, bottom = box
    shell("input", "tap", (x + right) // 2, (y + bottom) // 2)
    time.sleep(2)


def capture(name):
    time.sleep(2)
    window = shell("dumpsys", "window", "windows")
    if not any(APP in line and "mCurrentFocus" in line for line in window.splitlines()):
        if APP not in shell("dumpsys", "activity", "top"):
            raise RuntimeError("Filmex is not foreground")
    png = adb("exec-out", "screencap", "-p")
    assert png.startswith(b"\x89PNG")
    (OUT / (name + ".png")).write_bytes(png)
    print(name, len(png), flush=True)


def launch():
    shell("am", "force-stop", APP)
    shell("am", "start", "-W", "-n", APP + "/.MainActivity")
    time.sleep(5)


def details():
    button = find("مشاهده جزئیات", 2)
    if not button:
        print("No featured title available")
        return
    tap(button)
    capture("movie-details")
    heart = find("علاقه‌مندی", 1)
    if heart:
        tap(heart)
    for _ in range(3):
        play = find("پخش و انتخاب کیفیت", 1) or find("پخش", 1)
        if play:
            multiple = bool(find("پخش و انتخاب کیفیت", 1))
            tap(play)
            if multiple:
                source = next((b for t, b in ui() if t and "•" in t and b[1] > 1000), None)
                if source:
                    tap(source)
            time.sleep(4)
            if "VideoPlayerActivity" in shell("dumpsys", "activity", "top"):
                shell("input", "tap", 950, 330)
                capture("player")
            break
        shell("input", "swipe", 550, 1700, 550, 850, 500)
        time.sleep(1)
    launch()


launch()
skip = find("رد کردن", 5)
if skip:
    capture("welcome")
    tap(skip)
time.sleep(12)
capture("home")
try:
    details()
except Exception as error:
    print("Details unavailable", type(error).__name__)
    launch()
for name, label in [("movies", "فیلم"), ("series", "سریال"), ("favorites", "علاقه‌ها"),
                    ("settings", "تنظیمات"), ("search", "جستجو")]:
    tab = find(label, bottom=True)
    if not tab:
        launch()
        tab = find(label, bottom=True)
    if tab:
        tap(tab)
        if name == "search":
            shell("input", "keyevent", 4)
            time.sleep(1)
        capture(name)
    else:
        print("Missing tab", name)
