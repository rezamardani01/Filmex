"""Query OSV only for public Maven coordinates on the release runtime classpath."""
import json
from pathlib import Path
from urllib.request import Request, urlopen

coords = Path("build/release-coordinates.txt").read_text().splitlines()
if not coords:
    raise SystemExit("Empty dependency graph")
queries = []
for coordinate in coords:
    name, version = coordinate.rsplit(":", 1)
    queries.append({"package": {"ecosystem": "Maven", "name": name}, "version": version})
req = Request("https://api.osv.dev/v1/querybatch", data=json.dumps({"queries": queries}).encode(),
              headers={"Content-Type": "application/json"})
with urlopen(req, timeout=60) as response:
    results = json.load(response)["results"]
findings = []
for coordinate, result in zip(coords, results, strict=True):
    if result.get("next_page_token"):
        raise SystemExit("Incomplete advisory list")
    for vuln in result.get("vulns", []):
        findings.append((coordinate, vuln["id"]))
print(f"OSV: {len(coords)} coordinates, {len(findings)} advisory matches")
for row in findings:
    print(*row)
if findings:
    raise SystemExit("Review advisories before publishing")
