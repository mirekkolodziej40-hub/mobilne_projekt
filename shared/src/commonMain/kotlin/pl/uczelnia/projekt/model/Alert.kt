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

/** Prefiksy tagów ntfy, którymi kierujemy alert do budynku i opisujemy jego kategorię. */
const val PREFIKS_BUDYNKU = "bud:"
const val PREFIKS_KATEGORII = "kat:"

/** Kody budynków, których dotyczy alert. Brak tagu budynku = cały kampus (także starsze alerty). */
fun Alert.kodyBudynkow(): List<String> =
    tagi.filter { it.startsWith(PREFIKS_BUDYNKU) }.map { it.removePrefix(PREFIKS_BUDYNKU) }
        .ifEmpty { listOf(KOD_KAMPUS) }

fun Alert.dotyczyCalegoKampusu(): Boolean = KOD_KAMPUS in kodyBudynkow()

/**
 * Czy alert dotyczy użytkownika: alert dla całego kampusu albo dla jednego z jego budynków.
 * Użytkownik bez wybranych budynków dostaje wszystkie alerty.
 */
fun Alert.dotyczy(mojeBudynki: Set<String>): Boolean =
    mojeBudynki.isEmpty() || dotyczyCalegoKampusu() || kodyBudynkow().any { it in mojeBudynki }

/** Kategoria z tagu `kat:`; dla starszych alertów (bez tagu) – zgadywana z tytułu. */
fun Alert.kategoria(): KategoriaAlertu {
    tagi.firstOrNull { it.startsWith(PREFIKS_KATEGORII) }
        ?.let { KategoriaAlertu.zKodu(it.removePrefix(PREFIKS_KATEGORII)) }
        ?.let { return it }
    val t = tytul.lowercase()
    return when {
        "ewakuac" in t -> KategoriaAlertu.EWAKUACJA
        "pożar" in t || "pozar" in t -> KategoriaAlertu.POZAR
        "chemiczn" in t -> KategoriaAlertu.ZAGROZENIE_CHEMICZNE
        "awari" in t -> KategoriaAlertu.AWARIA
        "zamknię" in t -> KategoriaAlertu.ZAMKNIECIE_BUDYNKU
        else -> KategoriaAlertu.INNE
    }
}

/** Dane formularza zakładki Zgłoś (bez danych osobowych). */
data class Zgloszenie(
    val kategoria: KategoriaAlertu?,
    val kodBudynku: String?,
    val liczbaOsob: String,
    val pilne: Boolean,
    val opis: String
)

const val MAKS_DLUGOSC_OPISU = 200

/** Błędy walidacji formularza zgłoszenia (pusta lista = poprawny). */
enum class BladZgloszenia(val komunikat: String) {
    BRAK_KATEGORII("Wybierz rodzaj zagrożenia."),
    BRAK_BUDYNKU("Wybierz budynek albo teren kampusu."),
    ZLA_LICZBA_OSOB("Podaj liczbę osób od 1 do 999."),
    ZA_DLUGI_OPIS("Opis może mieć najwyżej $MAKS_DLUGOSC_OPISU znaków.")
}

fun waliduj(z: Zgloszenie): List<BladZgloszenia> = buildList {
    if (z.kategoria == null) add(BladZgloszenia.BRAK_KATEGORII)
    if (z.kodBudynku == null) add(BladZgloszenia.BRAK_BUDYNKU)
    val osoby = z.liczbaOsob.trim().toIntOrNull()
    if (osoby == null || osoby !in 1..999) add(BladZgloszenia.ZLA_LICZBA_OSOB)
    if (z.opis.trim().length > MAKS_DLUGOSC_OPISU) add(BladZgloszenia.ZA_DLUGI_OPIS)
}

/**
 * Buduje alert z poprawnego zgłoszenia (zakładka Zgłoś). Zgłoszenie jest anonimowe:
 * temat ntfy jest publiczny, więc nie wysyłamy imienia, nazwiska ani e-maila (RODO – minimalizacja danych).
 */
fun alertZeZgloszenia(z: Zgloszenie): NowyAlert {
    require(waliduj(z).isEmpty()) { "Zgłoszenie niepoprawne" }
    val kategoria = z.kategoria!!
    val kod = z.kodBudynku!!
    val osoby = z.liczbaOsob.trim().toInt()
    val tresc = buildString {
        append("Miejsce: ").append(nazwaMiejsca(kod)).append('\n')
        append("Liczba osób w grupie: ").append(osoby).append('\n')
        append(if (z.pilne) "PILNE wezwanie pomocy" else "Zgłoszenie zwykłe (niepilne)")
        val opis = z.opis.trim()
        if (opis.isNotEmpty()) append('\n').append("Opis: ").append(opis)
    }
    return NowyAlert(
        tytul = "${kategoria.nazwa} – ${nazwaMiejsca(kod)}",
        tresc = tresc,
        priorytet = if (z.pilne) PriorytetAlertu.PILNY else PriorytetAlertu.NORMALNY,
        tagi = listOf(
            if (z.pilne) "rotating_light" else "warning",
            "zgloszenie",
            PREFIKS_KATEGORII + kategoria.name,
            PREFIKS_BUDYNKU + kod
        )
    )
}
