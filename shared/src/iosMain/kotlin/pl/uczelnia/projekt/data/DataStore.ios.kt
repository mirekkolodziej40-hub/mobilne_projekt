package pl.uczelnia.projekt.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

private var INSTANCE: DataStore<Preferences>? = null

@OptIn(ExperimentalForeignApi::class)
fun getDataStore(): DataStore<Preferences> {
    if (INSTANCE == null) {
        INSTANCE = createDataStore {
            val documentDirectory = NSFileManager.defaultManager.URLForDirectory(
                directory = NSDocumentDirectory,
                inDomain = NSUserDomainMask,
                appropriateForURL = null,
                create = false,
                error = null,
            )
            requireNotNull(documentDirectory?.path) + "/ustawienia.preferences_pb"
        }
    }
    return INSTANCE!!
}
