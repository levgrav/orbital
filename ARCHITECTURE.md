# Orbital 0.5.0 refactor plan

Preserve the 0.4.0 Android application ID, launcher, local preferences, notification identity, signed upgrade path and date semantics. No network permission, account, database migration or additional build module is needed.

## Work sequence and acceptance checks

1. Freeze a 0.4.0 comparison using a fictional leap birthday. Capture next number, instant, previous instant and progress for 16 combinations. Retain the independent jplephem reference. Compare the emulator event payload before and after the update.
2. Separate domain types, recurrence traversal, calendar interpolation and JPL returns. Keep the ephemeris immutable after mapping. Limit the return cache to one engine, keep synchronization short and never cache people. Test interval boundaries and identical behavior across implementations.
3. Move JSON and Android scheduling into adapters. Reject damaged lists as a unit so an edit cannot silently discard an unreadable row. Preserve the old preference keys, legacy defaults, method identifiers, and reminder request code. Exercise failures, selected planets, late delivery and restoration with a fixed clock.
4. Bind dependencies at application startup. Use a lifecycle ViewModel to own persistent state changes and dispatch blocking work. Separate tab content, reusable artwork, dialogs and the Android activity. Run queries off the UI thread and discard stale results. Space always gets the physical model.
5. Run regression tests, lint and an unsigned CI build. Smoke-test the launcher, all five tabs, both settings, reminders and a fictional event on the explicitly selected emulator. Inspect the signed artifact and review the diff before pushing.
6. Publish only the local build to the public prerelease. Verify the downloaded APK digest and tag. Report residual risks and checks which could not run.

## Where changes belong

| Responsibility | Owner | Test |
| --- | --- | --- |
| Calendar anchors and elapsed progress | CalendarAlignedCalculator | CalendarTest |
| Physical longitude and fallback | LongitudeReturns, AstronomicalCalculator | JplTest, OrbitTest |
| Inclusive next, exclusive end and countdown boundaries | Recurrences | ContractTest, BaselineTest |
| Mapping and evaluating DE440 | AssetPositions, JplKernel | JplTest |
| Legacy JSON and guarded edits | EventJson, Preferences, ManageLibrary | LibraryTest |
| Alarm selection and missed reminders | ReminderCoordinator | ReminderTest |
| Filtering, grouping, physical tracks, state changes | DashboardQuery, OrbitalViewModel | DashboardTest |
| Same-day selection, text and card dimensions | CelebrationCards.kt in domain | CelebrationCardsTest |
| Android preview and PNG handoff | CardEditor, CardArtwork, SharePng, CardCache | Emulator chooser and read-only receiver |
| Compose screens and launcher | presentation package and MainActivity | tools/emulator_smoke.py |

The domain package uses Kotlin and Java APIs only. Android adapters live in data. OrbitalApplication wires them together once per process. The activity owns permission prompts and refreshes the ViewModel while visible. Screen-specific controls such as map pan and zoom stay in Compose.

## Adding a calculation

Implement CalculationMethod and register a stable identifier, user-facing label, explanation and Recurrences instance in OrbitalApplication. Extend ContractTest with the new implementation. Its anniversary ordinals must increase strictly and describe successive orbits near the nominal period. The traversal starts near a mean-period estimate, then adjusts in either direction. Keep the IDs CALENDAR and JPL readable for existing devices. When introducing a new kind of result, extend Basis and the precision labels too.

Calendar progress uses elapsed time. Angular progress comes from the physical source while available. At an exact boundary, next includes that anniversary and progress starts a new interval at zero. The JPL cache holds at most 4096 timestamps per calculator and excludes personal fields. SolarTracks has its own physical calculation to keep the map independent of the user's convention.

## Persistence and recovery

The orbital preferences retain events, method and alarm. Only a change to the event list re-encodes events. ManageLibrary serializes edits, launches and broadcasts on workers. A failed decode stops the operation before it can overwrite any rows. Retry reloads disk state. A failed save may require entering the edit again. The app cannot repair a physically lost preference file.

The alarm request code remains 1. Boot, package replacement and app startup restore the next alarm and recover due events up to one day late. Android controls actual delivery. A successful alarm registration does not establish that a notification appeared.

## Verification

Use JDK 21, SDK 37 and the checked-in wrapper. Run `./gradlew testDebugUnitTest lintDebug assembleDebug` or the Windows wrapper. CI builds an unsigned release. Distribute only a non-debuggable APK signed locally and checked using [the release instructions](RELEASE.md).

The fixture orbital040.csv records the unmodified v0.4.0 engine at 2026-12-22T19:00:00Z for a fictional 2000-02-29 07:15 America/Chicago birthday. Columns are method ID, planet, ordinal, next instant, previous instant and progress. Keep this separate from de440_reference.csv, which checks the numerical implementation against jplephem.

For a UI pass, use an unlocked English Medium_Phone_API_37.0 emulator with the debug app and the isolated Nova fixture documented in tools/emulator_smoke.py. Run `python tools/emulator_smoke.py --serial emulator-5554` with the actual emulator serial and adb in PATH. The script refuses other event data. It checks tab labels and writes screenshots to the ignored build/smoke directory. Inspect the images and test reminder delivery separately.
