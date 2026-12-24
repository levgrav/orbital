# Orbital 0.7.2 security and SOLID review

Scope covers the 0.7.1 Android app and its build, the static web client within lab/orbital, data packers, local storage, card and calendar handoffs, release artifacts and scoped Git history. This is a defensive code, configuration and artifact review with synthetic verification. GitHub, browser and OS internals, other portfolio apps, private devices, hardware key custody, and third-party receiving apps are outside the assessment. No personal library was required.

## Baseline SOLID assessment

Scores are qualitative judgments of the combined implementation, weighted toward the code that stores, calculates and shares celebrations. A high score means changes have a narrow scope and independent tests.

| Principle | Android | Web | Evidence and target |
| --- | --- | --- | --- |
| Single responsibility | 8/10 | 5/10 | Android separates calculators, application services and screens. SharePng also owns disk housekeeping. Web app.mjs combines storage, downloads, data access, rendering and event flow. Separate the I/O responsibilities. |
| Open/closed | 8/10 | 7/10 | Catalog selection and recurrence strategies extend well. Each new transport, resource or model still needs integration in the UI. Move transport rules and asset metadata into dedicated modules. |
| Liskov substitution | 9/10 | 8/10 | The recurrence contracts and cross-client fixtures exercise both implementations. Empty coverage and failed I/O need explicit tests. Preserve inclusive return and exclusive end conventions. |
| Interface segregation | 9/10 | 7/10 | Android uses small alarm, notifier, store and method contracts. Browser functions reach through broad platform globals. Supply narrow storage, lock and share dependencies. |
| Dependency inversion | 8/10 | 6/10 | Android wires services in OrbitalApplication. Web directly binds persistence and handoff to browser facilities. Inject these at the entry point, verify with fakes and real Chrome. |

## Ordered repair plan and acceptance criteria

1. **High priority, Android distribution.** The published 0.7.1 APK carries the debuggable flag. Retain app ID and certificate, build a non-debuggable release variant with explicit local signing only, reject unsigned or wrong-signer output. Verify the installed package, launch after in-place upgrade, and check fictional events and options. Never release a CI-built APK.
2. **Privacy, Android lifecycle.** Explicitly exclude cloud and device transfers in addition to the existing backup opt-out, disable cleartext networking and limit recent-task thumbnails on supported versions. Redact sensitive notification content on protected lock screens. Move temporary PNG cleanup out of the UI and run it on startup as well as on share. Test file scope, retention, partial writes, real chooser and URI permissions.
3. **Data integrity.** Reject invalid persisted dates, ambiguous/trailing records and invalid body selections before writes. Preserve legacy defaults and old data. Separate web persistence from rendering. Serialize the read/check/write sequence in browsers with Web Locks. Test conflicting saves, bad records and failed storage. Keep the old library intact on failure.
4. **Web privacy and handoff.** Add a restrictive document policy without inline code, referrer suppression, and a top-level-only guard before opening the library. Clear dismissed input state. Keep the preview, PNG and opt-in text in sync. Prevent a native share failure, cancellation or stale completion from triggering an unexpected download. Test native handoff with a stub and actual PNG and calendar downloads.
5. **Data and supply chain.** Verify ephemeris files against pinned digests before web decoding and validate the input DE440 kernel before packing. Pin Actions to verified commits, check wrapper integrity and release metadata, preserve read-only CI. Exercise damaged-data handling and recheck the scientific reference suite.
6. **Paired release.** Run tests, lint, release build and isolated upgrade. Review staged scope, verify no-reply identity, push both revisions and confirm CI. Compare deployed bytes and exercise public Pages with synthetic browser profiles. Verify the public tag, anonymous APK hash, merged manifest, signing certificate and installed package. Retain the previous release for provenance.

## Safeguards and boundaries

