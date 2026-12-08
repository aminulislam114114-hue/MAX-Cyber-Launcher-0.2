package com.cyberos.nexuslauncher.max

import android.content.Context

/**
 * বাইরের সার্ভিসে (Claude, Gemini, ElevenLabs) কিছু পাঠানোর আগে ব্যক্তিগত তথ্য ধরে।
 * ⚠️ প্যাটার্ন-ভিত্তিক — ১০০% নিখুঁত নয়, আর শুধু MAX নিজে যা পাঠায় তা আটকায়।
 */
object LeakGuard {
    data class Finding(val type: String)
    data class Result(val text: String, val findings: List<Finding>)

    private val cardRe = Regex("\\b(?:\\d[ -]?){13,19}\\b")
    private val keyRes = listOf(
        Regex("sk-ant-[A-Za-z0-9_\\-]{10,}"), Regex("AIza[0-9A-Za-z_\\-]{30,}"),
        Regex("sk_[a-fA-F0-9]{20,}"), Regex("(?i)(api[_ -]?key|secret|token)\\s*[:=]\\s*\\S{8,}")
    )
    private val otpRe = Regex("(?i)(otp|verification code|one[- ]time|ওটিপি|কোড|ओटीपी)\\D{0,15}(\\d{4,8})")
    private val pwRe = Regex("(?i)(password|passcode|পাসওয়ার্ড|पासवर्ड)\\s*(is|:|=|হলো|হল|है)?\\s*\\S+")
    private val idRe = Regex("(?i)(nid|national id|জাতীয় পরিচয়|aadhaar|আধার|passport|পাসপোর্ট)\\D{0,15}([A-Z0-9]{8,17})")
    private val aadhaarRe = Regex("\\b\\d{4}\\s\\d{4}\\s\\d{4}\\b")

    private fun luhn(digits: String): Boolean {
        var sum = 0; var alt = false
        for (i in digits.length - 1 downTo 0) {
            var n = digits[i] - '0'
            if (alt) { n *= 2; if (n > 9) n -= 9 }
            sum += n; alt = !alt
        }
        return sum % 10 == 0
    }

    fun scan(text: String): Result {
        val found = LinkedHashSet<String>()
        var out = text
        out = cardRe.replace(out) { m ->
            val d = m.value.filter { it.isDigit() }
            if (d.length in 13..19 && luhn(d)) { found.add("card"); "[REDACTED:card]" } else m.value
        }
        keyRes.forEach { re -> out = re.replace(out) { found.add("api_key"); "[REDACTED:key]" } }
        out = otpRe.replace(out) { m -> found.add("otp"); m.value.replace(m.groupValues[2], "[REDACTED:otp]") }
        out = pwRe.replace(out) { found.add("password"); "[REDACTED:password]" }
        out = idRe.replace(out) { m -> found.add("id_number"); m.value.replace(m.groupValues[2], "[REDACTED:id]") }
        out = aadhaarRe.replace(out) { found.add("id_number"); "[REDACTED:id]" }
        return Result(out, found.map { Finding(it) })
    }

    /** ব্যাংকিং/ওয়ালেট ধরনের অ্যাপে স্ক্রিন শেয়ার করা হয় না */
    fun isSensitivePackage(pkg: String?): Boolean {
        val p = pkg?.lowercase() ?: return false
        return listOf("bank", "bkash", "nagad", "rocket", "wallet", "paytm", "phonepe", "gpay", "upi", "paypal",
            "passwordmanager", "authenticator", "keepass", "bitwarden", "lastpass").any { p.contains(it) }
    }

    /** মোড অনুযায়ী বাইরে পাঠানোর লেখা ঠিক করে; null = পাঠানো যাবে না */
    fun prepare(c: Context, text: String, source: String): String? {
        val mode = MaxPrefs.leakMode(c)
        if (mode == "off") return text
        val r = scan(text)
        if (r.findings.isEmpty()) return text
        val kinds = r.findings.joinToString { it.type }
        return if (mode == "block") {
            IncidentLog.add(c, "leak_blocked", 2, "ব্যক্তিগত তথ্য ($kinds) $source থেকে বাইরে যাচ্ছিল",
                "কিছু পাঠানো হয়নি", "পাঠানো বন্ধ করা হয়েছে")
            null
        } else {
            IncidentLog.add(c, "leak_masked", 1, "ব্যক্তিগত তথ্য ($kinds) $source-এ পাওয়া গেছে",
                "তথ্য ঢেকে পাঠানো হয়েছে", "মাস্ক করা হয়েছে")
            r.text
        }
    }
}
