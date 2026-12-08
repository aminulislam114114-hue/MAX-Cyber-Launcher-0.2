package com.cyberos.nexuslauncher.home

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.cyberos.nexuslauncher.data.AppInfo
import com.cyberos.nexuslauncher.data.MaxStore
import com.cyberos.nexuslauncher.data.RingSlot
import com.cyberos.nexuslauncher.data.rememberAppIcon
import com.cyberos.nexuslauncher.gestures.DragTargetId
import com.cyberos.nexuslauncher.ui.HackerButton
import com.cyberos.nexuslauncher.ui.HackerDialog
import com.cyberos.nexuslauncher.ui.HackerField
import com.cyberos.nexuslauncher.ui.HackerPanel
import com.cyberos.nexuslauncher.ui.HackerText
import com.cyberos.nexuslauncher.ui.Hx
import com.example.R
import kotlin.math.roundToInt

/** Small popup shown when the home screen is long pressed. */
@Composable
fun HomeLongPressMenu(
  anchor: Offset,
  onDismiss: () -> Unit,
  onSettings: () -> Unit,
  onAddApps: () -> Unit,
  onCreateFolder: () -> Unit,
) {
  val cfg = LocalConfiguration.current
  val density = LocalDensity.current
  val w = with(density) { 230.dp.toPx() }
  val h = with(density) { 190.dp.toPx() }
  val sw = with(density) { cfg.screenWidthDp.dp.toPx() }
  val sh = with(density) { cfg.screenHeightDp.dp.toPx() }
  val x = (anchor.x - w / 2).coerceIn(12f, (sw - w - 12f).coerceAtLeast(12f))
  val y = (anchor.y - h - 24f).let { if (it < 40f) anchor.y + 24f else it }.coerceIn(40f, (sh - h - 40f).coerceAtLeast(40f))

  Popup(
    offset = IntOffset(x.roundToInt(), y.roundToInt()),
    onDismissRequest = onDismiss,
    properties = PopupProperties(focusable = true),
  ) {
    HackerPanel(Modifier.width(230.dp).testTag("home_long_press_menu")) {
      Column(Modifier.padding(vertical = 8.dp)) {
        HackerText("> MAX://MENU", Hx.dim, 11.sp, modifier = Modifier.padding(start = 14.dp, bottom = 4.dp))
        MenuRow("1", Icons.Default.Settings, stringResource(R.string.home_settings), "home_menu_settings") { onDismiss(); onSettings() }
        MenuRow("2", Icons.Default.Add, stringResource(R.string.home_add_apps), "home_menu_add_apps") { onDismiss(); onAddApps() }
        MenuRow("3", Icons.Default.Add, stringResource(R.string.home_create_folder), "home_menu_create_folder") { onDismiss(); onCreateFolder() }
      }
    }
  }
}

@Composable
private fun MenuRow(n: String, icon: ImageVector, text: String, tag: String, onClick: () -> Unit) {
  Row(
    Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp).testTag(tag),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    HackerText("$n //", Hx.dim, 12.sp)
    Spacer(Modifier.width(8.dp))
    Icon(icon, null, tint = Hx.green, modifier = Modifier.size(18.dp))
    Spacer(Modifier.width(10.dp))
    HackerText(text.uppercase(), Hx.green, 13.sp, bold = true)
  }
}

/** Multi select list of apps (used by Add apps, Create folder, Hidden vault). */
@Composable
fun AppPickerList(
  apps: List<AppInfo>,
  store: MaxStore,
  selected: MutableList<String>,
  modifier: Modifier = Modifier,
) {
  LazyColumn(modifier.heightIn(max = 360.dp)) {
    items(apps, key = { it.pkg }) { app ->
      val on = app.pkg in selected
      Row(
        Modifier.fillMaxWidth()
          .clickable { if (on) selected.remove(app.pkg) else selected.add(app.pkg) }
          .padding(vertical = 6.dp)
          .testTag("picker_app_${app.pkg}"),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val icon = rememberAppIcon(app.pkg)
        icon?.let { Image(it, null, Modifier.size(36.dp)) } ?: Spacer(Modifier.size(36.dp))
        Spacer(Modifier.width(12.dp))
        HackerText(store.label(app.pkg, app.label), Hx.green, 13.sp, modifier = Modifier.weight(1f), maxLines = 1)
        HackerText(if (on) "[x]" else "[ ]", if (on) Hx.cyan else Hx.dim, 14.sp, bold = true)
      }
    }
  }
}

