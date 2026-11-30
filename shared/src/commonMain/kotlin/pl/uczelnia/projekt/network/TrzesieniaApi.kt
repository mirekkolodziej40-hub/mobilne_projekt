package pl.uczelnia.projekt.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import pl.uczelnia.projekt.model.TrzesienieZiemi
import pl.uczelnia.projekt.network.dto.UsgsOdpowiedzDto

/** Odczyt ostatnich trzęsień ziemi (zadanie 5.5). */
interface TrzesieniaApi {
    suspend fun pobierzTrzesienia(): List<TrzesienieZiemi>
}

/** Implementacja oparta o USGS Earthquake API (GeoJSON). */
class KtorTrzesieniaApi(
    private val klient: HttpClient,
    private val adresBazowy: String = ADRES_USGS,
    private val trybSymulacji: () -> TrybSymulacji = { TrybSymulacji.BRAK }
) : TrzesieniaApi {

    override suspend fun pobierzTrzesienia(): List<TrzesienieZiemi> {
        val tryb = trybSymulacji()
        val adres = when (tryb) {
            // Ścieżka spoza /fdsnws/event/1/ – USGS zwraca dla niej 404 (pod /fdsnws/event/1/* odpowiada 200 ze stroną HTML)
            TrybSymulacji.NIE_ZNALEZIONO -> "$adresBazowy/nieistniejacy-endpoint"
            TrybSymulacji.ZLY_HOST -> "${SymulacjaBledow.ZLY_HOST}/fdsnws/event/1/query"
            else -> "$adresBazowy/fdsnws/event/1/query"
        }
        opoznijJesliWolnaSiec(tryb)
        val odpowiedz: UsgsOdpowiedzDto = klient.get(adres) {
            parameter("format", "geojson")
            parameter("minmagnitude", 4.5)
            parameter("orderby", "time")
            parameter("limit", 20)
            zastosujTimeout(tryb)
        }.body()
        return odpowiedz.features.map { it.naModel() }
    }

    companion object {
        const val ADRES_USGS = "https://earthquake.usgs.gov"
    }
}
