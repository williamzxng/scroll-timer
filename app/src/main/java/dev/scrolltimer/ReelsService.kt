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
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CancellationException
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
    private var gapCheck: Job? = null
    private val continuity = ViewerContinuity()
    private var resizeCheck: Job? = null
    private var dirty = false
    private var waiting = false
    private var refreshNextRead = false
    private var checkTabFirst = false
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
        probe.attach(this, scope) { if (canTrack()) sample(refresh = true, diagnostic = true) else null }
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
            // A floating window can announce a state change without taking focus.
            // Check the active window before removing a perfectly valid timer.
            // sample() rejects another app before traversing any of its controls.
            if (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && tick != null) {
                requestCheck(recheck = true)
            }
            return
        }
        val clicked = type == AccessibilityEvent.TYPE_VIEW_CLICKED
        val selected = type == AccessibilityEvent.TYPE_VIEW_SELECTED
        if (tick != null && (clicked || selected)) {
            // A swipe can select another tab without sending a click. Avoid
            // prefetching the rest of the hierarchy just to identify this control.
            val source = if (Build.VERSION.SDK_INT >= 33) event.getSource(0) else event.source
            val leaving = try {
                source != null && (clicked || source.isSelected) &&
                    ReelsDetector.isExitTab(safeResourceId(source.viewIdResourceName))
            } finally {
                @Suppress("DEPRECATION")
                source?.recycle()
            }
            if (leaving) {
                pause()
                lastRead = SystemClock.elapsedRealtime()
                scheduleConfirmation()
                return
            }
        }
        requestCheck(recheck = clicked || selected || type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED)
    }

    private fun scheduleConfirmation() {
        followUp?.cancel()
        followUp = scope.launch {
            delay(80)
            if (canTrack()) enqueueRead(fresh = true) else pause()
        }
    }

    // Ignore content bursts while a routine read is queued. Navigation supersedes
    // even an in-flight read, so an old screen cannot override a new selection.
    private fun requestCheck(recheck: Boolean = false) {
        if (!recheck && inspection?.isActive == true) {
            dirty = true
            return
        }
        if (!canTrack()) {
            pause()
            return
        }
        if (recheck) {
            inspection?.cancel()
            checkTabFirst = true
            scheduleConfirmation()
        }
        enqueueRead(fresh = recheck)
    }

    private fun enqueueRead(fresh: Boolean) {
        dirty = true
        refreshNextRead = refreshNextRead || fresh
        // Keep a running hierarchy walk serial. Only preempt a sleeping task.
        if (fresh && waiting) inspection?.cancel()
        if (inspection?.isActive == true) return
        inspection = scope.launch {
            while (dirty) {
                waiting = true
                if (!refreshNextRead) {
                    delay((lastRead + 180 - SystemClock.elapsedRealtime()).coerceAtLeast(10L))
                }
                waiting = false
                dirty = false
                lastRead = SystemClock.elapsedRealtime()
                val refresh = refreshNextRead
                val quick = checkTabFirst
                checkTabFirst = false
                refreshNextRead = false
                val verdict = sample(refresh, quick)?.let(ReelsDetector::evaluate)
                if (!canTrack()) {
                    pause()
                    return@launch
                }
                // Use the start time of this read. A slow, older read cannot stand in
                // for the confirmation requested after the controls have settled.
                when (continuity.observe(verdict, tick != null, lastRead)) {
                    ViewerContinuity.Action.RECHECK -> {
                        gapCheck = scope.launch {
                            delay(ViewerContinuity.GAP_MS)
                            if (canTrack()) enqueueRead(fresh = true) else pause()
                        }
                    }
                    ViewerContinuity.Action.WAIT -> Unit
                    ViewerContinuity.Action.SHOW -> setViewing(true)
                    ViewerContinuity.Action.HIDE -> setViewing(false)
                }
            }
        }
    }

    private suspend fun sample(
        refresh: Boolean, quick: Boolean = false, diagnostic: Boolean = false
    ): List<UiNode>? {
        val screen = getSystemService(WindowManager::class.java).currentWindowMetrics.bounds
        return withContext(reader) {
            try {
                if (refresh && Build.VERSION.SDK_INT >= 33) clearCache()
                // Request a batch up front instead of waiting on a binder call for each child.
                val root = if (quick && Build.VERSION.SDK_INT >= 33) {
                    getRootInActiveWindow(0)
                } else if (Build.VERSION.SDK_INT >= 33) {
                    getRootInActiveWindow(AccessibilityNodeInfo.FLAG_PREFETCH_DESCENDANTS_HYBRID or
                        AccessibilityNodeInfo.FLAG_PREFETCH_UNINTERRUPTIBLE)
                } else rootInActiveWindow
                if (root == null) return@withContext null
                if (!INSTAGRAM.contentEquals(root.packageName)) {
                    @Suppress("DEPRECATION")
                    root.recycle()
                    return@withContext null
                }
                WindowReader.read(root, screen, quick, diagnostic)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: IllegalStateException) {
                null // Window disappeared mid-traversal.
            } catch (_: SecurityException) {
                null // Access was revoked.
            }
        }
    }

    private fun setViewing(viewing: Boolean) {
        gapCheck?.cancel()
        gapCheck = null
        continuity.reset()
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
                val state = checkNotNull(app.state.value)
                overlay.show(state.total.millis, state.style)
                delay(wait)
            }
        }
    }

    private fun pause() {
        dirty = false
        waiting = false
        checkTabFirst = false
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
            // A rotation can deliver the new density before the bar insets or
            // the viewer. Confirm both once after the window has settled.
            resizeCheck?.cancel()
            resizeCheck = scope.launch {
                delay(350)
                if (canTrack()) {
                    overlay.confirmPosition()
                    enqueueRead(fresh = true)
                }
            }
        }
    }

    override fun onInterrupt() = pause()

    private fun disconnect() {
        if (!connected) return
        connected = false
        enabled = false
        resizeCheck?.cancel()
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
