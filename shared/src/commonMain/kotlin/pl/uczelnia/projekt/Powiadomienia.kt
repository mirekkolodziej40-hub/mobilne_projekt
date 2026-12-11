package pl.uczelnia.projekt

import androidx.compose.runtime.Composable

/**
 * Rodzaj powiadomienia. Na Androidzie każdy rodzaj ma własny kanał,
 * który użytkownik może osobno wyciszyć w ustawieniach systemu.
 */
enum class RodzajPowiadomienia {
    /** Nowy pilny alert ewakuacyjny pobrany z ntfy.sh (kanał o wysokiej ważności). */
    ALERT_EWAKUACYJNY,

    /** Potwierdzenie wysłania własnego zgłoszenia (kanał o domyślnej ważności). */
    POTWIERDZENIE_ZGLOSZENIA
}

/**
 * Etap 6 (zadanie 7.3): wspólny kod zna tylko ten interfejs.
 * Implementacje: `PowiadomieniaAndroid` (androidMain) i `PowiadomieniaIos` (iosMain).
 */
interface Powiadomienia {
    fun pokaz(
        tytul: String,
        tresc: String,
        rodzaj: RodzajPowiadomienia = RodzajPowiadomienia.POTWIERDZENIE_ZGLOSZENIA,
        opoznienieSek: Int = 5
    )

    /**
     * Sprawdza aktualną zgodę systemu (mogła zostać wycofana w ustawieniach).
     * Wynik trafia do [wynik] w głównym wątku.
     */
    fun sprawdzZgode(wynik: (Boolean) -> Unit)
}

/** Implementacja „nic nie rób” – podglądy ekranów i testy bez platformy. */
object BrakPowiadomien : Powiadomienia {
    override fun pokaz(tytul: String, tresc: String, rodzaj: RodzajPowiadomienia, opoznienieSek: Int) = Unit
    override fun sprawdzZgode(wynik: (Boolean) -> Unit) = wynik(true)
}

/**
 * Prośba o zgodę wymaga okna systemowego, więc jest funkcją komponowalną (expect/actual).
 * Zwraca funkcję wywoływaną po potwierdzeniu wyjaśnienia; wynik decyzji trafia do [poWyniku].
 */
@Composable
expect fun rememberProsbaOPowiadomienia(
    poWyniku: (Boolean) -> Unit
): () -> Unit

/** Zwraca funkcję otwierającą ustawienia powiadomień aplikacji w systemie (po odmowie). */
@Composable
expect fun rememberOtworzUstawieniaPowiadomien(): () -> Unit
