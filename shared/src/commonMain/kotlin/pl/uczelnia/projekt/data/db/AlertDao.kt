package pl.uczelnia.projekt.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface AlertDao {
    @Query("SELECT * FROM alerty ORDER BY czas DESC")
    fun observeAll(): Flow<List<AlertEntity>>

    @Query("SELECT * FROM alerty ORDER BY czas DESC")
    suspend fun getAll(): List<AlertEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(alerty: List<AlertEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(alert: AlertEntity)

    @Query("DELETE FROM alerty")
    suspend fun clearAll()

    /** Retencja (Etap 7): podmiana całej zawartości w jednej transakcji – anulowanie nie zostawi pustej bazy. */
    @Transaction
    suspend fun zastap(alerty: List<AlertEntity>) {
        clearAll()
        insertAll(alerty)
    }
}
