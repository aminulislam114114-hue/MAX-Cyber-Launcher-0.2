package com.cyberos.nexuslauncher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.edgepanel.LauncherLayoutMode
import com.cyberos.nexuslauncher.ui.theme.NeonCyan

/**
 * Customization panel matching Reference Image 2 & 5:
 * - Preferred Icon Size slider
 * - Preferred Text Size slider
 * - Layout Selection icons (Arc Layout vs 3-Column Grid Layout)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LauncherCustomizationPanel(
  iconSizeDp: Int,
  textSizeSp: Float,
  currentLayout: LauncherLayoutMode,
  onIconSizeChange: (Int) -> Unit,
  onTextSizeChange: (Float) -> Unit,
  onSelectArcLayout: () -> Unit,
  onSelectGridLayout: () -> Unit,
  modifier: Modifier = Modifier,
  accentColor: Color = NeonCyan
) {
  Box(
    modifier = modifier
      .fillMaxWidth()
      .background(Color(0xFF000000))
      .border(
        width = 1.dp,
        color = accentColor.copy(alpha = 0.40f),
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
      )
      .padding(horizontal = 22.dp, vertical = 18.dp)
      .navigationBarsPadding()
      .testTag("launcher_customization_panel")
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.Start
    ) {
      // 1. Icon Size Section
      Text(
        text = "Set Preferred Icon Size",
        color = Color.White,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.SansSerif,
        modifier = Modifier.padding(bottom = 4.dp)
      )

      Slider(
        value = iconSizeDp.toFloat().coerceIn(36f, 64f),
        onValueChange = { newVal ->
          onIconSizeChange(newVal.toInt())
        },
        valueRange = 36f..64f,
        colors = SliderDefaults.colors(
          thumbColor = Color.White,
          activeTrackColor = Color.White,
          inactiveTrackColor = Color(0xFF333E4D)
        ),
        modifier = Modifier
          .fillMaxWidth()
          .height(34.dp)
          .testTag("slider_icon_size")
      )

      Spacer(modifier = Modifier.height(14.dp))

      // 2. Text Size Section
      Text(
        text = "Set Preferred Text Size",
        color = Color.White,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.SansSerif,
        modifier = Modifier.padding(bottom = 4.dp)
      )

      Slider(
        value = textSizeSp.coerceIn(8f, 16f),
        onValueChange = { newVal ->
          onTextSizeChange(newVal)
        },
        valueRange = 8f..16f,
        colors = SliderDefaults.colors(
          thumbColor = Color.White,
          activeTrackColor = Color.White,
          inactiveTrackColor = Color(0xFF333E4D)
        ),
        modifier = Modifier
          .fillMaxWidth()
          .height(34.dp)
          .testTag("slider_text_size")
      )

      Spacer(modifier = Modifier.height(24.dp))

      // 3. Layout Selection Controls (Matching Reference Image 2 & 5)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
      ) {
        val isArcSelected = currentLayout == LauncherLayoutMode.ORBIT_RING
        val isGridSelected = currentLayout == LauncherLayoutMode.GRID

        // Arc Layout Preview Icon
        LayoutPreviewSelector(
          isSelected = isArcSelected,
          contentDescription = "Select Arc / Orbit Layout",
          accentColor = accentColor,
          onClick = onSelectArcLayout,
          modifier = Modifier.testTag("btn_select_arc_layout")
        ) { color ->
          drawArcLayoutGraphic(color = color)
        }

        // Grid Layout Preview Icon
        LayoutPreviewSelector(
          isSelected = isGridSelected,
          contentDescription = "Select Grid Layout",
          accentColor = accentColor,
          onClick = onSelectGridLayout,
          modifier = Modifier.testTag("btn_select_grid_layout")
        ) { color ->
          drawGridLayoutGraphic(color = color)
        }
      }
    }
  }
}

@Composable
private fun LayoutPreviewSelector(
  isSelected: Boolean,
  contentDescription: String,
  accentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  drawGraphic: androidx.compose.ui.graphics.drawscope.DrawScope.(color: Color) -> Unit
) {
  Box(
    modifier = modifier
      .size(width = 110.dp, height = 96.dp)
      .clip(RoundedCornerShape(12.dp))
      .background(
        if (isSelected) accentColor.copy(alpha = 0.10f) else Color.Transparent
      )
      .border(
        width = if (isSelected) 1.2.dp else 0.dp,
        color = if (isSelected) accentColor.copy(alpha = 0.80f) else Color.Transparent,
        shape = RoundedCornerShape(12.dp)
      )
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = ripple(color = accentColor),
        onClick = onClick
      )
      .semantics { this.contentDescription = contentDescription }
      .padding(8.dp),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.size(width = 86.dp, height = 76.dp)) {
      val graphicColor = if (isSelected) accentColor else Color.White
      drawGraphic(graphicColor)
    }
  }
}

/**
 * 4-Corner Outward Expand / Full Screen Icon matching Reference Images 1, 2, 4, and 5:
 * 4 arrows pointing outward to each corner (↖ ↗ ↙ ↘).
 */