@Composable
fun AppPickerDialog(
  title: String,
  apps: List<AppInfo>,
  store: MaxStore,
  withName: Boolean = false,
  onDismiss: () -> Unit,
  onConfirm: (name: String, pkgs: List<String>) -> Unit,
) {
  val selected = remember { mutableStateListOf<String>() }
  var name by remember { mutableStateOf("") }
  HackerDialog(onDismiss, title) {
    if (withName) {
      HackerField(name, { name = it }, stringResource(R.string.folder_name), modifier = Modifier.testTag("picker_folder_name_input"))
      Spacer(Modifier.height(10.dp))
    }
    HackerText(stringResource(R.string.select_apps).uppercase() + " [${selected.size}]", Hx.dim, 11.sp)
    Spacer(Modifier.height(6.dp))
    AppPickerList(apps, store, selected)
    Spacer(Modifier.height(10.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
      HackerButton(stringResource(R.string.cancel), onDismiss, Hx.dim)
      HackerButton(stringResource(R.string.create), { onConfirm(name, selected.toList()); onDismiss() }, modifier = Modifier.testTag("picker_confirm_button"))
    }
  }
}

/** Opens when a folder in the ring is tapped. Tap = launch, long press = take the app out of the folder. */
@Composable
fun FolderDialog(
  folder: RingSlot.Folder,
  store: MaxStore,
  apps: List<AppInfo>,
  onLaunch: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  HackerDialog(onDismiss, folder.name) {
    LazyVerticalGrid(GridCells.Fixed(4), Modifier.heightIn(max = 320.dp).testTag("folder_dialog_grid")) {
      items(folder.pkgs, key = { it }) { pkg ->
        val label = store.label(pkg, apps.firstOrNull { it.pkg == pkg }?.label ?: pkg)
        Column(
          Modifier.padding(6.dp)
            .pointerInput(pkg) {
              detectTapGestures(
                onTap = { onDismiss(); onLaunch(pkg) },
                onLongPress = { store.removeFromFolder(folder.id, pkg) },
              )
            }
            .testTag("folder_app_$pkg"),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          val icon = rememberAppIcon(pkg)
          icon?.let { Image(it, null, Modifier.size(44.dp)) } ?: Spacer(Modifier.size(44.dp))
          HackerText(label, Hx.green, 10.sp, maxLines = 1)
        }
      }
    }
  }
}

/** App actions sheet: futuristic sci-fi bottom HUD panel with Edit icon/name, Hide app, Lock/Unlock, Application info, Play Store, Uninstall. */
@Composable
fun AppActionsDialog(
  pkg: String,
  label: String,
  locked: Boolean,
  onAction: (DragTargetId) -> Unit,
  onDismiss: () -> Unit,
  showRemoveFromRing: Boolean = false,
  showAddToDock: Boolean = false,
  isInDock: Boolean = false,
) {
  val enterAnim = remember(pkg) { Animatable(0f) }
  LaunchedEffect(pkg) {
    enterAnim.animateTo(
      targetValue = 1f,
      animationSpec = tween(
        durationMillis = 220,
        easing = FastOutSlowInEasing
      )
    )
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = false
    )
  ) {
    val noRipple = remember { MutableInteractionSource() }
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black.copy(alpha = 0.62f * enterAnim.value))
        .clickable(interactionSource = noRipple, indication = null, onClick = onDismiss),
      contentAlignment = Alignment.BottomCenter
    ) {
      val sheetInteraction = remember { MutableInteractionSource() }
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 560.dp)
          .graphicsLayer {
            val t = enterAnim.value
            translationY = (1f - t) * 160f
            alpha = t.coerceIn(0f, 1f)
          }
          .clickable(interactionSource = sheetInteraction, indication = null, onClick = {})
          .testTag("app_actions_dialog")
      ) {
        // Futuristic Sci-Fi Chamfered Panel Backdrop & Geometric Frame
        Canvas(modifier = Modifier.matchParentSize()) {
          val w = size.width
          val h = size.height
          val cx = w / 2f
          val crownH = 54.dp.toPx().coerceAtMost(h * 0.22f)
          val topHalfW = minOf(48.dp.toPx(), w * 0.145f)
          val shoulderHalfW = minOf(88.dp.toPx(), w * 0.265f)
          val edgeBevel = 10.dp.toPx()

          // Side geometric wing fills outside the central trapezoidal crown
          val leftWing = Path().apply {
            moveTo(cx - shoulderHalfW - 40.dp.toPx(), crownH - 28.dp.toPx())
            lineTo(cx - shoulderHalfW - 14.dp.toPx(), crownH - 28.dp.toPx())
            lineTo(cx - shoulderHalfW + 8.dp.toPx(), crownH)
            lineTo(cx - shoulderHalfW - 22.dp.toPx(), crownH)
            close()
          }
          drawPath(leftWing, Color(0xFF34363A).copy(alpha = 0.80f))

          val rightWing = Path().apply {
            moveTo(cx + shoulderHalfW + 14.dp.toPx(), crownH - 28.dp.toPx())
            lineTo(cx + shoulderHalfW + 40.dp.toPx(), crownH - 28.dp.toPx())
            lineTo(cx + shoulderHalfW + 22.dp.toPx(), crownH)
            lineTo(cx + shoulderHalfW - 8.dp.toPx(), crownH)
            close()
          }
          drawPath(rightWing, Color(0xFF34363A).copy(alpha = 0.80f))

          // Main sheet silhouette with central trapezoidal crown
          val bodyPath = Path().apply {
            moveTo(0f, crownH)
            lineTo(cx - shoulderHalfW, crownH)
            lineTo(cx - topHalfW, 4.dp.toPx())
            lineTo(cx + topHalfW, 4.dp.toPx())
            lineTo(cx + shoulderHalfW, crownH)
            lineTo(w, crownH)
            lineTo(w, h)
            lineTo(0f, h)
            close()
          }
          drawPath(
            path = bodyPath,
            brush = Brush.verticalGradient(
              colors = listOf(
                Color(0xFF47494C),
                Color(0xFF3E4043),
                Color(0xFF343639)
              )
            )
          )

          val frameWhite = Color.White
          val borderStroke = 3.5.dp.toPx()

          // Left horizontal bar + left chamfered wing slashes
          drawLine(
            color = frameWhite,
            start = Offset(edgeBevel, crownH),
            end = Offset(cx - shoulderHalfW - 22.dp.toPx(), crownH),
            strokeWidth = borderStroke,
            cap = StrokeCap.Round
          )
          drawLine(
            color = frameWhite,
            start = Offset(cx - shoulderHalfW - 22.dp.toPx(), crownH),
            end = Offset(cx - shoulderHalfW - 38.dp.toPx(), crownH - 24.dp.toPx()),
            strokeWidth = borderStroke,
            cap = StrokeCap.Round
          )
          drawLine(
            color = frameWhite.copy(alpha = 0.90f),
            start = Offset(cx - shoulderHalfW - 4.dp.toPx(), crownH - 4.dp.toPx()),
            end = Offset(cx - shoulderHalfW - 18.dp.toPx(), crownH - 28.dp.toPx()),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
          )

          // Right horizontal bar + right chamfered wing slashes
          drawLine(
            color = frameWhite,
            start = Offset(w - edgeBevel, crownH),
            end = Offset(cx + shoulderHalfW + 22.dp.toPx(), crownH),
            strokeWidth = borderStroke,
            cap = StrokeCap.Round
          )
          drawLine(
            color = frameWhite,
            start = Offset(cx + shoulderHalfW + 22.dp.toPx(), crownH),
            end = Offset(cx + shoulderHalfW + 38.dp.toPx(), crownH - 24.dp.toPx()),
            strokeWidth = borderStroke,
            cap = StrokeCap.Round
          )
          drawLine(
            color = frameWhite.copy(alpha = 0.90f),
            start = Offset(cx + shoulderHalfW + 4.dp.toPx(), crownH - 4.dp.toPx()),
            end = Offset(cx + shoulderHalfW + 18.dp.toPx(), crownH - 28.dp.toPx()),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
          )

          // Central trapezoidal crown slopes + thick bright top cap
          drawLine(
            color = frameWhite,
            start = Offset(cx - shoulderHalfW + 4.dp.toPx(), crownH),
            end = Offset(cx - topHalfW, 4.dp.toPx()),
            strokeWidth = borderStroke,
            cap = StrokeCap.Round
          )
          drawLine(
            color = frameWhite,
            start = Offset(cx + topHalfW, 4.dp.toPx()),
            end = Offset(cx + shoulderHalfW - 4.dp.toPx(), crownH),
            strokeWidth = borderStroke,
            cap = StrokeCap.Round
          )
          // Thick horizontal top crown bridge
          val topBridge = Path().apply {
            moveTo(cx - topHalfW - 2.dp.toPx(), 10.dp.toPx())
            lineTo(cx - topHalfW + 4.dp.toPx(), 0f)
            lineTo(cx + topHalfW - 4.dp.toPx(), 0f)
            lineTo(cx + topHalfW + 2.dp.toPx(), 10.dp.toPx())
            close()
          }
          drawPath(topBridge, frameWhite)

          // Bottom horizontal circuit bars ending in glowing circular terminal nodes
          val bottomBarY = (h - 22.dp.toPx()).coerceAtLeast(crownH + 60.dp.toPx())
          val nodeLeftX = w * 0.34f
          val nodeRightX = w * 0.66f
          drawLine(
            color = frameWhite,
            start = Offset(0f, bottomBarY),
            end = Offset(nodeLeftX, bottomBarY),
            strokeWidth = 4.dp.toPx(),
            cap = StrokeCap.Round
          )
          drawCircle(
            color = frameWhite,
            radius = 6.dp.toPx(),
            center = Offset(nodeLeftX, bottomBarY - 2.dp.toPx())
          )
          drawLine(
            color = frameWhite,
            start = Offset(nodeRightX, bottomBarY),
            end = Offset(w, bottomBarY),
            strokeWidth = 4.dp.toPx(),
            cap = StrokeCap.Round
          )
          drawCircle(
            color = frameWhite,
            radius = 6.dp.toPx(),
            center = Offset(nodeRightX, bottomBarY - 2.dp.toPx())
          )
        }

        Column(
          modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(top = 18.dp, bottom = 36.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          // Crown Header: App Icon + Uppercase App Name
          val icon = rememberAppIcon(pkg)
          Box(
            modifier = Modifier
              .size(58.dp)
              .clip(RoundedCornerShape(18.dp))
              .background(Color.White.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
          ) {
            icon?.let {
              Image(
                bitmap = it,
                contentDescription = label,
                modifier = Modifier.size(54.dp)
              )
            } ?: Spacer(Modifier.size(54.dp))
          }

          Spacer(Modifier.height(10.dp))

          Text(
            text = label.uppercase(),
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.6.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 32.dp)
          )

          Spacer(Modifier.height(34.dp))

          // Top 3 Quick Actions: EDIT APP ICON | HIDE APP | LOCK APP
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Top
          ) {
            SciFiTopAction(
              label = stringResource(R.string.act_edit_icon),
              tag = "action_edit_icon",
              onClick = { onDismiss(); onAction(DragTargetId.EDIT_ICON) },
              iconContent = { EditSquareIcon(Modifier.size(32.dp)) }
            )
            SciFiTopAction(
              label = stringResource(R.string.act_hide),
              tag = "action_hide",
              onClick = { onDismiss(); onAction(DragTargetId.HIDE) },
              iconContent = {
                Icon(
                  imageVector = Icons.Default.VisibilityOff,
                  contentDescription = stringResource(R.string.act_hide),
                  tint = Color.White,
                  modifier = Modifier.size(32.dp)
                )
              }
            )
            SciFiTopAction(
              label = stringResource(if (locked) R.string.act_unlock else R.string.act_lock),
              tag = "action_lock",
              onClick = { onDismiss(); onAction(DragTargetId.LOCK) },
              iconContent = {
                Icon(
                  imageVector = if (locked) Icons.Default.LockOpen else Icons.Default.Lock,
                  contentDescription = stringResource(if (locked) R.string.act_unlock else R.string.act_lock),
                  tint = Color.White,
                  modifier = Modifier.size(32.dp)
                )
              }
            )
          }

          Spacer(Modifier.height(30.dp))

          // Lower Vertical List: APPLICATION INFO, PLAY STORE, UNINSTALL (+ optional REMOVE FROM RING)
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            SciFiListAction(
              text = stringResource(R.string.act_application_info),
              tag = "action_app_info",
              onClick = { onDismiss(); onAction(DragTargetId.APP_INFO) },
              iconContent = {
                Text(
                  text = "i",
                  color = Color.White,
                  fontSize = 24.sp,
                  fontStyle = FontStyle.Italic,
                  fontFamily = FontFamily.Serif,
                  fontWeight = FontWeight.Bold
                )
              }
            )
            SciFiListAction(
              text = stringResource(R.string.act_play_store),
              tag = "action_play_store",
              onClick = { onDismiss(); onAction(DragTargetId.PLAY_STORE) },
              iconContent = {
                Icon(
                  imageVector = Icons.Default.PlayArrow,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(26.dp)
                )
              }
            )
            SciFiListAction(
              text = stringResource(R.string.act_uninstall),
              tag = "action_uninstall",
              onClick = { onDismiss(); onAction(DragTargetId.UNINSTALL) },
              iconContent = {
                Icon(
                  imageVector = Icons.Default.Delete,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(24.dp)
                )
              }
            )
            if (showAddToDock) {
              SciFiListAction(
                text = stringResource(if (isInDock) R.string.act_remove_from_dock else R.string.act_add_to_dock),
                tint = if (isInDock) Color(0xFFFF8A8A) else Hx.cyan,
                tag = "action_add_to_dock",
                onClick = { onDismiss(); onAction(DragTargetId.ADD_TO_DOCK) },
                iconContent = {
                  Icon(
                    imageVector = if (isInDock) Icons.Default.Delete else Icons.Default.Add,
                    contentDescription = null,
                    tint = if (isInDock) Color(0xFFFF8A8A) else Hx.cyan,
                    modifier = Modifier.size(22.dp)
                  )
                }
              )
            }
            if (showRemoveFromRing) {
              SciFiListAction(
                text = stringResource(R.string.act_remove),
                tint = Color.White.copy(alpha = 0.82f),
                tag = "action_remove_ring",
                onClick = { onDismiss(); onAction(DragTargetId.REMOVE) },
                iconContent = {
                  Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.82f),
                    modifier = Modifier.size(22.dp)
                  )
                }
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun EditSquareIcon(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val stroke = 2.4.dp.toPx()
    // Open top-right square frame
    val boxPath = Path().apply {
      moveTo(w * 0.56f, h * 0.16f)
      lineTo(w * 0.14f, h * 0.16f)
      lineTo(w * 0.14f, h * 0.86f)
      lineTo(w * 0.84f, h * 0.86f)
      lineTo(w * 0.84f, h * 0.46f)
    }
    drawPath(
      path = boxPath,
      color = Color.White,
      style = Stroke(
        width = stroke,
        cap = StrokeCap.Square
      )
    )
    // Diagonal pencil cutting into top-right corner
    drawLine(
      color = Color.White,
      start = Offset(w * 0.42f, h * 0.58f),
      end = Offset(w * 0.88f, h * 0.12f),
      strokeWidth = stroke * 1.45f,
      cap = StrokeCap.Round
    )
  }
}

@Composable
private fun SciFiTopAction(
  label: String,
  tag: String,
  onClick: () -> Unit,
  iconContent: @Composable () -> Unit,
) {
  Column(
    modifier = Modifier
      .width(104.dp)
      .minimumInteractiveComponentSize()
      .clickable(onClick = onClick)
      .padding(vertical = 8.dp)
      .testTag(tag),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Box(
      modifier = Modifier.size(36.dp),
      contentAlignment = Alignment.Center
    ) {
      iconContent()
    }
    Spacer(Modifier.height(12.dp))
    Text(
      text = label.uppercase(),
      color = Color.White,
      fontSize = 11.5.sp,
      fontWeight = FontWeight.Bold,
      letterSpacing = 0.9.sp,
      textAlign = TextAlign.Center,
      maxLines = 2
    )
  }
}

@Composable
private fun SciFiListAction(
  text: String,
  tint: Color = Color.White,
  tag: String,
  onClick: () -> Unit,
  iconContent: @Composable () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .height(52.dp)
      .clickable(onClick = onClick)
      .padding(horizontal = 6.dp)
      .testTag(tag),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = Modifier.size(32.dp),
      contentAlignment = Alignment.Center
    ) {
      iconContent()
    }
    Spacer(Modifier.width(18.dp))
    Text(
      text = text.uppercase(),
      color = tint,
      fontSize = 14.sp,
      fontWeight = FontWeight.Bold,
      letterSpacing = 1.2.sp,
      maxLines = 1
    )
  }
}

