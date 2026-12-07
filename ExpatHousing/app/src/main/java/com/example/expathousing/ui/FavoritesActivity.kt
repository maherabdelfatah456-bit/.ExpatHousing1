package com.example.expathousing.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.expathousing.R
import com.example.expathousing.data.HousingDatabaseHelper
import com.example.expathousing.databinding.ActivityFavoritesBinding
import com.example.expathousing.ui.adapter.ApartmentAdapter
import com.example.expathousing.util.AppExecutors
import com.example.expathousing.util.SessionManager

class FavoritesActivity : BaseRtlActivity() {

    private lateinit var binding: ActivityFavoritesBinding
    private lateinit var dbHelper: HousingDatabaseHelper
    private lateinit var sessionManager: SessionManager
    private lateinit var adapter: ApartmentAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFavoritesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = HousingDatabaseHelper.getInstance(this)
        sessionManager = SessionManager(this)

        BottomNavHelper.setup(this, binding.bottomNav, R.id.nav_favorites)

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
                        loadFavorites()
                    }
                }
            }
        )
        binding.rvFavorites.layoutManager = LinearLayoutManager(this)
        binding.rvFavorites.adapter = adapter
    }

    override fun onResume() {
        super.onResume()
        binding.bottomNav.selectedItemId = R.id.nav_favorites
        loadFavorites()
    }

    private fun loadFavorites() {
        val userId = sessionManager.getUserId()
        if (userId == SessionManager.NO_USER_ID) return
        AppExecutors.runOnDiskIO {
            val list = dbHelper.getFavoriteApartments(userId)
            AppExecutors.runOnMain {
                if (isFinishing || isDestroyed) return@runOnMain
                adapter.submitList(list)
                if (list.isEmpty()) {
                    binding.rvFavorites.visibility = View.GONE
                    binding.tvEmptyFavorites.visibility = View.VISIBLE
                } else {
                    binding.rvFavorites.visibility = View.VISIBLE
                    binding.tvEmptyFavorites.visibility = View.GONE
                }
            }
        }
    }
}
