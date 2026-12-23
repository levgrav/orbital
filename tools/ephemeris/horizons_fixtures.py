"""Verify first returns using direct JPL point queries after pack_horizons.py.
Reuse its cached raw vectors only to find an initial bracket. No app code or
packed data is used. Run from the same directory with the same output path.
"""

import datetime as dt
import json
import math

from pack_horizons import get, out, targets


def direct(id, jd):
    h = get(
        "h",
        format="json",
        COMMAND=f"'{id}'",
        CENTER="'500@10'",
        EPHEM_TYPE="'VECTORS'",
        TLIST="'%.9f'" % jd,
        OUT_UNITS="'KM-S'",
        VEC_TABLE="'2'",
        CSV_FORMAT="'YES'",
        REF_PLANE="'ECLIPTIC'",
        VEC_LABELS="'NO'",
        VEC_CORR="'NONE'",
    )["result"]
    if "$$SOE" not in h:
        raise ValueError(h[-350:])
    _, _, x, y, _, vx, vy, *_ = h.split("$$SOE")[1].split("$$EOE")[0].strip().split(",")
    return tuple(map(float, (x, y, vx, vy)))


def first(id, key, epoch, dir):
    # Newton steps from independent Horizons point queries. Only bracket with raw samples.
    x, y, _, _ = direct(id, epoch)
    phase = dir * math.atan2(y, x)
    last = phase
    lines = (
        (out / (key + ".horizons"))
        .read_text()
        .split("$$SOE")[1]
        .split("$$EOE")[0]
        .strip()
        .splitlines()
    )
    for line in lines:
        jd, _, ax, ay, *_ = line.split(",")
        if float(jd) <= epoch:
            continue
        raw = dir * math.atan2(float(ay), float(ax))
        turn = raw + math.tau * round((last - raw) / math.tau)
        if turn >= phase + math.tau:
            break
        last = turn
    else:
        raise ValueError("missing crossing")
    t = float(jd)
    for i in range(6):
        a, b, vx, vy = direct(id, t)
        delta = (
            math.atan2(x * b - y * a, x * a + y * b)
            * (a * a + b * b)
            / (a * vy - b * vx)
        )
        if abs(delta) < 0.002:
            break
        t -= delta / 86400
    assert abs(delta) < 0.002
    return x, y, t


rows = ["id,date,xKm,yKm,calendarFirstMs,horizonsFirstMs"]
for key, name, id, label, c, s, lo, hi in targets:
    rec = next(
        r
        for r in json.loads((out / "catalog.json").read_text(encoding="utf8"))
        if r["id"] == key
    )
    start = (
        dt.datetime(1776, 7, 4, 12) if key == "ERIS" else dt.datetime(2000, 1, 1, 12)
    )
    epoch = dt.datetime(1970, 1, 1)
    y = 1776 + 6.5 / 12 - 1700
    dt0 = (
        8.83 + 0.1603 * y - 0.0059285 * y * y + 0.00013336 * y**3 - y**4 / 1174000
        if key == "ERIS"
        else 64.184
    )
    origin = 2440587.5 + ((start - epoch).total_seconds() + dt0) / 86400
    x, y, firstJD = first(id, key, origin, rec["direction"])
    seconds = (firstJD - 2440587.5) * 86400
    leaps = sum(
        seconds > (dt.datetime(y, m, 1) - epoch).total_seconds()
        for y, m in [(2006, 1), (2009, 1), (2012, 7), (2015, 7), (2017, 1)]
    )
    t = round((seconds - 64.184 - leaps) * 1000)
    years = rec["period"] / 365.256
    a = start.replace(year=start.year + int(years))
    b = a.replace(year=a.year + 1)
    aligned = round(
        ((a - epoch) + (b - a) * (years - int(years))).total_seconds() * 1000
    )
    rows.append(f"{key},{start.date()},{x},{y},{aligned},{t}")
    print(rows[-1], flush=True)
(out / "horizons-reference.csv").write_text("\n".join(rows) + "\n", encoding="utf8")
