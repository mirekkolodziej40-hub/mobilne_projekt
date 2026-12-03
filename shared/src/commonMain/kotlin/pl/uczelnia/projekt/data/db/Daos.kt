package pl.uczelnia.projekt.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Delete
import kotlinx.coroutines.flow.Flow
import pl.uczelnia.projekt.data.Incydent

data class IncydentWithBudynek(
    val id: Long,
    val tytul: String,
    val opis: String,
    val priorytet: pl.uczelnia.projekt.data.Priorytet,
    val ulubiony: Boolean,
    val budynekId: Long?,
    val lokalizacja: String?
) {
    fun toDomain(): Incydent = Incydent(
        id = id,
        tytul = tytul,
        lokalizacja = lokalizacja ?: "",
        opis = opis,
        priorytet = priorytet,
        ulubiony = ulubiony
    )
}

@Dao
interface BudynekDao {
    @Query("SELECT * FROM budynki WHERE nazwa = :nazwa LIMIT 1")
    suspend fun findByNazwa(nazwa: String): BudynekEntity?

    @Insert
    suspend fun insert(budynek: BudynekEntity): Long

    @Query("DELETE FROM budynki")
    suspend fun clearAll()
}

@Dao
interface IncydentDao {
    @Query("""
        SELECT i.*, b.nazwa as lokalizacja 
        FROM incydenty i 
        LEFT JOIN budynki b ON i.budynekId = b.id 
        ORDER BY i.id DESC
    """)
    fun observeAll(): Flow<List<IncydentWithBudynek>>

    @Insert
    suspend fun insert(incydent: IncydentEntity): Long

    @Update
    suspend fun update(incydent: IncydentEntity)

    @Delete
    suspend fun delete(incydent: IncydentEntity)

    @Query("SELECT * FROM incydenty WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): IncydentEntity?
    
    // Sortowanie (Zadanie 6.5)
    @Query("""
        SELECT i.*, b.nazwa as lokalizacja 
        FROM incydenty i 
        LEFT JOIN budynki b ON i.budynekId = b.id 
        ORDER BY i.tytul ASC
    """)
    fun observeAllSortedByTytul(): Flow<List<IncydentWithBudynek>>

    @Query("DELETE FROM incydenty")
    suspend fun clearAll()
}
