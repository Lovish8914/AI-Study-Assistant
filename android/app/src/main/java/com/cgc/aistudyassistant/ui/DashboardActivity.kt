package com.cgc.aistudyassistant.ui

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.cgc.aistudyassistant.StudyApp
import com.cgc.aistudyassistant.databinding.ActivityDashboardBinding
import com.cgc.aistudyassistant.viewmodel.DashboardViewModel
import kotlinx.coroutines.launch

class DashboardActivity : AppCompatActivity() {
    private lateinit var binding: ActivityDashboardBinding
    private val vm: DashboardViewModel by viewModels()
    private val session get() = (application as StudyApp).session
    private val picker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.upload(contentResolver, uri)
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.uploadButton.setOnClickListener { picker.launch(arrayOf("application/pdf", "text/plain", "application/vnd.openxmlformats-officedocument.wordprocessingml.document")) }
        binding.refreshButton.setOnClickListener { vm.load() }
        binding.askButton.setOnClickListener { openWithMaterial(StudyActivity::class.java) }
        binding.quizButton.setOnClickListener { openWithMaterial(QuizActivity::class.java) }
        binding.analyticsButton.setOnClickListener { startActivity(Intent(this, AnalyticsActivity::class.java)) }
        binding.logoutButton.setOnClickListener {
            session.logout()
            startActivity(Intent(this, AuthActivity::class.java))
            finish()
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.state.collect { state ->
                    binding.progress.visibility = if (state.busy) android.view.View.VISIBLE else android.view.View.GONE
                    binding.statusText.text = state.message
                    val items = state.materials
                    binding.materialList.adapter = ArrayAdapter(this@DashboardActivity, android.R.layout.simple_list_item_single_choice, items.map { "${it.title} (${it.chunkCount} chunks)" })
                    binding.materialList.choiceMode = android.widget.ListView.CHOICE_MODE_SINGLE
                    binding.materialList.setOnItemClickListener { _, _, position, _ ->
                        session.selectedMaterialId = items[position].id
                        binding.selectedText.text = "Selected: ${items[position].title}"
                    }
                    val chosen = items.indexOfFirst { it.id == session.selectedMaterialId }
                    if (chosen >= 0) {
                        binding.materialList.setItemChecked(chosen, true)
                        binding.selectedText.text = "Selected: ${items[chosen].title}"
                    } else if (items.isNotEmpty()) {
                        session.selectedMaterialId = items[0].id
                        binding.materialList.setItemChecked(0, true)
                        binding.selectedText.text = "Selected: ${items[0].title}"
                    } else {
                        session.selectedMaterialId = -1
                        binding.selectedText.text = "Upload study material to begin"
                    }
                }
            }
        }
        vm.load()
    }
    private fun openWithMaterial(target: Class<*>) {
        if (session.selectedMaterialId <= 0) {
            binding.statusText.text = "Please upload and select a study material first."
            return
        }
        startActivity(Intent(this, target))
    }
}
