package pl.uczelnia.projekt.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import pl.uczelnia.projekt.data.Priorytet

@Database(
    entities = [AlertEntity::class, IncydentEntity::class, BudynekEntity::class],
    version = 2
)
@TypeConverters(PriorytetConverter::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun alertDao(): AlertDao
    abstract fun incydentDao(): IncydentDao
    abstract fun budynekDao(): BudynekDao
}

class PriorytetConverter {
    @TypeConverter
    fun fromPriorytet(value: Priorytet): String = value.name

    @TypeConverter
    fun toPriorytet(value: String): Priorytet = try {
        Priorytet.valueOf(value)
    } catch (e: Exception) {
        Priorytet.SREDNI
    }
}
