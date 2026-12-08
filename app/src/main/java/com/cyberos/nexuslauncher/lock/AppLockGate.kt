package com.cyberos.nexuslauncher.lock

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.cyberos.nexuslauncher.data.MaxStore
import com.cyberos.nexuslauncher.ui.HackerText
import com.cyberos.nexuslauncher.ui.Hx
import com.cyberos.nexuslauncher.ui.hackerBackground
import com.example.R
import kotlin.math.roundToInt

fun Context.findFragmentActivity(): FragmentActivity? {
  var c: Context = this
  while (c is ContextWrapper) {
    if (c is FragmentActivity) return c
    c = c.baseContext
  }
  return null
}

private const val AUTH = BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK

fun canUseBiometric(ctx: Context): Boolean =
  runCatching { BiometricManager.from(ctx).canAuthenticate(AUTH) == BiometricManager.BIOMETRIC_SUCCESS }.getOrDefault(false)

/**
 * Full screen lock screen. Fingerprint first (if enabled), icon below it switches to the 4 digit PIN pad.
 * MainActivity must extend FragmentActivity for the system fingerprint prompt.
 */
@Composable
fun AppLockGate(title: String, store: MaxStore, onSuccess: () -> Unit, onCancel: () -> Unit) {
  val ctx = LocalContext.current
  val activity = remember(ctx) { ctx.findFragmentActivity() }
  val bioOk = remember(ctx, store.fingerprintLock) { activity != null && store.fingerprintLock && canUseBiometric(ctx) }
  var pinMode by remember { mutableStateOf(!bioOk) }
  var errorTick by remember { mutableIntStateOf(0) }
  var denied by remember { mutableStateOf(false) }
  val usePinLabel = stringResource(R.string.lock_use_pin)
  val promptTitle = stringResource(R.string.lock_touch)

  BackHandler(onBack = onCancel)

  fun startPrompt() {
    val act = activity ?: return
    val prompt = BiometricPrompt(act, ContextCompat.getMainExecutor(ctx), object : BiometricPrompt.AuthenticationCallback() {
      override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) { onSuccess() }
      override fun onAuthenticationError(errorCode: Int, errString: CharSequence) { pinMode = true }
    })
    val info = BiometricPrompt.PromptInfo.Builder()
      .setTitle(promptTitle)
      .setSubtitle(title)
      .setNegativeButtonText(usePinLabel)
      .setAllowedAuthenticators(AUTH)
      .build()
    prompt.authenticate(info)
  }

  LaunchedEffect(pinMode) { if (!pinMode && bioOk) startPrompt() }

  Box(
    Modifier.fillMaxSize()
      .hackerBackground()
      .statusBarsPadding()
      .navigationBarsPadding()
      .testTag("app_lock_gate")
      .pointerInput(Unit) { detectTapGestures { } }
  ) {
    Icon(
      Icons.Default.Close,
      contentDescription = stringResource(R.string.cancel),
      tint = Hx.dim,
      modifier = Modifier
        .align(Alignment.TopEnd)
        .padding(20.dp)
        .size(48.dp)
        .padding(10.dp)
        .clickable(onClick = onCancel)
        .testTag("app_lock_close_button"),
    )
    Column(
      Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      HackerText("// ACCESS CONTROL", Hx.dim, 12.sp)
      HackerText(stringResource(R.string.lock_required).uppercase(), Hx.cyan, 16.sp, bold = true)
      Spacer(Modifier.height(6.dp))
      HackerText(title, Hx.green, 22.sp, bold = true)
      Spacer(Modifier.height(36.dp))

      if (!pinMode) {
        ScanningFingerprint(onClick = { startPrompt() })
        Spacer(Modifier.height(14.dp))
        HackerText(stringResource(R.string.lock_touch).uppercase(), Hx.dim, 12.sp)
        Spacer(Modifier.height(30.dp))
        RoundIconButton(Icons.Default.Dialpad, stringResource(R.string.lock_use_pin), tag = "app_lock_use_pin") { pinMode = true }
      } else {
        HackerText(stringResource(R.string.lock_enter_pin).uppercase(), Hx.dim, 12.sp)
        Spacer(Modifier.height(14.dp))
        PinPad(errorTick = errorTick, onComplete = { pin ->
          if (store.checkPin(pin)) onSuccess() else { denied = true; errorTick++ }
        })
        if (denied) {
          Spacer(Modifier.height(8.dp))
          HackerText(
            stringResource(R.string.lock_denied).uppercase(),
            Hx.red, 12.sp, bold = true,
            modifier = Modifier.testTag("app_lock_error"),
          )
        }
        if (bioOk) {
          Spacer(Modifier.height(18.dp))
          RoundIconButton(Icons.Default.Fingerprint, stringResource(R.string.lock_use_finger), tag = "app_lock_use_finger") { pinMode = false }
        }
      }
    }
  }
}

