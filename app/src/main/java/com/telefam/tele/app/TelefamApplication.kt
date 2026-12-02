package com.telefam.tele.app

import android.app.Application
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.telefam.tele.app.data.TelefamProfileRepository
import com.telefam.tele.app.data.local.TelefamRoomDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class TelefamApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        schedulePendingSyncIfNeeded()
        registerConnectivitySyncObserver()
    }

    private fun schedulePendingSyncIfNeeded() {
        appScope.launch {
            runCatching {
                val pending = TelefamRoomDatabase.getInstance(this@TelefamApplication)
                    .profileDao()
                    .getAllPendingOps()
                if (pending.isNotEmpty()) {
                    TelefamProfileRepository.scheduleWorkManagerSync(this@TelefamApplication)
                }
            }
        }
    }

    private fun registerConnectivitySyncObserver() {
        runCatching {
            val cm = getSystemService(ConnectivityManager::class.java) ?: return
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    appScope.launch {
                        runCatching {
                            val pending = TelefamRoomDatabase.getInstance(this@TelefamApplication)
                                .profileDao()
                                .getAllPendingOps()
                            if (pending.isNotEmpty()) {
                                TelefamProfileRepository(this@TelefamApplication).syncPendingOperations()
                            }
                        }
                    }
                }
            })
        }
    }
}
