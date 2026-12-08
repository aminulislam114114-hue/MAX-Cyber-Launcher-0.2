package com.cyberos.nexuslauncher.max

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.delay

/** Max-এর সব সেটিংস। HUD/লঞ্চারের Settings থেকে MaxSettingsActivity খুলুন। */
class MaxSettingsActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MaxController.init(application)
        val start = intent.getIntExtra("tab", 0).coerceIn(0, 5)
        setContent { MaxTheme { SettingsRoot(this, start) } }
    }
}

// ---------------- ছোট উপাদান ----------------
@Composable
fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (selected) Color.Black else Color.White,
        modifier = Modifier.clickable(onClick = onClick)
    ) { Text(label, Modifier.padding(horizontal = 12.dp, vertical = 6.dp), fontSize = 13.sp) }
}

@Composable
internal fun ChipRow(content: @Composable RowScope.() -> Unit) =
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), content = content)

@Composable internal fun Title(t: String) = Text(t, fontWeight = FontWeight.Bold, color = MaxCyan, modifier = Modifier.padding(top = 8.dp))
@Composable internal fun Note(t: String) = Text(t, fontSize = 12.sp, color = Color(0xFF9FB3C8))

@Composable
internal fun ToggleRow(label: String, sub: String? = null, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(label); if (sub != null) Note(sub) }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
internal fun Btn(text: String, danger: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) =
    Button(onClick = onClick, enabled = enabled,
        colors = if (danger) ButtonDefaults.buttonColors(containerColor = MaxRed, contentColor = Color.White) else ButtonDefaults.buttonColors()
    ) { Text(text) }

@Composable
internal fun TextDialog(title: String, initial: String, onOk: (String) -> Unit, onCancel: () -> Unit) {
    var v by remember { mutableStateOf(initial) }
    AlertDialog(onDismissRequest = onCancel, title = { Text(title) },
        text = { OutlinedTextField(v, { v = it }, minLines = 1, maxLines = 4) },
        confirmButton = { TextButton(onClick = { onOk(v) }) { Text("সংরক্ষণ") } },
        dismissButton = { TextButton(onClick = onCancel) { Text("বাতিল") } })
}

internal fun openUrl(a: FragmentActivity, url: String) {
    runCatching { a.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}

// ---------------- মূল ট্যাব ----------------
@Composable
fun SettingsRoot(activity: FragmentActivity, startTab: Int) {
    var tab by remember { mutableStateOf(startTab.coerceIn(0, 5)) }
    val tabs = listOf("সহকারী", "ভয়েস", "AI", "এজেন্ট", "মেমরি", "নিরাপত্তা")
    Scaffold(containerColor = MaxBg, modifier = Modifier.fillMaxSize().testTag("max_settings_root")) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            ScrollableTabRow(selectedTabIndex = tab, containerColor = MaxBg, edgePadding = 8.dp) {
                tabs.forEachIndexed { i, t ->
                    Tab(
                        selected = tab == i,
                        onClick = { tab = i },
                        text = { Text(t) },
                        modifier = Modifier.testTag("max_settings_tab_$i")
                    )
                }
            }
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (tab) {
                    0 -> AssistantTab(activity)
                    1 -> VoiceTab(activity)
                    2 -> AiTab(activity)
                    3 -> AgentsTab(activity)
                    4 -> MemoryTab(activity)
                    else -> SecurityTab(activity)
                }
            }
        }
    }
}

