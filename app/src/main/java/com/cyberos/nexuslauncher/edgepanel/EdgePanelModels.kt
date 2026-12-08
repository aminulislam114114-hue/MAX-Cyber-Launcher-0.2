package com.cyberos.nexuslauncher.edgepanel

import androidx.compose.ui.graphics.Color
import com.cyberos.nexuslauncher.ui.theme.CyberBlack
import com.cyberos.nexuslauncher.ui.theme.ElectricBlue
import com.cyberos.nexuslauncher.ui.theme.MatrixGreen
import com.cyberos.nexuslauncher.ui.theme.NeonCyan
import com.cyberos.nexuslauncher.ui.theme.NeonMagenta
import com.cyberos.nexuslauncher.ui.theme.WarningAmber

enum class EdgeSwipeSensitivity(val label: String, val banglaLabel: String, val thresholdPxRatio: Float) {
  HIGH("High (Easy Swipe)", "উচ্চ (দ্রুত সক্রিয়)", 0.20f),
  MEDIUM("Medium (Balanced)", "মধ্যম (স্বাভাবিক)", 0.35f),
  LOW("Low (Deep Drag)", "নিম্ন (গভীর টান)", 0.50f)
}

enum class EdgeActivationArea(val label: String, val banglaLabel: String, val topFraction: Float, val bottomFraction: Float) {
  FULL_EDGE("Full Right Edge", "সম্পূর্ণ ডান প্রান্ত", 0.05f, 0.95f),
  CENTER_HALF("Middle Area (Recommended)", "মাঝের অংশ (প্রস্তাবিত)", 0.25f, 0.75f),
  TOP_HALF("Top Half", "উপরের অর্ধেক", 0.10f, 0.55f),
  BOTTOM_HALF("Bottom Half", "নিচের অর্ধেক", 0.45f, 0.90f)
}

enum class EdgePanelSize(val label: String, val banglaLabel: String, val scale: Float) {
  COMPACT("Compact", "কমপ্যাক্ট", 0.85f),
  NORMAL("Normal", "স্বাভাবিক", 1.0f),
  EXPANDED("Large", "বড়", 1.15f)
}

enum class EdgeAnimationSpeed(val label: String, val banglaLabel: String, val durationMs: Int, val staggerMs: Int) {
  FAST("Fast (Cyber Snappy)", "দ্রুত (স্ন্যাপি)", 200, 22),
  NORMAL("Balanced", "স্বাভাবিক", 300, 32),
  SMOOTH("Cinematic Smooth", "মসৃণ সিনেমাটিক", 420, 45)
}

enum class EdgeAnimationStyle(val label: String, val banglaLabel: String) {
  SPRING_ELASTIC("Spring Elastic", "স্প্রিং ইলাস্টিক"),
  SMOOTH_CINEMATIC("Smooth Arc", "মসৃণ আর্ক মোশন"),
  CYBER_QUICK("Cyber Fast", "সাইবার কুইক")
}

enum class EdgeBlurStyle(val label: String, val banglaLabel: String, val bgAlpha: Float, val cardAlpha: Float) {
  CYBER_NEON("Cyber Neon Glass", "সাইবার নিয়ন গ্লাস", 0.85f, 0.92f),
  GLASS_DARK("Deep Frosted Glass", "ফ্রস্টেড গ্লাস", 0.72f, 0.82f),
  PURE_BLACK("OLED Deep Black", "ওলেড ব্ল্যাক", 0.94f, 0.98f),
  MATRIX_STEALTH("Matrix Stealth", "ম্যাট্রিক্স স্টেলথ", 0.80f, 0.88f)
}

