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
import android.view.WindowInsets
import android.view.accessibility.AccessibilityManager
import android.widget.Switch
import android.widget.TextView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

class MainActivity : Activity() {
    private val app get() = application as ScrollTimerApp
    private val scope = CoroutineScope(Dispatchers.Main.immediate)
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
        findViewById<View>(R.id.page).setOnApplyWindowInsetsListener { view, insets ->
            val padding = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            view.setPadding(padding.left, padding.top, padding.right, padding.bottom)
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
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val service = ComponentName(this, ReelsService::class.java)
        val enabled = getSystemService(AccessibilityManager::class.java)
            .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { ComponentName.unflattenFromString(it.id) == service }
        findViewById<TextView>(R.id.status).setText(if (enabled) R.string.granted else R.string.needed)
    }

    override fun onStop() {
        unregisterReceiver(clockChanges)
        observation?.cancel()
        super.onStop()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
