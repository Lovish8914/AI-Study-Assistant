# API reference

Visit `http://localhost:8000/docs` while the backend is running to explore the interactive OpenAPI reference.

## Authentication and study API

| Method | Route | Body / inputs | Returns |
|---|---|---|---|
| GET | `/health` | none | API state, current RAG mode |
| POST | `/auth/register` | `{name,email,password}` | Bearer token, user ID |
| POST | `/auth/login` | `{email,password}` | Bearer token, user ID |
| GET | `/auth/me` | Bearer token | account |
| POST | `/materials` | multipart: `file`, optional `title` | stored material metadata |
| GET | `/materials` | Bearer token | own uploaded materials |
| DELETE | `/materials/{id}` | Bearer token | delete if not referenced by a quiz |
| POST | `/study/ask` | `{material_id,question,style}` | answer, model mode, source previews |
| POST | `/study/summarize` | `{material_id}` | summary / preview, sources |
| POST | `/quizzes/generate` | `{material_id,count}` | MCQs without answer key |
| GET | `/quizzes` | Bearer token | quiz titles/IDs |
| GET | `/quizzes/{id}` | Bearer token | MCQs without answer key |
| POST | `/quizzes/{id}/submit` | `{answers:[{question_id,selected_index},...]}` | score, answer key and explanations |
| GET | `/analytics/overview` | Bearer token | attempts, topic performance, revision suggestions |

## Example with curl

```bash
curl -X POST http://localhost:8000/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"name":"Student","email":"student@example.edu","password":"change_me_123456"}'

# Copy the access_token from the response.
export TOKEN='paste_token_here'
curl -X POST http://localhost:8000/materials \
  -H "Authorization: Bearer $TOKEN" \
  -F "file=@../sample_data/study_notes.txt" \
  -F 'title=Example study notes'

# Replace material_id after uploading.
curl -X POST http://localhost:8000/study/ask \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"material_id":1,"question":"What are semantic embeddings?","style":"simple"}'
```

**Authentication note:** Only `health`, `register` and `login` are public. All study/data routes require `Authorization: Bearer <token>`. The server checks ownership before returning uploaded documents, quizzes, or analytics.

**Privacy note:** Local ChromaDB stores the source chunks and owner/material metadata. Local file storage contains originals. Treat these as student data and restrict operating-system access and backups accordingly.
