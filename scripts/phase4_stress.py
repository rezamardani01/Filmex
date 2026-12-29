"""Additional R8 smoke checks for the disposable CI emulator, after capture.py."""
from phase4 import APP, OUT, choose, report, shell, start, swipe, tap, ui
import subprocess
import time

shell("wm", "size", "1080x1920")
shell("wm", "density", "400")
start("cold")
pid = shell("pidof", APP)


def alive():
    assert pid and shell("pidof", APP) == pid
    assert ui(), "No foreground app UI"


def exact(label):
    for text, (x, y, right, bottom) in ui():
        if text == label:
            tap((x + right) // 2, (y + bottom) // 2)
            return True
    return False


def home(stage):
    labels = [t for t, _ in ui()]
    if "خانه" not in labels or "جستجو" not in labels:
        (OUT / f"{stage}.png").write_bytes(subprocess.check_output(["adb", "exec-out", "screencap", "-p"]))
        raise AssertionError(stage)


def back():
    shell("input", "keyevent", 4)
    time.sleep(1)


def record(label, seconds):
    return subprocess.Popen(["adb", "shell", "screenrecord", "--size", "720x1280",
                             "--time-limit", str(seconds), f"/sdcard/{label}.mp4"])


def finish(recorder, label):
    if recorder.poll() is None:
        subprocess.run(["adb", "shell", "pkill", "-INT", "screenrecord"], check=False)
    recorder.wait(timeout=100)
    subprocess.run(["adb", "pull", f"/sdcard/{label}.mp4", str(OUT)], check=True)


video = record("series-settings", 100)
try:
    tap(630, 1800, 2)
    tap(780, 690, 4)
    swipe()
    time.sleep(2)
    swipe()
    time.sleep(2)
    options = [(t,b) for t,b in ui() if t.startswith("فصل") and b[1] > 80]
    if options:
        _, (x,y,r,b) = options[0]
        tap((x+r)//2, (y+b)//2)
    if any(t == "دانلود" for t, _ in ui()) and choose("دانلود"):
        time.sleep(1)
        back()
    back()
    tap(90, 1800, 2)
    if choose("نمایش"):
        swipe()
        back()
    if choose("دانلودها"):
        time.sleep(2)
        back()
    tap(990, 1800, 1)
    alive()
finally:
    finish(video, "series-settings")

start("cold")
pid = shell("pidof", APP)
video = record("favorites-quality", 95)
try:
    if choose("مشاهده جزئیات"):
        if exact("علاقه‌مندی"):
            # Only modify a favorite on this fresh, disposable emulator.
            if not exact("حذف"):
                if exact("علاقه‌مندی"):
                    assert exact("حذف")
        for _ in range(3):
            if choose("پخش و انتخاب کیفیت"):
                back()
        back()
    alive()
finally:
    finish(video, "favorites-quality")

home("before-taps")
for _ in range(4):
    for x in (810, 630, 450, 270, 90, 990):
        tap(x, 1800, .08)
time.sleep(3)
alive()
home("after-taps")
report(rapid_tabs=24)
shell("input", "keyevent", 3)
time.sleep(2)
subprocess.run(["adb", "shell", "am", "send-trim-memory", APP, "RUNNING_CRITICAL"], check=False)
start("hot")
alive()
report(background_return=True)
try:
    shell("svc", "wifi", "disable")
    shell("svc", "data", "disable")
    time.sleep(3)
    start("cold")
    pid = shell("pidof", APP)
    alive()
    tap(450, 1800, 2)
    alive()
    report(offline_genres=any(t == "اکشن" for t, _ in ui()))
    tap(90, 1800)
    alive()
finally:
    shell("svc", "data", "enable")
    shell("svc", "wifi", "enable")
time.sleep(5)
start("cold")
pid = shell("pidof", APP)
alive()
report(relaunch_after_network=True)
