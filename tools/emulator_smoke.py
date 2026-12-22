"""Launcher and tab checks for an English-language emulator containing only fictional Nova."""
import argparse
import json
from pathlib import Path
import re
import subprocess
import time
from xml.etree import ElementTree

PACKAGE = "com.levieby.orbital"
AVD = "Medium_Phone_API_37.0"
OUTPUT = Path(__file__).resolve().parents[1] / "build" / "smoke"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--adb", default="adb")
    parser.add_argument("--serial", required=True)
    args = parser.parse_args()
    if not re.fullmatch("emulator-[0-9]+", args.serial):
        raise SystemExit("Use an explicit emulator serial")

    def adb(*command):
        return subprocess.check_output([args.adb, "-s", args.serial, *command], timeout=30)

    if adb("emu", "avd", "name").decode().splitlines()[0] != AVD:
        raise SystemExit("Wrong AVD")
    prefs = ElementTree.fromstring(adb("shell", "run-as", PACKAGE, "cat", "shared_prefs/orbital.xml"))
    events = json.loads(prefs.findtext("./string[@name='events']", "[]"))
    if events != [dict(id="nova040", name="Nova", date="2024-01-01", time="00:00",
                       zone="America/Chicago", reminders=["EARTH"], kind="BIRTHDAY")]:
        raise SystemExit("Run only with the documented Nova fixture")

    def wait_for(label):
        for _ in range(4):
            time.sleep(0.5)
            dump = adb("exec-out", "uiautomator", "dump", "/dev/tty")
            end = dump.find(b"</hierarchy>")
            if end < 0:
                continue
            root = ElementTree.fromstring(dump[:end + len(b"</hierarchy>")])
            for node in root.iter("node"):
                if node.get("package") == PACKAGE and node.get("text") == label:
                    return node
        raise RuntimeError("Missing Orbital label " + label)

    def tap(label):
        box = wait_for(label).get("bounds")
        x, y, right, bottom = map(int, re.findall(r"\d+", box))
        adb("shell", "input", "tap", str((x + right) // 2), str((y + bottom) // 2))

    OUTPUT.mkdir(parents=True, exist_ok=True)
    adb("shell", "input", "keyevent", "KEYCODE_WAKEUP")
    adb("shell", "wm", "dismiss-keyguard")
    adb("shell", "am", "start", "-W", "-a", "android.intent.action.MAIN",
        "-c", "android.intent.category.LAUNCHER", "-n", PACKAGE + "/.MainActivity")
    for tab, title in [
        ("Calendar", "The universe is celebrating!"),
        ("Upcoming", "The next 12 months"),
        ("Orbits", "A year of celebrations"),
        ("People", "Your constellation"),
        ("Space", "The solar system"),
    ]:
        tap(tab)
        wait_for(title)
        (OUTPUT / (tab + ".png")).write_bytes(adb("exec-out", "screencap", "-p"))
        print(tab, "OK", flush=True)
    tap("At birth / event")
    tap("To scale")
    wait_for("Reset")
    tap("Today")
    tap("Schematic")
    tap("Calendar")


if __name__ == "__main__":
    main()
