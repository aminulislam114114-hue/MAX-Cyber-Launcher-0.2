package com.cyberos.nexuslauncher.max

import android.app.Application
import android.content.Context
import android.provider.Settings
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import com.cyberos.nexuslauncher.faceguard.FaceGuardWatcher
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import java.lang.ref.WeakReference
import kotlin.coroutines.resume

enum class MaxState { IDLE, LISTENING, THINKING, SPEAKING }

/**
 * Max-এর মস্তিষ্ক-সমন্বয়কারী (পুরো অ্যাপে একটাই)। শোনা → বোঝা → এজেন্ট বাছাই → AI → কথা ও কাজ।
 * HUD, ভাসমান বাবল, wake word সার্ভিস সবাই এটাই ব্যবহার করে।
 * সব মেথড Main thread থেকে ডাকুন।
 */
object MaxController : SttEngine.Callback, VoiceOut.Callback {

    private lateinit var app: Application
    private var inited = false
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var stt: SttEngine
    private lateinit var out: VoiceOut
    private lateinit var router: LlmRouter
    private lateinit var executor: ActionExecutor
    private var foregroundActivityRef: WeakReference<FragmentActivity>? = null

    val state = MutableStateFlow(MaxState.IDLE)
    val caption = MutableStateFlow("")
    val level = MutableStateFlow(0f)
    val agent = MutableStateFlow(AgentType.ASSISTANT)
    val messages = MutableStateFlow<List<ChatMsg>>(emptyList())
    val notice = MutableStateFlow("")

    /** আপনার আগের RAM boost ফাংশন এখানে জুড়ুন */
    var onBoostRam: () -> Unit = {}

    private var convId: String? = null
    private var active = false
    private var relisten = false
    private var silentTurns = 0
    private var noticeShown = false
    private var pending: PendingAction? = null
    private data class PendingAction(val reply: MaxReply, val agent: AgentType, val outbound: String)

    fun init(a: Application) {
        if (inited) return
        inited = true
        app = a
        stt = SttEngine(a, this)
        out = VoiceOut(a, this)
        router = LlmRouter(a)
        executor = ActionExecutor(a)
        TaskManager.onRerun = { t -> askInternal(t.input, voice = false, forced = t.agent) }
    }

    private fun ensureInit(c: Context): Boolean {
        if (inited) return true
        val a = c.applicationContext as? Application ?: return false
        init(a)
        return true
    }

    fun voiceOut() = out
    fun isVoiceActive() = active
    fun hasAnyKey(): Boolean = inited && router.hasAnyKey()

    // ================= ভয়েস সেশন =================
    fun toggleVoice() { if (!inited) return; if (active) stopVoice() else startVoice(false) }

    fun startVoice(greet: Boolean) {
        if (!inited) return
        if (EmergencyLock.isLocked(app)) { say(S.t(app, "locked"), false); return }
        if (!router.hasAnyKey()) { say(S.t(app, "no_keys"), false); return }
        if (active) return
        active = true; silentTurns = 0; pending = null
        SessionRegistry.start("voice", "ভয়েস কথোপকথন") { stopVoice() }
        if (greet) say(S.t(app, "greet"), true) else listen()
    }

    fun stopVoice() {
        if (!inited) return
        active = false; relisten = false; pending = null
        out.stop(); stt.cancel()
        state.value = MaxState.IDLE; level.value = 0f
        SessionRegistry.end("voice")
        WakeWordService.resume()
    }

    /** wake word সার্ভিস থেকে */
    fun onWakeWord(c: Context) {
        if (!ensureInit(c)) return
        if (MaxPrefs.bubbleOn(c) && Settings.canDrawOverlays(c)) BubbleService.show(c)
        startVoice(true)
    }

    fun emergencyStop() {
        if (!inited) return
        active = false; relisten = false; pending = null
        out.stop(); stt.cancel(); ScreenShare.stopLive()
        state.value = MaxState.IDLE; level.value = 0f
    }

