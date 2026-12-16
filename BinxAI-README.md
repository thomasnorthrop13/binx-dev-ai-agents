# Binx AI setup

This ZIP contains the Binx AI app source: a FastAPI server, a browser chat page,
and an Android client. It does not contain a compiled APK or a deployed server.

## 1. Configure the OpenAI API key

Create a key at https://platform.openai.com/api-keys. Keep it on the server:

```sh
cp server/.env.example server/.env
```

Edit `server/.env` and set `OPENAI_API_KEY`. You can also set `OPENAI_MODEL` to
a model enabled for your API account. Never add the key to the Android app, web
page, ZIP, or a committed file. OpenAI API usage is billed separately.

## 2. Start the server and web app

From the extracted project directory:

```sh
python -m venv .venv
# Linux/macOS:
source .venv/bin/activate
# Windows PowerShell:
# .venv\Scripts\Activate.ps1
python -m pip install -r server/requirements.txt
uvicorn app.main:app --app-dir server --host 0.0.0.0 --port 8000
```

Open `http://localhost:8000` on the server itself. For access from other devices,
use a securely hosted HTTPS URL. The `/health` endpoint checks server status.
Without an API key the server returns demo replies.

## 3. Build and connect the Android app

Open the `android/` directory in Android Studio and let it sync the Gradle
project. Select **Build > Build Bundle(s) / APK(s) > Build APK(s)**. Android
Studio writes the debug APK under `android/app/build/outputs/apk/debug/`.

Launch Binx AI, tap **Server**, and enter the HTTPS base URL for the server
(without `/chat`). The Android app requires HTTPS for network requests.

The ZIP also includes `BinxAI-debug.apk`, an installable debug-signed build
created with the local Android packaging tools. It has a minimum Android API
level of 24 and targets API level 28. It is not release-signed; use Android
Studio and your own signing configuration for a production release.

## 4. Build the iPhone app

Open `ios/BinxAI.xcodeproj` on a Mac with Xcode. Select an iPhone simulator or
device, set your development team in **Signing & Capabilities**, and build/run
the **Binx AI** target.

The native iPhone app is iOS 16+ and stores the server base URL locally. Tap
**Server**, enter the HTTPS URL of the FastAPI deployment (without `/chat`),
then send a message.

The web app can also be installed from Safari: open the HTTPS server URL,
choose **Share > Add to Home Screen**. The web client includes iPhone safe-area
support and a standalone PWA manifest.

## Important limitations

This starter has no user authentication or rate limiting, and conversation
history is held in server memory. Do not expose it as a public service until
you add authentication, request quotas, abuse controls, and appropriate data
storage. The app currently provides chat only; it does not include project file
management, code execution, or a sandbox runner.
