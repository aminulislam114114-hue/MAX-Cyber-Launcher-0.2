package com.cyberos.nexuslauncher.faceguard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

/**
 * MobileFaceNet (TFLite) দিয়ে মুখের ছবি থেকে embedding বের করে এবং
 * দুইটা embedding এর মধ্যে cosine similarity দিয়ে মিল আছে কিনা যাচাই করে।
 *
 * মডেল ফাইল: app/src/main/assets/mobilefacenet.tflite
 * (on-device চলে, কোনো ছবি কোথাও পাঠায় না)
 *
 * FIX: মডেল না থাকলে এখন ক্র্যাশ করে না — আগে modelExists() দিয়ে চেক করুন।
 * FIX: ফাইল এখন বাইট হিসেবে পড়া হয়, তাই assets কম্প্রেসড থাকলেও কাজ করে।
 * FIX: আউটপুট সাইজ (128/192) মডেল থেকেই পড়া হয়।
 * FIX: তুলনার আগে দুই embedding-ই normalize করা হয়।
 */
class FaceEmbeddingUtil(context: Context) {

    companion object {
        private const val MODEL_FILE = "mobilefacenet.tflite"
        private const val INPUT_SIZE = 112 // MobileFaceNet standard input
        const val DEFAULT_THRESHOLD = 0.62f

        fun modelExists(context: Context): Boolean = try {
            context.assets.open(MODEL_FILE).close(); true
        } catch (e: Exception) { false }

        fun normalize(vec: FloatArray): FloatArray {
            var sumSq = 0f
            vec.forEach { sumSq += it * it }
            val norm = sqrt(sumSq).coerceAtLeast(1e-6f)
            return FloatArray(vec.size) { vec[it] / norm }
        }
    }

    private val interpreter: Interpreter
    private val outputSize: Int

    init {
        val bytes = context.assets.open(MODEL_FILE).use { it.readBytes() }
        val buf = ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder())
        buf.put(bytes); buf.rewind()
        interpreter = Interpreter(buf)
        outputSize = interpreter.getOutputTensor(0).shape().last()
    }

    /** ক্যাপচার করা মুখের বিটম্যাপ থেকে normalized embedding বের করে */
    fun getEmbedding(faceBitmap: Bitmap): FloatArray {
        val resized = Bitmap.createScaledBitmap(faceBitmap, INPUT_SIZE, INPUT_SIZE, true)
        val input = bitmapToByteBuffer(resized)
        val output = Array(1) { FloatArray(outputSize) }
        interpreter.run(input, output)
        return normalize(output[0])
    }

    fun isMatch(
        ownerEmbedding: FloatArray,
        capturedEmbedding: FloatArray,
        threshold: Float = DEFAULT_THRESHOLD
    ): Boolean = similarityScore(ownerEmbedding, capturedEmbedding) >= threshold

    /** দুটোকেই normalize করে dot product = cosine similarity */
    fun similarityScore(ownerEmbedding: FloatArray, capturedEmbedding: FloatArray): Float {
        val a = normalize(ownerEmbedding)
        val b = normalize(capturedEmbedding)
        val n = minOf(a.size, b.size)
        var dot = 0f
        for (i in 0 until n) dot += a[i] * b[i]
        return dot
    }

    private fun bitmapToByteBuffer(bitmap: Bitmap): ByteBuffer {
        val buffer = ByteBuffer.allocateDirect(4 * INPUT_SIZE * INPUT_SIZE * 3)
        buffer.order(ByteOrder.nativeOrder())
        val pixels = IntArray(INPUT_SIZE * INPUT_SIZE)
        bitmap.getPixels(pixels, 0, INPUT_SIZE, 0, 0, INPUT_SIZE, INPUT_SIZE)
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
        interpreter.close()
    }
}
