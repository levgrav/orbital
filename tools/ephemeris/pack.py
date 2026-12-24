"""Reproducibly package JPL DE440 ecliptic J2000 xy coefficients.
Data source: https://naif.jpl.nasa.gov/pub/naif/generic_kernels/spk/planets/de440.bsp
Retains all polynomial terms in the two projected coordinates as float64.
Earth center = EMB + geocenter correction. Others use planetary-system barycenters.
"""
from pathlib import Path
from datetime import datetime, timezone, timedelta
import sys, struct, hashlib, math
import numpy as np
sys.path.insert(0, str(Path(__file__).parent / "deps"))
from jplephem.spk import SPK
root = Path(__file__).resolve().parents[2]
source = Path(__file__).with_name("de440.bsp")
with source.open("rb") as raw:
    digest = hashlib.sha256()
    for chunk in iter(lambda: raw.read(1024 * 1024), b""):
        digest.update(chunk)
if digest.hexdigest() != "a4ce9bf9b3282becc9f4b2ac3cebe03a2ae7599981aabd7265fd8482fff7c4b5":
    raise ValueError("Unexpected DE440 kernel checksum")
kernel = SPK.open(str(source))
out = root / "app/src/main/assets/de440xy.eph"
out.parent.mkdir(parents=True, exist_ok=True)
pairs = [(0, x) for x in (1,2,3,4,5,6,7,8,10)] + [(3,399)]
eps = math.radians(84381.448 / 3600)
co, si = math.cos(eps), math.sin(eps)
with out.open("wb") as f:
    f.write(b"ORBE0001")
    f.write(struct.pack("<i", len(pairs)))
    for center, target in pairs:
        seg = kernel[center,target]
        start, step, coeff = seg.load_array()
        assert len(coeff.shape) == 3 and coeff.shape[0] == 3
        xy = np.stack((coeff[0], coeff[1]*co + coeff[2]*si), axis=1).astype("<f8", copy=False)
        n, _, d = xy.shape
        f.write(struct.pack("<iiddii", center,target,start,step,n,d))
        f.write(xy.tobytes(order="C"))
        for index in [0,n//2,n-1]:
            jd = start + (index+0.68)*step
            direct = seg.compute(jd)
            expected = [direct[0],direct[1]*co+direct[2]*si]
            reconstructed = np.polynomial.chebyshev.chebval(0.36,xy[index].T)
            assert np.max(np.abs(np.array(expected)-reconstructed)) < .1, (center,target,expected,reconstructed)
        print(center,target, n,d, flush=True)

def jd(dt):
    # Reference fixtures post-2017: constant TAI-UTC = 37 s,
    # TT-TDB ~ 1.7 ms, well below the 0.25-second fixture tolerance.
    return dt.timestamp()/86400 + 2440587.5 + 69.184/86400

def position(p, dt):
    v = kernel[0,p].compute(jd(dt))-kernel[0,10].compute(jd(dt))
    if p == 3: v += kernel[3,399].compute(jd(dt))
    return np.array([v[0],v[1]*co+v[2]*si])
def angle(p, dt):
    x,y = position(p,dt)
    return math.atan2(y,x)
periods = [87.969,224.701,365.256,686.980,4332.589,10755.699,30685.400,60189.018]
origin=datetime(2020,1,1,12,tzinfo=timezone.utc)
check=datetime(2026,12,22,20,tzinfo=timezone.utc)
fixtures = root / "app/src/test/resources/de440_reference.csv"
fixtures.parent.mkdir(parents=True,exist_ok=True)
with fixtures.open("w", encoding="utf8",newline="") as f:
    f.write("planet,origin,check,xkm,ykm,first_return\n")
    for p,period in enumerate(periods,1):
        a0=angle(p,origin)
        def phase(dt):
            a=(angle(p,dt)-a0)/(2*math.pi)%1
            t=(dt-origin).total_seconds()/(period*86400)
            return a + round(t-a)
        lo=origin+timedelta(days=period*.55)
        hi=origin+timedelta(days=period*1.45)
        assert phase(lo)<1<phase(hi)
        while (hi-lo).total_seconds()>.001:
            m=lo+(hi-lo)/2
            if phase(m)<1: lo=m
            else: hi=m
        x,y=position(p,check)
        f.write(f"{p},{origin.isoformat()},{check.isoformat()},{x:.6f},{y:.6f},{hi.isoformat()}\n")
print("asset size",out.stat().st_size,"source sha256",hashlib.file_digest(source.open("rb"), "sha256").hexdigest(),flush=True)

