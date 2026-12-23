"""Runs the headless self test of one or more builds, one after another, on a server bound to 127.0.0.1:
python scripts/selftest.py neoforge-26.3 [fabric-1.20.1 ...] [--mods modjs,jade]
The server's full output is kept in <build>/build/selftest.log."""
import os
import shutil
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
PORT = 8781
BASH = r"C:\Program Files\Git\usr\bin\bash.exe"
SLOT = (Path.home() / ".claude/tools/gradle-slot.sh").as_posix()


def run(target, mods, extra_env=None):
    module = ROOT / target
    folder = module / "run"
    folder.mkdir(exist_ok=True)
    (folder / "eula.txt").write_text("eula=true\n")
    (folder / "server.properties").write_text(
        f"online-mode=false\nlevel-type=minecraft\\:flat\nmax-tick-time=-1\nserver-port={PORT}\nserver-ip=127.0.0.1\n")
    shutil.rmtree(folder / "world", ignore_errors=True)
    command = [BASH, SLOT, "./gradlew", "runServer", "--no-daemon", "-PdevTools"]
    if mods:
        command.append("-PdevMods=" + mods)
    env = {**os.environ, "MOD_SELFTEST": "1", **(extra_env or {})}
    log = module / "build" / "selftest.log"
    log.parent.mkdir(exist_ok=True)
    with log.open("w", encoding="utf-8", errors="replace") as out:
        try:
            subprocess.run(command, cwd=module, env=env, stdin=subprocess.DEVNULL, stdout=out, stderr=subprocess.STDOUT, timeout=2400)
        except subprocess.TimeoutExpired:
            print(target, "timed out")
    return log.read_text(encoding="utf-8", errors="replace")


def main():
    args = sys.argv[1:]
    mods = ""
    if "--mods" in args:
        at = args.index("--mods")
        mods = args[at + 1]
        del args[at:at + 2]
    failed = []
    for target in args:
        text = run(target, mods)
        lines = [line for line in text.splitlines() if "SELFTEST" in line]
        fails = [line for line in lines if "SELFTEST FAIL" in line]
        done = [line for line in lines if "SELFTEST DONE" in line]
        passed = sum("SELFTEST PASS" in line for line in lines)
        ok = bool(done) and "failures=0" in done[-1] and not fails
        print(f"{target}: {'PASS' if ok else 'FAIL'} ({passed} passed, {len(fails)} failed)")
        print("\n".join(fails[:20]))
        if not done:
            print("\n".join(text.splitlines()[-30:]))
        if not ok:
            failed.append(target)
    sys.exit(1 if failed else 0)


if __name__ == "__main__":
    main()
