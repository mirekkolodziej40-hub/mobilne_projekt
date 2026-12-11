package pl.uczelnia.projekt.model

import pl.uczelnia.projekt.FILTR_MOJE
import pl.uczelnia.projekt.FILTR_WSZYSTKIE
import pl.uczelnia.projekt.data.poprawnyEmail
import pl.uczelnia.projekt.filtrujBudynki
import pl.uczelnia.projekt.liczbaAlertow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Etap 7: budynki, kierowanie alertów, kategorie i anonimowe zgłoszenie. */
class KampusTest {

    private fun alert(tagi: List<String>, tytul: String = "Alert") =
        Alert("1", tytul, "", "11.12.2026 10:00", PriorytetAlertu.PILNY, tagi)

    @Test
    fun budynki_unikalneKody() {
        assertEquals(BUDYNKI.size, BUDYNKI.map { it.kod }.toSet().size)
        assertFalse(BUDYNKI.any { it.kod == KOD_KAMPUS })
    }

    @Test
    fun kierowanie_doBudynkuIKampusu() {
        val doWeii = alert(listOf("bud:WEII"))
        assertTrue(doWeii.dotyczy(setOf("WEII", "WM")))
        assertFalse(doWeii.dotyczy(setOf("WM")))
        assertTrue(doWeii.dotyczy(emptySet()), "Bez wybranych budynków użytkownik widzi wszystko")

        val kampus = alert(listOf("bud:KAMPUS"))
        assertTrue(kampus.dotyczy(setOf("WM")))
        // Starszy alert bez tagu budynku traktujemy jak alert dla całego kampusu
        assertEquals(listOf(KOD_KAMPUS), alert(listOf("warning")).kodyBudynkow())
    }

    @Test
    fun kategoria_zTaguIzTytulu() {
        assertEquals(KategoriaAlertu.AWARIA, alert(listOf("kat:AWARIA")).kategoria())
        assertEquals(KategoriaAlertu.POZAR, alert(emptyList(), "Zagrożenie pożarowe").kategoria())
        assertEquals(KategoriaAlertu.INNE, alert(listOf("kat:NIEZNANA"), "Coś").kategoria())
    }

    @Test
    fun walidacjaZgloszenia() {
        val puste = Zgloszenie(null, null, "0", false, "")
        assertEquals(
            listOf(BladZgloszenia.BRAK_KATEGORII, BladZgloszenia.BRAK_BUDYNKU, BladZgloszenia.ZLA_LICZBA_OSOB),
            waliduj(puste)
        )
        val zaDlugi = Zgloszenie(KategoriaAlertu.POZAR, "WM", "2", false, "x".repeat(MAKS_DLUGOSC_OPISU + 1))
        assertEquals(listOf(BladZgloszenia.ZA_DLUGI_OPIS), waliduj(zaDlugi))
    }

    @Test
    fun zgloszenie_anonimoweZTagami() {
        val a = alertZeZgloszenia(Zgloszenie(KategoriaAlertu.POZAR, "WEII", " 4 ", true, " Dym na 2 piętrze "))
        assertEquals("Pożar – Wydział Elektrotechniki i Informatyki", a.tytul)
        assertEquals(PriorytetAlertu.PILNY, a.priorytet)
        assertTrue("Liczba osób w grupie: 4" in a.tresc)
        assertTrue("Opis: Dym na 2 piętrze" in a.tresc)
        assertTrue("kat:POZAR" in a.tagi && "bud:WEII" in a.tagi)
        assertFalse("Zgłaszający" in a.tresc, "Zgłoszenie nie zawiera danych zgłaszającego")

        val kampus = alertZeZgloszenia(Zgloszenie(KategoriaAlertu.AWARIA, KOD_KAMPUS, "1", false, ""))
        assertEquals(PriorytetAlertu.NORMALNY, kampus.priorytet)
        assertTrue("Cały kampus" in kampus.tytul)
        assertFalse("Opis" in kampus.tresc)
    }

    @Test
    fun filtrBudynkow() {
        assertEquals(BUDYNKI.size, filtrujBudynki("", FILTR_WSZYSTKIE, emptySet()).size)
        assertEquals(6, filtrujBudynki("", RodzajBudynku.WYDZIAL.opis, emptySet()).size)
        assertEquals(listOf("WEII"), filtrujBudynki("38 a", FILTR_WSZYSTKIE, emptySet()).map { it.kod })
        assertEquals(listOf("WM"), filtrujBudynki("", FILTR_MOJE, setOf("WM")).map { it.kod })
        assertTrue(filtrujBudynki("rdzewiak", FILTR_WSZYSTKIE, emptySet()).any { it.kod == "CIZT" })
    }

    @Test
    fun pomocnicze() {
        assertEquals("797 477 743", formatujNumer(STRAZ_AKADEMICKA.numer))
        assertEquals("1 alert", liczbaAlertow(1))
        assertEquals("3 alerty", liczbaAlertow(3))
        assertEquals("5 alertów", liczbaAlertow(5))
        assertEquals("12 alertów", liczbaAlertow(12))
        assertEquals("22 alerty", liczbaAlertow(22))
        assertTrue(poprawnyEmail(""))
        assertTrue(poprawnyEmail("student@pollub.edu.pl"))
        assertFalse(poprawnyEmail("student@"))
    }
}
