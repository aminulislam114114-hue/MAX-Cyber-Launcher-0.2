package com.cyberos.nexuslauncher.faceguard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Extracts normalized facial embeddings and verifies identity via cosine similarity.
 *
 * - Supports `app/src/main/assets/mobilefacenet.tflite` (read safely as bytes so compressed
 *   assets work, reading output dimensions dynamically — 128 or 192).
 * - If `mobilefacenet.tflite` is not yet bundled in `assets/`, falls back safely to an
 *   on-device 128-dim structural + gradient facial descriptor instead of crashing.
 */
class FaceEmbeddingUtil(context: Context) {

  companion object {
    private const val MODEL_FILE = "mobilefacenet.tflite"
    private const val TFLITE_INPUT_SIZE = 112
    private const val DESCRIPTOR_GRID_SIZE = 64
    private const val DESCRIPTOR_DIM = 128

    const val MODE_TFLITE = "tflite"
    const val MODE_DESCRIPTOR = "descriptor_v1"

    const val DEFAULT_THRESHOLD = 0.62f
    const val MATCH_THRESHOLD_TFLITE = DEFAULT_THRESHOLD
    const val MATCH_THRESHOLD_DESCRIPTOR = 0.78f

    fun modelExists(context: Context): Boolean = try {
      context.assets.open(MODEL_FILE).close()
      true
    } catch (_: Exception) {
      false
    }

    fun normalize(vec: FloatArray): FloatArray {
      if (vec.isEmpty()) return vec
      var sumSq = 0f
      for (v in vec) sumSq += v * v
      val norm = sqrt(sumSq).coerceAtLeast(1e-6f)
      return FloatArray(vec.size) { vec[it] / norm }
    }
  }

  private var interpreter: Interpreter? = null
  private var outputSize: Int = DESCRIPTOR_DIM

  val isTfliteActive: Boolean
    get() = interpreter != null

  val engineMode: String
    get() = if (isTfliteActive) MODE_TFLITE else MODE_DESCRIPTOR

  val matchThreshold: Float
    get() = if (isTfliteActive) MATCH_THRESHOLD_TFLITE else MATCH_THRESHOLD_DESCRIPTOR

