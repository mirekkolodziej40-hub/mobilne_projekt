package pl.uczelnia.projekt.viewmodel

/** Stan ekranu z danymi z sieci – cztery przypadki wymagane w zadaniu 5.7. */
sealed interface StanEkranu<out T> {
    /** Pierwsze ładowanie (brak danych do pokazania). */
    data object Ladowanie : StanEkranu<Nothing>

    /** Dane gotowe; `odswiezanie` = trwa ponowne pobieranie w tle (lista zostaje widoczna). */
    data class Dane<T>(val elementy: List<T>, val odswiezanie: Boolean = false) : StanEkranu<T>

    /** Błąd z komunikatem po polsku (z `opiszBlad`). */
    data class Blad(val komunikat: String) : StanEkranu<Nothing>

    /** Poprawna odpowiedź, ale bez elementów. */
    data object Pusto : StanEkranu<Nothing>
}