- Android requires no runtime network permission. Data lives in the app sandbox and relies on device security. Alarm intents are explicit and immutable. The non-exported provider grants temporary read access only to generated images in its own cache directory. Receiving apps can retain copies. Android controls notification display and delivery.
- The web build has no runtime package manager, account, server-side event database or telemetry. Local storage is readable by other scripts on the same origin and by someone with access to the same browser profile. A page policy cannot isolate sibling pages. Stronger origin isolation would require a separate deployment address and a migration decision. A user-chosen export leaves the sandbox.
- Existing GitHub release files are immutable for this review. Upgrading is required to get the new controls. Signing identity is retained for updates. Changing it would require a separate migration plan.
- The checks are evidence for the versions and execution paths examined. They do not guarantee the absence of security defects.

## Retest and residual risk

- **Distribution.** The packaged manifest in 0.7.1 allowed debugging. This matters on a device with authorized debugging access. It is not evidence of remote access or a breach. The new [release verifier](tools/verify_release.py) rejects that APK. It passed the locally signed 0.7.2 APK, checking its public signer, ID, version, permissions, exported components, backup and network flags, packaged assets and data hashes. The verifier checks the packaged artifact independently of the Gradle configuration.
- **Android.** All 47 unit tests passed. Lint reported zero errors and 13 maintenance warnings about versions, target SDK, resource qualifiers, themed icons and Kotlin extensions. On the API 37 test emulator, an in-place upgrade from the published 0.7.1 preserved three synthetic records, including a 1776 event, JPL mode, eight selected bodies and an Earth reminder. An offline chooser target received the 1080 × 1350 PNG with read access, no write permission and no link when disabled. Stale PNGs are eligible for cleanup after 24 hours on launch or share. There is no scheduled deletion or control of recipient copies.
- **Android limits.** The emulator showed a blank stored thumbnail after returning Home. Android 13+ supports the snapshot opt-out. The launcher can still show the foreground surface when opening Overview directly. Normal screenshots remain available. Backup behavior, lock-screen settings and alarm delivery vary by device. The review did not test OEM migrations, future notification delivery or a physical phone.
- **Web.** The model tests passed 16 baseline rows, eight DE440 references, ten Horizons checks and 1,256 Android boundary comparisons. Negative tests cover invalid data and selections, blocked or full storage, damaged files and share errors. Isolated Chrome sessions exercised concurrent saves, cancelled and stale card handoffs, actual PNG and ICS downloads, both calculation modes and phone-width and desktop layouts. The native web receiver was simulated. No message was sent. Two cooperating tabs use Web Locks when available. A snapshot check alone on older browsers cannot close every race.
- **Supply chain.** The wrapper JAR and distribution checksum matched Gradle's public checksums. The OSV batch check returned no matches for the 96 distinct resolved release runtime Maven coordinates examined. The web app has no third-party runtime packages. This does not cover every developer tool or unpublished advisory. Pattern and filename checks across locally available Git refs found no matching common credentials or private key files in the Android and scoped web histories. Pattern searches can miss secrets. The browser data digests guard against bad or mixed files. A party controlling both deployed code and data could change the digests.
- **Further verification.** Use [the release checklist](RELEASE.md) to compare the anonymously downloaded APK to the local digest and test the public site. Release notes identify both revisions and the exact digest. Keep any real records and signing material out of reports.

## SOLID after the changes

| Principle | Android | Web | What still limits the score |
| --- | --- | --- | --- |
| Single responsibility | 8.5/10 | 7.5/10 | CardCache owns temporary Android files. Web storage, data verification and exports now have separate modules. The browser entry point still coordinates several screens. |
| Open/closed | 8/10 | 8/10 | Adding a transport is localized. A new celestial source still needs catalog, calculation and art integration. |
| Liskov substitution | 9/10 | 9/10 | Real and substitute implementations agree on tested boundaries and error cases. Browser APIs and OS services still differ. |
| Interface segregation | 9/10 | 8/10 | The browser uses small storage, lock, request and handoff contracts. UI rendering still depends on the DOM. |
| Dependency inversion | 8.5/10 | 8/10 | Cache time and browser I/O can be supplied in tests. Some UI functions still construct platform adapters directly. |

A separate web origin would isolate the library from sibling pages. That requires a new URL and a deliberate transfer of local records. Keep the current address and storage key until those choices are made. For future work, split browser screen controllers as their features change and recheck shared fixtures on both platforms.
