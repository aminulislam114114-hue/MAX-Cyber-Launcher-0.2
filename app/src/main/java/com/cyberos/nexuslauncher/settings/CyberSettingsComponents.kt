package com.cyberos.nexuslauncher.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Clean, minimal, no-glow design tokens for the CyberOS Settings control panel.
 */
object CyberSettingsPalette {
  val Background = Color(0xFF000000)
  val Surface = Color(0xFF0D1117)
  val SurfaceElevated = Color(0xFF141B24)
  val Border = Color(0xFF1E2530)
  val Divider = Color(0xFF1A212B)
  val Accent = Color(0xFF22D3EE)
  val AccentSubtle = Color(0x1822D3EE)
  val AccentBorder = Color(0x6622D3EE)
  val TextPrimary = Color(0xFFF3F6FA)
  val TextSecondary = Color(0xFF8B949E)
  val TextMuted = Color(0xFF6E7681)
  val IconDefault = Color(0xFFD0D7DE)
  val Danger = Color(0xFFF87171)
}

@Composable
fun CyberSettingsSectionLabel(
  title: String,
  modifier: Modifier = Modifier
) {
  Text(
    text = title.uppercase(),
    color = CyberSettingsPalette.TextSecondary,
    fontSize = 11.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 1.1.sp,
    modifier = modifier.padding(start = 4.dp, top = 6.dp, bottom = 6.dp)
  )
}

@Composable
fun CyberSettingsGroup(
  modifier: Modifier = Modifier,
  borderColor: Color = CyberSettingsPalette.Border,
  containerColor: Color = CyberSettingsPalette.Surface,
  content: @Composable ColumnScope.() -> Unit
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = containerColor,
    border = BorderStroke(0.8.dp, borderColor)
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      content = content
    )
  }
}

@Composable
fun CyberSettingsDivider(insetStart: Boolean = true) {
  HorizontalDivider(
    thickness = 0.6.dp,
    color = CyberSettingsPalette.Divider,
    modifier = if (insetStart) Modifier.padding(start = 52.dp) else Modifier
  )
}

@Composable
fun CyberSettingsRow(
  icon: ImageVector,
  title: String,
  subtitle: String? = null,
  valueText: String? = null,
  isHighlighted: Boolean = false,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .heightIn(min = 56.dp)
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = ripple(color = CyberSettingsPalette.Accent),
        onClick = onClick
      )
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = if (isHighlighted) CyberSettingsPalette.Accent else CyberSettingsPalette.IconDefault,
      modifier = Modifier.size(20.dp)
    )

    Spacer(modifier = Modifier.width(16.dp))

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        color = CyberSettingsPalette.TextPrimary,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      if (!subtitle.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = subtitle,
          color = CyberSettingsPalette.TextSecondary,
          fontSize = 11.5.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }

    if (!valueText.isNullOrBlank()) {
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = valueText,
        color = if (isHighlighted) CyberSettingsPalette.Accent else CyberSettingsPalette.TextSecondary,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }

    Spacer(modifier = Modifier.width(6.dp))

    Icon(
      imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
      contentDescription = "Open $title",
      tint = CyberSettingsPalette.TextMuted,
      modifier = Modifier.size(18.dp)
    )
  }
}

@Composable
fun CyberSettingsSwitchRow(
  icon: ImageVector,
  title: String,
  subtitle: String? = null,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .heightIn(min = 56.dp)
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = ripple(color = CyberSettingsPalette.Accent),
        onClick = { onCheckedChange(!checked) }
      )
      .padding(horizontal = 16.dp, vertical = 11.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = if (checked) CyberSettingsPalette.Accent else CyberSettingsPalette.IconDefault,
      modifier = Modifier.size(20.dp)
    )

    Spacer(modifier = Modifier.width(16.dp))

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        color = CyberSettingsPalette.TextPrimary,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium
      )
      if (!subtitle.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = subtitle,
          color = CyberSettingsPalette.TextSecondary,
          fontSize = 11.5.sp,
          lineHeight = 15.sp
        )
      }
    }

    Spacer(modifier = Modifier.width(12.dp))

    CyberSettingsToggleSwitch(
      checked = checked,
      onCheckedChange = onCheckedChange
    )
  }
}

@Composable
fun CyberSettingsToggleSwitch(
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier
) {
  Switch(
    checked = checked,
    onCheckedChange = onCheckedChange,
    modifier = modifier,
    colors = SwitchDefaults.colors(
      checkedThumbColor = Color(0xFF001418),
      checkedTrackColor = CyberSettingsPalette.Accent,
      checkedBorderColor = CyberSettingsPalette.Accent,
      uncheckedThumbColor = CyberSettingsPalette.TextSecondary,
      uncheckedTrackColor = CyberSettingsPalette.SurfaceElevated,
      uncheckedBorderColor = CyberSettingsPalette.Border
    )
  )
}

@Composable
fun CyberSettingsSegmentedBar(
  options: List<Pair<String, String?>>,
  selectedIndex: Int,
  onSelect: (Int) -> Unit,
  modifier: Modifier = Modifier
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .background(CyberSettingsPalette.Background)
      .border(0.8.dp, CyberSettingsPalette.Border, RoundedCornerShape(10.dp))
      .padding(3.dp),
    horizontalArrangement = Arrangement.spacedBy(4.dp)
  ) {
    options.forEachIndexed { index, (label, sublabel) ->
      val isSelected = index == selectedIndex
      Box(
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(8.dp))
          .background(
            if (isSelected) CyberSettingsPalette.AccentSubtle else Color.Transparent
          )
          .then(
            if (isSelected) Modifier.border(0.8.dp, CyberSettingsPalette.AccentBorder, RoundedCornerShape(8.dp))
            else Modifier
          )
          .clickable { onSelect(index) }
          .padding(vertical = 8.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = label,
            color = if (isSelected) CyberSettingsPalette.Accent else CyberSettingsPalette.TextPrimary,
            fontSize = 11.5.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          if (!sublabel.isNullOrBlank()) {
            Text(
              text = sublabel,
              color = if (isSelected) CyberSettingsPalette.Accent.copy(alpha = 0.8f) else CyberSettingsPalette.TextMuted,
              fontSize = 9.5.sp,
              fontFamily = FontFamily.Monospace,
              maxLines = 1
            )
          }
        }
      }
    }
  }
}

@Composable
fun CyberSettingsSliderRow(
  title: String,
  valueLabel: String,
  value: Float,
  onValueChange: (Float) -> Unit,
  valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
  steps: Int = 0,
  subtitle: String? = null,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 12.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          color = CyberSettingsPalette.TextPrimary,
          fontSize = 14.sp,
          fontWeight = FontWeight.Medium
        )
        if (!subtitle.isNullOrBlank()) {
          Text(
            text = subtitle,
            color = CyberSettingsPalette.TextSecondary,
            fontSize = 11.sp
          )
        }
      }
      Text(
        text = valueLabel,
        color = CyberSettingsPalette.Accent,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        fontFamily = FontFamily.Monospace
      )
    }

    Spacer(modifier = Modifier.height(4.dp))

    Slider(
      value = value,
      onValueChange = onValueChange,
      valueRange = valueRange,
      steps = steps,
      colors = SliderDefaults.colors(
        thumbColor = CyberSettingsPalette.Accent,
        activeTrackColor = CyberSettingsPalette.Accent,
        inactiveTrackColor = CyberSettingsPalette.SurfaceElevated,
        activeTickColor = Color.Transparent,
        inactiveTickColor = Color.Transparent
      )
    )
  }
}
