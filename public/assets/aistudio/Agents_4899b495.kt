package com.cyberos.nexuslauncher.max

import android.content.Context

enum class AgentType(
    val id: String, val label: String, val defaultTier: ModelTier,
    val allowSearch: Boolean, val allowActions: Boolean, val addendum: String
) {
    ASSISTANT("assistant", "Max", ModelTier.BALANCED, true, true,
        "You are the general Max assistant. Handle everyday questions yourself and use phone actions when the user asks."),
    RESEARCH("research", "Research", ModelTier.SMART, true, false,
        "ROLE: Research Agent. Find current, accurate facts. Prefer recent reliable sources, mention uncertainty, keep the spoken answer short and give the key numbers."),
    STUDY("study", "Study", ModelTier.SMART, false, false,
        "ROLE: Study Agent. Explain step by step in simple words, give a small example, and offer a short quiz when useful."),
    PHONE("phone", "Phone", ModelTier.FAST, false, true,
        "ROLE: Phone Agent. Turn the request into the right phone action quickly. Be brief. Ask one short question only if a detail is missing."),
    WRITING("writing", "Writing", ModelTier.BALANCED, false, false,
        "ROLE: Writing Agent. Write or improve messages, emails, posts and letters. Put the finished text in 'speech' and keep the tone the user asks for."),
    CREATIVE("creative", "Creative", ModelTier.FAST, false, false,
        "ROLE: Creative Agent. Give imaginative stories, poems, captions, names and ideas with a fresh voice."),
    SECURITY("security", "Security", ModelTier.BALANCED, false, true,
        "ROLE: Security Agent. Help with privacy settings, app permission audits, suspicious links/messages and security tips. You are not an antivirus; never promise 100% safety. Use the security actions when relevant.");

    companion object {
        fun byId(id: String) = values().firstOrNull { it.id == id } ?: ASSISTANT
    }
}

object AgentPerms {
    val GROUPS = listOf("apps", "calls", "messages", "social", "system", "screen", "security", "faceguard")

    fun groupOf(action: String): String = when (action) {
        "open_app", "web_search", "go_home", "go_back", "recents", "scroll" -> "apps"
        "call" -> "calls"
        "whatsapp_send" -> "messages"
        "facebook_post" -> "social"
        "set_alarm", "torch", "volume", "lock_screen", "boost_ram" -> "system"
        "security_audit", "check_link" -> "security"
        "faceguard_status", "faceguard_enable", "faceguard_disable", "faceguard_interval",
        "faceguard_check_now", "faceguard_open" -> "faceguard"
        else -> "system"
    }

    fun defaultFor(agent: AgentType, group: String): Boolean = when (agent) {
        AgentType.ASSISTANT, AgentType.PHONE -> true
        AgentType.SECURITY -> group == "security" || group == "faceguard"
        else -> false
    }

    fun allowed(c: Context, agent: AgentType, group: String) =
        MaxPrefs.agentPerm(c, agent.id, group, defaultFor(agent, group))
}

object AgentRouter {
    private val research = listOf("খবর", "দাম", "রেট", "আজকের", "সার্চ", "খুঁজে", "news", "price", "latest", "today", "weather", "আবহাওয়া",
        "score", "खबर", "कीमत", "आज", "मौसम", "research", "রিসার্চ")
    private val study = listOf("বোঝাও", "পড়া", "কুইজ", "ব্যাখ্যা", "explain", "quiz", "teach", "homework", "solve", "অংক", "समझाओ", "पढ़ाई", "क्विज़", "study")
    private val writing = listOf("লেখো", "লিখে", "ইমেইল", "মেসেজ লেখ", "write", "draft", "email", "reply", "রিপ্লাই", "आवेदन", "लिखो", "application", "পোস্ট লিখ")
    private val creative = listOf("গল্প", "কবিতা", "ক্যাপশন", "আইডিয়া", "story", "poem", "caption", "idea", "joke", "কৌতুক", "कहानी", "कविता", "नाम দাও", "name for")
    private val phone = listOf("খোলো", "কল", "অ্যালার্ম", "টর্চ", "ভলিউম", "লক", "হোয়াটসঅ্যাপ", "ফেসবুক", "open ", "call ", "alarm", "torch", "flashlight",
        "volume", "lock", "whatsapp", "facebook", "खोलो", "कॉल", "अलार्म", "टॉर्च", "फेसबुक", "রাহুলকে", "scroll", "স্ক্রল")
    private val security = listOf("লিংক", "স্ক্যাম", "নিরাপদ", "পারমিশন", "প্রাইভেসি", "permission", "privacy", "security", "scam", "phishing", "link", "suspicious",
        "सुरक्षा", "लिंक", "स्कैम", "face guard", "faceguard", "ফেস গার্ড", "intruder", "ইনট্রুডার")

    private val forced = mapOf(
        "research agent" to AgentType.RESEARCH, "রিসার্চ এজেন্ট" to AgentType.RESEARCH,
        "study agent" to AgentType.STUDY, "স্টাডি এজেন্ট" to AgentType.STUDY,
        "phone agent" to AgentType.PHONE, "ফোন এজেন্ট" to AgentType.PHONE,
        "writing agent" to AgentType.WRITING, "রাইটিং এজেন্ট" to AgentType.WRITING,
        "creative agent" to AgentType.CREATIVE, "ক্রিয়েটিভ এজেন্ট" to AgentType.CREATIVE,
        "security agent" to AgentType.SECURITY, "সিকিউরিটি এজেন্ট" to AgentType.SECURITY
    )

    /** দ্রুত নিয়ম-ভিত্তিক বাছাই (AI কল ছাড়া, বিনা খরচে) */
    fun route(c: Context, text: String): AgentType {
        val t = text.lowercase()
        forced.entries.firstOrNull { t.contains(it.key) }?.let { if (MaxPrefs.agentEnabled(c, it.value.id)) return it.value }
        fun score(l: List<String>) = l.count { t.contains(it.lowercase()) }
        val scores = listOf(
            AgentType.SECURITY to score(security), AgentType.PHONE to score(phone),
            AgentType.WRITING to score(writing), AgentType.RESEARCH to score(research),
            AgentType.STUDY to score(study), AgentType.CREATIVE to score(creative)
        ).filter { it.second > 0 && MaxPrefs.agentEnabled(c, it.first.id) }
        return scores.maxByOrNull { it.second }?.first ?: AgentType.ASSISTANT
    }
}
