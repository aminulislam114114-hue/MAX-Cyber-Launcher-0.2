package com.cyberos.nexuslauncher.ui.theme

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LayersClear
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.cyberos.nexuslauncher.settings.CyberSettingsGroup
import com.cyberos.nexuslauncher.settings.CyberSettingsPalette
import com.cyberos.nexuslauncher.settings.LauncherSettingsRepository
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun PremiumThemesScreen(
  settingsRepo: LauncherSettingsRepository,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
  showTopBar: Boolean = true,
  onOpenCustomizer: (() -> Unit)? = null
) {
  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  val settings by settingsRepo.settings.collectAsState()

  var customThemes by remember { mutableStateOf(PremiumThemeCatalog.loadCustomThemes(context)) }
  var recentlyAppliedLabel by remember { mutableStateOf<String?>(null) }

  // Custom Photo Picker theme builder & code entry state
  var pendingUri by remember { mutableStateOf<String?>(null) }
  var showCreateDialog by remember { mutableStateOf(false) }
  var customNameInput by remember { mutableStateOf("") }
  var customCodeInput by remember { mutableStateOf("") }
  var showCodeEntryDialog by remember { mutableStateOf(false) }
  var codeEntryInput by remember { mutableStateOf("") }
  var codeEntryError by remember { mutableStateOf<String?>(null) }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri: Uri? ->
    if (uri != null) {
      try {
        context.contentResolver.takePersistableUriPermission(
          uri,
          Intent.FLAG_GRANT_READ_URI_PERMISSION
        )
      } catch (_: Exception) {}
      pendingUri = uri.toString()
      val nextAutoCode = ((PremiumThemeCatalog.BUILT_IN_THEMES.size + customThemes.size)).toString()
      customNameInput = ""
      customCodeInput = nextAutoCode
      showCreateDialog = true
    }
  }

  val allThemes = remember(customThemes) {
    buildList {
      add(PremiumThemeCatalog.SOLO_LEVELING)
      addAll(customThemes)
      add(PremiumThemeCatalog.DEFAULT_CLEAN)
    }
  }

  val activeTheme = remember(settings.homeWallpaperCode, customThemes) {
    PremiumThemeCatalog.findByCode(settings.homeWallpaperCode, customThemes)
      ?: PremiumThemeCatalog.DEFAULT_CLEAN
  }

  LaunchedEffect(recentlyAppliedLabel) {
    if (recentlyAppliedLabel != null) {
      delay(2200)
      recentlyAppliedLabel = null
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(CyberSettingsPalette.Background)
      .then(
        if (showTopBar) Modifier.statusBarsPadding().navigationBarsPadding()
        else Modifier
      )
      .testTag("premium_themes_screen")
  ) {
    if (showTopBar) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f)
        ) {
          IconButton(
            onClick = onClose,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("premium_themes_back_button")
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back",
              tint = CyberSettingsPalette.TextPrimary,
              modifier = Modifier.size(22.dp)
            )
          }
          Spacer(modifier = Modifier.width(6.dp))
          Icon(
            imageVector = Icons.Default.AutoAwesome,
            contentDescription = null,
            tint = CyberSettingsPalette.Accent,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text(
              text = "PREMIUM THEMES",
              color = CyberSettingsPalette.TextPrimary,
              fontSize = 16.sp,
              fontWeight = FontWeight.SemiBold,
              letterSpacing = 1.sp
            )
            Text(
              text = "হোম স্ক্রিন ব্যাকগ্রাউন্ড থিম স্টুডিও",
              color = CyberSettingsPalette.TextSecondary,
              fontSize = 10.5.sp
            )
          }
        }

        if (onOpenCustomizer != null) {
          Surface(
            modifier = Modifier
              .clip(RoundedCornerShape(9.dp))
              .clickable { onOpenCustomizer() }
              .testTag("premium_themes_customize_button"),
            shape = RoundedCornerShape(9.dp),
            color = CyberSettingsPalette.Surface,
            border = BorderStroke(0.8.dp, CyberSettingsPalette.Border)
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = "Customize Colors",
                tint = CyberSettingsPalette.Accent,
                modifier = Modifier.size(14.dp)
              )
              Spacer(modifier = Modifier.width(5.dp))
              Text(
                text = "COLORS",
                color = CyberSettingsPalette.TextPrimary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold
              )
            }
          }
        }
      }
      HorizontalDivider(thickness = 0.6.dp, color = CyberSettingsPalette.Divider)
    }

    Box(modifier = Modifier.fillMaxSize()) {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        // 1. Active Home Background Theme Banner + Opacity Control
        item(key = "active_banner") {
          CyberSettingsGroup(borderColor = activeTheme.accentColor.copy(alpha = 0.45f)) {
            Column(modifier = Modifier.padding(14.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.weight(1f)
                ) {
                  // Small square live thumbnail
                  Box(
                    modifier = Modifier
                      .size(54.dp)
                      .clip(RoundedCornerShape(10.dp))
                      .background(Color.Black)
                      .border(0.8.dp, activeTheme.accentColor.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                  ) {
                    HomeThemeWallpaperPreview(
                      theme = activeTheme,
                      opacity = settings.homeWallpaperOpacity,
                      modifier = Modifier.fillMaxSize()
                    )
                  }

                  Spacer(modifier = Modifier.width(12.dp))

                  Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = activeTheme.accentColor.copy(alpha = 0.16f),
                        border = BorderStroke(0.6.dp, activeTheme.accentColor.copy(alpha = 0.45f))
                      ) {
                        Text(
                          text = "CODE: ${activeTheme.code}",
                          color = activeTheme.accentColor,
                          fontSize = 9.5.sp,
                          fontWeight = FontWeight.Bold,
                          fontFamily = FontFamily.Monospace,
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                      }
                      Spacer(modifier = Modifier.width(6.dp))
                      Text(
                        text = if (activeTheme.code == "0") "OFF" else "ACTIVE",
                        color = if (activeTheme.code == "0") CyberSettingsPalette.TextSecondary else activeTheme.accentColor,
                        fontSize = 9.5.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold
                      )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                      text = activeTheme.name,
                      color = CyberSettingsPalette.TextPrimary,
                      fontSize = 15.5.sp,
                      fontWeight = FontWeight.SemiBold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                    Text(
                      text = activeTheme.banglaSubtitle,
                      color = CyberSettingsPalette.TextSecondary,
                      fontSize = 11.sp,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                }

                Column(
                  horizontalAlignment = Alignment.End,
                  verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  // Add your own wallpaper button
                  OutlinedButton(
                    onClick = {
                      photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                      )
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.8.dp, CyberSettingsPalette.AccentBorder),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("add_custom_home_theme_button")
                  ) {
                    Icon(
                      imageVector = Icons.Default.AddPhotoAlternate,
                      contentDescription = "Add Custom Theme",
                      tint = CyberSettingsPalette.Accent,
                      modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                      text = "NEW",
                      color = CyberSettingsPalette.Accent,
                      fontSize = 11.sp,
                      fontWeight = FontWeight.SemiBold
                    )
                  }

                  OutlinedButton(
                    onClick = {
                      codeEntryInput = ""
                      codeEntryError = null
                      showCodeEntryDialog = true
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.8.dp, CyberSettingsPalette.Border),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("premium_themes_redeem_code_button")
                  ) {
                    Icon(
                      imageVector = Icons.Default.Key,
                      contentDescription = "Enter Theme Code",
                      tint = CyberSettingsPalette.TextPrimary,
                      modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                      text = "CODE",
                      color = CyberSettingsPalette.TextPrimary,
                      fontSize = 10.5.sp,
                      fontWeight = FontWeight.SemiBold
                    )
                  }
                }
              }

              if (activeTheme.code != "0") {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(thickness = 0.6.dp, color = CyberSettingsPalette.Divider)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = "Background Brightness",
                    color = CyberSettingsPalette.TextSecondary,
                    fontSize = 11.5.sp
                  )
                  Text(
                    text = "${(settings.homeWallpaperOpacity * 100).roundToInt()}%",
                    color = CyberSettingsPalette.Accent,
                    fontSize = 11.5.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold
                  )
                }
                Slider(
                  value = settings.homeWallpaperOpacity,
                  onValueChange = { settingsRepo.updateHomeWallpaperOpacity(it) },
                  valueRange = 0.35f..1.0f,
                  colors = SliderDefaults.colors(
                    thumbColor = CyberSettingsPalette.Accent,
                    activeTrackColor = CyberSettingsPalette.Accent,
                    inactiveTrackColor = CyberSettingsPalette.Border
                  )
                )
              }
            }
          }
        }

        // 2. Section header
        item(key = "section_header") {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "HOME SCREEN BACKGROUND THEMES",
              color = CyberSettingsPalette.TextSecondary,
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold,
              letterSpacing = 1.sp
            )
            Text(
              text = "${allThemes.size} items",
              color = CyberSettingsPalette.TextMuted,
              fontSize = 11.sp,
              fontFamily = FontFamily.Monospace
            )
          }
        }

        // 3. 2-Column Theme Gallery Grid
        val rows = allThemes.chunked(2)
        items(rows, key = { row -> row.joinToString("_") { it.code } }) { rowThemes ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            rowThemes.forEach { itemTheme ->
              val isSelected = settings.homeWallpaperCode == itemTheme.code
              HomeThemeGalleryCard(
                theme = itemTheme,
                isActive = isSelected,
                onSelect = {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  settingsRepo.updateHomeWallpaperCode(itemTheme.code)
                  recentlyAppliedLabel = "${itemTheme.name} (Code: ${itemTheme.code})"
                },
                onDelete = if (itemTheme.isCustomCreated) {
                  {
                    if (settings.homeWallpaperCode == itemTheme.code) {
                      settingsRepo.updateHomeWallpaperCode("0")
                    }
                    PremiumThemeCatalog.deleteCustomTheme(context, itemTheme.code)
                    customThemes = PremiumThemeCatalog.loadCustomThemes(context)
                  }
                } else null,
                modifier = Modifier.weight(1f)
              )
            }
            if (rowThemes.size == 1) {
              Spacer(modifier = Modifier.weight(1f))
            }
          }
        }

        item(key = "bottom_pad") {
          Spacer(modifier = Modifier.height(28.dp))
        }
      }

      androidx.compose.animation.AnimatedVisibility(
        visible = recentlyAppliedLabel != null,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(220)),
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .padding(bottom = 16.dp)
      ) {
        recentlyAppliedLabel?.let { label ->
          Surface(
            shape = RoundedCornerShape(24.dp),
            color = CyberSettingsPalette.SurfaceElevated,
            border = BorderStroke(1.dp, activeTheme.accentColor.copy(alpha = 0.75f)),
            modifier = Modifier.testTag("theme_applied_banner")
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = activeTheme.accentColor,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "$label হোম স্ক্রিনে সেট হয়েছে",
                color = CyberSettingsPalette.TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
              )
            }
          }
        }
      }
    }
  }

  // Dialog for saving user-picked photo as a named & coded Premium Theme
  if (showCreateDialog && pendingUri != null) {
    AlertDialog(
      onDismissRequest = {
        showCreateDialog = false
        pendingUri = null
      },
      containerColor = CyberSettingsPalette.Surface,
      title = {
        Text(
          text = "Create Home Theme",
          color = CyberSettingsPalette.TextPrimary,
          fontSize = 16.sp,
          fontWeight = FontWeight.SemiBold
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "থিমের নাম ও কোড নাম লিখুন:",
            color = CyberSettingsPalette.TextSecondary,
            fontSize = 12.sp
          )
          OutlinedTextField(
            value = customNameInput,
            onValueChange = { customNameInput = it },
            label = { Text("Theme Name") },
            placeholder = { Text("e.g. Solo Leveling") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = CyberSettingsPalette.Accent,
              unfocusedBorderColor = CyberSettingsPalette.Border,
              focusedTextColor = CyberSettingsPalette.TextPrimary,
              unfocusedTextColor = CyberSettingsPalette.TextPrimary
            ),
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = customCodeInput,
            onValueChange = { customCodeInput = it },
            label = { Text("Theme Code") },
            placeholder = { Text("e.g. 2") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = CyberSettingsPalette.Accent,
              unfocusedBorderColor = CyberSettingsPalette.Border,
              focusedTextColor = CyberSettingsPalette.TextPrimary,
              unfocusedTextColor = CyberSettingsPalette.TextPrimary
            ),
            modifier = Modifier.fillMaxWidth()
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val saved = PremiumThemeCatalog.saveCustomTheme(
              context = context,
              name = customNameInput,
              code = customCodeInput,
              imageUri = pendingUri!!
            )
            customThemes = PremiumThemeCatalog.loadCustomThemes(context)
            settingsRepo.updateHomeWallpaperCode(saved.code)
            recentlyAppliedLabel = "${saved.name} (Code: ${saved.code})"
            showCreateDialog = false
            pendingUri = null
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = CyberSettingsPalette.Accent,
            contentColor = Color.Black
          )
        ) {
          Text("Save & Apply", fontWeight = FontWeight.SemiBold)
        }
      },
      dismissButton = {
        OutlinedButton(
          onClick = {
            showCreateDialog = false
            pendingUri = null
          },
          border = BorderStroke(0.8.dp, CyberSettingsPalette.Border)
        ) {
          Text("Cancel", color = CyberSettingsPalette.TextSecondary)
        }
      }
    )
  }

  if (showCodeEntryDialog) {
    AlertDialog(
      onDismissRequest = { showCodeEntryDialog = false },
      containerColor = CyberSettingsPalette.Surface,
      title = {
        Text(
          text = "Apply Theme by Code",
          color = CyberSettingsPalette.TextPrimary,
          fontSize = 16.sp,
          fontWeight = FontWeight.SemiBold
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "থিমের কোড নাম লিখুন (যেমন: Solo Leveling এর জন্য 1, Default এর জন্য 0):",
            color = CyberSettingsPalette.TextSecondary,
            fontSize = 12.sp
          )
          OutlinedTextField(
            value = codeEntryInput,
            onValueChange = {
              codeEntryInput = it
              codeEntryError = null
            },
            label = { Text("Theme Code") },
            placeholder = { Text("e.g. 1") },
            singleLine = true,
            isError = codeEntryError != null,
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = CyberSettingsPalette.Accent,
              unfocusedBorderColor = CyberSettingsPalette.Border,
              focusedTextColor = CyberSettingsPalette.TextPrimary,
              unfocusedTextColor = CyberSettingsPalette.TextPrimary
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("theme_code_input")
          )
          codeEntryError?.let { err ->
            Text(
              text = err,
              color = CyberSettingsPalette.Danger,
              fontSize = 11.sp
            )
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val trimmed = codeEntryInput.trim()
            val matched = PremiumThemeCatalog.findByCode(trimmed, customThemes)
            if (matched != null) {
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              settingsRepo.updateHomeWallpaperCode(matched.code)
              recentlyAppliedLabel = "${matched.name} (Code: ${matched.code})"
              showCodeEntryDialog = false
            } else {
              codeEntryError = "কোড '$trimmed' পাওয়া যায়নি"
            }
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = CyberSettingsPalette.Accent,
            contentColor = Color.Black
          ),
          modifier = Modifier.testTag("theme_code_apply_button")
        ) {
          Text("Apply", fontWeight = FontWeight.SemiBold)
        }
      },
      dismissButton = {
        OutlinedButton(
          onClick = { showCodeEntryDialog = false },
          border = BorderStroke(0.8.dp, CyberSettingsPalette.Border)
        ) {
          Text("Cancel", color = CyberSettingsPalette.TextSecondary)
        }
      }
    )
  }
}

