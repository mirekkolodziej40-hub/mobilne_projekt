package pl.uczelnia.projekt.data.db

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.runBlocking
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID
import kotlin.test.Test

class MigracjaBazyIosTest {

    @Test
    fun migracja_1_2_zachowuje_dane() = runBlocking {
        val sciezka = "${NSTemporaryDirectory()}migracja-${NSUUID().UUIDString}.db"
        utworzBazeWersji1(sciezka)

        val baza = Room.databaseBuilder<AppDatabase>(name = sciezka)
            .setDriver(BundledSQLiteDriver())
            .addMigrations(MIGRACJA_1_2)
            .build()
        try {
            sprawdzDanePoMigracji(baza)
        } finally {
            baza.close()
        }
    }
}
