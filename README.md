# Mella — Real-Time Ethiopian Marketplace (Android + Web + Separate Admin Portal)

Mella is now connected to **Firebase Firestore** and **Firebase Authentication (Google Sign-In)** so listings, favorites, chats, reviews, and moderation reports sync in real time across Android devices, the Web Storefront, and the separate Web Admin Portal.

## Connected Firebase Project
- **Project ID:** `diesel-nova-450412-f6`
- **Named Firestore Database ID:** `ai-studio-android-mella-4acf96fe-3d99-4879-8127-578fd2e3709e`
- **Auth Provider:** Google Sign-In (`CredentialManager` on Android, Google popup on Web)
- **Admin Account (Bootstrapped in `firestore.rules`):** `itsnz333@gmail.com` (verified Google email)

> **Important:** The Admin Console has been completely removed from the Android app's Profile and Settings screens. All admin controls live exclusively on the separate web portal (`web/admin.html`, served at `/admin`).

---

## Step-by-Step: Deploy Web Storefront, Admin Portal & Custom Firebase Domain

### 1. Install Firebase CLI (on your computer)
```bash
npm install -g firebase-tools
firebase login
```

### 2. Deploy Firestore Rules & Web App to Firebase Hosting
From the root folder of this repository:
```bash
firebase use diesel-nova-450412-f6
firebase deploy --only firestore:rules,hosting
```
After deployment, Firebase Hosting gives you live URLs immediately:
- **Web Storefront:** `https://diesel-nova-450412-f6.web.app`
- **Separate Admin Portal:** `https://diesel-nova-450412-f6.web.app/admin`

### 3. Connect Your Own Custom Domain
1. Open the **Firebase Console** → project `diesel-nova-450412-f6` → **Hosting**.
2. Click **Add custom domain** and enter your domain (e.g., `mella.et` or `market.yourdomain.com`).
3. Add the DNS TXT/A records Firebase displays at your domain registrar and wait for SSL provisioning.
4. Go to **Authentication → Settings → Authorized domains** and add your custom domain so Google Sign-In popups work on it.

### 4. (Optional) Register a Dedicated Web App Config
In **Firebase Console → Project Settings → Your apps → Add app (`</> Web`)**, register a web app and replace the `appId` inside `web/firebase-config.js` with the generated web `appId`.

### 5. Add More Admin Users
Sign in with `itsnz333@gmail.com` works automatically. To grant another Google user admin access:
1. Find their Firebase Auth **UID** in **Authentication → Users**.
2. In **Firestore Database → `ai-studio-android-mella-4acf96fe-3d99-4879-8127-578fd2e3709e`**, create a document at `/admins/<USER_UID>` with `{ "role": "admin" }`.

---

## Building the Android APK
1. Push your changes to GitHub.
2. Open your repo on GitHub → **Actions** tab → click the latest **Build Debug APK** run.
3. Under **Artifacts**, download **`Mella-debug-apk`**, unzip it, and install `app-debug.apk` on Android 6.0+ (`minSdk = 23`, using Firebase BoM `34.12.0`).

### Note on Google Sign-In & `google-services.json` in GitHub Actions
- Make sure `app/google-services.json` is included in your GitHub repository **or** add its full JSON contents as a GitHub Actions secret named **`GOOGLE_SERVICES_JSON`** (**Settings → Secrets and variables → Actions**). Without it, the Google Services plugin cannot generate `default_web_client_id`.
- Google Sign-In checks the signing certificate SHA-1 registered in Firebase. If your GitHub Actions workflow generates a temporary debug keystore, add its SHA-1 under **Firebase Console → Project Settings → Your apps → Android (`com.aistudio.mellamarket.etkqzm`) → Add fingerprint**.

---

## Local Firestore Security Rules Testing
```bash
firebase emulators:start --only firestore --project demo-no-project
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```
