"""Same-device, non-production comparison, exclusively on the disposable CI AVD."""
import hashlib
import subprocess as sp
from pathlib import Path
import json
import re
import time

app = "com.filmex.app"
out = Path("build/next")
old = Path("build/previous.apk")
sp.run(["curl","-fsSL","--retry","3","-o",str(old),
        "https://github.com/rezamardani01/Filmex/releases/download/v1.0.5/Filmex-universal.apk"], check=True)
assert hashlib.sha256(old.read_bytes()).hexdigest() == "b09ce27f02da351e4d43f32c80decbd6852f7a391f9599b5567dea20ca95a71d"
new = next(Path("app/build/outputs/apk/release").glob("*.apk"))

def shell(*args):
    return sp.check_output(["adb","shell",*args],timeout=100).decode()

def sample(regex, text):
    return int(re.search(regex, text)[1])

for label, package in (("public",old), ("candidate",new)):
    sp.run(["adb","install",str(package)],check=True)
    for trial in range(3):
        shell("am","force-stop",app)
        result = shell("am","start","-W","-n",app+"/.MainActivity")
        elapsed = sample(r"TotalTime:\s*(\d+)",result)
        time.sleep(10)
        assert shell("pidof",app).strip()
        if trial == 1:
            (out/(label+".png")).write_bytes(sp.check_output(["adb","exec-out","screencap","-p"]))
        def ticks():
            pid = shell("pidof",app).strip().split()[0]
            try:
                return sum(map(int, shell("cat","/proc/"+pid+"/stat").split()[13:15]))
            except sp.CalledProcessError:
                return None
        before = ticks()
        shell("dumpsys","gfxinfo",app,"reset")
        for _ in range(5):
            shell("input","swipe","540","1490","540","510","430")
        time.sleep(1)
        gfx = shell("dumpsys","gfxinfo",app)
        after = ticks()
        mem = shell("dumpsys","meminfo",app)
        if trial == 1:
            # Capture only after sampling to keep screenshot overhead out of the measured scroll.
            (out/(label+"-scrolled.png")).write_bytes(sp.check_output(["adb","exec-out","screencap","-p"]))
        results = dict(variant=label, cpu_ticks=after-before if before and after else None, trial=trial, bytes=package.stat().st_size, cold_ms=elapsed,
                       pss_kb=sample(r"TOTAL PSS:\s*(\d+)",mem), frames=sample(r"Total frames rendered:\s*(\d+)",gfx),
                       slow=sample(r"Janky frames:\s*(\d+)",gfx), p95_ms=sample(r"95th percentile:\s*(\d+)",gfx))
        print("MEASURE",json.dumps(results),flush=True)
        with (out/"samples.jsonl").open("a") as f:
            print(json.dumps(results),file=f)
    if label == "public":
        sp.run(["adb","uninstall",app],check=True)
    else:
        sp.run(["adb","install","-r",str(package)],check=True)
