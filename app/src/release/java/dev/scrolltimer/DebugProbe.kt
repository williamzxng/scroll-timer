package dev.scrolltimer

import android.content.Context
import kotlinx.coroutines.CoroutineScope

// Release contains no diagnostic receiver, serializer or inspection action.
@Suppress("UNUSED_PARAMETER")
class DebugProbe {
    fun attach(context: Context, scope: CoroutineScope, read: suspend () -> List<UiNode>?) = Unit
    fun detach(context: Context) = Unit
}
