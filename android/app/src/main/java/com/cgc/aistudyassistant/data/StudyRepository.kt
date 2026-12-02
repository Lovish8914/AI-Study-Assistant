package com.cgc.aistudyassistant.data

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.flow.Flow
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

class StudyRepository(private val api: ApiService, private val attemptDao: AttemptDao, val session: Session) {
    suspend fun authenticate(name: String, email: String, password: String, register: Boolean) {
        val result = if (register) api.register(RegisterRequest(name, email, password)) else api.login(LoginRequest(email, password))
        session.token = result.accessToken
        session.userId = result.userId
    }

    suspend fun materials() = api.materials()

    suspend fun upload(resolver: ContentResolver, uri: Uri): MaterialDto {
        var name = "study_notes.pdf"
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) name = cursor.getString(0) ?: name
        }
        val bytes = resolver.openInputStream(uri)?.use { stream ->
            val bytes = stream.readBytes()
            require(bytes.size <= 10 * 1024 * 1024) { "Maximum file size is 10 MB" }
            bytes
        } ?: error("Cannot read the selected file")
        val mime = resolver.getType(uri) ?: "application/octet-stream"
        val body = bytes.toRequestBody(mime.toMediaTypeOrNull())
        val part = MultipartBody.Part.createFormData("file", name, body)
        val title = name.substringBeforeLast('.').toRequestBody("text/plain".toMediaTypeOrNull())
        return api.upload(part, title)
    }

    suspend fun ask(materialId: Long, question: String) = api.ask(AskRequest(materialId, question))
    suspend fun summarize(materialId: Long) = api.summarize(SummaryRequest(materialId))
    suspend fun generateQuiz(materialId: Long) = api.generateQuiz(QuizRequest(materialId))
    suspend fun submit(quiz: QuizDto, answers: List<SubmittedAnswer>): QuizResult {
        val result = api.submitQuiz(quiz.id, QuizSubmission(answers))
        attemptDao.upsert(AttemptCache(result.attemptId, session.userId, quiz.title, result.correct, result.total, result.scorePercent, System.currentTimeMillis()))
        return result
    }
    suspend fun overview() = api.overview()
    fun recentAttempts(): Flow<List<AttemptCache>> = attemptDao.recent(session.userId)
}
