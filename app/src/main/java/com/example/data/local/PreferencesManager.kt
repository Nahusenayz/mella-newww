package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.mellaDataStore: DataStore<Preferences> by preferencesDataStore(name = "mella_prefs")

data class MellaPreferences(
    val language: AppLanguage = AppLanguage.EN,
    val activeLocationId: String = "bole",
    val radiusKm: Int = 10
)

class PreferencesManager(private val context: Context) {
    private val languageKey = stringPreferencesKey("language_code")
    private val locationKey = stringPreferencesKey("active_location_id")
    private val radiusKey = intPreferencesKey("radius_km")

    val preferences: Flow<MellaPreferences> = context.mellaDataStore.data.map { prefs ->
        val langCode = prefs[languageKey] ?: AppLanguage.EN.code
        val lang = if (langCode == AppLanguage.AM.code) AppLanguage.AM else AppLanguage.EN
        MellaPreferences(
            language = lang,
            activeLocationId = prefs[locationKey] ?: "bole",
            radiusKm = prefs[radiusKey] ?: 10
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.mellaDataStore.edit { it[languageKey] = language.code }
    }

    suspend fun setActiveLocation(locationId: String) {
        context.mellaDataStore.edit { it[locationKey] = locationId }
    }

    suspend fun setRadiusKm(radiusKm: Int) {
        context.mellaDataStore.edit { it[radiusKey] = radiusKm }
    }
}
