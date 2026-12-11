package pl.uczelnia.projekt.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okio.Path.Companion.toPath

/** Ustawienie powiadomień widziane przez warstwę stanu (zadanie 7.3) – łatwe do podmiany w testach. */
interface Ustawienia {
    val powiadomieniaWlaczone: Flow<Boolean>
    suspend fun ustawPowiadomienia(wlaczone: Boolean)
}

class UstawieniaDataStore(private val dataStore: DataStore<Preferences>) : Ustawienia {
    companion object {
        val TRYB_CIEMNY = booleanPreferencesKey("tryb_ciemny")
        val POWIADOMIENIA = booleanPreferencesKey("powiadomienia")
    }

    val trybCiemny: Flow<Boolean?> = dataStore.data.map { it[TRYB_CIEMNY] }

    /** Domyślnie wyłączone – powiadomienia włącza dopiero użytkownik, po wyrażeniu zgody. */
    override val powiadomieniaWlaczone: Flow<Boolean> = dataStore.data.map { it[POWIADOMIENIA] ?: false }

    suspend fun zapiszTrybCiemny(ciemny: Boolean) {
        dataStore.edit { it[TRYB_CIEMNY] = ciemny }
    }

    override suspend fun ustawPowiadomienia(wlaczone: Boolean) {
        dataStore.edit { it[POWIADOMIENIA] = wlaczone }
    }
}

fun createDataStore(producePath: () -> String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(
        produceFile = { producePath().toPath() }
    )
