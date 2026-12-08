# Face Guard ফিচার — MX Launcher

## এই ফিচারটা কী করে
ফোন আনলক হলে এবং প্রতি ৫-৩০ মিনিট (সেটিংসে নির্বাচনযোগ্য) পর পর সাইলেন্টলি front camera
দিয়ে একটা ফ্রেম নেয়, এনরোল করা মালিকের মুখের সাথে মিলায়, না মিললে ফোন অটো-লক করে দেয়।

## যা সবসময় Visible/Transparent থাকবে (বাধ্যতামূলক)
- ফিচার ON থাকলে status bar-এ একটা **ongoing notification** সবসময় দেখা যাবে, বন্ধ করা যাবে না
- Settings স্ক্রিনে স্পষ্ট ON/OFF টগল, কবে enroll হয়েছে, last check কখন ও কী ফলাফল হয়েছে — সব দেখা যাবে
- মালিক নিজে যেকোনো সময় Settings থেকে বন্ধ করতে পারবে

## ফাইল স্ট্রাকচার
```
faceguard/
├── FaceGuardPrefs.kt          — এনক্রিপ্টেড সেটিংস ও embedding storage
├── FaceEmbeddingUtil.kt       — TFLite দিয়ে face embedding বের করা ও তুলনা
├── SilentFaceCapture.kt       — CameraX দিয়ে ব্যাকগ্রাউন্ড capture + ML Kit face detect
├── FaceGuardService.kt        — Foreground Service (visible notification সহ)
├── FaceCheckScheduler.kt      — WorkManager দিয়ে পর্যায়ক্রমিক চেক শিডিউল
├── FaceGuardReceivers.kt      — Unlock event receiver + Device Admin receiver
├── EnrollmentActivity.kt      — মুখ রেজিস্ট্রেশন UI (Compose)
├── FaceGuardSettingsScreen.kt — Settings UI (Compose)
└── res/xml/face_guard_device_admin.xml
```

## সেটআপ ধাপ
1. `build_gradle_additions.txt`-এর dependency গুলো `app/build.gradle.kts`-এ যোগ করুন
2. `AndroidManifest_additions.xml`-এর অংশগুলো মূল Manifest-এ merge করুন
3. একটা ওপেন-সোর্স **MobileFaceNet `.tflite`** মডেল ডাউনলোড করে `app/src/main/assets/mobilefacenet.tflite` এ রাখুন
4. `ic_face_guard_shield` নামে একটা নোটিফিকেশন আইকন `res/drawable`-এ যোগ করুন
5. CYBER.OS SETTINGS-এর Security ট্যাবে `FaceGuardSettingsScreen()` Composable বসান

## পারমিশন প্রয়োজন
- CAMERA — মুখ ক্যাপচার করতে
- FOREGROUND_SERVICE / FOREGROUND_SERVICE_CAMERA — ব্যাকগ্রাউন্ডে ক্যামেরা অ্যাক্সেসের জন্য (Android 10+ বাধ্যতামূলক)
- Device Admin — `lockNow()` কল করার জন্য (enrollment-এর শেষে ইউজারকে explicit prompt দেখিয়ে অনুমতি নিতে হবে)

## টিউনিং টিপস
- `FaceEmbeddingUtil.MATCH_THRESHOLD` (বর্তমানে 0.62) বাড়ালে security কড়া হবে কিন্তু false-lock বাড়তে পারে, কমালে উল্টোটা
- কম আলোতে বা মুখ না পাওয়া গেলে চেক স্কিপ হয়ে যায় (false trigger এড়াতে) — এটা ইচ্ছাকৃত ডিজাইন সিদ্ধান্ত
