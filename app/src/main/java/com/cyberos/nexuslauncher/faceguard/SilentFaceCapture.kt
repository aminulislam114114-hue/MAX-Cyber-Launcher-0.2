package com.cyberos.nexuslauncher.faceguard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Rect
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

/**
 * Captures a front-camera frame via CameraX, applies rotation normalization,
 * detects the primary face via ML Kit Face Detection, and safely crops the face region.
 */
class SilentFaceCapture(
  private val context: Context,
  private val lifecycleOwner: LifecycleOwner
) {

  private val cameraExecutor: ExecutorService = Executors.newSingleThreadExecutor()

  /** `true` when front camera could not open/capture (distinct from zero faces detected). */
  @Volatile
  var cameraFailed: Boolean = false
    private set

  private val faceDetector by lazy {
    FaceDetection.getClient(
      FaceDetectorOptions.Builder()
        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
        .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
        .setMinFaceSize(0.15f)
        .build()
    )
  }
  private var detectorInitialized = false

  private var boundImageCapture: ImageCapture? = null
  private var boundCameraProvider: ProcessCameraProvider? = null

  /** Binds a live PreviewView + ImageCapture for interactive face enrollment. */
  fun bindEnrollmentPreview(
    previewView: PreviewView,
    onCameraReady: (Boolean) -> Unit
  ) {
    val providerFuture = ProcessCameraProvider.getInstance(context)
    providerFuture.addListener({
      try {
        val cameraProvider = providerFuture.get()
        if (!cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
          onCameraReady(false)
          return@addListener
        }
        val preview = Preview.Builder().build().also {
          it.surfaceProvider = previewView.surfaceProvider
        }
        val imageCapture = ImageCapture.Builder()
          .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
          .build()

        cameraProvider.unbindAll()
        cameraProvider.bindToLifecycle(
          lifecycleOwner,
          CameraSelector.DEFAULT_FRONT_CAMERA,
          preview,
          imageCapture
        )
        boundCameraProvider = cameraProvider
        boundImageCapture = imageCapture
        onCameraReady(true)
      } catch (_: Exception) {
        onCameraReady(false)
      }
    }, ContextCompat.getMainExecutor(context))
  }

  /** Captures from an already-bound Preview+ImageCapture session and returns the cropped face. */
  suspend fun captureFromBoundPreview(): Bitmap? {
    cameraFailed = false
    val imageCapture = boundImageCapture ?: return captureAndDetectFace()
    val fullFrame = takePictureWith(imageCapture, unbindAfter = false) ?: run {
      cameraFailed = true
      return null
    }
    return detectAndCropFace(fullFrame)
  }

  /** Headless capture for background verification: binds front camera briefly, captures, unbinds. */
  suspend fun captureAndDetectFace(): Bitmap? {
    cameraFailed = false
    val fullFrame = captureSingleFrameHeadless() ?: run {
      cameraFailed = true
      return null
    }
    return detectAndCropFace(fullFrame)
  }

  private suspend fun captureSingleFrameHeadless(): Bitmap? =
    suspendCancellableCoroutine { cont ->
      val resumed = AtomicBoolean(false)
      fun safeResume(bitmap: Bitmap?) {
        if (resumed.compareAndSet(false, true) && cont.isActive) {
          cont.resume(bitmap)
        }
      }

      val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
      cameraProviderFuture.addListener({
        val cameraProvider = try {
          cameraProviderFuture.get()
        } catch (_: Exception) {
          safeResume(null)
          return@addListener
        }

        val selector = CameraSelector.DEFAULT_FRONT_CAMERA
        val hasFrontCamera = runCatching { cameraProvider.hasCamera(selector) }.getOrDefault(false)
        if (!hasFrontCamera) {
          safeResume(null)
          return@addListener
        }

        val imageCapture = ImageCapture.Builder()
          .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
          .build()

        try {
          cameraProvider.unbindAll()
          cameraProvider.bindToLifecycle(lifecycleOwner, selector, imageCapture)
          boundCameraProvider = cameraProvider

          imageCapture.takePicture(
            cameraExecutor,
            object : ImageCapture.OnImageCapturedCallback() {
              override fun onCaptureSuccess(image: ImageProxy) {
                val bitmap = runCatching { imageProxyToBitmap(image) }.getOrNull()
                image.close()
                ContextCompat.getMainExecutor(context).execute {
                  runCatching { cameraProvider.unbindAll() }
                }
                safeResume(bitmap)
              }

              override fun onError(exception: ImageCaptureException) {
                ContextCompat.getMainExecutor(context).execute {
                  runCatching { cameraProvider.unbindAll() }
                }
                safeResume(null)
              }
            }
          )
        } catch (_: Exception) {
          runCatching { cameraProvider.unbindAll() }
          safeResume(null)
        }
      }, ContextCompat.getMainExecutor(context))
    }

  private suspend fun takePictureWith(
    imageCapture: ImageCapture,
    unbindAfter: Boolean
  ): Bitmap? = suspendCancellableCoroutine { cont ->
    val resumed = AtomicBoolean(false)
    fun safeResume(bitmap: Bitmap?) {
      if (resumed.compareAndSet(false, true) && cont.isActive) {
        cont.resume(bitmap)
      }
    }

    try {
      imageCapture.takePicture(
        cameraExecutor,
        object : ImageCapture.OnImageCapturedCallback() {
          override fun onCaptureSuccess(image: ImageProxy) {
            val bitmap = runCatching { imageProxyToBitmap(image) }.getOrNull()
            image.close()
            if (unbindAfter) {
              ContextCompat.getMainExecutor(context).execute {
                runCatching { boundCameraProvider?.unbindAll() }
              }
            }
            safeResume(bitmap)
          }

          override fun onError(exception: ImageCaptureException) {
            safeResume(null)
          }
        }
      )
    } catch (_: Exception) {
      safeResume(null)
    }
  }

  private suspend fun detectAndCropFace(bitmap: Bitmap): Bitmap? =
    suspendCancellableCoroutine { cont ->
      val resumed = AtomicBoolean(false)
      fun safeResume(result: Bitmap?) {
        if (resumed.compareAndSet(false, true) && cont.isActive) {
          cont.resume(result)
        }
      }

      detectorInitialized = true
      val image = InputImage.fromBitmap(bitmap, 0)
      faceDetector.process(image)
        .addOnSuccessListener { faces ->
          if (faces.isEmpty()) {
            safeResume(null)
            return@addOnSuccessListener
          }
          val largest = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }
          if (largest == null) {
            safeResume(null)
            return@addOnSuccessListener
          }
          val cropped = safeCropFace(bitmap, largest.boundingBox)
          safeResume(cropped)
        }
        .addOnFailureListener {
          safeResume(null)
        }
    }

  internal fun safeCropFace(bitmap: Bitmap, rawBox: Rect): Bitmap? =
    cropFaceSafely(bitmap, rawBox)

  companion object {
    internal fun cropFaceSafely(bitmap: Bitmap, rawBox: Rect): Bitmap? {
      if (bitmap.width <= 0 || bitmap.height <= 0) return null
      val padX = (rawBox.width() * 0.12f).toInt()
      val padY = (rawBox.height() * 0.12f).toInt()
      val left = (rawBox.left - padX).coerceIn(0, bitmap.width - 1)
      val top = (rawBox.top - padY).coerceIn(0, bitmap.height - 1)
      val right = (rawBox.right + padX).coerceIn(left + 1, bitmap.width)
      val bottom = (rawBox.bottom + padY).coerceIn(top + 1, bitmap.height)
      val width = right - left
      val height = bottom - top
      if (width <= 8 || height <= 8) return null
      return Bitmap.createBitmap(bitmap, left, top, width, height)
    }
  }

  private fun imageProxyToBitmap(image: ImageProxy): Bitmap {
    val rawBitmap = image.toBitmap()
    val rotation = image.imageInfo.rotationDegrees
    if (rotation == 0) return rawBitmap
    val matrix = Matrix().apply {
      postRotate(rotation.toFloat())
    }
    val rotated = Bitmap.createBitmap(
      rawBitmap,
      0,
      0,
      rawBitmap.width,
      rawBitmap.height,
      matrix,
      true
    )
    if (rotated !== rawBitmap && !rawBitmap.isRecycled) {
      rawBitmap.recycle()
    }
    return rotated
  }

  fun release() {
    runCatching { boundCameraProvider?.unbindAll() }
    boundImageCapture = null
    boundCameraProvider = null
    runCatching { cameraExecutor.shutdown() }
    if (detectorInitialized) {
      runCatching { faceDetector.close() }
    }
  }
}
