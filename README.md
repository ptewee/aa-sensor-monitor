# AA Sensor Monitor

Android app that runs on the **same phone** used for Android Auto. While you are connected to a head unit, it captures filtered **logcat** lines (Gearhead, speed, gear, park brake, driving state) and periodic **`dumpsys activity service com.google.android.projection.gearhead`** snapshots.

## Prerequisites

These are **required** for the workflow this app targets:

1. **Phone is rooted** (e.g. Magisk with `su`). The app uses root to stream logcat and run `dumpsys`. Grant **AA Sensor Monitor** when Magisk prompts (you can restrict the rule to `logcat` and `dumpsys` only).
2. **Android Auto developer mode is enabled** — in **Settings → Connected devices → Android Auto**, tap **Version** 10 times, then open **⋮ → Developer settings**.
3. **Android Auto debug logging is enabled** — in Developer settings, turn on **Force debug log** (wording may be “Enable debug logging”) so Gearhead emits useful sensor-related lines.

Additionally:

- Connect the phone to the head unit (USB or wireless) before or during monitoring.
- Allow **notifications** for the foreground-service indicator (Android 13+).

## Install from release

Download **`aa-sensor-monitor.apk`** from the latest [GitHub release](https://github.com/ptewee/aa-sensor-monitor/releases/latest). Each release page has notes for **that version only** (see [CHANGELOG.md](CHANGELOG.md) and [release-notes/](release-notes/)).

Then install:

```bash
adb install -r aa-sensor-monitor.apk
```

Or install the APK directly on the device (enable “Install unknown apps” for your browser/files app if needed).

## Build from source (Windows)

```powershell
cd aa-sensor-monitor
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat assembleRelease
```

Release APK: `app\build\outputs\apk\release\app-release.apk`

## Use while driving

1. Confirm the three prerequisites above.
2. Connect to the head unit, then open **AA Sensor Monitor** (passenger or while parked).
3. Tap **Start monitoring** and approve root if prompted.
4. Watch **Live hits** and the summary chips; open **Dumpsys** for Gearhead state (~every 20 seconds).
5. After a drive, use **Share session file** to export `files/sessions/*.log`.

**Safety:** Do not use the phone UI while the vehicle is in motion unless a passenger operates it.

## What gets captured

| Source | Content |
|--------|---------|
| Logcat | Lines matching Gearhead / vehicle speed / gear / parking brake / driving & UX restrictions |
| Dumpsys | Full gearhead service dump on a timer (root only) |

Session files are stored on-device under the app’s private storage, not uploaded automatically.

## Release history

| Version | Date | Summary | Notes |
|---------|------|---------|--------|
| [1.0.0](https://github.com/ptewee/aa-sensor-monitor/releases/tag/v1.0.0) | 2026-12-28 | Initial release — logcat filters, dumpsys polling, session export | [v1.0.0.md](release-notes/v1.0.0.md) |

When cutting a new release (e.g. **v2.7.2**), add `release-notes/v2.7.2.md` and a matching row here—do not point GitHub Releases or this table at notes written for an older version.

## License

MIT — see [LICENSE](LICENSE).