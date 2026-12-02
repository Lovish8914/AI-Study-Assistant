from __future__ import annotations

from datetime import datetime
from pydantic import BaseModel, EmailStr, Field


class RegisterIn(BaseModel):
    name: str = Field(min_length=2, max_length=120)
    email: EmailStr
    password: str = Field(min_length=8, max_length=128)


class LoginIn(BaseModel):
    email: EmailStr
    password: str


class TokenOut(BaseModel):
    user_id: int
    access_token: str
    token_type: str = "bearer"
    name: str


class UserOut(BaseModel):
    id: int
    name: str
    email: str


class MaterialOut(BaseModel):
    id: int
    title: str
    original_filename: str
    chunk_count: int
    created_at: datetime


class StudyIn(BaseModel):
    material_id: int
    question: str = Field(min_length=3, max_length=1000)
    style: str = Field(default="simple", pattern="^(simple|detailed)$")


class SummaryIn(BaseModel):
    material_id: int


class StudyOut(BaseModel):
    answer: str
    mode: str
    sources: list[dict]


class GenerateQuizIn(BaseModel):
    material_id: int
    count: int = Field(default=5, ge=3, le=10)


class AnswerIn(BaseModel):
    question_id: int
    selected_index: int = Field(ge=0, le=3)


class SubmitIn(BaseModel):
    answers: list[AnswerIn]
