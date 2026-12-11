package pl.uczelnia.projekt

import pl.uczelnia.projekt.data.getDataStore
import pl.uczelnia.projekt.data.db.getDatabase

fun zaleznosciIos(): Zaleznosci {
    return Zaleznosci(
        db = getDatabase(),
        datastore = getDataStore(),
        powiadomienia = PowiadomieniaIos()
    )
}
