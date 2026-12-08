package com.cyberos.nexuslauncher.max

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class MaxReply(
    val speech: String, val action: String?, val args: JSONObject, val confirm: Boolean,
    val end: Boolean, val look: Boolean, val remember: List<String>, val forget: List<String>, val raw: String
)

object Persona {

    fun system(c: Context, agent: AgentType, facts: List<String>, hasImage: Boolean): String {
        val lang = MaxPrefs.lang(c)
        val friendly = MaxPrefs.mode(c) == MaxMode.FRIENDLY
        val sb = StringBuilder()
        sb.append("You are Max, the AI Operating Assistant inside the MAX Android launcher. ")
        sb.append("Your voice is calm, polished and loyal. Address the user as \"${lang.honorific}\".\n")
        sb.append("LANGUAGE RULE: ALWAYS reply in ${lang.promptName}, no matter which language the user speaks. ")
        sb.append("Names, app names and brand words may stay in their original script.\n")
        if (friendly) {
            sb.append("STYLE: friendly mode — warm, casual, a little playful, like a good friend. Up to 5 short sentences. You may chat freely.\n")
        } else {
            sb.append("STYLE: assistant mode — professional and concise, max 2 short sentences unless the user asks for detail.\n")
        }
        sb.append("Your words are spoken aloud: no markdown, no emojis, no bullet symbols, no URLs read out letter by letter.\n")
        sb.append("Understand questions as deeply and answer as well as a top assistant would; never refuse normal requests.\n\n")
        sb.append(agent.addendum).append("\n\n")
        sb.append("Reply with ONE JSON object only, no code fences:\n")
        sb.append("{\"speech\":\"...\",\"action\":\"<name or none>\",\"args\":{},\"confirm\":false,\"end\":false,\"look\":false,\"remember\":[],\"forget\":[]}\n\n")
        if (agent.allowActions) {
            sb.append("ACTIONS (args):\n")
            sb.append("- open_app {name}  (English app name)\n- call {contact}\n- whatsapp_send {contact,text}\n- facebook_post {text}\n")
            sb.append("- set_alarm {hour(0-23),minute,label}\n- torch {on}\n- volume {direction: up|down|mute}\n- lock_screen {}\n- boost_ram {}\n")
            sb.append("- go_home {} | go_back {} | recents {}\n- scroll {direction: up|down|left|right}\n- web_search {query}\n")
            sb.append("- faceguard_status {} | faceguard_enable {} | faceguard_disable {} | faceguard_interval {minutes 5-30} | faceguard_check_now {} | faceguard_open {}\n")
            sb.append("- security_audit {} | check_link {url}\n")
            sb.append("- set_mode {mode: assistant|friendly} | set_language {lang: bn|en|hi} | bubble {show: true|false} | emergency_lock {}\n")
            sb.append("Use action \"none\" when no phone action is needed.\n")
            sb.append("confirm=true for call, whatsapp_send, facebook_post: then \"speech\" must ask for confirmation and repeat who/what text.\n")
            sb.append("For tool actions that return data (faceguard_status, security_audit, check_link) you will receive the result next; keep speech short now.\n")
        } else {
            sb.append("You cannot run phone actions in this role. Use action \"none\". If the user needs one, say the Phone Agent can do it.\n")
        }
        sb.append("look=true only if you need to see the user's screen to answer (a screenshot will be attached next).\n")
        sb.append("end=true when the conversation is finished or the action leaves the launcher.\n")
        if (hasImage) sb.append("A screenshot of the user's screen is attached to the last message. Describe or use only what is relevant.\n")
        sb.append("\nMEMORY: put durable facts about the owner worth keeping in \"remember\" (short sentences). Never remember passwords, OTP, card or ID numbers. ")
        sb.append("Put facts the user asked you to forget in \"forget\".\n")
        if (facts.isNotEmpty()) {
            sb.append("Known about the owner (may be outdated; use only when relevant):\n")
            facts.forEach { sb.append("- ").append(it).append("\n") }
        }
        return sb.toString()
    }

    fun parse(raw: String): MaxReply {
        val s = raw.indexOf('{')
        val e = raw.lastIndexOf('}')
        if (s < 0 || e <= s) {
            return MaxReply(raw.trim().take(600), null, JSONObject(), false, false, false, emptyList(), emptyList(), raw)
        }
        return try {
            val j = JSONObject(raw.substring(s, e + 1))
            val action = j.optString("action", "none").ifBlank { "none" }
            fun list(k: String): List<String> {
                val a = j.optJSONArray(k) ?: JSONArray()
                return (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() }
            }
            MaxReply(
                j.optString("speech", ""),
                if (action == "none") null else action,
                j.optJSONObject("args") ?: JSONObject(),
                j.optBoolean("confirm", false),
                j.optBoolean("end", false),
                j.optBoolean("look", false),
                list("remember"),
                list("forget"),
                raw
            )
        } catch (_: Exception) {
            MaxReply(raw.trim().take(600), null, JSONObject(), false, false, false, emptyList(), emptyList(), raw)
        }
    }
}
