package com.cyberos.nexuslauncher.voice

sealed class VoiceCommand {
  data class OpenApp(val appName: String) : VoiceCommand()
  data class CallTarget(val target: String) : VoiceCommand()
  data class SearchWeb(val query: String) : VoiceCommand()
  object BoostRam : VoiceCommand()
  object CheckWeather : VoiceCommand()
  object CheckBattery : VoiceCommand()
  object CheckTime : VoiceCommand()
  object LockDevice : VoiceCommand()
  object SetAlarm : VoiceCommand()
  object OpenCamera : VoiceCommand()
  data class ToggleFlashlight(val enable: Boolean? = null) : VoiceCommand()
  object OpenWifiSettings : VoiceCommand()
  object OpenBluetoothSettings : VoiceCommand()
  object OpenDisplaySettings : VoiceCommand()
  object OpenSoundSettings : VoiceCommand()
  object OpenSettings : VoiceCommand()
  object OpenMessages : VoiceCommand()
  data class SendSms(val target: String) : VoiceCommand()
  data class Unknown(val rawText: String) : VoiceCommand()

  companion object {
    fun parse(text: String): VoiceCommand {
      val clean = text.trim().lowercase()
      return when {
        // App launch (English and Bengali support)
        clean.startsWith("open ") || clean.startsWith("launch ") || clean.startsWith("start ") ||
          clean.contains("খুলো") || clean.contains("ওপেন") || clean.contains("চালু করো") -> {
          var app = clean
          if (clean.startsWith("open ")) app = clean.substringAfter("open ").trim()
          else if (clean.startsWith("launch ")) app = clean.substringAfter("launch ").trim()
          else if (clean.startsWith("start ")) app = clean.substringAfter("start ").trim()
          else {
            app = clean.replace("খুলো", "")
              .replace("ওপেন করো", "")
              .replace("ওপেন", "")
              .replace("চালু করো", "")
              .trim()
          }
          if (app.isNotBlank()) OpenApp(app) else OpenSettings
        }

        // Call (English and Bengali)
        clean.startsWith("call ") || clean.startsWith("dial ") ||
          clean.contains("কল করো") || clean.contains("ফোন দাও") || clean.contains("ফোন করো") -> {
          var target = clean
          if (clean.startsWith("call ")) target = clean.substringAfter("call ").trim()
          else if (clean.startsWith("dial ")) target = clean.substringAfter("dial ").trim()
          else {
            target = clean.replace("কল করো", "")
              .replace("ফোন দাও", "")
              .replace("ফোন করো", "")
              .replace("কে", "")
              .trim()
          }
          CallTarget(target)
        }

        // Flashlight / Torch
        clean.contains("flashlight") || clean.contains("torch") || clean.contains("ফ্ল্যাশ") || clean.contains("টর্চ") -> {
          val enable = when {
            clean.contains("off") || clean.contains("বন্ধ") -> false
            clean.contains("on") || clean.contains("জ্বালো") || clean.contains("চালু") -> true
            else -> null
          }
          ToggleFlashlight(enable)
        }

        // Camera
        clean.contains("camera") || clean.contains("photo") || clean.contains("picture") ||
          clean.contains("ক্যামেরা") || clean.contains("ছবি") -> {
          OpenCamera
        }

        // Alarm / Clock
        clean.contains("alarm") || clean.contains("এলার্ম") || clean.contains("অ্যালার্ম") -> {
          SetAlarm
        }

        // RAM / Boost
        clean.contains("boost") || clean.contains("purge") || clean.contains("clear ram") ||
          clean.contains("clean memory") || clean.contains("র‍্যাম") || clean.contains("বুস্ট") -> {
          BoostRam
        }

        // Weather
        clean.contains("weather") || clean.contains("temperature") || clean.contains("forecast") ||
          clean.contains("আবহাওয়া") || clean.contains("তাপমাত্রা") || clean.contains("গরম") || clean.contains("বৃষ্টি") -> {
          CheckWeather
        }

        // Battery
        clean.contains("battery") || clean.contains("power") || clean.contains("charge") ||
          clean.contains("ব্যাটারি") || clean.contains("চার্জ") -> {
          CheckBattery
        }

        // Time / Date
        clean.contains("time") || clean.contains("clock") || clean.contains("date") ||
          clean.contains("সময়") || clean.contains("কয়টা বাজে") || clean.contains("তারিখ") -> {
          CheckTime
        }

        // Lock
        clean.contains("lock") || clean.contains("লক") -> {
          LockDevice
        }

        // WiFi
        clean.contains("wifi") || clean.contains("wi-fi") || clean.contains("ওয়াইফাই") -> {
          OpenWifiSettings
        }

        // Bluetooth
        clean.contains("bluetooth") || clean.contains("ব্লুটুথ") -> {
          OpenBluetoothSettings
        }

        // Sound / Volume
        clean.contains("sound") || clean.contains("volume") || clean.contains("audio") ||
          clean.contains("শব্দ") || clean.contains("সাউন্ড") || clean.contains("ভলিউম") -> {
          OpenSoundSettings
        }

        // Display / Brightness
        clean.contains("display") || clean.contains("screen") || clean.contains("brightness") ||
          clean.contains("ডিসপ্লে") || clean.contains("উজ্জ্বলতা") || clean.contains("স্ক্রিন") -> {
          OpenDisplaySettings
        }

        // Settings
        clean.contains("setting") || clean.contains("সেটিংস") -> {
          OpenSettings
        }

        // Messages
        clean.contains("message") || clean.contains("sms") || clean.contains("মেসেজ") -> {
          OpenMessages
        }

        // Web Search
        clean.startsWith("search ") || clean.startsWith("google ") || clean.startsWith("find ") ||
          clean.contains("সার্চ") || clean.contains("খুঁজো") -> {
          val q = clean.replace("search", "")
            .replace("google", "")
            .replace("find", "")
            .replace("সার্চ করো", "")
            .replace("সার্চ", "")
            .replace("খুঁজো", "")
            .trim()
          SearchWeb(if (q.isNotBlank()) q else "cyber intelligence")
        }

        else -> Unknown(text)
      }
    }
  }
}
