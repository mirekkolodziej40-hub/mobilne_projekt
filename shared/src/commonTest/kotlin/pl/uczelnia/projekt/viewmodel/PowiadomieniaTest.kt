package pl.uczelnia.projekt.viewmodel

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import pl.uczelnia.projekt.Powiadomienia
import pl.uczelnia.projekt.RodzajPowiadomienia
import pl.uczelnia.projekt.data.Ustawienia
import pl.uczelnia.projekt.model.Alert
import pl.uczelnia.projekt.model.NowyAlert
import pl.uczelnia.projekt.model.PriorytetAlertu
import pl.uczelnia.projekt.network.AlertyApi
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Etap 6: logika powiadomień w warstwie stanu (AlertyViewModel). */

internal data class Pokazane(val tytul: String, val tresc: String, val rodzaj: RodzajPowiadomienia)

internal class FalszywePowiadomienia : Powiadomienia {
    val pokazane = mutableListOf<Pokazane>()
    override fun pokaz(tytul: String, tresc: String, rodzaj: RodzajPowiadomienia, opoznienieSek: Int) {
        pokazane += Pokazane(tytul, tresc, rodzaj)
    }
    override fun sprawdzZgode(wynik: (Boolean) -> Unit) = wynik(true)
}

internal class FalszyweUstawienia(wlaczone: Boolean, budynki: Set<String> = emptySet()) : Ustawienia {
    private val stan = MutableStateFlow(wlaczone)
    override val powiadomieniaWlaczone: StateFlow<Boolean> = stan
    override suspend fun ustawPowiadomienia(wlaczone: Boolean) {
        stan.value = wlaczone
    }

    private val budynkiStan = MutableStateFlow(budynki)
    override val mojeBudynki: StateFlow<Set<String>> = budynkiStan
    override suspend fun przelaczBudynek(kod: String) {
        budynkiStan.value = if (kod in budynkiStan.value) budynkiStan.value - kod else budynkiStan.value + kod
    }

    private val synchronizacja = MutableStateFlow<Long?>(null)
    override val ostatniaSynchronizacja: StateFlow<Long?> = synchronizacja
    override suspend fun zapiszSynchronizacje(czasMs: Long) {
        synchronizacja.value = czasMs
    }

    override suspend fun usunDaneUzytkownika() {
        budynkiStan.value = emptySet()
        synchronizacja.value = null
    }
}

internal class ApiAlertow : AlertyApi {
    var alerty: List<Alert> = emptyList()
    private var licznik = 0

    override suspend fun pobierzAlerty(): List<Alert> = alerty

    override suspend fun wyslijAlert(alert: NowyAlert): Alert {
        val nowy = Alert("w${++licznik}", alert.tytul, alert.tresc, "11.12.2026 12:00", alert.priorytet)
        alerty = listOf(nowy) + alerty
        return nowy
    }
}

private fun alert(id: String, priorytet: PriorytetAlertu) =
    Alert(id, "Pożar – budynek $id", "Zgłaszający: Jan Kowalski", "11.12.2026 10:00", priorytet)

private val zgloszenie = NowyAlert(
    "Zagrożenie pożarowe",
    "Zgłaszający: Jan Kowalski\nLiczba osób w grupie: 3",
    PriorytetAlertu.PILNY
)

@OptIn(ExperimentalCoroutinesApi::class)
class PowiadomieniaTest {
    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun przygotuj() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun posprzataj() = Dispatchers.resetMain()

    @Test
    fun wysylka_wlaczone_pokazujePotwierdzenieBezDanychOsobowych() = runTest(dispatcher) {
        val powiadomienia = FalszywePowiadomienia()
        val vm = AlertyViewModel(ApiAlertow(), powiadomienia = powiadomienia, ustawienia = FalszyweUstawienia(true))
        advanceUntilIdle()

        vm.wyslij(zgloszenie)
        advanceUntilIdle()

        // Tylko jedno powiadomienie – własny pilny alert po odświeżeniu nie jest zgłaszany drugi raz.
        assertEquals(1, powiadomienia.pokazane.size)
        val p = powiadomienia.pokazane.single()
        assertEquals(RodzajPowiadomienia.POTWIERDZENIE_ZGLOSZENIA, p.rodzaj)
        assertTrue(p.tresc.contains("Zagrożenie pożarowe"))
        assertFalse(p.tresc.contains("Kowalski"), "Treść nie może zawierać danych zgłaszającego")
    }

