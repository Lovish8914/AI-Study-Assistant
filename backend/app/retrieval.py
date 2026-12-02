from __future__ import annotations

from functools import lru_cache
import chromadb
from sentence_transformers import SentenceTransformer
from .config import get_settings


@lru_cache(maxsize=1)
def embedding_model():
    # Downloads the model once on the first upload/query; requires internet on first use.
    return SentenceTransformer(get_settings().embedding_model)


@lru_cache(maxsize=1)
def collection():
    settings = get_settings()
    settings.chroma_dir.mkdir(exist_ok=True, parents=True)
    return chromadb.PersistentClient(path=str(settings.chroma_dir)).get_or_create_collection("study_materials", metadata={"hnsw:space": "cosine"})


def index_material(user_id: int, material_id: int, chunks: list[dict]):
    if not chunks:
        return
    texts = [entry["text"] for entry in chunks]
    vectors = embedding_model().encode(texts, normalize_embeddings=True).tolist()
    collection().upsert(
        ids=[f"material-{material_id}-chunk-{i}" for i in range(len(chunks))],
        documents=texts,
        embeddings=vectors,
        metadatas=[{"user_id": user_id, "material_id": material_id, "topic": entry["topic"], "chunk_index": i} for i, entry in enumerate(chunks)],
    )


def retrieve(user_id: int, material_id: int, question: str, top_k: int = 4) -> list[dict]:
    vector = embedding_model().encode([question], normalize_embeddings=True).tolist()[0]
    output = collection().query(query_embeddings=[vector], n_results=top_k, where={"$and": [{"user_id": user_id}, {"material_id": material_id}]}, include=["documents", "metadatas", "distances"])
    return [{"text": text, "topic": meta["topic"], "chunk_index": meta["chunk_index"], "distance": round(float(distance), 3)} for text, meta, distance in zip(output["documents"][0], output["metadatas"][0], output["distances"][0])]


def sample_material(user_id: int, material_id: int, limit: int = 10) -> list[dict]:
    output = collection().get(where={"$and": [{"user_id": user_id}, {"material_id": material_id}]}, include=["documents", "metadatas"])
    return sorted([{"text": text, "topic": meta["topic"], "chunk_index": meta["chunk_index"]} for text, meta in zip(output["documents"], output["metadatas"])], key=lambda x: x["chunk_index"])[:limit]


def remove_material(user_id: int, material_id: int):
    collection().delete(where={"$and": [{"user_id": user_id}, {"material_id": material_id}]})