// ---------------- ১) সহকারী ----------------
@Composable
internal fun AssistantTab(a: FragmentActivity) {
    var lang by remember { mutableStateOf(MaxPrefs.lang(a)) }
    var listen by remember { mutableStateOf(MaxPrefs.listenLang(a)) }
    var mode by remember { mutableStateOf(MaxPrefs.mode(a)) }
    var wake by remember { mutableStateOf(MaxPrefs.wakeWord(a)) }
    var owner by remember { mutableStateOf(MaxPrefs.ownerVoiceOnly(a)) }
    var game by remember { mutableStateOf(MaxPrefs.gameMode(a)) }
    var bubble by remember { mutableStateOf(MaxPrefs.bubbleOn(a)) }
    var live by remember { mutableStateOf(ScreenShare.isLive()) }
    var liveSec by remember { mutableStateOf(MaxPrefs.liveSeconds(a).toFloat()) }
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(1500); tick++ } }
    @Suppress("UNUSED_VARIABLE") val refresh = tick
    val a11y = MaxAccessibilityService.instance != null
    val overlay = Settings.canDrawOverlays(a)

    val wakePerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        if (r[Manifest.permission.RECORD_AUDIO] == true) {
            MaxPrefs.setWakeWord(a, true); wake = true; WakeWordService.start(a)
        }
    }
    val basicPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {}

    Title("ভাষা (উত্তর সবসময় এই ভাষায়)")
    ChipRow { MaxLang.entries.forEach { l -> Chip(l.label, lang == l) { lang = l; MaxPrefs.setLang(a, l) } } }
    Title("শোনার ভাষা (আপনি যে ভাষায় বলেন)")
    ChipRow { MaxLang.entries.forEach { l -> Chip(l.label, listen == l) { listen = l; MaxPrefs.setListenLang(a, l) } } }
    Note("ফোনের স্পিচ রিকগনিশন একসময়ে মূলত একটা ভাষা ভালো বোঝে।")

    Title("মোড")
    ChipRow {
        Chip("Assistant", mode == MaxMode.ASSISTANT) { mode = MaxMode.ASSISTANT; MaxPrefs.setMode(a, mode) }
        Chip("Friendly", mode == MaxMode.FRIENDLY) { mode = MaxMode.FRIENDLY; MaxPrefs.setMode(a, mode) }
    }
    Note("কথায়ও বদলানো যায়: \"friendly mode active করো\" / \"assistant mode active করো\"")

    Title("জাগানো")
    ToggleRow("\"Hey Max\" ওয়েক ওয়ার্ড", "Picovoice key ও assets/hey_max.ppn লাগে", wake) { on ->
        if (on) {
            if (KeyVault.count(a, "picovoice") == 0) {
                Toast.makeText(a, "আগে AI ট্যাবে Picovoice key দিন", Toast.LENGTH_LONG).show()
            } else {
                val reqs = buildList {
                    add(Manifest.permission.RECORD_AUDIO)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
                }.toTypedArray()
                wakePerm.launch(reqs)
            }
        } else { wake = false; MaxPrefs.setWakeWord(a, false); WakeWordService.stop(a) }
    }
    ToggleRow("শুধু আমার কণ্ঠে সাড়া দাও",
        if (WakeWordService.verifier.isReady()) "কণ্ঠ ভেরিফিকেশন চালু আছে"
        else "⚠️ কণ্ঠ-চেনার ইঞ্জিন সংযুক্ত নেই। তবু মেসেজ/কল/পোস্ট/লকে আঙুলের ছাপ বা PIN সবসময় লাগবে।",
        owner) { owner = it; MaxPrefs.setOwnerVoiceOnly(a, it) }
    ToggleRow("গেম মোড", "চালু থাকলে ওয়েক ওয়ার্ড বন্ধ (ব্যাটারি/গরম কম); বাবল বা আইকনে ট্যাপ করে ডাকুন", game) {
        game = it; MaxPrefs.setGameMode(a, it)
        if (it) WakeWordService.stop(a) else WakeWordService.start(a)
    }

    Title("ভাসমান বাবল")
    ToggleRow("AI বাবল দেখাও", if (overlay) "যেকোনো অ্যাপের উপরে ভাসবে" else "⚠️ \"Display over other apps\" অনুমতি দিতে হবে", bubble) { on ->
        if (on && !overlay) {
            a.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${a.packageName}")))
        } else {
            bubble = on
            if (on) BubbleService.show(a) else BubbleService.hide(a)
        }
    }

    Title("স্ক্রিন শেয়ার")
    Note(if (a11y) "✅ অ্যাক্সেসিবিলিটি চালু" else "❌ অ্যাক্সেসিবিলিটি বন্ধ — ফোন কাজ ও স্ক্রিন দেখার জন্য দরকার")
    if (!a11y) Btn("অ্যাক্সেসিবিলিটি সেটিংস খুলুন") { a.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
    ToggleRow("লাইভ ওয়াচ", "ফ্রেম নিজে নিজে AI-তে যায় না; প্রশ্ন করলে শেষ ফ্রেম সাথে যায়। পাসওয়ার্ড/ব্যাংকিং স্ক্রিনে বন্ধ।", live) {
        live = it; if (it) MaxController.startShare() else MaxController.stopShare()
    }
    Text("ফ্রেমের ব্যবধান: ${liveSec.toInt()} সেকেন্ড")
    Slider(liveSec, { liveSec = it; MaxPrefs.setLiveSeconds(a, it.toInt()) }, valueRange = 2f..30f)

    Title("অনুমতি")
    Btn("মাইক / কনট্যাক্ট / কল অনুমতি দিন") {
        basicPerm.launch(arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.READ_CONTACTS, Manifest.permission.CALL_PHONE))
    }
    Spacer(Modifier.height(8.dp))
    Btn("🛑 ইমার্জেন্সি লক", danger = true) { EmergencyLock.activate(a, "সেটিংস বাটন") }
}

