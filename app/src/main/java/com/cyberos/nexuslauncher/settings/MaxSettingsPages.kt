package com.cyberos.nexuslauncher.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.cyberos.nexuslauncher.data.AppInfo
import com.cyberos.nexuslauncher.data.MaxStore
import com.cyberos.nexuslauncher.data.rememberAppIcon
import com.cyberos.nexuslauncher.drawer.AppItem
import com.cyberos.nexuslauncher.home.AppPickerDialog
import com.cyberos.nexuslauncher.i18n.LanguageManager
import com.cyberos.nexuslauncher.lock.PinPad
import com.cyberos.nexuslauncher.lock.canUseBiometric
import com.cyberos.nexuslauncher.ui.HackerButton
import com.cyberos.nexuslauncher.ui.HackerPanel
import com.cyberos.nexuslauncher.ui.HackerText
import com.cyberos.nexuslauncher.ui.Hx
import com.example.R

private fun Context.findActivity(): Activity? {
  var c: Context = this
  while (c is ContextWrapper) {
    if (c is Activity) return c
    c = c.baseContext
  }
  return null
}

@Composable
fun LanguageSettingsPage(
  modifier: Modifier = Modifier,
  onLanguageApplied: ((String) -> Unit)? = null
) {
  val context = LocalContext.current
  val activity = remember(context) { context.findActivity() }
  var selectedTag by remember { mutableStateOf(LanguageManager.current(context).tag) }
  var query by remember { mutableStateOf("") }

  val filtered = remember(query) {
    if (query.isBlank()) LanguageManager.all
    else LanguageManager.all.filter {
      it.native.contains(query, ignoreCase = true) || it.tag.contains(query, ignoreCase = true)
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp, vertical = 14.dp)
      .testTag("language_settings_page"),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    CyberSettingsGroup {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Icon(Icons.Default.Search, contentDescription = null, tint = CyberSettingsPalette.Accent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        BasicTextField(
          value = query,
          onValueChange = { query = it },
          singleLine = true,
          textStyle = TextStyle(color = CyberSettingsPalette.TextPrimary, fontSize = 14.sp),
          cursorBrush = SolidColor(CyberSettingsPalette.Accent),
          modifier = Modifier.fillMaxWidth().testTag("language_search_input"),
          decorationBox = { inner ->
            if (query.isEmpty()) Text("Search 16 languages...", color = CyberSettingsPalette.TextMuted, fontSize = 14.sp)
            inner()
          }
        )
      }
    }

    CyberSettingsSectionLabel("Supported Languages (${filtered.size})")

    CyberSettingsGroup(modifier = Modifier.weight(1f)) {
      LazyColumn(contentPadding = PaddingValues(vertical = 4.dp)) {
        items(filtered, key = { it.tag }) { lang ->
          val active = lang.tag == selectedTag
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                selectedTag = lang.tag
                onLanguageApplied?.invoke(lang.tag)
                if (activity is com.cyberos.nexuslauncher.MainActivity) {
                  LanguageManager.apply(activity, lang.tag)
                } else {
                  context.getSharedPreferences(MaxStore.PREFS, Context.MODE_PRIVATE)
                    .edit().putString("lang", lang.tag).apply()
                }
              }
              .padding(horizontal = 16.dp, vertical = 14.dp)
              .testTag("lang_item_${lang.tag}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.Language,
                contentDescription = null,
                tint = if (active) CyberSettingsPalette.Accent else CyberSettingsPalette.IconDefault,
                modifier = Modifier.size(18.dp)
              )
              Spacer(Modifier.width(14.dp))
              Column {
                Text(
                  text = lang.native,
                  color = if (active) CyberSettingsPalette.Accent else CyberSettingsPalette.TextPrimary,
                  fontSize = 14.sp,
                  fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                )
                Text(
                  text = lang.tag.uppercase(),
                  color = CyberSettingsPalette.TextSecondary,
                  fontSize = 11.sp,
                  fontFamily = FontFamily.Monospace
                )
              }
            }
            if (active) {
              Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Selected",
                tint = CyberSettingsPalette.Accent,
                modifier = Modifier.size(18.dp)
              )
            }
          }
          CyberSettingsDivider(insetStart = true)
        }
      }
    }
  }
}

