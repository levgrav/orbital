# Orbital — Planetary anniversaries

A native Android calendar for birthdays, anniversaries and other events. Local-only; no account or network access needed at runtime.

## Model
Version 0.3 calculates returns to the original heliocentric longitude in the fixed J2000 ecliptic plane for all eight planets, including Earth. Date-only input uses midnight in the chosen source zone; the input is explicitly marked approximate. Local display follows the phone's time zone. Reminders are best effort with Android's battery scheduling.

Open this directory in Android Studio, sync Gradle, run app on a USB-debugging enabled Android phone (Android 8+). 

## Version 0.2
- Birthday-first entry editor: birthdays and anniversaries use the same calculation model; legacy records are preserved as Other event until classified.
- People/event colors and monthly/day-grouped lists show coinciding milestones.
- Orbit tracker has a common one-year frequency timeline plus individual planetary progress, next milestone, and countdown.


## Version 0.3: JPL ephemeris and solar system map
- Source: NASA/JPL DE440 https://ssd.jpl.nasa.gov/doc/de440_de441.html and https://naif.jpl.nasa.gov/pub/naif/generic_kernels/spk/planets/de440.bsp (source SHA256 a4ce9bf9b3282becc9f4b2ac3cebe03a2ae7599981aabd7265fd8482fff7c4b5).
- The approximately 51 MiB bundled asset retains all float64 Chebyshev terms for two projected ecliptic coordinates, including Earth geocenter offset. Other planets use system barycenters; planet-center offsets are not represented. Available from 1550 through early 2650. The coordinate projection is not a 3D rendering.
- Mean periods identify a revolution and bracket the root; timestamps come from bisection of unwrapped JPL heliocentric longitude. Prediction precision is limited by data, birth time, historic UTC/UT1 conversion, and unknown future leap seconds. A numeric root to milliseconds does not imply physical certainty to milliseconds. Out-of-range estimates are labeled. Earth uses actual orbital return, not a civil calendar date.
- Ephemeris time: leap-second table plus TT/TDB correction (https://naif.jpl.nasa.gov/pub/naif/toolkit_docs/MATLAB/req/time.html); historic delta-T polynomial (https://eclipse.gsfc.nasa.gov/SEcat5/deltatpoly.html).
- Space screen: ecliptic plane top-down, schematic circles vs actual projected distances, birth/current positions, colored trajectory segment, pinch/pan and zoom buttons. Marker sizes exaggerated.
- Reproduce asset and independent fixture via tools/ephemeris/pack.py with source kernel and isolated jplephem dependency. Source kernel and deps are ignored. Test fixture checks 8 positions within 0.25 km and return timestamps within 250 ms of independently evaluated jplephem reference using the same DE440 dataset.
