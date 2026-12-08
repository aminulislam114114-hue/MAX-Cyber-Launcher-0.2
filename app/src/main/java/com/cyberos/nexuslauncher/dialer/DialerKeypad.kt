package com.cyberos.nexuslauncher.dialer

import android.media.ToneGenerator
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.hud.HackerSoundSynthesizer
import com.cyberos.nexuslauncher.ui.theme.LauncherTheme
import kotlinx.coroutines.launch

data class KeypadKey(
  val digit: String,
  val letters: String = "",
  val tone: Int = ToneGenerator.TONE_DTMF_1
)

@Composable
fun DialerKeypad(
  onDigitPress: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val theme = LauncherTheme.colors
  val scope = rememberCoroutineScope()

  val rows = remember {
    listOf(
      listOf(
        KeypadKey("1", "", ToneGenerator.TONE_DTMF_1),
        KeypadKey("2", "ABC", ToneGenerator.TONE_DTMF_2),
        KeypadKey("3", "DEF", ToneGenerator.TONE_DTMF_3)
      ),
      listOf(
        KeypadKey("4", "GHI", ToneGenerator.TONE_DTMF_4),
        KeypadKey("5", "JKL", ToneGenerator.TONE_DTMF_5),
        KeypadKey("6", "MNO", ToneGenerator.TONE_DTMF_6)
      ),
      listOf(
        KeypadKey("7", "PQRS", ToneGenerator.TONE_DTMF_7),
        KeypadKey("8", "TUV", ToneGenerator.TONE_DTMF_8),
        KeypadKey("9", "WXYZ", ToneGenerator.TONE_DTMF_9)
      ),
      listOf(
        KeypadKey("*", "", ToneGenerator.TONE_DTMF_S),
        KeypadKey("0", "+", ToneGenerator.TONE_DTMF_0),
        KeypadKey("#", "", ToneGenerator.TONE_DTMF_P)
      )
    )
  }

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    rows.forEach { rowKeys ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
      ) {
        rowKeys.forEach { key ->
          Box(
            modifier = Modifier
              .size(68.dp)
              .semantics { contentDescription = "Dial ${key.digit} ${key.letters}" }
              .clip(CircleShape)
              .background(theme.card)
              .border(1.2.dp, theme.cardBorder, CircleShape)
              .clickable {
                scope.launch {
                  HackerSoundSynthesizer.playDialerDigitSound(key.digit)
                }
                onDigitPress(key.digit)
              },
            contentAlignment = Alignment.Center
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center
            ) {
              Text(
                text = key.digit,
                style = MaterialTheme.typography.titleLarge,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = theme.textColor
              )
              if (key.letters.isNotEmpty()) {
                Text(
                  text = key.letters,
                  style = MaterialTheme.typography.labelSmall,
                  fontSize = 8.sp,
                  color = theme.primary,
                  letterSpacing = 1.sp
                )
              }
            }
          }
        }
      }
    }
  }
}
