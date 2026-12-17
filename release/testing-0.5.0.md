# Scroll Timer 0.5.0 checks

## Instagram playback

Four 12-second measurements used the same public Reel in Instagram 459.0.0.47.68 on an Android 16 emulator at 1080 × 2400 and 60 Hz. Each run allowed about three seconds for the viewer to settle. The signed app stayed installed and its accessibility permission stayed granted. Turning **Tracking** off removes the timer and disables the service’s event subscriptions. Digit animation was off throughout. The test checked overlay visibility repeatedly and returned to Scroll Timer between runs.

| Run | Tracking | Instagram frames/s | 95th percentile gap (ms) | Gaps ≥50 ms | Instagram CPU | Timer CPU | Timer PSS (MiB) |
| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: |
| 1 | Off | 59.96 | 21.03 | 0 | 37.54% | 0.00% | 29.1 |
| 2 | On | 59.97 | 21.49 | 0 | 33.39% | 1.58% | 34.5 |
| 3 | On | 59.90 | 21.04 | 0 | 37.30% | 1.25% | 34.6 |
| 4 | Off | 59.92 | 21.46 | 0 | 27.55% | 0.17% | 34.3 |

Instagram averaged **59.94 frames/s with tracking off** and **59.94 with tracking on**. Scroll Timer averaged 1.42% of one virtual CPU core while tracking. Memory figures include the app’s share of shared pages and can change as Android reclaims or caches data.

The frame count uses distinct [SurfaceFlinger presentation timestamps](https://android.googlesource.com/platform/frameworks/native/+/refs/heads/main/services/surfaceflinger/FrameTracker.cpp) for Instagram’s active app surface. It measures how often Android displayed an updated app frame. The underlying video can have a different frame rate. CPU uses each main process’s user and system time divided by elapsed time, where 100% represents one virtual core. PSS is the process’s proportional memory usage at the end of each run.

This is a short playback comparison. It cannot establish the effect on rapid swipes, battery life, a 120 Hz display, or the Galaxy S25+. Repeating the same Reel can warm the cache.

## Layout and tracking

A separate Android 16 emulator ran Scroll Timer against a simulated viewer. The test changed the logical resolution, density, orientation and text scale with Android’s display settings. Each row passed checks for safe bounds, horizontal centring inside those bounds, vertical position and touch pass-through flags. The position was 64 dp and the timer size was 16 sp. The final check repeated the starting phone profile after resizing.

| Display pixels | Density (dpi) | Text scale | Safe top (px) | Timer top (px) | Timer size (px) |
| --- | ---: | ---: | ---: | ---: | ---: |
| 720 × 1280 | 360 | 1× | 73 | 217 | 187 × 61 |
| 720 × 1600 | 320 | 1× | 91 | 219 | 166 × 54 |
| 1080 × 2400 | 420 | 1× | 136 | 304 | 218 × 71 |
| 1080 × 2340 | 420 | 1× | 133 | 301 | 218 × 71 |
| 1440 × 3120 | 560 | 1× | 177 | 401 | 291 × 95 |
| 3120 × 1440 | 560 | 1× | 98 | 322 | 291 × 95 |
| 2400 × 1080 | 420 | 1× | 74 | 242 | 218 × 71 |
| 1768 × 2208 | 420 | 1× | 125 | 293 | 218 × 71 |
| 1600 × 2560 | 320 | 1× | 145 | 273 | 166 × 54 |
| 2560 × 1600 | 320 | 1× | 56 | 184 | 166 × 54 |
| 1536 × 2048 | 320 | 1× | 116 | 244 | 166 × 54 |
| 2048 × 1536 | 320 | 1× | 56 | 184 | 166 × 54 |
| 1080 × 2400 | 420 | 1.5× | 136 | 304 | 313 × 102 |
| 720 × 1280 | 360 | 2× | 73 | 217 | 327 × 106 |

Four live rotations kept the overlay visible. Separate checks covered the slider endpoints at 24 sp, persistence after restart, restoring defaults, wide tablet controls and the narrow layout with large text. The signed update preserved the previous total and appearance settings.

All 36 unit tests passed. These include daily resets, timing, detection rules, sizing, position and digit animation. Tests with a simulated viewer cannot establish whether a particular Instagram layout or a physical camera cutout will work on every device. The APK supports Android 12 and newer. iPadOS cannot run it.
