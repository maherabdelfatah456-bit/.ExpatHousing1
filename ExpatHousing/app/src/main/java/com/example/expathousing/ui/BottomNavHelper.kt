package com.example.expathousing.ui

import android.app.Activity
import android.content.Intent
import com.example.expathousing.R
import com.google.android.material.bottomnavigation.BottomNavigationView

object BottomNavHelper {
    fun setup(activity: Activity, bottomNav: BottomNavigationView, currentItemId: Int) {
        bottomNav.selectedItemId = currentItemId
        bottomNav.setOnItemSelectedListener { item ->
            if (item.itemId == currentItemId) return@setOnItemSelectedListener true
            val targetClass = when (item.itemId) {
                R.id.nav_home -> HomeActivity::class.java
                R.id.nav_favorites -> FavoritesActivity::class.java
                R.id.nav_add -> AddApartmentActivity::class.java
                R.id.nav_profile -> ProfileActivity::class.java
                else -> return@setOnItemSelectedListener false
            }
            val intent = Intent(activity, targetClass).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            activity.startActivity(intent)
            activity.overridePendingTransition(0, 0)
            true
        }
    }
}
