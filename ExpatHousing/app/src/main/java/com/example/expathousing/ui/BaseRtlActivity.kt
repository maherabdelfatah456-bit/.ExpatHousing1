package com.example.expathousing.ui

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity

open class BaseRtlActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL
    }
}