    /** লঞ্চারের মূল Activity.onResume() থেকে ডাকুন */
    fun onLauncherVisible(c: Context) {
        ensureInit(c)
        if (c is FragmentActivity) {
            foregroundActivityRef = WeakReference(c)
        }
        FaceGuardBridge.syncIncidents(c)
        FaceGuardWatcher.onLauncherVisible(c)
        WakeWordService.start(c)
        if (MaxPrefs.bubbleOn(c) && Settings.canDrawOverlays(c)) BubbleService.show(c)
    }

    fun newConversation() { convId = null; messages.value = emptyList(); pending = null }

    fun openConversation(id: String) {
        if (!inited) return
        ChatStore.get(app, id)?.let { convId = it.id; messages.value = it.messages }
    }

    private fun listen() {
        state.value = MaxState.LISTENING; caption.value = ""
        WakeWordService.pause()
        stt.listen()
    }

    // ================= কান থেকে =================
    override fun onPartial(text: String) { caption.value = text }
    override fun onRms(level: Float) { this.level.value = level }
    override fun onFinal(text: String) { silentTurns = 0; caption.value = text; handleUserText(text, true) }
    override fun onNoSpeech() {
        if (!active) return
        if (++silentTurns >= 2) say(S.t(app, "silent_end"), false) else listen()
    }
    override fun onError(msg: String) { caption.value = msg; if (active) say(msg, false) }

    // ================= মুখ থেকে =================
    override fun onSpeakStart() { state.value = MaxState.SPEAKING }
    override fun onSpeakDone() { if (active && relisten) listen() else if (active) stopVoice() else idle() }
    override fun onPremiumFailed() { notice.value = S.t(app, "premium_failed") }

    private fun idle() { state.value = MaxState.IDLE; level.value = 0f; WakeWordService.resume() }

    private fun say(text: String, relisten: Boolean) {
        this.relisten = relisten; caption.value = text
        out.speak(text)
    }

    /** উত্তর পর্দায় (ও ইতিহাসে) দেখায়; voice হলে বলে */
    private fun reply(text: String, voice: Boolean, relisten: Boolean, raw: String = "") {
        addMsg(ChatMsg("assistant", text, System.currentTimeMillis(), agent.value.id, raw))
        if (voice) say(text, relisten) else { caption.value = text; idle() }
    }

    // ================= ব্যবহারকারীর কথা =================
    /** বাবল/চ্যাট থেকে টাইপ করা লেখা */
    fun submitText(text: String) { if (inited && text.isNotBlank()) handleUserText(text.trim(), false) }

    private fun handleUserText(text: String, voice: Boolean) {
        if (EmergencyLock.isLocked(app)) { reply(S.t(app, "locked"), voice, false); return }
        val p = pending
        if (p != null) { pending = null; answerConfirmation(p, text, voice); return }
        if (handleLocal(text, voice)) return
        askInternal(text, voice, null)
    }

    private val STOP = listOf("থামো", "থামুন", "বন্ধ করো", "স্টপ", "stop", "रुको", "रुक जाओ")
    private val EMERGENCY = listOf("ইমার্জেন্সি", "emergency", "इमरजेंसी")
    private val FRIENDLY = listOf("friendly mode", "ফ্রেন্ডলি মোড", "फ्रेंडली मोड")
    private val ASSIST = listOf("assistant mode", "অ্যাসিস্ট্যান্ট মোড", "असिस्टेंट मोड")
    private val BUBBLE_OFF = listOf("বাবল লুকাও", "hide bubble", "बबल छिपाओ")
    private val BUBBLE_ON = listOf("বাবল দেখাও", "show bubble", "बबल दिखाओ")
    private val YES = listOf("yes", "yeah", "ok", "okay", "sure", "confirm", "হ্যাঁ", "হ্যা", "হাঁ", "করো", "ঠিক আছে", "পাঠাও", "দাও", "हाँ", "हां", "ठीक है", "करो")
    private val NO = listOf("no", "cancel", "stop", "না", "নাহ", "থামো", "বাদ", "বাতিল", "नहीं", "रद्द")

