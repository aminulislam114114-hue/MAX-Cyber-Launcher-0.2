package com.cyberos.nexuslauncher.ai

import java.util.Locale

object AICommandHandler {

  /**
   * Evaluates the user query to detect if it's a direct system/launcher instruction.
   * Supports natural phrases in Bengali and English.
   */
  fun evaluateCommand(prompt: String, deviceContext: AIDeviceContext?): LauncherActionCommand? {
    val clean = prompt.trim().lowercase(Locale.ROOT)

    // 1. Game Booster
    if (clean.contains("game booster") ||
      clean.contains("গেম বুস্টার") ||
      clean.contains("gaming mode") ||
      clean.contains("গেম মোড") ||
      clean.contains("open game") ||
      clean.contains("গেম খোলো")
    ) {
      if (!clean.contains("performance কেমন") && !clean.contains("কেমন চলছে")) {
        return LauncherActionCommand(
          actionType = LauncherActionType.OPEN_GAME_BOOSTER,
          feedbackMessage = "🎮 গেম বুস্টার খোলা হচ্ছে... (Opening Game Booster)"
        )
      }
    }

    // 2. RAM Booster & Optimization
    if (clean.contains("ram boost") ||
      clean.contains("boost ram") ||
      clean.contains("র‍্যাম বুস্ট") ||
      clean.contains("র‍্যাম খালি") ||
      clean.contains("clean ram") ||
      clean.contains("memory clean") ||
      clean.contains("মেমোরি পরিষ্কার")
    ) {
      return LauncherActionCommand(
        actionType = LauncherActionType.BOOST_RAM,
        feedbackMessage = "⚡ র‍্যাম মেমোরি অপ্টিমাইজ করা হচ্ছে... (Optimizing RAM)"
      )
    }

    if (clean.contains("ram booster খোলো") ||
      clean.contains("open ram") ||
      clean.contains("র‍্যাম বুস্টার খোলো")
    ) {
      return LauncherActionCommand(
        actionType = LauncherActionType.OPEN_RAM_BOOSTER,
        feedbackMessage = "🚀 র‍্যাম বুস্টার ড্যাশবোর্ড খোলা হচ্ছে... (Opening RAM Booster)"
      )
    }

    // 3. Assistive Touch
    if (clean.contains("assistive touch") ||
      clean.contains("অ্যাসিস্টিভ টাচ") ||
      clean.contains("floating button") ||
      clean.contains("কন্ট্রোল প্যানেল")
    ) {
      return LauncherActionCommand(
        actionType = LauncherActionType.OPEN_ASSISTIVE_TOUCH,
        feedbackMessage = "🖐️ অ্যাসিস্টিভ টাচ কন্ট্রোল প্যানেল দেখানো হচ্ছে..."
      )
    }

    // 4. Brightness
    if (clean.contains("brightness") ||
      clean.contains("উজ্জ্বলতা") ||
      clean.contains("আলো বাড়াও") ||
      clean.contains("আলো কমাও")
    ) {
      return LauncherActionCommand(
        actionType = LauncherActionType.OPEN_BRIGHTNESS,
        feedbackMessage = "🔆 ব্রাইটনেস ও ডিসপ্লে সেটিংস খোলা হচ্ছে..."
      )
    }

    // 5. Flashlight / Torch
    if (clean.contains("flashlight") ||
      clean.contains("torch") ||
      clean.contains("টর্চ") ||
      clean.contains("ফ্ল্যাশলাইট")
    ) {
      return LauncherActionCommand(
        actionType = LauncherActionType.TOGGLE_FLASHLIGHT,
        feedbackMessage = "🔦 ফ্ল্যাশলাইট টগল করা হচ্ছে... (Toggling Flashlight)"
      )
    }

    // 6. Lock Screen / Screen Off
    if (clean.contains("lock screen") ||
      clean.contains("screen off") ||
      clean.contains("ফোন লক") ||
      clean.contains("স্ক্রিন লক") ||
      clean.contains("স্ক্রিন অফ")
    ) {
      return LauncherActionCommand(
        actionType = LauncherActionType.LOCK_SCREEN,
        feedbackMessage = "🔒 স্ক্রিন লক করা হচ্ছে... (Locking Screen)"
      )
    }

    // 7. App Drawer
    if (clean.contains("app drawer") ||
      clean.contains("apps drawer") ||
      clean.contains("সব অ্যাপস") ||
      clean.contains("অ্যাপ ড্রয়ার") ||
      clean.contains("open apps")
    ) {
      return LauncherActionCommand(
        actionType = LauncherActionType.OPEN_APP_DRAWER,
        feedbackMessage = "📱 অ্যাপ ড্রয়ার খোলা হচ্ছে... (Opening App Drawer)"
      )
    }

    // 8. Settings
    if (clean.contains("open settings") ||
      clean.contains("launcher settings") ||
      clean.contains("সেটিংস খোলো")
    ) {
      return LauncherActionCommand(
        actionType = LauncherActionType.OPEN_SETTINGS,
        feedbackMessage = "⚙️ সেটিংস মেনু খোলা হচ্ছে... (Opening Settings)"
      )
    }

    // 9. Notifications
    if (clean.contains("notification") ||
      clean.contains("নোটিফিকেশন")
    ) {
      return LauncherActionCommand(
        actionType = LauncherActionType.OPEN_NOTIFICATIONS,
        feedbackMessage = "🔔 নোটিফিকেশন প্যানেল খোলা হচ্ছে..."
      )
    }

    // 10. Quick Settings
    if (clean.contains("quick settings") ||
      clean.contains("কুইক সেটিংস")
    ) {
      return LauncherActionCommand(
        actionType = LauncherActionType.OPEN_QUICK_SETTINGS,
        feedbackMessage = "🛠️ কুইক সেটিংস প্যানেল খোলা হচ্ছে..."
      )
    }

    // 11. Gaming Performance Analysis query
    if (clean.contains("gaming performance") ||
      clean.contains("performance কেমন") ||
      clean.contains("গেম কেমন চলবে") ||
      clean.contains("ফোন কেমন চলছে") ||
      clean.contains("ব্যাটারি হেলথ") ||
      clean.contains("device performance")
    ) {
      return LauncherActionCommand(
        actionType = LauncherActionType.ANALYZE_DEVICE_PERFORMANCE,
        feedbackMessage = generatePerformanceSummary(deviceContext)
      )
    }

    return null
  }

