package com.example.yandexmaps

import android.app.Application
import com.yandex.mapkit.MapKitFactory

class App : Application() {
    override fun onCreate() {
        super.onCreate()

        val apiKey = assets.open("api.txt")
            .bufferedReader()
            .use { it.readText().trim() }

        MapKitFactory.setApiKey(apiKey)
        MapKitFactory.initialize(this)
    }
}
