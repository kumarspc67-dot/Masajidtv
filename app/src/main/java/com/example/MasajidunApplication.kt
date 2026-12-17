package com.example

import android.app.Application
import com.example.data.local.MasajidunDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.remote.AladhanApiService
import com.example.data.remote.GeocodingApiService
import com.example.data.remote.LocalWebTvServer
import com.example.data.remote.NetworkMonitor
import com.example.data.repository.MasajidunRepository

class MasajidunApplication : Application() {
    lateinit var repository: MasajidunRepository
        private set

    lateinit var webTvServer: LocalWebTvServer
        private set

    override fun onCreate() {
        super.onCreate()
        val settingsDataStore = SettingsDataStore(this)
        val database = MasajidunDatabase.getInstance(this)
        val apiService = AladhanApiService.create()
        val geocodingApiService = GeocodingApiService.create()
        val networkMonitor = NetworkMonitor(this)
        repository = MasajidunRepository(
            context = this,
            settingsDataStore = settingsDataStore,
            database = database,
            apiService = apiService,
            geocodingApiService = geocodingApiService,
            networkMonitor = networkMonitor
        )
        webTvServer = LocalWebTvServer(this)
    }
}
