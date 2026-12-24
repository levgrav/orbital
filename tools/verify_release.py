"""Verify the actual APK before distributing it. Reads public certificate metadata only."""

import argparse
import hashlib
import os
from pathlib import Path
import re
import subprocess
from zipfile import ZipFile

APP = "com.levieby.orbital"
SIGNER = "a13f1690275cc62e011c80cdff58854b01a8fdbecd925903f3692be7c1ab8b4c"
ASSETS = {
    "assets/de440xy.eph": "31d0efabd661f51ef87da8d3600bdd3c7ba95def82dca19c278685c9315f19dd",
    "assets/horizons.eph": "5d6bbb3cd53dceb8596d9974cb74407b4f4c7c3d2fda9be262764bf47f679f06",
}
PERMISSIONS = {
    "android.permission.POST_NOTIFICATIONS",
    "android.permission.RECEIVE_BOOT_COMPLETED",
    APP + ".DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION",
}


def require(condition, reason):
    if not condition:
        raise SystemExit(reason)


def run(*args):
    return subprocess.check_output(args, text=True, encoding="utf-8", errors="replace")


def check_manifest(badging, tree):
    require("application-debuggable" not in badging, "Reject debuggable APK")
    require("package: name='" + APP + "'" in badging, "Wrong application ID")
    permissions = set(
        re.findall(r"uses-permission(?:-sdk-\d+)?: name='([^']+)'", badging)
    )
    require(permissions == PERMISSIONS, "Review changed permissions")
    for key in [
        "debuggable",
        "testOnly",
        "usesCleartextTraffic",
        "allowBackup",
        "fullBackupContent",
    ]:
        flag = re.search(r"android:" + key + r"\(.*?\)=\(type 0x12\)(\w+)", tree)
        if key not in ("debuggable", "testOnly"):
            require(flag, "Missing policy: " + key)
        require(not flag or int(flag[1], 16) == 0, "Unexpected flag: " + key)
    require("android:dataExtractionRules(" in tree, "Missing transfer rules")
    exported = set()
    for component in re.split(
        r"(?m)^\s*E: (?:activity|activity-alias|provider|service|receiver) ", tree
    )[1:]:
        attrs = re.split(r"(?m)^\s*E: ", component, maxsplit=1)[0]
        name = re.search(r'android:name\(.*?\)="([^"]+)"', attrs)
        flag = re.search(r"android:exported\(.*?\)=\(type 0x12\)(\w+)", attrs)
        require(name and flag, "Review implicit component visibility")
        if int(flag[1], 16):
            exported.add(name[1])
            if name[1] == "androidx.profileinstaller.ProfileInstallReceiver":
                require(
                    '"android.permission.DUMP"' in attrs,
                    "Unprotected AndroidX receiver",
                )
    require(
        APP + ".MainActivity" in exported
        and exported
        <= {APP + ".MainActivity", "androidx.profileinstaller.ProfileInstallReceiver"},
        "Review exported components",
    )


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("--sha256", help="Expected file digest for a downloaded APK")
    args = parser.parse_args()
    apk = args.apk
    sdk = Path(os.environ["ANDROID_HOME"]) / "build-tools" / "36.0.0"
    exe = ".exe" if os.name == "nt" else ""
    aapt = sdk / ("aapt" + exe)
    badging = run(aapt, "dump", "badging", apk)
    tree = run(aapt, "dump", "xmltree", apk, "AndroidManifest.xml")
    check_manifest(badging, tree)
    gradle = (Path(__file__).resolve().parents[1] / "app/build.gradle.kts").read_text(
        encoding="utf-8"
    )
    for field in ["versionCode", "versionName"]:
        expected = re.search(field + r'\s*=\s*"?([\d.]+)', gradle)[1]
        require(field + "='" + expected + "'" in badging, "Unexpected " + field)
    signer = run(
        Path(os.environ["JAVA_HOME"]) / "bin" / ("java" + exe),
        "-jar",
        sdk / "lib/apksigner.jar",
        "verify",
        "--print-certs",
        apk,
    )
    require(
        re.findall(r"Signer #\d+ certificate SHA-256 digest: (\w+)", signer)
        == [SIGNER],
        "Unexpected signing certificate",
    )
    with ZipFile(apk) as z:
        names = z.namelist()
        require(len(names) == len(set(names)), "Duplicate APK entries")
        require(
            {n for n in names if n.startswith("assets/")}
            == set(ASSETS)
            | {"assets/dexopt/baseline.prof", "assets/dexopt/baseline.profm"},
            "Unexpected assets",
        )
        require(
            not any(
                n.lower().endswith(
                    (
                        ".jks",
                        ".keystore",
                        ".pem",
                        ".p12",
                        ".db",
                        ".csv",
                        ".horizons",
                        ".bsp",
                    )
                )
                or "shared_prefs/" in n
                for n in names
            ),
            "Review packaged files",
        )
        for name, digest in ASSETS.items():
            require(
                hashlib.sha256(z.read(name)).hexdigest() == digest,
                "Unexpected ephemeris",
            )
    actual = hashlib.sha256(apk.read_bytes()).hexdigest()
    require(not args.sha256 or actual == args.sha256.lower(), "APK digest mismatch")
    print("Release manifest, signing certificate and assets verified.", actual)


if __name__ == "__main__":
    main()
