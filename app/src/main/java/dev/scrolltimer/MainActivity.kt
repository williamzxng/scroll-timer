package dev.scrolltimer

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.accessibility.AccessibilityManager
import android.widget.Switch
import android.widget.TextView
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

class MainActivity : Activity() {
    private val app get() = application as ScrollTimerApp
    private val scope = CoroutineScope(Dispatchers.Main.immediate)
    private lateinit var controls: StyleControls
    private val accessibility by lazy { getSystemService(AccessibilityManager::class.java) }
    private val serviceChanges = if (Build.VERSION.SDK_INT >= 33) {
        AccessibilityManager.AccessibilityServicesStateChangeListener { updateAccess() }
    } else null
    private var observation: Job? = null
    private val clockChanges = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            app.update()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // On Android 15+ the system already lays the activity out edge-to-edge.
        @Suppress("DEPRECATION")
        if (Build.VERSION.SDK_INT < 35) window.setDecorFitsSystemWindows(false)
        setContentView(R.layout.activity_main)
        controls = StyleControls(this, app::setStyle)
        findViewById<View>(R.id.page).setOnApplyWindowInsetsListener { view, insets ->
            val padding = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            val width = windowManager.currentWindowMetrics.bounds.width() - padding.left - padding.right
            val maxWidth = (520 * resources.displayMetrics.density).roundToInt()
            val gutter = (width - maxWidth).coerceAtLeast(0) / 2
            view.setPadding(padding.left + gutter, padding.top, padding.right + gutter, padding.bottom)
            insets
        }
        findViewById<Switch>(R.id.tracking).setOnClickListener {
            app.setEnabled((it as Switch).isChecked)
        }
        findViewById<View>(R.id.settings).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
    }

    override fun onStart() {
        super.onStart()
        if (Build.VERSION.SDK_INT >= 33) {
            serviceChanges?.let { accessibility.addAccessibilityServicesStateChangeListener(mainExecutor, it) }
        }
        registerReceiver(clockChanges, IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }, if (Build.VERSION.SDK_INT >= 33) RECEIVER_NOT_EXPORTED else 0)
        app.update()
        val tracking = findViewById<Switch>(R.id.tracking)
        val total = findViewById<TextView>(R.id.total)
        observation = scope.launch {
            app.state.filterNotNull().collect {
                tracking.isEnabled = true
                tracking.isChecked = it.enabled
                total.text = formatTime(it.total.millis)
                controls.show(it.style)
                controls.showTime(it.style.overlayTime(it.total.millis))
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateAccess()
    }

    private fun updateAccess() {
        val service = ComponentName(this, ReelsService::class.java)
        val enabled = accessibility
            .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { ComponentName.unflattenFromString(it.id) == service }
        val label = getString(if (enabled) R.string.granted else R.string.needed)
        // Keep setup next to the total until the service is available. Once
        // configured, the same row is still reachable below the style controls.
        val row = findViewById<View>(R.id.settings)
        val divider = findViewById<View>(R.id.access_divider)
        divider.visibility = if (enabled) View.VISIBLE else View.GONE
        val parent = row.parent as ViewGroup
        val anchor = if (enabled) divider else findViewById<View>(R.id.total)
        if (parent.indexOfChild(row) != parent.indexOfChild(anchor) + 1) {
            parent.removeView(row)
            parent.addView(row, parent.indexOfChild(anchor) + 1)
        }
        findViewById<TextView>(R.id.status).text = label
        findViewById<View>(R.id.explanation).visibility = if (enabled) View.GONE else View.VISIBLE
        row.contentDescription =
            listOfNotNull(getString(R.string.settings), label, getString(R.string.explanation).takeUnless { enabled })
                .joinToString(". ")
    }

    override fun onStop() {
        controls.finishDrag()
        if (Build.VERSION.SDK_INT >= 33) {
            serviceChanges?.let { accessibility.removeAccessibilityServicesStateChangeListener(it) }
        }
        unregisterReceiver(clockChanges)
        observation?.cancel()
        super.onStop()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
