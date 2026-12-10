package com.example.restaurantreviews.data.places

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.example.restaurantreviews.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest

/**
 * Holds the Google Places API key: one typed in the app's Settings screen wins,
 * otherwise the one built into the APK (MAPS_API_KEY secret on GitHub), if any.
 */
class ApiKeyStore(context: Context) {
    private val prefs = context.getSharedPreferences("places_prefs", Context.MODE_PRIVATE)

    private val _key = MutableStateFlow(effectiveKey())
    val key: StateFlow<String> = _key.asStateFlow()

    val userKey: String get() = prefs.getString(PREF_KEY, "").orEmpty()
    val hasBuiltInKey: Boolean get() = BuildConfig.PLACES_API_KEY.isNotBlank()

    fun save(value: String) {
        prefs.edit().putString(PREF_KEY, value.trim()).apply()
        _key.value = effectiveKey()
    }

    private fun effectiveKey(): String = userKey.ifBlank { BuildConfig.PLACES_API_KEY }

    private companion object {
        const val PREF_KEY = "api_key"
    }
}

/** SHA-1 of the APK signing certificate, needed when the API key is restricted to Android apps. */
object AppSignature {
    @Suppress("DEPRECATION")
    fun sha1(context: Context, separator: String = ""): String = runCatching {
        val pm = context.packageManager
        val signatures = if (Build.VERSION.SDK_INT >= 28) {
            pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                .signingInfo?.apkContentsSigners
        } else {
            pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures
        }
        val cert = signatures?.firstOrNull()?.toByteArray() ?: return ""
        MessageDigest.getInstance("SHA-1").digest(cert).joinToString(separator) { "%02X".format(it) }
    }.getOrDefault("")
}
