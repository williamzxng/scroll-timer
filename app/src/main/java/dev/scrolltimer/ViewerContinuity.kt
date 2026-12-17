package dev.scrolltimer

/**
 * Instagram can briefly rebuild the viewer without exposing its controls.
 * Only an already visible timer can bridge that gap. Null means we cannot
 * establish that Instagram still owns the window, so we hide immediately.
 */
internal class ViewerContinuity {
    enum class Action { SHOW, HIDE, RECHECK, WAIT }

    private var checkAt: Long? = null

    fun observe(verdict: Verdict?, running: Boolean, sampleStart: Long): Action {
        if (running && verdict == Verdict.INSUFFICIENT_EVIDENCE) {
            val deadline = checkAt
            if (deadline == null) {
                checkAt = sampleStart + GAP_MS
                return Action.RECHECK
            }
            // Repeated incomplete events never prolong the gap.
            if (sampleStart < deadline) return Action.WAIT
        }
        reset()
        return if (verdict?.viewing == true) Action.SHOW else Action.HIDE
    }

    fun reset() { checkAt = null }

    companion object {
        const val GAP_MS = 220L
    }
}