    /** AI-তে না গিয়ে সরাসরি ধরা কমান্ড (দ্রুত, অফলাইনেও চলে) */
    private fun handleLocal(text: String, voice: Boolean): Boolean {
        val t = text.lowercase().trim()
        fun has(l: List<String>) = l.any { t.contains(it.lowercase()) }
        return when {
            has(EMERGENCY) -> { EmergencyLock.activate(app, "কণ্ঠ নির্দেশ"); reply(S.t(app, "emergency_on"), voice, false); true }
            STOP.any { t == it.lowercase() } -> { TaskManager.stopAll(); out.stop(); reply(S.t(app, "stopped"), voice, true); true }
            has(FRIENDLY) -> { MaxPrefs.setMode(app, MaxMode.FRIENDLY); reply(S.t(app, "mode_friendly"), voice, true); true }
            has(ASSIST) -> { MaxPrefs.setMode(app, MaxMode.ASSISTANT); reply(S.t(app, "mode_assistant"), voice, true); true }
            has(BUBBLE_OFF) -> { BubbleService.hide(app); reply(S.t(app, "bubble_off"), voice, true); true }
            has(BUBBLE_ON) -> { BubbleService.show(app); reply(S.t(app, "bubble_on"), voice, true); true }
            else -> false
        }
    }

    // ================= এজেন্ট চালানো =================
    private fun askInternal(text: String, voice: Boolean, forced: AgentType?) {
        val ag = forced ?: AgentRouter.route(app, text)
        agent.value = ag
        addMsg(ChatMsg("user", LeakGuard.scan(text).text, System.currentTimeMillis(), ag.id))
        state.value = MaxState.THINKING
        WakeWordService.pause()
        TaskManager.submit(scope, ag, text) { task ->
            val outbound = LeakGuard.prepare(app, text, "চ্যাট")
            if (outbound == null) {
                reply(S.t(app, "leak_blocked"), voice, true)
                TaskManager.setStatus(task.id, TaskStatus.DONE, result = S.t(app, "leak_blocked"))
                return@submit
            }
            runTurn(task, ag, outbound, voice, null, emptyList(), 0)
        }
    }

    private suspend fun runTurn(
        task: AgentTask, ag: AgentType, outbound: String, voice: Boolean,
        image: String?, extra: List<LlmMessage>, depth: Int
    ) {
        val r = callAi(ag, outbound, image, extra, voice) ?: run {
            TaskManager.setStatus(task.id, TaskStatus.FAILED, error = "ai"); return
        }
        r.remember.forEach { MemoryStore.add(app, it) }
        r.forget.forEach { MemoryStore.forget(app, it) }

        if (r.look && depth == 0) {
            if (!AgentPerms.allowed(app, ag, "screen")) { reply(S.t(app, "perm_denied"), voice, true); return }
            when (val shot = ScreenShare.frameForQuestion(app)) {
                is ScreenShare.Shot.Ok -> { runTurn(task, ag, outbound, voice, shot.b64, extra, 1); return }
                is ScreenShare.Shot.Blocked -> { reply(S.t(app, "screen_blocked"), voice, true); return }
                is ScreenShare.Shot.Unavailable -> { reply(S.t(app, "need_a11y"), voice, true); return }
            }
        }

        val action = r.action
        if (action == null || !ag.allowActions) {
            TaskManager.setStatus(task.id, TaskStatus.DONE, result = r.speech)
            reply(r.speech, voice, !r.end, r.raw); return
        }
        if (!AgentPerms.allowed(app, ag, AgentPerms.groupOf(action))) {
            reply(S.t(app, "perm_denied"), voice, true)
            TaskManager.setStatus(task.id, TaskStatus.FAILED, error = "permission"); return
        }
        if (r.confirm) {
            pending = PendingAction(r, ag, outbound)
            TaskManager.setStatus(task.id, TaskStatus.WAITING_CONFIRM, result = r.speech)
            reply(r.speech, voice, true, r.raw); return
        }
        runAction(task, r, ag, outbound, voice)
    }