  init {
    if (modelExists(context)) {
      runCatching {
        val bytes = context.assets.open(MODEL_FILE).use { it.readBytes() }
        val buf = ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder())
        buf.put(bytes)
        buf.rewind()
        val tflite = Interpreter(buf)
        val outDim = tflite.getOutputTensor(0).shape().lastOrNull()?.takeIf { it > 0 } ?: 128
        interpreter = tflite
        outputSize = outDim
      }.onFailure {
        interpreter = null
        outputSize = DESCRIPTOR_DIM
      }
    }
  }

  /** Extracts an L2-normalized embedding vector from a cropped face bitmap. */
  fun getEmbedding(faceBitmap: Bitmap): FloatArray {
    val activeInterpreter = interpreter
    if (activeInterpreter != null) {
      val resized = Bitmap.createScaledBitmap(
        faceBitmap,
        TFLITE_INPUT_SIZE,
        TFLITE_INPUT_SIZE,
        true
      )
      return try {
        val input = bitmapToByteBuffer(resized)
        val output = Array(1) { FloatArray(outputSize) }
        activeInterpreter.run(input, output)
        normalize(output[0])
      } finally {
        if (resized !== faceBitmap && !resized.isRecycled) {
          resized.recycle()
        }
      }
    }
    return computeStructuralDescriptor(faceBitmap)
  }

  fun isMatch(
    ownerEmbedding: FloatArray,
    capturedEmbedding: FloatArray,
    threshold: Float = matchThreshold
  ): Boolean = similarityScore(ownerEmbedding, capturedEmbedding) >= threshold

  /** Normalizes both vectors before computing dot product cosine similarity. */
  fun similarityScore(ownerEmbedding: FloatArray, capturedEmbedding: FloatArray): Float {
    if (ownerEmbedding.isEmpty() || capturedEmbedding.isEmpty()) return 0f
    val a = normalize(ownerEmbedding)
    val b = normalize(capturedEmbedding)
    val n = minOf(a.size, b.size)
    var dot = 0f
    for (i in 0 until n) dot += a[i] * b[i]
    return dot.coerceIn(-1f, 1f)
  }

  internal fun computeStructuralDescriptor(faceBitmap: Bitmap): FloatArray {
    val size = DESCRIPTOR_GRID_SIZE
    val scaled = if (faceBitmap.width == size && faceBitmap.height == size) {
      faceBitmap
    } else {
      Bitmap.createScaledBitmap(faceBitmap, size, size, true)
    }

    val pixels = IntArray(size * size)
    scaled.getPixels(pixels, 0, size, 0, 0, size, size)
    if (scaled !== faceBitmap && !scaled.isRecycled) {
      scaled.recycle()
    }

    val luma = FloatArray(size * size)
    val rChannel = FloatArray(size * size)
    val gChannel = FloatArray(size * size)
    val bChannel = FloatArray(size * size)

    var globalLumaSum = 0f
    for (i in pixels.indices) {
      val p = pixels[i]
      val r = ((p shr 16) and 0xFF) / 255f
      val g = ((p shr 8) and 0xFF) / 255f
      val b = (p and 0xFF) / 255f
      val y = 0.299f * r + 0.587f * g + 0.114f * b
      luma[i] = y
      rChannel[i] = r
      gChannel[i] = g
      bChannel[i] = b
      globalLumaSum += y
    }

    val meanLuma = globalLumaSum / pixels.size.toFloat()
    var lumaStdAcc = 0f
    for (y in luma) {
      val d = y - meanLuma
      lumaStdAcc += d * d
    }
    val lumaStd = sqrt(lumaStdAcc / pixels.size.toFloat()).coerceAtLeast(0.05f)
    val normLuma = FloatArray(luma.size) { (luma[it] - meanLuma) / lumaStd }

    val descriptor = FloatArray(DESCRIPTOR_DIM)
    var idx = 0

    val cells = 4
    val cellSize = size / cells
    for (cy in 0 until cells) {
      for (cx in 0 until cells) {
        var sumVal = 0f
        var sumAbsDx = 0f
        var sumAbsDy = 0f
        var signedDx = 0f
        val count = (cellSize * cellSize).toFloat()

        for (y in cy * cellSize until (cy + 1) * cellSize) {
          for (x in cx * cellSize until (cx + 1) * cellSize) {
            val pos = y * size + x
            val v = normLuma[pos]
            sumVal += v

            val xPrev = (x - 1).coerceAtLeast(0)
            val xNext = (x + 1).coerceAtMost(size - 1)
            val yPrev = (y - 1).coerceAtLeast(0)
            val yNext = (y + 1).coerceAtMost(size - 1)

            val dx = normLuma[y * size + xNext] - normLuma[y * size + xPrev]
            val dy = normLuma[yNext * size + x] - normLuma[yPrev * size + x]
            signedDx += dx
            sumAbsDx += abs(dx)
            sumAbsDy += abs(dy)
          }
        }

        descriptor[idx++] = sumVal / count
        descriptor[idx++] = (sumAbsDx / count) - 0.5f
        descriptor[idx++] = (sumAbsDy / count) - 0.5f
        descriptor[idx++] = signedDx / count
      }
    }

    val bandH = size / 8
    val bandW = size / 4
    for (by in 0 until 8) {
      for (bx in 0 until 4) {
        var leftSum = 0f
        var rightSum = 0f
        var samples = 0f
        for (y in by * bandH until (by + 1) * bandH) {
          for (x in bx * (bandW / 2) until (bx + 1) * (bandW / 2)) {
            val mirrorX = (size - 1 - x).coerceIn(0, size - 1)
            leftSum += normLuma[y * size + x]
            rightSum += normLuma[y * size + mirrorX]
            samples += 1f
          }
        }
        descriptor[idx++] = (leftSum - rightSum) / samples.coerceAtLeast(1f)
      }
    }

    val half = size / 2
    for (qy in 0 until 2) {
      for (qx in 0 until 2) {
        var rgDiff = 0f
        var rbDiff = 0f
        var centerBias = 0f
        var maxContrast = 0f
        val samples = (half * half).toFloat()
        for (y in qy * half until (qy + 1) * half) {
          for (x in qx * half until (qx + 1) * half) {
            val pos = y * size + x
            rgDiff += (rChannel[pos] - gChannel[pos])
            rbDiff += (rChannel[pos] - bChannel[pos])
            val distFromCenter = sqrt(
              ((x - size / 2f) * (x - size / 2f) + (y - size / 2f) * (y - size / 2f))
            ) / (size / 2f)
            centerBias += normLuma[pos] * (1f - distFromCenter.coerceAtMost(1f))
            val c = abs(normLuma[pos])
            if (c > maxContrast) maxContrast = c
          }
        }
        descriptor[idx++] = (rgDiff / samples) * 2.5f
        descriptor[idx++] = (rbDiff / samples) * 2.5f
        descriptor[idx++] = centerBias / samples
        descriptor[idx++] = (maxContrast - 1.5f) * 0.5f
      }
    }

    val orientationBins = FloatArray(8)
    for (y in 1 until size - 1 step 2) {
      for (x in 1 until size - 1 step 2) {
        val dx = normLuma[y * size + (x + 1)] - normLuma[y * size + (x - 1)]
        val dy = normLuma[(y + 1) * size + x] - normLuma[(y - 1) * size + x]
        val mag = sqrt(dx * dx + dy * dy)
        val angle = atan2(dy.toDouble(), dx.toDouble())
        val bin = (((angle + Math.PI) / (2.0 * Math.PI)) * 8.0).toInt().coerceIn(0, 7)
        orientationBins[bin] += mag
      }
    }
    val binMean = orientationBins.average().toFloat()
    for (b in 0 until 8) {
      descriptor[idx++] = (orientationBins[b] - binMean) / (binMean + 1e-4f)
    }

    for (k in 0 until 8) {
      var proj = 0f
      val freq = (k + 1) * 0.25f
      for (y in 0 until size step 4) {
        for (x in 0 until size step 4) {
          val w = cos(freq * x) * sin(freq * y)
          proj += normLuma[y * size + x] * w
        }
      }
      descriptor[idx++] = proj / 64f
    }

    return normalize(descriptor)
  }

  private fun bitmapToByteBuffer(bitmap: Bitmap): ByteBuffer {
    val buffer = ByteBuffer.allocateDirect(4 * TFLITE_INPUT_SIZE * TFLITE_INPUT_SIZE * 3)
    buffer.order(ByteOrder.nativeOrder())
    val pixels = IntArray(TFLITE_INPUT_SIZE * TFLITE_INPUT_SIZE)
    bitmap.getPixels(pixels, 0, TFLITE_INPUT_SIZE, 0, 0, TFLITE_INPUT_SIZE, TFLITE_INPUT_SIZE)
    for (pixel in pixels) {
      val r = ((pixel shr 16) and 0xFF) / 255f
      val g = ((pixel shr 8) and 0xFF) / 255f
      val b = (pixel and 0xFF) / 255f
      buffer.putFloat((r - 0.5f) / 0.5f)
      buffer.putFloat((g - 0.5f) / 0.5f)
      buffer.putFloat((b - 0.5f) / 0.5f)
    }
    return buffer
  }

  fun rotateIfNeeded(bitmap: Bitmap, degrees: Float): Bitmap {
    if (degrees == 0f) return bitmap
    val matrix = Matrix().apply { postRotate(degrees) }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
  }

  fun close() {
    runCatching { interpreter?.close() }
    interpreter = null
  }
}
