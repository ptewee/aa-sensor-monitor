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

## Releases

Each version has **its own** highlights in the repo and on GitHub—e.g. [v1.0.0](releases/v1.0.0.md) documents only what shipped in 1.0.0, not a prior or later tag.

| Version | Notes | APK |
|---------|--------|-----|
| **v1.0.0** | [releases/v1.0.0.md](releases/v1.0.0.md) | [GitHub Release](https://github.com/ptewee/aa-sensor-monitor/releases/tag/v1.0.0) |

See [CHANGELOG.md](CHANGELOG.md) for a short index; [releases/README.md](releases/README.md) explains how to add the next version (`releases/vX.Y.Z.md` + tag `vX.Y.Z`).

**Latest:** [github.com/ptewee/aa-sensor-monitor/releases/latest](https://github.com/ptewee/aa-sensor-monitor/releases/latest)

## Install from release

Download **`aa-sensor-monitor.apk`** from the [latest GitHub release](https://github.com/ptewee/aa-sensor-monitor/releases/latest) (or a specific version from the table above), then:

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

## License

MIT — see [LICENSE](LICENSE).