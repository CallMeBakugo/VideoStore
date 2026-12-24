<img src="docs/launcher.png" alt="VideoStore Android launcher icon" width="104" height="104">

# VideoStore

VideoStore downloads video or audio from a link using yt-dlp. The desktop app provides a small PySide6 window for one-off downloads. The native Android app adds a persistent queue so you can keep downloading while using other apps.

## Install on Android

Requires Android 10 or newer and an ARM64 device. Download the signed APK from [GitHub Releases](https://github.com/CallMeBakugo/VideoStore/releases/latest), or paste `https://github.com/CallMeBakugo/VideoStore` into **Add App** in Obtainium to receive updates.

## Queue a download

The Android app is now native Kotlin/Compose, using the pinned
`youtubedl-android` and bundled FFmpeg engine. It supports MP3 conversion,
merged video, a persistent queue, media cards with progress stages, retry and
partial-download recovery, Open/Share, and separate history removal and file
deletion. Shared links prefill the URL; downloading requires a tap. Format
selection and the optional Wi-Fi-only setting are remembered.

Open **Download folders…** to choose separate audio and video destinations with
Android's folder picker. Both default to Downloads/VideoStore and persist across
app/device restarts. Folder changes apply to newly queued work; existing jobs
keep their selected destination. Android may require a subfolder rather than a
storage root. The app retains grants used by queued jobs and saved-file history.

The link field clears as soon as a download is queued. Use **Clear history…**
beside History to remove past entries together. Saved files and active downloads
are kept, as are entries that still need file recovery.

Paste HTTPS links, one per line, to queue them together. Completed downloads
and expanded playlists retain a link digest for duplicate checks. Jobs that
can be retried keep their original links until removed. History uses local
artwork, and thumbnail links stay in memory during active downloads.

Enable **Download full playlists** to expand playlist links into individual jobs.
The queue downloads one item at a time in submission or playlist order. A failed
item leaves later jobs in the queue. Playlist expansion and the child jobs are
journaled together.

The foreground service keeps working when another app is visible, including
when the task is swiped away. Active work holds a timed, renewed partial wake
lock for screen-off transfers/conversion. Android 13+ asks for notification
permission so progress and Cancel can stay visible. Denying notifications does
not block downloading. Force-stop, device shutdown and system/vendor power
restrictions can still interrupt work; unfinished jobs can be resumed on reopen.
These device behaviors still require on-device acceptance testing.

**Upgrading from 0.5.0 or earlier:** Version 0.5.1 uses a new Android signing
key. Finish any active downloads, uninstall the old app once, then install
0.5.1 from the same Obtainium entry. Uninstalling clears the queue, history
and app preferences. Choose your download folders again after installing.

## Build and verify Android

See the [Android release guide](android/RELEASE.md) for SDK requirements and signing variables. Build the signed ARM64 APK with JDK 17 and the local signing setup
(`VIDEOSTORE_SIGNING_CONFIG` can override the signing configuration path):

    android/native/tools/build-release.sh

Output: `android/bin/videostore-0.5.3-arm64-v8a-release.apk`.

Host checks (set `JAVA_HOME` to JDK 17):

    android/native/gradlew -p android/native testDownloadLogic assembleDebug lintDebug
    python android/native/tools/test-engine-options.py
    python android/native/tools/verify-release.py

The engine-options smoke test uses the pinned Python bundle, localhost media,
FFmpeg, and ffprobe. It does not establish Android runtime behavior. See
[device acceptance](android/native/DEVICE-ACCEPTANCE.md) and the
[implementation notes](android/native/IMPLEMENTATION.md) for remaining checks.
The prior Kivy sources remain under `android/app/videostore` as historical code.

## Desktop

    python3 ytdl-box.py

Requires: yt-dlp on PATH, PySide6.

### Desktop controls

- URL field, format dropdown (best video+audio, ≤1080p, ≤720p, mp3,
  best audio), download-folder field with a picker, Download and Clear.
- Downloads run in a worker thread; the progress bar fills live.
- Defaults to ~/Downloads.

### Desktop storage

- No history, no logs, no queue, no memory. Paste, download, close.

## Layout

- `core.py` — pure download logic (yt-dlp subprocess, progress
  parsing, cancel) used by the desktop shell.
- `ytdl-box.py` — the PySide6 shell.

The bar-widget sibling lives in [VideoStoreBar](https://github.com/CallMeBakugo/VideoStoreBar).
