package com.cyberos.nexuslauncher.hud

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.random.Random

data class CyberWeather(
  val temperatureC: Int = 24,
  val condition: String = "IONIC CLEAR",
  val city: String = "NEO TOKYO 2077",
  val humidityPercent: Int = 48,
  val windSpeedKmh: Int = 14,
  val radiationLevel: String = "0.04 uSv/h",
  val atmosphericStatus: String = "OPTIMAL"
)

class WeatherRepository(val context: Context) {

  private val _weatherState = MutableStateFlow(CyberWeather())
  val weatherState: StateFlow<CyberWeather> = _weatherState.asStateFlow()

  private val conditions = listOf(
    "IONIC CLEAR",
    "CYBER HAZE",
    "NEON DRIZZLE",
    "ELECTRO STORM",
    "SYNTH SUNNY",
    "NIGHT SKY"
  )

  fun refreshWeather() {
    val current = _weatherState.value
    val newTemp = (18..32).random()
    val newCond = conditions.random()
    val newHumidity = (35..75).random()
    val newWind = (8..28).random()

    _weatherState.value = current.copy(
      temperatureC = newTemp,
      condition = newCond,
      humidityPercent = newHumidity,
      windSpeedKmh = newWind
    )
  }
}
