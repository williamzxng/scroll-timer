# Scroll Timer

**[Download Scroll Timer for Android](https://github.com/williamzxng/scroll-timer/releases/latest/download/Scroll-Timer.apk)** · [Release notes](https://github.com/williamzxng/scroll-timer/releases/latest)

A small timer for Instagram Reels. The pill shows today’s total in `HH:MM:SS` just below the status bar. It counts while the full-screen viewer is open, pauses when you leave or lock your phone, and resets at local midnight.

In **Timer style**, tap a font sample to switch between System, Condensed, Mono, Serif and Bold. [Compare the five fonts](release/timer-fonts.png) at three sizes. Fonts use Android’s built-in families and may look a little different across phones.

The size slider (12–24 sp) scales the digits and the space around them together. Adjust number opacity (10–100%) and background opacity (0–100%) separately. The preview uses sample digits. Changes save automatically. **Reset** restores System, 16 sp, 85% numbers and 55% background while keeping today’s total and tracking preference.

**Testing so far.** On an Android 16 emulator running Instagram 459.0.0.47.68, the timer appeared in the Reels tab, stayed visible through swipes, paused on switching apps and resumed on return. The midnight test used a simulated viewer. Physical phones and Reels opened from Explore, profiles and messages still need testing. Instagram’s controls can vary by version, account and language.

## Install on your phone

[![Scan to download the APK](release/download.png)](https://github.com/williamzxng/scroll-timer/releases/latest/download/Scroll-Timer.apk)

1. Open the download link on an Android 12 or newer phone. Tap **Scroll-Timer.apk** in Downloads, then **Install**. No computer or USB debugging is required.
2. Open Scroll Timer. Turn on **Track Reels** and tap **Accessibility → Set up**. If it says **Enabled**, you’re ready.
3. On a [Samsung Galaxy](https://www.samsung.com/us/support/answer/ANS10001906/), select **Installed apps → Scroll Timer**. Read the system prompt and enable access if you trust the app.
4. Open Instagram and try the Reels tab. Swipe a few times, leave for the home feed, then return. The timer should resume from the same total.

If installation or access is blocked, check [Samsung Auto Blocker](https://www.samsung.com/us/support/answer/ANS10003636/) or [Android restricted settings](https://support.google.com/android/answer/12623953?hl=en). Accessibility is a powerful permission. Only grant it to a build you trust. You can turn it off from the same settings screen.

## Privacy

The app has no internet permission. Accessibility lets it recognise the viewer from Instagram’s controls and detect when you switch apps. It stores only the local date, today’s total, the tracking switch and your appearance settings on your phone. It never saves captions, messages, usernames or screen images. The release APK has no diagnostic receiver.

## Test the timer

| Where to look | Expected result |
| --- | --- |
| Home feed, inline video, Stories, Explore grid, profile grid, DM inbox and chat previews | No timer |
| Full-screen Reel opened from the tab, Explore, a profile or an existing shared Reel | One centred pill below the cutout, counting up |
| Swipe through several Reels, then touch the area underneath the pill | Time continues and touches reach Instagram |
| Return to a grid or chat, press Home or switch apps | Pill disappears and the total stops |
| Spend 10 seconds in Reels, 15 outside, then another 10 in Reels | Total increases by about 20 seconds |
| Lock during playback, wait 15 seconds and unlock | Locked time is excluded. Resume only if the viewer is active |
| Turn off Track Reels and revisit the viewer | No timer or new time |
| Select a font, adjust the three sliders and restart the app | The preview and the next Reel use the saved settings |
| Tap Reset in Timer style | Only the appearance returns to its defaults |
| Pause, reopen Scroll Timer and reboot the phone on the same day | Saved total persists. Check both switches again |
| Continue across local midnight | Total starts from zero for the new day |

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

The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`. The app targets Android 16 and supports Android 12 or later. Debug and release APKs use different signing keys. Uninstalling to switch between them clears the saved total.

For a personal release build on macOS, run `./scripts/create-signing-key` once and keep both files in `~/.android/scroll-timer-release` private and backed up. Run `./scripts/package-release` for each build. It runs tests and lint, signs the APK and verifies the signature. Android requires the same signing key for future updates.

## How the code fits together

- [ReelsService](app/src/main/java/dev/scrolltimer/ReelsService.kt) listens for Instagram accessibility events. During a viewing session it also watches for app switches. Outside Instagram it checks only the active package before discarding the window. Device lock, screen off, service removal and disabling tracking stop the session.
- [WindowReader](app/src/main/java/dev/scrolltimer/WindowReader.kt) makes a bounded pass after events, with a short follow-up for transitions. It ignores password nodes. It never reads node text. It compares some clickable or selected control descriptions against fixed, short English labels without copying the labels into the snapshot. No raw events or nodes are saved.
- [ReelsDetector](app/src/main/java/dev/scrolltimer/ReelsDetector.kt) uses visible layout size, viewer-specific IDs and combinations of controls. On navigation, a selected Reels tab together with a large scrollable viewer can start the timer immediately. A full layout check follows. A tap or selection on a recognised non-Reels tab cancels the previous check and hides the pill. An active Messages tab or a recognised inbox or chat layout overrides stale viewer controls during transitions. A selected tab alone is insufficient. Unknown screens default to paused.
- [DailyTimer](app/src/main/java/dev/scrolltimer/DailyTimer.kt) measures intervals with Android’s monotonic clock. Local time determines the day boundary. While idle, the next read discards an old date without waking the phone at midnight. The display tick never scans the screen.
- [ScrollTimerApp](app/src/main/java/dev/scrolltimer/ScrollTimerApp.kt) saves appearance settings when changed, plus the switch, local day and elapsed milliseconds in DataStore outside backups. It saves on pause, day change, switch changes and about every five active seconds. A sudden crash or power loss can lose time since the last completed write. Restarts never count downtime. No history is kept.
- [TimerOverlay](app/src/main/java/dev/scrolltimer/TimerOverlay.kt) uses a non-touchable, non-focusable accessibility window. [MainActivity](app/src/main/java/dev/scrolltimer/MainActivity.kt) displays today’s total and both controls.
