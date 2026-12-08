package com.cyberos.nexuslauncher.drawer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.TextSecondary

@Composable
fun AlphabetIndexBar(
  letters: List<Char>,
  selectedLetter: Char?,
  onLetterSelected: (Char) -> Unit,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier.padding(vertical = 4.dp),
    verticalArrangement = Arrangement.SpaceEvenly,
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    letters.forEach { char ->
      val isSelected = selectedLetter == char
      Text(
        text = char.toString(),
        style = MaterialTheme.typography.labelSmall,
        fontSize = 10.sp,
        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
        color = if (isSelected) NeonCyan else TextSecondary.copy(alpha = 0.6f),
        modifier = Modifier
          .clickable { onLetterSelected(char) }
          .padding(vertical = 1.dp, horizontal = 4.dp)
      )
    }
  }
}
