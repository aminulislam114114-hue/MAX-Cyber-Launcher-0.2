package com.cyberos.nexuslauncher.faceguard

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.test.core.app.ApplicationProvider
import com.cyberos.nexuslauncher.settings.LauncherSettingsRepository
import com.cyberos.nexuslauncher.settings.LauncherSettingsScreen
import com.cyberos.nexuslauncher.settings.SettingsSectionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs
import kotlin.math.sqrt

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FaceGuardTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var context: Application

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    FaceGuardPrefs.resetCacheForTesting()
    context.getSharedPreferences("face_guard_fallback_prefs", Context.MODE_PRIVATE)
      .edit().clear().commit()
    context.getSharedPreferences("cyberos_nexus_settings", Context.MODE_PRIVATE)
      .edit().clear().commit()
  }

  @Test
  fun `FaceGuardPrefs stores and restores embedding vector interval and trigger debounce`() {
    assertFalse(FaceGuardPrefs.isEnrolled(context))
    assertFalse(FaceGuardPrefs.isEnabled(context))

    val vec = FloatArray(128) { i -> (i - 64) / 100f }
    FaceGuardPrefs.saveOwnerEmbedding(context, vec, FaceEmbeddingUtil.MODE_DESCRIPTOR)
    FaceGuardPrefs.setEnabled(context, true)

    assertTrue(FaceGuardPrefs.isEnrolled(context))
    assertTrue(FaceGuardPrefs.isEnabled(context))
    assertEquals(FaceEmbeddingUtil.MODE_DESCRIPTOR, FaceGuardPrefs.getEmbeddingMode(context))

    val expected = FaceEmbeddingUtil.normalize(vec)
    val loaded = FaceGuardPrefs.loadOwnerEmbedding(context)
    assertNotNull(loaded)
    assertEquals(128, loaded!!.size)
    for (i in expected.indices) {
      assertEquals(expected[i], loaded[i], 1e-4f)
    }

    FaceGuardPrefs.setIntervalMinutes(context, 99L)
    assertEquals(FaceGuardPrefs.MAX_INTERVAL_MINUTES, FaceGuardPrefs.getIntervalMinutes(context))
    FaceGuardPrefs.setIntervalMinutes(context, 1L)
    assertEquals(FaceGuardPrefs.MIN_INTERVAL_MINUTES, FaceGuardPrefs.getIntervalMinutes(context))

    FaceGuardPrefs.setThreshold(context, 0.72f)
    assertEquals(0.72f, FaceGuardPrefs.getThreshold(context), 1e-4f)
    FaceGuardPrefs.setThreshold(context, 5.0f)
    assertEquals(FaceGuardPrefs.MAX_THRESHOLD, FaceGuardPrefs.getThreshold(context), 1e-4f)

    FaceGuardPrefs.setPending(context, true)
    assertTrue(FaceGuardPrefs.isPending(context))
    FaceGuardPrefs.setLastScore(context, 0.87f)
    assertEquals(0.87f, FaceGuardPrefs.getLastScore(context), 1e-4f)

    assertTrue(FaceGuardPrefs.shouldTriggerAndMark(context, nowMs = 10_000L))
    assertFalse(FaceGuardPrefs.shouldTriggerAndMark(context, nowMs = 11_000L))
    assertTrue(FaceGuardPrefs.shouldTriggerAndMark(context, nowMs = 14_000L))

    FaceGuardPrefs.clearEnrollment(context)
    assertFalse(FaceGuardPrefs.isEnrolled(context))
    assertFalse(FaceGuardPrefs.isEnabled(context))
    assertFalse(FaceGuardPrefs.isPending(context))
    assertNull(FaceGuardPrefs.loadOwnerEmbedding(context))
  }

  @Test
  fun `FaceEmbeddingUtil loads safely without tflite asset and distinguishes face patterns`() {
    val util = FaceEmbeddingUtil(context)
    try {
      assertFalse(util.isTfliteActive)
      assertEquals(FaceEmbeddingUtil.MODE_DESCRIPTOR, util.engineMode)

      val faceA1 = drawSyntheticFace(
        skinColor = Color.rgb(220, 175, 145),
        leftEyeX = 36f,
        rightEyeX = 76f,
        mouthY = 86f,
        asymmetricMole = true
      )
      val faceA2 = drawSyntheticFace(
        skinColor = Color.rgb(212, 168, 138),
        leftEyeX = 37f,
        rightEyeX = 75f,
        mouthY = 85f,
        asymmetricMole = true
      )
      val faceB = drawDistinctPatternFace()

      val embA1 = util.getEmbedding(faceA1)
      val embA2 = util.getEmbedding(faceA2)
      val embB = util.getEmbedding(faceB)

      assertEquals(128, embA1.size)
      val norm = sqrt(embA1.sumOf { (it * it).toDouble() }).toFloat()
      assertTrue(abs(norm - 1f) < 1e-3f)

      val sameScore = util.similarityScore(embA1, embA2)
      val diffScore = util.similarityScore(embA1, embB)

      assertTrue("Expected same-face similarity >= threshold, was $sameScore", util.isMatch(embA1, embA2))
      assertFalse("Expected distinct-face similarity < threshold, was $diffScore", util.isMatch(embA1, embB))
      assertTrue(sameScore > diffScore)
    } finally {
      util.close()
    }
  }

  @Test
  fun `SilentFaceCapture safeCropFace clamps out-of-bounds boxes without crashing`() {
    val bmp = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)
    val cropped = SilentFaceCapture.cropFaceSafely(bmp, Rect(-20, -10, 140, 130))
    assertNotNull(cropped)
    assertEquals(100, cropped!!.width)
    assertEquals(100, cropped.height)

    val zeroBox = SilentFaceCapture.cropFaceSafely(bmp, Rect(99, 99, 100, 100))
    assertNull(zeroBox)

    val lifecycleOwner = object : LifecycleOwner {
      private val reg = LifecycleRegistry(this).apply { currentState = Lifecycle.State.CREATED }
      override val lifecycle: Lifecycle get() = reg
    }
    val capture = SilentFaceCapture(context, lifecycleOwner)
    capture.release()
  }

  @Test
  fun `averageAndNormalize averages 3 pose embeddings into unit vector`() {
    val v1 = FloatArray(128) { 1f }
    val v2 = FloatArray(128) { 2f }
    val v3 = FloatArray(128) { 3f }
    val avg = EnrollmentActivity.averageAndNormalize(listOf(v1, v2, v3))
    assertEquals(128, avg.size)
    val norm = sqrt(avg.sumOf { (it * it).toDouble() }).toFloat()
    assertEquals(1f, norm, 1e-3f)
  }

  @Test
  fun `FaceGuardSettingsScreen displays unenrolled state then enrolled controls and clears cleanly`() {
    composeTestRule.setContent {
      FaceGuardSettingsScreen()
    }

    composeTestRule.onNodeWithTag("face_guard_settings_root").assertIsDisplayed()
    composeTestRule.onNodeWithText("No owner face enrolled yet.").assertIsDisplayed()
    composeTestRule.onNodeWithTag("face_guard_enroll_now_button").performScrollTo().assertIsDisplayed()

    // Enroll a face & verify UI updates reactively
    FaceGuardPrefs.saveOwnerEmbedding(context, FloatArray(128) { 0.1f })
    FaceGuardPrefs.setEnabled(context, true)
    FaceGuardPrefs.setThreshold(context, 0.78f)
    FaceGuardPrefs.setPending(context, true)
    FaceGuardPrefs.setLastCheck(context, FaceGuardPrefs.RESULT_MATCH, 0.91f)
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Owner verified").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithText("0.91").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithText("Pending — runs on Home resume").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("face_guard_threshold_label").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("face_guard_safe_test_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("face_guard_interval_label").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("face_guard_reenroll_row").performScrollTo().assertIsDisplayed()

    composeTestRule.onNodeWithTag("face_guard_clear_row").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    assertFalse(FaceGuardPrefs.isEnrolled(context))
    assertFalse(FaceGuardPrefs.isEnabled(context))
    composeTestRule.onNodeWithText("No owner face enrolled yet.").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `FaceGuardWatcher registers and unregisters runtime unlock receiver safely`() {
    FaceGuardWatcher.unregister(context)
    assertFalse(FaceGuardWatcher.isRegistered)
    FaceGuardWatcher.register(context)
    assertTrue(FaceGuardWatcher.isRegistered)
    FaceGuardWatcher.unregister(context)
    assertFalse(FaceGuardWatcher.isRegistered)
  }

  @Test
  fun `EnrollmentFlow walks explanation permission capture and device admin steps`() {
    var requestedAdmin = false
    var finishedActivated = false

    composeTestRule.setContent {
      EnrollmentFlow(
        cameraGranted = true,
        notificationGranted = true,
        deviceAdminActive = false,
        onRequestCamera = {},
        onAttachPreview = null,
        onCapturePoses = { onComplete -> onComplete(true) },
        onRequestDeviceAdmin = { requestedAdmin = true },
        onFinish = { activate -> finishedActivated = activate }
      )
    }

    composeTestRule.onNodeWithTag("enrollment_next_to_permissions").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("enrollment_start_capture_button").performScrollTo().assertIsEnabled().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Face Enrolled Successfully").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("enrollment_device_admin_button").performScrollTo().performClick()
    assertTrue(requestedAdmin)

    composeTestRule.onNodeWithTag("enrollment_finish_enable_button").performScrollTo().performClick()
    assertTrue(finishedActivated)
  }

  @Test
  fun `EnrollmentFlow blocks capture button when camera permission is denied`() {
    composeTestRule.setContent {
      EnrollmentFlow(
        cameraGranted = false,
        notificationGranted = false,
        onRequestCamera = {},
        onCapturePoses = { it(false) },
        onFinish = {}
      )
    }

    composeTestRule.onNodeWithTag("enrollment_next_to_permissions").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("enrollment_start_capture_button").performScrollTo().assertIsNotEnabled()
  }

  @Test
  fun `LauncherSettingsScreen lists Face Guard under Security and opens initialSection directly`() {
    val settingsRepo = LauncherSettingsRepository(context)
    composeTestRule.setContent {
      LauncherSettingsScreen(
        settingsRepo = settingsRepo,
        onClose = {},
        initialSection = SettingsSectionType.FACE_GUARD
      )
    }

    composeTestRule.onNodeWithTag("face_guard_settings_root").assertIsDisplayed()
    composeTestRule.onNodeWithTag("face_guard_master_switch").assertIsDisplayed()
  }

  private fun drawSyntheticFace(
    skinColor: Int,
    leftEyeX: Float,
    rightEyeX: Float,
    mouthY: Float,
    asymmetricMole: Boolean
  ): Bitmap {
    val bmp = Bitmap.createBitmap(112, 112, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(Color.rgb(30, 40, 50))
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.color = skinColor
    canvas.drawOval(18f, 12f, 94f, 102f, p)
    p.color = Color.rgb(25, 20, 20)
    canvas.drawCircle(leftEyeX, 46f, 7f, p)
    canvas.drawCircle(rightEyeX, 46f, 7f, p)
    p.color = Color.rgb(160, 80, 80)
    canvas.drawRect(40f, mouthY, 72f, mouthY + 8f, p)
    if (asymmetricMole) {
      p.color = Color.rgb(80, 45, 35)
      canvas.drawCircle(80f, 68f, 4f, p)
    }
    return bmp
  }

  private fun drawDistinctPatternFace(): Bitmap {
    val bmp = Bitmap.createBitmap(112, 112, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(Color.rgb(240, 240, 250))
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.color = Color.rgb(20, 90, 190)
    canvas.drawRect(0f, 0f, 56f, 112f, p)
    p.color = Color.rgb(10, 170, 90)
    canvas.drawRect(10f, 70f, 105f, 105f, p)
    return bmp
  }
}
