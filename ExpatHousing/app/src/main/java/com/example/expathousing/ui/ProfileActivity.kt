package com.example.expathousing.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import com.example.expathousing.R
import com.example.expathousing.data.HousingDatabaseHelper
import com.example.expathousing.databinding.ActivityProfileBinding
import com.example.expathousing.util.AppExecutors
import com.example.expathousing.util.ImageStorageHelper
import com.example.expathousing.util.SessionManager
import com.example.expathousing.util.ValidationUtils

class ProfileActivity : BaseRtlActivity() {

    private lateinit var binding: ActivityProfileBinding
    private lateinit var dbHelper: HousingDatabaseHelper
    private lateinit var sessionManager: SessionManager

    private var selectedAvatarUri: Uri? = null
    private lateinit var universities: Array<String>

    private val pickAvatarLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                selectedAvatarUri = uri
                ImageStorageHelper.loadCircularAvatar(this, binding.ivProfileAvatar, null)
                com.bumptech.glide.Glide.with(this)
                    .load(uri)
                    .circleCrop()
                    .into(binding.ivProfileAvatar)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = HousingDatabaseHelper.getInstance(this)
        sessionManager = SessionManager(this)

        BottomNavHelper.setup(this, binding.bottomNav, R.id.nav_profile)

        universities = resources.getStringArray(R.array.universities_list)
        val spinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, universities).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        binding.spinnerProfileUniversity.adapter = spinnerAdapter

        binding.btnChangeAvatar.setOnClickListener { pickAvatarLauncher.launch("image/*") }
        binding.btnSaveProfile.setOnClickListener { saveProfile() }
        binding.btnLogout.setOnClickListener { logoutToLogin() }
        binding.btnSwitchAccount.setOnClickListener { logoutToLogin() }

        loadUserProfile()
    }

    override fun onResume() {
        super.onResume()
        binding.bottomNav.selectedItemId = R.id.nav_profile
    }

    private fun loadUserProfile() {
        val userId = sessionManager.getUserId()
        if (userId == SessionManager.NO_USER_ID) {
            logoutToLogin()
            return
        }
        AppExecutors.runOnDiskIO {
            val user = dbHelper.getUserById(userId)
            AppExecutors.runOnMain {
                if (isFinishing || isDestroyed) return@runOnMain
                if (user == null) {
                    logoutToLogin()
                    return@runOnMain
                }
                binding.tvProfileUsername.text = "@${user.username}"
                binding.etProfileFullName.setText(user.fullName)
                binding.etProfilePhone.setText(user.phone)
                val uniIdx = universities.indexOf(user.university)
                if (uniIdx >= 0) {
                    binding.spinnerProfileUniversity.setSelection(uniIdx)
                }
                ImageStorageHelper.loadCircularAvatar(this, binding.ivProfileAvatar, user.avatarPath)
            }
        }
    }

    private fun saveProfile() {
        val fullName = binding.etProfileFullName.text?.toString()?.trim().orEmpty()
        val phone = ValidationUtils.cleanPhone(binding.etProfilePhone.text?.toString().orEmpty())
        val university = binding.spinnerProfileUniversity.selectedItem?.toString().orEmpty()
        val newPassword = binding.etProfileNewPassword.text?.toString().orEmpty()

        if (fullName.isEmpty()) {
            binding.etProfileFullName.error = getString(R.string.error_empty_full_name)
            return
        }
        if (!ValidationUtils.isValidEgyptianPhone(phone)) {
            binding.etProfilePhone.error = getString(R.string.error_invalid_egypt_phone)
            return
        }
        if (newPassword.isNotEmpty() && newPassword.length < 6) {
            binding.etProfileNewPassword.error = getString(R.string.error_short_password)
            return
        }

        val userId = sessionManager.getUserId()
        if (userId == SessionManager.NO_USER_ID) return

        val avatarUriSnapshot = selectedAvatarUri
        binding.btnSaveProfile.isEnabled = false
        AppExecutors.runOnDiskIO {
            val savedAvatarPath = avatarUriSnapshot?.let { uri ->
                ImageStorageHelper.copyAndDownscaleImage(
                    applicationContext,
                    uri,
                    "avatars",
                    maxDimension = 512
                )
            }
            val updated = dbHelper.updateUserProfile(
                userId = userId,
                fullName = fullName,
                phone = phone,
                university = university,
                newPassword = newPassword.ifBlank { null },
                avatarPath = savedAvatarPath
            )
            val refreshedUser = dbHelper.getUserById(userId)

            AppExecutors.runOnMain {
                if (isFinishing || isDestroyed) return@runOnMain
                binding.btnSaveProfile.isEnabled = true
                if (updated && refreshedUser != null) {
                    sessionManager.saveSession(refreshedUser)
                    binding.etProfileNewPassword.setText("")
                    Toast.makeText(this, R.string.msg_profile_updated, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun logoutToLogin() {
        sessionManager.clearSession()
        val intent = Intent(this, MainDetailsActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }
}
