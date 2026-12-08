package com.cyberos.nexuslauncher.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay

/** Hacker palette */
object Hx {
  val bg = Color(0xFF020807)
  val panel = Color(0xFF07130F)
  val green = Color(0xFF00FF9C)
  val cyan = Color(0xFF00E5FF)
  val dim = Color(0xFF5E8F80)
  val red = Color(0xFFFF3B3B)
  val amber = Color(0xFFFFB300)
}

/** Current launcher font (chosen in Settings > Font style). */
val LocalLauncherFont = compositionLocalOf<FontFamily> { FontFamily.Monospace }

val HackerShape = CutCornerShape(topEnd = 14.dp, bottomStart = 14.dp)

@Composable
fun HackerText(
  text: String,
  color: Color = Hx.green,
  size: TextUnit = 13.sp,
  bold: Boolean = false,
  modifier: Modifier = Modifier,
  maxLines: Int = Int.MAX_VALUE,
) {
  Text(
    text = text,
    modifier = modifier,
    color = color,
    fontSize = size,
    fontFamily = LocalLauncherFont.current,
    fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
    maxLines = maxLines,
    overflow = TextOverflow.Ellipsis,
    letterSpacing = 0.5.sp,
  )
}

/** Cut-corner terminal panel. */
@Composable
fun HackerPanel(
  modifier: Modifier = Modifier,
  borderColor: Color = Hx.green,
  onClick: (() -> Unit)? = null,
  content: @Composable BoxScope.() -> Unit,
) {
  Box(
    modifier = modifier
      .clip(HackerShape)
      .background(Hx.panel)
      .border(1.dp, borderColor.copy(alpha = 0.55f), HackerShape)
      .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    content = content,
  )
}

@Composable
fun HackerButton(text: String, onClick: () -> Unit, color: Color = Hx.green, modifier: Modifier = Modifier) {
  HackerText(
    "[ ${text.uppercase()} ]",
    color = color,
    size = 13.sp,
    bold = true,
    modifier = modifier.clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 10.dp),
  )
}

@Composable
fun HackerField(
  value: String,
  onValueChange: (String) -> Unit,
  hint: String,
  modifier: Modifier = Modifier,
  singleLine: Boolean = true,
  keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
  BasicTextField(
    value = value,
    onValueChange = onValueChange,
    singleLine = singleLine,
    keyboardOptions = keyboardOptions,
    textStyle = TextStyle(color = Hx.green, fontSize = 14.sp, fontFamily = LocalLauncherFont.current),
    cursorBrush = SolidColor(Hx.green),
    modifier = modifier
      .fillMaxWidth()
      .drawBehind { drawLine(Hx.green.copy(alpha = 0.5f), Offset(0f, size.height), Offset(size.width, size.height), 2f) }
      .padding(vertical = 8.dp),
    decorationBox = { inner ->
      Row {
        HackerText("> ", Hx.cyan, 14.sp)
        Box {
          if (value.isEmpty()) HackerText(hint, Hx.dim, 14.sp)
          inner()
        }
      }
    },
  )
}

/** Terminal style dialog. */
@Composable
fun HackerDialog(onDismiss: () -> Unit, title: String, content: @Composable ColumnScope.() -> Unit) {
  Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
    HackerPanel(Modifier.padding(20.dp).fillMaxWidth()) {
      Column(Modifier.padding(16.dp)) {
        HackerText("> " + title.uppercase(), Hx.cyan, 14.sp, bold = true)
        Spacer(Modifier.height(12.dp))
        content()
      }
    }
  }
}

/** Dark background with faint scan lines. */
fun Modifier.hackerBackground(): Modifier = this
  .background(Hx.bg)
  .drawBehind {
    val step = 5.dp.toPx()
    var y = 0f
    while (y < size.height) {
      drawLine(Hx.green.copy(alpha = 0.035f), Offset(0f, y), Offset(size.width, y), 1f)
      y += step
    }
  }

@Composable
fun BlinkingCursor(color: Color = Hx.green) {
  val t = rememberInfiniteTransition(label = "cursor")
  val a by t.animateFloat(0f, 1f, infiniteRepeatable(tween(500), RepeatMode.Reverse), label = "cursorA")
  HackerText("_", color.copy(alpha = a), 18.sp, bold = true)
}

/** Types the text out letter by letter. */
@Composable
fun rememberTypewriter(text: String, msPerChar: Long = 35L): String {
  var n by remember(text) { mutableStateOf(0) }
  LaunchedEffect(text) {
    n = 0
    while (n < text.length) { delay(msPerChar); n++ }
  }
  return text.take(n)
}
