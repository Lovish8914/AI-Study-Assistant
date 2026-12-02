# Build the installable Android APK

The source package contains a GitHub Actions workflow that builds an **Android debug APK** on a hosted Linux computer. This is a reproducible build recipe, not a claim that an APK has already been compiled.

## Option A: GitHub Actions — no Android Studio required

1. Create a **private GitHub repository** (you may use the public option if you want to share this academic project).
2. Upload or push the **contents of the `AI_Study_Assistant_Source` folder** to the repository root, preserving the `.github/workflows` directory. The repository root must contain `android/`, `backend/`, and `.github/`.
3. Open **Actions** → **Build AI Study Assistant APK** → **Run workflow**. The workflow also starts automatically on a push that changes `android/`.
4. When the run finishes successfully, open the workflow run and download the artifact named **AI-Study-Assistant-debug-APK**.
5. Unzip the downloaded artifact to get **app-debug.apk**. Transfer this file to an Android 8.0+ phone and tap to install (allow installation from that source if Android asks).

GitHub Actions needs Internet access to download Gradle, Android SDK, and Maven dependencies. A compilation error may require fixing the source; the provided code has not been built in the current environment.

## Option B: Android Studio

Open `android/` as the project, use **JDK 17**, install **Android SDK Platform 35**, and sync with **Gradle 8.7**. The ZIP has `gradle-wrapper.properties` but not the wrapper JAR: you can use a locally installed Gradle 8.7 or generate the wrapper using `gradle wrapper --gradle-version 8.7` and then run `./gradlew :app:assembleDebug` (Windows: `gradlew.bat :app:assembleDebug`).

Once the build succeeds, the APK is at `android/app/build/outputs/apk/debug/app-debug.apk`.

## Important: the backend must be running

The APK is only the **Android frontend**. FastAPI, PostgreSQL/SQLite, the vector store, Sentence Transformers, and any LLM stay on the backend server. The APK **does not work fully offline**.

For testing on a phone and a computer using the **same trusted Wi-Fi**:

- Start the Python backend with `uvicorn app.main:app --host 0.0.0.0 --port 8000`, following the main `README.md` for dependencies and `.env`.
- Find the computer's LAN IPv4 address. For example, `192.168.1.123` (this is an example, not your real address).
- On the app's sign-in screen, enter `http://192.168.1.123:8000/` in the **API server URL** field before logging in. Ensure the PC firewall allows the connection.
- On an Android emulator, use `http://10.0.2.2:8000/` instead.
- HTTP is enabled in debug builds for local development. For a public installation, deploy the server with HTTPS and configure a proper release build; this debug APK is not production hardened.

**Privacy:** Do not publish backend `.env` secrets, stored student files, or authentication tokens to GitHub.
