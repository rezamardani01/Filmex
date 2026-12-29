# Reproduce tables and plots with Python 3.10+ and no dependencies.
from pathlib import Path
from statistics import median
import json

root = Path(__file__).resolve().parents[1] / "docs" / "performance"


def read(label):
    return [json.loads(row) for row in (root / f"{label}.jsonl").read_text().splitlines()]


def emit(filename, text):
    (root / filename).write_text(text + "\n", encoding="utf-8")


def box(values):
    return f"{median(values):g} ({min(values):g}–{max(values):g})"


def stats(label, variant):
    data = read(label + "-" + variant)
    assert all(row["variant"] == variant for row in data)
    section = data[:21]  # 3 x 7 records. Later starts are for recording and the soak.
    trials = [section[n:n+7] for n in range(0, 21, 7)]
    for i, t in enumerate(trials):
        assert [x["state"] for x in t[:3]] == ["COLD", "WARM", "HOT"]
        assert t[3]["trial"] == i and t[3]["hero"]
        assert t[5]["test"] == "scroll" and t[6]["test"] == "tabs"
    result = {}
    for i in [0, 1, 2]:
        result[trials[0][i]["start"]] = [t[i]["ms"] for t in trials]
    for i, key in [(5, "scroll"), (6, "tabs")]:
        result[key] = [round(100*t[i]["slow"]/t[i]["frames"], 2) for t in trials]
        result[key+" PSS"] = [t[i]["pss"] for t in trials]
        for j, p in enumerate([50, 90, 95, 99]):
            result[f"{key} P{p}"] = [t[i]["ms"][j] for t in trials]
    return result, trials


def table():
    text = ["# تمام تکرارهای فاز چهارم", "", "بازهٔ داخل پرانتز کمینه و بیشینه است. میانه‌ها روی سه اجرا محاسبه شده‌اند.", ""]
    for variant in ["release", "debug"]:
        (a, before), (b, after) = [stats(x, variant) for x in ["before", "after"]]
        text += ["## "+variant, "", "| معیار | قبل | بعد |", "|---|---:|---:|"]
        for key in a:
            unit = "%" if key in ("scroll", "tabs") else "KB" if "PSS" in key else "ms"
            text.append(f"| {key} ({unit}) | {box(a[key])} | {box(b[key])} |")
        text += ["", f"[دادهٔ قبل](before-{variant}.jsonl) · [دادهٔ بعد](after-{variant}.jsonl)", "",
                 "| نسخه | تکرار | سرد / گرم / داغ (ms) | تغییر تیک CPU در پنج ثانیه |",
                 "|---|---:|---|---:|"]
        for label, series in [("قبل", before), ("بعد", after)]:
            for i, t in enumerate(series, 1):
                times = " / ".join(str(entry["ms"]) for entry in t[:3])
                text.append(f"| {label} | {i} | {times} | {t[4]['idle_ticks']} |")
        text += ["", "| نسخه | تکرار | مسیر | کند / کل | بیش از ۷۰۰ms / معتبر | P50 / P90 / P95 / P99 | PSS KB |",
                 "|---|---:|---|---:|---:|---|---:|"]
        for label, series in [("قبل", before), ("بعد", after)]:
            for i, trial in enumerate(series, 1):
                for f in trial[5:7]:
                    text.append(f"| {label} | {i} | {f['test']} | {f['slow']}/{f['frames']} | "
                                f"{f['frozen']}/{f['sampled']} | {' / '.join(map(str,f['ms']))} | {f['pss']} |")
        text += ["", "![میانه‌های "+variant+"]("+variant+".svg)", ""]
        bars = ['<svg xmlns="http://www.w3.org/2000/svg" width="780" height="412" viewBox="0 0 780 412">',
                '<rect width="780" height="412" rx="14" fill="#121622"/>',
                '<g font-family="sans-serif" fill="#f3f5ff" font-size="16">',
                f'<text x="24" y="33">{variant.upper()}   /   MEDIAN OF THREE</text>',
                '<text x="530" y="33" fill="#a5b3ce">BEFORE</text><text x="650" y="33" fill="#ff6372">AFTER</text>']
        for i, key in enumerate(["cold", "warm", "hot", "scroll", "tabs", "scroll PSS", "scroll P95"]):
            y = 55 + i * 50
            unit = "%" if key in ("scroll", "tabs") else "KB" if "PSS" in key else "ms"
            bars.append(f'<text x="24" y="{y+23}">{key.upper()} ({unit})</text>')
            maximum = 100 if unit == "%" else max(median(a[key]), median(b[key]), 1)
            for value, color in [(median(a[key]), "#a5b3ce"), (median(b[key]), "#ff6372")]:
                w = round(440 * value / maximum)
                bars.append(f'<rect x="200" y="{y}" width="{w}" height="12" rx="3" fill="{color}"/>'
                            f'<text x="{210+w}" y="{y+12}" font-size="14">{value:g}</text>')
                y += 18
        emit(variant+".svg", "\n".join(bars+["</g></svg>"]))
    samples = [v for v in read("after-release") if "elapsed" in v]
    assert samples[-1]["elapsed"] >= 1800
    assert all(a["elapsed"] < b["elapsed"] and a["cycles"] + 1 == b["cycles"]
               for a, b in zip(samples, samples[1:]))
    peak = max(v["pss"] for v in samples)
    points = " ".join(f"{42 + int(v['elapsed']*688/samples[-1]['elapsed'])},{210-int(v['pss']*165/peak)}" for v in samples)
    emit("memory.svg", f'''<svg xmlns="http://www.w3.org/2000/svg" width="780" height="250">
<rect width="780" height="250" rx="14" fill="#121622"/>
<g fill="#f3f5ff" font-family="sans-serif" font-size="15">
<text x="30" y="28">RELEASE PSS (KB)   /   PEAK {peak}   /   {len(samples)} SAMPLES</text>
<path d="M42 45 V210 H730" stroke="#a5b3ce" fill="none"/>
<polyline points="{points}" stroke="#ff6372" fill="none" stroke-width="2.5"/>
<text x="36" y="234">0 min</text><text x="690" y="234">30 min</text></g></svg>''')
    text += ["## حافظه در استفادهٔ پیوسته", "", "![روند حافظه](memory.svg)", "",
             "| زمان واقعی (ثانیه) | دور | PSS KB |", "|---:|---:|---:|"]
    text += [f"| {v['elapsed']} | {v['cycles']} | {v['pss']} |" for v in samples]
    emit("README.md", "\n".join(text))


if __name__ == "__main__":
    table()
