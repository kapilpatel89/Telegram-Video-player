package com.kaps.telegramvideo

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class TelegramVideoApp : Application() {
    override fun onCreate() {
        super.onCreate()
        android.util.Log.d("TelegramVideoApp", "Application onCreate - Loading tdjni")
        try {
            System.loadLibrary("tdjni")
            android.util.Log.d("TelegramVideoApp", "tdjni loaded successfully")
        } catch (t: Throwable) {
            android.util.Log.e("TelegramVideoApp", "CRITICAL ERROR: Failed to load tdjni: ${t.message}")
            t.printStackTrace()
        }
    }
}
