package pl.uczelnia.projekt.viewmodel

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import pl.uczelnia.projekt.data.InMemoryIncydentRepository
import pl.uczelnia.projekt.data.Priorytet
import pl.uczelnia.projekt.model.Alert
import pl.uczelnia.projekt.model.KategoriaAlertu
import pl.uczelnia.projekt.model.NowyAlert
import pl.uczelnia.projekt.model.Zgloszenie
import pl.uczelnia.projekt.model.alertZeZgloszenia
import pl.uczelnia.projekt.network.AlertyApi
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** „Moje zgłoszenia” (CRUD z Etapu 3 podłączony do zakładki Zgłoś). */
@OptIn(ExperimentalCoroutinesApi::class)
class IncydentViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val vm = IncydentViewModel(InMemoryIncydentRepository())
    private val zgloszenie = Zgloszenie(KategoriaAlertu.POZAR, "WEII", "4", pilne = true, opis = " Dym na parterze ")

    @BeforeTest
    fun przygotuj() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun posprzataj() = Dispatchers.resetMain()

    @Test
    fun dodawanie_przycinaTekst_aPustyTytulJestOdrzucany() {
        assertFalse(vm.zapisz(null, "  ", "", "", Priorytet.NISKI))
        assertTrue(vm.incydenty.value.isEmpty())

        assertTrue(vm.zapisz(null, " Zastawione wyjście ", " Rektorat ", "", Priorytet.NISKI))
        val zapisane = vm.incydenty.value.single()
        assertEquals("Zastawione wyjście", zapisane.tytul)
        assertEquals("Rektorat", zapisane.lokalizacja)
    }

    @Test
    fun edycja_zmieniaWpisBezDuplikatuIZachowujeUlubione() {
        vm.zapisz(null, "Awaria", "Rektorat", "", Priorytet.NISKI)
        val id = vm.incydenty.value.single().id
        vm.przelaczUlubiony(id)

        assertTrue(vm.zapisz(id, "Awaria windy", "Rektorat", "Piętro 2", Priorytet.WYSOKI))

        val po = vm.incydenty.value.single()
        assertEquals("Awaria windy", po.tytul)
        assertEquals(Priorytet.WYSOKI, po.priorytet)
        assertTrue(po.ulubiony)
    }

    @Test
    fun usuwanie_jednegoIWszystkich() {
        repeat(3) { vm.zapisz(null, "Zgłoszenie $it", "", "", Priorytet.SREDNI) }
        vm.usun(vm.incydenty.value.first().id)
        assertEquals(listOf("Zgłoszenie 1", "Zgłoszenie 2"), vm.incydenty.value.map { it.tytul })
        vm.usunWszystko()
        assertTrue(vm.incydenty.value.isEmpty())
    }

    @Test
    fun udanaWysylka_zapisujeJednaKopie() = runTest(dispatcher) {
        val alertyVm = AlertyViewModel(ApiAlertow())
        advanceUntilIdle()
        alertyVm.wyslij(alertZeZgloszenia(zgloszenie)) { vm.zapiszWyslane(zgloszenie) }
        advanceUntilIdle()

        val kopia = vm.incydenty.value.single()
        assertEquals("Pożar", kopia.tytul)
        assertEquals("Wydział Elektrotechniki i Informatyki", kopia.lokalizacja)
        assertEquals("Liczba osób: 4\nDym na parterze", kopia.opis)
        assertEquals(Priorytet.WYSOKI, kopia.priorytet)
    }

    @Test
    fun nieudanaWysylka_nieZapisujeKopii() = runTest(dispatcher) {
        val api = object : AlertyApi {
            override suspend fun pobierzAlerty(): List<Alert> = emptyList()
            override suspend fun wyslijAlert(alert: NowyAlert): Alert = error("brak sieci")
        }
        val alertyVm = AlertyViewModel(api)
        advanceUntilIdle()
        alertyVm.wyslij(alertZeZgloszenia(zgloszenie)) { vm.zapiszWyslane(zgloszenie) }
        advanceUntilIdle()

        assertTrue(alertyVm.komunikat.value is KomunikatWysylki.Blad)
        assertTrue(vm.incydenty.value.isEmpty())
    }
}
