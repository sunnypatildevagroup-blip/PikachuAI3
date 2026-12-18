# PikachuAI

Pikachu-themed AI chat Android app, **Kotlin + Jetpack Compose** mein likha gaya hai. UI strings Hinglish (Hindi + English) mein hain. Real AI responses ke liye **FreeLLMAPI** (OpenAI-compatible endpoint) se connect karta hai.

## Features

- Pikachu-yellow Compose UI
- Chat interface (bheje gaye / milne wale messages)
- Real FreeLLMAPI integration via `POST /chat/completions` (Bearer auth)
- **SSE streaming** — AI ka response real-time mein type hota hai
- Loading indicator ("Pikachu soch raha hai...")
- Error handling (error banner dikhta hai agar koi dikkat aaye)
- Conversation history (saare messages save rehte hain)
- Vector drawable assets (koi external image nahi chahiye)

## Project structure

```
PikachuAI/
├── .github/workflows/android-ci.yml   # GitHub Actions: debug APK build
├── .gitignore                          # local.properties ko ignore karta hai
├── gradle-wrapper.properties            # Gradle 8.2 wrapper config
├── gradlew                              # Gradle wrapper script
├── gradle.properties                    # JVM args + config (API key local.properties se aata hai)
├── local.properties.example             # Copy to local.properties, apni API key dalo
├── APK_BUILD_GUIDE.md                   # Hinglish mein build guide
├── settings.gradle.kts
├── build.gradle.kts
└── app/
    ├── build.gradle.kts
    ├── src/main/AndroidManifest.xml
    ├── src/main/kotlin/com/pikachuai/
    │   ├── MainActivity.kt              # Compose entry point
    │   ├── Message.kt                   # Message data class
    │   ├── api/
    │   │   ├── ApiModels.kt             # Request/Response data classes
    │   │   └── FreeLLMApiClient.kt      # OkHttp + SSE streaming client
    │   └── ui/
    │       ├── PikachuAIApp.kt          # Root Compose screen
    │       ├── ChatScreen.kt            # Chat UI + real AI streaming
    │       └── ui/theme/
    │           ├── Color.kt
    │           ├── Type.kt
    │           └── Theme.kt
    └── src/main/res/
        ├── drawable/
        │   └── ic_pikachu.xml           # Vector Pikachu icon
        ├── layout/
        └── values/
            ├── strings.xml              # Hinglish strings
            ├── colors.xml               # Pikachu theme colors
            └── themes.xml
```

## Security — API key kabhi hardcoded nahi

API key source code (.kt files) mein **nahi** likhi gayi:

1. `gradle.properties` mein `freellmApiKey` property rakhi hai
2. `app/build.gradle.kts` mein `buildConfigField("String", "FREELLM_API_KEY", ...)` se `BuildConfig.FREELLM_API_KEY` compile time par generate hota hai
3. Asli key `local.properties` mein hoti hai, jo `.gitignore` mein hai → kabhi git commit nahi hogi

**Local setup:**

```sh
cd PikachuAI
cp local.properties.example local.properties
# Ab local.properties mein apni asli FreeLLMAPI API key likho:
#   freellmApiKey=your_actual_api_key_here
```

## Requirements

- Android Studio (Giraffe ya naya)
- Android SDK: compileSdk 34 / targetSdk 34
- JDK 17
- minSdk 24

## Kaise build karein (local machine par)

```sh
# 1. Clone repo
git clone https://github.com/tashfeenahmed/freellmapi.git
cd freellmapi/PikachuAI

# 2. local.properties banana
cp local.properties.example local.properties
# local.properties mein apni freellmApiKey add karein

# 3. Debug APK build karein
./gradlew assembleDebug

# 4. APK yahan milega:
# app/build/outputs/apk/debug/app-debug.apk
```

## GitHub Actions (CI)

`main` branch par push ya pull_request hone par `.github/workflows/android-ci.yml` chalta hai:

- JDK 17 + Android SDK setup
- `./gradlew assembleDebug` run karta hai
- Debug APK ko artifact `PikachuAI-debug-apk` ke roop mein upload karta hai (30 din tak available)

**APK download kaise karein:** GitHub Actions tab → latest successful "Build Debug APK" run → Artifacts section → `PikachuAI-debug-apk` download karein. APK **tabhi** available hoga jab build successful ho.

## Note

Is environment mein Java / Kotlin / Android SDK nahi hai, isliye yahan compile nahi ho payega. Kisi doosri machine par Android Studio install karke build karein.

Built with ⚡ for PikachuAI.
