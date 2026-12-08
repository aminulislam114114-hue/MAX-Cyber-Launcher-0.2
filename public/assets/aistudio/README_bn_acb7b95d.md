# MAX AI Operating Assistant — মডিউল (Max + Face Guard)

> ⚠️ এই কোড আমি Android Studio/ফোনে কম্পাইল বা চালিয়ে দেখিনি। প্রথম বিল্ডে ছোটখাটো এরর আসতে পারে — এরর পাঠালে ঠিক করে দেব।

## ভেতরে কী আছে
- `max/` — Max assistant (নাম Max, সম্বোধন "মাস্টার", Jarvis-ধাঁচের গম্ভীর ভয়েস)
- `faceguard/` — ঠিক করা Face Guard (আগের zip-এর ফিক্সসহ; সেটা আলাদা করে আর বসাতে হবে না)
- `AndroidManifest_additions.xml`, `build_gradle_additions.txt`, `res/`

## ফিচার ↔ ফাইল
| ফিচার | ফাইল |
|---|---|
| কথোপকথন (শোনা→ভাবা→বলা→শোনা), বাংলা/English/हिन्दी, উত্তর সবসময় নির্বাচিত ভাষায় | `MaxController`, `VoiceIO`, `Persona`, `Strings` |
| Friendly / Assistant মোড (Settings + কথায়) | `Persona`, `MaxController.handleLocal` |
| Claude → Gemini অটো ফলব্যাক, একাধিক key ঘোরানো, মডেল Fast/Balanced/Smart, web search | `LlmClient`, `KeyVault` |
| ফ্রি অফলাইন ভয়েস + ১১টা ElevenLabs ভয়েস, বাছাই/প্রিভিউ/নাম বদল/নতুন আইডি | `VoiceIO` (`VoiceStore`, `ElevenTts`) |
| "Hey Max" (Porcupine), গেম মোড টগল | `WakeWord` |
| ভাসমান বাবল: টেনে সরানো, কিনারায় লাগা, ✕ এ ফেলে লুকানো, ছোট চ্যাট | `BubbleService` |
| ৫+১ এজেন্ট (Research/Study/Phone/Writing/Creative/Security), নিয়ম-ভিত্তিক বাছাই, এজেন্ট-ভিত্তিক অনুমতি | `Agents` |
| কমন কন্ট্রোল: Task Status, Pause/Stop, Retry, Save, Chat History | `TaskManager`, `MemoryStore`, `BubbleService` |
| Memory: তথ্য/ইতিহাস/সেভ করা/অন-অফ/মোছা (১৫. Secure Memory — যাচাই করে আনলক) | `MemoryStore`, `SettingsScreens2` |
| ক্লিপবোর্ড টুল: Translate/Summarize/Rewrite/Explain/Grammar (সিলেকশন মেনু + Share) | `Components.ClipboardActionsActivity` |
| স্ক্রিন শেয়ার (স্ন্যাপশট + লাইভ ওয়াচ) | `ScreenShare`, `MaxAccessibilityService` |
| Security Agent: Permission Audit, Link Warning, Privacy টিপস | `Security` (`PermissionAudit`, `LinkChecker`) |
| ১৬. Data Leak Detection | `LeakGuard` |
| ১৭. Session Manager | `SessionRegistry` + Security ট্যাব |
| ১৮. Emergency Lock (বাবল, নোটিফিকেশন, কুইক টাইল, কণ্ঠ) | `EmergencyLock`, `Components` |
| ১৯. Secure Recovery (MAX PIN, রিকভারি কোড, এনক্রিপ্টেড ব্যাকআপ) | `Recovery` |
| ২০. Security Incident Report | `IncidentLog` |
| Face Guard ↔ Max (চালু/বন্ধ/অবস্থা কথায়) | `FaceGuardBridge` |

## সেটআপ
1. `max/` ও `faceguard/` ফোল্ডার `app/src/main/java/com/cyberos/nexuslauncher/` এ রাখো। `res/` এর ফাইলগুলো তোমার `res/` এ মেশাও।
2. `build_gradle_additions.txt` এর dependency গুলো যোগ করো (সংস্করণ নিজে যাচাই করো)।
3. `AndroidManifest_additions.xml` মেশাও। তোমার আগের AccessibilityService থাকলে `MaxAccessibilityService`-এর মেথডগুলো সেটায় মিলিয়ে ওই `<service>` বাদ দাও।
4. `assets/`-এ রাখো: `mobilefacenet.tflite` (Face Guard), `hey_max.ppn` (Picovoice Console থেকে "Hey Max" বানিয়ে)।
5. `Theme.MX.Compose` না থাকলে: `<style name="Theme.MX.Compose" parent="android:Theme.Material.NoActionBar" />`
6. **Application.onCreate():**
   ```kotlin
   MaxController.init(this)
   FaceGuardWatcher.register(this)
   MaxController.onBoostRam = { /* তোমার RAM boost */ }
   ```