  fun generatePerformanceSummary(ctx: AIDeviceContext?): String {
    if (ctx == null) {
      return "📱 আপনার ডিভাইসের বর্তমান অবস্থা সন্তোষজনক। ব্যাকগ্রাউন্ডে অতিরিক্ত অ্যাপ থাকলে RAM Boost চালিয়ে নিতে পারেন।"
    }

    val ramRating = when {
      ctx.ramPercentage < 65 -> "চমৎকার (খালি আছে ${ctx.ramAvailMb} MB)"
      ctx.ramPercentage < 82 -> "স্বাভাবিক (${ctx.ramPercentage}% ব্যবহৃত)"
      else -> "উচ্চ চাপ (${ctx.ramPercentage}% ব্যবহৃত, বুস্ট করা দরকার)"
    }

    val tempRating = when {
      ctx.batteryTempCelsius < 36f -> "${ctx.batteryTempCelsius}°C (শীতল ও আদর্শ)"
      ctx.batteryTempCelsius < 41f -> "${ctx.batteryTempCelsius}°C (স্বাভাবিক গেমিং তাপমাত্রা)"
      else -> "${ctx.batteryTempCelsius}°C (গরম, কিছুক্ষণ বিশ্রাম দেওয়া ভালো)"
    }

    val batteryText = "${ctx.batteryPercent}% (${if (ctx.isCharging) "চার্জ হচ্ছে ⚡" else "ডিসচার্জ"})"

    return buildString {
      append("📊 আপনার ডিভাইসের গেমিং পারফরম্যান্স বিশ্লেষণ:\n\n")
      append("• র‍্যাম মেমোরি: $ramRating\n")
      append("• প্রসেসর কোর: ${ctx.cpuCores} Cores (${ctx.deviceModel})\n")
      append("• ব্যাটারি লেভেল: $batteryText\n")
      append("• ডিভাইস তাপমাত্রা: $tempRating\n")
      append("• ইন্টারনেট নেটওয়ার্ক: ${ctx.networkType}\n\n")
      if (ctx.ramPercentage > 80 || ctx.batteryTempCelsius > 40f) {
        append("💡 পরামর্শ: ভালো এফপিএস ও মসৃণ গেমিংয়ের জন্য Game Booster এবং 1-Tap RAM Boost ব্যবহার করুন!")
      } else {
        append("🎮 সিদ্ধান্ত: আপনার ফোন এখন হাই-গ্রাফিক্স গেম খেলার জন্য সম্পূর্ণ পারফেক্ট অবস্থায় আছে!")
      }
    }
  }
}
