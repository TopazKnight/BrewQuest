# BrewQuest

Gamified cafe & matcha passport Android app with an AI Barista assistant, built with Kotlin, XML Views (Material 3 + ViewBinding), and a Vercel-ready Node.js Gemini proxy.

## Repository Structure

- `android-app/` — Native Android Studio project (`com.brewquest.app`, `minSdk = 24`, `compileSdk = 36`, `targetSdk = 36`, JDK 17).
- `ai-proxy/` — Serverless Node.js ESM proxy (`/api/barista`, `/api/report`) with payload validation, per-IP sliding-window rate limiting, optional App Integrity hook, moderation, and strict JSON output.
- `docs/privacy-policy.html` — Standalone Privacy Policy ready for GitHub Pages.
- `deliverables/` — Placeholder folders (`apk/`, `poster/`, `demo/`) for final submission artifacts.

## Syllabus Architecture Mapping

1. **OOP & MVVM**: `data/model`, `data/local`, `data/remote`, `data/repository`, `location`, and `ui` packages.
2. **User Input**: `TasteQuizActivity` (matcha/coffee chips, vibe chips, sweetness slider, IDR budget validation) + check-in tasting note dialog.
3. **Intents**: Explicit `Intent` passing `Parcelable` `Cafe` to `CafeDetailActivity`; Implicit `Intent` for Google Maps (`geo:` with `https:` fallback), sharing milestones (`ACTION_SEND`), and opening Privacy Policy (`ACTION_VIEW`).
4. **RecyclerView & Adapters**: `CafeAdapter`, `StampGridAdapter` (2-column grid), and `ChatAdapter` (multi-view-type user vs AI cards).
5. **SharedPreferences & Files**: `TastePrefsManager` (taste profile, streak, onboarding, debug-only demo toggle) and `PassportFileStore` (JSON stamps + `.txt` visit log export in `context.filesDir`).
6. **Location Services**: `LocationHelper` (`FusedLocationProviderClient`), `DistanceCalculator` (Haversine), and `StampUnlockRule` (200m radius).
7. **Client-Server & AI**: Retrofit + Gson (`BuildConfig.API_BASE_URL`) with offline `OfflineBaristaRecommender` fallback.

## Play Store Compliance Checklist

- **Edge-to-Edge (Android 15/16)**: `enableEdgeToEdge()` + `ViewCompat.setOnApplyWindowInsetsListener` in all Activities.
- **Release R8 / ProGuard**: `isMinifyEnabled = true`, `isShrinkResources = true`, and `proguard-rules.pro` preserving Retrofit interfaces, Gson models, and `Parcelable` `CREATOR`s.
- **Foreground-Only Location**: Manifest requests only `INTERNET`, `ACCESS_COARSE_LOCATION`, `ACCESS_FINE_LOCATION` (no background location). Denied permissions show a non-blocking banner.
- **Debug-Only Demo Mode**: GPS override is gated behind `BuildConfig.DEBUG` in `TastePrefsManager`, `StampUnlockRule`, and `PassportFragment`.
- **AI Policy & Transparency**: Every AI bubble displays `"AI-generated suggestion"` and an inline Flag/Report button posting anonymized `{ messageId, reason, timestamp }` to `POST /api/report`. `PassportFragment` includes an **About & Privacy** section with a **Clear Local Data** action.

## Build & Run

### 1. Android App (`android-app/`)

> Note: `gradle-wrapper.jar` is not committed. Open `android-app/` in Android Studio (which hydrates the Gradle wrapper automatically) or run `gradle wrapper` locally with Gradle 8.11.1+ and JDK 17.

1. Ensure **JDK 17** and **Android SDK Platform 36** are installed.
2. Optional release signing: create `android-app/keystore.properties` (gitignored):
   ```properties
   storeFile=path/to/release.jks
   storePassword=your_store_password
   keyAlias=your_key_alias
   keyPassword=your_key_password
   ```
3. Optional custom backend URL in `android-app/gradle.properties`:
   ```properties
   BREWQUEST_API_BASE_URL=https://your-vercel-app.vercel.app/
   ```
4. Build & test:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```

### 2. AI Proxy (`ai-proxy/`)

Zero external npm dependencies (Node 18+ ESM).

```bash
cd ai-proxy
cp .env.example .env
# Set GEMINI_API_KEY in .env
npm test
```

Deploy to Vercel from `ai-proxy/` and configure `GEMINI_API_KEY` (and `ENFORCE_APP_INTEGRITY=true` for production) in Vercel Environment Variables.

### 3. Privacy Policy (`docs/privacy-policy.html`)

Enable GitHub Pages on `/docs` (main branch) and set `PRIVACY_POLICY_URL` in `android-app/app/build.gradle.kts` to your published URL.
