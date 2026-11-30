package pl.uczelnia.projekt.network

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFailsWith

class OpisBleduTest {

    /** Wywołuje klienta z MockEngine zwracającym dany kod i zwraca rzucony wyjątek. */
    private suspend fun wyjatekDlaKodu(kod: HttpStatusCode): Throwable {
        val klient = utworzKlientaHttp(MockEngine { respond("błąd", kod) })
        return assertFailsWith<Throwable> { klient.get("https://test.local/x") }
    }

    @Test
    fun brakPolaczenia() {
        assertContains(opiszBlad(IOException("Unable to resolve host")), "Brak połączenia")
    }

    @Test
    fun przekroczenieCzasu() {
        assertContains(opiszBlad(HttpRequestTimeoutException("https://x", 15_000)), "Przekroczono czas")
        assertContains(opiszBlad(ConnectTimeoutException("connect timeout")), "Przekroczono czas")
    }

    @Test
    fun blad404() = runTest {
        assertContains(opiszBlad(wyjatekDlaKodu(HttpStatusCode.NotFound)), "Nie znaleziono zasobu")
    }

    @Test
    fun blad429() = runTest {
        assertContains(opiszBlad(wyjatekDlaKodu(HttpStatusCode.TooManyRequests)), "Zbyt wiele zapytań")
    }

    @Test
    fun innyBladKlienta() = runTest {
        assertContains(opiszBlad(wyjatekDlaKodu(HttpStatusCode.BadRequest)), "Błędne zapytanie")
    }

    @Test
    fun bladSerwera() = runTest {
        val opis = opiszBlad(wyjatekDlaKodu(HttpStatusCode.InternalServerError))
        assertContains(opis, "Serwer jest chwilowo niedostępny")
        assertContains(opis, "500")
    }

    @Test
    fun bladFormatuDanych() {
        assertContains(opiszBlad(SerializationException("zły JSON")), "nieoczekiwanym formacie")
    }

    @Test
    fun innyBlad() {
        assertContains(opiszBlad(IllegalStateException("coś")), "nieoczekiwany błąd")
    }
}
