package com.cgc.aistudyassistant.viewmodel

import android.app.Application
import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cgc.aistudyassistant.StudyApp
import com.cgc.aistudyassistant.data.MaterialDto
import com.cgc.aistudyassistant.data.OverviewDto
import com.cgc.aistudyassistant.data.QuizDto
import com.cgc.aistudyassistant.data.QuizResult
import com.cgc.aistudyassistant.data.StudyResponse
import com.cgc.aistudyassistant.data.SubmittedAnswer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException

fun messageFor(error: Throwable): String = when (error) {
    is HttpException -> "Server error ${error.code()}: ${error.response()?.errorBody()?.string()?.take(200) ?: error.message()}"
    else -> error.localizedMessage ?: "Unexpected error"
}

class AuthViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as StudyApp).repository
    data class State(val busy: Boolean = false, val error: String = "", val authenticated: Boolean = false)
    private val mutable = MutableStateFlow(State())
    val state = mutable.asStateFlow()
    fun authenticate(name: String, email: String, password: String, register: Boolean) {
        if (email.isBlank() || password.length < 8 || (register && name.isBlank())) {
            mutable.value = State(error = "Enter email, password (at least 8 characters), and name when registering")
            return
        }
        viewModelScope.launch {
            mutable.value = State(busy = true)
            try {
                repo.authenticate(name, email.trim(), password, register)
                mutable.value = State(authenticated = true)
            } catch (e: Exception) { mutable.value = State(error = messageFor(e)) }
        }
    }
}

class DashboardViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as StudyApp).repository
    data class State(val busy: Boolean = false, val message: String = "", val materials: List<MaterialDto> = emptyList())
    private val mutable = MutableStateFlow(State())
    val state = mutable.asStateFlow()
    fun load() = viewModelScope.launch {
        mutable.value = mutable.value.copy(busy = true)
        try { mutable.value = State(materials = repo.materials()) }
        catch (e: Exception) { mutable.value = mutable.value.copy(busy = false, message = messageFor(e)) }
    }
    fun upload(resolver: ContentResolver, uri: Uri) = viewModelScope.launch {
        mutable.value = mutable.value.copy(busy = true, message = "Indexing document; first run may download an embedding model...")
        try {
            val added = repo.upload(resolver, uri)
            repo.session.selectedMaterialId = added.id
            mutable.value = State(message = "Uploaded ${added.title}; select notes to continue", materials = repo.materials())
        } catch (e: Exception) { mutable.value = mutable.value.copy(busy = false, message = messageFor(e)) }
    }
}

class StudyViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as StudyApp).repository
    data class State(val busy: Boolean = false, val response: StudyResponse? = null, val error: String = "")
    private val mutable = MutableStateFlow(State())
    val state = mutable.asStateFlow()
    fun ask(materialId: Long, question: String) = request { repo.ask(materialId, question) }
    fun summarize(materialId: Long) = request { repo.summarize(materialId) }
    private fun request(block: suspend () -> StudyResponse) = viewModelScope.launch {
        mutable.value = State(busy = true)
        try { mutable.value = State(response = block()) }
        catch (e: Exception) { mutable.value = State(error = messageFor(e)) }
    }
}

class QuizViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as StudyApp).repository
    data class State(val busy: Boolean = false, val quiz: QuizDto? = null, val result: QuizResult? = null, val error: String = "")
    private val mutable = MutableStateFlow(State())
    val state = mutable.asStateFlow()
    fun generate(materialId: Long) = viewModelScope.launch {
        mutable.value = State(busy = true)
        try { mutable.value = State(quiz = repo.generateQuiz(materialId)) }
        catch (e: Exception) { mutable.value = State(error = messageFor(e)) }
    }
    fun submit(quiz: QuizDto, answers: List<SubmittedAnswer>) = viewModelScope.launch {
        mutable.value = State(busy = true, quiz = quiz)
        try { mutable.value = State(quiz = quiz, result = repo.submit(quiz, answers)) }
        catch (e: Exception) { mutable.value = State(quiz = quiz, error = messageFor(e)) }
    }
}

class AnalyticsViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as StudyApp).repository
    data class State(val busy: Boolean = false, val data: OverviewDto? = null, val error: String = "")
    private val mutable = MutableStateFlow(State())
    val state = mutable.asStateFlow()
    fun load() = viewModelScope.launch {
        mutable.value = State(busy = true)
        try { mutable.value = State(data = repo.overview()) }
        catch (e: Exception) { mutable.value = State(error = messageFor(e)) }
    }
}
