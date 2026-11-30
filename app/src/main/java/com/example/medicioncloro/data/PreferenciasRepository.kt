package com.example.medicioncloro.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "preferencias_cloro")

class PreferenciasRepository(private val context: Context) {
    companion object {
        private val NOTIF_ACTIVAS = booleanPreferencesKey("notif_activas")
    }

    val notifActivas = context.dataStore.data.map { it[NOTIF_ACTIVAS] ?: true }

    suspend fun guardarNotif(activas: Boolean) {
        context.dataStore.edit { it[NOTIF_ACTIVAS] = activas }
    }
}