    @Test
    fun wysylka_wylaczone_brakPowiadomienia() = runTest(dispatcher) {
        val powiadomienia = FalszywePowiadomienia()
        val vm = AlertyViewModel(ApiAlertow(), powiadomienia = powiadomienia, ustawienia = FalszyweUstawienia(false))
        advanceUntilIdle()
        vm.wyslij(zgloszenie)
        advanceUntilIdle()
        assertTrue(powiadomienia.pokazane.isEmpty())
        assertTrue(vm.komunikat.value is KomunikatWysylki.Sukces, "Zgłoszenie działa bez powiadomień")
    }

    @Test
    fun nowyPilnyAlert_poOdswiezeniu_pokazujeAlertEwakuacyjny() = runTest(dispatcher) {
        val api = ApiAlertow().apply { alerty = listOf(alert("1", PriorytetAlertu.PILNY)) }
        val powiadomienia = FalszywePowiadomienia()
        val vm = AlertyViewModel(api, powiadomienia = powiadomienia, ustawienia = FalszyweUstawienia(true))
        advanceUntilIdle()
        // Pierwsze pobranie (start aplikacji) nie powiadamia o alertach już istniejących.
        assertTrue(powiadomienia.pokazane.isEmpty())

        api.alerty = listOf(alert("2", PriorytetAlertu.PILNY), alert("3", PriorytetAlertu.NORMALNY)) + api.alerty
        vm.odswiez()
        advanceUntilIdle()

        val p = powiadomienia.pokazane.single()
        assertEquals(RodzajPowiadomienia.ALERT_EWAKUACYJNY, p.rodzaj)
        // Stały tekst – bez tytułu i treści alertu z publicznego tematu (ekran blokady).
        assertFalse(p.tresc.contains("budynek"))
        assertFalse(p.tresc.contains("Kowalski"))

        // Ponowne odświeżenie bez zmian – brak kolejnego powiadomienia.
        vm.odswiez()
        advanceUntilIdle()
        assertEquals(1, powiadomienia.pokazane.size)
    }

    @Test
    fun nowyAlertNiepilny_brakPowiadomienia() = runTest(dispatcher) {
        val api = ApiAlertow()
        val powiadomienia = FalszywePowiadomienia()
        val vm = AlertyViewModel(api, powiadomienia = powiadomienia, ustawienia = FalszyweUstawienia(true))
        advanceUntilIdle()
        api.alerty = listOf(alert("5", PriorytetAlertu.WYSOKI))
        vm.odswiez()
        advanceUntilIdle()
        assertTrue(powiadomienia.pokazane.isEmpty())
    }

    @Test
    fun przelacznik_zapisujeUstawienieIJestRespektowany() = runTest(dispatcher) {
        val api = ApiAlertow()
        val powiadomienia = FalszywePowiadomienia()
        val ustawienia = FalszyweUstawienia(false)
        val vm = AlertyViewModel(api, powiadomienia = powiadomienia, ustawienia = ustawienia)
        advanceUntilIdle()
        assertFalse(vm.powiadomieniaWlaczone.value)

        vm.ustawPowiadomienia(true)
        advanceUntilIdle()
        assertTrue(vm.powiadomieniaWlaczone.value)
        vm.wyslij(zgloszenie)
        advanceUntilIdle()
        assertEquals(1, powiadomienia.pokazane.size)

        vm.ustawPowiadomienia(false)
        advanceUntilIdle()
        assertFalse(vm.powiadomieniaWlaczone.value)
        vm.wyslij(zgloszenie.copy(tytul = "Awaria zasilania"))
        advanceUntilIdle()
        assertEquals(1, powiadomienia.pokazane.size)
    }

    @Test
    fun brakUstawien_domyslnieWylaczone() = runTest(dispatcher) {
        val powiadomienia = FalszywePowiadomienia()
        val vm = AlertyViewModel(ApiAlertow(), powiadomienia = powiadomienia)
        advanceUntilIdle()
        assertFalse(vm.powiadomieniaWlaczone.value)
        vm.wyslij(zgloszenie)
        advanceUntilIdle()
        assertTrue(powiadomienia.pokazane.isEmpty())
    }

