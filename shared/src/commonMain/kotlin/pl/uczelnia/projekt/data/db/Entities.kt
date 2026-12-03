package pl.uczelnia.projekt.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import pl.uczelnia.projekt.data.Priorytet

@Entity(tableName = "budynki")
data class BudynekEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val nazwa: String
)

@Entity(
    tableName = "incydenty",
    foreignKeys = [
        ForeignKey(
            entity = BudynekEntity::class,
            parentColumns = ["id"],
            childColumns = ["budynekId"],
            onDelete = ForeignKey.SET_NULL
        )
    ]
)
data class IncydentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val tytul: String,
    val opis: String,
    val priorytet: Priorytet,
    val ulubiony: Boolean = false,
    val budynekId: Long? = null,
    val rozwiazany: Boolean = false // Pole dodane w ramach migracji schematu (Zadanie 6.10)
)
