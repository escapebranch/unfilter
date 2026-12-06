package com.escapebranch.unfilter.core.connectivity

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.escapebranch.unfilter.core.logging.LoggingService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.net.InetAddress
import javax.inject.Inject
import javax.inject.Singleton

enum class ConnectivityStatus {
    CONNECTED,
    OFFLINE,
    SERVER_UNREACHABLE,
    UNKNOWN;

    fun statusMessage(): String = when (this) {
        CONNECTED -> "Connected to internet"
        OFFLINE -> "No internet connection"
        SERVER_UNREACHABLE -> "Update server is temporarily unavailable"
        UNKNOWN -> "Unable to determine connection status"
    }

    fun recoveryMessage(): String = when (this) {
        CONNECTED -> ""
        OFFLINE -> "Please connect to WiFi or mobile data and try again."
        SERVER_UNREACHABLE -> "Please try again later. The update server may be undergoing maintenance."
        UNKNOWN -> "Please check your network settings and try again."
    }
}

@Singleton
class ConnectivityService @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val _isOnline = MutableStateFlow(checkActiveNetwork())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    init {
        try {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            connectivityManager.registerNetworkCallback(
                request,
                object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) {
                        _isOnline.value = checkActiveNetwork()
                    }

                    override fun onLost(network: Network) {
                        _isOnline.value = checkActiveNetwork()
                    }

                    override fun onCapabilitiesChanged(
                        network: Network,
                        networkCapabilities: NetworkCapabilities,
                    ) {
                        _isOnline.value =
                            networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    }
                },
            )
        } catch (e: Exception) {
            LoggingService.error("Failed to register network callback", tag = "Connectivity", error = e)
        }
    }

    private fun checkActiveNetwork(): Boolean {
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun checkConnectivity(): ConnectivityStatus = withContext(Dispatchers.IO) {
        if (!checkActiveNetwork()) {
            return@withContext ConnectivityStatus.OFFLINE
        }
        val hosts = listOf("raw.githubusercontent.com", "google.com", "cloudflare.com")
        for (host in hosts) {
            try {
                val addr = InetAddress.getByName(host)
                if (addr.address.isNotEmpty()) {
                    return@withContext ConnectivityStatus.CONNECTED
                }
            } catch (_: Exception) {
            }
        }
        ConnectivityStatus.OFFLINE
    }

    suspend fun checkUpdateServerConnectivity(): ConnectivityStatus = withContext(Dispatchers.IO) {
        if (!checkActiveNetwork()) {
            return@withContext ConnectivityStatus.OFFLINE
        }
        try {
            val addr = InetAddress.getByName("raw.githubusercontent.com")
            if (addr.address.isNotEmpty()) {
                return@withContext ConnectivityStatus.CONNECTED
            }
        } catch (_: Exception) {
        }
        if (checkConnectivity() == ConnectivityStatus.CONNECTED) {
            ConnectivityStatus.SERVER_UNREACHABLE
        } else {
            ConnectivityStatus.OFFLINE
        }
    }
}
