"""Check the actual packaged manifest and native ABIs before publication."""
import os
import re
import subprocess
import sys
import zipfile

aapt, apk, abi = sys.argv[1:]
badging = subprocess.check_output([aapt, "dump", "badging", apk], text=True)
version = os.environ["FILMEX_VERSION"].removeprefix("v")
code = os.environ["VERSION_CODE"]
allowed = set(open("scripts/release-permissions.txt").read().split())
requested = set(re.findall(r"uses-permission[^:]*: name='([^']+)'", badging))
if not requested or requested - allowed:
    sys.exit(f"Review permissions: {requested - allowed}")
if f"package: name='com.filmex.app' versionCode='{code}' versionName='{version}'" not in badging:
    sys.exit("Unexpected app identity")
if "application-debuggable" in badging or "sdkVersion:'24'" not in badging:
    sys.exit("Unexpected debug flag or minimum SDK")
expected = {"arm64-v8a", "armeabi-v7a", "x86", "x86_64"} if abi == "universal" else {abi}
with zipfile.ZipFile(apk) as archive:
    actual = {name.split("/")[1] for name in archive.namelist() if name.startswith("lib/") and name.endswith(".so")}
    if actual != expected or archive.testzip() is not None:
        sys.exit(f"Invalid APK contents: {actual}")
print(apk, sorted(requested))
