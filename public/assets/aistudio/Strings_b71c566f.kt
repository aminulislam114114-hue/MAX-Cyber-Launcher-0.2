package com.cyberos.nexuslauncher.max

import android.content.Context

/** Max-এর নিজের স্থির বার্তা (AI ছাড়া) — নির্বাচিত ভাষায় */
object S {
    private val T: Map<String, Array<String>> = mapOf(
        "no_keys" to arrayOf(
            "কোনো API key বসানো নেই মাস্টার। Settings থেকে key যোগ করুন।",
            "No API key is set, Master. Please add one in Settings.",
            "कोई API key नहीं है मास्टर। Settings में key जोड़ें।"),
        "all_exhausted" to arrayOf(
            "সব key-র ক্রেডিট বা লিমিট শেষ মাস্টার। এখন শুধু ফোনের সাধারণ কাজ করতে পারব।",
            "All keys are out of credit or limit, Master. I can only do basic phone tasks now.",
            "सभी key का क्रेडिट या लिमिट खत्म है मास्टर। अब सिर्फ़ फ़ोन के साधारण काम कर सकता हूँ।"),
        "net_err" to arrayOf(
            "ইন্টারনেটে সমস্যা হচ্ছে মাস্টার, একটু পরে বলুন।",
            "There is a connection problem, Master. Please try again shortly.",
            "इंटरनेट में दिक्कत है मास्टर, थोड़ी देर बाद कहें।"),
        "locked" to arrayOf(
            "ইমার্জেন্সি লক চালু আছে মাস্টার। আগে আনলক করুন।",
            "Emergency lock is on, Master. Unlock first.",
            "इमरजेंसी लॉक चालू है मास्टर। पहले अनलॉक करें।"),
        "cancelled" to arrayOf("ঠিক আছে, বাতিল করলাম।", "Cancelled.", "ठीक है, रद्द किया।"),
        "on_it" to arrayOf("ঠিক আছে মাস্টার, করছি।", "On it, Master.", "ठीक है मास्टर, कर रहा हूँ।"),
        "yes_no" to arrayOf("হ্যাঁ নাকি না, মাস্টার?", "Yes or no, Master?", "हाँ या ना, मास्टर?"),
        "perm_denied" to arrayOf(
            "এই কাজের অনুমতি এই এজেন্টকে দেওয়া নেই মাস্টার।",
            "This agent has no permission for that task, Master.",
            "इस एजेंट को इस काम की अनुमति नहीं है मास्टर।"),
        "stopped" to arrayOf("থেমে গেছি মাস্টার।", "Stopped, Master.", "रुक गया मास्टर।"),
        "mode_friendly" to arrayOf("ঠিক আছে, এখন আড্ডার মুডে!", "Alright, friendly mode on!", "ठीक है, अब दोस्ताना मोड!"),
        "mode_assistant" to arrayOf("অ্যাসিস্ট্যান্ট মোড চালু হয়েছে মাস্টার।", "Assistant mode is on, Master.", "असिस्टेंट मोड चालू है मास्टर।"),
        "bubble_on" to arrayOf("বাবল দেখাচ্ছি মাস্টার।", "Showing the bubble, Master.", "बबल दिखा रहा हूँ मास्टर।"),
        "bubble_off" to arrayOf("বাবল লুকালাম মাস্টার।", "Bubble hidden, Master.", "बबल छिपा दिया मास्टर।"),
        "emergency_on" to arrayOf(
            "ইমার্জেন্সি লক চালু। সব এজেন্ট ও অটোমেশন বন্ধ।",
            "Emergency lock on. All agents and automation are stopped.",
            "इमरजेंसी लॉक चालू। सभी एजेंट और ऑटोमेशन बंद।"),
        "switched" to arrayOf(
            "মাস্টার, এখন %s দিয়ে চলছি।", "Master, I'm now running on %s.", "मास्टर, अब %s पर चल रहा हूँ।"),
        "screen_blocked" to arrayOf(
            "এই স্ক্রিন সংবেদনশীল (পাসওয়ার্ড/ব্যাংকিং), তাই দেখছি না মাস্টার।",
            "This screen looks sensitive (password/banking), so I won't look, Master.",
            "यह स्क्रीन संवेदनशील है (पासवर्ड/बैंकिंग), इसलिए नहीं देख रहा मास्टर।"),
        "need_a11y" to arrayOf(
            "অ্যাক্সেসিবিলিটি সার্ভিস চালু করুন মাস্টার।",
            "Please enable the accessibility service, Master.",
            "एक्सेसिबिलिटी सर्विस चालू करें मास्टर।"),
        "silent_end" to arrayOf(
            "আমি এখানেই আছি মাস্টার, দরকার হলে ডাকবেন।",
            "I'm right here, Master. Call me when needed.",
            "मैं यहीं हूँ मास्टर, ज़रूरत हो तो बुलाइए।"),
        "auth_failed" to arrayOf(
            "যাচাই হয়নি, তাই কাজটা করিনি মাস্টার।",
            "Verification failed, so I didn't do it, Master.",
            "सत्यापन नहीं हुआ, इसलिए काम नहीं किया मास्टर।"),
        "leak_blocked" to arrayOf(
            "এতে ব্যক্তিগত তথ্য আছে (যেমন OTP/কার্ড), তাই বাইরে পাঠাইনি মাস্টার।",
            "That contains private data (like OTP/card), so I didn't send it out, Master.",
            "इसमें निजी जानकारी (जैसे OTP/कार्ड) है, इसलिए बाहर नहीं भेजी मास्टर।"),
        "premium_failed" to arrayOf(
            "প্রিমিয়াম ভয়েস কাজ করছে না, অফলাইন ভয়েসে চলছি মাস্টার।",
            "Premium voice isn't working; using the offline voice, Master.",
            "प्रीमियम आवाज़ काम नहीं कर रही; ऑफ़लाइन आवाज़ पर हूँ मास्टर।"),
        "tool_failed" to arrayOf("কাজটা করতে সমস্যা হয়েছে মাস্টার।", "That task ran into a problem, Master.", "काम में दिक्कत आई मास्टर।"),
        "greet" to arrayOf("বলুন মাস্টার।", "Yes, Master?", "बोलिए मास्टर।")
    )

    fun t(c: Context, key: String): String = t(MaxPrefs.lang(c), key)
    fun t(l: MaxLang, key: String): String = T[key]?.get(l.ordinal) ?: key
}
