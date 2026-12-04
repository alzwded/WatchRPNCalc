/*
 * Copyright (c) 2026 Vlad Meșco
 *
 * RPNCalc — a standalone Wear OS RPN calculator.
 *
 * BSD 2-Clause License; see the LICENSE file for the full text.
 */

package alzwded.rpncalc.presentation.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

/**
 * Edge-scoped modifier intercepting upward drags originating strictly in the
 * bottom 20% of the circular viewport using PointerEventPass.Initial, so the
 * gesture stays invisible and never conflicts with the Row 5 keys above it.
 */
fun Modifier.onBottomEdgeSwipeUp(
    onSwipeUp: () -> Unit,
): Modifier = this.pointerInput(Unit) {
    val thresholdPx = 40.dp.toPx()
    val bottomZoneY = size.height * 0.8f

    awaitEachGesture {
        val down = awaitFirstDown(pass = PointerEventPass.Initial)
        if (down.position.y < bottomZoneY) return@awaitEachGesture

        var totalDrag = 0f
        var triggered = false
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull() ?: break
            if (!change.pressed) break

            val delta = change.position.y - change.previousPosition.y
            totalDrag += delta

            if (totalDrag <= -thresholdPx && !triggered) {
                triggered = true
                change.consume()
                onSwipeUp()
                break
            }
        }
    }
}