@Composable
private fun HomeThemeGalleryCard(
  theme: HomeBackgroundTheme,
  isActive: Boolean,
  onSelect: () -> Unit,
  onDelete: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = ripple(color = theme.accentColor),
        onClick = onSelect
      )
      .testTag("theme_card_${theme.code}"),
    shape = RoundedCornerShape(14.dp),
    color = CyberSettingsPalette.Surface,
    border = BorderStroke(
      width = if (isActive) 1.8.dp else 0.8.dp,
      color = if (isActive) theme.accentColor else CyberSettingsPalette.Border
    )
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      // Portrait wallpaper preview + mini Orbit HUD overlay
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(210.dp)
          .background(Color.Black)
      ) {
        HomeThemeWallpaperPreview(
          theme = theme,
          opacity = 0.94f,
          modifier = Modifier.fillMaxSize()
        )

        // Subtle miniature Orbit wireframe over artwork so user sees Home Screen effect
        if (theme.code != "0") {
          MiniOrbitWireframeOverlay(
            accentColor = theme.accentColor,
            modifier = Modifier
              .size(86.dp)
              .align(Alignment.Center)
          )
        }

        // Top-left Code Name badge
        Surface(
          modifier = Modifier
            .align(Alignment.TopStart)
            .padding(8.dp),
          shape = RoundedCornerShape(6.dp),
          color = Color.Black.copy(alpha = 0.78f),
          border = BorderStroke(0.7.dp, theme.accentColor.copy(alpha = 0.65f))
        ) {
          Text(
            text = "CODE ${theme.code}",
            color = theme.accentColor,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
          )
        }

        // Top-right Active or Delete
        if (isActive) {
          Surface(
            modifier = Modifier
              .align(Alignment.TopEnd)
              .padding(8.dp),
            shape = CircleShape,
            color = theme.accentColor
          ) {
            Icon(
              imageVector = Icons.Default.Check,
              contentDescription = "Active",
              tint = Color.Black,
              modifier = Modifier
                .padding(4.dp)
                .size(12.dp)
            )
          }
        } else if (onDelete != null) {
          IconButton(
            onClick = onDelete,
            modifier = Modifier
              .align(Alignment.TopEnd)
              .padding(4.dp)
              .size(28.dp)
          ) {
            Icon(
              imageVector = Icons.Default.DeleteOutline,
              contentDescription = "Delete Custom Theme",
              tint = CyberSettingsPalette.Danger,
              modifier = Modifier.size(16.dp)
            )
          }
        }
      }

      HorizontalDivider(thickness = 0.6.dp, color = CyberSettingsPalette.Divider)

      // Metadata footer
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 10.dp)
      ) {
        Text(
          text = theme.name,
          color = CyberSettingsPalette.TextPrimary,
          fontSize = 14.sp,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = theme.banglaSubtitle,
          color = CyberSettingsPalette.TextSecondary,
          fontSize = 10.5.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Code: ${theme.code}",
            color = CyberSettingsPalette.TextMuted,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace
          )
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = if (isActive) theme.accentColor.copy(alpha = 0.16f) else CyberSettingsPalette.Background,
            border = BorderStroke(
              0.7.dp,
              if (isActive) theme.accentColor else CyberSettingsPalette.Border
            )
          ) {
            Text(
              text = if (isActive) "ACTIVE" else "SELECT",
              color = if (isActive) theme.accentColor else CyberSettingsPalette.TextPrimary,
              fontSize = 9.5.sp,
              fontWeight = FontWeight.Bold,
              fontFamily = FontFamily.Monospace,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
          }
        }
      }
    }
  }
}

