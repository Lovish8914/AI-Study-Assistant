package com.cgc.aistudyassistant.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.cgc.aistudyassistant.StudyApp
import com.cgc.aistudyassistant.databinding.ActivityAuthBinding
import com.cgc.aistudyassistant.viewmodel.AuthViewModel
import kotlinx.coroutines.launch
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

class AuthActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAuthBinding
    private val vm: AuthViewModel by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!(application as StudyApp).session.token.isNullOrEmpty()) {
            goToDashboard(); return
        }
        binding = ActivityAuthBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.serverField.setText((application as StudyApp).session.serverUrl)
        binding.loginButton.setOnClickListener { send(false) }
        binding.registerButton.setOnClickListener { send(true) }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.state.collect { state ->
                    binding.progress.visibility = if (state.busy) android.view.View.VISIBLE else android.view.View.GONE
                    binding.message.text = state.error
                    binding.loginButton.isEnabled = !state.busy
                    binding.registerButton.isEnabled = !state.busy
                    if (state.authenticated) goToDashboard()
                }
            }
        }
    }
    private fun send(register: Boolean) {
        val url = binding.serverField.text.toString().trim().trimEnd('/') + "/"
        if (url.toHttpUrlOrNull() == null) {
            binding.message.text = "Enter a valid API server URL (http://192.168.x.x:8000/)"
            return
        }
        (application as StudyApp).session.serverUrl = url
        vm.authenticate(binding.nameField.text.toString(), binding.emailField.text.toString(), binding.passwordField.text.toString(), register)
    }
    private fun goToDashboard() {
        startActivity(Intent(this, DashboardActivity::class.java))
        finish()
    }
}
