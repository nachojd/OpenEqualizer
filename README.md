# OpenEqualizer

A clean, minimal, open-source **10-band system-wide Android audio equalizer** built with **Kotlin**, **Jetpack Compose**, and Android's **`DynamicsProcessing` DSP API** (Android 9+ / API 28+).

## Features

- **10-Band Graphic Equalizer** (`31 Hz` to `16 kHz`, `-12 dB` to `+12 dB`) with proper geometric cutoff frequencies and a live Bezier frequency-response curve.
- **Zero-Distortion DSP Pipeline**:
  - Clean 10-band Pre-EQ (no aggressive multiband compression artifacts).
  - **Automatic Headroom (Anti-Distortion)**: Dynamically compensates input gain (`-maxPositiveBoost`) so boosting bass or treble never clips `0 dBFS` mastered music.
  - Gentle transparent safety limiter (`-0.5 dB`) and manual **Gain (Preamp)** slider (`-12 dB` to `+6 dB`).
- **Minimal Single-Screen UI**: Spacious horizontal sliders with center-zero fill, tap-to-reset on any dB value, instant flat reset, and live output device indicator (Bluetooth / Headphones / Speaker).
- **Foreground MediaPlayback Service**: Equalizes both the global audio mix (`sessionId = 0`) and app-specific `AudioEffect` sessions (`ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION`).

## Tech Stack

- **Language**: Kotlin 2.0
- **UI**: Jetpack Compose + Material 3 + custom `Canvas` curve & faders
- **Audio DSP**: `android.media.audiofx.DynamicsProcessing` (Pre-EQ + Input Gain + Safety Limiter)
- **Min / Target SDK**: API 28 (Android 9) / API 35 (Android 15/16)

## License

MIT License — see [LICENSE](LICENSE).
