package com.cyberos.nexuslauncher.faceguard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import kotlin.math.sqrt

/**
 * MobileFaceNet (TFLite) দিয়ে মুখের ছবি থেকে embedding বের করে এবং
 * দুইটা embedding এর মধ্যে cosine similarity দিয়ে মিল আছে কিনা যাচাই করে।
 *
 * মডেল ফাইল app/src/main/assets/mobilefacenet.tflite তে রাখতে হবে।
 * (ওপেন-সোর্স MobileFaceNet .tflite মডেল যেকোনো জায়গা থেকে নামানো যায়,
 *  এটা শুধুমাত্র on-device embedding বের করে, কোনো ছবি কোথাও পাঠায় না)
 */
class FaceEmbeddingUtil(context: Context) {

    companion object {
        private const val MODEL_FILE = "mobilefacenet.tflite"
        private const val INPUT_SIZE = 112 // MobileFaceNet standard input
        const val MATCH_THRESHOLD = 0.62f  // টেস্ট করে প্রয়োজনে টিউন করুন
    }

    private val interpreter: Interpreter

    init {
        val model = loadModelFile(context, MODEL_FILE)
        interpreter = Interpreter(model)
    }

    private fun loadModelFile(context: Context, filename: String): MappedByteBuffer {
        val afd = context.assets.openFd(filename)
        val inputStream = FileInputStream(afd.fileDescriptor)
        val channel = inputStream.channel
        return channel.map(FileChannel.MapMode.READ_ONLY, afd.startOffset, afd.declaredLength)
    }

    /** ক্যাপচার করা মুখের বিটম্যাপ থেকে ১২৮-dim embedding বের করে */
    fun getEmbedding(faceBitmap: Bitmap): FloatArray {
        val resized = Bitmap.createScaledBitmap(faceBitmap, INPUT_SIZE, INPUT_SIZE, true)
        val input = bitmapToByteBuffer(resized)
        val output = Array(1) { FloatArray(128) }
        interpreter.run(input, output)
        return normalize(output[0])
    }

    /** দুইটা embedding মিলে কিনা বুল রেজাল্ট */
    fun isMatch(ownerEmbedding: FloatArray, capturedEmbedding: FloatArray): Boolean {
        val similarity = cosineSimilarity(ownerEmbedding, capturedEmbedding)
        return similarity >= MATCH_THRESHOLD
    }

    fun similarityScore(ownerEmbedding: FloatArray, capturedEmbedding: FloatArray): Float =
        cosineSimilarity(ownerEmbedding, capturedEmbedding)

    private fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
        var dot = 0f
        for (i in a.indices) dot += a[i] * b[i]
        return dot // যেহেতু normalize করা আছে, dot product-ই cosine similarity
    }

    private fun normalize(vec: FloatArray): FloatArray {
        var sumSq = 0f
        vec.forEach { sumSq += it * it }
        val norm = sqrt(sumSq).coerceAtLeast(1e-6f)
        return FloatArray(vec.size) { vec[it] / norm }
    }

    private fun bitmapToByteBuffer(bitmap: Bitmap): java.nio.ByteBuffer {
        val buffer = java.nio.ByteBuffer.allocateDirect(4 * INPUT_SIZE * INPUT_SIZE * 3)
        buffer.order(java.nio.ByteOrder.nativeOrder())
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
