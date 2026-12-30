"""Capture the installed app on the same clean API 34 emulator as the queue tests."""
from pathlib import Path

exec(Path("scripts/capture.py").read_text().split("launch(0.45)")[0])
WIDTH, HEIGHT = 1080, 1920
launch(12)
capture("home")
for title, name in (("فیلم‌ها", "movies"), ("سریال‌ها", "series"), ("تنظیمات", "settings")):
    tap(find(title, bottom=True))
    capture(name, 3)
about = find("دربارهٔ فیلمکس", 1)
if not about:
    scroll(450)
    about = find("دربارهٔ فیلمکس", 2)
tap(about)
capture("about")
