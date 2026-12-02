from app.documents import make_chunks, extract_text
from app.llm import extractive_answer
from app.quiz_engine import cloze_questions, validate_ai_questions
from app.security import hash_password, verify_password
import pytest

SAMPLE = """Chapter 1 Introduction
Artificial intelligence helps learners discover explanations in study materials. Semantic embeddings map related passages into mathematical vectors. Retrieval augmented generation locates relevant excerpts before producing an answer. Adaptive quizzes provide feedback to students about concepts they have not mastered. """ * 5


def test_chunking_overlap_and_limit():
    chunks = make_chunks(SAMPLE, chunk_words=50, overlap=10)
    assert len(chunks) > 2
    assert chunks[0]["topic"].startswith("Chapter 1")
    assert len(chunks) <= 300


def test_text_files():
    assert "learning" in extract_text(b"Learning in a personalized environment improves understanding. " * 4, ".txt").lower()
    with pytest.raises(ValueError):
        extract_text(b"short", ".txt")


def test_passwords():
    encoded = hash_password("this_is_secure_123")
    assert verify_password("this_is_secure_123", encoded)
    assert not verify_password("incorrect", encoded)


def test_extractive_answer_is_labeled():
    answer = extractive_answer([{"text": "Plants need sunlight."}], "What do plants need?")
    assert "Retrieval-only mode" in answer
    assert "Plants need sunlight" in answer


def test_offline_quiz_answer_positions():
    content = [{"text": SAMPLE, "topic": "Introduction"}]
    questions = cloze_questions(content, 5)
    assert len(questions) > 0
    for q in questions:
        assert len(q["choices"]) == 4
        assert 0 <= q["correct_index"] <= 3
        assert "________" in q["text"]


def test_llm_json_rejects_bad_choices():
    arr = '[{"text":"What is semantic retrieval based on?","choices":["a","a","b","c"],"correct_index":0}]'
    assert validate_ai_questions(arr, 3, "topic") == []
