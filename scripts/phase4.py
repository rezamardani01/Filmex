"""Run only on the dedicated 1080 x 1920 API 34 CI emulator."""
import json
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path

APP = "com.filmex.app"
OUT = Path("build/measure")
OUT.mkdir(parents=True, exist_ok=True)
variant = sys.argv[1]


def shell(*args):
    return subprocess.check_output(["adb", "shell", *map(str, args)], timeout=45).decode().strip()


def report(**data):
    line = json.dumps(dict(variant=variant, **data))
    print("SAMPLE", line, flush=True)
    with (OUT / "samples.jsonl").open("a") as out:
        print(line, file=out)


def ui():
    shell("uiautomator", "dump", "/sdcard/window.xml")
    root = ET.fromstring(shell("cat", "/sdcard/window.xml"))
    return [(n.get("text") or n.get("content-desc") or "", list(map(int, re.findall(r"\d+", n.get("bounds")))))
            for n in root.iter("node") if n.get("package") == APP]


def tap(x, y, wait=1):
    shell("input", "tap", x, y)
    time.sleep(wait)


def choose(label, wait=1):
    for text, (x, y, r, b) in ui():
        if label in text:
            tap((x+r)//2, (y+b)//2, wait)
            return True
    return False


def start(mode):
    if mode == "cold":
        shell("am", "force-stop", APP)
    else:
        shell("input", "keyevent", 3)
        time.sleep(1)
    args = ["-f", "0x10008000"] if mode == "warm" else []
    result = shell("am", "start", "-W", *args, "-n", APP + "/.MainActivity")
    state = re.search(r"LaunchState:\s*(\w+)", result)
    elapsed = re.search(r"TotalTime:\s*(\d+)", result)
    report(start=mode, state=state[1] if state else "unknown", ms=int(elapsed[1]) if elapsed else None)
    time.sleep(6 if mode != "hot" else 2)


def memory():
    data = shell("dumpsys", "meminfo", APP)
    match = re.search(r"TOTAL PSS:\s*(\d+)", data)
    return int(match[1]) if match else None


def frames(name):
    data = shell("dumpsys", "gfxinfo", APP, "framestats")
    def metric(key):
        value = re.search(key + r":\s*(\d+)", data)
        return int(value[1]) if value else None
    samples = []
    for line in data.splitlines():
        if line.startswith("Flags,"):
            fields = line.split(",")
        if line.startswith("0,") and "fields" in locals():
            row = dict(zip(fields, line.split(",")))
            if row.get("FrameCompleted") and row.get("IntendedVsync"):
                delta = int(row["FrameCompleted"]) - int(row["IntendedVsync"])
                if 0 < delta < 10**11:
                    samples.append(delta)
    report(test=name, frames=metric("Total frames rendered"), slow=metric("Janky frames"),
           ms=[metric(str(p)+"th percentile") for p in (50, 90, 95, 99)],
           sampled=len(samples), frozen=sum(t > 700000000 for t in samples), pss=memory())


def swipe():
    shell("input", "swipe", 540, 1450, 540, 760, 680)


def idle_ticks():
    try:
        return sum(map(int, shell("cat", "/proc/" + shell("pidof", APP) + "/stat").split()[13:15]))
    except (ValueError, subprocess.SubprocessError):
        return None


def measure():
    for trial in range(3):
        start("cold")
        start("warm")
        start("hot")
        labels = [t for t, _ in ui()]
        assert "خانه" in labels, "Home missing"
        report(trial=trial, hero="مشاهده جزئیات" in labels)
        before = idle_ticks()
        time.sleep(5)
        after = idle_ticks()
        report(idle_ticks=after-before if None not in (before, after) else None)
        shell("dumpsys", "gfxinfo", APP, "reset")
        for _ in range(4):
            swipe()
            time.sleep(1)
        frames("scroll")
        shell("dumpsys", "gfxinfo", APP, "reset")
        for x in (810, 630, 450, 270, 90, 990):
            tap(x, 1800)
        frames("tabs")
    shell("am", "force-stop", APP)
    recorder = subprocess.Popen(["adb", "shell", "screenrecord", "--size", "720x1280",
                                 "--time-limit", "75", "/sdcard/filmex.mp4"])
    try:
        time.sleep(1)
        start("cold")
        if choose("مشاهده جزئیات"):
            swipe()
            time.sleep(1)
            shell("input", "swipe", 540, 660, 540, 1500, 620)
            if choose("پخش و انتخاب کیفیت"):
                if not choose("480") and not choose("720"):
                    choose("1080")
                time.sleep(2)
                if "VideoPlayerActivity" in shell("dumpsys", "activity", "top"):
                    shell("input", "keyevent", 4)
                else:
                    shell("input", "keyevent", 4)
            shell("input", "keyevent", 4)
        start("cold")
        swipe()
        tap(810, 1800)
        if choose("فیلترها"):
            shell("input", "keyevent", 4)
        tap(630, 1800)
        tap(450, 1800)
        tap(270, 1800)
        tap(90, 1800)
        if choose("نمایش"):
            shell("input", "keyevent", 4)
        tap(990, 1800)
        swipe()
    finally:
        if recorder.poll() is None:
            subprocess.run(["adb", "shell", "pkill", "-INT", "screenrecord"], check=False)
        recorder.wait(timeout=85)
        subprocess.run(["adb", "pull", "/sdcard/filmex.mp4", str(OUT)], check=False)


def soak():
    start("cold")
    pid = shell("pidof", APP)
    assert pid
    begin = time.monotonic()
    count = 0
    while True:
        seconds = int(time.monotonic() - begin)
        assert shell("pidof", APP) == pid, "Process replaced"
        assert APP in shell("dumpsys", "activity", "top"), "App no longer active"
        report(elapsed=seconds, cycles=count, pss=memory())
        if seconds >= 1800:
            break
        for x in (810, 630, 450, 270, 90, 990):
            tap(x, 1800, 1.4)
        swipe()
        shell("input", "swipe", 540, 760, 540, 1450, 680)
        count += 1
        time.sleep(6)


if __name__ == "__main__":
    measure()
    if "--soak" in sys.argv and variant == "release":
        soak()
