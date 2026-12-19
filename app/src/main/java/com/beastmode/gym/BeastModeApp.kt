package com.beastmode.gym

import android.app.Application
import com.beastmode.gym.data.local.BeastModeDatabase
import com.beastmode.gym.data.local.seed.DatabaseSeeder
import com.beastmode.gym.data.local.seed.DevDataSeeder
import com.beastmode.gym.data.repository.BeastModeRepositoryImpl
import com.beastmode.gym.domain.repository.BeastModeRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BeastModeApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: BeastModeDatabase by lazy {
        BeastModeDatabase.getInstance(this)
    }

    val repository: BeastModeRepository by lazy {
        val seeder = DatabaseSeeder(this, database)
        val devSeeder = DevDataSeeder(this, database)
        BeastModeRepositoryImpl(this, database, seeder, devSeeder)
    }

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            repository.ensureSeeded()
        }
    }
}
