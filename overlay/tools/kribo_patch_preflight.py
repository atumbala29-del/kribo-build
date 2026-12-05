#!/usr/bin/env python3
"""Check the top-level patch series on exact upstream preimages, without a Chromium build."""
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
from tempfile import TemporaryDirectory
import re
import subprocess
import urllib.parse
import urllib.request
import time

ROOT = Path(__file__).resolve().parents[1]
PIN = (ROOT / "chromium.pin").read_text().strip()
assert re.fullmatch(r"\d+\.\d+\.\d+\.\d+", PIN), PIN
patches = sorted((ROOT / "patches").glob("*.patch"))
assert patches, "No patches"
paths = set()
introduced = set()
for patch in patches:
    old = None
    for line in patch.read_text(encoding="utf-8").splitlines():
        if line.startswith("--- "):
            old = line[4:].split("\t", 1)[0]
            if old.startswith("a/") and old[2:] not in introduced:
                paths.add(old[2:])
        elif line.startswith("+++ b/") and old == "/dev/null":
            introduced.add(line[6:].split("\t", 1)[0])
        elif line.startswith("rename from "):
            path = line[12:]
            if path not in introduced:
                paths.add(path)
        elif line.startswith("rename to "):
            introduced.add(line[10:])

def download(path, dest):
    if Path(path).is_absolute() or ".." in Path(path).parts:
        raise ValueError(path)
    url = "https://raw.githubusercontent.com/chromium/chromium/" + PIN + "/" + urllib.parse.quote(path)
    for attempt in range(3):
        try:
            with urllib.request.urlopen(url, timeout=40) as response:
                data = response.read()
            out = dest / path
            out.parent.mkdir(parents=True, exist_ok=True)
            out.write_bytes(data)
            return
        except Exception:
            if attempt == 2:
                raise
            time.sleep(2 ** attempt)

with TemporaryDirectory(prefix="kribo-preflight-") as directory:
    dest = Path(directory)
    print(f"Downloading {len(paths)} pinned upstream file preimages", flush=True)
    with ThreadPoolExecutor(max_workers=8) as pool:
        list(pool.map(lambda path: download(path, dest), sorted(paths)))
    subprocess.run(["git", "init", "-q", str(dest)], check=True)
    for patch in patches:
        subprocess.run(["git", "apply", "--check", "--whitespace=nowarn", str(patch)], cwd=dest, check=True)
        subprocess.run(["git", "apply", "--whitespace=nowarn", str(patch)], cwd=dest, check=True)
        print("PASS", patch.name, flush=True)
    assert "KriboNavigationThrottle" in (dest / "chrome/browser/chrome_content_browser_client.cc").read_text()
    assert "kribo_launcher_foreground" in (dest / "chrome/android/BUILD.gn").read_text()
    print(f"PASS: {len(patches)} top-level patches in sequence. Nested DEPS repositories and compilation are not tested.")