@Composable
fun AppLockSettingsPage(
  store: MaxStore,
  installedApps: List<AppItem>,
  modifier: Modifier = Modifier
) {
  val ctx = LocalContext.current
  val bioAvailable = remember(ctx) { canUseBiometric(ctx) }
  var showPinSetup by remember { mutableStateOf(false) }
  var pendingLockPkg by remember { mutableStateOf<String?>(null) }
  var query by remember { mutableStateOf("") }

  val filteredApps = remember(installedApps, query) {
    val sorted = installedApps.sortedBy { store.label(it.packageName, it.displayName).lowercase() }
    if (query.isBlank()) sorted
    else sorted.filter {
      store.label(it.packageName, it.displayName).contains(query, ignoreCase = true) ||
        it.packageName.contains(query, ignoreCase = true)
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp, vertical = 14.dp)
      .testTag("app_lock_settings_page"),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    CyberSettingsSectionLabel("Security Credentials")

    CyberSettingsGroup {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(
            imageVector = Icons.Default.Key,
            contentDescription = null,
            tint = if (store.hasPin) CyberSettingsPalette.Accent else CyberSettingsPalette.Danger,
            modifier = Modifier.size(20.dp)
          )
          Spacer(Modifier.width(14.dp))
          Column {
            Text(
              text = if (store.hasPin) "4-Digit Security PIN Active" else "No Security PIN Set",
              color = CyberSettingsPalette.TextPrimary,
              fontSize = 14.sp,
              fontWeight = FontWeight.Medium
            )
            Text(
              text = "${store.lockedApps.size} apps currently protected",
              color = CyberSettingsPalette.TextSecondary,
              fontSize = 11.5.sp
            )
          }
        }

        OutlinedButton(
          onClick = { pendingLockPkg = null; showPinSetup = true },
          shape = RoundedCornerShape(8.dp),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberSettingsPalette.Accent),
          modifier = Modifier.testTag("app_lock_set_pin_btn")
        ) {
          Text(if (store.hasPin) "Change PIN" else "Set PIN", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
      }

      CyberSettingsDivider(insetStart = true)

      CyberSettingsSwitchRow(
        icon = Icons.Default.Fingerprint,
        title = stringResource(R.string.lock_fingerprint),
        subtitle = if (bioAvailable) {
          "Require fingerprint or biometric prompt before PIN fallback"
        } else {
          "No biometric sensor enrolled on device (PIN pad will open first)"
        },
        checked = store.fingerprintLock,
        onCheckedChange = { store.setFingerprintLock(it) },
        modifier = Modifier.testTag("app_lock_biometric_switch")
      )
    }

    CyberSettingsSectionLabel("Protected Applications (${filteredApps.size})")

    CyberSettingsGroup {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Icon(Icons.Default.Search, contentDescription = null, tint = CyberSettingsPalette.Accent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        BasicTextField(
          value = query,
          onValueChange = { query = it },
          singleLine = true,
          textStyle = TextStyle(color = CyberSettingsPalette.TextPrimary, fontSize = 14.sp),
          cursorBrush = SolidColor(CyberSettingsPalette.Accent),
          modifier = Modifier.fillMaxWidth().testTag("app_lock_search_input"),
          decorationBox = { inner ->
            if (query.isEmpty()) Text("Filter apps to lock...", color = CyberSettingsPalette.TextMuted, fontSize = 14.sp)
            inner()
          }
        )
      }
    }

    CyberSettingsGroup(modifier = Modifier.weight(1f)) {
      LazyColumn(contentPadding = PaddingValues(vertical = 4.dp)) {
        items(filteredApps, key = { it.packageName }) { app ->
          val locked = store.isLocked(app.packageName)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                if (locked) {
                  store.unlockApp(app.packageName)
                } else if (!store.hasPin) {
                  pendingLockPkg = app.packageName
                  showPinSetup = true
                } else {
                  store.lockApp(app.packageName)
                }
              }
              .padding(horizontal = 16.dp, vertical = 10.dp)
              .testTag("app_lock_row_${app.packageName}"),
            verticalAlignment = Alignment.CenterVertically
          ) {
            val icon = rememberAppIcon(app.packageName)
            if (icon != null) {
              Image(icon, contentDescription = app.displayName, modifier = Modifier.size(34.dp))
            } else {
              Icon(Icons.Default.Lock, contentDescription = null, tint = CyberSettingsPalette.IconDefault, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = store.label(app.packageName, app.displayName),
                color = CyberSettingsPalette.TextPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = if (locked) "Locked" else "Unlocked",
                color = if (locked) CyberSettingsPalette.Accent else CyberSettingsPalette.TextSecondary,
                fontSize = 11.sp
              )
            }
            CyberSettingsToggleSwitch(
              checked = locked,
              onCheckedChange = { shouldLock ->
                if (!shouldLock) {
                  store.unlockApp(app.packageName)
                } else if (!store.hasPin) {
                  pendingLockPkg = app.packageName
                  showPinSetup = true
                } else {
                  store.lockApp(app.packageName)
                }
              }
            )
          }
          CyberSettingsDivider(insetStart = true)
        }
      }
    }
  }

  if (showPinSetup) {
    Dialog(onDismissRequest = { showPinSetup = false }) {
      HackerPanel(Modifier.fillMaxWidth().testTag("app_lock_pin_dialog")) {
        Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
          HackerText(stringResource(R.string.lock_enter_pin).uppercase(), Hx.cyan, 14.sp, bold = true)
          Spacer(Modifier.height(14.dp))
          PinPad(
            errorTick = 0,
            onComplete = { pin ->
              store.setPin(pin)
              pendingLockPkg?.let { store.lockApp(it) }
              pendingLockPkg = null
              showPinSetup = false
            }
          )
          Spacer(Modifier.height(10.dp))
          HackerButton(stringResource(R.string.cancel), { showPinSetup = false }, Hx.dim)
        }
      }
    }
  }
}

