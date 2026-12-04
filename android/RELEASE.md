# VideoStore for Android

The signed Android release is built from the Kotlin project under [native](native/). It runs on ARM64 devices with Android 10 or newer. The APK includes the pinned yt-dlp and FFmpeg engine for audio extraction and video merging.

## Try a development build

Install JDK 17, Android SDK Platform 34 and Build Tools 34.0.0. Set `JAVA_HOME` and `ANDROID_HOME` and run from the repository root.

```sh
android/native/gradlew -p android/native testDownloadLogic assembleDebug lintDebug
```

The APK is written to `android/native/app/build/outputs/apk/debug/`. Use a separate test device or profile for a debug install. The debug and release builds use the same application ID and different signing certificates.

## Produce a signed release

1. Put the signing configuration in a private shell file outside the checkout. Set `VS_KEYSTORE` to the absolute keystore path and supply `VS_KEYSTORE_ALIAS`, `VS_KEYSTORE_PASS` and `VS_KEY_PASS`. Point `VIDEOSTORE_SIGNING_CONFIG` at that file.
2. Run `android/native/tools/build-release.sh`. The signed APK is copied into `android/bin/`.
3. With Python 3, the Android SDK command-line tools and the official signing identity, run `python3 android/native/tools/verify-release.py`. This checks the APK’s package, version, certificate, native libraries and launcher resources and writes the [verification record](native/release-verification.json).
4. Run `python3 android/native/tools/test-engine-options.py` with host FFmpeg and the Gradle cache used for the build. Follow the [device acceptance steps](native/DEVICE-ACCEPTANCE.md) for on-device playback, background downloads and recovery.
5. Attach the verified APK to the matching `v-mobile-` release tag. Obtainium follows the [VideoStore repository](https://github.com/CallMeBakugo/VideoStore).

Version 0.5.1 introduced the current release certificate. Moving from 0.5.0 or earlier requires a one-time reinstall. Finish queued downloads first and select the destination folders again after installation. The [historical 0.3.0 build notes](https://github.com/CallMeBakugo/VideoStore/blob/a9573de/android/RELEASE.md) describe the earlier Python implementation.
