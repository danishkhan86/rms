package com.example.restaurantreviews.data.city

import android.content.Context
import android.telephony.TelephonyManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/** The country the app is locked to (#14). [code] is the ISO 3166 code, e.g. "PK". */
data class Country(val code: String, val name: String, val fromLocation: Boolean) {
    val sourceLabel: String get() = if (fromLocation) "from your location" else "from your mobile network"
}

/**
 * Country lock: the app works only in the user's own country. The country comes from the phone's
 * location (OpenStreetMap reverse lookup), else from the mobile network / SIM. The user cannot
 * pick it by hand. When the phone is in a new country (travelling), the lock moves there.
 *
 * [code] is also meant for future Google requests (region restriction, CLAUDE.md rule 4).
 */
class CountryLock(private val context: Context, private val nominatim: NominatimApi) {
    private val prefs = context.getSharedPreferences("country_prefs", Context.MODE_PRIVATE)

    private val _country = MutableStateFlow(load())
    val country: StateFlow<Country?> = _country.asStateFlow()

    /** One-time message after the country changed, e.g. "You are now in United Arab Emirates…". */
    private val _notice = MutableStateFlow<String?>(null)
    val notice: StateFlow<String?> = _notice.asStateFlow()

    /** ISO code of the locked country (upper case), or null if not detected yet. */
    val code: String? get() = _country.value?.code

    fun noticeShown() { _notice.value = null }

    /**
     * Detects the country again: phone location first, then the mobile network, then the SIM.
     * Keeps the saved country when nothing is available (e.g. offline, location off, no SIM).
     */
    suspend fun refresh(): Country? {
        val location = runCatching { LocationHelper.currentLocation(context) }.getOrNull()
        if (location != null) {
            try {
                val found = nominatim.reverseCountry(location.latitude, location.longitude)
                if (found != null) return set(found.first, found.second, fromLocation = true)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // offline: fall back to the mobile network below
            }
        }
        networkCountry()?.let { return set(it, displayName(it), fromLocation = false) }
        return _country.value
    }

    /** Called when the phone's location was looked up anyway (e.g. "Use my current location"). */
    fun setFromLocation(code: String, name: String) {
        if (code.isNotBlank()) set(code, name, fromLocation = true)
    }

    /** True when [countryCode] is outside the locked country (unknown codes are allowed). */
    fun isOutside(countryCode: String?): Boolean {
        val locked = code ?: return false
        return !countryCode.isNullOrBlank() && !countryCode.equals(locked, ignoreCase = true)
    }

    private fun set(code: String, name: String, fromLocation: Boolean): Country {
        val upper = code.uppercase(Locale.ROOT)
        val country = Country(upper, name.ifBlank { displayName(upper) }, fromLocation)
        val old = _country.value
        if (old != null && old.code != upper) {
            _notice.value = "You are now in ${country.name}. Choose a city there."
        }
        // A location result is more exact than the network; keep its source label when the code is the same
        val keep = old != null && old.code == upper && old.fromLocation && !fromLocation
        if (!keep) {
            _country.value = country
            prefs.edit()
                .putString(KEY_CODE, country.code)
                .putString(KEY_NAME, country.name)
                .putBoolean(KEY_FROM_LOCATION, country.fromLocation)
                .apply()
        }
        return _country.value ?: country
    }

    private fun load(): Country? {
        val code = prefs.getString(KEY_CODE, null) ?: return null
        return Country(code, prefs.getString(KEY_NAME, null) ?: displayName(code), prefs.getBoolean(KEY_FROM_LOCATION, false))
    }

    /** Country of the mobile network the phone is on, else of the SIM card. No permission needed. */
    private fun networkCountry(): String? {
        val tm = context.getSystemService(TelephonyManager::class.java) ?: return null
        return listOf(
            runCatching { tm.networkCountryIso }.getOrNull(),
            runCatching { tm.simCountryIso }.getOrNull(),
        ).firstOrNull { !it.isNullOrBlank() && it.length == 2 }?.uppercase(Locale.ROOT)
    }

    private fun displayName(code: String): String =
        Locale("", code).getDisplayCountry(Locale.ENGLISH).ifBlank { code }

    private companion object {
        const val KEY_CODE = "code"
        const val KEY_NAME = "name"
        const val KEY_FROM_LOCATION = "from_location"
    }
}
