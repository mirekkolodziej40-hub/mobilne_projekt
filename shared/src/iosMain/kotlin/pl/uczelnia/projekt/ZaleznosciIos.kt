package pl.uczelnia.projekt

import pl.uczelnia.projekt.data.getDataStore
import pl.uczelnia.projekt.data.db.getDatabase

@OptIn(kotlin.experimental.ExperimentalNativeApi::class)
fun zaleznosciIos(): Zaleznosci {
    TrybDeweloperski.wlaczony = kotlin.native.Platform.isDebugBinary
    return Zaleznosci(
        db = getDatabase(),
        datastore = getDataStore(),
        powiadomienia = PowiadomieniaIos()
    )
}