@Composable
fun HiddenVaultSettingsPage(
  store: MaxStore,
  installedApps: List<AppItem>,
  modifier: Modifier = Modifier
) {
  var showAddPicker by remember { mutableStateOf(false) }
  val hiddenList = store.hidden.toList()
  val appInfos = remember(installedApps) {
    installedApps.map { AppInfo(it.packageName, it.label, it.installTime) }
  }
  val visibleInfos = remember(appInfos, hiddenList) {
    val hs = hiddenList.toSet()
    appInfos.filter { it.pkg !in hs }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp, vertical = 14.dp)
      .testTag("hidden_vault_settings_page"),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    CyberSettingsGroup {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
          Icon(
            imageVector = Icons.Default.VisibilityOff,
            contentDescription = null,
            tint = CyberSettingsPalette.Accent,
            modifier = Modifier.size(20.dp)
          )
          Spacer(Modifier.width(14.dp))
          Column {
            Text(
              text = stringResource(R.string.m_vault),
              color = CyberSettingsPalette.TextPrimary,
              fontSize = 14.sp,
              fontWeight = FontWeight.Medium
            )
            Text(
              text = "${hiddenList.size} hidden apps (Zoom-In in Orbit mode also opens Vault)",
              color = CyberSettingsPalette.TextSecondary,
              fontSize = 11.5.sp
            )
          }
        }

        OutlinedButton(
          onClick = { showAddPicker = true },
          shape = RoundedCornerShape(8.dp),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberSettingsPalette.Accent),
          modifier = Modifier.testTag("settings_vault_add_button")
        ) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text(stringResource(R.string.act_hide), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
      }
    }

    CyberSettingsSectionLabel("Hidden Apps (${hiddenList.size})")

    CyberSettingsGroup(modifier = Modifier.weight(1f)) {
      if (hiddenList.isEmpty()) {
        Box(
          modifier = Modifier.fillMaxSize().padding(24.dp),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = stringResource(R.string.vault_empty),
            color = CyberSettingsPalette.TextMuted,
            fontSize = 13.sp
          )
        }
      } else {
        LazyColumn(contentPadding = PaddingValues(vertical = 4.dp)) {
          items(hiddenList, key = { it }) { pkg ->
            val label = store.label(pkg, installedApps.firstOrNull { it.packageName == pkg }?.label ?: pkg)
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("settings_vault_row_$pkg"),
              verticalAlignment = Alignment.CenterVertically
            ) {
              val icon = rememberAppIcon(pkg)
              if (icon != null) {
                Image(icon, contentDescription = label, modifier = Modifier.size(34.dp))
              } else {
                Icon(Icons.Default.VisibilityOff, contentDescription = null, tint = CyberSettingsPalette.IconDefault, modifier = Modifier.size(24.dp))
              }
              Spacer(Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = label,
                  color = CyberSettingsPalette.TextPrimary,
                  fontSize = 13.5.sp,
                  fontWeight = FontWeight.Medium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = pkg,
                  color = CyberSettingsPalette.TextSecondary,
                  fontSize = 10.5.sp,
                  fontFamily = FontFamily.Monospace,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
              OutlinedButton(
                onClick = { store.unhide(pkg) },
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CyberSettingsPalette.Accent),
                modifier = Modifier.testTag("settings_vault_unhide_$pkg")
              ) {
                Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.vault_unhide), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
              }
            }
            CyberSettingsDivider(insetStart = true)
          }
        }
      }
    }
  }

  if (showAddPicker) {
    AppPickerDialog(
      title = stringResource(R.string.act_hide),
      apps = visibleInfos,
      store = store,
      withName = false,
      onDismiss = { showAddPicker = false },
      onConfirm = { _, pkgs ->
        pkgs.forEach {
          store.hide(it)
          store.removeApp(it)
        }
      }
    )
  }
}
