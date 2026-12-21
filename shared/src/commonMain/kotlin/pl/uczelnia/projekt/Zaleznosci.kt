package pl.uczelnia.projekt

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import pl.uczelnia.projekt.data.DbIncydentRepository
import pl.uczelnia.projekt.data.IncydentRepository
import pl.uczelnia.projekt.data.db.AppDatabase

class Zaleznosci(
    val db: AppDatabase,
    val datastore: DataStore<Preferences>,
    // Etap 6: powiadomienia lokalne (implementacja platformowa)
    val powiadomienia: Powiadomienia
) {
    /** „Moje zgłoszenia” (Room). Zakres aplikacji, nie ekranu – zapis kończy się także po jego zamknięciu. */
    val zgloszenia: IncydentRepository by lazy {
        DbIncydentRepository(db, CoroutineScope(SupervisorJob() + Dispatchers.Default))
    }
}
