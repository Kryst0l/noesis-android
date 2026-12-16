package com.noesis.app

import android.app.Application
import com.noesis.app.data.local.CognitiveRepository
import com.noesis.app.data.local.FullBackupManager
import com.noesis.app.data.local.NoesisDatabase
import com.noesis.app.data.local.UserPreferencesRepository
import com.noesis.app.feature.focus.AmbientSoundEngine
import com.noesis.app.gatekeeper.GatekeeperMonitorService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class NoesisApplication : Application() {

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: NoesisDatabase by lazy { NoesisDatabase.getInstance(this) }
    val preferences: UserPreferencesRepository by lazy { UserPreferencesRepository(this) }
    val repository: CognitiveRepository by lazy { CognitiveRepository(database, preferences) }

    private var autoBackupDebounceJob: Job? = null

    fun scheduleRollingAutoBackup() {
        autoBackupDebounceJob?.cancel()
        autoBackupDebounceJob = appScope.launch {
            delay(4000L)
            val s = preferences.settingsFlow.first()
            if (s.autoBackupEnabled) {
                FullBackupManager.writeRollingAutoBackup(this@NoesisApplication, repository)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        AmbientSoundEngine.attach(this)
        preferences.onSettingsMutated = { scheduleRollingAutoBackup() }
        repository.onDataMutated = { scheduleRollingAutoBackup() }

        appScope.launch {
            repository.ensureSeeded()
            val settings = preferences.settingsFlow.first()
            if (settings.gatekeeperEnabled) {
                GatekeeperMonitorService.syncRunningState(this@NoesisApplication, true)
            }
        }
    }
}
