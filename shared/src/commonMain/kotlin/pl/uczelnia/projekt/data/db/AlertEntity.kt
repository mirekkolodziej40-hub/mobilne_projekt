package pl.uczelnia.projekt.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import pl.uczelnia.projekt.model.Alert
import pl.uczelnia.projekt.model.PriorytetAlertu

@Entity(tableName = "alerty")
data class AlertEntity(
    @PrimaryKey
    val id: String,
    val tytul: String,
    val tresc: String,
    val czas: String,
    val priorytetWartosc: Int,
    val tagiStr: String
) {
    fun toDomain(): Alert = Alert(
        id = id,
        tytul = tytul,
        tresc = tresc,
        czas = czas,
        priorytet = PriorytetAlertu.zWartosci(priorytetWartosc),
        tagi = if (tagiStr.isBlank()) emptyList() else tagiStr.split(",")
    )

    companion object {
        fun fromDomain(alert: Alert): AlertEntity = AlertEntity(
            id = alert.id,
            tytul = alert.tytul,
            tresc = alert.tresc,
            czas = alert.czas,
            priorytetWartosc = alert.priorytet.wartosc,
            tagiStr = alert.tagi.joinToString(",")
        )
    }
}
