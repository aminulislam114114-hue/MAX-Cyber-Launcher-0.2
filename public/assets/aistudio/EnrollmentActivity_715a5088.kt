package com.cyberos.nexuslauncher.faceguard

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import android.widget.Toast

/**
 * এনরোলমেন্ট ফ্লো:
 * ১. ব্যাখ্যা স্ক্রিন (কী হবে, কেন ক্যামেরা লাগবে)
 * ২. ক্যামেরা পারমিশন চাওয়া
 * ৩. ৩টা angle থেকে মুখের ছবি তোলা (সোজা, বামে, ডানে)
 * ৪. প্রতিটা embedding বের করে average/সেভ করা
 * ৫. Device Admin permission চাওয়া (lockNow() এর জন্য আবশ্যক)
 */
class EnrollmentActivity : ComponentActivity() {

    private lateinit var embeddingUtil: FaceEmbeddingUtil
    private lateinit var faceCapture: SilentFaceCapture

    private val requestCameraPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        cameraPermissionGranted.value = granted
    }

    private val requestDeviceAdmin = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        // Device Admin দেওয়া হলে ফিচার নিজেই চালু হয়
        if (FaceGuardAdmin.isActive(this)) {
            FaceGuardPrefs.setEnabled(this, true)
            FaceGuardWatcher.register(this)
            FaceGuardService.start(this)
        }
        finish()
    }

    private val cameraPermissionGranted = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // FIX: মডেল ফাইল না থাকলে ক্র্যাশ না করে বার্তা দেখায়
        if (!FaceEmbeddingUtil.modelExists(this)) {
            Toast.makeText(
                this, "mobilefacenet.tflite ফাইলটি assets ফোল্ডারে নেই", Toast.LENGTH_LONG
            ).show()
            finish()
            return
        }

        embeddingUtil = FaceEmbeddingUtil(this)
        faceCapture = SilentFaceCapture(this, this)

        cameraPermissionGranted.value = ContextCompat.checkSelfPermission(
            this, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        setContent {
            MaterialTheme {
                EnrollmentFlow(
                    cameraGranted = cameraPermissionGranted.value,
                    onRequestCamera = { requestCameraPermission.launch(Manifest.permission.CAMERA) },
                    onCapturePoses = { onComplete -> captureThreePoses(onComplete) },
                    onFinish = {
                        // FIX: আগে Device Admin কখনো চাওয়াই হতো না
                        if (FaceGuardAdmin.isActive(this)) {
                            FaceGuardPrefs.setEnabled(this, true)
                            FaceGuardWatcher.register(this)
                            FaceGuardService.start(this)
                            finish()
                        } else {
                            requestDeviceAdmin.launch(FaceGuardAdmin.requestIntent(this))
                        }
                    }
                )
            }
        }
    }

    private fun captureThreePoses(onComplete: (Boolean) -> Unit) {
        lifecycleScope.launch {
            val embeddings = mutableListOf<FloatArray>()
            repeat(3) { index ->
                if (index > 0) delay(900) // ৩টা ফ্রেমের মাঝে বিরতি
                val face = faceCapture.captureAndDetectFace()
                if (face != null) {
                    embeddings.add(embeddingUtil.getEmbedding(face))
                }
            }
            if (embeddings.size < 2) {
                onComplete(false)
                return@launch
            }
            // FIX: গড় করার পর normalize না করলে স্কোর কম আসত ও মালিকও লক হতো
            val averaged = FaceEmbeddingUtil.normalize(averageEmbeddings(embeddings))
            FaceGuardPrefs.saveOwnerEmbedding(this@EnrollmentActivity, averaged)
            onComplete(true)
        }
    }

    private fun averageEmbeddings(list: List<FloatArray>): FloatArray {
        val size = list.first().size
        val result = FloatArray(size)
        for (vec in list) {
            for (i in 0 until size) result[i] += vec[i]
        }
        for (i in 0 until size) result[i] /= list.size
        return result
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::faceCapture.isInitialized) faceCapture.release()
        if (::embeddingUtil.isInitialized) embeddingUtil.close()
    }
}

@Composable
fun EnrollmentFlow(
    cameraGranted: Boolean,
    onRequestCamera: () -> Unit,
    onCapturePoses: ((Boolean) -> Unit) -> Unit,
    onFinish: () -> Unit
) {
    var step by remember { mutableStateOf(0) } // 0=explain,1=permission,2=capturing,3=result
    var captureSuccess by remember { mutableStateOf<Boolean?>(null) }

    Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        when (step) {
            0 -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "Face Guard কীভাবে কাজ করে",
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    "চালু করলে ফোন আনলক হওয়ার সময় এবং মাঝে মাঝে ক্যামেরায় আপনার মুখ যাচাই করবে। " +
                        "অপরিচিত মুখ শনাক্ত হলে ফোন নিজে থেকে লক হয়ে যাবে। এটা সবসময় একটা " +
                        "নোটিফিকেশন আইকন হিসেবে দেখা যাবে — চাইলে যেকোনো সময় বন্ধ করতে পারবেন।",
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))
                Button(onClick = { step = 1 }) { Text("পরবর্তী") }
            }

            1 -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("ক্যামেরা পারমিশন প্রয়োজন", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(16.dp))
                if (cameraGranted) {
                    Text("✅ অনুমতি পাওয়া গেছে")
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { step = 2 }) { Text("মুখ রেজিস্টার করুন") }
                } else {
                    Button(onClick = onRequestCamera) { Text("ক্যামেরা অনুমতি দিন") }
                }
            }

            2 -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator()
                Spacer(Modifier.height(16.dp))
                Text("সোজা তাকিয়ে থাকুন, ৩টা ছবি নেওয়া হচ্ছে...")
                LaunchedEffect(Unit) {
                    onCapturePoses { success ->
                        captureSuccess = success
                        step = 3
                    }
                }
            }

            3 -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (captureSuccess == true) {
                    Text("✅ সফলভাবে রেজিস্টার হয়েছে")
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "পরবর্তী ধাপে Device Admin অনুমতি দিতে হবে, যাতে অপরিচিত মুখ ধরা পড়লে " +
                            "ফোন লক করা যায়।",
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = onFinish) { Text("সম্পন্ন করুন") }
                } else {
                    Text("❌ মুখ ঠিকমতো শনাক্ত হয়নি, আবার চেষ্টা করুন")
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { step = 1 }) { Text("আবার চেষ্টা করুন") }
                }
            }
        }
    }
}
