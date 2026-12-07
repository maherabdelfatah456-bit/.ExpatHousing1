package com.example.expathousing.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.expathousing.R
import com.example.expathousing.data.HousingDatabaseHelper
import com.example.expathousing.databinding.ActivityAddApartmentBinding
import com.example.expathousing.ui.adapter.SelectedPhotosAdapter
import com.example.expathousing.util.AppExecutors
import com.example.expathousing.util.ImageStorageHelper
import com.example.expathousing.util.NotificationHelper
import com.example.expathousing.util.SessionManager
import com.example.expathousing.util.ValidationUtils

class AddApartmentActivity : BaseRtlActivity() {

    private lateinit var binding: ActivityAddApartmentBinding
    private lateinit var dbHelper: HousingDatabaseHelper
    private lateinit var sessionManager: SessionManager
    private lateinit var photosAdapter: SelectedPhotosAdapter

    private val selectedUris = mutableListOf<Uri>()

    private val pickImagesLauncher =
        registerForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
            if (!uris.isNullOrEmpty()) {
                selectedUris.clear()
                selectedUris.addAll(uris)
                photosAdapter.submitList(selectedUris)
                binding.tvPhotosCount.text =
                    getString(R.string.photos_selected_count, selectedUris.size)
                binding.tvPhotosCount.visibility = View.VISIBLE
                binding.rvSelectedPhotos.visibility = View.VISIBLE
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddApartmentBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = HousingDatabaseHelper.getInstance(this)
        sessionManager = SessionManager(this)

        BottomNavHelper.setup(this, binding.bottomNav, R.id.nav_add)

        val universities = resources.getStringArray(R.array.universities_list)
        val spinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, universities).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        binding.spinnerAptUniversity.adapter = spinnerAdapter

        photosAdapter = SelectedPhotosAdapter()
        binding.rvSelectedPhotos.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        binding.rvSelectedPhotos.adapter = photosAdapter

        binding.btnPickPhotos.setOnClickListener {
            pickImagesLauncher.launch("image/*")
        }

        binding.btnPublishApartment.setOnClickListener { publishApartment() }
    }

    override fun onResume() {
        super.onResume()
        binding.bottomNav.selectedItemId = R.id.nav_add
    }

    private fun publishApartment() {
        val title = binding.etAptTitle.text?.toString()?.trim().orEmpty()
        val university = binding.spinnerAptUniversity.selectedItem?.toString().orEmpty()
        val priceStr = binding.etAptPrice.text?.toString()?.trim().orEmpty()
        val bedsStr = binding.etAptBeds.text?.toString()?.trim().orEmpty()
        val phone = ValidationUtils.cleanPhone(binding.etLandlordPhone.text?.toString().orEmpty())
        val description = binding.etAptDescription.text?.toString()?.trim().orEmpty()
        val isAvailable = binding.switchAvailable.isChecked
        val hasWifi = binding.cbWifi.isChecked
        val hasAc = binding.cbAc.isChecked
        val hasWasher = binding.cbWasher.isChecked

        val price = priceStr.toDoubleOrNull()
        val beds = bedsStr.toIntOrNull()

        if (title.isEmpty()) {
            binding.etAptTitle.error = getString(R.string.error_apt_title)
            ValidationUtils.shakeView(binding.tilAptTitle)
            return
        }
        if (price == null || price <= 0) {
            binding.etAptPrice.error = getString(R.string.error_apt_price)
            ValidationUtils.shakeView(binding.tilAptPrice)
            return
        }
        if (beds == null || beds <= 0) {
            binding.etAptBeds.error = getString(R.string.error_apt_beds)
            ValidationUtils.shakeView(binding.tilAptBeds)
            return
        }
        if (!ValidationUtils.isValidEgyptianPhone(phone)) {
            binding.etLandlordPhone.error = getString(R.string.error_invalid_egypt_phone)
            ValidationUtils.shakeView(binding.tilLandlordPhone)
            return
        }
        if (description.isEmpty()) {
            binding.etAptDescription.error = getString(R.string.error_apt_description)
            ValidationUtils.shakeView(binding.tilAptDescription)
            return
        }

        val ownerId = sessionManager.getUserId()
        if (ownerId == SessionManager.NO_USER_ID) return

        val urisCopy = selectedUris.toList()
        val userUniversity = sessionManager.getUniversity()

        binding.btnPublishApartment.isEnabled = false
        AppExecutors.runOnDiskIO {
            val savedPaths = urisCopy.mapNotNull { uri ->
                ImageStorageHelper.copyAndDownscaleImage(
                    applicationContext,
                    uri,
                    "apartment_images"
                )
            }

            val insertedId = dbHelper.insertApartment(
                ownerId = ownerId,
                title = title,
                university = university,
                price = price,
                isAvailable = isAvailable,
                hasWifi = hasWifi,
                hasAc = hasAc,
                hasWasher = hasWasher,
                beds = beds,
                description = description,
                landlordPhone = phone,
                imagePaths = savedPaths
            )

            AppExecutors.runOnMain {
                if (isFinishing || isDestroyed) return@runOnMain
                binding.btnPublishApartment.isEnabled = true
                if (insertedId > 0) {
                    if (isAvailable && university.equals(userUniversity, ignoreCase = true)) {
                        NotificationHelper.showNewApartmentNotification(
                            applicationContext,
                            insertedId,
                            title,
                            university
                        )
                    }
                    Toast.makeText(this, R.string.msg_apartment_added, Toast.LENGTH_SHORT).show()
                    val intent = Intent(this, HomeActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }
                    startActivity(intent)
                    finish()
                }
            }
        }
    }
}
