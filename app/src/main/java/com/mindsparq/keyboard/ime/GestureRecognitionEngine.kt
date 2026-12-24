package com.mindsparq.keyboard.ime

import kotlin.math.abs

enum class BackspaceGestureAction {
    NONE,
    SWIPE_WORD_DELETE
}

/**
 * Coordinates touch/drag thresholds across spacebar cursor control, backspace swipe-to-delete,
 * and key cancellation so gestures never trigger conflicting actions simultaneously.
 */
object GestureRecognitionEngine {

    fun classifyBackspaceDrag(
        dxPx: Float,
        dyPx: Float,
        touchSlopPx: Float,
        swipeWordDeleteEnabled: Boolean
    ): BackspaceGestureAction {
        if (!swipeWordDeleteEnabled) return BackspaceGestureAction.NONE
        val triggerThreshold = (touchSlopPx * 2.1f).coerceAtLeast(28f)
        return if (dxPx <= -triggerThreshold && abs(dxPx) > abs(dyPx) * 1.35f) {
            BackspaceGestureAction.SWIPE_WORD_DELETE
        } else {
            BackspaceGestureAction.NONE
        }
    }

    fun computeSpacebarCursorSteps(
        deltaXPx: Float,
        accumPx: Float,
        stepThresholdPx: Float = 26f
    ): Pair<Int, Float> {
        val nextAccum = accumPx + deltaXPx
        val steps = (nextAccum / stepThresholdPx).toInt()
        val remaining = nextAccum - (steps * stepThresholdPx)
        return steps to remaining
    }
}
