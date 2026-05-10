# Starman Sound

A starlit-sky themed Android music player with a 12-band parametric EQ, up to 150% master gain (with limiter), reverb, bass boost, 3D stereo widening, and a sample-accurate pulsing-starfield visualizer.

Built for personal use on a Moto G with Kotlin, Jetpack Compose, and Media3 (ExoPlayer).

## Architecture

```
ExoPlayer -> StarmanAudioProcessor -> AudioTrack
              |
              +-- 12-band biquad EQ (RBJ peaking, Q=1.4)
              +-- Bass low-shelf @ 120 Hz
              +-- Freeverb (8 LBCF + 4 Allpass, stereo decorrelated)
              +-- M/S widener + Haas delay (3D mode)
              +-- Master gain + look-ahead brick-wall limiter
              +-- FFT tap (1024 pt @ ~50Hz) -> visualizer
```

The whole DSP chain is a single Media3 `AudioProcessor`, which means:

- 16-bit input is converted to float once and back once, for the entire chain (lowest CPU).
- The FFT tap is the last stage before the audio sink, so the visualizer's pulses match exactly what the speaker is playing - no system `Visualizer` lag.
- ExoPlayer still handles all decoding, scrubbing, gapless playback, MediaSession, and lockscreen controls.

## Project layout

```
app/src/main/java/com/starman/sound/
  audio/                     ExoPlayer + DSP
    StarmanAudioProcessor.kt All DSP in one Media3 processor
    StarmanPlayer.kt         ExoPlayer wrapper + StateFlow UI bridge
    MediaPlaybackService.kt  Foreground MediaSessionService
    AudioParams.kt           Live DSP param snapshot
    dsp/                     Biquad / FFT / Limiter primitives
  library/                   MediaStore + Room cache + filters
  ui/
    theme/                   Starlit dark color scheme + typography
    screens/library          Songs/Albums/Artists/Genres + sort + search
    screens/player           Now-playing, scrub bar, visualizer
    screens/equalizer        12 vertical band sliders + presets
    screens/settings         Gain, reverb, bass, 3D, mono, visualizer
    components/              ScrubBar, BandSlider, StarfieldBackground
    visualizer not in own dir; StarfieldVisualizer lives in screens/player
  settings/AudioSettings.kt  DataStore persistence of all DSP params
  di/AppModule.kt            Hilt
```

## Build / install

This project is set up for Android Studio. Open `StarmanSound/` in Android Studio (the same one installed by the setup script), let Gradle sync, then click Run with your phone connected via USB.

### One-time phone setup

1. On the Moto G, open Settings -> About phone.
2. Tap "Build number" seven times until it confirms developer mode is on.
3. Settings -> System -> Developer options -> enable "USB debugging".
4. Plug the phone into the PC and accept the "Allow USB debugging" prompt.

### From Android Studio

1. File -> Open -> select this directory.
2. When prompted, accept the Gradle sync. First sync downloads dependencies (~3-5 min).
3. The toolbar device dropdown should show your Moto G. Click Run (Shift+F10).
4. The debug APK installs and launches. Grant audio permission on first launch; library scan begins automatically.

### From command line (optional)

If you have `JAVA_HOME` pointing at JDK 17+ (the JBR bundled with Android Studio at `C:\Program Files\Android\Android Studio\jbr` works) and `ANDROID_HOME` pointing at the Android SDK:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat assembleDebug
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

## Audio details

- **150% master gain**: pure software gain followed by a 4ms look-ahead brick-wall limiter (-0.3 dBFS ceiling, soft knee). No clipping, unlike `LoudnessEnhancer`.
- **12 bands**: 32, 64, 125, 250, 500, 1k, 2k, 4k, 6.3k, 8k, 12.5k, 16k Hz. Range +-12 dB. Q=1.4.
- **Reverb**: Freeverb-style (8 lowpass-feedback combs + 4 allpass) with Off / Room / Hall / Cathedral presets and a wet mix slider.
- **3D Immersive**: M/S widening with a ~12ms Haas delay on the side channel for headphone depth perception. Plain Wide mode skips the Haas.
- **Mono**: collapses both channels to L+R sum after EQ/reverb.
- **Visualizer FFT**: 1024-point Cooley-Tukey radix-2 with Hann window, taken from the post-DSP signal so what you see is what you hear.

## Library

- Indexes `MediaStore.Audio` on first launch and caches it in Room (`starman.db`).
- A `ContentObserver` rescans automatically when new music is added/removed.
- Filters: search across title/artist/album, plus tabs for Songs / Albums / Artists / Genres.
- Sort: A-Z, Artist, Date Added (download date), Date Modified, Year.

## Dependencies

See [`gradle/libs.versions.toml`](gradle/libs.versions.toml) for the full version catalog. Headline:

- Kotlin 2.0.21, Compose BOM 2024.12.01, Material3 1.3.1
- Media3 (ExoPlayer/Session/Common) 1.5.1
- Room 2.6.1, DataStore 1.1.1
- Hilt 2.52, Coil 2.7.0
- Min SDK 26 (Android 8.0), Target SDK 35

## Personal-use notes

This is a personal build. There's no signing config; debug APKs install fine for personal use but expire after about a year. To rebuild past then, just `./gradlew assembleDebug` again.
