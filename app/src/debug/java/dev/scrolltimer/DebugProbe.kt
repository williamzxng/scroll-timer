package dev.scrolltimer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** A single shell-requested snapshot. No Logcat, file, background recording or content. */
class DebugProbe {
    private lateinit var receiver: BroadcastReceiver

    fun attach(context: Context, scope: CoroutineScope, read: suspend () -> List<UiNode>?) {
        receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val pending = goAsync()
                scope.launch {
                    try {
                        val nodes = read()
                        pending.resultData = if (nodes == null) {
                            "Unavailable. Enable tracking and open Instagram on the unlocked phone."
                        } else {
                            describe(nodes)
                        }
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
        // DUMP is required of the sender (adb shell). Scroll Timer never requests it.
        context.registerReceiver(
            receiver, IntentFilter("dev.scrolltimer.INSPECT"),
            android.Manifest.permission.DUMP, null,
            if (Build.VERSION.SDK_INT >= 33) Context.RECEIVER_EXPORTED else 0
        )
    }

    fun detach(context: Context) = context.unregisterReceiver(receiver)
}

internal fun describe(nodes: List<UiNode>) = buildString {
    appendLine("SCROLL_TIMER verdict=${ReelsDetector.evaluate(nodes)} nodes=${nodes.size}")
    appendLine("index parent kind id bounds% selected scrollable clickable role")
    nodes.forEachIndexed { i, n ->
        appendLine("$i ${n.parent} ${n.kind} ${n.id.ifEmpty { "-" }} " +
            "${n.left},${n.top},${n.right},${n.bottom} " +
            "${n.selected} ${n.scrollable} ${n.clickable} ${n.control}")
    }
}
