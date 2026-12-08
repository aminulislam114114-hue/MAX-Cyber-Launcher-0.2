package com.cyberos.nexuslauncher.drawer

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class InstalledAppsRepositoryTest {

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    context.getSharedPreferences("cyberos_installed_apps_prefs", Context.MODE_PRIVATE)
      .edit().clear().commit()
  }

  @Test
  fun `rename toggleFavorite and setCategory persist across reload and fresh repository`() = runTest {
    val repo1 = InstalledAppsRepository(context)
    repo1.loadApps()

    val firstPkg = repo1.appsList.value.first().packageName
    repo1.renameApp(firstPkg, "Cyber Custom App")
    repo1.toggleFavorite(firstPkg)
    repo1.setCategory(firstPkg, AppCategory.GAMES)

    val modified = repo1.appsList.value.first { it.packageName == firstPkg }
    assertEquals("Cyber Custom App", modified.displayName)
    assertTrue(modified.isFavorite)
    assertEquals(AppCategory.GAMES, modified.category)

    // Re-create repository and reload apps to verify persistence
    val repo2 = InstalledAppsRepository(context)
    repo2.loadApps()

    val restored = repo2.appsList.value.first { it.packageName == firstPkg }
    assertEquals("Cyber Custom App", restored.displayName)
    assertTrue(restored.isFavorite)
    assertEquals(AppCategory.GAMES, restored.category)

    // Toggle favorite back off and reset custom label
    repo2.toggleFavorite(firstPkg)
    repo2.renameApp(firstPkg, "")

    val repo3 = InstalledAppsRepository(context)
    repo3.loadApps()
    val reverted = repo3.appsList.value.first { it.packageName == firstPkg }
    assertFalse(reverted.isFavorite)
    assertFalse(reverted.displayName == "Cyber Custom App")
  }
}
