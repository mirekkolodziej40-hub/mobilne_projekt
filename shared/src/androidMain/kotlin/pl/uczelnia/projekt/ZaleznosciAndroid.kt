package pl.uczelnia.projekt

import android.content.Context
import pl.uczelnia.projekt.data.getDataStore
import pl.uczelnia.projekt.data.db.getDatabase

fun zaleznosciAndroid(context: Context): Zaleznosci {
    return Zaleznosci(
        db = getDatabase(context),
        datastore = getDataStore(context),
        powiadomienia = PowiadomieniaAndroid(context.applicationContext)
    )
}
