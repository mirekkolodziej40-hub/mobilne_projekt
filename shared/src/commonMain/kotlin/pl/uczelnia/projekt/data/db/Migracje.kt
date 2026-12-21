package pl.uczelnia.projekt.data.db

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Migracja 1 → 2 (zadanie 6.10): nowa kolumna `rozwiazany` w tabeli `incydenty`.
 * Istniejące wiersze zostają i dostają wartość 0 (nierozwiązany), taką jak domyślna w [IncydentEntity].
 */
val MIGRACJA_1_2 = object : Migration(1, 2) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE `incydenty` ADD COLUMN `rozwiazany` INTEGER NOT NULL DEFAULT 0")
    }
}
