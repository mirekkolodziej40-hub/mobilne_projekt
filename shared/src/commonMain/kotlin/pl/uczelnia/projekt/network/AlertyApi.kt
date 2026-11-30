package pl.uczelnia.projekt.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.timeout
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.delay
import pl.uczelnia.projekt.model.Alert
import pl.uczelnia.projekt.model.NowyAlert
import pl.uczelnia.projekt.network.dto.NtfyWiadomoscDto

/** Odczyt i zapis alertów ewakuacyjnych (zadanie 5.5). */
interface AlertyApi {
    /** Alerty z ostatnich 12 godzin, od najnowszego. */
    suspend fun pobierzAlerty(): List<Alert>

    /** Publikuje alert i zwraca go w postaci zapisanej przez serwer. */
    suspend fun wyslijAlert(alert: NowyAlert): Alert
}

/** Implementacja oparta o ntfy.sh. Klient HTTP wstrzykiwany w konstruktorze (MockEngine w testach). */
class KtorAlertyApi(
    private val klient: HttpClient,
    private val adresBazowy: String = ADRES_NTFY,
    private val temat: String = TEMAT_ALERTOW,
    private val trybSymulacji: () -> TrybSymulacji = { TrybSymulacji.BRAK }
) : AlertyApi {

    override suspend fun pobierzAlerty(): List<Alert> {
        val tryb = trybSymulacji()
        val adres = when (tryb) {
            TrybSymulacji.NIE_ZNALEZIONO -> "${adresBazowy}/$SCIEZKA_404"
            TrybSymulacji.ZLY_HOST -> "${SymulacjaBledow.ZLY_HOST}/$temat/json"
            else -> "${adresBazowy}/$temat/json"
        }
        opoznijJesliWolnaSiec(tryb)
        val tekst = klient.get(adres) {
            parameter("poll", 1)
            parameter("since", "12h")
            zastosujTimeout(tryb)
        }.bodyAsText()
        // Odpowiedź to NDJSON: jeden obiekt JSON w każdej linii
        return tekst.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { jsonApi.decodeFromString(NtfyWiadomoscDto.serializer(), it) }
            .filter { it.event == "message" }
            .sortedByDescending { it.time }
            .map { it.naModel() }
            .toList()
    }

    override suspend fun wyslijAlert(alert: NowyAlert): Alert {
        val tryb = trybSymulacji()
        val adres = when (tryb) {
            TrybSymulacji.NIE_ZNALEZIONO -> "${adresBazowy}/$SCIEZKA_404"
            TrybSymulacji.ZLY_HOST -> "${SymulacjaBledow.ZLY_HOST}/"
            else -> "${adresBazowy}/"
        }
        opoznijJesliWolnaSiec(tryb)
        val odpowiedz: NtfyWiadomoscDto = klient.post(adres) {
            contentType(ContentType.Application.Json)
            setBody(alert.naDto(temat))
            zastosujTimeout(tryb)
        }.body()
        return odpowiedz.naModel()
    }

    companion object {
        const val ADRES_NTFY = "https://ntfy.sh"
        /** Publiczny temat projektu – to nie jest sekret (każdy znający nazwę może czytać i pisać). */
        const val TEMAT_ALERTOW = "ewakuacja-pollub-alerty"
        /**
         * Ścieżka, dla której ntfy zwraca 404 zarówno dla GET, jak i POST
         * (POST na „/v1/nieistniejacy-endpoint” dawał 400 „invalid topic”).
         */
        internal const val SCIEZKA_404 = "v1/nieistniejacy/endpoint"
    }
}

/** W trybie WOLNA_SIEC czeka przed wysłaniem żądania (anulowalne – delay reaguje na anulowanie korutyny). */
internal suspend fun opoznijJesliWolnaSiec(tryb: TrybSymulacji) {
    if (tryb == TrybSymulacji.WOLNA_SIEC) delay(SymulacjaBledow.OPOZNIENIE_WOLNEJ_SIECI_MS)
}

internal fun HttpRequestBuilder.zastosujTimeout(tryb: TrybSymulacji) {
    if (tryb == TrybSymulacji.TIMEOUT) {
        timeout { requestTimeoutMillis = SymulacjaBledow.LIMIT_TIMEOUT_MS }
    }
}
