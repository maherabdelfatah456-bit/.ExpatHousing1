package com.example.expathousing

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.example.expathousing.util.NotificationHelper

class ExpatHousingApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("ar"))
        NotificationHelper.createNotificationChannel(this)
    }
}
