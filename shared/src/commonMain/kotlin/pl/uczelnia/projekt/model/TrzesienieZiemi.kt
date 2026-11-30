package pl.uczelnia.projekt.model

/** Model trzęsienia ziemi używany w UI. */
data class TrzesienieZiemi(
    val id: String,
    val miejsce: String,
    /** Np. „M 5.3” albo „M ?” gdy brak magnitudy. */
    val magnituda: String,
    /** Data sformatowana jako „dd.MM.yyyy HH:mm”. */
    val czas: String,
    val glebokoscKm: Double?,
    /** Poziom alarmu PAGER po polsku, np. „zielony”, „brak oceny”. */
    val poziomAlarmu: String,
    val ostrzezenieTsunami: Boolean,
    val adres: String?
)
