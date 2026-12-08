package com.cyberos.nexuslauncher.dialer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.CyberCardBorder
import com.cyberos.nexuslauncher.ui.theme.CyberCardSurface
import com.cyberos.nexuslauncher.ui.theme.LauncherTheme
import com.cyberos.nexuslauncher.ui.theme.MatrixGreen
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.TextPrimary
import com.cyberos.nexuslauncher.ui.theme.TextSecondary

@Composable
fun DialerModal(
  contactsRepo: ContactsRepository,
  callRepo: TelecomCallRepository,
  onClose: () -> Unit
) {
  var dialedNumber by remember { mutableStateOf("") }
  val contacts by contactsRepo.contacts.collectAsState()

  LaunchedEffect(Unit) {
    contactsRepo.loadContacts()
  }

  // Filter contacts by matching dialed digits or name
  val matchingContacts = remember(dialedNumber, contacts) {
    if (dialedNumber.isBlank()) {
      contacts.take(4)
    } else {
      contacts.filter {
        it.number.replace("-", "").contains(dialedNumber) ||
          it.name.contains(dialedNumber, ignoreCase = true)
      }.take(5)
    }
  }

  val theme = LauncherTheme.colors

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(theme.background)
      .statusBarsPadding()
      .navigationBarsPadding()
      .padding(horizontal = 16.dp, vertical = 8.dp)
  ) {
    Column(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.SpaceBetween,
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      // 1. Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(
          onClick = onClose,
          modifier = Modifier.size(40.dp).semantics { contentDescription = "Close dialer" }
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Close",
            tint = theme.primary,
            modifier = Modifier.size(24.dp)
          )
        }

        Text(
          text = "CYBER TELECOM / DIALER",
          style = MaterialTheme.typography.titleMedium,
          color = theme.primary,
          letterSpacing = 1.5.sp
        )

        Spacer(modifier = Modifier.size(40.dp))
      }

      // 2. Matching Contacts preview
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .padding(vertical = 6.dp)
      ) {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          items(matchingContacts, key = { it.id + it.number }) { contact ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(theme.card)
                .border(1.dp, theme.cardBorder, RoundedCornerShape(10.dp))
                .clickable {
                  dialedNumber = contact.number
                  callRepo.makeCall(contact.number)
                }
                .padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Box(
                modifier = Modifier
                  .size(34.dp)
                  .clip(CircleShape)
                  .background(theme.background)
                  .border(1.dp, theme.primary.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Default.Person,
                  contentDescription = null,
                  tint = theme.iconColor,
                  modifier = Modifier.size(18.dp)
                )
              }
              Spacer(modifier = Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = contact.name,
                  style = MaterialTheme.typography.titleMedium,
                  fontSize = 14.sp,
                  color = theme.textColor
                )
                Text(
                  text = contact.number,
                  style = MaterialTheme.typography.bodySmall,
                  color = theme.textSecondary
                )
              }
              Icon(
                imageVector = Icons.Default.Call,
                contentDescription = "Call",
                tint = theme.primary,
                modifier = Modifier.size(20.dp)
              )
            }
          }
        }
      }

      // 3. Dialed Number Display
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(56.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(theme.card)
          .border(1.2.dp, theme.cardBorder, RoundedCornerShape(12.dp))
          .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = dialedNumber.ifEmpty { "ENTER NUMBER..." },
          style = MaterialTheme.typography.headlineMedium,
          fontSize = if (dialedNumber.length > 12) 18.sp else 22.sp,
          color = if (dialedNumber.isEmpty()) theme.textSecondary else theme.textColor,
          maxLines = 1,
          textAlign = TextAlign.Start,
          modifier = Modifier.weight(1f)
        )

        if (dialedNumber.isNotEmpty()) {
          IconButton(
            onClick = {
              if (dialedNumber.isNotEmpty()) {
                dialedNumber = dialedNumber.dropLast(1)
              }
            },
            modifier = Modifier.size(36.dp)
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Backspace,
              contentDescription = "Backspace",
              tint = theme.primary,
              modifier = Modifier.size(20.dp)
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // 4. Keypad
      DialerKeypad(
        onDigitPress = { digit ->
          if (dialedNumber.length < 24) {
            dialedNumber += digit
          }
        }
      )

      Spacer(modifier = Modifier.height(14.dp))

      // 5. Call Trigger Button
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center
      ) {
        Box(
          modifier = Modifier
            .size(62.dp)
            .semantics { contentDescription = "Initiate Call" }
          .clip(CircleShape)
          .background(theme.primary.copy(alpha = 0.2f))
          .border(1.5.dp, theme.primary, CircleShape)
          .clickable {
            if (dialedNumber.isNotBlank()) {
              callRepo.makeCall(dialedNumber)
            }
          },
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Default.Call,
          contentDescription = "Call",
          tint = theme.primary,
          modifier = Modifier.size(28.dp)
        )
      }
    }
    }
  }
}
