package org.scanwhirl.app.ui

import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Dp

/**
 * Honest self-report for the ADR-01 toolkit comparison.
 *
 * Every [AppText] reports whether its laid-out text overflowed its own box and
 * every [appClickable] control reports the size it actually measured. One line
 * per family is written to logcat after the first layout and again whenever a
 * measured value changes.
 */
internal object ClipReport {

    private val main = Handler(Looper.getMainLooper())

    private val texts = HashMap<Int, Boolean>()
    private val targets = HashMap<Int, Pair<Dp, Dp>>()

    private var nextKey = 0
    private var logScheduled = false

    fun newTextKey(): Int {
        val key = nextKey
        nextKey = nextKey + 1
        texts[key] = false
        schedule()
        return key
    }

    fun dropTextKey(key: Int) {
        texts.remove(key)
        schedule()
    }

    fun recordText(key: Int, layout: TextLayoutResult) {
        val clipped = layout.didOverflowWidth || layout.didOverflowHeight
        if (texts[key] != clipped) {
            texts[key] = clipped
            schedule()
        }
    }

    fun newTargetKey(): Int {
        val key = nextKey
        nextKey = nextKey + 1
        schedule()
        return key
    }

    fun dropTargetKey(key: Int) {
        targets.remove(key)
        schedule()
    }

    fun recordTarget(key: Int, width: Dp, height: Dp) {
        val size = width to height
        if (targets[key] != size) {
            targets[key] = size
            schedule()
        }
    }

    private fun schedule() {
        if (logScheduled) return
        logScheduled = true
        main.post {
            logScheduled = false
            report()
        }
    }

    private fun report() {
        val clipped = texts.count { it.value }
        Log.i("SW_CLIP", "total=${texts.size} clipped=$clipped")
        val small = targets.count { it.value.first < Tokens.DP_TOUCH || it.value.second < Tokens.DP_TOUCH }
        Log.i("SW_TARGET", "total=${targets.size} small=$small")
    }
}
