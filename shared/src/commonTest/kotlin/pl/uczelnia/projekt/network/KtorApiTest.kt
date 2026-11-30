package pl.uczelnia.projekt.network

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.ServerResponseException
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import pl.uczelnia.projekt.model.NowyAlert
import pl.uczelnia.projekt.model.PriorytetAlertu
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class KtorApiTest {

    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

    private fun silnik(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) =
        MockEngine(handler)

    // Fragment prawdziwej odpowiedzi ntfy (NDJSON) – linia "open" ma być pominięta
    private val ndjson = """
        {"id":"a1","time":1796000000,"event":"open","topic":"ewakuacja-pollub-alerty"}
        {"id":"m1","time":1796000100,"expires":1796043300,"event":"message","topic":"ewakuacja-pollub-alerty","title":"Pożar","message":"Budynek A","priority":5,"tags":["fire"]}
        {"id":"m2","time":1796000200,"expires":1796043400,"event":"message","topic":"ewakuacja-pollub-alerty","message":"Bez tytułu","nowePoleKtoregoNieZnamy":true}

    """.trimIndent()

    private val geojson = """
        {"type":"FeatureCollection","metadata":{"count":2},
         "features":[
          {"type":"Feature","properties":{"mag":5.3,"place":"northern Mid-Atlantic Ridge","time":1796034839363,"url":"https://earthquake.usgs.gov/earthquakes/eventpage/us6000uehk","tsunami":0,"alert":null,"status":"reviewed"},
           "geometry":{"type":"Point","coordinates":[-46.3452,23.8036,10]},"id":"us6000uehk"},
          {"type":"Feature","properties":{"mag":null,"place":null,"time":1796034740269},"geometry":null,"id":"us2"}
         ]}
    """.trimIndent()

    @Test
    fun ntfy_get_parsujeNdjsonIFiltrujeZdarzenia() = runTest {
        var zapytanie: HttpRequestData? = null
        val api = KtorAlertyApi(utworzKlientaHttp(silnik {
            zapytanie = it
            respond(ndjson, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/x-ndjson"))
        }))
        val alerty = api.pobierzAlerty()

        val z = assertNotNull(zapytanie)
        assertEquals(HttpMethod.Get, z.method)
        assertEquals("/ewakuacja-pollub-alerty/json", z.url.encodedPath)
        assertEquals("1", z.url.parameters["poll"])
        assertEquals("12h", z.url.parameters["since"])
        // tylko "message", od najnowszego
        assertEquals(listOf("m2", "m1"), alerty.map { it.id })
        assertEquals("Pożar", alerty[1].tytul)
        assertEquals(PriorytetAlertu.PILNY, alerty[1].priorytet)
        assertEquals("Alert bez tytułu", alerty[0].tytul)
    }

    @Test
    fun ntfy_get_pustaOdpowiedzToPustaLista() = runTest {
        val api = KtorAlertyApi(utworzKlientaHttp(silnik { respond("", HttpStatusCode.OK) }))
        assertTrue(api.pobierzAlerty().isEmpty())
    }

    @Test
    fun ntfy_post_wysylaJson() = runTest {
        var cialo = ""
        var zapytanie: HttpRequestData? = null
        val api = KtorAlertyApi(utworzKlientaHttp(silnik {
            zapytanie = it
            cialo = it.body.toByteArray().decodeToString()
            respond(
                """{"id":"n1","time":1796000300,"expires":1796043500,"event":"message","topic":"ewakuacja-pollub-alerty","title":"Awaria zasilania","message":"Treść","priority":3}""",
                HttpStatusCode.OK, jsonHeaders
            )
        }))
        val wynik = api.wyslijAlert(NowyAlert("Awaria zasilania", "Treść", PriorytetAlertu.NORMALNY, listOf("warning")))

        val z = assertNotNull(zapytanie)
        assertEquals(HttpMethod.Post, z.method)
        assertEquals("https://ntfy.sh/", z.url.toString())
        val json = jsonApi.parseToJsonElement(cialo).jsonObject
        assertEquals("ewakuacja-pollub-alerty", json["topic"]!!.jsonPrimitive.content)
        assertEquals("Awaria zasilania", json["title"]!!.jsonPrimitive.content)
        assertEquals(3, json["priority"]!!.jsonPrimitive.int)
        assertEquals("warning", json["tags"]!!.jsonArray[0].jsonPrimitive.content)
        assertEquals("n1", wynik.id)
        assertEquals("Awaria zasilania", wynik.tytul)
    }

    @Test
    fun ntfy_404_rzucaClientRequestException() = runTest {
        val api = KtorAlertyApi(utworzKlientaHttp(silnik {
            respond("""{"code":40401,"http":404,"error":"page not found"}""", HttpStatusCode.NotFound, jsonHeaders)
        }))
        val e = assertFailsWith<ClientRequestException> { api.pobierzAlerty() }
        assertEquals(404, e.response.status.value)
        assertTrue(opiszBlad(e).contains("404"))
    }

    @Test
    fun usgs_get_mapujeGeoJson() = runTest {
        var zapytanie: HttpRequestData? = null
        val api = KtorTrzesieniaApi(utworzKlientaHttp(silnik {
            zapytanie = it
            respond(geojson, HttpStatusCode.OK, jsonHeaders)
        }))
        val lista = api.pobierzTrzesienia()

        val z = assertNotNull(zapytanie)
        assertEquals("/fdsnws/event/1/query", z.url.encodedPath)
        assertEquals("geojson", z.url.parameters["format"])
        assertEquals("4.5", z.url.parameters["minmagnitude"])
        assertEquals("20", z.url.parameters["limit"])
        assertEquals(2, lista.size)
        assertEquals("M 5.3", lista[0].magnituda)
        assertEquals(10.0, lista[0].glebokoscKm)
        assertEquals("brak oceny", lista[0].poziomAlarmu)
        assertEquals("M ?", lista[1].magnituda)
        assertEquals("Nieznana lokalizacja", lista[1].miejsce)
    }

    @Test
    fun usgs_500_rzucaServerResponseException() = runTest {
        val api = KtorTrzesieniaApi(utworzKlientaHttp(silnik { respond("Internal error", HttpStatusCode.InternalServerError) }))
        val e = assertFailsWith<ServerResponseException> { api.pobierzTrzesienia() }
        assertTrue(opiszBlad(e).contains("Serwer jest chwilowo niedostępny"))
    }

    @Test
    fun usgs_zlyJson_toBladFormatu() = runTest {
        val api = KtorTrzesieniaApi(utworzKlientaHttp(silnik { respond("{\"features\": 5}", HttpStatusCode.OK, jsonHeaders) }))
        val e = assertFailsWith<Exception> { api.pobierzTrzesienia() }
        assertTrue(opiszBlad(e).contains("nieoczekiwanym formacie"), "Otrzymano: ${opiszBlad(e)} dla $e")
    }

    @Test
    fun usgs_odpowiedzHtmlZamiastJson_toBladFormatu() = runTest {
        // Serwer odpowiada 200, ale stroną HTML (np. nieznana ścieżka) – Ktor rzuca NoTransformationFoundException
        val api = KtorTrzesieniaApi(utworzKlientaHttp(silnik {
            respond("<html></html>", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "text/html; charset=UTF-8"))
        }))
        val e = assertFailsWith<Exception> { api.pobierzTrzesienia() }
        assertTrue(opiszBlad(e).contains("nieoczekiwanym formacie"), "Otrzymano: ${opiszBlad(e)} dla $e")
    }

    @Test
    fun symulacja404_zmieniaAdres() = runTest {
        var sciezka = ""
        val api = KtorTrzesieniaApi(
            utworzKlientaHttp(silnik { sciezka = it.url.encodedPath; respond("", HttpStatusCode.NotFound) }),
            trybSymulacji = { TrybSymulacji.NIE_ZNALEZIONO }
        )
        assertFailsWith<ClientRequestException> { api.pobierzTrzesienia() }
        assertEquals("/nieistniejacy-endpoint", sciezka)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun symulacjaWolnejSieci_zwracaDanePoOpoznieniu() = runTest {
        val api = KtorTrzesieniaApi(
            utworzKlientaHttp(silnik { respond(geojson, HttpStatusCode.OK, jsonHeaders) }),
            trybSymulacji = { TrybSymulacji.WOLNA_SIEC }
        )
        assertEquals(2, api.pobierzTrzesienia().size)
        assertTrue(testScheduler.currentTime >= SymulacjaBledow.OPOZNIENIE_WOLNEJ_SIECI_MS)
    }
}
