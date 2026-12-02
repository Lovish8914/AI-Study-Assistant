# AI Study Assistant: A Personalized Intelligent Learning Platform for Students

**Project-II | B.Tech Artificial Intelligence & Data Science | CGC College of Engineering**

This repository is an **editable academic starter implementation** based on Saksham Sharma's project synopsis. It contains an Android application and a Python REST API. It is **source code, not a prebuilt APK**, and is intended for local development and further project evaluation.

## What is included

| Synopsis component | Source code location | Implementation |
|---|---|---|
| Android mobile UI with XML and Kotlin/MVVM | `android/app/src/main` | Sign in, library, upload, study, quiz, analytics screens |
| FastAPI REST backend | `backend/app/main.py` | Login, materials, ask, summary, quiz, performance APIs |
| Document ingestion | `backend/app/documents.py` | PDF, DOCX, UTF-8 TXT text extraction and word-overlap chunking |
| Sentence Transformers and ChromaDB | `backend/app/retrieval.py` | Local semantic embedding index scoped to the signed-in user |
| RAG with configurable LLM | `backend/app/llm.py`, `backend/app/main.py` | Context-grounded explanations and summaries when a model is configured |
| AI-assisted quizzes | `backend/app/quiz_engine.py` | LLM-generated MCQs, with transparent cloze-question fallback |
| PostgreSQL and Room | `backend/app/models.py`, `android/.../AttemptDatabase.kt` | Server records and per-user cached local quiz history |
| scikit-learn analysis | `backend/app/analytics.py` | Topic-performance grouping when sufficient distinct data exists |
| Verification | `backend/tests` | Logic unit tests and mocked-vector API integration smoke test |

## Architecture

```text
Android XML Views <-> Kotlin ViewModels <-> StudyRepository
                                    |            |       \
                               Room cache     Retrofit  Session
                                                 |
                                          FastAPI / JWT
                                                 |
                  +---------------+--------------+----------------+
                  |               |              |                |
             Document parser    PostgreSQL   SentenceTransformers  LLM API (optional)
                  |                              |                ^
             Text chunks -----------------> ChromaDB vector index -- RAG context
                                                 |
                           Study Q&A, summaries, quizzes, topic analysis
```

## 1. Run backend locally (recommended first)

Requirements: **Python 3.11 or 3.12**, enough memory for local sentence embeddings (4 GB+ recommended), and an Internet connection on the **first** embedding-model download.

```bash
cd backend
python -m venv .venv
# Linux/macOS:
source .venv/bin/activate
# Windows PowerShell: .venv\Scripts\Activate.ps1
pip install -r requirements.txt
cp .env.example .env  # Windows: copy .env.example .env
```

For a quick single-computer setup, edit `backend/.env` to set:

```dotenv
DATABASE_URL=sqlite:///./studyassistant.db
JWT_SECRET=replace_with_a_long_unique_random_value
STORAGE_DIR=./private_uploads
CHROMA_DIR=./chroma_data
```

Then run:

```bash
uvicorn app.main:app --reload --host 0.0.0.0 --port 8000
```

Open **http://localhost:8000/docs** to interactively try every endpoint. Use `Authorize` after registering to supply the bearer token. The sample document is in `sample_data/study_notes.txt` at the repository root.

**Important:** Startup is fast, but the **first document upload** can take longer because Sentence Transformers downloads and loads the `all-MiniLM-L6-v2` model. PDF scans containing only images are not OCR-processed.

## 2. Run with PostgreSQL in Docker

From the repository root, create a `.env` file containing at least:

```dotenv
JWT_SECRET=replace_with_a_long_random_value
```

Optional (see below): `LLM_BASE_URL`, `LLM_MODEL`, `LLM_API_KEY`.

```bash
docker compose up --build
```

The Compose file creates **PostgreSQL 16**, an API container, and named volumes for the database, uploads, embeddings, and Hugging Face model cache. For the Docker API use `http://localhost:8000/docs`.

**Do not use the included development database password for a public deployment.** Update credentials in `compose.yaml` and use HTTPS, secure secret management, backups, and real database migrations for production.

## 3. Configure an LLM (optional, needed for generative AI)

The backend speaks an OpenAI-compatible **chat completions** API and does **not** hardcode a particular vendor or API key.

Add these lines to the backend `.env` (or the root `.env` for Compose):

```dotenv
LLM_BASE_URL=https://your-compatible-provider.example/v1
LLM_MODEL=your-actual-model-name
LLM_API_KEY=your_secret_provider_api_key
```

Restart the API. Check `GET /health` to confirm `ai_mode` equals `llm`.

Without these credentials, the server **still works** for semantic retrieval, extractive previews, cloze quizzes, quiz scoring, and performance tracking. However, it does **not** pretend those extractive outputs are LLM-generated. Responses explicitly indicate `mode: retrieval_only`, and generated quizzes indicate `generator: extractive`. Uploaded text is sent to your configured LLM provider only when you turn on the API integration; read that provider's privacy terms before doing so.

