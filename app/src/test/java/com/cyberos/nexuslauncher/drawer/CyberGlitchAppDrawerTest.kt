package com.cyberos.nexuslauncher.drawer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CyberGlitchAppDrawerTest {

  private val testApps = listOf(
    AppItem(
      packageName = "com.android.chrome",
      activityName = "Main",
      label = "Chrome",
      category = AppCategory.TOOLS,
      isFavorite = true
    ),
    AppItem(
      packageName = "com.google.android.youtube",
      activityName = "Main",
      label = "YouTube",
      category = AppCategory.MEDIA,
      isFavorite = false
    ),
    AppItem(
      packageName = "com.cyberos.terminal",
      activityName = "Main",
      label = "Cyber Terminal",
      category = AppCategory.SYSTEM,
      isFavorite = true
    ),
    AppItem(
      packageName = "com.epicgames.game",
      activityName = "Main",
      label = "Cyberpunk Arena",
      category = AppCategory.GAMES,
      isFavorite = false
    )
  )

  @Test
  fun `verify DrawerStyle contains CYBER_GLITCH`() {
    val styles = DrawerStyle.values()
    assertTrue(styles.contains(DrawerStyle.CYBER_GLITCH))
    assertEquals(DrawerStyle.CYBER_GLITCH, styles.first())
  }

  @Test
  fun `filter apps by search query`() {
    val query = "Cyber"
    val filtered = testApps.filter { app ->
      app.displayName.contains(query, ignoreCase = true) ||
        app.packageName.contains(query, ignoreCase = true)
    }

    assertEquals(2, filtered.size)
    assertTrue(filtered.any { it.label == "Cyber Terminal" })
    assertTrue(filtered.any { it.label == "Cyberpunk Arena" })
  }

  @Test
  fun `filter apps by category favorites`() {
    val category = AppCategory.FAVORITES
    val favorites = testApps.filter { app ->
      when (category) {
        AppCategory.ALL -> true
        AppCategory.FAVORITES -> app.isFavorite
        else -> app.category == category
      }
    }

    assertEquals(2, favorites.size)
    assertTrue(favorites.all { it.isFavorite })
  }

  @Test
  fun `filter apps by category games`() {
    val category = AppCategory.GAMES
    val games = testApps.filter { it.category == category }

    assertEquals(1, games.size)
    assertEquals("Cyberpunk Arena", games.first().label)
  }

  @Test
  fun `verify hex index formatting for monospaced telemetry`() {
    val hex0 = String.format("0x%02X", 0)
    val hex15 = String.format("0x%02X", 15)
    val hex255 = String.format("0x%02X", 255)

    assertEquals("0x00", hex0)
    assertEquals("0x0F", hex15)
    assertEquals("0xFF", hex255)
  }
}
