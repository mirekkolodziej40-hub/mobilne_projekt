package pl.uczelnia.projekt.viewmodel

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.io.IOException
import pl.uczelnia.projekt.model.Alert
import pl.uczelnia.projekt.model.NowyAlert
import pl.uczelnia.projekt.model.PriorytetAlertu
import pl.uczelnia.projekt.model.TrzesienieZiemi
import pl.uczelnia.projekt.network.AlertyApi
import pl.uczelnia.projekt.network.TrzesieniaApi
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Fałszywe API – zachowanie ustawiane w teście. */
private class FalszyweAlertyApi : AlertyApi {
    var alerty: List<Alert> = emptyList()
    var bladPobierania: Exception? = null
    var bladWysylki: Exception? = null
    val wyslane = mutableListOf<NowyAlert>()
    var liczbaPobran = 0
    /** Gdy ustawiona – wysyłka czeka na jej zakończenie (sprawdzenie stanu „wysyłanie”). */
    var bramka: CompletableDeferred<Unit>? = null

    override suspend fun pobierzAlerty(): List<Alert> {
        liczbaPobran++
        bladPobierania?.let { throw it }
        return alerty
    }

    override suspend fun wyslijAlert(alert: NowyAlert): Alert {
        bramka?.await()
        bladWysylki?.let { throw it }
        wyslane += alert
        val nowy = Alert("n${wyslane.size}", alert.tytul, alert.tresc, "30.11.2026 12:00", alert.priorytet)
        alerty = listOf(nowy) + alerty
        return nowy
    }
}

private class FalszyweTrzesieniaApi(
    var wynik: () -> List<TrzesienieZiemi>
) : TrzesieniaApi {
    override suspend fun pobierzTrzesienia(): List<TrzesienieZiemi> = wynik()
}

private fun alert(id: String) = Alert(id, "Tytuł $id", "Treść", "30.11.2026 10:00", PriorytetAlertu.NORMALNY)
private fun trzesienie(id: String) = TrzesienieZiemi(id, "Miejsce", "M 5.0", "30.11.2026 10:00", 10.0, "zielony", false, null)

@OptIn(ExperimentalCoroutinesApi::class)
class ViewModeleTest {
    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun przygotuj() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun posprzataj() = Dispatchers.resetMain()

    @Test
    fun trzesienia_sukces() = runTest(dispatcher) {
        val vm = TrzesieniaViewModel(FalszyweTrzesieniaApi { listOf(trzesienie("a"), trzesienie("b")) })
        assertIs<StanEkranu.Ladowanie>(vm.stan.value)
        advanceUntilIdle()
        val stan = assertIs<StanEkranu.Dane<TrzesienieZiemi>>(vm.stan.value)
        assertEquals(2, stan.elementy.size)
        assertFalse(stan.odswiezanie)
    }

    @Test
    fun trzesienia_pusto() = runTest(dispatcher) {
        val vm = TrzesieniaViewModel(FalszyweTrzesieniaApi { emptyList() })
        advanceUntilIdle()
        assertIs<StanEkranu.Pusto>(vm.stan.value)
    }

    @Test
    fun trzesienia_bladIPonowienie() = runTest(dispatcher) {
        val api = FalszyweTrzesieniaApi { throw IOException("brak sieci") }
        val vm = TrzesieniaViewModel(api)
        advanceUntilIdle()
        val blad = assertIs<StanEkranu.Blad>(vm.stan.value)
        assertTrue(blad.komunikat.contains("Brak połączenia"))

        api.wynik = { listOf(trzesienie("a")) }
        vm.ponow()
        assertIs<StanEkranu.Ladowanie>(vm.stan.value)
        advanceUntilIdle()
        assertIs<StanEkranu.Dane<TrzesienieZiemi>>(vm.stan.value)
    }