7. **লঞ্চারের মূল Activity (FragmentActivity বা ComponentActivity) onResume():**
   ```kotlin
   MaxController.onLauncherVisible(this)
   ```
8. **Orbit ring-এর মাইক আইকন:** আইকনের onClick-এ `MaxController.toggleVoice()`, অথবা `MaxHud(Modifier, size)` বসাও।
9. **Settings:** `startActivity(Intent(this, MaxSettingsActivity::class.java))`।
10. **API key:** অ্যাপ চালিয়ে Max Settings → AI → Keys এ বসাও (কোডে/GitHub-এ নয়)।
11. ফোনে: Accessibility → MAX চালু; "Display over other apps" অনুমতি; মাইক/কনট্যাক্ট/কল অনুমতি।

## আংশিক / তোমাকে করতে হবে
- **কণ্ঠ-চেনা (শুধু মালিকের কণ্ঠে সাড়া):** ইন্টারফেস ও নিয়ম আছে, কিন্তু বাস্তব ইঞ্জিন বসানো নেই (`NoSpeakerVerifier`)। Picovoice Eagle বা অন্য অন-ডিভাইস লাইব্রেরির ডকুমেন্টেশন দেখে `WakeWordService.verifier` এ বসাতে হবে। তার আগ পর্যন্ত wake word যে কারও কণ্ঠে চলবে, তবে **মেসেজ/কল/পোস্ট/লক/Face Guard বন্ধ করতে সবসময় আঙুলের ছাপ বা PIN লাগে**।
- **মডেলের নাম** (`MaxConfig.kt`): `claude-haiku-5-5 / sonnet-5-5 / opus-5-5`, Gemini `gemini-2.5-flash/pro`, ElevenLabs `eleven_multilingual_v2 / eleven_v3`। এগুলো বদলাতে পারে; কাজ না করলে ডকুমেন্টেশন দেখে বদলাও। **বাংলা কথা** সব ElevenLabs মডেলে ভালো নাও হতে পারে — প্রিভিউ করে দেখো।
- **Web search** Claude-এ কাজ না করলে (অ্যাকাউন্টে সক্রিয় না থাকলে) কোড নিজে সার্চ ছাড়া আবার চেষ্টা করে।
- Porcupine-এর API/সংস্করণ আমার জানা অনুযায়ী লেখা; সংস্করণ বদলালে মিলিয়ে নাও।
- তোমার **আগের AI agent bot-এর কোড আমি দেখিনি**। মেশানোর উপায়: ওই bot-এর API-কল জায়গায় `MaxController.submitText(text)` ব্যবহার করো, আর UI-তে `MaxHud`/বাবল বসাও। bot-এর কোড পাঠালে আমি নিজে মিলিয়ে দেব।

## Android-এর সীমাবদ্ধতা (কোড দিয়ে এড়ানো যায় না)
- রিবুটের পর মাইক ওয়েক সার্ভিস নিজে চালু হয় না (Android 14); লঞ্চার একবার সামনে এলে চালু হয়।
- গেম নিজে মাইক ধরলে (ভয়েস চ্যাট) Max-এর কান বন্ধ হতে পারে; গেমের শব্দে ভুল জাগতে পারে।
- সুরক্ষিত (FLAG_SECURE) স্ক্রিন, ব্যাংকিং অ্যাপ ও পাসওয়ার্ড ঘরে স্ক্রিন শেয়ার কাজ করে না (ইচ্ছাকৃত)।
- অনেক ফোনে (Xiaomi/Oppo/Vivo) ব্যাটারি "Unrestricted" ও "ওভারলে" অনুমতি আলাদা দিতে হয়।
- স্ক্রিনশট (`takeScreenshot`) Android 11+।
- Play Store-এ দিলে Accessibility ও overlay ব্যবহারের ঘোষণা/রিভিউ লাগবে; নিজের APK-তে সমস্যা নেই।
- API key ফোনে এনক্রিপ্টেড থাকে, তবু ফোন রুট করা হলে ঝুঁকি আছে। অন্যকে অ্যাপ দিলে সার্ভার-প্রক্সি ভালো।

## নিরাপত্তা-নকশার সারকথা
- মুখের ছাপ বা ছবি কখনো AI-তে যায় না; শুধু লেখা অবস্থা যায়।
- AI/ভয়েস সার্ভিসে যাওয়ার আগে OTP/কার্ড/পাসওয়ার্ড/key ঢাকা হয় (বা আটকানো হয়)।
- সংবেদনশীল কাজে ও মেমরি দেখতে মালিক-যাচাই। Emergency Lock চালু থাকলে কোনো কাজই চলে না।
- PIN ও রিকভারি কোড দুটোই হারালে এনক্রিপ্টেড মেমরি ফেরানো যায় না।
