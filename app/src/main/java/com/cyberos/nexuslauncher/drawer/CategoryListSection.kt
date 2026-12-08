package com.cyberos.nexuslauncher.drawer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.CyberCardBorder
import com.cyberos.nexuslauncher.ui.theme.CyberCardSurface
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.TextPrimary
import com.cyberos.nexuslauncher.ui.theme.TextSecondary

@Composable
fun CategoryListSection(
  categories: List<AppCategory>,
  selectedCategory: AppCategory,
  onCategorySelected: (AppCategory) -> Unit,
  getCategoryCount: (AppCategory) -> Int,
  modifier: Modifier = Modifier
) {
  LazyRow(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    items(categories, key = { it.id }) { category ->
      val isSelected = category == selectedCategory
      val count = getCategoryCount(category)

      val backgroundColor = if (isSelected) NeonCyan.copy(alpha = 0.15f) else CyberCardSurface
      val borderColor = if (isSelected) NeonCyan else CyberCardBorder
      val textColor = if (isSelected) NeonCyan else TextSecondary

      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(14.dp))
          .background(backgroundColor)
          .border(1.dp, borderColor, RoundedCornerShape(14.dp))
          .clickable { onCategorySelected(category) }
          .padding(horizontal = 12.dp, vertical = 6.dp)
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = category.title,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            fontSize = 11.sp
          )
          Spacer(modifier = Modifier.width(6.dp))
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .background(if (isSelected) NeonCyan.copy(alpha = 0.25f) else CyberBlack)
              .padding(horizontal = 5.dp, vertical = 1.dp)
          ) {
            Text(
              text = "$count",
              style = MaterialTheme.typography.labelSmall,
              color = if (isSelected) TextPrimary else TextSecondary,
              fontSize = 9.sp
            )
          }
        }
      }
    }
  }
}
