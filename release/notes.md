**Reels Timer now checks which window is active before hiding when another app announces a window change.** This addresses a flicker that could happen even when the same Reel stayed on screen.

With a second floating counter in a test emulator, six simulated window announcements caused six blinks on 0.6.2 and zero on 0.6.3. The timer hid when we switched away. The signed app also stayed visible in 32 of 32 checks on a public Reel in the emulator. These tests cannot establish the cause on a particular phone.

All 41 unit tests and four Android tests passed. Choose **Update** to preserve settings and today’s total. There are no new permissions.

**APK SHA-256**

`96130b0a0b22ddbfafde36a4fc31e179d49a926389db1a9d35afdd291ec656e9`
