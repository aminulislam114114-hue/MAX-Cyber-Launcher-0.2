# MX Launcher - Solo Leveling প্রিমিয়াম থিম

থিমের নাম: **Solo Leveling** | আনলক কোড: **1**
প্যাকেজ: `com.cyberos.nexuslauncher`

## ফাইল কোথায় বসাবেন
| এই ফোল্ডার | প্রজেক্টে এখানে কপি করুন |
|---|---|
| `res/drawable-nodpi/*.webp` (৮টা ছবি) | `app/src/main/res/drawable-nodpi/` |
| `kotlin/com/cyberos/nexuslauncher/theme/*.kt` (৫টা ফাইল) | `app/src/main/java/com/cyberos/nexuslauncher/theme/` |

## কোন ছবি কোন জায়গায়
| জায়গা | ছবি | ThemeAssets ফিল্ড |
|---|---|---|
| হোম: চার্জিং উইজেট (উপরে ডানে) | sl_charging_bg | chargingWidgetBg |
| হোম: আবহাওয়া উইজেট (উপরে বামে) | sl_weather_bg | weatherWidgetBg |
| সার্চ স্ক্রিন: Search Applications বার | sl_search_logo | searchBarLogo |
| সার্চ স্ক্রিন: Recently Searched কার্ড | sl_recent_card_bg | recentSearchedBg |
| সার্চ স্ক্রিন: Newly Installed Apps কার্ড | sl_newapps_card_bg | newlyInstalledBg |
| হোম: Assistive Touch আইকন | sl_assistive_icon | assistiveTouchIcon |
| হোম: AI Flow আইকন | sl_ai_flow_icon | aiFlowIcon |
| অ্যাপ ড্রয়ার: পুরো ব্যাকগ্রাউন্ড | sl_drawer_bg | drawerBackground |

## ইন্টিগ্রেশন (৪ ধাপ)

আপনার বর্তমান Composable-গুলোর নাম আমার জানা নেই, তাই নিচের `...` জায়গায় আপনার আগের কোড রাখবেন।
ডিফল্ট থিমে সব ছবি `null`, তাই আপনার আগের ডিজাইন হুবহু একই থাকবে।

### ১. পুরো লঞ্চার একবার মুড়ে দিন (MainActivity)
```kotlin
setContent {
    val themeManager = remember { PremiumThemeManager.get(applicationContext) }
    LauncherThemeProvider(themeManager) {
        // আপনার আগের পুরো লঞ্চার UI
    }
}
```

### ২. হোম স্ক্রিন
```kotlin
val t = LocalThemeAssets.current

// চার্জিং উইজেট
ThemedSurface(bg = t.chargingWidgetBg, shape = RoundedCornerShape(12.dp),
              borderColor = Color(0xFF00E676)) {
    ChargingWidget()          // আপনার আগের উইজেট
}

// আবহাওয়া উইজেট
ThemedSurface(bg = t.weatherWidgetBg, shape = RoundedCornerShape(12.dp)) {
    WeatherWidget()           // আপনার আগের উইজেট
}

// Assistive Touch
ThemedCircleIcon(icon = t.assistiveTouchIcon, onClick = { /* আগের ক্লিক */ },
                 modifier = yourDragModifier) {
    OldAssistiveTouchIcon()   // আগের আইকন (ডিফল্ট থিমে এটাই দেখাবে)
}

// AI Flow
ThemedCircleIcon(icon = t.aiFlowIcon, onClick = { /* আগের ক্লিক */ }) {
    OldAiFlowIcon()
}
```

### ৩. সার্চ স্ক্রিন
```kotlin
val t = LocalThemeAssets.current

// সার্চ বার: লোগো ব্যাকগ্রাউন্ডে, টাইপ শুরু করলে ঝাপসা হয়ে যাবে
ThemedSurface(bg = t.searchBarLogo, shape = RoundedCornerShape(28.dp),
              contentScale = ContentScale.Fit, scrimAlpha = 0.1f,
              imageAlpha = if (query.isEmpty()) 0.9f else 0.15f) {
    SearchField(
        placeholder = if (t.searchBarLogo != null) "" else "SEARCH APPLICATIONS"
    )
}

ThemedSurface(bg = t.recentSearchedBg, shape = RoundedCornerShape(16.dp)) {
    RecentSearchedCard()
}
ThemedSurface(bg = t.newlyInstalledBg, shape = RoundedCornerShape(16.dp)) {
    NewlyInstalledCard()
}
```

### ৪. অ্যাপ ড্রয়ার
```kotlin
ThemedScreenBackground(bg = LocalThemeAssets.current.drawerBackground,
                       modifier = Modifier.fillMaxSize()) {
    AppDrawerContent()        // আপনার আগের ড্রয়ার
}
```

## থিম বদলানো ও কোড দিয়ে আনলক
সেটিংস (হোমের গিয়ার আইকন) থেকে এই স্ক্রিন খুলুন:
```kotlin
ThemeStoreScreen(manager = themeManager, onBack = { /* হোমে ফিরুন */ })
```
Solo Leveling কার্ডে **UNLOCK** চাপুন, কোড `1` দিন, থিম সাথে সাথে চালু হয়ে যাবে।
আনলক ও বাছাই করা থিম অ্যাপ বন্ধ করলেও সেভ থাকে।

## জানা দরকার
- কোড অ্যাপের ভেতরেই লেখা (`ThemeCatalog.SoloLeveling.unlockCode`), তাই এটা শুধু সাধারণ আনলক। আসল পেইড সিস্টেম লাগলে Google Play Billing বা সার্ভার ভেরিফিকেশন লাগবে।
- কোডগুলো আমি এখানে বিল্ড বা রান করে দেখতে পারিনি (এখানে Android SDK নেই)। Android Studio-তে সিঙ্ক করলে কোনো এরর এলে এরর মেসেজটা পাঠাবেন, ঠিক করে দেব।
- Compose Material 3 আর `androidx.compose.foundation/animation` লাগবে, যেগুলো আপনার প্রজেক্টে আগে থেকেই আছে।
