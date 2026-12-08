package com.cyberos.nexuslauncher.home

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.data.AppInfo
import com.cyberos.nexuslauncher.data.AppRepository
import com.cyberos.nexuslauncher.data.MaxStore
import com.cyberos.nexuslauncher.data.RingSlot
import com.cyberos.nexuslauncher.data.rememberAppIcon
import com.cyberos.nexuslauncher.dialer.HackerDialerScreen
import com.cyberos.nexuslauncher.drawer.AppItem
import com.cyberos.nexuslauncher.gestures.AppDragGhost
import com.cyberos.nexuslauncher.gestures.AppDragState
import com.cyberos.nexuslauncher.gestures.DragTargetId
import com.cyberos.nexuslauncher.gestures.TargetBubble
import com.cyberos.nexuslauncher.gestures.appDragSource
import com.cyberos.nexuslauncher.gestures.homeTapGestures
import com.cyberos.nexuslauncher.gestures.twoFingerZoomIn
import com.cyberos.nexuslauncher.lock.AppLockGate
import com.cyberos.nexuslauncher.service.ScreenLocker
import com.cyberos.nexuslauncher.ui.HackerText
import com.cyberos.nexuslauncher.ui.Hx
import com.cyberos.nexuslauncher.vault.HiddenNotesScreen
import com.cyberos.nexuslauncher.vault.HiddenVaultScreen
import com.example.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class HomeMode { RING, SWITCH }
enum class MaxScreen { NONE, VAULT, NOTES, DIALER }

/** Holds the state of all home screen & app management overlays. Create with rememberMaxHome(). */
@Stable
class MaxHomeController(ctx: Context) {
  private val app = ctx.applicationContext
  val store: MaxStore = MaxStore.get(app)
  val drag = AppDragState()

  var screen by mutableStateOf(MaxScreen.NONE)
  var popupAt by mutableStateOf<Offset?>(null)
  var showAddApps by mutableStateOf(false)
  var showCreateFolder by mutableStateOf(false)
  var openFolderId by mutableStateOf<String?>(null)
  var actionsFor by mutableStateOf<String?>(null)
  var editFor by mutableStateOf<String?>(null)
  var pendingLaunch by mutableStateOf<String?>(null)
  var pendingLaunchAction by mutableStateOf<(() -> Unit)?>(null)

  /** Launches an app. Locked apps ask for fingerprint / PIN first. */
  fun launch(pkg: String, onUnlocked: (() -> Unit)? = null) {
    if (store.isLocked(pkg) && store.hasPin) {
      pendingLaunch = pkg
      pendingLaunchAction = onUnlocked
    } else {
      if (onUnlocked != null) onUnlocked() else AppRepository.launch(app, pkg)
    }
  }

  /** Call this when a slot of the orbit ring is tapped. */
  fun onSlotClick(slot: RingSlot, onLaunchApp: ((String) -> Unit)? = null) {
    when (slot) {
      is RingSlot.App -> launch(slot.pkg) { onLaunchApp?.invoke(slot.pkg) ?: AppRepository.launch(app, slot.pkg) }
      is RingSlot.Folder -> openFolderId = slot.id
      is RingSlot.Special -> if (slot.id == "dialer") screen = MaxScreen.DIALER
    }
  }

  /** Put this on every app icon of the orbit ring: tap launches, long press + drag shows (i) and remove zones. */
  fun ringAppModifier(pkg: String): Modifier =
    Modifier.appDragSource(drag, pkg, onDrop = { p, t -> onOrbitDrop(p, t) }, onTap = { launch(pkg) })

  private fun onOrbitDrop(pkg: String, target: DragTargetId?) {
    when (target) {
      DragTargetId.MENU_INFO -> actionsFor = pkg
      DragTargetId.REMOVE -> store.removeApp(pkg)
      else -> Unit
    }
  }

