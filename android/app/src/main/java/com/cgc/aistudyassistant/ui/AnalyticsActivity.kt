package com.cgc.aistudyassistant.ui

import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.cgc.aistudyassistant.StudyApp
import com.cgc.aistudyassistant.databinding.ActivityAnalyticsBinding
import com.cgc.aistudyassistant.viewmodel.AnalyticsViewModel
import kotlinx.coroutines.launch

class AnalyticsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAnalyticsBinding
    private val vm: AnalyticsViewModel by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAnalyticsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.refreshButton.setOnClickListener { vm.load() }
        val repo = (application as StudyApp).repository
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.state.collect { state ->
                        binding.progress.visibility = if (state.busy) android.view.View.VISIBLE else android.view.View.GONE
                        if (state.error.isNotBlank()) binding.onlineText.text = state.error
                        state.data?.let { stats ->
                            binding.onlineText.text = "Quiz attempts: ${stats.quizAttempts}\nAverage: ${stats.averageScorePercent}%\nAnalysis: ${stats.analysisMode}\n\nTopic accuracy:\n" +
                                stats.topics.joinToString("\n") { "${it.topic}: ${it.accuracyPercent}% (${it.total} responses)" } +
                                "\n\nRecommended revision:\n" + stats.recommendations.joinToString("\n• ", prefix = "• ")
                        }
                    }
                }
                launch {
                    repo.recentAttempts().collect { recent ->
                        binding.offlineText.text = if (recent.isEmpty()) "No locally cached quiz attempts yet."
                            else recent.joinToString("\n") { "${it.title}: ${it.scorePercent}% (${it.correct}/${it.total})" }
                    }
                }
            }
        }
        vm.load()
    }
}
