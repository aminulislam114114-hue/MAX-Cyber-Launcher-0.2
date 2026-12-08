package com.cyberos.nexuslauncher.gestures

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

/** Double tap on empty space = onDoubleTap, long press = onLongPress(position). Taps on children are not affected. */
fun Modifier.homeTapGestures(onDoubleTap: () -> Unit, onLongPress: (Offset) -> Unit): Modifier = composed {
  val dt by rememberUpdatedState(onDoubleTap)
  val lp by rememberUpdatedState(onLongPress)
  pointerInput(Unit) {
    detectTapGestures(onDoubleTap = { dt() }, onLongPress = { lp(it) })
  }
}

/**
 * Very fast two-finger zoom in around the centre of the ring.
 * Needs the fingers to spread by [minRatio] within [maxMillis] after the second finger lands.
 * It only watches the touches (never consumes them), so every other gesture keeps working.
 */
fun Modifier.twoFingerZoomIn(
  enabled: Boolean = true,
  centerYFraction: Float = 0.47f,
  radiusFraction: Float = 0.32f,
  minRatio: Float = 1.35f,
  maxMillis: Long = 450L,
  onTrigger: () -> Unit,
): Modifier = composed {
  val cb by rememberUpdatedState(onTrigger)
  pointerInput(enabled, centerYFraction, radiusFraction) {
    if (!enabled) return@pointerInput
    awaitEachGesture {
      awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
      var startDist = 0f
      var startTime = 0L
      var fired = false
      val c = Offset(size.width / 2f, size.height * centerYFraction)
      val r = minOf(size.width, size.height) * radiusFraction
      do {
        val event = awaitPointerEvent(PointerEventPass.Initial)
        val pts = event.changes.filter { it.pressed }
        if (pts.size >= 2 && !fired) {
          val d = (pts[0].position - pts[1].position).getDistance()
          val mid = (pts[0].position + pts[1].position) / 2f
          val now = pts[0].uptimeMillis
          if (startDist == 0f) {
            startDist = d; startTime = now
          } else if (d / startDist >= minRatio) {
            if (now - startTime <= maxMillis && (mid - c).getDistance() <= r) {
              fired = true
              cb()
            } else {
              startDist = d; startTime = now
            }
          }
        } else if (pts.size < 2) {
          startDist = 0f
        }
      } while (event.changes.any { it.pressed })
    }
  }
}
