from __future__ import annotations

import json
import re
import httpx
from .config import get_settings


def enabled():
    settings = get_settings()
    return bool(settings.llm_base_url and settings.llm_model and settings.llm_api_key)


async def generate(system: str, user_prompt: str, temperature: float = 0.2) -> str:
    settings = get_settings()
    if not enabled():
        raise RuntimeError("No LLM provider configured")
    async with httpx.AsyncClient(timeout=75.0) as client:
        response = await client.post(
            f"{settings.llm_base_url}/chat/completions",
            headers={"Authorization": f"Bearer {settings.llm_api_key}"},
            json={"model": settings.llm_model, "temperature": temperature, "messages": [{"role": "system", "content": system}, {"role": "user", "content": user_prompt}]},
        )
        response.raise_for_status()
        return response.json()["choices"][0]["message"]["content"].strip()


def json_array(text: str) -> list[dict]:
    cleaned = re.sub(r"^```(?:json)?\s*|\s*```$", "", text.strip(), flags=re.I)
    payload = json.loads(cleaned)
    if not isinstance(payload, list):
        raise ValueError("LLM response must be a JSON array")
    return payload


def extractive_answer(passages: list[dict], question: str) -> str:
    if not passages:
        return "No relevant passage was found in this material."
    joined = "\n\n".join(f"[Passage {i + 1}] {p['text'][:700]}" for i, p in enumerate(passages[:3]))
    return f"Retrieval-only mode (not an AI-generated explanation). The most relevant text from your uploaded material for '{question}' is:\n\n{joined}"


def extractive_summary(passages: list[dict]) -> str:
    if not passages:
        return "No readable study text is available."
    return "Extractive preview (LLM not configured):\n\n" + "\n\n".join(f"• {p['text'][:450]}" for p in passages[:4])
