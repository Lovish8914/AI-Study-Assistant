from __future__ import annotations

from collections import defaultdict
from datetime import datetime, timezone
from sqlalchemy import select
from sqlalchemy.orm import Session
from .models import Answer, Attempt, Question, Quiz, StudyActivity


def overview(db: Session, owner_id: int) -> dict:
    rows = db.execute(select(Answer, Question, Attempt).join(Question, Answer.question_id == Question.id).join(Attempt, Answer.attempt_id == Attempt.id).where(Attempt.owner_id == owner_id)).all()
    attempts = db.scalars(select(Attempt).where(Attempt.owner_id == owner_id).order_by(Attempt.created_at.desc())).all()
    activities = db.scalars(select(StudyActivity).where(StudyActivity.owner_id == owner_id)).all()
    by_topic: dict[str, dict] = defaultdict(lambda: {"correct": 0, "total": 0})
    for response, question, attempt in rows:
        bucket = by_topic[question.topic or "General"]
        bucket["total"] += 1
        bucket["correct"] += int(response.is_correct)
    topic_stats = [{"topic": topic, "correct": d["correct"], "total": d["total"], "accuracy_percent": round(100 * d["correct"] / d["total"], 1)} for topic, d in by_topic.items()]
    topic_stats.sort(key=lambda v: v["accuracy_percent"])

    # scikit-learn segmentation of topic-level accuracy and practice frequency.
    # Insufficient data intentionally uses descriptive statistics instead.
    analysis_mode = "descriptive (not enough topic data for clustering)"
    if len(topic_stats) >= 3:
        from sklearn.cluster import KMeans
        from sklearn.preprocessing import StandardScaler
        import numpy as np
        features = np.array([[t["accuracy_percent"], t["total"]] for t in topic_stats], dtype=float)
        standardized = StandardScaler().fit_transform(features)
        cluster_count = min(3, len(np.unique(standardized, axis=0)))
        if cluster_count < 2:
            for item in topic_stats:
                item["learning_group"] = "priority" if item["accuracy_percent"] < 70 else "developing"
            cluster_count = 0
        if cluster_count >= 2:
            labels = KMeans(n_clusters=cluster_count, random_state=42, n_init=10).fit_predict(standardized)
            means = {k: float(np.mean([topic_stats[i]["accuracy_percent"] for i, label in enumerate(labels) if label == k])) for k in set(labels)}
            for index, item in enumerate(topic_stats):
                item["learning_group"] = "priority" if means[labels[index]] == min(means.values()) else "developing"
            analysis_mode = "scikit-learn KMeans topic grouping"
    else:
        for item in topic_stats:
            item["learning_group"] = "priority" if item["accuracy_percent"] < 70 else "developing"

    recommendations = [f"Revise '{item['topic']}' and attempt another quiz (current accuracy: {item['accuracy_percent']}% from {item['total']} responses)." for item in topic_stats if item["accuracy_percent"] < 75][:5]
    if not attempts:
        recommendations = ["Upload notes, generate a quiz, and submit your answers to receive personalized revision guidance."]
    elif not recommendations:
        recommendations = ["Your recorded topics are currently above the revision threshold; keep practicing to confirm mastery."]
    return {
        "quiz_attempts": len(attempts),
        "study_actions": len(activities),
        "average_score_percent": round(sum(a.score_percent for a in attempts) / len(attempts), 1) if attempts else 0.0,
        "topics": topic_stats,
        "recommendations": recommendations,
        "analysis_mode": analysis_mode,
        "recent_attempts": [{"id": a.id, "quiz_id": a.quiz_id, "score_percent": a.score_percent, "correct": a.correct, "total": a.total, "created_at": a.created_at.isoformat()} for a in attempts[:10]],
    }
