# OpenEqualizer

An open-source, **10-band system-wide Android audio equalizer** inspired by FxSound, built with **Kotlin**, **Jetpack Compose**, and Android's **`DynamicsProcessing` DSP API** (Android 9+ / API 28+).

## Features

- **10-Band Graphic Equalizer** (`31 Hz` to `16 kHz`, `-12 dB` to `+12 dB`) with a live Bezier frequency-response curve.
- **FxSound-Inspired Studio Controls**:
  - **Bass Boost**: Musical sub-bass and low-end contour (`31–125 Hz`).
  - **Clarity**: Upper-mid and treble presence (`2–16 kHz`) for crisp vocals and instruments.
  - **Dynamic Boost (MBC)**: 3-band multiband compressor for fuller body and punch.
  - **Preamp & Soft Limiter**: Master gain stage with `-1.0 dB` anti-clipping limiter.
- **Auto-Profiles by Output Device**: Automatically switches presets when connecting **Bluetooth** (car stereo / BT earbuds), **Wired/USB Headphones**, or **Phone Speaker** via `AudioDeviceCallback`.
- **Foreground MediaPlayback Service**: Captures both the global audio mix (`sessionId = 0`) and app-specific `AudioEffect` sessions (`ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION`) so music stays equalized in the background.
- **Built-in & Custom Presets**: Includes *FxSound Classic*, *Auto Bluetooth*, *Auriculares Studio*, *Bass Boost*, *Vocal & Podcast*, *Rock / Metal*, *Electrónica / EDM*, *Flat*, plus custom user-saved presets.

## Tech Stack

- **Language**: Kotlin 2.0
- **UI**: Jetpack Compose + Material 3 + custom `Canvas` faders & frequency curve
- **Audio DSP**: `android.media.audiofx.DynamicsProcessing` (Pre-EQ, 3-band MBC, Limiter)
- **Min / Target SDK**: API 28 (Android 9) / API 35 (Android 15/16)
- **CI/CD**: GitHub Actions workflow to run unit tests and build the APK automatically

## Building the APK

### Option 1: GitHub Actions (Recommended)
Push this repository to GitHub. The workflow in `.github/workflows/build-apk.yml` automatically runs unit tests and builds `OpenEqualizer-debug.apk`, available under **Actions → Artifacts**.

### Option 2: Android Studio / Local Gradle
```bash
gradle testDebugUnitTest assembleDebug
```
The output APK will be at `app/build/outputs/apk/debug/app-debug.apk`.

## License

MIT License — see [LICENSE](LICENSE).
