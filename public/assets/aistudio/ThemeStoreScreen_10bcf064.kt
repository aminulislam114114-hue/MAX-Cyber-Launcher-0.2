package com.cyberos.nexuslauncher.theme

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Cyan = Color(0xFF00E5FF)
private val Mono = FontFamily.Monospace

/**
 * Theme picker: free + premium themes, with a "premium code" dialog.
 * Open it from your launcher settings (gear icon on the home screen).
 */
@Composable
fun ThemeStoreScreen(
    manager: PremiumThemeManager,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var unlockTarget by remember { mutableStateOf<ThemeAssets?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(onClick = onBack) {
                Text("< HOME", color = Cyan, fontFamily = Mono, fontSize = 12.sp)
            }
            Spacer(Modifier.weight(1f))
            Text(
                "THEMES",
                color = Color.White,
                fontFamily = Mono,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
            )
        }

        Spacer(Modifier.height(16.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            items(ThemeCatalog.all, key = { it.id }) { theme ->
                ThemeCard(
                    theme = theme,
                    isActive = manager.activeThemeId == theme.id,
                    isUnlocked = manager.isUnlocked(theme),
                    onApply = { manager.apply(theme) },
                    onUnlock = { unlockTarget = theme },
                )
            }
        }
    }

    unlockTarget?.let {
        UnlockDialog(
            manager = manager,
            onDismiss = { unlockTarget = null },
        )
    }
}

@Composable
private fun ThemeCard(
    theme: ThemeAssets,
    isActive: Boolean,
    isUnlocked: Boolean,
    onApply: () -> Unit,
    onUnlock: () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
            .clip(shape)
            .background(Color(0xFF0A1418))
            .border(
                width = if (isActive) 2.dp else 1.dp,
                color = if (isActive) Cyan else Color.White.copy(alpha = 0.15f),
                shape = shape,
            )
    ) {
        theme.previewRes?.let {
            Image(
                painter = painterResource(it),
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
            )
        }
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                    )
                )
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    theme.displayName.uppercase(),
                    color = Color.White,
                    fontFamily = Mono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                )
                Text(
                    when {
                        !theme.isPremium -> "FREE"
                        isUnlocked -> "PREMIUM - UNLOCKED"
                        else -> "PREMIUM - LOCKED"
                    },
                    color = if (theme.isPremium) Color(0xFFB388FF) else Cyan,
                    fontFamily = Mono,
                    fontSize = 11.sp,
                )
            }
            when {
                isActive -> Text("ACTIVE", color = Cyan, fontFamily = Mono, fontSize = 12.sp)
                isUnlocked -> OutlinedButton(onClick = onApply) {
                    Text("APPLY", color = Cyan, fontFamily = Mono, fontSize = 12.sp)
                }
                else -> OutlinedButton(onClick = onUnlock) {
                    Text("UNLOCK", color = Color(0xFFB388FF), fontFamily = Mono, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun UnlockDialog(
    manager: PremiumThemeManager,
    onDismiss: () -> Unit,
) {
    var code by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0A1418),
        title = {
            Text("ENTER PREMIUM CODE", color = Color.White, fontFamily = Mono, fontSize = 15.sp)
        },
        text = {
            Column {
                OutlinedTextField(
                    value = code,
                    onValueChange = {
                        code = it
                        error = false
                    },
                    singleLine = true,
                    isError = error,
                    label = { Text("CODE", fontFamily = Mono) },
                )
                if (error) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "INVALID CODE",
                        color = Color(0xFFFF5252),
                        fontFamily = Mono,
                        fontSize = 11.sp,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                when (manager.redeem(code)) {
                    is RedeemResult.Success -> onDismiss()
                    RedeemResult.Invalid -> error = true
                }
            }) {
                Text("UNLOCK", color = Cyan, fontFamily = Mono)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = Color.White.copy(alpha = 0.7f), fontFamily = Mono)
            }
        },
    )
}
