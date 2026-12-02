package com.cgc.aistudyassistant.ui

import android.os.Bundle
import android.view.View
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.cgc.aistudyassistant.StudyApp
import com.cgc.aistudyassistant.data.QuizDto
import com.cgc.aistudyassistant.data.SubmittedAnswer
import com.cgc.aistudyassistant.databinding.ActivityQuizBinding
import com.cgc.aistudyassistant.viewmodel.QuizViewModel
import kotlinx.coroutines.launch

class QuizActivity : AppCompatActivity() {
    private lateinit var binding: ActivityQuizBinding
    private val vm: QuizViewModel by viewModels()
    private var renderedQuizId: Long = -1
    private val answers = mutableMapOf<Long, Int>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityQuizBinding.inflate(layoutInflater)
        setContentView(binding.root)
        val materialId = (application as StudyApp).session.selectedMaterialId
        binding.generateButton.setOnClickListener { vm.generate(materialId) }
        binding.submitButton.setOnClickListener {
            val quiz = vm.state.value.quiz ?: return@setOnClickListener
            if (answers.size < quiz.questions.size) {
                binding.message.text = "Answer all ${quiz.questions.size} questions before submitting."
            } else {
                vm.submit(quiz, quiz.questions.map { SubmittedAnswer(it.id, answers[it.id] ?: 0) })
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.state.collect { state ->
                    binding.progress.visibility = if (state.busy) View.VISIBLE else View.GONE
                    binding.generateButton.isEnabled = !state.busy
                    binding.submitButton.isEnabled = !state.busy && state.quiz != null && state.result == null
                    if (state.error.isNotBlank()) binding.message.text = state.error
                    state.quiz?.let { if (it.id != renderedQuizId) drawQuestions(it) }
                    state.result?.let { binding.message.text = "Score: ${it.correct}/${it.total} (${it.scorePercent}%). Saved to server and offline Room history." }
                }
            }
        }
        vm.generate(materialId)
    }

    private fun drawQuestions(quiz: QuizDto) {
        renderedQuizId = quiz.id
        answers.clear()
        binding.questionContainer.removeAllViews()
        binding.message.text = "Quiz method: ${quiz.generator}. Select one choice per question."
        quiz.questions.forEachIndexed { index, question ->
            val heading = TextView(this).apply { text = "${index + 1}. ${question.text}"; textSize = 16f; setPadding(0, 20, 0, 8) }
            val group = RadioGroup(this).apply { orientation = RadioGroup.VERTICAL }
            question.choices.forEachIndexed { choiceIndex, choice ->
                val radio = RadioButton(this).apply { id = View.generateViewId(); text = choice; textSize = 15f; tag = choiceIndex }
                group.addView(radio)
            }
            group.setOnCheckedChangeListener { _, checkedId ->
                val option = group.findViewById<RadioButton>(checkedId)
                if (option != null) answers[question.id] = option.tag as Int
            }
            binding.questionContainer.addView(heading)
            binding.questionContainer.addView(group)
        }
    }
}
