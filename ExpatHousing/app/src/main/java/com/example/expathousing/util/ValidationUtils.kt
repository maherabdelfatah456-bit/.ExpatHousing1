package com.example.expathousing.util

import android.animation.ObjectAnimator
import android.view.View

object ValidationUtils {

    private val EGYPT_PHONE_REGEX = Regex("^01[0125][0-9]{8}$")

    fun isValidEgyptianPhone(phone: String): Boolean {
        val cleaned = phone.trim().replace(" ", "").replace("-", "")
        return EGYPT_PHONE_REGEX.matches(cleaned)
    }

    fun cleanPhone(phone: String): String {
        return phone.trim().replace(" ", "").replace("-", "")
    }

    fun formatWhatsAppInternational(phone: String): String {
        val cleaned = cleanPhone(phone)
        return when {
            cleaned.startsWith("+20") -> cleaned
            cleaned.startsWith("20") && cleaned.length >= 12 -> "+$cleaned"
            cleaned.startsWith("0") -> "+20${cleaned.substring(1)}"
            else -> "+20$cleaned"
        }
    }

    fun shakeView(view: View) {
        ObjectAnimator.ofFloat(
            view,
            "translationX",
            0f, -18f, 18f, -14f, 14f, -8f, 8f, 0f
        ).apply {
            duration = 380L
            start()
        }
    }
}
