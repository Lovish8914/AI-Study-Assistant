"""API integration smoke test with in-memory vector stub (no model download). Run: python tests/integration_smoke.py"""
from __future__ import annotations
import os
import sys
import tempfile
import types
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

with tempfile.TemporaryDirectory() as td:
    os.environ["DATABASE_URL"] = "sqlite:///" + str(Path(td) / "test.db")
    os.environ["STORAGE_DIR"] = str(Path(td) / "uploads")
    os.environ["CHROMA_DIR"] = str(Path(td) / "vectors")
    os.environ["JWT_SECRET"] = "integration_test_secret_sufficient_length"
    # Stubs are only used by this test; actual runtime imports the real packages.
    sys.modules["chromadb"] = types.ModuleType("chromadb")
    sentence_transformers = types.ModuleType("sentence_transformers")
    sentence_transformers.SentenceTransformer = object
    sys.modules["sentence_transformers"] = sentence_transformers

    from fastapi.testclient import TestClient
    from app.main import app
    from app import retrieval
    from app.documents import make_chunks

    indexed = {}
    def index_material(uid, mid, chunks): indexed[(uid, mid)] = [{"text": c["text"], "topic": c["topic"], "chunk_index": c["index"]} for c in chunks]
    def retrieve(uid, mid, question, top_k=4): return indexed.get((uid, mid), [])[:top_k]
    def sample_material(uid, mid, limit=10): return indexed.get((uid, mid), [])[:limit]
    def remove_material(uid, mid): indexed.pop((uid, mid), None)
    retrieval.index_material = index_material
    retrieval.retrieve = retrieve
    retrieval.sample_material = sample_material
    retrieval.remove_material = remove_material

    with TestClient(app) as client:
        def register(name, email):
            r = client.post("/auth/register", json={"name": name, "email": email, "password": "correct_horse_battery_123"})
            assert r.status_code == 201, r.text
            return {"Authorization": "Bearer " + r.json()["access_token"]}
        a = register("Student One", "student1@example.edu")
        b = register("Student Two", "student2@example.edu")
        assert client.get("/health").status_code == 200
        text = Path(__file__).resolve().parents[2] / "sample_data" / "study_notes.txt"
        upload = client.post("/materials", headers=a, files={"file": ("notes.txt", text.read_bytes(), "text/plain")}, data={"title": "Computer Science"})
        assert upload.status_code == 201, upload.text
        material_id = upload.json()["id"]
        assert client.get("/materials", headers=b).json() == []
        assert client.post("/study/ask", json={"material_id": material_id, "question": "What is a vector database?"}, headers=b).status_code == 404
        ask = client.post("/study/ask", json={"material_id": material_id, "question": "What is a vector database?"}, headers=a)
        assert ask.status_code == 200, ask.text
        assert ask.json()["mode"] == "retrieval_only"
        summary = client.post("/study/summarize", json={"material_id": material_id}, headers=a)
        assert summary.status_code == 200
        generated = client.post("/quizzes/generate", json={"material_id": material_id, "count": 5}, headers=a)
        assert generated.status_code == 201, generated.text
        quiz = generated.json()
        assert quiz["questions"] and "correct_index" not in quiz["questions"][0]
        answers = [{"question_id": q["id"], "selected_index": 0} for q in quiz["questions"]]
        assert client.post(f"/quizzes/{quiz['id']}/submit", json={"answers": answers}, headers=b).status_code == 404
        submitted = client.post(f"/quizzes/{quiz['id']}/submit", json={"answers": answers}, headers=a)
        assert submitted.status_code == 200, submitted.text
        overview = client.get("/analytics/overview", headers=a)
        assert overview.status_code == 200 and overview.json()["quiz_attempts"] == 1
        assert client.get("/analytics/overview", headers=b).json()["quiz_attempts"] == 0
        print("PASS: register, access control, upload, retrieve, summarize, generate quiz, submit, analytics")
