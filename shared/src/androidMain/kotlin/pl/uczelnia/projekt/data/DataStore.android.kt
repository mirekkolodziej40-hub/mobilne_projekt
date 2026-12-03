package pl.uczelnia.projekt.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences

private lateinit var INSTANCE: DataStore<Preferences>

fun getDataStore(context: Context): DataStore<Preferences> {
    if (!::INSTANCE.isInitialized) {
        INSTANCE = createDataStore {
            context.applicationContext.filesDir.resolve("ustawienia.preferences_pb").absolutePath
        }
    }
    return INSTANCE
}
