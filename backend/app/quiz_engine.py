from __future__ import annotations

import random
import re
from collections import Counter
from .llm import json_array

STOP = {"about", "after", "before", "between", "because", "which", "their", "there", "these", "those", "would", "could", "should", "through", "during", "student", "students", "material", "important", "different", "example", "chapter", "using", "system", "including", "following", "project", "allows", "provides"}


def cloze_questions(passages: list[dict], count: int) -> list[dict]:
    """Transparent, document-grounded baseline when no LLM key is configured."""
    text = " ".join(p["text"] for p in passages)
    sentences = [s.strip() for s in re.split(r"(?<=[.!?])\s+", text) if 65 <= len(s.strip()) <= 280]
    vocab = [w.lower() for w in re.findall(r"\b[A-Za-z][a-z]{5,17}\b", text) if w.lower() not in STOP]
    counts = Counter(vocab)
    terms = [w for w, _ in counts.most_common(70)]
    if len(terms) < 4:
        return []
    results = []
    used: set[str] = set()
    rng = random.Random(42)
    for sentence in sentences:
        matches = re.findall(r"\b[A-Za-z][a-z]{5,17}\b", sentence)
        candidates = [w for w in matches if w.lower() in terms and w.lower() not in used]
        if not candidates:
            continue
        answer = sorted(candidates, key=lambda w: (-counts[w.lower()], -len(w)))[0]
        distractors = [w for w in terms if w.lower() != answer.lower() and w.lower() not in sentence.lower()]
        if len(distractors) < 3:
            continue
        options = [answer] + [x.capitalize() for x in rng.sample(distractors, 3)]
        rng.shuffle(options)
        question = re.sub(r"\b" + re.escape(answer) + r"\b", "________", sentence, count=1, flags=re.I)
        if question == sentence:
            continue
        used.add(answer.lower())
        results.append({"text": "Complete this statement from your notes: " + question, "choices": options, "correct_index": options.index(answer), "explanation": "Source sentence: " + sentence, "topic": passages[min(len(results), len(passages) - 1)]["topic"]})
        if len(results) >= count:
            break
    return results


def validate_ai_questions(raw_text: str, count: int, fallback_topic: str) -> list[dict]:
    parsed = json_array(raw_text)
    validated = []
    for item in parsed:
        try:
            text = str(item["text"]).strip()
            choices = [str(x).strip() for x in item["choices"]]
            correct_index = int(item["correct_index"])
            if not (15 <= len(text) <= 700 and len(choices) == 4 and len(set(choices)) == 4 and all(choices)):
                continue
            if not (0 <= correct_index < 4):
                continue
            validated.append({"text": text, "choices": choices, "correct_index": correct_index, "explanation": str(item.get("explanation", ""))[:1000], "topic": str(item.get("topic", fallback_topic))[:200]})
        except (TypeError, KeyError, ValueError):
            continue
    return validated[:count]
