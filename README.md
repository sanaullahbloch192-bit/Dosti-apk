# Dosti (دوستی) — Complete Android Source Code

**Tagline:** Connect. Share. Discover. Stay Together.  
**Stack:** Kotlin · Jetpack Compose · Material 3 · Firebase Auth (Google Sign-In) · Cloud Firestore · DataStore · Coil · AndroidKeyStore E2EE

---

## Project Structure (`src`)

```text
.
├── build.gradle.kts                 # Root Gradle configuration
├── settings.gradle.kts              # Project name ("Dosti") and modules
├── gradle/libs.versions.toml        # Version catalog
├── firebase.json                    # Firestore single-database emulator config
├── firebase-blueprint.json          # Firestore schema blueprint
├── firestore.rules                  # Hardened zero-trust security rules
├── firestore.test.js                # Security rules unit tests (port 8085)
└── app/
    ├── build.gradle.kts             # App dependencies & applicationId
    ├── google-services.json         # Provisioned Firebase config
    └── src/main/
        ├── AndroidManifest.xml      # Permissions & launcher setup
        ├── java/com/example/
        │   ├── MainActivity.kt                  # Edge-to-edge shell, live RTL/LTR, adaptive NavigationBar/Rail
        │   ├── crypto/
        │   │   └── E2eeCryptoManager.kt         # ECDH P-256 + HKDF-SHA256 + AES-256-GCM (AndroidKeyStore)
        │   ├── data/
        │   │   ├── DostiModels.kt               # Firestore data classes
        │   │   ├── DostiPreferences.kt          # DataStore (language, theme, accent, PIN hash)
        │   │   ├── DostiRepository.kt           # Real-time Firestore CRUD & snapshot flows
        │   │   └── FirestoreErrorHandler.kt     # Structured error logger
        │   └── ui/
        │       ├── AuthScreen.kt                # Credential Manager Google Sign-In
        │       ├── DostiStrings.kt              # English & Urdu UI copy
        │       ├── DostiViewModel.kt            # StateFlow orchestration & E2EE messaging
        │       ├── components/
        │       │   └── DostiComponents.kt       # NastaleeqText, PostCard, Reactions, ReportDialog
        │       ├── screens/
        │       │   ├── HomeFeedScreen.kt        # Feed, Stories, Create Post, Polls, Comments
        │       │   ├── ReelsScreen.kt           # VerticalPager Reels viewer & composer
        │       │   ├── FriendsScreen.kt         # Friend requests, Friends list, Follow, Discover
        │       │   ├── MessengerScreen.kt       # E2EE chats, Personal Vault, PIN lock, Timer
        │       │   ├── CommunitiesScreen.kt     # Groups, Public Pages, Events RSVP, Live info
        │       │   └── ProfileAndMenuScreen.kt  # Profile, Notifications, Search, Privacy, Owner Dashboard
        │       └── theme/
        │           ├── Color.kt
        │           ├── Theme.kt
        │           └── Type.kt                  # Bundled Noto Nastaliq Urdu + Outfit + Plus Jakarta Sans
        └── res/
            ├── drawable/                        # Adaptive icon foreground/background & illustrations
            ├── font/                            # noto_nastaliq_urdu.ttf, outfit.ttf, plus_jakarta_sans.ttf
            ├── mipmap-*/                        # Custom adaptive & round launcher icons
            └── values/
                ├── firebase_applet_config.xml   # Named Firestore database ID
                └── strings.xml
```

---

## How to Build the APK on Your Computer

1. Download this repository as a **ZIP** (from **GitHub → Code → Download ZIP** or **AI Studio → Settings → Export ZIP**) and extract it.
2. Open the extracted folder in **Android Studio**.
3. Wait for Gradle Sync to finish.
4. Go to **Build → Build Bundle(s) / APK(s) → Build APK(s)** (or run `./gradlew :app:assembleDebug` in the terminal).
5. The APK will be generated at:
   ```text
   app/build/outputs/apk/debug/app-debug.apk
   ```
6. Copy `app-debug.apk` to your Android phone and install it.

> **Note for Google Sign-In:** Register the SHA-1 and SHA-256 fingerprints of any custom release keystore in your Firebase Console (`Project Settings → Android app`) before distributing a signed release APK/AAB.

---

## Urdu Nastaleeq Font Note

Open-licensed **Noto Nastaliq Urdu** (`app/src/main/res/font/noto_nastaliq_urdu.ttf`) is bundled directly in the app so Urdu script displays in Nastaleeq on every device.

If you hold a license to **Jameel Noori Nastaleeq**:
1. Place the `.ttf` file at `app/src/main/res/font/jameel_noori_nastaleeq.ttf`.
2. Update `R.font.noto_nastaliq_urdu` to `R.font.jameel_noori_nastaleeq` in `app/src/main/java/com/example/ui/theme/Type.kt`.

---

## Optional Cloud Services (Firebase / Cloud Console)

Firestore Enterprise database and Google Sign-In are provisioned. To enable additional features in production, configure these in your Firebase or cloud console:
- **Email / Phone OTP Authentication:** Firebase Console → Authentication → Sign-in method.
- **Cross-device photo/video/voice hosting:** Firebase Storage or cloud object storage.
- **Push notifications:** Firebase Cloud Messaging (FCM).
- **Live video streaming:** Managed WebRTC/HLS provider (e.g., LiveKit, Mux, or Agora).

---

## Firestore Security Rules Testing

```bash
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```
