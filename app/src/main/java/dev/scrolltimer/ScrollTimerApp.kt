package dev.scrolltimer

import android.app.Application
import android.os.SystemClock
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.File
import java.io.IOException
import java.time.ZonedDateTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.launch

data class TimerState(
    val enabled: Boolean,
    val total: DayTotal,
    val viewing: Boolean,
    val style: TimerStyle
)

class ScrollTimerApp : Application() {
    // Activity and service share one main-thread timer and one ordered DataStore writer.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mutableState = MutableStateFlow<TimerState?>(null)
    val state = mutableState.asStateFlow()
    private val saves = Channel<TimerState>(Channel.CONFLATED)
    private lateinit var timer: DailyTimer
    private var lastSave = 0L

    override fun onCreate() {
        super.onCreate()
        val tracking = booleanPreferencesKey("enabled")
        val date = longPreferencesKey("local_day")
        val duration = longPreferencesKey("milliseconds")
        val size = intPreferencesKey("timer_size_sp")
        val numbers = intPreferencesKey("number_opacity")
        val background = intPreferencesKey("background_opacity")
        val shadow = intPreferencesKey("shadow_strength")
        val font = stringPreferencesKey("timer_font")
        val animated = booleanPreferencesKey("animated_digits")
        val topOffset = intPreferencesKey("top_offset_dp")
        val hideZeroHours = booleanPreferencesKey("hide_zero_hours")
        val store = PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            produceFile = { File(noBackupFilesDir, "today.preferences_pb") }
        )
        scope.launch {
            val prefs = store.data.retryWhen { cause, _ ->
                if (cause !is IOException) return@retryWhen false
                delay(2000)
                true
            }.first()
            val now = moment()
            timer = DailyTimer(DayTotal(prefs[date] ?: now.day, prefs[duration] ?: 0L))
            val defaults = TimerStyle()
            val style = TimerStyle(
                prefs[size] ?: defaults.size,
                prefs[numbers] ?: defaults.numbers,
                prefs[background] ?: defaults.background,
                TimerFont.fromKey(prefs[font]),
                prefs[animated] ?: defaults.animated,
                prefs[topOffset] ?: defaults.topOffsetDp,
                prefs[hideZeroHours] ?: defaults.hideZeroHours,
                prefs[shadow] ?: defaults.shadowStrength
            ).bounded()
            val initial = TimerState(prefs[tracking] ?: false, timer.update(now), false, style)
            mutableState.value = initial
            if (prefs[date] != null && prefs[date] != now.day) saves.trySend(initial)

            for (pending in saves) {
                var latest = pending
                while (true) {
                    try {
                        store.edit {
                            it[tracking] = latest.enabled
                            it[date] = latest.total.day
                            it[duration] = latest.total.millis
                            it[size] = latest.style.size
                            it[numbers] = latest.style.numbers
                            it[background] = latest.style.background
                            it[shadow] = latest.style.shadowStrength
                            it[font] = latest.style.font.key
                            it[animated] = latest.style.animated
                            it[topOffset] = latest.style.topOffsetDp
                            it[hideZeroHours] = latest.style.hideZeroHours
                        }
                        break
                    } catch (_: IOException) {
                        delay(2000)
                        latest = saves.tryReceive().getOrNull() ?: latest
                    }
                }
            }
        }
    }

    fun setEnabled(enabled: Boolean) {
        update(enabled = enabled)
    }

    fun setStyle(style: TimerStyle) {
        val previous = state.value ?: return
        val next = previous.copy(style = style.bounded())
        if (next == previous) return
        mutableState.value = next
        saves.trySend(next)
    }

    fun setViewing(viewing: Boolean) {
        update(viewing = viewing)
    }

    // Called from events and the display tick. Returns the delay to the next displayed second.
    fun update(enabled: Boolean? = null, viewing: Boolean? = null, flush: Boolean = false): Long {
        val previous = state.value ?: return 1000
        val now = moment()
        val on = enabled ?: previous.enabled
        val active = on && (viewing ?: previous.viewing)
        val next = TimerState(on, timer.update(now, active), active, previous.style)
        mutableState.value = next
        if (active && !previous.viewing) lastSave = now.uptimeMillis
        if (flush || next.enabled != previous.enabled || previous.viewing && !active ||
            previous.total.day != next.total.day || active && now.uptimeMillis - lastSave >= 5000
        ) {
            lastSave = now.uptimeMillis
            saves.trySend(next)
        }
        return timer.nextTickMillis(now)
    }

    private fun moment() = Moment(ZonedDateTime.now(), SystemClock.elapsedRealtime())
}
