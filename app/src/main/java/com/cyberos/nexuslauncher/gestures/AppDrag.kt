package com.cyberos.nexuslauncher.gestures

import android.os.SystemClock
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.cyberos.nexuslauncher.data.rememberAppIcon
import com.example.R
import kotlin.math.roundToInt

/** Every drop zone used by "long press an app, drag it onto an icon". */
enum class DragTargetId(@StringRes val labelRes: Int) {
  MENU_INFO(R.string.act_info),
  REMOVE(R.string.act_remove),
  EDIT_ICON(R.string.act_edit_icon),
  HIDE(R.string.act_hide),
  LOCK(R.string.act_lock),
  PLAY_STORE(R.string.act_play_store),
  APP_INFO(R.string.act_info),
  UNINSTALL(R.string.act_uninstall),
  ADD_TO_DOCK(R.string.act_add_to_dock),
}

@Stable
class AppDragState {
  var activePkg by mutableStateOf<String?>(null)
    private set
  var pointer by mutableStateOf(Offset.Zero)
    private set
  var hovered by mutableStateOf<DragTargetId?>(null)
    private set

  private val targets = HashMap<DragTargetId, Rect>()
  private var lastEnd = 0L

  val active: Boolean get() = activePkg != null

  /** true for a moment after a drag ended, so the release is not treated as a tap */
  val justEnded: Boolean get() = SystemClock.uptimeMillis() - lastEnd < 400

  fun registerTarget(id: DragTargetId, rect: Rect) { targets[id] = rect }
  fun unregisterTarget(id: DragTargetId) { targets.remove(id) }

  fun start(pkg: String, at: Offset) { activePkg = pkg; pointer = at; hovered = hit(at) }
  fun move(delta: Offset) { pointer += delta; hovered = hit(pointer) }

  /** Ends the drag. Returns the app and the icon it was dropped on (null = dropped elsewhere). */
  fun end(): Pair<String, DragTargetId?>? {
    val p = activePkg ?: return null
    val h = hovered
    activePkg = null; hovered = null; lastEnd = SystemClock.uptimeMillis()
    return p to h
  }

  fun cancel() { activePkg = null; hovered = null; lastEnd = SystemClock.uptimeMillis() }

  private fun hit(p: Offset): DragTargetId? =
    targets.entries.firstOrNull { it.value.inflate(16f).contains(p) }?.key
}

/** Tap = onTap, long press then drag = shows drop zones and calls onDrop when released. */
fun Modifier.appDragSource(
  state: AppDragState,
  pkg: String,
  onDrop: (String, DragTargetId?) -> Unit,
  onTap: () -> Unit,
): Modifier = composed {
  val holder = remember { arrayOfNulls<LayoutCoordinates>(1) }
  val drop by rememberUpdatedState(onDrop)
  val tap by rememberUpdatedState(onTap)
  this
    .onGloballyPositioned { holder[0] = it }
    .pointerInput(pkg) { detectTapGestures(onTap = { if (!state.justEnded) tap() }) }
    .pointerInput(pkg) {
      detectDragGesturesAfterLongPress(
        onDragStart = { off -> state.start(pkg, holder[0]?.localToRoot(off) ?: off) },
        onDrag = { change, amount -> change.consume(); state.move(amount) },
        onDragEnd = { state.end()?.let { (p, t) -> drop(p, t) } },
        onDragCancel = { state.cancel() },
      )
    }
}

/** Marks a composable as a drop zone. */
fun Modifier.dragTarget(state: AppDragState, id: DragTargetId): Modifier = composed {
  DisposableEffect(id) { onDispose { state.unregisterTarget(id) } }
  onGloballyPositioned { state.registerTarget(id, it.boundsInRoot()) }
}

/** The app icon that follows the finger while dragging. Put it once, on top of everything. */
@Composable
fun AppDragGhost(state: AppDragState, modifier: Modifier = Modifier) {
  var origin by remember { mutableStateOf(Offset.Zero) }
  val density = LocalDensity.current
  Box(modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() }) {
    val pkg = state.activePkg
    if (pkg != null) {
      val icon = rememberAppIcon(pkg)
      val half = with(density) { 34.dp.toPx() }
      Box(
        Modifier
          .offset { IntOffset((state.pointer.x - origin.x - half).roundToInt(), (state.pointer.y - origin.y - half * 2.2f).roundToInt()) }
          .size(68.dp)
          .graphicsLayer { scaleX = 1.15f; scaleY = 1.15f; alpha = 0.95f }
      ) {
        icon?.let { Image(it, null, Modifier.fillMaxSize()) }
      }
    }
  }
}

/** Round neon drop zone with an icon. Grows when the dragged app is above it. */
@Composable
fun TargetBubble(
  id: DragTargetId,
  icon: ImageVector,
  state: AppDragState,
  tint: Color,
  modifier: Modifier = Modifier,
  size: Dp = 58.dp,
) {
  val hot = state.hovered == id
  val scale by animateFloatAsState(if (hot) 1.25f else 1f, label = "bubble")
  Box(
    modifier
      .testTag("drag_target_${id.name.lowercase()}")
      .size(size)
      .dragTarget(state, id)
      .graphicsLayer { scaleX = scale; scaleY = scale }
      .clip(CircleShape)
      .background(tint.copy(alpha = if (hot) 0.35f else 0.12f))
      .border(2.dp, tint.copy(alpha = if (hot) 1f else 0.6f), CircleShape),
    contentAlignment = Alignment.Center,
  ) {
    Icon(icon, contentDescription = null, tint = tint)
  }
}