  /** Runs one of the app actions (used by the drawer drop zones and the actions menu). */
  fun perform(pkg: String, target: DragTargetId?) {
    when (target) {
      DragTargetId.EDIT_ICON -> editFor = pkg
      DragTargetId.HIDE -> { store.hide(pkg); store.removeApp(pkg) }
      DragTargetId.LOCK -> when {
        store.isLocked(pkg) -> store.unlockApp(pkg)
        !store.hasPin -> toast(R.string.lock_need_pin)
        else -> store.lockApp(pkg)
      }
      DragTargetId.PLAY_STORE -> openPlayStore(pkg)
      DragTargetId.APP_INFO -> start(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")))
      DragTargetId.UNINSTALL -> start(Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg")))
      DragTargetId.MENU_INFO -> actionsFor = pkg
      DragTargetId.REMOVE -> store.removeApp(pkg)
      DragTargetId.ADD_TO_DOCK -> {
        if (pkg in store.dockApps) store.removeDockApp(pkg) else store.addDockApps(listOf(pkg))
      }
      null -> Unit
    }
  }

  private fun openPlayStore(pkg: String) {
    try { start(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg"))) }
    catch (_: ActivityNotFoundException) { start(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg"))) }
  }

  private fun start(i: Intent) {
    runCatching { app.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
  }

  fun toast(@StringRes res: Int) { Toast.makeText(app, app.getString(res), Toast.LENGTH_SHORT).show() }
}

@Composable
fun rememberMaxHome(): MaxHomeController {
  val ctx = LocalContext.current.applicationContext
  return remember(ctx) { MaxHomeController(ctx) }
}

/**
 * Wrap the home HUD with this. Adds:
 *  - double tap = lock screen, long press = MAX menu, two-finger zoom in = hidden vault / hidden notes
 *  - folder dialog, app actions dialog, edit app icon/name dialog, app lock gate, hacker dialer
 */
@Composable
fun MaxHomeLayer(
  controller: MaxHomeController,
  homeMode: HomeMode,
  apps: List<AppItem>,
  onOpenSettings: () -> Unit,
  onLaunchPkg: (String) -> Unit,
  modifier: Modifier = Modifier,
  centerYFraction: Float = 0.47f,
  showOverlays: Boolean = true,
  content: @Composable BoxScope.() -> Unit,
) {
  val ctx = LocalContext.current
  val store = controller.store
  val scope = rememberCoroutineScope()
  val appInfos = remember(apps) {
    apps.map { AppInfo(pkg = it.packageName, label = it.label, installTime = it.installTime) }
  }

  Box(
    modifier.fillMaxSize()
      .homeTapGestures(
        onDoubleTap = { if (store.doubleTapLock) ScreenLocker.lock(ctx) },
        onLongPress = { pos ->
          scope.launch {
            delay(80)
            if (!controller.drag.active && !controller.drag.justEnded) controller.popupAt = pos
          }
        },
      )
      .twoFingerZoomIn(centerYFraction = centerYFraction) {
        controller.screen = if (homeMode == HomeMode.RING) MaxScreen.VAULT else MaxScreen.NOTES
      }
  ) {
    content()
    OrbitDragTargets(controller.drag, Modifier.align(BiasAlignment(0f, centerYFraction * 2f - 1f)))
    AppDragGhost(controller.drag)
    if (showOverlays) {
      MaxOverlays(controller, appInfos, onOpenSettings, onLaunchPkg)
    }
  }
}

/** The two drop zones that appear in the middle of the ring while an app is held. */
@Composable
fun OrbitDragTargets(state: AppDragState, modifier: Modifier = Modifier) {
  if (!state.active) return
  Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
    HackerText(
      (state.hovered?.let { stringResource(it.labelRes) } ?: stringResource(R.string.act_release)).uppercase(),
      Hx.cyan, 12.sp, bold = true,
    )
    Spacer(Modifier.size(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(36.dp)) {
      TargetBubble(DragTargetId.MENU_INFO, Icons.Default.Info, state, Hx.cyan)
      TargetBubble(DragTargetId.REMOVE, Icons.Default.Delete, state, Hx.red)
    }
  }
}

@Composable
fun MaxOverlays(
  c: MaxHomeController,
  apps: List<AppInfo>,
  onOpenSettings: () -> Unit,
  onLaunchPkg: ((String) -> Unit)? = null,
) {
  val ctx = LocalContext.current
  val store = c.store
  val hiddenSet = store.hidden.toSet()
  val visible = apps.filter { it.pkg !in hiddenSet }
  fun nameOf(pkg: String) = store.label(pkg, apps.firstOrNull { it.pkg == pkg }?.label ?: pkg)

  c.popupAt?.let {
    HomeLongPressMenu(
      anchor = it,
      onDismiss = { c.popupAt = null },
      onSettings = onOpenSettings,
      onAddApps = { c.showAddApps = true },
      onCreateFolder = { c.showCreateFolder = true },
    )
  }
  if (c.showAddApps) {
    AppPickerDialog(
      stringResource(R.string.home_add_apps),
      visible,
      store,
      onDismiss = { c.showAddApps = false },
      onConfirm = { _, pkgs -> store.addApps(pkgs) },
    )
  }
  if (c.showCreateFolder) {
    AppPickerDialog(
      stringResource(R.string.home_create_folder),
      visible,
      store,
      withName = true,
      onDismiss = { c.showCreateFolder = false },
      onConfirm = { name, pkgs -> store.createFolder(name, pkgs) },
    )
  }
  c.openFolderId?.let { id ->
    val folder = store.ring.firstOrNull { it is RingSlot.Folder && it.id == id } as? RingSlot.Folder
    if (folder == null) {
      LaunchedEffect(id) { c.openFolderId = null }
    } else {
      FolderDialog(
        folder, store, apps,
        onLaunch = { pkg -> c.launch(pkg) { onLaunchPkg?.invoke(pkg) ?: AppRepository.launch(ctx, pkg) } },
        onDismiss = { c.openFolderId = null },
      )
    }
  }
  c.actionsFor?.let { pkg ->
    AppActionsDialog(
      pkg = pkg,
      label = nameOf(pkg),
      locked = store.isLocked(pkg),
      onAction = { c.perform(pkg, it) },
      onDismiss = { c.actionsFor = null },
      showRemoveFromRing = store.ring.any { it is RingSlot.App && it.pkg == pkg },
      showAddToDock = true,
      isInDock = pkg in store.dockApps,
    )
  }
  c.editFor?.let { pkg ->
    EditAppDialog(
      pkg,
      apps.firstOrNull { it.pkg == pkg }?.label ?: pkg,
      store,
      onDismiss = { c.editFor = null },
    )
  }
  c.pendingLaunch?.let { pkg ->
    AppLockGate(
      nameOf(pkg),
      store,
      onSuccess = {
        val action = c.pendingLaunchAction
        c.pendingLaunch = null
        c.pendingLaunchAction = null
        if (action != null) action() else AppRepository.launch(ctx, pkg)
      },
      onCancel = {
        c.pendingLaunch = null
        c.pendingLaunchAction = null
      },
    )
  }
  when (c.screen) {
    MaxScreen.VAULT -> HiddenVaultScreen(store, apps, onClose = { c.screen = MaxScreen.NONE })
    MaxScreen.NOTES -> HiddenNotesScreen(store, onClose = { c.screen = MaxScreen.NONE })
    MaxScreen.DIALER -> HackerDialerScreen(store, onClose = { c.screen = MaxScreen.NONE })
    MaxScreen.NONE -> Unit
  }
}

/** Icon for one orbit ring slot: app icon, folder (mini grid) or special shortcut. */
@Composable
fun RingSlotIcon(slot: RingSlot, size: Dp, modifier: Modifier = Modifier) {
  when (slot) {
    is RingSlot.App -> {
      val icon = rememberAppIcon(slot.pkg)
      if (icon != null) Image(icon, null, modifier.size(size)) else Spacer(modifier.size(size))
    }
    is RingSlot.Folder -> Box(
      modifier.size(size).clip(CircleShape).background(Hx.panel).border(1.5.dp, Hx.cyan, CircleShape).padding(size / 7),
      contentAlignment = Alignment.Center,
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        slot.pkgs.take(4).chunked(2).forEach { row ->
          Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            row.forEach { p ->
              val ic = rememberAppIcon(p)
              if (ic != null) Image(ic, null, Modifier.size(size / 2.8f)) else Spacer(Modifier.size(size / 2.8f))
            }
          }
        }
      }
    }
    is RingSlot.Special -> Box(
      modifier.size(size).clip(CircleShape).background(Hx.panel).border(1.5.dp, Hx.green, CircleShape),
      contentAlignment = Alignment.Center,
    ) { Icon(Icons.Default.Call, null, tint = Hx.green, modifier = Modifier.padding(size / 4).size(size / 2)) }
  }
}