@Composable
private fun HomeThemeWallpaperPreview(
  theme: HomeBackgroundTheme,
  opacity: Float,
  modifier: Modifier = Modifier
) {
  when {
    theme.drawableRes != null -> {
      Image(
        painter = painterResource(id = theme.drawableRes),
        contentDescription = theme.name,
        contentScale = ContentScale.Crop,
        modifier = modifier.graphicsLayer(alpha = opacity)
      )
    }
    theme.customImageUri != null -> {
      AsyncImage(
        model = Uri.parse(theme.customImageUri),
        contentDescription = theme.name,
        contentScale = ContentScale.Crop,
        modifier = modifier.graphicsLayer(alpha = opacity)
      )
    }
    else -> {
      Box(
        modifier = modifier.background(Color.Black),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Default.LayersClear,
          contentDescription = "No Background",
          tint = CyberSettingsPalette.TextMuted,
          modifier = Modifier.size(28.dp)
        )
      }
    }
  }
}

@Composable
private fun MiniOrbitWireframeOverlay(
  accentColor: Color,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier,
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val c = Offset(size.width / 2f, size.height / 2f)
      val r = size.minDimension / 2f
      drawCircle(
        color = accentColor.copy(alpha = 0.65f),
        radius = r * 0.90f,
        center = c,
        style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)
      )
      drawCircle(
        color = Color.White.copy(alpha = 0.25f),
        radius = r * 0.48f,
        center = c,
        style = Stroke(width = 0.8.dp.toPx())
      )
      for (i in 0 until 6) {
        val rad = ((i * 60f - 90f) * PI / 180f).toFloat()
        drawCircle(
          color = Color.White.copy(alpha = 0.88f),
          radius = 2.dp.toPx(),
          center = Offset(c.x + r * 0.90f * cos(rad), c.y + r * 0.90f * sin(rad))
        )
      }
    }
    Text(
      text = "12:45",
      color = Color.White.copy(alpha = 0.92f),
      fontSize = 10.sp,
      fontWeight = FontWeight.Bold,
      fontFamily = FontFamily.Monospace,
      modifier = Modifier
        .clip(RoundedCornerShape(4.dp))
        .background(Color.Black.copy(alpha = 0.22f))
        .padding(horizontal = 4.dp, vertical = 1.dp)
    )
  }
}
