# Mella 2.0 — Setup, Admin Console, GPS & APK Guide

## 1. How to Access the Real-Time Admin Console
1. Open **Mella**.
2. Tap your **Profile Avatar** (top-left of Home) **or** open the **Store** tab and tap the **Settings gear** icon (top-right).
3. Tap **Open Real-Time Admin Console**.

From the Admin Console you can manage listings and moderation reports in real time (changes reflect immediately across Home Discovery, Radar Map, Favorites, and Store):
- **Add new listing** via the violet `+` floating button.
- **Edit / Update any listing** (title, description, ETB price, category, condition, phone, photo, GPS coordinates, Featured badge, Verified badge, Live/Paused visibility).
- **Delete any listing** with confirmation dialog.
- **Quick-toggle Featured (`★`), Verified (`✓`), and Live/Paused** directly on each row.
- **Switch to Reports tab** to resolve, dismiss, or delete flagged listings.

## 2. How Automatic Real-Time GPS Works
- On startup, Mella requests location permission (`ACCESS_COARSE_LOCATION` / `ACCESS_FINE_LOCATION`).
- When granted, `LocationHelper` tracks real-time location updates via `FusedLocationProviderClient` and automatically recalculates distances on **Home Discovery**, **Radar Map**, and **Listing Detail**.
- When any user creates a new listing, Mella **automatically stamps the listing with the publisher's real-time GPS coordinates** (`locationSource = "gps"`) and resolves the nearest Ethiopian neighborhood label.
- **Property Privacy**: Listings under **Properties** automatically fuzz exact coordinates by ~350 meters so private home addresses stay protected while distance rings remain accurate.
- If GPS is denied or unavailable, Mella gracefully falls back to the manual Ethiopian city/sub-city picker (`Bole`, `Kazanchis`, `Piassa`, `Sarbet`, `Old Airport`, `CMC`, `Hawassa`, `Bahir Dar`, `Adama`, `Dire Dawa`).

## 3. How to Create the Android APK
### Option A: Directly in Google AI Studio
1. Open the **Settings / Export** menu in the top-right corner of the AI Studio workspace.
2. Select **Build APK** (for testing directly on Android phones) or **Build AAB** (for Google Play Store publishing).
3. Download and install the generated `.apk` on your Android device.

### Option B: Build Locally (Command Line or Android Studio)
1. Export the project ZIP or push it to GitHub.
2. Open the folder in **Android Studio** (or run from terminal with JDK 17+ and Android SDK installed):
   - Debug APK:
     ```bash
     ./gradlew assembleDebug
     ```
     Output: `app/build/outputs/apk/debug/app-debug.apk`
   - Release APK: configure your upload keystore (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) and run:
     ```bash
     ./gradlew assembleRelease
     ```

## 4. Firebase Database & Custom Domain Setup
Because the interactive Firebase setup confirmation dialog did not complete during this session, Mella currently persists all listings, favorites, chats, reviews, and moderation reports locally on-device with **Room + DataStore**.

To enable **multi-device cloud sync with Firebase Firestore & Google Sign-In**:
1. Open **Firebase Console** (`https://console.firebase.google.com`) and create/select a project.
2. Add an Android app with package name: **`com.aistudio.mellamarket.etkqzm`** and register your SHA-1 / SHA-256 signing fingerprints.
3. Download `google-services.json` into `app/google-services.json`.
4. Enable **Authentication → Google Sign-In** and add your **Authorized Domains** under *Authentication → Settings → Authorized domains*.
5. Create a **Firestore Database** and enable strict security rules enforcing ownership on user writes and admin allowlisting for moderation/admin CRUD.
6. **Custom Domain (Optional Web/Hosting)**: Under **Firebase Hosting → Add custom domain**, enter your domain (e.g., `mella.et` or `app.mella.et`) and add the displayed DNS `A`/`TXT` records at your domain registrar.

*(Alternatively, retry the AI Studio Firebase setup dialog whenever it is available to have Firestore and Google Sign-In provisioned automatically.)*