    @Test
    fun pilnyAlert_innegoBudynku_brakPowiadomienia_aKampusIMojBudynek_tak() = runTest(dispatcher) {
        val api = ApiAlertow()
        val powiadomienia = FalszywePowiadomienia()
        val vm = AlertyViewModel(api, powiadomienia = powiadomienia, ustawienia = FalszyweUstawienia(true, setOf("WEII")))
        advanceUntilIdle()

        // Alert dla innego budynku – bez powiadomienia
        api.alerty = listOf(Alert("10", "Pożar – WM", "", "11.12.2026 10:00", PriorytetAlertu.PILNY, listOf("bud:WM")))
        vm.odswiez(); advanceUntilIdle()
        assertTrue(powiadomienia.pokazane.isEmpty())

        // Alert dla mojego budynku – powiadomienie z nazwą budynku z wbudowanej listy
        api.alerty = listOf(Alert("11", "x", "", "11.12.2026 10:01", PriorytetAlertu.PILNY, listOf("bud:WEII"))) + api.alerty
        vm.odswiez(); advanceUntilIdle()
        assertEquals(1, powiadomienia.pokazane.size)
        assertTrue(powiadomienia.pokazane.last().tresc.contains("Wydział Elektrotechniki i Informatyki"))

        // Alert dla całego kampusu – powiadomienie
        api.alerty = listOf(Alert("12", "x", "", "11.12.2026 10:02", PriorytetAlertu.PILNY, listOf("bud:KAMPUS"))) + api.alerty
        vm.odswiez(); advanceUntilIdle()
        assertEquals(2, powiadomienia.pokazane.size)
        assertTrue(powiadomienia.pokazane.last().tresc.contains("całego kampusu"))
    }

    @Test
    fun nieznanyKodBudynku_nieTrafiaDoPowiadomienia() = runTest(dispatcher) {
        val api = ApiAlertow()
        val powiadomienia = FalszywePowiadomienia()
        val vm = AlertyViewModel(api, powiadomienia = powiadomienia, ustawienia = FalszyweUstawienia(true))
        advanceUntilIdle()
        api.alerty = listOf(Alert("20", "x", "", "11.12.2026 10:00", PriorytetAlertu.PILNY, listOf("bud:Jan Kowalski 600100200")))
        vm.odswiez(); advanceUntilIdle()
        val p = powiadomienia.pokazane.single()
        assertFalse(p.tresc.contains("Kowalski"))
    }

    @Test
    fun synchronizacja_iTrybOffline() = runTest(dispatcher) {
        val api = ApiAlertow().apply { alerty = listOf(alert("1", PriorytetAlertu.NORMALNY)) }
        val ustawienia = FalszyweUstawienia(false)
        val vm = AlertyViewModel(api, ustawienia = ustawienia, zegar = { 1_000L })
        advanceUntilIdle()
        assertEquals(1_000L, vm.ostatniaSynchronizacja.value)
        assertFalse(vm.zPamieci.value)

        vm.przelaczBudynek("WM")
        advanceUntilIdle()
        assertEquals(setOf("WM"), vm.mojeBudynki.value)
    }

    @Test
    fun tytulPowiadomienia_zKategorii_nieZawszeEwakuacja() = runTest(dispatcher) {
        val api = ApiAlertow()
        val powiadomienia = FalszywePowiadomienia()
        val vm = AlertyViewModel(api, powiadomienia = powiadomienia, ustawienia = FalszyweUstawienia(true))
        advanceUntilIdle()
        api.alerty = listOf(Alert("30", "Awaria – Cały kampus", "", "11.12.2026 10:00", PriorytetAlertu.PILNY, listOf("kat:AWARIA", "bud:KAMPUS")))
        vm.odswiez(); advanceUntilIdle()
        assertEquals("Pilny alert: Awaria", powiadomienia.pokazane.single().tytul)
    }

    @Test
    fun usunDaneUzytkownika_czysciListeBudynkiISynchronizacje() = runTest(dispatcher) {
        val api = ApiAlertow().apply { alerty = listOf(alert("1", PriorytetAlertu.NORMALNY)) }
        val ustawienia = FalszyweUstawienia(false, setOf("WM"))
        val vm = AlertyViewModel(api, ustawienia = ustawienia, zegar = { 5L })
        advanceUntilIdle()
        assertTrue(vm.stan.value is StanEkranu.Dane)

        vm.usunDaneUzytkownika()
        advanceUntilIdle()
        assertEquals(StanEkranu.Pusto, vm.stan.value)
        assertEquals(null, vm.ostatniaSynchronizacja.value)
        assertEquals(emptySet(), vm.mojeBudynki.value)
    }
}
