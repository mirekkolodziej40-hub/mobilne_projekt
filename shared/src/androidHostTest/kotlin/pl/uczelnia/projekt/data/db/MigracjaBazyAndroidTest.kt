package pl.uczelnia.projekt.data.db

import android.content.Context
import android.content.ContextWrapper
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test

class MigracjaBazyAndroidTest {

    /** Używa produkcyjnej funkcji [getDatabase], więc sprawdza też, czy migracja jest podłączona. */
    @Test
    fun migracja_1_2_zachowuje_dane() = runBlocking {
        val katalog = createTempDirectory("migracja").toFile()
        val context = TestowyContext(katalog)
        utworzBazeWersji1(context.getDatabasePath("incydenty.db").absolutePath)

        val baza = getDatabase(context)
        try {
            sprawdzDanePoMigracji(baza)
        } finally {
            baza.close()
            katalog.deleteRecursively()
        }
    }
}

/** Room potrzebuje od Contextu tylko ścieżki pliku, więc na JVM wystarczy taka atrapa. */
private class TestowyContext(private val katalog: File) : ContextWrapper(null) {
    override fun getApplicationContext(): Context = this
    // Jak w systemie: ścieżka bezwzględna (tak podaje ją getDatabase) zostaje bez zmian.
    override fun getDatabasePath(name: String): File = File(name).takeIf { it.isAbsolute } ?: File(katalog, name)
    override fun getSystemService(name: String): Any? = null
}
