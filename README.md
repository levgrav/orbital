# Orbital — Planetary anniversaries

A native Android calendar for birthdays, anniversaries and other events. Local-only; no account or network access needed at runtime.

## Data provenance

Levi Eby, Orbital project, produced the custom two-dimensional data file `de440xy.eph` using `tools/ephemeris/pack.py`. The source measurements and model are from [JPL DE440](https://ssd.jpl.nasa.gov/planets/eph_export.html). Orbital projects the source coefficients onto the J2000 ecliptic and stores them in its own format. The source SPK file and SPICE Toolkit are excluded from this distribution. See [NAIF’s redistribution rules](https://naif.jpl.nasa.gov/naif/rules.html).

## Version 0.6.2

Calendar shows up to three individual celebration dots per day, even when entries share a color. Three dots and **+12** mean 15 celebrations. Select a day to see the full count and list. The screen reader also announces the full count. All three reflect your person and planet filters.

## Version 0.6.1

In **New celebration** or **Edit celebration**, enter eight digits in year, month, day order. For Independence Day, select **Anniversary** and enter **17760704**. Orbital shows Thursday, July 4, 1776. You can also paste `1776-07-04`. **Clear** lets you replace an existing date. **Pick** opens the Android calendar for modern dates.

Years 0001 through 9999 CE use Gregorian rules throughout, including dates before the Gregorian calendar was introduced. There is no automatic conversion from historical local calendars. Use four digits for the year. Historical zone offsets are approximate and an omitted time means midnight in the source zone.

Calendar-aligned Earth anniversaries keep July 4 in the source zone. Astronomical mode uses DE440 where both the starting position and return are available. Outside coverage, including origins before 1550, it uses labeled mean-period estimates. Space cannot show unavailable original positions or progress trails.

## Version 0.6.0

Tap **Share Card** on a celebration in Calendar, Upcoming or Orbits. Edit the name and message in the preview without changing your saved events. Each planet has its own illustration. The number counts that planet's birthdays or anniversaries under the selected calculation method.

The card starts with one celebration. You can add others on the same day in your device's time zone, including events hidden by your current filters. **Just one** returns to the original celebration. A card fits up to 17 celebrations. If your text won't fit, shorten it before sharing.

Orbital renders the preview on your device. **Share** opens the Android chooser with that PNG. No saved dates, times or reminder details are added. The optional [Orbital download link](https://github.com/levgrav/orbital/releases) travels as accompanying text. Some receiving apps may omit it. Temporary images stay in the app cache and Orbital removes images older than a day on the next share.

## Version 0.5.0

The [architecture guide](ARCHITECTURE.md) explains how to add a method, follow state through the five tabs, and verify changes. The [release guide](RELEASE.md) describes the local signing and distribution process. Calculation settings and saved celebrations remain compatible with 0.4.0.

## Version 0.4.0

Tap the method at the top of any tab. The setting applies to all events, charts, countdowns and reminders. Existing installations default to Calendar-aligned. Select Astronomical (JPL) for the previous predictions. The selector compares the same numbered Earth anniversary in the event's original zone. Other screens use device time, which can cross a date boundary.

Calendar-aligned is a convention. Multiply the anniversary number by the planet's mean sidereal period divided by Earth's. Add the whole years to the original local date and time, then interpolate the fractional part over the elapsed time to the next yearly anchor. Both anchors use the original date in its source zone. Feb 29 becomes Feb 28 in common years and returns in leap years. Local clock gaps shift forward and overlaps use the earlier offset. Progress measures elapsed time between celebrations.

Astronomical progress measures longitude. Space always uses JPL positions and orbital arcs, independent of the celebration method. Date-only inputs assume midnight. Future time-zone rules and leap seconds are uncertain. Android may delay notifications.

## Astronomical model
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
