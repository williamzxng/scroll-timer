# Reels Timer 0.6.0 return times

## Returning to an open Reel

An Android 16 emulator running Instagram 459.0.0.47.68 switched between timer settings and the same public Reel. The measurement starts when the emulator issues the app switch and ends when Android’s window manager first reports the timer visible or hidden. It includes app launch, system animation and sampling overhead. These readings are approximate and cannot isolate the time spent inside the detector.

| Signed build | Returns | Median to visible | Visible time range | Median to hidden |
| --- | ---: | ---: | ---: | ---: |
| 0.5.0 | 6 of 6 | 777 ms | 178–825 ms | 83 ms |
| 0.6.0, first run | 6 of 6 | 424 ms | 295–1,117 ms | 192 ms |
| 0.6.0, second run | 6 of 6 | 286 ms | 249–407 ms | 125 ms |

Across 12 returns on 0.6.0, the timer appeared after a median of 317 ms. There were two slow returns of 917 and 1,117 ms. The median exit measurement was 155 ms, slower than the 83 ms baseline. Emulator load and Android transitions varied between runs. This sample cannot establish how much a physical phone will improve.

In two separate checks, the timer appeared after 363 ms and 207 ms when returning immediately after a font change. The width changed with the font. The previous font was restored.

## Why the delay happened

The older detector clipped control bounds against the screen during Android’s app-switch animation. A full-width viewer could briefly measure only 61% wide and miss the 75% threshold. Reels Timer now uses [window-relative bounds](https://developer.android.com/reference/android/view/accessibility/AccessibilityNodeInfo#getBoundsInWindow(android.graphics.Rect)) when available and compensates for the window’s movement on older versions. The original size checks and exclusions still apply.

All 36 unit tests passed. Four Android instrumentation tests passed on an isolated emulator with synthetic nodes. They cover a sliding viewer, controls with only screen coordinates, hidden or narrow previews and a returning inbox. The Instagram tests used only a public Reel. Physical phones and other entry points still require verification.
