package com.example.expathousing.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.expathousing.R
import com.example.expathousing.data.HousingDatabaseHelper
import com.example.expathousing.data.HousingDatabaseHelper.AvailabilityFilter
import com.example.expathousing.databinding.ViewhomeBinding
import com.example.expathousing.ui.adapter.ApartmentAdapter
import com.example.expathousing.util.AppExecutors
import com.example.expathousing.util.NotificationHelper
import com.example.expathousing.util.SessionManager

class HomeActivity : BaseRtlActivity() {

    private lateinit var binding: ViewhomeBinding
    private lateinit var dbHelper: HousingDatabaseHelper
    private lateinit var sessionManager: SessionManager
    private lateinit var adapter: ApartmentAdapter

    private var currentAvailability = AvailabilityFilter.ALL
    private var selectedUniversity: String? = null
    private var isFirstLoad = true
    private var spinnerInitialized = false

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ViewhomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = HousingDatabaseHelper.getInstance(this)
        sessionManager = SessionManager(this)

        setupRecyclerView()
        setupFilters()
        BottomNavHelper.setup(this, binding.bottomNav, R.id.nav_home)
        requestNotificationPermissionIfNeeded()

        binding.swipeRefreshHome.setColorSchemeResources(R.color.navy_primary, R.color.teal_accent)
        binding.swipeRefreshHome.setOnRefreshListener {
            loadApartments(showShimmer = false)
        }
    }

    override fun onResume() {
        super.onResume()
        binding.bottomNav.selectedItemId = R.id.nav_home
        verifySessionAndLoad()
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.hasNotificationPermission(this)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun setupRecyclerView() {
        adapter = ApartmentAdapter(
            onCardClick = { apartment ->
                val intent = Intent(this, ApartmentDetailsActivity::class.java).apply {
                    putExtra(ApartmentDetailsActivity.EXTRA_APARTMENT_ID, apartment.id)
                }
                startActivity(intent)
            },
            onFavoriteClick = { apartment ->
                val userId = sessionManager.getUserId()
                if (userId != SessionManager.NO_USER_ID) {
                    AppExecutors.runOnDiskIO {
                        dbHelper.toggleFavorite(userId, apartment.id)
                        loadApartments(showShimmer = false)
                    }
                }
            }
        )
        binding.rvApartments.layoutManager = LinearLayoutManager(this)
        binding.rvApartments.adapter = adapter
    }

    private fun setupFilters() {
        binding.chipGroupStatus.setOnCheckedStateChangeListener { _, checkedIds ->
            val checkedId = checkedIds.firstOrNull() ?: R.id.chipAll
            currentAvailability = when (checkedId) {
                R.id.chipAvailable -> AvailabilityFilter.AVAILABLE
                R.id.chipUnavailable -> AvailabilityFilter.UNAVAILABLE
                else -> AvailabilityFilter.ALL
            }
            loadApartments(showShimmer = false)
        }

        val allLabel = getString(R.string.all_universities)
        val universities = listOf(allLabel) + resources.getStringArray(R.array.universities_list).toList()
        val spinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, universities).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        binding.spinnerFilterUniversity.adapter = spinnerAdapter
        binding.spinnerFilterUniversity.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    val chosen = universities[position]
                    selectedUniversity = if (chosen == allLabel) null else chosen
                    if (spinnerInitialized) {
                        loadApartments(showShimmer = false)
                    }
                    spinnerInitialized = true
                }

                override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            }
    }

    private fun verifySessionAndLoad() {
        val userId = sessionManager.getUserId()
        if (userId == SessionManager.NO_USER_ID) {
            showInvalidSessionDialog()
            return
        }

        AppExecutors.runOnDiskIO {
            val user = dbHelper.getUserById(userId)
            AppExecutors.runOnMain {
                if (isFinishing || isDestroyed) return@runOnMain
                if (user == null) {
                    sessionManager.clearSession()
                    showInvalidSessionDialog()
                } else {
                    sessionManager.saveSession(user)
                    binding.tvUserName.text = getString(R.string.welcome_user, user.fullName)
                    loadApartments(showShimmer = isFirstLoad)
                    isFirstLoad = false
                }
            }
        }
    }

    private fun loadApartments(showShimmer: Boolean) {
        val userId = sessionManager.getUserId()
        if (userId == SessionManager.NO_USER_ID) return

        if (showShimmer) {
            binding.shimmerHome.visibility = View.VISIBLE
            binding.shimmerHome.startShimmer()
            binding.rvApartments.visibility = View.GONE
            binding.tvEmptyApartments.visibility = View.GONE
        }

        val availabilitySnapshot = currentAvailability
        val universitySnapshot = selectedUniversity

        AppExecutors.runOnDiskIO {
            val list = dbHelper.getApartments(userId, availabilitySnapshot, universitySnapshot)
            AppExecutors.runOnMain {
                if (isFinishing || isDestroyed) return@runOnMain
                binding.shimmerHome.stopShimmer()
                binding.shimmerHome.visibility = View.GONE
                binding.swipeRefreshHome.isRefreshing = false

                adapter.submitList(list)
                if (list.isEmpty()) {
                    binding.rvApartments.visibility = View.GONE
                    binding.tvEmptyApartments.visibility = View.VISIBLE
                } else {
                    binding.rvApartments.visibility = View.VISIBLE
                    binding.tvEmptyApartments.visibility = View.GONE
                }
            }
        }
    }

    private fun showInvalidSessionDialog() {
        AlertDialog.Builder(this)
            .setTitle(R.string.session_invalid_title)
            .setMessage(R.string.session_invalid_message)
            .setCancelable(false)
            .setPositiveButton(R.string.action_create_account) { _, _ ->
                val intent = Intent(this, TselActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
                startActivity(intent)
                finish()
            }
            .show()
    }
}
