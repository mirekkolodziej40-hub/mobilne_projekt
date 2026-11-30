package pl.uczelnia.projekt.network

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Narzędzie deweloperskie: wymuszanie błędów sieci w celu przetestowania stanów ekranów (zadanie 5.8). */
enum class TrybSymulacji(val opis: String) {
    BRAK("Brak (normalne działanie)"),
    NIE_ZNALEZIONO("Błędny endpoint (404)"),
    ZLY_HOST("Nieistniejący host"),
    TIMEOUT("Przekroczenie czasu"),
    WOLNA_SIEC("Wolna sieć (opóźnienie 5 s, bez błędu)");
}

/** Pokazywać kartę „Symuluj błąd” w zakładce Alerty (wyłączyć w wersji produkcyjnej). */
const val TRYB_DEWELOPERSKI = true

class SymulacjaBledow {
    private val _tryb = MutableStateFlow(TrybSymulacji.BRAK)
    val tryb: StateFlow<TrybSymulacji> = _tryb

    fun ustaw(nowy: TrybSymulacji) {
        _tryb.value = nowy
    }

    companion object {
        /** Domena zarezerwowana (RFC 2606) – nigdy nie rozwiąże się w DNS. */
        const val ZLY_HOST = "https://nieistniejacy-serwer-ewakuacji.invalid"
        /** Limit czasu żądania w trybie TIMEOUT – praktycznie gwarantuje HttpRequestTimeoutException. */
        const val LIMIT_TIMEOUT_MS = 1L
        /** Sztuczne opóźnienie w trybie WOLNA_SIEC – pozwala zobaczyć stan ładowania i obrócić ekran w trakcie. */
        const val OPOZNIENIE_WOLNEJ_SIECI_MS = 5_000L
    }
}
