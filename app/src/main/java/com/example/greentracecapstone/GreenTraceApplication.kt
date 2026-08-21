package com.example.greentracecapstone

import android.app.Application

class GreenTraceApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        ThemeManager.apply(this)
    }
}
