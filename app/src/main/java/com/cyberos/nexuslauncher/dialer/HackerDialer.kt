package com.cyberos.nexuslauncher.dialer

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.cyberos.nexuslauncher.data.MaxStore
import com.cyberos.nexuslauncher.hud.HackerSoundSynthesizer
import com.cyberos.nexuslauncher.ui.BlinkingCursor
import com.cyberos.nexuslauncher.ui.HackerButton
import com.cyberos.nexuslauncher.ui.HackerDialog
import com.cyberos.nexuslauncher.ui.HackerField
import com.cyberos.nexuslauncher.ui.HackerText
import com.cyberos.nexuslauncher.ui.Hx
import com.cyberos.nexuslauncher.ui.hackerBackground
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Finds a name for a number: 1) phone contacts  2) the local name book. Offline only. */
object CallerNames {
  suspend fun resolve(ctx: Context, store: MaxStore, number: String): String? = withContext(Dispatchers.IO) {
    if (number.count { it.isDigit() } < 3) return@withContext null
    if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
      val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
      runCatching {
        ctx.contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME), null, null, null)?.use {
          if (it.moveToFirst()) return@withContext it.getString(0)
        }
      }
    }
    store.lookupName(number)
  }
}

@Composable
fun HackerDialerScreen(store: MaxStore, onClose: () -> Unit) {
  val ctx = LocalContext.current
  val scope = rememberCoroutineScope()
  var number by remember { mutableStateOf("") }
  var name by remember { mutableStateOf<String?>(null) }
  var calling by remember { mutableStateOf(false) }
  var showSave by remember { mutableStateOf(false) }
  var saveName by remember { mutableStateOf("") }

  BackHandler(onBack = onClose)

  val perms = remember { arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.CALL_PHONE) }
  val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }
  LaunchedEffect(Unit) {
    val missing = perms.filter { ContextCompat.checkSelfPermission(ctx, it) != PackageManager.PERMISSION_GRANTED }
    if (missing.isNotEmpty()) runCatching { permLauncher.launch(missing.toTypedArray()) }
  }

  // Look up caller name while typing (re-runs when the local name book updates)
  LaunchedEffect(number, store.nameBook.size) { name = CallerNames.resolve(ctx, store, number) }

  // Show "CALLING // name" for a moment, then hand over to phone dialer/call
  LaunchedEffect(calling) {
    if (calling) {
      delay(1100)
      val granted = ContextCompat.checkSelfPermission(ctx, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
      val i = Intent(if (granted) Intent.ACTION_CALL else Intent.ACTION_DIAL, Uri.fromParts("tel", number, null))
      runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
      calling = false
    }
  }

  Box(
    Modifier.fillMaxSize()
      .hackerBackground()
      .statusBarsPadding()
      .navigationBarsPadding()
      .pointerInput(Unit) { detectTapGestures { } }
      .testTag("hacker_dialer_screen")
  ) {
    Icon(
      Icons.Default.Close,
      contentDescription = stringResource(R.string.cancel),
      tint = Hx.dim,
      modifier = Modifier
        .align(Alignment.TopEnd)
        .padding(16.dp)
        .size(48.dp)
        .padding(10.dp)
        .clickable(onClick = onClose)
        .testTag("hacker_dialer_close"),
    )
    BoxWithConstraints(Modifier.fillMaxSize()) {
      val isCompactHeight = maxHeight < 640.dp
      Column(
        Modifier
          .fillMaxSize()
          .then(if (isCompactHeight) Modifier.verticalScroll(rememberScrollState()) else Modifier)
          .padding(horizontal = 24.dp, vertical = if (isCompactHeight) 14.dp else 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
      HackerText(
        "> MAX.TEL // " + stringResource(R.string.dialer_title).uppercase(),
        Hx.cyan, 14.sp, bold = true, modifier = Modifier.fillMaxWidth(),
      )
      Spacer(Modifier.height(if (isCompactHeight) 12.dp else 30.dp))

      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
        HackerText(number, Hx.green, 30.sp, bold = true, maxLines = 1, modifier = Modifier.testTag("dialer_number_display"))
        BlinkingCursor()
      }
      Spacer(Modifier.height(6.dp))
      val known = name != null
      HackerText(
        when {
          number.length < 3 -> "ID: ..."
          known -> "ID: ${name!!.uppercase()}"
          else -> "ID: " + stringResource(R.string.dialer_unknown).uppercase()
        },
        if (known) Hx.green else Hx.dim, 14.sp, bold = known,
        modifier = Modifier.testTag("dialer_id_badge"),
      )
      if (number.length >= 3 && !known) {
        HackerButton(
          stringResource(R.string.dialer_save_name),
          { saveName = ""; showSave = true },
          Hx.amber,
          modifier = Modifier.testTag("dialer_save_name_button"),
        )
      } else Spacer(Modifier.height(if (isCompactHeight) 12.dp else 40.dp))

      if (isCompactHeight) {
        Spacer(Modifier.height(12.dp))
      } else {
        Spacer(Modifier.weight(1f))
      }

      listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("*", "0", "#")).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
          row.forEach { k ->
            Box(
              Modifier.padding(vertical = 7.dp).size(70.dp).clip(CircleShape)
                .border(1.dp, Hx.green.copy(alpha = 0.5f), CircleShape)
                .pointerInput(k) {
                  detectTapGestures(
                    onTap = {
                      if (number.length < 20) number += k
                      scope.launch { HackerSoundSynthesizer.playDialerDigitSound(k) }
                    },
                    onLongPress = {
                      if (k == "0" && number.length < 20) {
                        number += "+"
                        scope.launch { HackerSoundSynthesizer.playDialerDigitSound("+") }
                      }
                    },
                  )
                }
                .testTag("dialer_key_$k"),
              contentAlignment = Alignment.Center,
            ) { HackerText(k, Hx.green, 26.sp, bold = true) }
          }
        }
      }
      Spacer(Modifier.height(10.dp))
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        Spacer(Modifier.size(70.dp))
        Box(
          Modifier.size(76.dp).clip(CircleShape).border(2.dp, Hx.green, CircleShape)
            .clickable { if (number.isNotEmpty() && !calling) calling = true }
            .testTag("dialer_call_button"),
          contentAlignment = Alignment.Center,
        ) { Icon(Icons.Default.Call, stringResource(R.string.dialer_call), tint = Hx.green, modifier = Modifier.size(34.dp)) }
        Box(
          Modifier.size(70.dp).pointerInput(Unit) {
            detectTapGestures(onTap = { number = number.dropLast(1) }, onLongPress = { number = "" })
          }.testTag("dialer_backspace_button"),
          contentAlignment = Alignment.Center,
        ) { HackerText("⌫", Hx.amber, 26.sp, bold = true) }
      }
      }
    }

    if (calling) {
      Box(Modifier.fillMaxSize().hackerBackground().testTag("dialer_calling_overlay"), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          HackerText("// " + stringResource(R.string.dialer_calling).uppercase(), Hx.dim, 13.sp)
          Spacer(Modifier.height(8.dp))
          HackerText((name ?: stringResource(R.string.dialer_unknown)).uppercase(), Hx.green, 24.sp, bold = true)
          Spacer(Modifier.height(6.dp))
          HackerText(number, Hx.cyan, 18.sp)
        }
      }
    }
  }

  if (showSave) {
    HackerDialog({ showSave = false }, stringResource(R.string.dialer_save_name)) {
      HackerText(number, Hx.cyan, 14.sp)
      Spacer(Modifier.height(8.dp))
      HackerField(saveName, { saveName = it }, stringResource(R.string.dialer_name_hint), modifier = Modifier.testTag("dialer_name_input"))
      Spacer(Modifier.height(12.dp))
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        HackerButton(stringResource(R.string.cancel), { showSave = false }, Hx.dim)
        HackerButton(stringResource(R.string.save), { store.saveName(number, saveName); showSave = false }, modifier = Modifier.testTag("dialer_confirm_save_button"))
      }
    }
  }
}
