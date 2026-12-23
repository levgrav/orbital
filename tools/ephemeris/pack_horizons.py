"""Pack cached NASA/JPL SBDB elements and Horizons vectors for the opt-in catalog."""

import datetime
import hashlib
import json
import math
import re
import struct
import sys
import time
import urllib.parse
import urllib.request
from pathlib import Path

out = Path(sys.argv[1]) if len(sys.argv) > 1 else Path("build/catalog070")
out.mkdir(parents=True, exist_ok=True)


def get(api, **args):
    base = (
        "https://ssd.jpl.nasa.gov/api/horizons.api?"
        if api == "h"
        else "https://ssd-api.jpl.nasa.gov/sbdb.api?"
    )
    url = base + urllib.parse.urlencode(args)
    for i in range(3):
        try:
            with urllib.request.urlopen(url, timeout=95) as f:
                a = json.load(f)
                return a
        except Exception as e:
            print(e, flush=True)
            time.sleep(2)
    raise RuntimeError(url)


def vec(id, start, stop, step):
    return get(
        "h",
        format="json",
        **{
            k: "'" + str(v) + "'"
            for k, v in dict(
                COMMAND=id,
                EPHEM_TYPE="VECTORS",
                CENTER="500@10",
                START_TIME=start,
                STOP_TIME=stop,
                STEP_SIZE=step,
                OUT_UNITS="KM-S",
                VEC_TABLE="2",
                VEC_CORR="NONE",
                CSV_FORMAT="YES",
                VEC_LABELS="NO",
                REF_PLANE="ECLIPTIC",
                REF_SYSTEM="ICRF",
                OBJ_DATA="YES",
            ).items()
        },
    )["result"]


# key, title, id, identification string, color, step days, start, last year
targets = [
    ("CERES", "Ceres", "1;", "1 Ceres", "b4b7d9", 16, 1601, 2499),
    ("PLUTO", "Pluto", "9", "Pluto Barycenter", "eeb996", 64, 1601, 2499),
    ("HAUMEA", "Haumea", "136108;", "136108 Haumea", "b1dcff", 64, 1601, 2499),
    ("MAKEMAKE", "Makemake", "136472;", "136472 Makemake", "ef9482", 64, 1601, 2499),
    ("ERIS", "Eris", "136199;", "136199 Eris", "dfccf9", 64, 1601, 2499),
    ("HALLEY", "Halley", "90000030;", "1P/Halley", "78e3cd", 2, 1900, 2150),
    ("ENCKE", "Encke", "90000091;", "2P/Encke", "ffd785", 1, 1960, 2100),
    (
        "CHURYUMOV",
        "67P",
        "90000703;",
        "67P/Churyumov-Gerasimenko",
        "9abdf9",
        4,
        1960,
        2100,
    ),
    ("TEMPEL", "Tempel 1", "90000192;", "9P/Tempel 1", "ff9fb7", 4, 1960, 2100),
    (
        "SWIFT_TUTTLE",
        "Swift–Tuttle",
        "90000985;",
        "109P/Swift-Tuttle",
        "c4abff",
        3,
        1900,
        2150,
    ),
]


def row(line):
    jd, _, x, y, z, vx, vy, *_ = line.split(",")
    return tuple(map(float, (jd, x, y, vx, vy)))


def download(target, index):
    key, name, id, label, color, step, lo, hi = target
    code = label.split()[0].split("/")[0] if id != "9" else "134340"
    file = out / ((code if id != "9" else "pluto") + ".json")
    if not file.exists():
        file.write_text(json.dumps(get("s", sstr=code, **{"full-prec": "true"})))
    meta = json.loads(file.read_text())
    assert (
        meta["object"]["des"] == code
        and (label if id != "9" else "Pluto") in meta["object"]["fullname"]
    )
    solution = meta["orbit"]["orbit_id"]
    elements = {e["name"]: e for e in meta["orbit"]["elements"]}
    assert elements["per"]["units"] == "d"
    direction = -1 if float(elements["i"]["value"]) > 90 else 1
    period = elements["per"]["value"]
    start = datetime.date(lo - 1, 9, 1)
    stop = datetime.date(hi + 1, 5, 1)
    # Serial requests per JPL API fair use. Cache raw tables outside the repository.
    path = out / (key + ".horizons")
    if not path.exists():
        result = vec(id, start, stop, f"{step} d")
        if "$$SOE" not in result:
            raise ValueError(result[-350:])
        path.write_text(result, encoding="utf8")
    result = path.read_text(encoding="utf8")
    desc = re.search("Target body name: (.*)", result).group(1)
    assert label in desc and (id == "9" or "JPL#" + solution + "}" in desc), desc
    assert "Center body name: Sun (10)" in result and "Ecliptic of J2000" in result
    lines = result.split("$$SOE")[1].split("$$EOE")[0].strip().splitlines()
    assert len(lines) == (stop - start).days // step + 1
    jd0 = row(lines[0])[0]
    assert jd0 == 2440587.5 + (start - datetime.date(1970, 1, 1)).days
    payload = bytearray(struct.pack("<iiiid", index, direction, step, len(lines), jd0))
    last = None
    for j, line in enumerate(lines):
        jd, x, y, vx, vy = row(line)
        assert jd == jd0 + j * step and (x * vy - y * vx) * direction > 0
        turn = direction * math.atan2(y, x) / math.tau
        if last is not None:
            turn += round(last - turn)
            assert 0 < turn - last < 0.1, (key, turn, last)
        last = turn
        payload += struct.pack("<5d", x, y, vx * 86400 * step, vy * 86400 * step, turn)
    entry = dict(
        id=key,
        title=name,
        label=label,
        command=id,
        color="#" + color,
        period=float(period),
        direction=direction,
        first=lo,
        last=hi,
        step=step,
        solution=solution,
        epoch=meta["orbit"]["epoch"],
        sbdb=code,
    )
    print(name, desc, lo, hi, len(payload), flush=True)
    return payload, entry


def pack():
    payload = bytearray(b"ORBH0001")
    catalog = []
    for i, target in enumerate(targets):
        try:
            data, entry = download(target, 8 + i)
            payload += data
            catalog.append(entry)
        except Exception as e:
            print(target[0], "ERROR", repr(e), flush=True)
    if len(catalog) != len(targets):
        raise RuntimeError("Incomplete catalog, no output written")
    (out / "horizons.eph").write_bytes(payload)
    (out / "catalog.json").write_text(
        json.dumps(catalog, indent=2, ensure_ascii=False), encoding="utf8"
    )
    print(len(payload), hashlib.sha256(payload).hexdigest())


if __name__ == "__main__":
    pack()
