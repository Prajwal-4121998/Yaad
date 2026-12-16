package com.example.yaad

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class YaadApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppCheckSetup.install()
    }
}
