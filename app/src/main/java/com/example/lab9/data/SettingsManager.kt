package com.example.lab9.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar

val Context.dataStore by preferencesDataStore(name = "settings")

class SettingsManager(private val context: Context) {
    companion object {
        val SELECTED_DATE_KEY = longPreferencesKey("selected_date")
        val SORT_ORDER_KEY = stringPreferencesKey("sort_order")
    }

    private val defaultDate: Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val selectedDate: Flow<Long> = context.dataStore.data
        .map { prefs -> prefs[SELECTED_DATE_KEY] ?: defaultDate }

    val sortOrder: Flow<String> = context.dataStore.data
        .map { prefs -> prefs[SORT_ORDER_KEY] ?: "DATE_ASC" } // DATE_ASC, DATE_DESC, ALPHABET

    suspend fun saveDate(dateMillis: Long) {
        context.dataStore.edit { it[SELECTED_DATE_KEY] = dateMillis }
    }

    suspend fun saveSortOrder(order: String) {
        context.dataStore.edit { it[SORT_ORDER_KEY] = order }
    }
}