package com.example.expathousing.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import com.example.expathousing.R
import com.example.expathousing.data.HousingDatabaseHelper
import com.example.expathousing.databinding.ViewmainBinding
import com.example.expathousing.util.AppExecutors
import com.example.expathousing.util.SessionManager
import com.example.expathousing.util.ValidationUtils

class MainDetailsActivity : BaseRtlActivity() {

    private lateinit var binding: ViewmainBinding
    private lateinit var dbHelper: HousingDatabaseHelper
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ViewmainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = HousingDatabaseHelper.getInstance(this)
        sessionManager = SessionManager(this)

        if (sessionManager.isLoggedIn()) {
            val cachedUserId = sessionManager.getUserId()
            binding.btnLogin.isEnabled = false
            AppExecutors.runOnDiskIO {
                val user = dbHelper.getUserById(cachedUserId)
                AppExecutors.runOnMain {
                    if (isFinishing || isDestroyed) return@runOnMain
                    binding.btnLogin.isEnabled = true
                    if (user != null) {
                        sessionManager.saveSession(user)
                        navigateToHome()
                    } else {
                        sessionManager.clearSession()
                    }
                }
            }
        }

        binding.btnLogin.setOnClickListener { attemptLogin() }
        binding.btnGoToRegister.setOnClickListener {
            startActivity(Intent(this, TselActivity::class.java))
        }
    }

    private fun attemptLogin() {
        binding.tvLoginError.visibility = View.GONE
        binding.etUsername.error = null
        binding.etPassword.error = null

        val username = binding.etUsername.text?.toString()?.trim().orEmpty()
        val password = binding.etPassword.text?.toString().orEmpty()

        var hasError = false
        if (username.isEmpty()) {
            binding.etUsername.error = getString(R.string.error_empty_username)
            ValidationUtils.shakeView(binding.tilUsername)
            hasError = true
        }
        if (password.isEmpty()) {
            binding.etPassword.error = getString(R.string.error_empty_password)
            ValidationUtils.shakeView(binding.tilPassword)
            hasError = true
        }
        if (hasError) return

        binding.btnLogin.isEnabled = false
        AppExecutors.runOnDiskIO {
            val user = dbHelper.authenticate(username, password)
            AppExecutors.runOnMain {
                if (isFinishing || isDestroyed) return@runOnMain
                binding.btnLogin.isEnabled = true
                if (user != null) {
                    sessionManager.saveSession(user)
                    navigateToHome()
                } else {
                    binding.tvLoginError.text = getString(R.string.error_invalid_credentials)
                    binding.tvLoginError.visibility = View.VISIBLE
                    ValidationUtils.shakeView(binding.cardLogin)
                }
            }
        }
    }

    private fun navigateToHome() {
        val intent = Intent(this, HomeActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }
}