@Composable
private fun RoundIconButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, tag: String, onClick: () -> Unit) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Box(
      Modifier.size(52.dp).clip(CircleShape).border(1.5.dp, Hx.cyan, CircleShape).clickable(onClick = onClick).testTag(tag),
      contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = label, tint = Hx.cyan) }
    Spacer(Modifier.height(4.dp))
    HackerText(label.uppercase(), Hx.cyan, 10.sp)
  }
}

@Composable
private fun ScanningFingerprint(onClick: () -> Unit) {
  val t = rememberInfiniteTransition(label = "scan")
  val y by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse), label = "scanY")
  Box(
    Modifier.size(130.dp).clip(CircleShape).border(2.dp, Hx.green, CircleShape).clickable(onClick = onClick)
      .drawBehind {
        val ly = size.height * y
        drawLine(Hx.green, Offset(0f, ly), Offset(size.width, ly), 3.dp.toPx())
      },
    contentAlignment = Alignment.Center,
  ) { Icon(Icons.Default.Fingerprint, contentDescription = null, tint = Hx.green, modifier = Modifier.size(84.dp)) }
}

/** 4 digit keypad with dots. Calls onComplete(pin) when 4 digits are entered, then clears itself. */
@Composable
fun PinPad(errorTick: Int, onComplete: (String) -> Unit, modifier: Modifier = Modifier) {
  var pin by remember { mutableStateOf("") }
  val shake = remember { Animatable(0f) }
  LaunchedEffect(errorTick) {
    if (errorTick > 0) {
      repeat(3) { shake.animateTo(14f, tween(40)); shake.animateTo(-14f, tween(40)) }
      shake.animateTo(0f, tween(40))
    }
  }

  fun press(d: String) {
    if (pin.length >= 4) return
    pin += d
    if (pin.length == 4) { val done = pin; pin = ""; onComplete(done) }
  }

  Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
    Row(
      Modifier.offset { IntOffset(shake.value.roundToInt(), 0) },
      horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      repeat(4) { i ->
        Box(
          Modifier.size(16.dp).clip(CircleShape)
            .background(if (i < pin.length) Hx.green else Color.Transparent)
            .border(1.5.dp, Hx.green, CircleShape)
        )
      }
    }
    Spacer(Modifier.height(22.dp))
    listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("", "0", "<")).forEach { row ->
      Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        row.forEach { k ->
          val tagSuffix = if (k == "<") "back" else k
          Box(
            Modifier.padding(vertical = 7.dp).size(64.dp)
              .then(
                if (k.isEmpty()) Modifier
                else Modifier.clip(CircleShape).border(1.dp, Hx.green.copy(alpha = 0.5f), CircleShape)
                  .clickable { if (k == "<") pin = pin.dropLast(1) else press(k) }
                  .testTag("pin_pad_key_$tagSuffix")
              ),
            contentAlignment = Alignment.Center,
          ) { if (k.isNotEmpty()) HackerText(if (k == "<") "⌫" else k, Hx.green, 22.sp, bold = true) }
        }
      }
    }
  }
}
