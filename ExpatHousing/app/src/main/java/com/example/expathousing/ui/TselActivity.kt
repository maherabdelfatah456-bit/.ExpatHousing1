package com.example.expathousing.ui

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import com.example.expathousing.R
import com.example.expathousing.data.HousingDatabaseHelper
import com.example.expathousing.databinding.ViewtsgelBinding
import com.example.expathousing.util.AppExecutors
import com.example.expathousing.util.SessionManager
import com.example.expathousing.util.ValidationUtils

class TselActivity : BaseRtlActivity() {

    private lateinit var binding: ViewtsgelBinding
    private lateinit var dbHelper: HousingDatabaseHelper
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ViewtsgelBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = HousingDatabaseHelper.getInstance(this)
        sessionManager = SessionManager(this)

        val universities = resources.getStringArray(R.array.universities_list)
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, universities).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        binding.spinnerUniversity.adapter = adapter

        binding.btnRegister.setOnClickListener { attemptRegister() }
        binding.btnBackToLogin.setOnClickListener {
            startActivity(Intent(this, MainDetailsActivity::class.java))
            finish()
        }
    }

    private fun attemptRegister() {
        val fullName = binding.etFullName.text?.toString()?.trim().orEmpty()
        val username = binding.etRegUsername.text?.toString()?.trim().orEmpty()
        val phone = ValidationUtils.cleanPhone(binding.etPhone.text?.toString().orEmpty())
        val university = binding.spinnerUniversity.selectedItem?.toString().orEmpty()
        val password = binding.etRegPassword.text?.toString().orEmpty()
        val confirmPassword = binding.etConfirmPassword.text?.toString().orEmpty()

        binding.etFullName.error = null
        binding.etRegUsername.error = null
        binding.etPhone.error = null
        binding.etRegPassword.error = null
        binding.etConfirmPassword.error = null

        if (fullName.isEmpty()) {
            binding.etFullName.error = getString(R.string.error_empty_full_name)
            ValidationUtils.shakeView(binding.tilFullName)
            return
        }
        if (username.isEmpty()) {
            binding.etRegUsername.error = getString(R.string.error_empty_username)
            ValidationUtils.shakeView(binding.tilRegUsername)
            return
        }
        if (!ValidationUtils.isValidEgyptianPhone(phone)) {
            binding.etPhone.error = getString(R.string.error_invalid_egypt_phone)
            ValidationUtils.shakeView(binding.tilPhone)
            return
        }
        if (password.length < 6) {
            binding.etRegPassword.error = getString(R.string.error_short_password)
            ValidationUtils.shakeView(binding.tilRegPassword)
            return
        }
        if (password != confirmPassword) {
            binding.etConfirmPassword.error = getString(R.string.error_password_mismatch)
            ValidationUtils.shakeView(binding.tilConfirmPassword)
            return
        }

        binding.btnRegister.isEnabled = false
        AppExecutors.runOnDiskIO {
            val result = dbHelper.registerUser(fullName, username, password, phone, university)
            AppExecutors.runOnMain {
                if (isFinishing || isDestroyed) return@runOnMain
                binding.btnRegister.isEnabled = true
                when (result) {
                    is HousingDatabaseHelper.RegisterResult.Success -> {
                        sessionManager.saveSession(result.user)
                        val intent = Intent(this, HomeActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        }
                        startActivity(intent)
                        finish()
                    }
                    HousingDatabaseHelper.RegisterResult.DuplicateUsername -> {
                        binding.etRegUsername.error = getString(R.string.error_duplicate_username)
                        ValidationUtils.shakeView(binding.tilRegUsername)
                    }
                    HousingDatabaseHelper.RegisterResult.Error -> {
                        Toast.makeText(this, R.string.error_register_failed, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }
}
