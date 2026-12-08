package com.cyberos.nexuslauncher.faceguard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.io.ByteArrayOutputStream
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

/**
 * Foreground Service থেকে front camera খুলে চুপচাপ একটা ফ্রেম ক্যাপচার করে,
 * ML Kit দিয়ে মুখ আছে কিনা detect করে, থাকলে crop করা face bitmap রিটার্ন করে।
 * কোনো UI preview দেখায় না — background-only capture।
 *
 * মনে রাখবেন: Settings-এ ফিচার ON থাকলে status bar notification সবসময় দৃশ্যমান থাকবে,
 * তাই এই ক্যাপচার কখনোই সম্পূর্ণ গোপন নয় — মালিক সবসময় জানে ফিচারটা চালু আছে।
 */
class SilentFaceCapture(private val context: Context, private val lifecycleOwner: LifecycleOwner) {

    private val cameraExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    /** true হলে ক্যামেরা নিজেই চালু/ক্যাপচার করা যায়নি (মুখ না পাওয়া নয়) */
    @Volatile var cameraFailed = false

    private val faceDetector = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .build()
    )

    /** রিটার্ন করে crop করা face bitmap, অথবা null যদি কোনো মুখ না পাওয়া যায় */
    suspend fun captureAndDetectFace(): Bitmap? {
        cameraFailed = false
        val fullFrame = captureFrame() ?: run { cameraFailed = true; return null }
        return detectAndCropFace(fullFrame)
    }

    private suspend fun captureFrame(): Bitmap? = suspendCoroutine { cont ->
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            val imageCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()
            val selector = CameraSelector.DEFAULT_FRONT_CAMERA

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(lifecycleOwner, selector, imageCapture)

                imageCapture.takePicture(
                    cameraExecutor,
                    object : ImageCapture.OnImageCapturedCallback() {
                        override fun onCaptureSuccess(image: ImageProxy) {
                            val bitmap = rotate(imageProxyToBitmap(image), image.imageInfo.rotationDegrees.toFloat())
                            image.close()
                            cameraProvider.unbindAll()
                            cont.resume(bitmap)
                        }

                        override fun onError(exception: ImageCaptureException) {
                            cameraProvider.unbindAll()
                            cont.resume(null)
                        }
                    }
                )
            } catch (e: Exception) {
                cont.resume(null)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private suspend fun detectAndCropFace(bitmap: Bitmap): Bitmap? = suspendCoroutine { cont ->
        val image = InputImage.fromBitmap(bitmap, 0)
        faceDetector.process(image)
            .addOnSuccessListener { faces ->
                if (faces.isEmpty()) {
                    cont.resume(null)
                } else {
                    // সবচেয়ে বড় মুখটা নেয় (ফ্রেমে একাধিক মুখ থাকলে)
                    val largest = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }
                    val box = largest!!.boundingBox
                    val safeBox = box.apply {
                        left = left.coerceAtLeast(0)
                        top = top.coerceAtLeast(0)
                        right = right.coerceAtMost(bitmap.width)
                        bottom = bottom.coerceAtMost(bitmap.height)
                    }
                    if (safeBox.width() <= 0 || safeBox.height() <= 0) {
                        cont.resume(null)
                    } else {
                        val cropped = Bitmap.createBitmap(
                            bitmap, safeBox.left, safeBox.top,
                            safeBox.width(), safeBox.height()
                        )
                        cont.resume(cropped)
                    }
                }
            }
            .addOnFailureListener { cont.resume(null) }
    }

    /** FIX: ফ্রন্ট ক্যামেরার ছবি ঘুরানো থাকে; সোজা না করলে মুখ শনাক্ত হয় না */
    private fun rotate(bitmap: Bitmap, degrees: Float): Bitmap {
        if (degrees == 0f) return bitmap
        val m = android.graphics.Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, m, true)
    }

    private fun imageProxyToBitmap(image: ImageProxy): Bitmap {
        val buffer = image.planes[0].buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }

    fun release() {
        cameraExecutor.shutdown()
        faceDetector.close()
    }
}
