"""Runs the self test on a server with ModJS and scripts/modjs/*.js, which call everything the HeirloomFields global has:
python scripts/modjs_test.py"""
import os
import shutil
import subprocess
import sys
from pathlib import Path

SCRIPTS = Path(__file__).resolve().parent / "modjs"
MODULE = SCRIPTS.parent.parent / "neoforge-26.3"
RUN = MODULE / "run"
# the stations and most benches have worked before the script reloads; one bench breeds after it
HEARD = [f"heard {name}" for name in ("harvest", "bred", "processed")]

folder = RUN / "modjs"
shutil.rmtree(folder, ignore_errors=True)
for kind in ("startup", "server"):
    (folder / f"{kind}_scripts").mkdir(parents=True)
    shutil.copy(SCRIPTS / f"{kind}.js", folder / f"{kind}_scripts" / "heirloomfields_test.js")
(RUN / "eula.txt").write_text("eula=true\n")
(RUN / "server.properties").write_text("online-mode=false\nlevel-type=minecraft\\:flat\nmax-tick-time=-1\nserver-port=0\nserver-ip=127.0.0.1\n")
shutil.rmtree(RUN / "world", ignore_errors=True)
slot = (Path.home() / ".claude/tools/gradle-slot.sh").as_posix()
try:
    out = subprocess.run([r"C:\Program Files\Git\usr\bin\bash.exe", slot, "./gradlew", "runServer", "--no-daemon", "-PdevTools", "-PdevMods=modjs"],
                         cwd=MODULE, env={**os.environ, "MOD_SELFTEST": "1"}, capture_output=True, text=True, encoding="utf-8", errors="replace",
                         stdin=subprocess.DEVNULL, timeout=1800).stdout
finally:
    # later runs without ModJS must not find its folder
    shutil.rmtree(folder, ignore_errors=True)
(MODULE / "build" / "modjs_test.log").write_text(out, encoding="utf-8")
lines = [line[line.index("MODJS-TEST"):] for line in out.splitlines() if "MODJS-TEST" in line]
print("\n".join(lines))
problems = [line for line in lines if " FAIL " in line] + [line for line in out.splitlines() if "SELFTEST FAIL" in line]
problems += [line for line in out.splitlines() if "/ERROR] [modjs" in line]
problems += [f"missing: {want} (load {load})" for load, wanted in ((1, HEARD), (2, HEARD[1:2])) for want in wanted
             if not any(want in line and f"(load {load})" in line for line in lines)]
if "SELFTEST DONE failures=0" not in out:
    problems.append("the self test did not finish without failures")
print("\n".join(problems) if problems else "ModJS test passed")
sys.exit(1 if problems else 0)
