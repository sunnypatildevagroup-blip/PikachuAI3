# PikachuAI APK Build Guide (Hinglish)

Yeh guide bata hai ki PikachuAI Android project ka debug APK kaise banaya jata hai, aur GitHub Actions workflow kaisa kaam karta hai.

---

## 1. Project Setup (Gradle Wrapper)

Project mein Gradle wrapper add kiya gaya hai:

- `gradlew` — executable Gradle wrapper script
- `gradle-wrapper.properties` — Gradle version 8.2 ko specify karta hai

Kisi bhi machine par (JDK 17 + Android SDK hona chahiye) yeh run karein:

```sh
./gradlew assembleDebug
```

Iska matlab hai ki APK banane ke liye alag se Gradle install karne ki zaroorat nahi — wrapper apne aap sahi version download kar lega.

---

## 2. API Key Configuration (Hardcoded Nahi)

Security requirement ke hisaab se, API key **hardcoded nahi ki gayi**:

- `gradle.properties` mein `freellmApiKey` property rakhi hai
- `app/build.gradle.kts` mein `buildConfigField` use kiya hai, jisse `BuildConfig.FREELLM_API_KEY` generate hota hai compile time par
- `local.properties.example` file banayi hai — asli `local.properties` mein apni API key dalo aur `local.properties` ko `.gitignore` mein add kiya hai taake git mein commit na ho

**Local development ke liye:**

```sh
cp local.properties.example local.properties
# Ab local.properties mein apni asli API key likho
freellmApiKey=your_actual_api_key_here
```

API key kabhi bhi source code (.kt files) mein likhi nahi gayi.

---

## 3. Dependencies (OkHttp + Coroutines)

`app/build.gradle.kts` mein yeh dependencies add ki gayi hain:

- `com.squareup.okhttp3:okhttp:4.12.0` — FreeLLMAPI se connect karne ke liye HTTP client
- `com.squareup.okhttp3:logging-interceptor:4.12.0` — network logs dekhne ke liye
- `org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3` — async/streaming ke liye
- `com.google.code.gson:gson:2.10.1` — JSON parsing ke liye

---

## 4. Backend Integration (FreeLLMAPI)

Naye files banaye gaye hain:

### `app/src/main/kotlin/com/pikachuai/api/ApiModels.kt`

Request/Response data classes for FreeLLMAPI OpenAI-compatible endpoint:
- `ChatCompletionRequest` — POST /chat/completions ke liye
- `ChatCompletionResponse` — non-streaming response
- `ChatCompletionChunk` — SSE streaming chunks
- `ModelsResponse` — GET /models ke liye

### `app/src/main/kotlin/com/pikachuai/api/FreeLLMApiClient.kt`

API client jo yeh kaam karta hai:

1. **Streaming (SSE):** `streamChatCompletion()` — `stream: true` set karta hai, SSE events parse karta hai, `[DONE]` par band hota hai
2. **Non-streaming:** `chatCompletion()` — ek baar mein full response lata hai
3. **Models list:** `getModels()` — available models fetch karta hai
4. **Auth:** `Authorization: Bearer <apiKey>` header use karta hai

---

## 5. Chat Screen Update (Hinglish UI + Streaming + Error Handling)

`app/src/main/kotlin/com/pikachuai/ui/ChatScreen.kt` update kiya gaya hai:

- **Real API call:** Ab simulated `aiResponses.random()` ke bajaye asli FreeLLMAPI se response aata hai
- **Streaming:** AI ka response real-time mein type hota hai (chunk-by-chunk)
- **Loading indicator:** Jab response aa raha hota hai, typing indicator ("Pikachu soch raha hai...") dikhai deta hai
- **Error handling:** Agar koi error aata hai (network, invalid key, etc.) toh error banner dikhai deta hai
- **Conversation history:** Saare messages state mein store hote hain, LazyColumn mein list ke roop mein dikhte hain
- **Hinglish UI:** Sabhi text Hinglish mein hain ("Type a message...", "Send", "Arre! Error aaya:", "Pikachu soch raha hai...")
- **API key check:** Agar API key configure nahi hai toh warning banner dikhai deta hai

---

## 6. GitHub Actions (CI/CD)

`.github/workflows/android-ci.yml` banaya gaya hai:

- Trigger: `main` branch par push ya pull_request
- JDK 17 + Android SDK setup karta hai
- `./gradlew assembleDebug` run karta hai
- Debug APK ko artifact ke roop mein upload karta hai: `PikachuAI-debug-apk`
- Artifact 30 din tak available rehta hai

**APK download kaise karein:**

1. GitHub repository mein jaiye
2. **Actions** tab par click karein
3. Latest successful **Build Debug APK** workflow run select karein
4. Right sidebar mein **Artifacts** section mein jaiye
5. `PikachuAI-debug-apk` par click karke download karein

---

## 7. APK Build Karne Ke Steps (Local Machine Par)

Agar apne local machine par build karna chahte hain:

```sh
# 1. Clone repo
git clone <your-repo-url>
cd PikachuAI

# 2. JDK 17 install karein (agar nahi hai)

# 3. Android SDK install karein (Android Studio se)

# 4. local.properties banana
cp local.properties.example local.properties
# local.properties mein apni freellmApiKey add karein

# 5. Debug APK build karein
./gradlew assembleDebug

# 6. APK yahan milega:
# app/build/outputs/apk/debug/app-debug.apk
```

---

## 8. Baat Dhyan Rakhein

- APK **tabhi** kahi ja sakta hai jab GitHub Actions build successful ho — CI success hone ke baad hi artifact upload hoga
- API key kabhi bhi source code mein hardcode mat karna
- `local.properties` kabhi git commit mat karna (`.gitignore` mein hai)
- FreeLLMAPI ka base URL default `https://api.freellmapi.com/v1` hai, jo `BuildConfig.FREELLM_BASE_URL` se configurable hai

---

Yeh project ab APK build ke liye ready hai. GitHub push karne par automatic debug APK ban jayega aur download karne ke liye available hoga.
