# Reels Timer

**[Download Reels Timer for Android](https://github.com/williamzxng/scroll-timer/releases/latest/download/Scroll-Timer.apk)** · [Release notes](https://github.com/williamzxng/scroll-timer/releases/latest)

Reels Timer was formerly called Scroll Timer. The existing download link and APK filename stay the same. Tap **Update** on an existing installation to keep your settings and today’s total.

A small timer for Instagram Reels. It shows today’s total just below the status bar. The display starts at `00:00` and adds hours at `01:00:00` by default. It counts while the full-screen viewer is open, pauses when you leave or lock your phone, and resets at local midnight.

[Light and dark logos](release/logo-themes.png) · [Balance icon](release/icon-options.png) · [S25 and S25+ layout previews](release/galaxy-layouts.png) · [Light mode](release/light.png) · [Dark mode](release/dark.png) · [Font comparison](release/timer-fonts.png) · [Motion preview](release/digits.gif)

## Appearance

- Tap a font sample to choose System, Condensed, Sora Medium, Outfit or Bold. Sora’s digits are scaled to match the other fonts in the picker, preview and overlay. The sunset preview shows the same time as **Reels today**, including when paused.
- Use **Vertical position** to move the timer up or down. The default starts at the safe edge below the status bar or camera cutout. Slide right to add up to 128 dp of space. The preview shows the relative position.
- Adjust the size (12–24 sp), number opacity (10–100%) and background opacity (0–100%). The pill scales with the digits.
- Drag **Shadow strength** from 0% to 100% to adjust the drop shadow without changing the numbers or background. Zero turns it off. Starting in 0.7.3, 100% matches the old 50%. The preview updates as you drag.
- **Hide zero hours** starts on. The overlay and preview centre `MM:SS` until the first hour. Turn it off for `HH:MM:SS` all day. The main daily total always includes hours.
- **Animate digits** starts off. Turn it on to roll and fade only the digits that change. It respects Android’s animation setting.
- Changes save automatically. **Reset** restores the System font at 16 sp, 0 dp offset, 35% number opacity, 25% shadow strength, a transparent background, Hide zero hours on and Animate digits off. The digits have a soft shadow. Low opacity can be hard to see over bright video. Your total and tracking preference stay the same.

**Screen sizes.** Reels Timer uses the Balance icon in the launcher and app header. On shorter screens it reduces the spacing around controls without shrinking their touch targets. We checked [Galaxy S25 and S25+ resolutions](https://developer.samsung.com/galaxy-emulator-skin/galaxy-s.html) on stock Android 16 at 1080 × 2340 (480 dpi) and 1440 × 3120 (560 dpi). The densities are test settings. The layout previews use sample times and illustrated frames. On a physical Galaxy S25+ the compact timer was centred directly below the status bar in seven checks on the Reels tab. In a simulated viewer it expanded at one hour and returned to minutes and seconds at midnight without replacing its window.

**Reels detection in 0.7.6.** If Instagram renames its controls or moves the Reels tab, the timer can also recognise some layouts from the selected tab and a column of Like, Comment and Share buttons. The buttons can change order or switch sides. For a rearranged layout they must belong to the same full-screen page viewer. This check runs locally and saves no screen content. The fallback recognises short English labels. If Instagram removes those labels and the familiar identifiers, the app may need another update.

**Timer visibility.** Since 0.6.3, a window announcement from another app triggers a check of the active window before the timer hides. If Instagram briefly stops reporting viewer controls, Reels Timer keeps an active timer visible and schedules one fresh check after 220 ms. New timing still requires positive Reels evidence. A confirmed exit, screen lock or app switch skips the wait. When an exit is ambiguous, the last fraction of a second can count towards the total.

**Testing so far.** In an Android 16 emulator we kept the same simulated Reel open and ran a second test app with a floating counter. Changing its digits alone caused no flicker. When it also sent six window state events, 0.6.2 hid and restored its timer six times. Version 0.6.3 stayed visible through all six and hid when the viewer closed. It also stayed visible through six short interruptions to the viewer controls. The signed update was visible in 32 of 32 checks on a public Reel in the emulator and gone after switching back to settings. Those simulator results do not establish the cause of a particular device’s flicker.

[Version 0.6.0 return times](release/testing-0.6.0.md) cover app switching and a font change. On an Android 16 emulator running Instagram 459.0.0.47.68, the timer appeared in the Reels tab and on a public Reel link, stayed visible through swipes, paused on switching apps and resumed on return. The animation, rotation and midnight tests used a simulated viewer. [See the screen sizes and performance measurements](release/testing-0.5.0.md). Reels opened from Explore, profiles and messages still need testing. Instagram’s controls can vary by version, account and language.

## Install on your phone

[![Scan to download the APK](release/download.png)](https://github.com/williamzxng/scroll-timer/releases/latest/download/Scroll-Timer.apk)

1. Open the download link on an Android 12 or newer phone. Tap **Scroll-Timer.apk** in Downloads, then **Install** or **Update**. Some phones [block downloaded APKs that request Accessibility](https://developers.google.com/android/play-protect/warning-dev-guidance). Keep Play Protect on.
2. Open Reels Timer and turn on **Tracking**. If you see **Accessibility → Set up** under today’s total, tap it. Tracking needs this service before it can start. Once access is on, the row moves below Appearance.
3. On a [Samsung Galaxy](https://www.samsung.com/us/support/answer/ANS10001906/), select **Installed apps → Reels Timer**. Read the system prompt and enable access if you trust the app.
4. Open Instagram and watch the Reels tab for ten seconds. Look for the centred timer. By default, it shows minutes and seconds until the first hour. Return to Reels Timer and check that **Reels today** increased. A counter that keeps running with **Tracking** off comes from a different source.

If installation or access is blocked, check [Samsung Auto Blocker](https://www.samsung.com/us/support/answer/ANS10003636/) or [Android restricted settings](https://support.google.com/android/answer/12623953?hl=en). Accessibility is a powerful permission. Only grant it to a build you trust. You can turn it off from the same settings screen.

## Why Accessibility is needed

Reels and Messages both run inside Instagram. Knowing which app is open cannot tell them apart. Android’s [accessibility service](https://developer.android.com/reference/android/accessibilityservice/AccessibilityService) lets Reels Timer check visible controls for the Reels viewer and draw a timer that taps pass through. Without this access, you can still change the settings and try the preview. Automatic timing and the floating timer stop.

Reels Timer has no internet permission. It stores only the local date, today’s total, the tracking switch and your appearance settings on your phone. It never saves captions, messages, usernames or screen images. The release APK has no diagnostic receiver.

## Test the timer

| Where to look | Expected result |
| --- | --- |
| Home feed, inline video, Stories, Explore grid, profile grid, DM inbox and chat previews | No timer |
| Full-screen Reel opened from the tab, Explore, a profile or an existing shared Reel | One centred pill below the cutout, counting up |
| Swipe through several Reels, then touch the area underneath the pill | Time continues and touches reach Instagram |
| Return to a grid or chat, press Home or switch apps | Pill disappears and the total stops |
| Spend 10 seconds in Reels, 15 outside, then another 10 in Reels | Total increases by about 20 seconds |
| Lock during playback, wait 15 seconds and unlock | Locked time is excluded. Resume only if the viewer is active |
| Turn off Tracking and revisit the viewer | No timer or new time |
| Select a font, adjust the five sliders and restart the app | The preview and the next Reel use the saved settings |
| Turn on Animate digits | Only changing digits roll during a Reel. The preview stays at today’s total while paused |
| Rotate a device while viewing a Reel | Timer stays centred between the safe edges and keeps its vertical gap where space allows |
| Toggle Hide zero hours below one hour | The preview and next Reel switch between `MM:SS` and `HH:MM:SS` without shifting off centre |
| Tap Reset in Appearance | Only the appearance returns to its defaults |
| Pause, reopen Reels Timer and reboot the phone on the same day | Saved total persists. Check both switches again |
| Continue across local midnight | Total starts from zero for the new day |

## If you see a second timer

Reels Timer draws one centred timer. Turn **Tracking** off and return to Reels. If a different counter keeps running, check other enabled services under **Accessibility → Installed apps** and [Samsung’s Appear on top list](https://www.samsung.com/us/support/troubleshoot/TSG10004868/).

For a one-time check with the installed release, connect an authorised USB test phone, leave the upper-right counter visible and run `./scripts/phone overlays`. The script filters Android window metadata on the phone. It prints the position of Reels Timer and package names and bounds of small floating windows near the upper-right corner. It does not collect screen images or Instagram content, install software, or write a log. Matches are candidates. A timer drawn inside another window can be missed.

## Optional developer diagnostics

These steps are only for tuning detection with the debug build. Use a test device or be prepared to lose the current total when switching signing keys.

On a Mac with the SDK set up, follow [Android’s device setup guide](https://developer.android.com/studio/run/device/) for USB debugging. Connect a single unlocked phone, approve your Mac and run `./scripts/phone install` in the project folder. Enable tracking and accessibility, open Instagram, then run

```sh
./scripts/phone calibrate
```

Follow the prompts, let each layout settle and press Return on the Mac. Type `s` to skip a screen. Use an existing shared Reel. Review `diagnostics/<date-time>/summary.txt` locally and compare the predictions with the pill you actually see. Keep raw system logs and private content out of bug reports. You can turn USB debugging off after testing.

`./scripts/phone inspect` prints one snapshot without writing a file. The debug receiver accepts requests from senders with Android’s privileged DUMP permission, such as the ADB shell. The app does not request this permission. An unlocked phone, enabled tracking and an active Instagram window are required. Only the guided script saves snapshots on the Mac. The folder is ignored by Git and can be deleted after tuning. Release builds omit the receiver and its output code.

Each row contains an index, parent index, generic control type, validated Instagram resource name or dash, bounds as percentages, selected/scrollable/clickable flags and a fixed button category. A parent of -1 indicates a top-level visible node. Compare viewer layouts against all negative cases before adding a selector in `ReelsDetector.kt`. Repeat the test after an Instagram update. Some layouts may not expose enough distinct information for reliable detection.

## Open or rebuild

Open this folder in Android Studio. Let Gradle sync. For a fresh Mac, install Android Studio and use its SDK Manager for Android SDK Platform 36, Build-Tools 36.0.0 and Platform-Tools. Use the bundled JDK or Java 21. The Gradle wrapper downloads the pinned build tools and dependencies on first build. The installed Android app has no internet permission.

```sh
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

To run the Android tests on a dedicated emulator, use `./gradlew :app:connectedDebugAndroidTest`. They check the timer, icons and detection with synthetic controls, without opening Instagram or requiring a login.

The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`. The app targets Android 16 and supports Android 12 or later. Debug and release APKs use different signing keys. Uninstalling to switch between them clears the saved total.

For a personal release build on macOS, run `./scripts/create-signing-key` once and keep both files in `~/.android/scroll-timer-release` private and backed up. Run `./scripts/package-release` for each build. It runs tests and lint, signs the APK and verifies the signature. Android requires the same signing key for future updates.

## How the code fits together

- [ReelsService](app/src/main/java/dev/scrolltimer/ReelsService.kt) listens for Instagram accessibility events. During a viewing session it also watches for app switches. Outside Instagram it checks only the active package before discarding the window. Device lock, screen off, service removal and disabling tracking stop the session.
- [WindowReader](app/src/main/java/dev/scrolltimer/WindowReader.kt) makes a bounded pass after events, with a short follow-up for transitions. It measures controls relative to Instagram’s window during app switches so the sliding animation does not make a full-width Reel look like a partial preview. It ignores password nodes. It never reads node text. It compares some clickable or selected control descriptions against fixed, short English labels without copying the labels into the snapshot. No raw events or nodes are saved.
- [ReelsDetector](app/src/main/java/dev/scrolltimer/ReelsDetector.kt) uses visible layout size, viewer-specific IDs and combinations of controls. On navigation, a selected Reels tab together with a large scrollable viewer can start the timer immediately. A full layout check follows. A tap or selection on a recognised non-Reels tab cancels the previous check and hides the pill. An active Messages tab or a recognised inbox or chat layout overrides stale viewer controls during transitions. A selected tab alone is insufficient. Unknown screens default to paused.
- [DailyTimer](app/src/main/java/dev/scrolltimer/DailyTimer.kt) measures intervals with Android’s monotonic clock. Local time determines the day boundary. While idle, the next read discards an old date without waking the phone at midnight. The display tick never scans the screen.
- [ScrollTimerApp](app/src/main/java/dev/scrolltimer/ScrollTimerApp.kt) saves appearance settings when changed, plus the switch, local day and elapsed milliseconds in DataStore outside backups. It saves on pause, day change, switch changes and about every five active seconds. A sudden crash or power loss can lose time since the last completed write. Restarts never count downtime. No history is kept.
- [TimerOverlay](app/src/main/java/dev/scrolltimer/TimerOverlay.kt) uses a non-touchable, non-focusable accessibility window. [MainActivity](app/src/main/java/dev/scrolltimer/MainActivity.kt) displays today’s total and settings. The preview and overlay use the same [TimerPill](app/src/main/java/dev/scrolltimer/TimerPill.kt) to draw text and animate changed digits.

## Fonts

The APK bundles small, static subsets of [Inter](https://github.com/google/fonts/tree/main/ofl/inter), [Sora](https://github.com/google/fonts/tree/main/ofl/sora) and [Outfit](https://github.com/google/fonts/tree/main/ofl/outfit) under the [SIL Open Font License](app/src/main/assets/licenses). They work offline. System, Condensed and Bold use Android fonts and may vary by device.