@Composable
fun FourCornerExpandIcon(
  tint: Color = Color.White,
  modifier: Modifier = Modifier.size(26.dp)
) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val stroke = 2.2.dp.toPx()
    val gap = w * 0.11f
    val head = w * 0.19f
    val cx = w / 2f
    val cy = h / 2f

    // 1. Top-Left (↖)
    val tlEnd = Offset(w * 0.14f, h * 0.14f)
    drawLine(color = tint, start = Offset(cx - gap, cy - gap), end = tlEnd, strokeWidth = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
    drawLine(color = tint, start = tlEnd, end = Offset(tlEnd.x + head, tlEnd.y), strokeWidth = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
    drawLine(color = tint, start = tlEnd, end = Offset(tlEnd.x, tlEnd.y + head), strokeWidth = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)

    // 2. Top-Right (↗)
    val trEnd = Offset(w * 0.86f, h * 0.14f)
    drawLine(color = tint, start = Offset(cx + gap, cy - gap), end = trEnd, strokeWidth = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
    drawLine(color = tint, start = trEnd, end = Offset(trEnd.x - head, trEnd.y), strokeWidth = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
    drawLine(color = tint, start = trEnd, end = Offset(trEnd.x, trEnd.y + head), strokeWidth = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)

    // 3. Bottom-Left (↙)
    val blEnd = Offset(w * 0.14f, h * 0.86f)
    drawLine(color = tint, start = Offset(cx - gap, cy + gap), end = blEnd, strokeWidth = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
    drawLine(color = tint, start = blEnd, end = Offset(blEnd.x + head, blEnd.y), strokeWidth = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
    drawLine(color = tint, start = blEnd, end = Offset(blEnd.x, blEnd.y - head), strokeWidth = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)

    // 4. Bottom-Right (↘)
    val brEnd = Offset(w * 0.86f, h * 0.86f)
    drawLine(color = tint, start = Offset(cx + gap, cy + gap), end = brEnd, strokeWidth = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
    drawLine(color = tint, start = brEnd, end = Offset(brEnd.x - head, brEnd.y), strokeWidth = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
    drawLine(color = tint, start = brEnd, end = Offset(brEnd.x, brEnd.y - head), strokeWidth = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
  }
}

/**
 * Draws the Arc Layout diagram matching Reference Image 2 & 5:
 * 5 dots positioned in an arc curve from top-left to bottom, each with a line underneath.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawArcLayoutGraphic(color: Color) {
  val w = size.width
  val h = size.height

  // 5 node positions along curved path
  val nodes = listOf(
    Offset(w * 0.22f, h * 0.14f),
    Offset(w * 0.48f, h * 0.34f),
    Offset(w * 0.58f, h * 0.52f),
    Offset(w * 0.48f, h * 0.70f),
    Offset(w * 0.22f, h * 0.88f)
  )

  val circleRadius = 5.5.dp.toPx()
  val lineWidth = 20.dp.toPx()
  val lineHeight = 2.dp.toPx()

  nodes.forEach { pt ->
    // App Icon Dot
    drawCircle(
      color = color,
      radius = circleRadius,
      center = pt
    )
    // Label Underline
    drawRoundRect(
      color = color,
      topLeft = Offset(pt.x - lineWidth / 2f, pt.y + circleRadius + 2.5.dp.toPx()),
      size = Size(lineWidth, lineHeight),
      cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
    )
  }
}

/**
 * Draws the 3-Column Grid Layout diagram matching Reference Image 2 & 5:
 * 4 rows x 3 columns of dots with lines underneath each dot.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawGridLayoutGraphic(color: Color) {
  val w = size.width
  val h = size.height

  val cols = 3
  val rows = 4

  val circleRadius = 4.5.dp.toPx()
  val lineWidth = 16.dp.toPx()
  val lineHeight = 1.8.dp.toPx()

  val colStep = w / (cols + 1)
  val rowStep = h / (rows + 1)

  for (r in 1..rows) {
    for (c in 1..cols) {
      val pt = Offset(c * colStep, r * rowStep - 2.dp.toPx())
      // App Icon Dot
      drawCircle(
        color = color,
        radius = circleRadius,
        center = pt
      )
      // Label Underline
      drawRoundRect(
        color = color,
        topLeft = Offset(pt.x - lineWidth / 2f, pt.y + circleRadius + 2.dp.toPx()),
        size = Size(lineWidth, lineHeight),
        cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
      )
    }
  }
}
