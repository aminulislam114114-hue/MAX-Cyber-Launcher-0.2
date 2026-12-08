package com.cyberos.nexuslauncher.faceguard

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

/**
 * CYBER.OS SETTINGS -> Security ট্যাবে এই স্ক্রিন বসবে।
 * নতুন: Device Admin অবস্থা, মডেল ফাইল অবস্থা, কড়াকড়ি স্লাইডার, টেস্ট বাটন, শেষ স্কোর।
 */
@Composable
fun FaceGuardSettingsScreen() {
    val context = LocalContext.current
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(1500); tick++ } }
    @Suppress("UNUSED_VARIABLE") val refresh = tick // প্রতি ১.৫ সেকেন্ডে অবস্থা রিফ্রেশ

    var enabled by remember { mutableStateOf(FaceGuardPrefs.isEnabled(context)) }
    val enrolled = FaceGuardPrefs.isEnrolled(context)
    val adminActive = FaceGuardAdmin.isActive(context)
    val modelOk = FaceEmbeddingUtil.modelExists(context)
    var intervalMinutes by remember { mutableStateOf(FaceGuardPrefs.getIntervalMinutes(context)) }
    var threshold by remember { mutableStateOf(FaceGuardPrefs.getThreshold(context)) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)
    ) {
        Text("Face Guard", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(4.dp))
        Text("অপরিচিত কেউ ফোন ব্যবহার করলে অটো-লক করে দেয়", style = MaterialTheme.typography.bodyMedium)

        if (!modelOk) {
            Spacer(Modifier.height(12.dp))
            Text("⚠️ mobilefacenet.tflite ফাইলটি assets ফোল্ডারে নেই। ফাইল না বসালে ফিচার কাজ করবে না।")
        }

        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("চালু রাখুন", style = MaterialTheme.typography.titleMedium)
            Switch(
                checked = enabled,
                onCheckedChange = { on ->
                    when {
                        on && !enrolled -> context.startActivity(
                            Intent(context, EnrollmentActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                        on && !adminActive -> context.startActivity(
                            FaceGuardAdmin.requestIntent(context).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                        on -> {
                            enabled = true
                            FaceGuardPrefs.setEnabled(context, true)
                            FaceGuardWatcher.register(context)
                            FaceGuardService.start(context)
                        }
                        else -> {
                            enabled = false
                            FaceGuardPrefs.setEnabled(context, false)
                            FaceGuardService.stop(context)
                            FaceCheckScheduler.cancel(context)
                            FaceGuardPrefs.setPending(context, false)
                        }
                    }
                }
            )
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider()
        Spacer(Modifier.height(12.dp))

        StatusRow("Device Admin (লক করার অনুমতি)", if (adminActive) "✅ চালু" else "❌ বন্ধ")
        if (!adminActive) {
            OutlinedButton(onClick = {
                context.startActivity(FaceGuardAdmin.requestIntent(context).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }) { Text("Device Admin চালু করুন") }
        }

        if (enrolled) {
            StatusRow("রেজিস্টার করা হয়েছে", formatTime(FaceGuardPrefs.getEnrolledTime(context)))
            StatusRow("সর্বশেষ চেক", formatTime(FaceGuardPrefs.getLastCheckTime(context)))
            StatusRow("সর্বশেষ ফলাফল", resultLabel(FaceGuardPrefs.getLastResult(context)))
            val score = FaceGuardPrefs.getLastScore(context)
            StatusRow("সর্বশেষ মিলের স্কোর", if (score < 0f) "—" else String.format(Locale.US, "%.2f", score))

            if (FaceGuardPrefs.isPending(context)) {
                Spacer(Modifier.height(8.dp))
                Text("⏳ ব্যাকগ্রাউন্ডে ক্যামেরা চালানো যায়নি। MAX হোম স্ক্রিনে এলে চেক হবে।")
            }

            Spacer(Modifier.height(16.dp))
            OutlinedButton(onClick = {
                context.startActivity(
                    Intent(context, EnrollmentActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }) { Text("মুখ আবার রেজিস্টার করুন") }

            Spacer(Modifier.height(20.dp))
            Text("মিলের কড়াকড়ি: ${String.format(Locale.US, "%.2f", threshold)}")
            Text(
                "বেশি = কড়া (ভুল করে মালিককে লক করার ঝুঁকি বাড়ে), কম = ঢিলা (অপরিচিত ঢুকতে পারে)।",
                style = MaterialTheme.typography.bodySmall
            )
            Slider(
                value = threshold,
                onValueChange = { threshold = it; FaceGuardPrefs.setThreshold(context, it) },
                valueRange = 0.40f..0.85f
            )
            Button(
                enabled = modelOk,
                onClick = { FaceGuardService.start(context, testMode = true) }
            ) { Text("এখনই টেস্ট করুন (লক হবে না)") }
            Text(
                "টেস্টের স্কোর উপরে দেখাবে। নিজের মুখে কয়েকবার (আলো ভালো/কম) টেস্ট করে স্কোরের চেয়ে একটু নিচে কড়াকড়ি রাখুন।",
                style = MaterialTheme.typography.bodySmall
            )

            Spacer(Modifier.height(20.dp))
            Text("চেক করার ব্যবধান: ${intervalMinutes.toInt()} মিনিট")
            Slider(
                value = intervalMinutes.toFloat(),
                onValueChange = {
                    intervalMinutes = it.toLong()
                    FaceGuardPrefs.setIntervalMinutes(context, intervalMinutes)
                },
                valueRange = 5f..30f,
                steps = 4
            )
        } else {
            Spacer(Modifier.height(12.dp))
            Text("এখনও কোনো মুখ রেজিস্টার করা হয়নি।")
            Spacer(Modifier.height(12.dp))
            Button(onClick = {
                context.startActivity(
                    Intent(context, EnrollmentActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }) { Text("এখনই রেজিস্টার করুন") }
        }
    }
}

@Composable
private fun StatusRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun resultLabel(raw: String): String = when (raw) {
    "match" -> "✅ মালিক নিশ্চিত হয়েছে"
    "mismatch" -> "⚠️ অপরিচিত মুখ — লক করা হয়েছিল"
    "mismatch_no_admin" -> "⚠️ অপরিচিত মুখ — Device Admin নেই, লক হয়নি"
    "no_face" -> "— মুখ পাওয়া যায়নি, এড়ানো হয়েছে"
    "camera_error" -> "📷 ক্যামেরা চালু করা যায়নি"
    "skipped_background" -> "⏸ ব্যাকগ্রাউন্ডে চালানো যায়নি"
    "model_missing" -> "❌ মডেল ফাইল নেই"
    "test_match" -> "🧪 টেস্ট: মিলেছে"
    "test_mismatch" -> "🧪 টেস্ট: মেলেনি"
    "error" -> "❌ ত্রুটি হয়েছে"
    else -> "—"
}

private fun formatTime(millis: Long): String {
    if (millis == 0L) return "—"
    return SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(millis))
}
