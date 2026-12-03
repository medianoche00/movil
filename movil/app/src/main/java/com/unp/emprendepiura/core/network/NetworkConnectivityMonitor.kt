package com.unp.emprendepiura.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/*
 * Archivo: NetworkConnectivityMonitor.kt
 * Proposito: Monitorear en tiempo real el estado de conexion (Wi-Fi / datos moviles)
 *            mediante ConnectivityManager.NetworkCallback sin consumo adicional de bateria.
 */
object NetworkConnectivityMonitor {

    fun hayConexionActual(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val activeNetwork = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return false
        val tieneInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val validada = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        return tieneInternet && validada
    }
}

@Composable
fun rememberIsOnline(): State<Boolean> {
    val context = LocalContext.current.applicationContext
    val isOnline = remember {
        mutableStateOf(NetworkConnectivityMonitor.hayConexionActual(context))
    }

    DisposableEffect(context) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (cm == null) {
            return@DisposableEffect onDispose {}
        }

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                isOnline.value = NetworkConnectivityMonitor.hayConexionActual(context)
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                val ok = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                isOnline.value = ok || NetworkConnectivityMonitor.hayConexionActual(context)
            }

            override fun onLost(network: Network) {
                isOnline.value = NetworkConnectivityMonitor.hayConexionActual(context)
            }

            override fun onUnavailable() {
                isOnline.value = false
            }
        }

        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()

        runCatching {
            cm.registerNetworkCallback(request, callback)
        }

        onDispose {
            runCatching { cm.unregisterNetworkCallback(callback) }
        }
    }

    return isOnline
}
