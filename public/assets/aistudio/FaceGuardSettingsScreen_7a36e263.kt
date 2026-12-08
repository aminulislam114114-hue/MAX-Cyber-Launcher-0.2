package com.cyberos.nexuslauncher.faceguard

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.*

/**
 * CYBER.OS SETTINGS -> Security ট্যাবে এই স্ক্রিন বসবে।
 * সবকিছুই visible/transparent — enabled কিনা, কবে enroll হয়েছে, last check কখন, কী ফলাফল।
 */
@Composable
fun FaceGuardSettingsScreen() {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(FaceGuardPrefs.isEnabled(context)) }
    val enrolled = FaceGuardPrefs.isEnrolled(context)
    var intervalMinutes by remember { mutableStateOf(FaceGuardPrefs.getIntervalMinutes(context)) }

    Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
        Text("Face Guard", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(4.dp))
        Text(
            "অপরিচিত কেউ ফোন ব্যবহার করলে অটো-লক করে দেয়",
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("চালু রাখুন", style = MaterialTheme.typography.titleMedium)
            Switch(
                checked = enabled,
                onCheckedChange = { newValue ->
                    if (newValue && !enrolled) {
                        context.startActivity(Intent(context, EnrollmentActivity::class.java))
                    } else {
                        enabled = newValue
                        FaceGuardPrefs.setEnabled(context, newValue)
                        if (newValue) {
                            FaceGuardService.start(context)
                        } else {
                            FaceGuardService.stop(context)
                            FaceCheckScheduler.cancel(context)
                        }
                    }
                }
            )
        }

        Spacer(Modifier.height(16.dp))
        HorizontalDivider()
        Spacer(Modifier.height(16.dp))

        if (enrolled) {
            StatusRow("রেজিস্টার করা হয়েছে", formatTime(FaceGuardPrefs.getEnrolledTime(context)))
            StatusRow("সর্বশেষ চেক", formatTime(FaceGuardPrefs.getLastCheckTime(context)))
            StatusRow("সর্বশেষ ফলাফল", resultLabel(FaceGuardPrefs.getLastResult(context)))

            Spacer(Modifier.height(16.dp))
            OutlinedButton(onClick = {
                context.startActivity(Intent(context, EnrollmentActivity::class.java))
            }) {
                Text("মুখ আবার রেজিস্টার করুন")
            }

            Spacer(Modifier.height(24.dp))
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
            Text("এখনও কোনো মুখ রেজিস্টার করা হয়নি।")
            Spacer(Modifier.height(12.dp))
            Button(onClick = {
                context.startActivity(Intent(context, EnrollmentActivity::class.java))
            }) {
                Text("এখনই রেজিস্টার করুন")
            }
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
    "no_face" -> "— মুখ পাওয়া যায়নি, এড়ানো হয়েছে"
    else -> "—"
}

private fun formatTime(millis: Long): String {
    if (millis == 0L) return "—"
    val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
    return sdf.format(Date(millis))
}
