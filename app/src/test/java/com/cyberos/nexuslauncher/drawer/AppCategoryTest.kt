package com.cyberos.nexuslauncher.drawer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppCategoryTest {

  @Test
  fun `verify standard app categories exist`() {
    val categories = AppCategory.values()
    assertTrue(categories.contains(AppCategory.ALL))
    assertTrue(categories.contains(AppCategory.SYSTEM))
    assertTrue(categories.contains(AppCategory.TOOLS))
    assertTrue(categories.contains(AppCategory.SOCIAL))
    assertTrue(categories.contains(AppCategory.MEDIA))
    assertTrue(categories.contains(AppCategory.GAMES))
    assertTrue(categories.contains(AppCategory.FAVORITES))
  }

  @Test
  fun `verify category title mappings`() {
    assertEquals("ALL APPS", AppCategory.ALL.title)
    assertEquals("FAVORITES", AppCategory.FAVORITES.title)
    assertEquals("COMM / SOCIAL", AppCategory.SOCIAL.title)
  }

  @Test
  fun `verify custom displayName fallback`() {
    val defaultItem = AppItem(
      packageName = "com.android.calculator2",
      activityName = "Calculator",
      label = "Calculator"
    )
    assertEquals("Calculator", defaultItem.displayName)

    val customItem = defaultItem.copy(customLabel = "Matrix Calc")
    assertEquals("Matrix Calc", customItem.displayName)
  }
}
