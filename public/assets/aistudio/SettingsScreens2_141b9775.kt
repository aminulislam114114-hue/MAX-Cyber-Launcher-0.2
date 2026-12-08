package com.cyberos.nexuslauncher.max

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.cyberos.nexuslauncher.faceguard.FaceGuardPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun fmt(ts: Long) = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(ts))
private fun toast(c: Context, s: String) = Toast.makeText(c, s, Toast.LENGTH_LONG).show()

// ---------------- ৫) মেমরি (১৫ Secure Memory + History + Saved + On/Off + Delete) ----------------
@Composable
internal fun MemoryTab(a: FragmentActivity) {
    var sub by remember { mutableStateOf(0) }
    var unlocked by remember { mutableStateOf(false) }
    var tick by remember { mutableStateOf(0) }
    var on by remember { mutableStateOf(MaxPrefs.memoryOn(a)) }
    var editing by remember { mutableStateOf<Fact?>(null) }
    var viewing by remember { mutableStateOf<Conversation?>(null) }
    var confirm by remember { mutableStateOf("") }
    var q by remember { mutableStateOf("") }
    var newFact by remember { mutableStateOf("") }
    val t = tick

    ToggleRow("Memory চালু", "বন্ধ করলে Max কিছু জমাবে না ও আগের তথ্যও ব্যবহার করবে না", on) { on = it; MaxPrefs.setMemoryOn(a, it) }
    Note("সব তথ্য ফোনে এনক্রিপ্টেড। উত্তর বানাতে শুধু প্রাসঙ্গিক নোট AI সার্ভিসে যায়; কোনটা গেছে তা \"↑AI\" চিহ্নে দেখা যায়।")
    ChipRow { listOf("তথ্য", "ইতিহাস", "সেভ করা", "মুছুন").forEachIndexed { i, l -> Chip(l, sub == i) { sub = i } } }

    if (sub < 3 && !unlocked) {
        Note("সুরক্ষার জন্য আগে যাচাই করুন")
        Btn("🔒 আনলক (আঙুলের ছাপ/PIN)") { AuthGate.require(a, a, "Max Memory") { ok -> if (ok) unlocked = true } }
    } else when (sub) {
        0 -> {
            val facts = MemoryStore.facts(a)
            if (facts.isEmpty()) Note("এখনো কিছু সংরক্ষিত নেই")
            facts.forEach { f ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(f.text + if (f.sentToAi) "  ↑AI" else "", Modifier.weight(1f), fontSize = 13.sp)
                    TextButton({ editing = f }) { Text("✎") }
                    TextButton({ MemoryStore.delete(a, f.id); tick++ }) { Text("🗑") }
                }
            }
            OutlinedTextField(newFact, { newFact = it }, label = { Text("নতুন তথ্য যোগ") }, modifier = Modifier.fillMaxWidth())
            Btn("যোগ করুন") {
                if (!MemoryStore.add(a, newFact)) toast(a, "সংরক্ষণ হয়নি (মেমরি বন্ধ, ফাঁকা, বা গোপন তথ্য আছে)")
                newFact = ""; tick++
            }
        }
        1, 2 -> {
            OutlinedTextField(q, { q = it }, label = { Text("সার্চ") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            val list = (if (q.isBlank()) ChatStore.list(a) else ChatStore.search(a, q)).filter { sub == 1 || it.saved }
            if (list.isEmpty()) Note("কিছু নেই")
            list.forEach { cv ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(cv.title.ifBlank { "(শিরোনামহীন)" }, fontSize = 13.sp)
                        Note("${fmt(cv.updatedAt)} • ${cv.messages.size}টা বার্তা")
                    }
                    TextButton({ viewing = cv }) { Text("👁") }
                    TextButton({ ChatStore.setSaved(a, cv.id, !cv.saved); tick++ }) { Text(if (cv.saved) "⭐" else "☆") }
                    TextButton({ ChatStore.delete(a, cv.id); tick++ }) { Text("🗑") }
                }
            }
        }
        else -> {
            Btn("ইতিহাস মুছুন (সেভ করা থাকবে)") { confirm = "history" }
            Btn("সব চ্যাট ও তথ্য মুছুন", danger = true) { confirm = "all" }
        }
    }

    editing?.let { f -> TextDialog("তথ্য সম্পাদনা", f.text, { MemoryStore.update(a, f.id, it); editing = null; tick++ }, { editing = null }) }
    viewing?.let { cv ->
        AlertDialog(onDismissRequest = { viewing = null }, title = { Text(cv.title.ifBlank { "চ্যাট" }) },
            text = { Column(Modifier.verticalScroll(rememberScrollState())) {
                cv.messages.forEach { m -> Text((if (m.role == "user") "আপনি: " else "Max: ") + m.text, fontSize = 13.sp, modifier = Modifier.padding(vertical = 3.dp)) }
            } },
            confirmButton = { TextButton({ MaxController.openConversation(cv.id); viewing = null }) { Text("এখান থেকে চালিয়ে যান") } },
            dismissButton = { TextButton({ viewing = null }) { Text("বন্ধ") } })
    }
    if (confirm.isNotEmpty()) {
        AlertDialog(onDismissRequest = { confirm = "" }, title = { Text("নিশ্চিত?") },
            text = { Text(if (confirm == "all") "সব চ্যাট ও সংরক্ষিত তথ্য চিরতরে মুছে যাবে।" else "সেভ না করা সব চ্যাট মুছে যাবে।") },
            confirmButton = { TextButton({
                val what = confirm; confirm = ""
                AuthGate.require(a, a, "মোছার আগে যাচাই") { ok ->
                    if (ok) {
                        if (what == "all") { MemoryStore.clear(a); ChatStore.clearAll(a); MaxController.newConversation() } else ChatStore.clearHistory(a)
                        tick++
                    }
                }
            }) { Text("মুছুন") } },
            dismissButton = { TextButton({ confirm = "" }) { Text("বাতিল") } })
    }
}

