package com.cyberos.nexuslauncher.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.ui.graphics.vector.ImageVector

enum class SettingsSectionType(
  val id: String,
  val title: String,
  val banglaTitle: String,
  val subtitle: String,
  val icon: ImageVector,
  val tag: String
) {
  AI_AGENT(
    id = "ai_agent",
    title = "CYBER MULTILINGUAL AI AGENT",
    banglaTitle = "মাল্টিলিঙ্গুয়াল এআই এজেন্ট",
    subtitle = "Gemini 3.5 Flash, Messenger floating chat head, language & directives",
    icon = Icons.Default.SmartToy,
    tag = "INTELLIGENCE"
  ),
  ASSISTIVE_TOUCH(
    id = "assistive_touch",
    title = "ASSISTIVE TOUCH & GESTURES",
    banglaTitle = "অ্যাসিস্টিভ টাচ ও জেসচার",
    subtitle = "Floating button, custom control panel, double-tap lock & gestures",
    icon = Icons.Default.TouchApp,
    tag = "NAVIGATION"
  ),
  EDGE_PANEL(
    id = "edge_panel",
    title = "RIGHT EDGE SWIPE PANEL",
    banglaTitle = "রাইট এজ সোয়াইপ ও কার্ভড প্যানেল",
    subtitle = "Radial curved apps arc, multi-hub, haptic & sound effects",
    icon = Icons.Default.Swipe,
    tag = "NAVIGATION"
  ),
  GAME_BOOSTER(
    id = "game_booster",
    title = "CYBER GAME BOOSTER",
    banglaTitle = "সাইবার গেম বুস্টার",
    subtitle = "Game vault, telemetry HUD, FPS monitor & performance modes",
    icon = Icons.Default.SportsEsports,
    tag = "PERFORMANCE"
  ),
  RAM_BOOSTER(
    id = "ram_booster",
    title = "RAM & MEMORY BOOSTER",
    banglaTitle = "র‍্যাম ও মেমোরি বুস্টার",
    subtitle = "Safe memory optimization, top process monitor & free RAM report",
    icon = Icons.Default.Speed,
    tag = "PERFORMANCE"
  ),
  PREMIUM_THEMES(
    id = "premium_themes",
    title = "PREMIUM THEMES",
    banglaTitle = "প্রিমিয়াম থিম স্টুডিও",
    subtitle = "Curated luxury, cyberpunk, minimal & AMOLED launcher themes",
    icon = Icons.Default.AutoAwesome,
    tag = "VISUALS"
  ),
  THEME(
    id = "theme",
    title = "THEME & COLOR ENGINE",
    banglaTitle = "থিম ও কালার ইঞ্জিন",
    subtitle = "Presets, custom neon palettes, color picker & visual preview",
    icon = Icons.Default.Palette,
    tag = "VISUALS"
  ),
  FONT_OPTIONS(
    id = "font_options",
    title = "FONT & ORBIT ICON COLOR",
    banglaTitle = "ফন্ট ও অরবিট আইকন নিয়ন কালার",
    subtitle = "Font color, Orbit ring icon neon color & aura, glow toggle & normal mode",
    icon = Icons.Default.ColorLens,
    tag = "VISUALS"
  ),
  APP_OPENING(
    id = "app_opening",
    title = "APP OPENING ANIMATION",
    banglaTitle = "অ্যাপ ওপেনিং অ্যানিমেশন",
    subtitle = "Cyber neon scan, pulse glow, glitch, particles & SFX sound",
    icon = Icons.Default.Animation,
    tag = "ANIMATION"
  ),
  HACKER_ANIMATION(
    id = "hacker_animation",
    title = "HACKER ANIMATION & TRANSITIONS",
    banglaTitle = "হ্যাকার অ্যানিমেশন ও ট্রানজিশন",
    subtitle = "Animation No. 1, zoom-out transitions, speed, intensity, color & glow",
    icon = Icons.Default.Security,
    tag = "ANIMATION"
  ),
  SOUND_EFFECTS(
    id = "sound_effects",
    title = "SOUND EFFECTS & VOLUME",
    banglaTitle = "সাউন্ড ইফেক্ট ও ভলিউম",
    subtitle = "Master ON/OFF, volume slider, launch, transition, edge & dialer SFX",
    icon = Icons.AutoMirrored.Filled.VolumeUp,
    tag = "AUDIO"
  ),
  ORBIT_RING(
    id = "orbit_ring",
    title = "ORBIT RING & ICONS",
    banglaTitle = "অরবিট রিং ও আইকন",
    subtitle = "Ring scale, icon size, kinetic rotation speed modes",
    icon = Icons.Default.Tune,
    tag = "HUD LAYOUT"
  ),
  HUD_INTERFACE(
    id = "hud_interface",
    title = "HUD & TELEMETRY",
    banglaTitle = "এইচইউডি ও টেলিমেট্রি",
    subtitle = "Outer ticks, holographic radar sweep, weather & battery display",
    icon = Icons.Default.Sensors,
    tag = "TELEMETRY"
  ),
  SYSTEM_RESET(
    id = "system_reset",
    title = "SYSTEM & DATA RESTORE",
    banglaTitle = "সিস্টেম ও ব্যাকআপ",
    subtitle = "Reset preferences, restore removed apps, telemetry status",
    icon = Icons.Default.RestartAlt,
    tag = "MAINTENANCE"
  ),
  LANGUAGE(
    id = "language",
    title = "LANGUAGE / ভাষা",
    banglaTitle = "ভাষা নির্বাচন (১৬টি ভাষা)",
    subtitle = "Switch launcher UI across 16 supported languages",
    icon = Icons.Default.Language,
    tag = "VISUALS"
  ),
  APP_LOCK(
    id = "app_lock",
    title = "APP LOCK & BIOMETRICS",
    banglaTitle = "অ্যাপ লক ও বায়োমেট্রিক",
    subtitle = "4-digit PBKDF2 PIN, fingerprint unlock & per-app lock",
    icon = Icons.Default.Lock,
    tag = "SECURITY"
  ),
  HIDDEN_VAULT(
    id = "hidden_vault",
    title = "HIDDEN APPS VAULT",
    banglaTitle = "হিডেন অ্যাপস ভল্ট",
    subtitle = "Hide sensitive apps from launcher or restore hidden apps",
    icon = Icons.Default.VisibilityOff,
    tag = "SECURITY"
  ),
  FACE_GUARD(
    id = "face_guard",
    title = "FACE GUARD AUTO-LOCK",
    banglaTitle = "ফেস গার্ড অটো-লক",
    subtitle = "Verifies owner face on unlock & intervals; locks unknown users",
    icon = Icons.Default.Face,
    tag = "SECURITY"
  )
}
