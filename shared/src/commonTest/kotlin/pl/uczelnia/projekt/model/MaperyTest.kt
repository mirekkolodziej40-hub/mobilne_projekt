package pl.uczelnia.projekt.model

import kotlinx.datetime.TimeZone
import pl.uczelnia.projekt.network.dto.NtfyWiadomoscDto
import pl.uczelnia.projekt.network.dto.UsgsGeometriaDto
import pl.uczelnia.projekt.network.dto.UsgsWlasciwosciDto
import pl.uczelnia.projekt.network.dto.UsgsZdarzenieDto
import pl.uczelnia.projekt.network.naDto
import pl.uczelnia.projekt.network.naModel
import pl.uczelnia.projekt.network.opisPoziomuAlarmu
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MaperyTest {
    private val utc = TimeZone.UTC

    @Test
    fun formatujDate_dajeFormatDdMmRrrrGgMm() {
        // 2026-11-30T10:33:59.363Z
        assertEquals("30.11.2026 10:33", formatujDate(1796034839363, utc))
        assertEquals("01.01.1970 00:00", formatujDate(0, utc))
    }

    @Test
    fun ntfy_pelnaWiadomosc() {
        val dto = NtfyWiadomoscDto(
            id = "abc", time = 1796034839, event = "message", topic = "t",
            message = "Treść", title = "Pożar", priority = 5, tags = listOf("fire")
        )
        val alert = dto.naModel(utc)
        assertEquals("abc", alert.id)
        assertEquals("Pożar", alert.tytul)
        assertEquals("Treść", alert.tresc)
        assertEquals("30.11.2026 10:33", alert.czas)
        assertEquals(PriorytetAlertu.PILNY, alert.priorytet)
        assertEquals("pilny", alert.priorytet.opis)
        assertEquals(listOf("fire"), alert.tagi)
    }

    @Test
    fun ntfy_brakujacePolaDajaWartosciDomyslne() {
        val alert = NtfyWiadomoscDto(id = "x", time = 0, event = "message").naModel(utc)
        assertEquals("Alert bez tytułu", alert.tytul)
        assertEquals("", alert.tresc)
        assertEquals(PriorytetAlertu.NORMALNY, alert.priorytet)
        assertTrue(alert.tagi.isEmpty())
    }

    @Test
    fun priorytet_nieznanaWartoscToNormalny() {
        assertEquals(PriorytetAlertu.NORMALNY, PriorytetAlertu.zWartosci(null))
        assertEquals(PriorytetAlertu.NORMALNY, PriorytetAlertu.zWartosci(42))
        assertEquals(PriorytetAlertu.NISKI, PriorytetAlertu.zWartosci(2))
    }

    @Test
    fun nowyAlert_naDto() {
        val dto = NowyAlert("Tytuł", "Treść", PriorytetAlertu.WYSOKI, listOf("a")).naDto("temat")
        assertEquals("temat", dto.topic)
        assertEquals("Tytuł", dto.title)
        assertEquals("Treść", dto.message)
        assertEquals(4, dto.priority)
        assertEquals(listOf("a"), dto.tags)
    }

    @Test
    fun alertZeZgloszenia_pilneIZwykle() {
        val pilne = alertZeZgloszenia("Zagrożenie pożarowe", " Jan Kowalski ", "4", pilne = true)
        assertEquals("Zagrożenie pożarowe", pilne.tytul)
        assertEquals(PriorytetAlertu.PILNY, pilne.priorytet)
        assertTrue("Jan Kowalski" in pilne.tresc)
        assertTrue("Liczba osób w grupie: 4" in pilne.tresc)
        assertTrue("PILNE" in pilne.tresc)

        val zwykle = alertZeZgloszenia("Inne", "Anna", "abc", pilne = false)
        assertEquals(PriorytetAlertu.NORMALNY, zwykle.priorytet)
        assertTrue("Liczba osób w grupie: 1" in zwykle.tresc)
    }

    @Test
    fun usgs_pelneZdarzenie() {
        val dto = UsgsZdarzenieDto(
            id = "us6000uehk",
            properties = UsgsWlasciwosciDto(
                mag = 5.3, place = "northern Mid-Atlantic Ridge", time = 1796034839363,
                url = "https://example.org", tsunami = 1, alert = "orange"
            ),
            geometry = UsgsGeometriaDto(listOf(-46.3452, 23.8036, 10.0))
        )
        val t = dto.naModel(utc)
        assertEquals("us6000uehk", t.id)
        assertEquals("northern Mid-Atlantic Ridge", t.miejsce)
        assertEquals("M 5.3", t.magnituda)
        assertEquals("30.11.2026 10:33", t.czas)
        assertEquals(10.0, t.glebokoscKm)
        assertEquals("pomarańczowy", t.poziomAlarmu)
        assertTrue(t.ostrzezenieTsunami)
        assertEquals("https://example.org", t.adres)
    }

    @Test
    fun usgs_brakujacePola() {
        val t = UsgsZdarzenieDto(id = "x").naModel(utc)
        assertEquals("Nieznana lokalizacja", t.miejsce)
        assertEquals("M ?", t.magnituda)
        assertEquals("brak daty", t.czas)
        assertNull(t.glebokoscKm)
        assertEquals("brak oceny", t.poziomAlarmu)
        assertFalse(t.ostrzezenieTsunami)
    }

    @Test
    fun usgs_zaokraglenieMagnitudy() {
        fun mag(m: Double) = UsgsZdarzenieDto(properties = UsgsWlasciwosciDto(mag = m)).naModel(utc).magnituda
        assertEquals("M 5.0", mag(5.0))
        assertEquals("M 4.6", mag(4.56))
        assertEquals("M 7.1", mag(7.09))
    }

    @Test
    fun poziomyAlarmu() {
        assertEquals("zielony", opisPoziomuAlarmu("green"))
        assertEquals("żółty", opisPoziomuAlarmu("yellow"))
        assertEquals("czerwony", opisPoziomuAlarmu("RED"))
        assertEquals("brak oceny", opisPoziomuAlarmu(null))
    }
}
