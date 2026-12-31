package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.atsPreferencesDataStore by preferencesDataStore(name = "ats_pasuruan_prefs")

class PreferencesStore(private val context: Context) {
    private val maskNisnKey = booleanPreferencesKey("mask_nisn")
    private val activeSemesterKey = stringPreferencesKey("active_semester")

    val maskNisnFlow: Flow<Boolean> = context.atsPreferencesDataStore.data
        .map { prefs -> prefs[maskNisnKey] ?: false }

    val activeSemesterFlow: Flow<String> = context.atsPreferencesDataStore.data
        .map { prefs -> prefs[activeSemesterKey] ?: PasuruanRegions.currentDefaultSemester }

    suspend fun setMaskNisn(enabled: Boolean) {
        context.atsPreferencesDataStore.edit { prefs ->
            prefs[maskNisnKey] = enabled
        }
    }

    suspend fun setActiveSemester(semester: String) {
        context.atsPreferencesDataStore.edit { prefs ->
            prefs[activeSemesterKey] = semester
        }
    }
}
