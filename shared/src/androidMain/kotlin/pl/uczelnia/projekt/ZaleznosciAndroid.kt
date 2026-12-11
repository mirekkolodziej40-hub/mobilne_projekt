package pl.uczelnia.projekt

import android.content.Context
import android.content.pm.ApplicationInfo
import pl.uczelnia.projekt.data.getDataStore
import pl.uczelnia.projekt.data.db.getDatabase

fun zaleznosciAndroid(context: Context): Zaleznosci {
    TrybDeweloperski.wlaczony = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    return Zaleznosci(
        db = getDatabase(context),
        datastore = getDataStore(context),
        powiadomienia = PowiadomieniaAndroid(context.applicationContext)
    )
}
