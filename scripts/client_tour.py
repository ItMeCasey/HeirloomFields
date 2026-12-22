"""Runs the dev camera tour in a hidden client: python scripts/client_tour.py. Pictures land in neoforge-26.3/run/screenshots."""
import subprocess
import sys
from pathlib import Path

HOME = Path.home()
MODULE = Path(__file__).resolve().parent.parent / "neoforge-26.3"
gradle = f'"C:\\Program Files\\Git\\usr\\bin\\bash.exe" {HOME.as_posix()}/.claude/tools/gradle-slot.sh ./gradlew runClient --no-daemon -PdevTools ' + " ".join(sys.argv[1:])
subprocess.run(["powershell", "-NoProfile", "-File", str(HOME / ".claude/tools/launch-isolated.ps1"), "-Run", "-Desktop", "FieldsTour",
                "-WorkDir", str(MODULE.parent), "-RunDir", str(MODULE / "run"),
                "-Command", f'cd /d "{MODULE}" && set "HEIRLOOMFIELDS_TOUR=1"&& {gradle}'], check=True)
