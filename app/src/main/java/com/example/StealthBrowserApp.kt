package com.example

import android.app.Application
import com.example.data.BrowserRepository
import com.example.data.local.AppDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.model.EngineCapabilities
import com.example.privacy.SessionIsolationManager

class StealthBrowserApp : Application() {

    lateinit var repository: BrowserRepository
        private set

    lateinit var engineCapabilities: EngineCapabilities
        private set

    override fun onCreate() {
        super.onCreate()
        val db = AppDatabase.getInstance(this)
        val settingsStore = SettingsDataStore(this)
        repository = BrowserRepository(db, settingsStore)
        engineCapabilities = SessionIsolationManager.detectCapabilities(this)
    }
}