    private suspend fun runAction(task: AgentTask, r: MaxReply, ag: AgentType, outbound: String, voice: Boolean) {
        val action = r.action ?: return
        val leaves = action in Sensitive.LEAVES_LAUNCHER
        reply(r.speech, voice, !(r.end || leaves), r.raw)

        if (action in Sensitive.ACTIONS) {
            val resumedAct = foregroundActivityRef?.get()?.takeIf {
                !it.isFinishing && !it.isDestroyed && it.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
            }
            val ok = suspendCancellableCoroutine<Boolean> { cont ->
                AuthGate.require(app, resumedAct, "Max: মালিক যাচাই") { if (cont.isActive) cont.resume(it) }
            }
            if (!ok) {
                IncidentLog.add(app, "auth_failed", 1, "'$action' কাজের জন্য মালিক যাচাই ব্যর্থ/বাতিল", "কাজটা করা হয়নি", "কাজ আটকানো হয়েছে")
                reply(S.t(app, "auth_failed"), voice, true)
                TaskManager.setStatus(task.id, TaskStatus.FAILED, error = "auth"); return
            }
        }
        val res = executor.execute(action, r.args)
        if (res.error != null) {
            val msg = errText(res.error)
            TaskManager.setStatus(task.id, TaskStatus.FAILED, error = res.error)
            reply(msg, voice, true); return
        }
        if (res.data != null) {
            val extra = listOf(
                LlmMessage("assistant", r.raw),
                LlmMessage("user", "[TOOL RESULT for $action] ${res.data}\nAnswer the user now in the required JSON with action \"none\", in the required language, briefly.")
            )
            val f = callAi(ag, outbound, null, extra, voice)
            if (f != null) {
                TaskManager.setStatus(task.id, TaskStatus.DONE, result = f.speech)
                reply(f.speech, voice, !f.end, f.raw)
            }
            return
        }
        TaskManager.setStatus(task.id, TaskStatus.DONE, result = r.speech)
    }

    private fun answerConfirmation(p: PendingAction, text: String, voice: Boolean) {
        val t = text.lowercase()
        when {
            NO.any { t.contains(it.lowercase()) } -> reply(S.t(app, "cancelled"), voice, true)
            YES.any { t.contains(it.lowercase()) } -> {
                val action = p.reply.action ?: return
                state.value = MaxState.THINKING
                TaskManager.submit(scope, p.agent, "[$action]") { task ->
                    runAction(task, p.reply.copy(speech = S.t(app, "on_it"), confirm = false), p.agent, p.outbound, voice)
                }
            }
            else -> { pending = p; reply(S.t(app, "yes_no"), voice, true) }
        }
    }

    // ================= AI কল =================
    private suspend fun callAi(ag: AgentType, outbound: String, image: String?, extra: List<LlmMessage>, voice: Boolean): MaxReply? {
        val facts = MemoryStore.relevant(app, outbound).map { it.text }
        val system = Persona.system(app, ag, facts, image != null)
        val tier = if (ag == AgentType.ASSISTANT) MaxPrefs.tier(app) else MaxPrefs.agentTier(app, ag.id, ag.defaultTier)
        val msgs = history() + LlmMessage("user", outbound, image) + extra
        return try {
            val res = router.chat(LlmRequest(system, msgs, tier, ag.allowSearch && MaxPrefs.webSearch(app)))
            if (res.switched && MaxPrefs.notifyFallback(app) && !noticeShown) {
                noticeShown = true
                notice.value = String.format(S.t(app, "switched"), KeyVault.title(res.provider))
            }
            Persona.parse(res.text)
        } catch (_: LlmError.NoKeys) { reply(S.t(app, "no_keys"), voice, false); null }
        catch (_: LlmError.Exhausted) { reply(S.t(app, "all_exhausted"), voice, false); null }
        catch (_: LlmError) { reply(S.t(app, "net_err"), voice, false); null }
        catch (e: CancellationException) { throw e }
        catch (_: Exception) { reply(S.t(app, "net_err"), voice, false); null }
    }

    /** আগের কথা (শেষের user বার্তা বাদে), ভূমিকা পালাক্রমে সাজানো */
    private fun history(): List<LlmMessage> {
        val all = messages.value.dropLast(1).takeLast(MaxConfig.HISTORY_FOR_AI)
        val out = ArrayList<LlmMessage>()
        for (m in all) {
            val role = if (m.role == "user") "user" else "assistant"
            val text = if (role == "assistant" && m.raw.isNotBlank()) m.raw else m.text
            if (out.isEmpty() && role == "assistant") continue
            if (out.isNotEmpty() && out.last().role == role) out[out.lastIndex] = LlmMessage(role, out.last().text + "\n" + text)
            else out.add(LlmMessage(role, text))
        }
        if (out.isNotEmpty() && out.last().role == "user") out.removeAt(out.lastIndex)
        return out
    }

