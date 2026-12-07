package com.example.expathousing.util

import android.content.Context
import android.content.SharedPreferences
import com.example.expathousing.model.User

class SessionManager(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveSession(user: User) {
        prefs.edit()
            .putLong(KEY_USER_ID, user.id)
            .putString(KEY_USERNAME, user.username)
            .putString(KEY_FULL_NAME, user.fullName)
            .putString(KEY_UNIVERSITY, user.university)
            .apply()
    }

    fun getUserId(): Long = prefs.getLong(KEY_USER_ID, NO_USER_ID)

    fun getUsername(): String = prefs.getString(KEY_USERNAME, "") ?: ""

    fun getFullName(): String = prefs.getString(KEY_FULL_NAME, "") ?: ""

    fun getUniversity(): String = prefs.getString(KEY_UNIVERSITY, "") ?: ""

    fun isLoggedIn(): Boolean = getUserId() != NO_USER_ID

    fun clearSession() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS_NAME = "expat_housing_session"
        private const val KEY_USER_ID = "key_user_id"
        private const val KEY_USERNAME = "key_username"
        private const val KEY_FULL_NAME = "key_full_name"
        private const val KEY_UNIVERSITY = "key_university"
        const val NO_USER_ID = -1L
    }
}
