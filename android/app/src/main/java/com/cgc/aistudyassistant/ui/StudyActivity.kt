package com.cgc.aistudyassistant.ui

import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.cgc.aistudyassistant.StudyApp
import com.cgc.aistudyassistant.databinding.ActivityStudyBinding
import com.cgc.aistudyassistant.viewmodel.StudyViewModel
import kotlinx.coroutines.launch

class StudyActivity : AppCompatActivity() {
    private lateinit var binding: ActivityStudyBinding
    private val vm: StudyViewModel by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStudyBinding.inflate(layoutInflater)
        setContentView(binding.root)
        val materialId = (application as StudyApp).session.selectedMaterialId
        binding.askButton.setOnClickListener {
            val question = binding.questionField.text.toString().trim()
            if (question.length < 3) binding.outputText.text = "Enter a question first."
            else vm.ask(materialId, question)
        }
        binding.summaryButton.setOnClickListener { vm.summarize(materialId) }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.state.collect { state ->
                    binding.progress.visibility = if (state.busy) android.view.View.VISIBLE else android.view.View.GONE
                    binding.askButton.isEnabled = !state.busy
                    binding.summaryButton.isEnabled = !state.busy
                    if (state.error.isNotBlank()) binding.outputText.text = state.error
                    state.response?.let { response ->
                        binding.outputText.text = "Mode: ${response.mode}\n\n${response.answer}\n\nSources:\n" + response.sources.joinToString("\n") { "Chunk ${it.chunkIndex + 1}: ${it.preview}" }
                    }
                }
            }
        }
    }
}
