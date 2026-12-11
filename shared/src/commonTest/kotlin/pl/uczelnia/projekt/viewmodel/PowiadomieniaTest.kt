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

private data class Pokazane(val tytul: String, val tresc: String, val rodzaj: RodzajPowiadomienia)

private class FalszywePowiadomienia : Powiadomienia {
    val pokazane = mutableListOf<Pokazane>()
    override fun pokaz(tytul: String, tresc: String, rodzaj: RodzajPowiadomienia, opoznienieSek: Int) {
        pokazane += Pokazane(tytul, tresc, rodzaj)
    }
    override fun sprawdzZgode(wynik: (Boolean) -> Unit) = wynik(true)
}

private class FalszyweUstawienia(wlaczone: Boolean) : Ustawienia {
    private val stan = MutableStateFlow(wlaczone)
    override val powiadomieniaWlaczone: StateFlow<Boolean> = stan
    override suspend fun ustawPowiadomienia(wlaczone: Boolean) {
        stan.value = wlaczone
    }
}

private class ApiAlertow : AlertyApi {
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
}