## 4. Open Android application

Requirements: **Android Studio**, Java 17, Android SDK 35, an Android emulator or device with Android 8.0+.

1. Open the **`android/`** directory as a project in Android Studio.
2. Let Android Studio sync Gradle. This ZIP includes Gradle build files and `gradle-wrapper.properties` but **does not include the Gradle wrapper JAR**. If the IDE cannot sync without a wrapper, run `gradle wrapper --gradle-version 8.7` from `android/` with an installed Gradle, then reopen/sync the project. You can also configure Android Studio to use an installed Gradle 8.7 distribution.
3. Run the **debug** variant on an emulator.
4. The debug API address in `android/app/build.gradle.kts` is `http://10.0.2.2:8000/`. `10.0.2.2` routes an Android emulator to your computer's localhost. Start the backend first.
5. Register, upload `sample_data/study_notes.txt` through the Android file picker, select the document, ask a question, make a quiz, submit it, and view Performance.

**Physical phone:** On the sign-in screen, set the **API server URL** to your computer's **LAN IP address** (for example `http://192.168.1.123:8000/`). Phone and laptop must be on the same trusted network. Use HTTPS with a real server for deployments beyond local debugging. A release build uses a deliberate placeholder URL that must be replaced before deployment.

## APK build

The root `BUILD_APK_IN_GITHUB.md` explains a GitHub Actions workflow in `.github/workflows/build-android-apk.yml` that produces `app-debug.apk` using Gradle 8.7, Android SDK 35 and JDK 17. This package does not contain a compiled APK.

## 5. Run tests

```bash
cd backend
python -m pytest -q tests/test_logic.py
python tests/integration_smoke.py
```

The API smoke test uses a small **in-memory mock vector index** so it doesn't require downloading an embedding model or calling an external LLM provider. It verifies registration, upload, account isolation, retrieval-only Q&A, summary, quiz generation, submission, and analytics. Actual ChromaDB/Sentence Transformers integration and the Android build must be validated in your local development environment.

## Project features

1. **Authentication and document library:** Passwords stored with salted scrypt; JWT login; per-user document access.
2. **Document-grounded Q&A and summary:** text extraction, overlap chunking, vector search; source passages shown with answers.
3. **Automatic quizzes:** LLM multiple-choice questions (when configured) or deterministic extractive practice questions.
4. **Quiz scoring and history:** correct answers checked server-side; saved in PostgreSQL/SQLite. Android caches scores with Room for **offline viewing**.
5. **Personalized revision:** topic scores, basic thresholds, scikit-learn KMeans clustering on several distinct topic features when available.

## Current limitations (important for viva)

- This is a **project prototype**, not a deployed or scientifically evaluated educational product.
- Scanned image PDFs need OCR, which is not implemented.
- Summarization currently samples the **first nine chunks**; it is not a comprehensive long-document summarizer.
- Quiz generation samples the **first fifteen chunks**; AI output quality should be manually verified.
- Extractive-mode quizzes are simple fill-in-the-blank MCQs and can be less educationally meaningful than teacher-written questions.
- Offline Room stores **quiz history only**. Actual offline AI question answering, voice interaction, multilingual support, learning management integrations, and personalized study calendars are **future enhancements**, not claimed as completed features.
- The academic login UI uses simple SharedPreferences for its bearer token. Use encrypted storage, robust refresh/revocation, HTTPS, upload scanning, model-provider privacy controls, and security review before production use.
- No real accuracy percentages or performance benchmarks have been fabricated. Run testing and record actual measurements before writing a results chapter.

## Project directories

```text
AI_Study_Assistant_Source/
  README.md
  compose.yaml
  sample_data/study_notes.txt
  backend/
    .env.example
    Dockerfile
    requirements.txt
    app/
      main.py                # FastAPI REST routes
      models.py              # SQLAlchemy tables
      documents.py           # PDF/DOCX/TXT extraction and chunking
      retrieval.py           # Sentence Transformers and ChromaDB
      llm.py                 # Configurable LLM integration
      quiz_engine.py         # MCQ validation and no-key fallback
      analytics.py           # scikit-learn & revision suggestions
      security.py            # Password hashing and JWT
      database.py            # PostgreSQL/SQLite connection
    tests/
  android/
    app/build.gradle.kts
    app/src/main/java/com/cgc/aistudyassistant/
      StudyApp.kt
      data/                  # Retrofit, entities, Room, repository
      viewmodel/             # MVVM view models
      ui/                    # Activities
    app/src/main/res/layout/ # XML interface layouts
  docs/API_REFERENCE.md
```

## Academic attribution

The technical design matches the user's **AI STUDY ASSISTANT: A PERSONALIZED INTELLIGENT LEARNING PLATFORM FOR STUDENTS** synopsis (Kotlin, XML/MVVM, FastAPI, Retrofit, PostgreSQL, Room, ChromaDB, Sentence Transformers, RAG, LLM, scikit-learn). This source is a newly authored educational implementation of that design, rather than copied code from the unrelated resume-screening report.
