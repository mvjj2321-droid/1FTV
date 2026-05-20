# Oneflix TV — FireStick APK

A full-screen Android/WebView wrapper around the Oneflix TV web app,
built specifically for Amazon FireStick sideloading.

---

## Quick start — get the APK in 3 steps

### Step 1 — Push this repo to GitHub

```bash
git init
git add .
git commit -m "Initial Oneflix TV APK"
git remote add origin https://github.com/YOUR_USERNAME/oneflix-tv.git
git push -u origin main
```

### Step 2 — Wait ~3 minutes for the build

1. Open your repo on GitHub.
2. Click the **Actions** tab.
3. Click the latest run → wait for the green ✅.
4. Scroll down to **Artifacts** → click **oneflix-tv-release** to download the ZIP.
5. Unzip it — you'll have `oneflix-tv-release.apk`.

### Step 3 — Install on FireStick

**Enable sideloading on FireStick** (one-time setup):

1. FireStick Home → **Settings** → **My Fire TV** → **Developer Options**
2. Turn on **ADB Debugging** and **Install Unknown Apps**

**Install via ADB (same Wi-Fi network):**

```bash
# Find your FireStick IP:
# FireStick → Settings → My Fire TV → About → Network

adb connect 192.168.x.x:5555          # replace with your FireStick IP
adb install oneflix-tv-release.apk
```

**Or install via Downloader app (no PC needed):**

1. Install **Downloader** from the Fire TV app store.
2. Upload your APK to a free host (e.g. https://filebin.net) and copy the URL.
3. Open Downloader → enter the URL → it will download and install automatically.

After install, find **Oneflix TV** under **Your Apps & Channels**.

---

## Optional: sign with your own key (recommended for updates)

Signing with a consistent key means FireStick won't ask you to uninstall
before updating.

```bash
# 1. Generate a keystore (run once, keep the .jks file safe)
keytool -genkey -v \
  -keystore oneflix.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias oneflix

# 2. Base64-encode it
base64 -w 0 oneflix.jks      # Linux
base64 oneflix.jks            # macOS
```

Then in your GitHub repo → **Settings → Secrets → Actions**, add:

| Secret name      | Value                            |
|------------------|----------------------------------|
| `KEYSTORE_BASE64`| Output of the base64 command above |
| `STORE_PASSWORD` | Your keystore password           |
| `KEY_ALIAS`      | `oneflix`                        |
| `KEY_PASSWORD`   | Your key password                |

Push any commit to trigger a new build — it will use your key automatically.

---

## Updating the app

Just replace `app/src/main/assets/index.html` with your updated HTML file
and push.  GitHub Actions builds a new APK automatically.

```bash
cp ~/Downloads/index_new.html app/src/main/assets/index.html
git add app/src/main/assets/index.html
git commit -m "Update Oneflix TV app"
git push
```

---

## Project structure

```
oneflix-tv/
├── .github/workflows/build-apk.yml   ← CI build pipeline
├── app/
│   └── src/main/
│       ├── assets/index.html          ← YOUR web app (edit this)
│       ├── java/com/oneflix/tv/
│       │   └── MainActivity.java      ← WebView wrapper
│       ├── res/…                      ← icons, theme
│       └── AndroidManifest.xml
├── build.gradle
└── README.md
```

---

## Remote control mapping

| FireStick button | Action                     |
|------------------|----------------------------|
| D-pad            | Navigate between items     |
| OK / Select      | Confirm / click            |
| Back             | Go back / close modal      |
| Play/Pause       | Trigger active button      |
| Home             | Return to FireStick home   |
