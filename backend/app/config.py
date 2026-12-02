from __future__ import annotations

import os
from functools import lru_cache
from pathlib import Path
from dotenv import load_dotenv

load_dotenv()


class Settings:
    def __init__(self):
        self.database_url = os.getenv("DATABASE_URL", "sqlite:///./studyassistant.db")
        self.jwt_secret = os.getenv("JWT_SECRET", "insecure_local_demo_only_change_me")
        self.storage_dir = Path(os.getenv("STORAGE_DIR", "./private_uploads")).resolve()
        self.chroma_dir = Path(os.getenv("CHROMA_DIR", "./chroma_data")).resolve()
        self.embedding_model = os.getenv("EMBEDDING_MODEL", "sentence-transformers/all-MiniLM-L6-v2")
        self.llm_base_url = os.getenv("LLM_BASE_URL", "").rstrip("/")
        self.llm_api_key = os.getenv("LLM_API_KEY", "")
        self.llm_model = os.getenv("LLM_MODEL", "")
        self.cors_origins = [x.strip() for x in os.getenv("CORS_ORIGINS", "http://localhost:3000").split(",") if x.strip()]
        self.max_upload_bytes = int(os.getenv("MAX_UPLOAD_BYTES", "10485760"))


@lru_cache
def get_settings() -> Settings:
    return Settings()
