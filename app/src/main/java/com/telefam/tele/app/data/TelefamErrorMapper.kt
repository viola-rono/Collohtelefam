package com.telefam.tele.app.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.telefam.tele.app.R
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

sealed class TelefamApiFailure(val userMessage: String) {
    class NoInternet(message: String) : TelefamApiFailure(message)
    class CooldownActive(
        val remainingSeconds: Long,
        val nextCooldownSeconds: Long,
        val attemptCount: Int,
        message: String
    ) : TelefamApiFailure(message)

    class Unauthorized(message: String) : TelefamApiFailure(message)
    class ServerCode(val code: String, message: String) : TelefamApiFailure(message)
    class GenericError(message: String) : TelefamApiFailure(message)
}

object TelefamErrorMapper {
    fun noInternetMessage(context: Context): String =
        context.getString(R.string.telefam_error_no_internet)

    fun genericErrorMessage(context: Context): String =
        context.getString(R.string.telefam_error_generic)

    fun isNetworkAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val hasValidatedOrTransport =
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
        return hasInternet && hasValidatedOrTransport
    }

    fun sanitizeThrowable(context: Context, throwable: Throwable): TelefamApiFailure {
        if (!isNetworkAvailable(context)) {
            return TelefamApiFailure.NoInternet(noInternetMessage(context))
        }
        return when (throwable) {
            is UnknownHostException,
            is ConnectException,
            is SocketTimeoutException -> {
                if (!isNetworkAvailable(context)) {
                    TelefamApiFailure.NoInternet(noInternetMessage(context))
                } else {
                    TelefamApiFailure.GenericError(genericErrorMessage(context))
                }
            }

            is IOException -> TelefamApiFailure.GenericError(genericErrorMessage(context))
            else -> TelefamApiFailure.GenericError(genericErrorMessage(context))
        }
    }
}
