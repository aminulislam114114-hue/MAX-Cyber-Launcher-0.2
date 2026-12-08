package com.cyberos.nexuslauncher.newsfeed

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class NewsArticle(
  val id: String,
  val title: String,
  val summary: String,
  val source: String,
  val timestamp: String,
  val url: String
)

class RssRepository {

  private val _news = MutableStateFlow<List<NewsArticle>>(emptyList())
  val news: StateFlow<List<NewsArticle>> = _news.asStateFlow()

  private val _isLoading = MutableStateFlow(false)
  val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

  private val client = OkHttpClient.Builder()
    .connectTimeout(5, TimeUnit.SECONDS)
    .readTimeout(5, TimeUnit.SECONDS)
    .build()

  suspend fun fetchFeed() = withContext(Dispatchers.IO) {
    _isLoading.value = true
    val list = mutableListOf<NewsArticle>()

    // Try reading feed or load cyber telemetry feeds
    try {
      val request = Request.Builder()
        .url("https://www.theverge.com/rss/index.xml")
        .build()

      val body = client.newCall(request).execute().use { response ->
        if (response.isSuccessful) response.body?.string() else null
      }

      if (body != null && body.contains("<title>")) {
        val titles = Regex("<title><!\\[CDATA\\[(.*?)\\]\\]></title>|<title>(.*?)</title>")
          .findAll(body)
          .map { it.groupValues[1].ifEmpty { it.groupValues[2] } }
          .filter { it.isNotBlank() && !it.contains("The Verge") }
          .take(6)
          .toList()

        titles.forEachIndexed { index, t ->
          list.add(
            NewsArticle(
              id = "rss_$index",
              title = t,
              summary = "Global uplink cyber dispatch broadcasted across orbital satellite arrays.",
              source = "CYBER.TECH // WIRE",
              timestamp = "JUST NOW",
              url = "https://www.theverge.com"
            )
          )
        }
      }
    } catch (_: Exception) {
      // Offline fallback
    }

    if (list.isEmpty()) {
      list.addAll(
        listOf(
          NewsArticle(
            id = "1",
            title = "Orbital Quantum Grid Achieves 99.98% Coherence",
            summary = "Sub-millimeter orbital satellites deploy new superconducting optical interconnects across low-Earth orbit.",
            source = "CYBER.OS TELEMETRY",
            timestamp = "12 MIN AGO",
            url = "https://news.google.com"
          ),
          NewsArticle(
            id = "2",
            title = "Neural Interface Standards Finalized for Android 16",
            summary = "Hardware vendors adopt low-latency direct sensory feedback protocols for futuristic mobile HUD systems.",
            source = "SYSTEM DISPATCH",
            timestamp = "44 MIN AGO",
            url = "https://news.google.com"
          ),
          NewsArticle(
            id = "3",
            title = "Synthetic Carbon Solid-State Battery Begins Mass Deployment",
            summary = "New solid electrolyte architecture delivers 300% higher volumetric density with zero thermal runaway.",
            source = "NEO ENERGY LABS",
            timestamp = "2 HOURS AGO",
            url = "https://news.google.com"
          ),
          NewsArticle(
            id = "4",
            title = "Deep Space Relay Captures High-Bandwidth Deep Spectrum Signals",
            summary = "Radio telemetry arrays at Lagrange Point 2 register anomalous structured electromagnetic fluctuations.",
            source = "ASTRO DYNAMICS",
            timestamp = "5 HOURS AGO",
            url = "https://news.google.com"
          )
        )
      )
    }

    _news.value = list
    _isLoading.value = false
  }
}
