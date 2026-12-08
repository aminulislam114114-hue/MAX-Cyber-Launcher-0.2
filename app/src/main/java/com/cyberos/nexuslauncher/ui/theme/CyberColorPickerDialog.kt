package com.cyberos.nexuslauncher.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CyberColorPickerDialog(
  slot: ThemeColorSlot,
  initialColor: Color,
  onColorSelected: (Color) -> Unit,
  onDismiss: () -> Unit
) {
  // Convert initial Color to HSV
  val initialHsv = remember(initialColor) { ColorUtils.colorToHsv(initialColor) }
  var hue by remember { mutableFloatStateOf(initialHsv[0]) }
  var saturation by remember { mutableFloatStateOf(initialHsv[1]) }
  var value by remember { mutableFloatStateOf(initialHsv[2]) }

  // Derive current live color from HSV
  val currentColor = remember(hue, saturation, value) {
    ColorUtils.hsvToColor(hue, saturation, value)
  }

  var hexInput by remember(currentColor) {
    mutableStateOf(ColorUtils.colorToHex(currentColor))
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth(0.92f)
        .padding(vertical = 16.dp),
      shape = RoundedCornerShape(20.dp),
      color = Color(0xFF0C131F),
      border = androidx.compose.foundation.BorderStroke(1.5.dp, currentColor.copy(alpha = 0.5f)),
      tonalElevation = 8.dp
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(20.dp)
          .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        // Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Default.Palette,
              contentDescription = null,
              tint = currentColor,
              modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
              Text(
                text = "COLOR PICKER",
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFFE2F1FF),
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
              )
              Text(
                text = slot.label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = currentColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
              )
            }
          }

          Box(
            modifier = Modifier
              .size(28.dp)
              .clip(CircleShape)
              .background(Color(0xFF152238))
              .clickable { onDismiss() },
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.Close,
              contentDescription = "Close",
              tint = Color(0xFFE2F1FF),
              modifier = Modifier.size(16.dp)
            )
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Dual Preview Swatch: Current vs New
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF06090E))
            .border(1.dp, Color(0xFF1C2B42), RoundedCornerShape(14.dp))
            .padding(12.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = "ORIGINAL",
              style = MaterialTheme.typography.labelSmall,
              color = Color(0xFF7A93B0),
              fontSize = 9.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Box(
              modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(initialColor)
                .border(1.5.dp, Color.White.copy(alpha = 0.5f), CircleShape)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = ColorUtils.colorToHex(initialColor),
              style = MaterialTheme.typography.labelSmall,
              fontFamily = FontFamily.Monospace,
              color = Color(0xFF7A93B0),
              fontSize = 10.sp
            )
          }

          Text(
            text = "➔",
            color = Color(0xFF7A93B0),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
          )

          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = "NEW COLOR",
              style = MaterialTheme.typography.labelSmall,
              color = currentColor,
              fontSize = 9.sp,
              fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Box(
              modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(currentColor)
                .border(2.dp, Color.White, CircleShape)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = ColorUtils.colorToHex(currentColor),
              style = MaterialTheme.typography.labelSmall,
              fontFamily = FontFamily.Monospace,
              color = currentColor,
              fontWeight = FontWeight.Bold,
              fontSize = 11.sp
            )
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Hex Code Field
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF06090E))
            .border(1.dp, Color(0xFF1C2B42), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            text = "HEX CODE",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF7A93B0),
            fontWeight = FontWeight.SemiBold
          )

          Row(verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(
              value = hexInput,
              onValueChange = { input ->
                hexInput = input
                if (input.startsWith("#") && (input.length == 7 || input.length == 9)) {
                  val parsed = ColorUtils.hexToColor(input)
                  val newHsv = ColorUtils.colorToHsv(parsed)
                  hue = newHsv[0]
                  saturation = newHsv[1]
                  value = newHsv[2]
                }
              },
              textStyle = TextStyle(
                color = Color.White,
                fontFamily = FontFamily.Monospace,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
              ),
              cursorBrush = SolidColor(currentColor),
              modifier = Modifier.semantics { contentDescription = "Hex Color Input" }
            )
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 1. Hue Slider (Rainbow Gradient)
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text("HUE", style = MaterialTheme.typography.labelSmall, color = Color(0xFF7A93B0), fontSize = 10.sp)
            Text("${hue.roundToInt()}°", style = MaterialTheme.typography.labelSmall, color = Color(0xFFE2F1FF), fontSize = 10.sp)
          }
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(10.dp)
              .clip(RoundedCornerShape(5.dp))
              .background(
                Brush.horizontalGradient(
                  listOf(
                    Color.Red,
                    Color.Yellow,
                    Color.Green,
                    Color.Cyan,
                    Color.Blue,
                    Color.Magenta,
                    Color.Red
                  )
                )
              )
          )
          Slider(
            value = hue,
            onValueChange = { hue = it },
            valueRange = 0f..360f,
            colors = SliderDefaults.colors(
              thumbColor = Color.White,
              activeTrackColor = Color.Transparent,
              inactiveTrackColor = Color.Transparent
            ),
            modifier = Modifier
              .fillMaxWidth()
              .semantics { contentDescription = "Hue Slider" }
          )
        }

        // 2. Saturation Slider
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text("SATURATION", style = MaterialTheme.typography.labelSmall, color = Color(0xFF7A93B0), fontSize = 10.sp)
            Text("${(saturation * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = Color(0xFFE2F1FF), fontSize = 10.sp)
          }
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(10.dp)
              .clip(RoundedCornerShape(5.dp))
              .background(
                Brush.horizontalGradient(
                  listOf(
                    ColorUtils.hsvToColor(hue, 0f, value),
                    ColorUtils.hsvToColor(hue, 1f, value)
                  )
                )
              )
          )
          Slider(
            value = saturation,
            onValueChange = { saturation = it },
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
              thumbColor = Color.White,
              activeTrackColor = Color.Transparent,
              inactiveTrackColor = Color.Transparent
            ),
            modifier = Modifier
              .fillMaxWidth()
              .semantics { contentDescription = "Saturation Slider" }
          )
        }

        // 3. Brightness / Value Slider
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text("BRIGHTNESS / VALUE", style = MaterialTheme.typography.labelSmall, color = Color(0xFF7A93B0), fontSize = 10.sp)
            Text("${(value * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = Color(0xFFE2F1FF), fontSize = 10.sp)
          }
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(10.dp)
              .clip(RoundedCornerShape(5.dp))
              .background(
                Brush.horizontalGradient(
                  listOf(
                    Color.Black,
                    ColorUtils.hsvToColor(hue, saturation, 1f)
                  )
                )
              )
          )
          Slider(
            value = value,
            onValueChange = { value = it },
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
              thumbColor = Color.White,
              activeTrackColor = Color.Transparent,
              inactiveTrackColor = Color.Transparent
            ),
            modifier = Modifier
              .fillMaxWidth()
              .semantics { contentDescription = "Brightness Slider" }
          )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Quick Preset Swatches
        Text(
          text = "QUICK SWATCHES",
          style = MaterialTheme.typography.labelSmall,
          color = Color(0xFF7A93B0),
          fontSize = 10.sp,
          modifier = Modifier.align(Alignment.Start)
        )
        Spacer(modifier = Modifier.height(6.dp))

        val quickColors = remember {
          listOf(
            Color(0xFF000000), // Pure AMOLED Black
            Color(0xFF06090E), // Cyber Deep Black
            Color(0xFF050B14), // Navy Deep Black
            Color(0xFF0A0512), // Nebula Deep Black
            Color(0xFF120507), // Crimson Black
            Color(0xFF040E08), // Matrix Dark Core
            Color(0xFF101928), // Slate Card Surface
            Color(0xFF121212), // AMOLED Slate Card
            Color(0xFF00F0FF), // Neon Cyan
            Color(0xFF0080FF), // Electric Blue
            Color(0xFF00FF88), // Matrix Green
            Color(0xFF39FF14), // Lime Glow
            Color(0xFFFFB703), // Warning Amber
            Color(0xFFFF6D00), // Solar Orange
            Color(0xFFFF1744), // Crimson Protocol
            Color(0xFFFF007A), // Neon Magenta
            Color(0xFFB026FF), // Neon Purple
            Color(0xFFFFFFFF)  // Pure White
          )
        }

        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          quickColors.forEach { qc ->
            val isPicked = ColorUtils.colorToHex(qc) == ColorUtils.colorToHex(currentColor)
            Box(
              modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(qc)
                .border(
                  width = if (isPicked) 2.dp else 1.dp,
                  color = if (isPicked) Color.White else Color(0xFF2E415F),
                  shape = CircleShape
                )
                .clickable {
                  val newHsv = ColorUtils.colorToHsv(qc)
                  hue = newHsv[0]
                  saturation = newHsv[1]
                  value = newHsv[2]
                },
              contentAlignment = Alignment.Center
            ) {
              if (isPicked) {
                Icon(
                  imageVector = Icons.Default.Check,
                  contentDescription = null,
                  tint = if (qc == Color.White) Color.Black else Color.White,
                  modifier = Modifier.size(14.dp)
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Action Buttons
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          OutlinedButton(
            onClick = onDismiss,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF7A93B0)),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF1C2B42))
          ) {
            Text("CANCEL", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
          }

          Button(
            onClick = {
              onColorSelected(currentColor)
            },
            modifier = Modifier.weight(1.3f),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = currentColor,
              contentColor = if (value > 0.6f && saturation < 0.4f) Color.Black else Color.White
            )
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("APPLY COLOR", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
          }
        }
      }
    }
  }
}
