from __future__ import annotations

import io
import re
import fitz
from docx import Document


ALLOWED_EXTENSIONS = {".pdf", ".txt", ".docx"}


def extract_text(data: bytes, extension: str) -> str:
    if extension == ".pdf":
        try:
            with fitz.open(stream=data, filetype="pdf") as pdf:
                # Prevent excessively long processing on malformed / huge PDFs.
                if pdf.page_count > 150:
                    raise ValueError("PDF exceeds 150 pages")
                text = "\n".join(p.get_text(sort=True) for p in pdf)
        except (fitz.FileDataError, RuntimeError) as error:
            raise ValueError("Cannot read this PDF") from error
    elif extension == ".docx":
        try:
            doc = Document(io.BytesIO(data))
            text = "\n".join(p.text for p in doc.paragraphs)
            for table in doc.tables:
                text += "\n" + "\n".join(" | ".join(c.text for c in row.cells) for row in table.rows)
        except Exception as error:
            raise ValueError("Cannot read this DOCX") from error
    elif extension == ".txt":
        try:
            text = data.decode("utf-8-sig")
        except UnicodeDecodeError as error:
            raise ValueError("TXT must use UTF-8 encoding") from error
    else:
        raise ValueError("Only PDF, DOCX and TXT study materials are supported")
    text = re.sub(r"[ \t]+", " ", text)
    text = re.sub(r"\n{3,}", "\n\n", text).strip()
    if len(text) < 80:
        raise ValueError("No readable text found; scanned image PDFs require OCR (not included)")
    if len(text) > 500_000:
        raise ValueError("Document is too long (500,000-character limit)")
    return text


def make_chunks(text: str, chunk_words: int = 155, overlap: int = 35) -> list[dict]:
    """Word-boundary chunks with bounded overlap; retain a heading as a topic hint."""
    if not 0 <= overlap < chunk_words:
        raise ValueError("Overlap must be smaller than chunk size")
    lines = [line.strip() for line in text.splitlines() if line.strip()]
    topic = "General"
    tokens: list[tuple[str, str]] = []
    for line in lines:
        if 2 <= len(line) <= 90 and len(line.split()) <= 10 and (line.isupper() or re.match(r"^(?:Chapter|Unit|\d+(?:\.\d+)*[.)])\s", line, re.I)):
            topic = line[:90]
        tokens.extend((word, topic) for word in line.split())
    if not tokens:
        return []
    chunks = []
    stride = chunk_words - overlap
    for start in range(0, len(tokens), stride):
        section = tokens[start : start + chunk_words]
        if len(section) < 22 and chunks:
            break
        chunks.append({"text": " ".join(word for word, _ in section), "topic": section[0][1], "index": len(chunks)})
        if start + chunk_words >= len(tokens):
            break
    return chunks[:300]