    private fun addMsg(m: ChatMsg) {
        messages.value = (messages.value + m).takeLast(300)
        val id = convId ?: ChatStore.create(app).id.also { convId = it }
        ChatStore.append(app, id, m)
    }

    // ================= লাইভ স্ক্রিন শেয়ার =================
    fun startShare() { if (inited) ScreenShare.startLive(app, scope) }
    fun stopShare() { ScreenShare.stopLive() }

    // ================= ক্লিপবোর্ড টুল (Translate/Summarize/Rewrite/Explain/Grammar) =================
    suspend fun textTool(kind: String, text: String, option: String): String {
        if (!inited) throw IllegalStateException("not_inited")
        if (EmergencyLock.isLocked(app)) throw IllegalStateException("locked")
        val safe = LeakGuard.prepare(app, text, "ক্লিপবোর্ড") ?: throw IllegalStateException("leak")
        val lang = MaxPrefs.lang(app)
        val task = when (kind) {
            "translate" -> "Translate the text into $option."
            "summarize" -> "Summarize the text in ${lang.promptName}. Style: $option (short = one sentence; medium = a short paragraph; bullets = 3-5 plain lines)."
            "rewrite" -> "Rewrite the text with a $option tone, keeping its language and meaning."
            "explain" -> "Explain the text in simple ${lang.promptName}, and give the meaning of difficult words."
            "grammar" -> "Fix grammar, spelling and punctuation, keeping the same language. After the corrected text add one line starting with 'Changes:' listing what changed."
            else -> "Process the text."
        }
        val system = "You are Max's text tool. $task Output ONLY the result, no preface, no quotes."
        val res = router.chat(LlmRequest(system, listOf(LlmMessage("user", safe)), ModelTier.BALANCED, false, 1000))
        return res.text.trim()
    }

    // ================= ভাষা অনুযায়ী ত্রুটির বার্তা =================
    private fun errText(code: String): String {
        val l = MaxPrefs.lang(app)
        val key = code.substringBefore(":"); val arg = code.substringAfter(":", "")
        fun pick(bn: String, en: String, hi: String) = arrayOf(bn, en, hi)[l.ordinal]
        return when (key) {
            "locked" -> S.t(l, "locked")
            "a11y" -> S.t(l, "need_a11y")
            "perm" -> pick("পারমিশন দেওয়া নেই মাস্টার।", "A permission is missing, Master.", "अनुमति नहीं है मास्टर।")
            "no_app" -> pick("$arg অ্যাপটা খুঁজে পাইনি মাস্টার।", "I couldn't find $arg, Master.", "$arg ऐप नहीं मिला मास्टर।")
            "no_number" -> pick("$arg এর নম্বর পাইনি মাস্টার।", "I couldn't find a number for $arg, Master.", "$arg का नंबर नहीं मिला मास्टर।")
            "no_wa" -> pick("হোয়াটসঅ্যাপ ইনস্টল নেই মাস্টার।", "WhatsApp isn't installed, Master.", "व्हाट्सऐप इंस्टॉल नहीं है मास्टर।")
            "no_fb" -> pick("ফেসবুক ইনস্টল নেই মাস্টার।", "Facebook isn't installed, Master.", "फेसबुक इंस्टॉल नहीं है मास्टर।")
            "send_failed" -> pick("মেসেজ লেখা আছে, কিন্তু সেন্ড চাপতে পারিনি মাস্টার।", "The message is typed but I couldn't press send, Master.", "मैसेज लिखा है, पर सेंड नहीं दबा सका मास्टर।")
            "post_failed" -> pick("পোস্ট সম্পূর্ণ করতে পারিনি মাস্টার।", "I couldn't finish the post, Master.", "पोस्ट पूरी नहीं कर सका मास्टर।")
            "unsupported" -> pick("এই কাজটা আমি এখনো পারি না মাস্টার।", "I can't do that yet, Master.", "यह काम मैं अभी नहीं कर सकता मास्टर।")
            else -> S.t(l, "tool_failed")
        }
    }
}
