package pl.uczelnia.projekt

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import pl.uczelnia.projekt.data.db.AppDatabase

class Zaleznosci(
    val db: AppDatabase,
    val datastore: DataStore<Preferences>,
    // Etap 6: powiadomienia lokalne (implementacja platformowa)
    val powiadomienia: Powiadomienia
)