/** Change the name and logo of an app inside MAX using Android Photo Picker (Play Policy compliant). */
@Composable
fun EditAppDialog(pkg: String, defaultLabel: String, store: MaxStore, onDismiss: () -> Unit) {
  val ctx = LocalContext.current
  var name by remember(pkg, defaultLabel) { mutableStateOf(store.label(pkg, defaultLabel)) }
  val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    if (uri != null) {
      runCatching {
        val src = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
        if (src != null) {
          val s = minOf(src.width, src.height)
          val sq = Bitmap.createBitmap(src, (src.width - s) / 2, (src.height - s) / 2, s, s)
          store.saveIcon(pkg, Bitmap.createScaledBitmap(sq, 192, 192, true))
        }
      }
    }
  }
  HackerDialog(onDismiss, stringResource(R.string.act_edit_icon)) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.testTag("edit_app_dialog")) {
      val icon = rememberAppIcon(pkg)
      icon?.let { Image(it, null, Modifier.size(56.dp)) } ?: Spacer(Modifier.size(56.dp))
      Spacer(Modifier.width(12.dp))
      HackerButton(
        stringResource(R.string.pick_image),
        { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        Hx.cyan,
        modifier = Modifier.testTag("edit_app_pick_image"),
      )
    }
    Spacer(Modifier.height(10.dp))
    HackerField(name, { name = it }, stringResource(R.string.app_name_label), modifier = Modifier.testTag("edit_app_name_input"))
    Spacer(Modifier.height(12.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
      HackerButton(stringResource(R.string.reset), {
        store.resetIcon(pkg); store.setName(pkg, null); onDismiss()
      }, Hx.amber, modifier = Modifier.testTag("edit_app_reset_button"))
      HackerButton(stringResource(R.string.cancel), onDismiss, Hx.dim)
      HackerButton(stringResource(R.string.save), {
        store.setName(pkg, name.takeIf { it.isNotBlank() && it != defaultLabel })
        onDismiss()
      }, modifier = Modifier.testTag("edit_app_save_button"))
    }
  }
}
