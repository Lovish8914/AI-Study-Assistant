# Android module

Kotlin + XML + MVVM and Retrofit + Room. Import this directory into Android Studio; run the debug configuration against a locally running FastAPI backend.

The default debug server URL is `http://10.0.2.2:8000/` for the Android emulator. You can change it on the sign-in screen for a physical phone. Android Studio needs Gradle 8.7 and JDK 17. Run `gradle wrapper --gradle-version 8.7` with a local Gradle installation if you need to generate the missing wrapper JAR and scripts, or tell Android Studio to use Gradle 8.7 from a configured installation.

Activities: `AuthActivity` (login and register), `DashboardActivity` (document picker and material selection), `StudyActivity` (Q&A and summary), `QuizActivity` (create/answer/submit MCQs), `AnalyticsActivity` (online performance and offline Room history). Shared business logic lives in the repository, Android ViewModels expose StateFlows, and Retrofit connects to the backend.

Only quiz attempt **history** is available offline; AI analysis is server-side. No APK is bundled, because a Gradle / Android SDK build could not be executed in the generating environment.
