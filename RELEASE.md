# Private Android releases

The v0.3.0 baseline is Android version 0.3 (code 3). Keep com.levieby.orbital and the same local debug signer for in-place updates. The baseline public certificate SHA-256 is a13f1690275cc62e011c80cdff58854b01a8fdbecd925903f3692be7c1ab8b4c. Keep the signing key local and secret.

1. Implement the requested change, add regression tests and increment versionCode and versionName in app/build.gradle.kts.
2. On LegionOfLevi use Android Studio's bundled JBR and the existing Android SDK. Run `.\gradlew.bat testDebugUnitTest assembleDebug`. Verify the APK with SDK Build Tools `apksigner verify --print-certs`. Stop if the certificate differs.
3. Check the target with `adb devices -l`. Use Medium_Phone_API_37.0 and `adb -s <emulator-serial> install -r app/build/outputs/apk/debug/app-debug.apk`. Exercise the feature from the launcher. For visual changes capture an emulator screenshot with fictional data only and share its local path. Never clear data or uninstall to resolve an update conflict. Only update a phone when requested, using its explicit serial.
4. Review the diff, commit and push to main. Confirm levgrav/orbital is private and the remote commit matches the tested source. Create a private GitHub Release tagged vX.Y.Z at that commit with release notes and orbital-X.Y.Z.apk. Keep builds, personal data and credentials out of Git. Public distribution and Play Store submission require separate authorization.
5. Download the asset with authenticated access and compare its SHA-256 to the local APK. Report the release and direct asset links, test and installation status, screenshot path if applicable, and anything unverified. Distinguish reminder scheduling from actual delivery.
