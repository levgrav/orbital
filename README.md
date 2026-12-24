# Orbital — Planetary anniversaries

A native Android calendar for birthdays, anniversaries and other events. Local-only; no account or network access needed at runtime.

## Data provenance

Levi Eby, Orbital project, produced the custom two-dimensional data file `de440xy.eph` using `tools/ephemeris/pack.py`. The source measurements and model are from [JPL DE440](https://ssd.jpl.nasa.gov/planets/eph_export.html). Orbital projects the source coefficients onto the J2000 ecliptic and stores them in its own format. The source SPK file and SPICE Toolkit are excluded from this distribution. See [NAIF’s redistribution rules](https://naif.jpl.nasa.gov/naif/rules.html).

Orbital also uses geometric vectors from [NASA/JPL Horizons](https://ssd.jpl.nasa.gov/horizons/) and reference elements from the [JPL Small-Body Database](https://ssd.jpl.nasa.gov/tools/sbdb_lookup.html). Levi Eby’s Orbital project derives its own two-dimensional samples and celebration dates. NASA and JPL do not endorse the app.

## Version 0.8.2

**Original time zone** pins the device zone and any different saved zone. **Nearby offsets** suggests up to three other UTC offsets, closest first, based on the event's local date and time. Without a complete date, it uses current offsets. It skips offsets already pinned or suggested. Ties favor the same country, its main regional zones where identified by IANA, then distance between representative cities. The reference points come from [IANA zone.tab](https://github.com/eggert/tz/blob/8ddc342da873577625dd56cc5769dc168fc03907/zone.tab). They do not indicate the user's location. No location access is needed. Other cities remain alphabetical. Searching ignores the suggestions and still accepts full IDs. A saved alias keeps its original spelling.

The tilt labels are gone. The graphics retain the angles documented below, including retrograde tilts. Some portraits now lean the opposite way. Either direction works in this illustration because it has no fixed viewpoint. Body-specific stars, Space geometry, event times and reminders are unchanged.

## Version 0.8.1

Open **Choose bodies** to see each portrait's axial tilt. The angle measures spin from the normal to the body's own orbital plane. The illustrations turn counterclockwise on the page, carrying the face, hat and equatorial rings together. Angles over 90° keep the retrograde orientation. These are representative diagrams. They do not predict the apparent pole position from Earth or the Sun on a particular date. Space positions, paths, orbital progress, celebrations and the launcher logo are unchanged.

- The [NASA Planetary Fact Sheet](https://nssdc.gsfc.nasa.gov/planetary/factsheet/) gives obliquity to orbit in degrees. Mercury 0.034°, Venus 177.4°, Earth 23.4°, Mars 25.2°, Jupiter 3.1°, Saturn 26.7°, Uranus 97.8°, Neptune 28.3° and Pluto 119.5°.
- [JPL's Dawn results](https://www.jpl.nasa.gov/news/ice-in-ceres-shadowed-craters-linked-to-tilt-history/) give about 4° for Ceres. [Keller et al. (2015)](https://www.aanda.org/articles/aa/full_html/2015/11/aa25964-15/aa25964-15.html) give 52° for 67P.
- For 9P/Tempel 1, the [JPL orientation kernel](https://naif.jpl.nasa.gov/pub/naif/generic_kernels/pck/pck00011.tpc) gives the positive spin pole at right ascension 255°, declination 64.5° (body 1000093). Rotate that unit vector about x by −23.439291° into the J2000 ecliptic and take the angle to the orbit normal `(sin i sin Ω, −sin i cos Ω, cos i)`. [JPL SBDB](https://ssd-api.jpl.nasa.gov/sbdb.api?sstr=9P&full-prec=true) solution K284/4 at JD 2457480.5 gives inclination 10.473491° and ascending node 68.752687°. This yields about 16° for the illustration.
- Haumea, Makemake, Eris, Halley, Encke and Swift–Tuttle use an upright fallback labeled **Tilt not shown**. We lack a verified, directed spin obliquity for these portraits. Orbital inclination and a satellite's pole are insufficient on their own.

Stable catalog IDs determine the decorative stars on both platforms. Joint cards use the ordered body IDs. Names, dates and messages never seed the star pattern. Compare the shared fixtures in `BodyPortraitTest.kt` and the web `test.mjs` when adding a body. Verify the sideways rings and upside-down hats on both single and joint cards.

## Version 0.8.0

**Birthday** and **Anniversary** are the two event types. Older **Other event** entries open as anniversaries. Their IDs, dates, local times, source zones and reminder choices are preserved. Opening the editor leaves the stored record alone.

Tap **Original time zone** in the event editor. New events start with the system zone, without location permission. A saved event keeps its original zone. Search by city, state, country, a name like Pacific Time, an abbreviation like PST, an offset like GMT+5:45, or a full zone ID. The detected and selected zones appear above the alphabetical list. Choose a place to confirm it or cancel to leave the draft alone. Abbreviations and nearby city names are hints. Check the displayed representative city and zone ID.

The offset reflects the entered date and time. The picker uses midnight when time is blank and current offsets until the date is valid. Clock gaps move forward, overlaps use the earlier occurrence, and historical rules may be approximate. Offsets can differ between devices with different time-zone data.

The design follows [NN/g's time-zone selector research](https://www.nngroup.com/articles/time-zone-selectors/). Both clients share place labels generated from the [public-domain IANA tzdb tables](https://github.com/eggert/tz/tree/8ddc342da873577625dd56cc5769dc168fc03907). The single-territory rows in `zone.tab` preserve country searches even where modern rules coincide. `backward` supplies aliases. To regenerate, run `node tools/zones.mjs <tzdb-directory> <web-lab-orbital-directory>` from the Android root. The generator supplies labels and common search terms only. The operating system or browser supplies the actual rules.

## Version 0.7.2

[Android update](https://github.com/levgrav/orbital/releases/tag/v0.7.2) · [Orbital Web](https://levgrav.github.io/lab/orbital/) · [Security review and repair plan](SECURITY.md)

Install the update over your previous version to keep your events. The Android package now disables debugging, limits backup and lock-screen exposure, and clears old share images at startup and on the next share. Both apps protect invalid saved selections from accidental overwrites. The web app checks data files before use and keeps failed or cancelled native shares from silently downloading a copy.

## Version 0.7.1

In **Space → Schematic**, visible rings run from shortest to longest reference period. For bodies orbiting the Sun, this gives the same order as representative semi-major axis by Kepler’s third law. Ceres now sits between Mars and Jupiter. Selecting an object shows its ring number within the visible set. Equal gaps are a diagram convention. **To scale** still plots projected JPL positions and paths, including eccentric comet orbits.

## Version 0.7.0

[Open Orbital Web](https://levgrav.github.io/lab/orbital/) · [Android prerelease](https://github.com/levgrav/orbital/releases/tag/v0.7.0)

**Choose bodies** starts with the eight planets for both new and existing libraries. Check a category, or open **Choose** to pick individual bodies. Apply your selection across the calendar, Upcoming, Orbits, Space, shared cards and reminders. **Planets only** restores the default. At least one body must stay selected. Temporary calendar filters narrow this selection. A card may include other enabled celebrations on the same local day.

The selection is stored separately from events. Hiding a body pauses its Android reminders without removing the saved choices. Enabling a new body does not subscribe events to new alarms. Use **Orbits** for returns more than a year away. The web app uses calendar exports and stores its own local preferences.

| Added bodies | Bundled Horizons coverage, inclusive UTC years | Sample spacing |
| --- | --- | --- |
| Ceres | 1601–2499 | 16 days |
| Pluto, Haumea, Makemake, Eris | 1601–2499 | 64 days |
| 1P/Halley, 109P/Swift–Tuttle | 1900–2150 | 2 and 3 days respectively |
| 2P/Encke, 67P/Churyumov–Gerasimenko, 9P/Tempel 1 | 1960–2100 | 1, 4 and 4 days respectively |

**Calendar-aligned** uses the existing source-zone anniversary interpolation. Each new body uses its fixed SBDB osculating period divided by 365.256 days. This is a calendar convention. The period can change with the orbit solution and epoch.

**Astronomical (JPL)** keeps DE440 unchanged for the eight planets. For the ten optional bodies, the solver interpolates geometric heliocentric J2000 ecliptic x and y using cubic Hermite interpolation with sampled velocities. Pluto uses the Pluto system barycenter. Directed longitude counts full turns even for retrograde Halley and Swift–Tuttle. The solver bisects each return to the starting longitude. These **Horizons estimates** can differ from dates of closest approach to the Sun. Comet encounters and outgassing make remote predictions particularly uncertain. Coverage describes available samples, not a guarantee of accuracy.

With an uncovered starting date the app counts fixed periods from the event. After the last covered return it counts from that crossing where possible. These dates are labeled **Mean estimate**. Space only draws available positions and arcs, independent of celebration mode. Neither missing tracks nor past or future civil clock rules can be inferred from a period.

### Rebuilding the optional data

See [catalog.json](tools/ephemeris/catalog.json) for SBDB identifiers, orbit solution IDs, epochs in Julian days, periods in days, directions, targets, sampling steps and supported years. The packer makes serial [SBDB](https://ssd-api.jpl.nasa.gov/doc/sbdb.html) and [Horizons](https://ssd-api.jpl.nasa.gov/doc/horizons.html) API requests, with geometric vectors relative to the Sun in TDB and padding outside the displayed years. Run from the Android repository root with Python 3.

```sh
python tools/ephemeris/pack_horizons.py build/catalog070
python tools/ephemeris/horizons_fixtures.py build/catalog070
```

Keep the raw cache under the ignored build directory. Use a fresh directory for updated solutions. Live JPL solutions can change, so check each identity, solution and period before replacing either platform’s files. The v0.7.0 derived `horizons.eph` is 7,811,968 bytes with SHA-256 `5d6bbb3cd53dceb8596d9974cb74407b4f4c7c3d2fda9be262764bf47f679f06`. Android bundles it offline. Web loads it on demand when small bodies are selected.

The independent fixture uses raw samples for a starting bracket and separate direct Horizons point queries for Newton corrections. Both platforms check all ten starting positions and first returns, including Eris from July 4, 1776. The tolerances of 100 km and 120 seconds test agreement with these samples, not real-world prediction uncertainty. Both platforms also check calendar dates, coverage edges and monotonic returns.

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
