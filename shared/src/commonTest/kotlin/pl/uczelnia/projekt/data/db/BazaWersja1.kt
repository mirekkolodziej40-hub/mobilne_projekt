package pl.uczelnia.projekt.data.db

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.flow.first
import pl.uczelnia.projekt.data.Priorytet
import kotlin.test.assertEquals

/**
 * Tworzy plik bazy w wersji 1 z przykładowymi danymi.
 * Schemat to wersja 2 (`shared/schemas/.../2.json`) bez kolumny `rozwiazany` – wersji 1 nie ma w historii repozytorium.
 */
fun utworzBazeWersji1(sciezka: String) {
    val polaczenie = BundledSQLiteDriver().open(sciezka)
    try {
        listOf(
            "CREATE TABLE `alerty` (`id` TEXT NOT NULL, `tytul` TEXT NOT NULL, `tresc` TEXT NOT NULL, " +
                "`czas` TEXT NOT NULL, `priorytetWartosc` INTEGER NOT NULL, `tagiStr` TEXT NOT NULL, PRIMARY KEY(`id`))",
            "CREATE TABLE `budynki` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `nazwa` TEXT NOT NULL)",
            "CREATE TABLE `incydenty` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `tytul` TEXT NOT NULL, " +
                "`opis` TEXT NOT NULL, `priorytet` TEXT NOT NULL, `ulubiony` INTEGER NOT NULL, `budynekId` INTEGER, " +
                "FOREIGN KEY(`budynekId`) REFERENCES `budynki`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )",
            "INSERT INTO `alerty` VALUES ('a1', 'Alarm', 'Ewakuacja', '2026-12-01T10:00:00Z', 5, 'pozar')",
            "INSERT INTO `budynki` VALUES (3, 'Biblioteka')",
            "INSERT INTO `incydenty` VALUES (7, 'Dym', 'Dym na korytarzu', 'WYSOKI', 1, 3)",
            "INSERT INTO `incydenty` VALUES (8, 'Winda', 'Nie działa', 'NISKI', 0, NULL)",
            "PRAGMA user_version = 1",
        ).forEach { polaczenie.execSQL(it) }
    } finally {
        polaczenie.close()
    }
}

/** Otwarcie bazy uruchamia migrację i sprawdzenie schematu przez Room; potem porównujemy dane. */
suspend fun sprawdzDanePoMigracji(baza: AppDatabase) {
    assertEquals(
        IncydentEntity(7, "Dym", "Dym na korytarzu", Priorytet.WYSOKI, ulubiony = true, budynekId = 3, rozwiazany = false),
        baza.incydentDao().findById(7)
    )
    assertEquals(
        IncydentEntity(8, "Winda", "Nie działa", Priorytet.NISKI, ulubiony = false, budynekId = null, rozwiazany = false),
        baza.incydentDao().findById(8)
    )
    assertEquals("Biblioteka", baza.incydentDao().observeAll().first().first { it.id == 7L }.lokalizacja)
    assertEquals(
        listOf(AlertEntity("a1", "Alarm", "Ewakuacja", "2026-12-01T10:00:00Z", 5, "pozar")),
        baza.alertDao().getAll()
    )
}