// ---------------- ৬) নিরাপত্তা (১৬–২০ + Security Agent + FaceGuard) ----------------
@Composable
internal fun SecurityTab(a: FragmentActivity) {
    val scope = rememberCoroutineScope()
    var tick by remember { mutableStateOf(0) }
    val t = tick
    var locked by remember { mutableStateOf(EmergencyLock.isLocked(a)) }
    var lockPhone by remember { mutableStateOf(MaxPrefs.emergencyLocksPhone(a)) }
    var leak by remember { mutableStateOf(MaxPrefs.leakMode(a)) }
    var risks by remember { mutableStateOf<List<AppRisk>?>(null) }
    var busy by remember { mutableStateOf(false) }
    var link by remember { mutableStateOf("") }
    var verdict by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var pw by remember { mutableStateOf("") }
    var inclKeys by remember { mutableStateOf(false) }
    var recCode by remember { mutableStateOf<String?>(null) }
    var confirmReset by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) try {
            val blob = RecoveryManager.encryptBackup(pw.toCharArray(), RecoveryManager.buildBackupJson(a, inclKeys).toByteArray())
            a.contentResolver.openOutputStream(uri)?.use { it.write(blob) }
            toast(a, "ব্যাকআপ সংরক্ষিত হয়েছে")
        } catch (e: Exception) { toast(a, "ব্যাকআপ ব্যর্থ") }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) try {
            val bytes = a.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            val plain = bytes?.let { RecoveryManager.decryptBackup(pw.toCharArray(), it) }
            if (plain == null) toast(a, "ভুল পাসওয়ার্ড বা নষ্ট ফাইল")
            else toast(a, if (RecoveryManager.restoreFromJson(a, String(plain))) "সেটিংস ও মেমরি ফেরানো হয়েছে" else "ফেরানো যায়নি")
            tick++
        } catch (e: Exception) { toast(a, "ফাইল পড়া যায়নি") }
    }

    // ----- ইমার্জেন্সি -----
    Title("১৮. Emergency Lock")
    if (locked) {
        Text("🛑 চালু — সব এজেন্ট/অটোমেশন বন্ধ", color = MaxRed)
        Btn("আনলক (আঙুলের ছাপ/PIN)") { AuthGate.require(a, a, "ইমার্জেন্সি লক খুলুন") { ok -> if (ok) { EmergencyLock.unlock(a); locked = false } } }
    } else Btn("🛑 ইমার্জেন্সি লক চালু করুন", danger = true) { EmergencyLock.activate(a, "সেটিংস বাটন"); locked = true }
    ToggleRow("ফোনও লক করো", "অ্যাক্সেসিবিলিটি চালু থাকলে", lockPhone) { lockPhone = it; MaxPrefs.setEmergencyLocksPhone(a, it) }
    Note("কুইক সেটিংসে \"MAX ইমার্জেন্সি\" টাইল ও বাবলের নোটিফিকেশনেও এই বাটন আছে।")

    // ----- Security Agent -----
    Title("Permission Audit")
    Btn(if (busy) "স্ক্যান চলছে…" else "অ্যাপের অনুমতি স্ক্যান করুন", enabled = !busy) {
        busy = true
        scope.launch { val r = withContext(Dispatchers.Default) { PermissionAudit.run(a) }; risks = r; busy = false }
    }
    risks?.let { l ->
        if (l.isEmpty()) Note("উল্লেখযোগ্য ঝুঁকি পাওয়া যায়নি")
        l.take(15).forEach { r ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(r.label, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Note((r.flags + r.granted).joinToString(", "))
                }
                TextButton({ a.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${r.pkg}"))) }) { Text("সেটিংস") }
            }
        }
    }
    Title("Suspicious Link Warning")
    OutlinedTextField(link, { link = it }, label = { Text("লিংক") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Btn("পরীক্ষা করুন") { verdict = if (link.isBlank()) "" else LinkChecker.describe(LinkChecker.check(link.trim())) }
        OutlinedButton({
            val cm = a.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val txt = cm.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
            link = LinkChecker.extract(txt).firstOrNull() ?: txt
        }) { Text("📋") }
    }
    if (verdict.isNotBlank()) Text(verdict, fontSize = 13.sp)
    Note("এটা সতর্কতার সহায়ক, অ্যান্টিভাইরাস নয়; \"নিরাপদ\" মানে শতভাগ নিশ্চয়তা নয়।")

    // ----- ১৬ -----
    Title("১৬. Data Leak Detection")
    Note("AI/ভয়েস সার্ভিসে কিছু পাঠানোর আগে OTP, কার্ড, পাসওয়ার্ড, API key, আইডি নম্বর ধরা হয়। শুধু MAX নিজে যা পাঠায় তা আটকায়।")
    ChipRow {
        Chip("ঢেকে পাঠাও", leak == "mask") { leak = "mask"; MaxPrefs.setLeakMode(a, "mask") }
        Chip("পাঠিও না", leak == "block") { leak = "block"; MaxPrefs.setLeakMode(a, "block") }
        Chip("বন্ধ", leak == "off") { leak = "off"; MaxPrefs.setLeakMode(a, "off") }
    }

    // ----- ১৭ -----
    Title("১৭. Session Manager")
    val sessions = SessionRegistry.active()
    if (sessions.isEmpty()) Note("এখন কোনো সক্রিয় সেশন নেই")
    sessions.forEach { s ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${s.label} • ${fmt(s.since)}", Modifier.weight(1f), fontSize = 13.sp)
            TextButton({ SessionRegistry.stop(s.id); tick++ }) { Text("বাতিল") }
        }
    }
    if (sessions.isNotEmpty()) Btn("সব সেশন বন্ধ") { SessionRegistry.stopAll(); tick++ }
    Note("সংযুক্ত সার্ভিস:")
    KeyVault.PROVIDERS.forEach { p ->
        val ks = KeyVault.list(a, p)
        if (ks.isNotEmpty()) {
            val used = ks.maxOf { it.lastUsed }
            Text("${KeyVault.title(p)}: ${ks.size}টা key • শেষ ব্যবহার ${if (used == 0L) "—" else fmt(used)}", fontSize = 13.sp)
        }
    }
    Note("MAX-এর নিজস্ব লগইন/ক্লাউড অ্যাকাউন্ট নেই, তাই \"সংযুক্ত ডিভাইস\" নেই (সবকিছু এই ফোনে)। key ফোন থেকে AI ট্যাবে মোছা যায়; আসলে অকেজো করতে ওই সার্ভিসের সাইটে গিয়ে key বাতিল করুন।")

    // ----- ১৯ -----
    Title("১৯. Secure Recovery")
    OutlinedTextField(pin, { pin = it.filter(Char::isDigit).take(8) }, label = { Text("MAX PIN (৪–৮ সংখ্যা)") },
        singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
    Btn(if (MaxPin.isSet(a)) "PIN বদলান" else "PIN সেট করুন", enabled = pin.length >= 4) {
        AuthGate.require(a, a, "PIN সেট করার আগে যাচাই") { ok -> if (ok) { MaxPin.set(a, pin); pin = ""; toast(a, "PIN সেট হয়েছে"); tick++ } }
    }
    Btn(if (RecoveryManager.hasRecoveryCode(a)) "নতুন রিকভারি কোড বানান" else "রিকভারি কোড বানান") {
        AuthGate.require(a, a, "রিকভারি কোড বানানোর আগে যাচাই") { ok -> if (ok) recCode = RecoveryManager.generateRecoveryCode(a) }
    }
    OutlinedTextField(pw, { pw = it }, label = { Text("ব্যাকআপ পাসওয়ার্ড (৬+ অক্ষর)") }, singleLine = true,
        visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
    ToggleRow("ব্যাকআপে API key-ও রাখো", "ডিফল্টে বাদ থাকে", inclKeys) { inclKeys = it }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Btn("ব্যাকআপ নিন", enabled = pw.length >= 6) {
            AuthGate.require(a, a, "ব্যাকআপের আগে যাচাই") { ok -> if (ok) exportLauncher.launch("max_backup.maxb") }
        }
        Btn("ফেরান", enabled = pw.length >= 6) { importLauncher.launch(arrayOf("*/*")) }
    }
    Note("PIN ও রিকভারি কোড দুটোই হারালে এনক্রিপ্টেড মেমরি ফেরানো যাবে না — কোনো গোপন পথ নেই।")
    Btn("সব MAX ডেটা মুছে রিসেট", danger = true) { confirmReset = true }

    // ----- ২০ -----
    Title("২০. Security Incident Report")
    val incidents = IncidentLog.list(a)
    if (incidents.isEmpty()) Note("কোনো নিরাপত্তা ঘটনা নেই")
    incidents.take(30).forEach { i ->
        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(10.dp).fillMaxWidth()) {
                Text("${listOf("ℹ️", "⚠️", "🚨").getOrElse(i.severity) { "•" }} ${fmt(i.ts)} — ${i.type}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("কী ঘটেছে: ${i.what}", fontSize = 12.sp)
                Text("প্রভাব: ${i.impact}", fontSize = 12.sp)
                Text("পদক্ষেপ: ${i.action}", fontSize = 12.sp)
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Btn("রিপোর্ট শেয়ার") {
            a.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, IncidentLog.exportText(a)), "নিরাপত্তা রিপোর্ট"))
        }
        Btn("লগ মুছুন", danger = true) { AuthGate.require(a, a, "লগ মোছার আগে যাচাই") { ok -> if (ok) { IncidentLog.clear(a); tick++ } } }
    }

    // ----- Face Guard -----
    Title("Face Guard")
    Text(FaceGuardBridge.status(a), fontSize = 12.sp)
    Btn("Face Guard সেটিংস") { a.startActivity(Intent(a, FaceGuardSettingsActivity::class.java)) }
    Note("Max কথায় নিয়ন্ত্রণ করতে পারে (\"ফেস গার্ড চালু করো\"); বন্ধ করতে আঙুলের ছাপ/PIN লাগে।")

    // ----- ডায়ালগ -----
    recCode?.let { code ->
        AlertDialog(onDismissRequest = {}, title = { Text("আপনার রিকভারি কোড") },
            text = { Text("$code\n\nএখনই কাগজে লিখে নিরাপদ জায়গায় রাখুন। এটা আর দেখানো হবে না; ফোনে শুধু হ্যাশ থাকে।") },
            confirmButton = { TextButton({ recCode = null; tick++ }) { Text("লিখে রেখেছি") } })
    }
    if (confirmReset) {
        AlertDialog(onDismissRequest = { confirmReset = false }, title = { Text("সব মুছে রিসেট?") },
            text = { Text("সেটিংস, মেমরি, চ্যাট, key, লগ ও PIN সব মুছে যাবে।") },
            confirmButton = { TextButton({
                confirmReset = false
                AuthGate.require(a, a, "রিসেটের আগে যাচাই") { ok ->
                    if (ok) { MaxController.emergencyStop(); RecoveryManager.resetAll(a); toast(a, "সব মোছা হয়েছে"); tick++ }
                }
            }) { Text("মুছুন") } },
            dismissButton = { TextButton({ confirmReset = false }) { Text("বাতিল") } })
    }
}
