# TrayBend

Cable tray fabrication and EMT/IMC/RMC/PVC conduit bending calculator for Android, built with Kotlin & Jetpack Compose.

Created by **CY**.

## Getting a Test APK from GitHub

Once this project is pushed to your GitHub repository, **GitHub Actions** automatically builds a phone-installable APK on every push to `main` (or whenever you run the workflow manually).

### 1. Push to GitHub
- **From Google AI Studio:** Use the **Push to GitHub** option in the project menu to connect or create your GitHub repository.
- **Or via Git CLI:**
  ```bash
  git init
  git add .
  git commit -m "Initial TrayBend commit"
  git branch -M main
  git remote add origin https://github.com/<your-username>/<your-repo>.git
  git push -u origin main
  ```

### 2. Download & Install the APK on Your Phone
1. Open your GitHub repository on your Android phone (or desktop) and tap **Releases** -> **TrayBend Latest Test APK** (or open the **Actions** tab -> latest **Build Test APK** run -> **TrayBend-debug-apk** artifact).
2. Download **`TrayBend-debug.apk`**.
3. Tap the downloaded APK on your phone and allow **Install unknown apps** for your browser/files app when prompted.

> **Note:** If you trigger builds manually, go to **Actions** -> **Build Test APK** -> **Run workflow**.

## Building a Google Play Release (AAB)
To build a signed `.aab` for Google Play Console via GitHub Actions:
1. Add these repository secrets in **Settings -> Secrets and variables -> Actions**:
   - `UPLOAD_KEYSTORE_BASE64` (base64-encoded `.jks` upload keystore with alias `upload`)
   - `STORE_PASSWORD`
   - `KEY_PASSWORD`
2. Go to **Actions -> Build Play Store Release AAB -> Run workflow** to generate `TrayBend-release.aab` and `TrayBend-mapping.txt`.
