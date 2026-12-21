package pl.uczelnia.projekt.data.db

import android.content.Context
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers

private var INSTANCE: AppDatabase? = null

fun getDatabase(context: Context): AppDatabase {
    return INSTANCE ?: synchronized(Any()) {
        INSTANCE ?: run {
            val dbFile = context.applicationContext.getDatabasePath("incydenty.db")
            Room.databaseBuilder<AppDatabase>(
                context = context.applicationContext,
                name = dbFile.absolutePath
            )
                .setDriver(BundledSQLiteDriver())
                .addMigrations(MIGRACJA_1_2)
                .setQueryCoroutineContext(Dispatchers.IO)
                .fallbackToDestructiveMigrationOnDowngrade(false)
                .build()
                .also { INSTANCE = it }
        }
    }
}
