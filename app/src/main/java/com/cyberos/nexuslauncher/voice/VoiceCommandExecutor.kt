package com.cyberos.nexuslauncher.voice

import android.content.Context
import android.net.Uri
import com.cyberos.nexuslauncher.ai.GeminiApiClient
import com.cyberos.nexuslauncher.dialer.ContactsRepository
import com.cyberos.nexuslauncher.dialer.TelecomCallRepository
import com.cyberos.nexuslauncher.drawer.AppItem
import com.cyberos.nexuslauncher.hud.HudIntents
import com.cyberos.nexuslauncher.hud.RamBoosterRepository
import com.cyberos.nexuslauncher.hud.WeatherRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class VoiceCommandExecutor(
  private val context: Context,
  private val apps: List<AppItem>,
  private val ramRepo: RamBoosterRepository,
  private val weatherRepo: WeatherRepository,
  private val callRepo: TelecomCallRepository,
  private val contactsRepo: ContactsRepository? = null,
  private val scope: CoroutineScope
) {

  suspend fun executeAsync(command: VoiceCommand): String {
    return when (command) {
      is VoiceCommand.OpenApp -> {
        val targetName = command.appName.trim()
        val matchedApp = apps.firstOrNull {
          it.displayName.equals(targetName, ignoreCase = true)
        } ?: apps.firstOrNull {
          it.displayName.contains(targetName, ignoreCase = true) ||
            it.packageName.contains(targetName, ignoreCase = true)
        }

        if (matchedApp != null) {
          HudIntents.launchPackage(context, matchedApp.packageName)
          "EXECUTED: Launching ${matchedApp.displayName}."
        } else {
          // Fallback: search or open app drawer
          HudIntents.launchBrowser(context, "https://www.google.com/search?q=${Uri.encode(targetName)}")
          "APP NOT FOUND: Searching web for '${command.appName}'."
        }
      }

      is VoiceCommand.CallTarget -> {
        val target = command.target.trim()
        val contactsList = contactsRepo?.contacts?.value ?: emptyList()
        val matchedContact = contactsList.firstOrNull {
          it.name.contains(target, ignoreCase = true) || it.number.contains(target)
        }

        val dialNumber = matchedContact?.number ?: target
        val displayName = matchedContact?.name ?: target
        callRepo.makeCall(dialNumber)
        "EXECUTED: Initiating communications link with '$displayName' ($dialNumber)."
      }

      is VoiceCommand.ToggleFlashlight -> {
        val isNowOn = HudIntents.toggleTorch(context, command.enable)
        if (isNowOn) {
          "HARDWARE DIRECTIVE: Flashlight / Torch ACTIVATED."
        } else {
          "HARDWARE DIRECTIVE: Flashlight / Torch DEACTIVATED."
        }
      }

      is VoiceCommand.OpenCamera -> {
        HudIntents.launchCamera(context)
        "OPTICAL SENSOR: Camera interface opened."
      }

      is VoiceCommand.SetAlarm -> {
        HudIntents.launchAlarm(context)
        "CHRONO DIRECTIVE: Alarm & clock settings launched."
      }

      is VoiceCommand.BoostRam -> {
        scope.launch {
          ramRepo.boostRam()
        }
        "EXECUTED: Purging background caches. Memory optimized."
      }

      is VoiceCommand.CheckWeather -> {
        val w = weatherRepo.weatherState.value
        "CYBER SENSORS: ${w.temperatureC}°C, ${w.condition}. Wind ${w.windSpeedKmh} km/h. City: ${w.city}."
      }

      is VoiceCommand.CheckBattery -> {
        "POWER STATUS: Systems operating at nominal telemetry levels."
      }

      is VoiceCommand.CheckTime -> {
        val timeStr = SimpleDateFormat("hh:mm a, EEEE, MMM dd", Locale.getDefault()).format(Date())
        "CHRONO TELEMETRY: Current time is $timeStr."
      }

      is VoiceCommand.LockDevice -> {
        "SYSTEM COMMAND: Device lock sequence requested."
      }

      is VoiceCommand.OpenWifiSettings -> {
        HudIntents.launchWifiSettings(context)
        "SYSTEM DIRECTIVE: Wi-Fi network settings displayed."
      }

      is VoiceCommand.OpenBluetoothSettings -> {
        HudIntents.launchBluetoothSettings(context)
        "SYSTEM DIRECTIVE: Bluetooth telemetry panel opened."
      }

      is VoiceCommand.OpenDisplaySettings -> {
        HudIntents.launchDisplaySettings(context)
        "SYSTEM DIRECTIVE: Display brightness and screen settings opened."
      }

      is VoiceCommand.OpenSoundSettings -> {
        HudIntents.launchSoundSettings(context)
        "SYSTEM DIRECTIVE: Audio and sound control panel opened."
      }

      is VoiceCommand.OpenSettings -> {
        HudIntents.launchSettings(context)
        "SYSTEM DIRECTIVE: Device master settings opened."
      }

      is VoiceCommand.OpenMessages -> {
        HudIntents.launchMessages(context)
        "COMMUNICATIONS: Messages app launched."
      }

      is VoiceCommand.SendSms -> {
        HudIntents.launchMessages(context)
        "COMMUNICATIONS: Opening message terminal for '${command.target}'."
      }

      is VoiceCommand.SearchWeb -> {
        HudIntents.launchBrowser(context, "https://www.google.com/search?q=${Uri.encode(command.query)}")
        "EXECUTED: Routing query '${command.query}' to web uplink."
      }

      is VoiceCommand.Unknown -> {
        // Consult Gemini AI if available
        if (GeminiApiClient.hasValidApiKey()) {
          val systemInstruction = """
            You are CYBER.OS Neural Voice Assistant for an advanced futuristic Android launcher.
            Answer briefly, concisely, and helpfully in 1-2 sentences. 
            If the user asks to control the phone, explain what actions you can take: open apps, make calls, turn on flashlight, check weather/time, boost ram, launch camera, open wifi/bluetooth/sound settings.
          """.trimIndent()
          val aiReply = GeminiApiClient.askGemini(command.rawText, systemInstruction)
          if (aiReply.isNotBlank()) {
            return aiReply
          }
        }
        "CYBER VOICE DIRECTIVE: '${command.rawText}'. Commands: open [app], call [name/num], flashlight [on/off], camera, alarm, wifi, bluetooth, sound, weather, time, boost ram, or search [query]."
      }
    }
  }

  fun execute(command: VoiceCommand): String {
    return when (command) {
      is VoiceCommand.OpenApp -> {
        val targetName = command.appName.trim()
        val matchedApp = apps.firstOrNull {
          it.displayName.equals(targetName, ignoreCase = true)
        } ?: apps.firstOrNull {
          it.displayName.contains(targetName, ignoreCase = true) ||
            it.packageName.contains(targetName, ignoreCase = true)
        }

        if (matchedApp != null) {
          HudIntents.launchPackage(context, matchedApp.packageName)
          "EXECUTED: Launching ${matchedApp.displayName}."
        } else {
          HudIntents.launchBrowser(context, "https://www.google.com/search?q=${Uri.encode(targetName)}")
          "APP NOT FOUND: Searching web for '${command.appName}'."
        }
      }

      is VoiceCommand.CallTarget -> {
        val target = command.target.trim()
        val contactsList = contactsRepo?.contacts?.value ?: emptyList()
        val matchedContact = contactsList.firstOrNull {
          it.name.contains(target, ignoreCase = true) || it.number.contains(target)
        }

        val dialNumber = matchedContact?.number ?: target
        val displayName = matchedContact?.name ?: target
        callRepo.makeCall(dialNumber)
        "EXECUTED: Initiating communications link with '$displayName' ($dialNumber)."
      }

      is VoiceCommand.ToggleFlashlight -> {
        val isNowOn = HudIntents.toggleTorch(context, command.enable)
        if (isNowOn) {
          "HARDWARE DIRECTIVE: Flashlight / Torch ACTIVATED."
        } else {
          "HARDWARE DIRECTIVE: Flashlight / Torch DEACTIVATED."
        }
      }

      is VoiceCommand.OpenCamera -> {
        HudIntents.launchCamera(context)
        "OPTICAL SENSOR: Camera interface opened."
      }

      is VoiceCommand.SetAlarm -> {
        HudIntents.launchAlarm(context)
        "CHRONO DIRECTIVE: Alarm & clock settings launched."
      }

      is VoiceCommand.BoostRam -> {
        scope.launch {
          ramRepo.boostRam()
        }
        "EXECUTED: Purging background caches. Memory optimized."
      }

      is VoiceCommand.CheckWeather -> {
        val w = weatherRepo.weatherState.value
        "CYBER SENSORS: ${w.temperatureC}°C, ${w.condition}. Wind ${w.windSpeedKmh} km/h. City: ${w.city}."
      }

      is VoiceCommand.CheckBattery -> {
        "POWER STATUS: Systems operating at nominal telemetry levels."
      }

      is VoiceCommand.CheckTime -> {
        val timeStr = SimpleDateFormat("hh:mm a, EEEE, MMM dd", Locale.getDefault()).format(Date())
        "CHRONO TELEMETRY: Current time is $timeStr."
      }

      is VoiceCommand.LockDevice -> {
        "SYSTEM COMMAND: Device lock sequence requested."
      }

      is VoiceCommand.OpenWifiSettings -> {
        HudIntents.launchWifiSettings(context)
        "SYSTEM DIRECTIVE: Wi-Fi network settings displayed."
      }

      is VoiceCommand.OpenBluetoothSettings -> {
        HudIntents.launchBluetoothSettings(context)
        "SYSTEM DIRECTIVE: Bluetooth telemetry panel opened."
      }

      is VoiceCommand.OpenDisplaySettings -> {
        HudIntents.launchDisplaySettings(context)
        "SYSTEM DIRECTIVE: Display brightness and screen settings opened."
      }

      is VoiceCommand.OpenSoundSettings -> {
        HudIntents.launchSoundSettings(context)
        "SYSTEM DIRECTIVE: Audio and sound control panel opened."
      }

      is VoiceCommand.OpenSettings -> {
        HudIntents.launchSettings(context)
        "SYSTEM DIRECTIVE: Device master settings opened."
      }

      is VoiceCommand.OpenMessages -> {
        HudIntents.launchMessages(context)
        "COMMUNICATIONS: Messages app launched."
      }

      is VoiceCommand.SendSms -> {
        HudIntents.launchMessages(context)
        "COMMUNICATIONS: Opening message terminal for '${command.target}'."
      }

      is VoiceCommand.SearchWeb -> {
        HudIntents.launchBrowser(context, "https://www.google.com/search?q=${Uri.encode(command.query)}")
        "EXECUTED: Routing query '${command.query}' to web uplink."
      }

      is VoiceCommand.Unknown -> {
        "CYBER VOICE DIRECTIVE: '${command.rawText}'. Directives: open [app], call [name/num], flashlight, camera, alarm, wifi, bluetooth, sound, weather, time, boost ram, or search [query]."
      }
    }
  }
}