enum class EdgePanelTheme(
  val label: String,
  val banglaLabel: String,
  val primaryColor: Color,
  val accentColor: Color,
  val glowColor: Color
) {
  CYBER_NEON("Cyber Cyan", "সাইবার নিয়ন", NeonCyan, ElectricBlue, NeonCyan),
  MATRIX_GREEN("Matrix Green", "ম্যাট্রিক্স গ্রিন", MatrixGreen, Color(0xFF00FF88), MatrixGreen),
  ELECTRIC_BLUE("Electric Blue", "ইলেকট্রিক ব্লু", ElectricBlue, Color(0xFF8A2BE2), ElectricBlue),
  CRIMSON_RED("Crimson Protocol", "ক্রিমসন রেড", Color(0xFFFF1744), Color(0xFFFF5252), Color(0xFFFF1744)),
  SOLAR_GOLD("Solar Amber", "সোলার অ্যাম্বার", WarningAmber, Color(0xFFFF9100), WarningAmber)
}

enum class AlphabetRailStyle(val label: String, val banglaLabel: String, val description: String) {
  BOLD_INDUSTRIAL("Bold Industrial", "বোল্ড ইন্ডাস্ট্রিয়াল", "Heavy sci-fi industrial monospace typography with cyber framing"),
  LINE_ICONS("Simplified Line", "সিম্পলিফাইড লাইন", "Minimalist sleek cyber line accents and dot markers"),
  CYBER_GLOW("Neon Cyber Glow", "নিয়ন গ্লো", "Vibrant glowing laser-etched font with enhanced aura"),
  FUTURISTIC_TECH("Futuristic Tech", "ফিউচারিস্টিক টেক", "Angular brackets and segmented glyph cyber styling")
}

enum class EdgeSoundStyle(
  val label: String,
  val banglaLabel: String,
  val description: String
) {
  CYBER_PORTAL("Cyber Portal", "সাইবার পোর্টাল", "Harmonic sci-fi arc sweeps & launch chimes"),
  CRYSTAL_GLASS("Crystal Glass", "ক্রিস্টাল গ্লাস", "Pure bell-like crystalline chime tones"),
  TACTICAL_CLICK("Tactical Click", "ট্যাকটিক্যাল ক্লিক", "Crisp mechanical precision micro-clicks"),
  MATRIX_TERMINAL("Matrix Terminal", "ম্যাট্রিক্স টার্মিনাল", "Retro digital terminal data ticks")
}

data class EdgePanelConfig(
  val enabled: Boolean = true,
  val sensitivity: EdgeSwipeSensitivity = EdgeSwipeSensitivity.MEDIUM,
  val activationArea: EdgeActivationArea = EdgeActivationArea.CENTER_HALF,
  val activationWidthDp: Int = 26,
  val panelSize: EdgePanelSize = EdgePanelSize.NORMAL,
  val arcRadiusDp: Int = 175,
  val visibleIconsCount: Int = 7,
  val iconSizeDp: Int = 48,
  val animationSpeed: EdgeAnimationSpeed = EdgeAnimationSpeed.NORMAL,
  val animationStyle: EdgeAnimationStyle = EdgeAnimationStyle.SPRING_ELASTIC,
  val soundEnabled: Boolean = true,
  val soundVolume: Float = 0.7f,
  val soundStyle: EdgeSoundStyle = EdgeSoundStyle.CYBER_PORTAL,
  val hapticEnabled: Boolean = true,
  val blurStyle: EdgeBlurStyle = EdgeBlurStyle.CYBER_NEON,
  val theme: EdgePanelTheme = EdgePanelTheme.CYBER_NEON,
  val pinnedPackageNames: List<String> = listOf(
    "com.android.chrome",
    "com.google.android.youtube",
    "com.google.android.apps.messaging",
    "com.android.settings",
    "com.android.gm"
  ),
  val showArcRailLines: Boolean = true,
  val showAppNamesOnArc: Boolean = true,
  val alphabetRailStyle: AlphabetRailStyle = AlphabetRailStyle.BOLD_INDUSTRIAL,
  val textSizeSp: Float = 10.5f,
  val launcherLayoutMode: LauncherLayoutMode = LauncherLayoutMode.ORBIT_RING
)

enum class LauncherLayoutMode {
  ORBIT_RING,
  GRID
}
