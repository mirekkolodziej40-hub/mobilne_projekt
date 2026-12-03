package pl.uczelnia.projekt.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okio.Path.Companion.toPath

class UstawieniaDataStore(private val dataStore: DataStore<Preferences>) {
    companion object {
        val TRYB_CIEMNY = booleanPreferencesKey("tryb_ciemny")
        val POWIADOMIENIA = booleanPreferencesKey("powiadomienia")
    }

    val trybCiemny: Flow<Boolean?> = dataStore.data.map { it[TRYB_CIEMNY] }
    val powiadomienia: Flow<Boolean?> = dataStore.data.map { it[POWIADOMIENIA] }

    suspend fun zapiszTrybCiemny(ciemny: Boolean) {
        dataStore.edit { it[TRYB_CIEMNY] = ciemny }
    }

    suspend fun zapiszPowiadomienia(wlaczone: Boolean) {
        dataStore.edit { it[POWIADOMIENIA] = wlaczone }
    }
}

fun createDataStore(producePath: () -> String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(
        produceFile = { producePath().toPath() }
    )
