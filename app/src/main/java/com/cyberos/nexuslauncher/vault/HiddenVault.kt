package com.cyberos.nexuslauncher.vault

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.data.AppInfo
import com.cyberos.nexuslauncher.data.MaxStore
import com.cyberos.nexuslauncher.data.Note
import com.cyberos.nexuslauncher.data.rememberAppIcon
import com.cyberos.nexuslauncher.home.AppPickerList
import com.cyberos.nexuslauncher.ui.HackerButton
import com.cyberos.nexuslauncher.ui.HackerPanel
import com.cyberos.nexuslauncher.ui.HackerText
import com.cyberos.nexuslauncher.ui.Hx
import com.cyberos.nexuslauncher.ui.LocalLauncherFont
import com.cyberos.nexuslauncher.ui.hackerBackground
import com.example.R
import java.text.DateFormat
import java.util.Date

/** Hidden apps vault. Opened by two-finger zoom-in in Ring mode or from MAX Settings. */
@Composable
fun HiddenVaultScreen(store: MaxStore, apps: List<AppInfo>, onClose: () -> Unit) {
  var adding by remember { mutableStateOf(false) }
  val selected = remember { mutableStateListOf<String>() }
  BackHandler(onBack = { if (adding) adding = false else onClose() })

  Column(
    Modifier.fillMaxSize()
      .hackerBackground()
      .statusBarsPadding()
      .navigationBarsPadding()
      .pointerInput(Unit) { detectTapGestures { } }
      .padding(20.dp)
      .testTag("hidden_vault_screen")
  ) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
      HackerText("> VAULT // " + stringResource(R.string.m_vault).uppercase(), Hx.cyan, 15.sp, bold = true, modifier = Modifier.weight(1f))
      HackerButton("X", onClose, Hx.dim, modifier = Modifier.testTag("vault_close_button"))
    }
    Spacer(Modifier.height(14.dp))

    if (adding) {
      HackerText(stringResource(R.string.select_apps).uppercase() + " [${selected.size}]", Hx.dim, 11.sp)
      Spacer(Modifier.height(6.dp))
      Box(Modifier.weight(1f)) {
        AppPickerList(apps.filter { it.pkg !in store.hidden.toSet() }, store, selected, Modifier.fillMaxSize())
      }
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        HackerButton(stringResource(R.string.cancel), { adding = false; selected.clear() }, Hx.dim)
        HackerButton(stringResource(R.string.act_hide), {
          selected.forEach { store.hide(it); store.removeApp(it) }
          selected.clear(); adding = false
        }, modifier = Modifier.testTag("vault_confirm_hide_button"))
      }
    } else {
      if (store.hidden.isEmpty()) {
        HackerText(stringResource(R.string.vault_empty).uppercase(), Hx.dim, 13.sp, modifier = Modifier.weight(1f))
      } else {
        LazyColumn(Modifier.weight(1f)) {
          items(store.hidden.toList(), key = { it }) { pkg ->
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
              val icon = rememberAppIcon(pkg)
              if (icon != null) Image(icon, null, Modifier.size(40.dp)) else Spacer(Modifier.size(40.dp))
              Spacer(Modifier.width(12.dp))
              HackerText(
                store.label(pkg, apps.firstOrNull { it.pkg == pkg }?.label ?: pkg),
                Hx.green, 14.sp, modifier = Modifier.weight(1f), maxLines = 1,
              )
              HackerButton(
                stringResource(R.string.vault_unhide),
                { store.unhide(pkg) },
                Hx.cyan,
                modifier = Modifier.testTag("vault_unhide_$pkg"),
              )
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Hx.green.copy(alpha = 0.12f)))
          }
        }
      }
      HackerButton("+ " + stringResource(R.string.act_hide), { adding = true }, Hx.green, modifier = Modifier.testTag("vault_add_button"))
    }
  }
}

/** Hidden notes. Opened by two-finger zoom-in in Switch/System mode. */
@Composable
fun HiddenNotesScreen(store: MaxStore, onClose: () -> Unit) {
  var editing by remember { mutableStateOf<Note?>(null) }
  var isNew by remember { mutableStateOf(false) }
  var text by remember { mutableStateOf("") }
  BackHandler(onBack = { if (isNew || editing != null) { isNew = false; editing = null } else onClose() })

  Column(
    Modifier.fillMaxSize()
      .hackerBackground()
      .statusBarsPadding()
      .navigationBarsPadding()
      .pointerInput(Unit) { detectTapGestures { } }
      .padding(20.dp)
      .testTag("hidden_notes_screen")
  ) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
      HackerText("> NOTES // " + stringResource(R.string.notes_title).uppercase(), Hx.cyan, 15.sp, bold = true, modifier = Modifier.weight(1f))
      HackerButton("X", onClose, Hx.dim, modifier = Modifier.testTag("notes_close_button"))
    }
    Spacer(Modifier.height(14.dp))

    if (isNew || editing != null) {
      HackerPanel(Modifier.fillMaxWidth().weight(1f)) {
        BasicTextField(
          value = text, onValueChange = { text = it },
          textStyle = TextStyle(color = Hx.green, fontSize = 15.sp, fontFamily = LocalLauncherFont.current),
          cursorBrush = SolidColor(Hx.green),
          modifier = Modifier.fillMaxSize().padding(14.dp).testTag("notes_editor_field"),
        )
      }
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        editing?.let { n ->
          HackerButton(stringResource(R.string.delete), { store.deleteNote(n.id); editing = null; isNew = false }, Hx.red, modifier = Modifier.testTag("notes_delete_button"))
        }
        HackerButton(stringResource(R.string.cancel), { editing = null; isNew = false }, Hx.dim)
        HackerButton(stringResource(R.string.save), {
          if (text.isNotBlank()) store.saveNote(editing?.id, text.trim())
          editing = null; isNew = false
        }, modifier = Modifier.testTag("notes_save_button"))
      }
    } else {
      if (store.notes.isEmpty()) {
        HackerText(stringResource(R.string.notes_empty).uppercase(), Hx.dim, 13.sp, modifier = Modifier.weight(1f))
      } else {
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          items(store.notes.toList(), key = { it.id }) { n ->
            HackerPanel(Modifier.fillMaxWidth().testTag("note_card_${n.id}"), onClick = { editing = n; text = n.text }) {
              Column(Modifier.padding(14.dp)) {
                HackerText(n.text, Hx.green, 14.sp, maxLines = 3)
                Spacer(Modifier.height(4.dp))
                HackerText(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(n.updated)), Hx.dim, 10.sp)
              }
            }
          }
        }
      }
      HackerButton("+ " + stringResource(R.string.notes_new), { text = ""; isNew = true }, Hx.green, modifier = Modifier.testTag("notes_new_button"))
    }
  }
}
