package dev.scrolltimer

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ReelsService : AccessibilityService() {
    private val app get() = application as ScrollTimerApp
    private val overlay by lazy { TimerOverlay(this) }
    private val power by lazy { getSystemService(PowerManager::class.java) }
    private val lock by lazy { getSystemService(KeyguardManager::class.java) }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val reader = Dispatchers.IO.limitedParallelism(1)
    private val probe = DebugProbe()
    private var enabled = false
    private var connected = false
    private var settingsJob: Job? = null
    private var tick: Job? = null
    private var inspection: Job? = null
    private var followUp: Job? = null
    private var dirty = false
    private var refreshNextRead = false
    private var lastRead = 0L

    private val systemEvents = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF, Intent.ACTION_SHUTDOWN -> pause()
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> requestCheck(recheck = true)
                else -> {
                    app.update()
                    if (tick != null) restartDisplay()
                }
            }
        }
    }

    override fun onServiceConnected() {
        if (connected) return
        connected = true
        registerReceiver(systemEvents, IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_SHUTDOWN)
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }, if (Build.VERSION.SDK_INT >= 33) RECEIVER_NOT_EXPORTED else 0)
        probe.attach(this, scope) { if (canTrack()) sample(refresh = true) else null }
        settingsJob = scope.launch {
            app.state.filterNotNull().map { it.enabled }.distinctUntilChanged().collect {
                enabled = it
                if (!it) pause()
                subscribe(watching = false)
                if (it) requestCheck(recheck = true)
            }
        }
    }

    private fun canTrack() = connected && enabled && power.isInteractive && !lock.isKeyguardLocked

    private fun subscribe(watching: Boolean) {
        val info = serviceInfo ?: return
        // Only listen outside Instagram while a timer is visible, to catch app switches.
        info.packageNames = if (watching) null else arrayOf(INSTAGRAM)
        info.eventTypes = if (!enabled) 0 else
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or
                AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED or
                AccessibilityEvent.TYPE_VIEW_CLICKED or
                AccessibilityEvent.TYPE_VIEW_SELECTED or
                AccessibilityEvent.TYPE_VIEW_SCROLLED or
                AccessibilityEvent.TYPE_WINDOWS_CHANGED
        serviceInfo = info
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (!enabled) return
        val type = event.eventType
        if (type == AccessibilityEvent.TYPE_WINDOWS_CHANGED) {
            val mask = AccessibilityEvent.WINDOWS_CHANGE_ACTIVE or
                AccessibilityEvent.WINDOWS_CHANGE_FOCUSED
            if (tick != null && event.windowChanges and mask != 0) requestCheck(recheck = true)
            return
        }
        if (!INSTAGRAM.contentEquals(event.packageName)) {
            if (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
                pause()
                // A transient system window may have closed immediately.
                requestCheck(recheck = true)
            }
            return
        }
        requestCheck(recheck = type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
            type == AccessibilityEvent.TYPE_VIEW_CLICKED || type == AccessibilityEvent.TYPE_VIEW_SELECTED)
    }

    // Coalesce bursts without indefinitely postponing a check during continuous events.
    // One delayed retry covers transitions whose first event precedes the new hierarchy.
    private fun requestCheck(recheck: Boolean = false) {
        if (!canTrack()) {
            pause()
            return
        }
        if (recheck) {
            followUp?.cancel()
            followUp = scope.launch {
                delay(420)
                // A click can replace a viewer without invalidating its cached parent.
                // Refresh only on this settling check, never on a timer tick.
                refreshNextRead = true
                requestCheck()
            }
        }
        dirty = true
        if (inspection?.isActive == true) return
        inspection = scope.launch {
            while (dirty) {
                delay((lastRead + 250 - SystemClock.elapsedRealtime()).coerceAtLeast(0))
                dirty = false
                lastRead = SystemClock.elapsedRealtime()
                val refresh = refreshNextRead
                refreshNextRead = false
                val nodes = sample(refresh)
                val viewing = nodes != null && ReelsDetector.evaluate(nodes).viewing
                setViewing(viewing && canTrack())
            }
        }
    }

    private suspend fun sample(refresh: Boolean): List<UiNode>? {
        val screen = getSystemService(WindowManager::class.java).currentWindowMetrics.bounds
        return withContext(reader) {
            try {
                if (refresh && Build.VERSION.SDK_INT >= 33) clearCache()
                val root = rootInActiveWindow ?: return@withContext null
                if (!INSTAGRAM.contentEquals(root.packageName)) {
                    @Suppress("DEPRECATION")
                    root.recycle()
                    return@withContext null
                }
                WindowReader.read(root, screen)
            } catch (_: IllegalStateException) {
                null // Window disappeared mid-traversal.
            } catch (_: SecurityException) {
                null // Access was revoked.
            }
        }
    }

    private fun setViewing(viewing: Boolean) {
        if (viewing == (tick != null)) return
        app.setViewing(viewing)
        if (viewing) {
            restartDisplay()
        } else {
            tick?.cancel()
            tick = null
            overlay.hide()
        }
        if (connected) subscribe(watching = viewing)
    }

    private fun restartDisplay() {
        tick?.cancel()
        tick = scope.launch {
            while (isActive) {
                if (!canTrack()) {
                    pause()
                    break
                }
                val wait = app.update()
                overlay.show(checkNotNull(app.state.value).total.millis)
                delay(wait)
            }
        }
    }

    private fun pause() {
        dirty = false
        refreshNextRead = false
        inspection?.cancel()
        followUp?.cancel()
        setViewing(false)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (tick != null) {
            overlay.hide()
            restartDisplay()
            requestCheck(recheck = true)
        }
    }

    override fun onInterrupt() = pause()

    private fun disconnect() {
        if (!connected) return
        connected = false
        enabled = false
        settingsJob?.cancel()
        pause()
        probe.detach(this)
        unregisterReceiver(systemEvents)
    }

    override fun onUnbind(intent: Intent?): Boolean {
        disconnect()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        disconnect()
        scope.cancel()
        super.onDestroy()
    }
}
