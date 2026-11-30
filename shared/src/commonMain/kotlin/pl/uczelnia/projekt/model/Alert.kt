package pl.uczelnia.projekt.model

/** Priorytet alertu (skala ntfy 1–5) z polskim opisem. */
enum class PriorytetAlertu(val wartosc: Int, val opis: String) {
    MINIMALNY(1, "minimalny"),
    NISKI(2, "niski"),
    NORMALNY(3, "normalny"),
    WYSOKI(4, "wysoki"),
    PILNY(5, "pilny");

    companion object {
        /** Brak lub niepoprawna wartość → priorytet normalny (domyślny w ntfy). */
        fun zWartosci(wartosc: Int?): PriorytetAlertu =
            entries.firstOrNull { it.wartosc == wartosc } ?: NORMALNY
    }
}

/** Model alertu używany w UI (niezależny od formatu ntfy). */
data class Alert(
    val id: String,
    val tytul: String,
    val tresc: String,
    /** Data sformatowana jako „dd.MM.yyyy HH:mm”. */
    val czas: String,
    val priorytet: PriorytetAlertu,
    val tagi: List<String> = emptyList()
)

/** Dane nowego alertu do wysłania (zapis przez API). */
data class NowyAlert(
    val tytul: String,
    val tresc: String,
    val priorytet: PriorytetAlertu,
    val tagi: List<String> = emptyList()
)

/** Buduje alert ze zgłoszenia z formularza Profil (zadanie 5.9). E-mail celowo nie trafia do publicznego tematu. */
fun alertZeZgloszenia(typZgloszenia: String, imie: String, liczbaOsob: String, pilne: Boolean): NowyAlert {
    val osoby = liczbaOsob.trim().toIntOrNull()?.takeIf { it > 0 } ?: 1
    val tresc = buildString {
        append("Zgłaszający: ").append(imie.trim()).append('\n')
        append("Liczba osób w grupie: ").append(osoby).append('\n')
        append(if (pilne) "PILNE wezwanie pomocy" else "Zgłoszenie zwykłe (niepilne)")
    }
    return NowyAlert(
        tytul = typZgloszenia,
        tresc = tresc,
        priorytet = if (pilne) PriorytetAlertu.PILNY else PriorytetAlertu.NORMALNY,
        tagi = if (pilne) listOf("rotating_light", "zgloszenie") else listOf("warning", "zgloszenie")
    )
}
