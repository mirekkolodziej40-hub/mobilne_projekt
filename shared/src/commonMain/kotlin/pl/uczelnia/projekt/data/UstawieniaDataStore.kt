package pl.uczelnia.projekt.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import okio.Path.Companion.toPath

/**
 * Ustawienia widziane przez warstwę stanu (AlertyViewModel) – interfejs, żeby w testach
 * podmienić DataStore na prostą implementację w pamięci.
 */
interface Ustawienia {
    val powiadomieniaWlaczone: Flow<Boolean>
    suspend fun ustawPowiadomienia(wlaczone: Boolean)

    /** Kody budynków wybranych przez użytkownika („moje budynki”). */
    val mojeBudynki: Flow<Set<String>>
    suspend fun przelaczBudynek(kod: String)

    /** Czas (ms) ostatniego udanego pobrania alertów z sieci – pokazywany przy danych offline. */
    val ostatniaSynchronizacja: Flow<Long?>
    suspend fun zapiszSynchronizacje(czasMs: Long)

    /** „Usuń moje dane”: profil, moje budynki i czas synchronizacji. */
    suspend fun usunDaneUzytkownika()
}

/** Dane z zakładki Profil – zapisywane tylko na urządzeniu, nie trafiają do zgłoszeń. */
data class DaneProfilu(val imie: String = "", val email: String = "")

class UstawieniaDataStore(private val dataStore: DataStore<Preferences>) : Ustawienia {
    companion object {
        val TRYB_CIEMNY = booleanPreferencesKey("tryb_ciemny")
        val POWIADOMIENIA = booleanPreferencesKey("powiadomienia")
        val MOJE_BUDYNKI = stringSetPreferencesKey("moje_budynki")
        val OSTATNIA_SYNCHRONIZACJA = longPreferencesKey("ostatnia_synchronizacja")
        val PROFIL_IMIE = stringPreferencesKey("profil_imie")
        val PROFIL_EMAIL = stringPreferencesKey("profil_email")
    }

    val trybCiemny: Flow<Boolean?> = dataStore.data.map { it[TRYB_CIEMNY] }

    /** Domyślnie wyłączone – powiadomienia włącza dopiero użytkownik, po wyrażeniu zgody. */
    override val powiadomieniaWlaczone: Flow<Boolean> = dataStore.data.map { it[POWIADOMIENIA] ?: false }

    override val mojeBudynki: Flow<Set<String>> = dataStore.data.map { it[MOJE_BUDYNKI] ?: emptySet() }

    override val ostatniaSynchronizacja: Flow<Long?> = dataStore.data.map { it[OSTATNIA_SYNCHRONIZACJA] }

    val profil: Flow<DaneProfilu> = dataStore.data.map {
        DaneProfilu(imie = it[PROFIL_IMIE].orEmpty(), email = it[PROFIL_EMAIL].orEmpty())
    }

    suspend fun zapiszTrybCiemny(ciemny: Boolean) {
        dataStore.edit { it[TRYB_CIEMNY] = ciemny }
    }

    override suspend fun ustawPowiadomienia(wlaczone: Boolean) {
        dataStore.edit { it[POWIADOMIENIA] = wlaczone }
    }

    override suspend fun przelaczBudynek(kod: String) {
        dataStore.edit {
            val obecne = it[MOJE_BUDYNKI] ?: emptySet()
            it[MOJE_BUDYNKI] = if (kod in obecne) obecne - kod else obecne + kod
        }
    }

    override suspend fun zapiszSynchronizacje(czasMs: Long) {
        dataStore.edit { it[OSTATNIA_SYNCHRONIZACJA] = czasMs }
    }

    suspend fun zapiszProfil(dane: DaneProfilu) {
        dataStore.edit {
            it[PROFIL_IMIE] = dane.imie.trim()
            it[PROFIL_EMAIL] = dane.email.trim()
        }
    }

    /** „Usuń moje dane” (RODO): profil, moje budynki i czas synchronizacji. Wygląd i zgoda zostają. */
    override suspend fun usunDaneUzytkownika() {
        dataStore.edit {
            it.remove(PROFIL_IMIE)
            it.remove(PROFIL_EMAIL)
            it.remove(MOJE_BUDYNKI)
            it.remove(OSTATNIA_SYNCHRONIZACJA)
        }
    }
}

/** Prosta walidacja e-maila z Profilu (pole opcjonalne). */
fun poprawnyEmail(email: String): Boolean {
    val e = email.trim()
    return e.isEmpty() || Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(e)
}

fun createDataStore(producePath: () -> String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(
        produceFile = { producePath().toPath() }
    )