    @Test
    fun odswiezanie_zachowujeWidoczneDane() = runTest(dispatcher) {
        val vm = TrzesieniaViewModel(FalszyweTrzesieniaApi { listOf(trzesienie("a")) })
        advanceUntilIdle()
        vm.odswiez()
        val stan = assertIs<StanEkranu.Dane<TrzesienieZiemi>>(vm.stan.value)
        assertTrue(stan.odswiezanie)
        advanceUntilIdle()
        assertFalse(assertIs<StanEkranu.Dane<TrzesienieZiemi>>(vm.stan.value).odswiezanie)
    }

    @Test
    fun alerty_sukcesIPusto() = runTest(dispatcher) {
        val api = FalszyweAlertyApi().apply { alerty = listOf(alert("1")) }
        val vm = AlertyViewModel(api)
        advanceUntilIdle()
        assertEquals(1, assertIs<StanEkranu.Dane<Alert>>(vm.stan.value).elementy.size)

        api.alerty = emptyList()
        vm.odswiez()
        advanceUntilIdle()
        assertIs<StanEkranu.Pusto>(vm.stan.value)
    }

    @Test
    fun alerty_blad() = runTest(dispatcher) {
        val api = FalszyweAlertyApi().apply { bladPobierania = IllegalStateException("x") }
        val vm = AlertyViewModel(api)
        advanceUntilIdle()
        assertIs<StanEkranu.Blad>(vm.stan.value)
    }

    @Test
    fun wysylka_sukcesOdswiezaListe() = runTest(dispatcher) {
        val api = FalszyweAlertyApi()
        val vm = AlertyViewModel(api)
        advanceUntilIdle()
        assertIs<StanEkranu.Pusto>(vm.stan.value)

        vm.wyslij(NowyAlert("Pożar", "Treść", PriorytetAlertu.PILNY))
        vm.wyslij(NowyAlert("Drugi klik", "Treść", PriorytetAlertu.PILNY)) // ignorowany w trakcie wysyłania
        dispatcher.scheduler.runCurrent()
        // po zakończeniu wysyłki przycisk jest odblokowany
        advanceUntilIdle()
        assertFalse(vm.wysylanie.value)
        assertEquals(1, api.wyslane.size)
        assertIs<KomunikatWysylki.Sukces>(vm.komunikat.value)
        val stan = assertIs<StanEkranu.Dane<Alert>>(vm.stan.value)
        assertEquals("Pożar", stan.elementy.first().tytul)
        assertEquals(2, api.liczbaPobran)

        vm.wyczyscKomunikat()
        assertEquals(null, vm.komunikat.value)
    }

    @Test
    fun wysylka_blad() = runTest(dispatcher) {
        val api = FalszyweAlertyApi().apply { bladWysylki = IOException("brak sieci") }
        val vm = AlertyViewModel(api, pobierzOdRazu = false)
        vm.wyslij(NowyAlert("Pożar", "Treść", PriorytetAlertu.PILNY))
        dispatcher.scheduler.runCurrent()
        assertFalse(vm.wysylanie.value)
        val k = assertIs<KomunikatWysylki.Blad>(vm.komunikat.value)
        assertTrue(k.tekst.contains("Brak połączenia"))
    }

    @Test
    fun wysylka_flagaWysylaniaWTrakcie() = runTest(dispatcher) {
        val api = FalszyweAlertyApi().apply { bramka = CompletableDeferred() }
        val vm = AlertyViewModel(api, pobierzOdRazu = false)
        vm.wyslij(NowyAlert("Pożar", "Treść", PriorytetAlertu.PILNY))
        assertTrue(vm.wysylanie.value) // przycisk zablokowany od razu
        advanceUntilIdle()
        assertTrue(vm.wysylanie.value) // nadal czeka na odpowiedź serwera
        api.bramka!!.complete(Unit)
        advanceUntilIdle()
        assertFalse(vm.wysylanie.value)
        assertIs<KomunikatWysylki.Sukces>(vm.komunikat.value)
    }
}