// ---------------- ২) ভয়েস ----------------
@Composable
internal fun VoiceTab(a: FragmentActivity) {
    var premium by remember { mutableStateOf(MaxPrefs.premiumVoice(a)) }
    var selected by remember { mutableStateOf(MaxPrefs.voiceId(a)) }
    var model by remember { mutableStateOf(MaxPrefs.elevenModel(a)) }
    var pitch by remember { mutableStateOf(MaxPrefs.pitch(a)) }
    var rate by remember { mutableStateOf(MaxPrefs.rate(a)) }
    var ttsName by remember { mutableStateOf(MaxPrefs.ttsVoiceName(a)) }
    var tick by remember { mutableStateOf(0) }
    var renaming by remember { mutableStateOf<VoiceEntry?>(null) }
    var newName by remember { mutableStateOf("") }
    var newId by remember { mutableStateOf("") }
    @Suppress("UNUSED_VARIABLE") val t = tick
    val lang = MaxPrefs.lang(a)
    val voices = VoiceStore.list(a)
    val out = MaxController.voiceOut()

    ToggleRow("প্রিমিয়াম ভয়েস (ElevenLabs)", "key না থাকলে বা লিমিট শেষ হলে নিজে থেকে অফলাইন ভয়েসে নামে", premium) {
        premium = it; MaxPrefs.setPremiumVoice(a, it)
    }
    Note("ElevenLabs key: AI ট্যাবে। ফ্রি প্ল্যানে লাইব্রেরির ভয়েস API দিয়ে চলে না — আপনার অ্যাকাউন্টের ভয়েস ব্যবহার করুন।")
    Title("ElevenLabs মডেল")
    ChipRow { MaxConfig.ELEVEN_MODELS.forEach { m -> Chip(m, model == m) { model = m; MaxPrefs.setElevenModel(a, m) } } }
    Note("বাংলা সাপোর্ট মডেলভেদে আলাদা — ভয়েস প্রিভিউ করে দেখুন।")

    Title("ভয়েস বাছুন")
    Row(verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected == "offline", { selected = "offline"; MaxPrefs.setVoiceId(a, "offline") })
        Text("অফলাইন (ফোনের নিজস্ব)", Modifier.weight(1f))
        TextButton({ out.speak(lang.preview, "offline") }) { Text("▶") }
    }
    voices.forEach { v ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected == v.id, { selected = v.id; MaxPrefs.setVoiceId(a, v.id) })
            Column(Modifier.weight(1f)) { Text(v.name); Note(v.id.take(6) + "…") }
            TextButton({ out.speak(lang.preview, v.id) }) { Text("▶") }
            TextButton({ renaming = v }) { Text("✎") }
            TextButton({ VoiceStore.remove(a, v.id); if (selected == v.id) { selected = "offline"; MaxPrefs.setVoiceId(a, "offline") }; tick++ }) { Text("🗑") }
        }
    }
    renaming?.let { r ->
        TextDialog("ভয়েসের নাম", r.name, { VoiceStore.rename(a, r.id, it); renaming = null; tick++ }, { renaming = null })
    }
    Title("নতুন ভয়েস যোগ")
    OutlinedTextField(newName, { newName = it }, label = { Text("নাম") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(newId, { newId = it }, label = { Text("ElevenLabs Voice ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
    Btn("যোগ করুন") { VoiceStore.add(a, newName, newId); newName = ""; newId = ""; tick++ }

    Title("অফলাইন ভয়েস (${lang.label})")
    val installed = out.offlineVoices(lang)
    if (installed.isEmpty()) Note("এই ভাষার ভয়েস ইনস্টল নেই। ফোনের Settings → Text-to-speech থেকে ভয়েস ডেটা নামান।")
    ChipRow {
        Chip("ডিফল্ট", ttsName.isBlank()) { ttsName = ""; MaxPrefs.setTtsVoiceName(a, "") }
        installed.take(30).forEach { v -> Chip(v.name.takeLast(14), ttsName == v.name) { ttsName = v.name; MaxPrefs.setTtsVoiceName(a, v.name) } }
    }
    Text("পিচ (কম = ভারী): ${"%.2f".format(pitch)}")
    Slider(pitch, { pitch = it; MaxPrefs.setPitch(a, it) }, valueRange = 0.5f..1.5f)
    Text("গতি: ${"%.2f".format(rate)}")
    Slider(rate, { rate = it; MaxPrefs.setRate(a, it) }, valueRange = 0.6f..1.4f)
    Btn("অফলাইন প্রিভিউ") { out.speak(lang.preview, "offline") }
}

// ---------------- ৩) AI ----------------
@Composable
internal fun AiTab(a: FragmentActivity) {
    var order by remember { mutableStateOf(MaxPrefs.providerOrder(a)) }
    var tier by remember { mutableStateOf(MaxPrefs.tier(a)) }
    var web by remember { mutableStateOf(MaxPrefs.webSearch(a)) }
    var notify by remember { mutableStateOf(MaxPrefs.notifyFallback(a)) }

    Title("মগজের অগ্রাধিকার (ক্রেডিট শেষ হলে পরেরটায় যাবে)")
    ChipRow {
        Chip("Claude → Gemini", order.firstOrNull() == "claude") { order = listOf("claude", "gemini"); MaxPrefs.setProviderOrder(a, order) }
        Chip("Gemini → Claude", order.firstOrNull() == "gemini") { order = listOf("gemini", "claude"); MaxPrefs.setProviderOrder(a, order) }
    }
    Title("মডেল (Max এজেন্টের জন্য)")
    ChipRow {
        Chip("Fast", tier == ModelTier.FAST) { tier = ModelTier.FAST; MaxPrefs.setTier(a, tier) }
        Chip("Balanced", tier == ModelTier.BALANCED) { tier = ModelTier.BALANCED; MaxPrefs.setTier(a, tier) }
        Chip("Smart", tier == ModelTier.SMART) { tier = ModelTier.SMART; MaxPrefs.setTier(a, tier) }
    }
    ToggleRow("Web search", "আজকের আবহাওয়া/খবর/দাম; দেরি ও খরচ কিছুটা বাড়ে", web) { web = it; MaxPrefs.setWebSearch(a, it) }
    ToggleRow("ফলব্যাকের সময় জানাও", null, notify) { notify = it; MaxPrefs.setNotifyFallback(a, it) }

    Title("API Keys (ফোনে এনক্রিপ্টেড; একাধিক key দিলে একটা শেষ হলে পরেরটা চলে)")
    Note("শুধু আপনার নিজের বৈধ key দিন। key কখনো চ্যাটে বা GitHub-এ দেবেন না।")
    KeyVault.PROVIDERS.forEach { p -> KeyManager(a, p) }

    Title("key কোথায় পাবেন")
    ChipRow {
        Chip("Claude", false) { openUrl(a, "https://platform.claude.com") }
        Chip("Gemini", false) { openUrl(a, "https://aistudio.google.com") }
        Chip("ElevenLabs", false) { openUrl(a, "https://elevenlabs.io") }
        Chip("Picovoice", false) { openUrl(a, "https://console.picovoice.ai") }
    }
    Note("Picovoice-এ \"Hey Max\" কাস্টম ওয়েক ওয়ার্ড বানিয়ে .ppn ফাইলটি assets/hey_max.ppn নামে রাখুন।")
}

@Composable
private fun KeyManager(a: FragmentActivity, provider: String) {
    var tick by remember { mutableStateOf(0) }
    var newKey by remember { mutableStateOf("") }
    @Suppress("UNUSED_VARIABLE") val t = tick
    val keys = KeyVault.list(a, provider)
    Text(KeyVault.title(provider), fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
    keys.forEachIndexed { i, k ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${k.label}  ${k.masked()}  ${if (k.usable()) "✅" else "⏳ বিশ্রামে"}", Modifier.weight(1f), fontSize = 12.sp)
            TextButton({ KeyVault.remove(a, provider, i); tick++ }) { Text("🗑") }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(newKey, { newKey = it }, Modifier.weight(1f), singleLine = true,
            label = { Text("নতুন key") }, visualTransformation = PasswordVisualTransformation())
        TextButton({ KeyVault.add(a, provider, newKey); newKey = ""; tick++ }) { Text("যোগ") }
    }
    if (keys.any { !it.usable() }) TextButton({ KeyVault.resetExhausted(a, provider); tick++ }) { Text("বিশ্রামের key আবার চালু করুন") }
}

// ---------------- ৪) এজেন্ট ----------------
@Composable
internal fun AgentsTab(a: FragmentActivity) {
    Note("প্রতিটা এজেন্টের জন্য অন/অফ, মডেল ও আলাদা অনুমতি। অনুমতি বন্ধ থাকলে সেই কাজ এজেন্ট করতে পারবে না।")
    val groupLabel = mapOf(
        "apps" to "অ্যাপ খোলা/স্ক্রল", "calls" to "কল", "messages" to "মেসেজ", "social" to "সোশ্যাল পোস্ট",
        "system" to "সিস্টেম (অ্যালার্ম/টর্চ/লক)", "screen" to "স্ক্রিন দেখা", "security" to "সিকিউরিটি স্ক্যান", "faceguard" to "Face Guard"
    )
    AgentType.entries.forEach { ag ->
        var on by remember { mutableStateOf(MaxPrefs.agentEnabled(a, ag.id)) }
        var tier by remember { mutableStateOf(MaxPrefs.agentTier(a, ag.id, ag.defaultTier)) }
        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ToggleRow("${ag.label} Agent", null, on) { on = it; MaxPrefs.setAgentEnabled(a, ag.id, it) }
                if (ag != AgentType.ASSISTANT) ChipRow {
                    ModelTier.entries.forEach { t -> Chip(t.name.lowercase(), tier == t) { tier = t; MaxPrefs.setAgentTier(a, ag.id, t) } }
                }
                Note("অনুমতি:")
                AgentPerms.GROUPS.forEach { g ->
                    var p by remember { mutableStateOf(AgentPerms.allowed(a, ag, g)) }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(groupLabel[g] ?: g, Modifier.weight(1f), fontSize = 13.sp)
                        Switch(p, { p = it; MaxPrefs.setAgentPerm(a, ag.id, g, it) })
                    }
                }
            }
        }
    }
    Title("এজেন্ট বাছাই")
    Note("Max নিজে থেকে কথা দেখে এজেন্ট বেছে নেয় (নিয়ম-ভিত্তিক, বিনা খরচে)। নাম ধরেও ডাকা যায়: \"Research Agent, আজকের দাম বলো\"।")
}
