package pl.uczelnia.projekt.network

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.UserAgent
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/** Wartości limitów czasu (ms) – opis i uzasadnienie w README (zadanie 5.3). */
object LimityCzasu {
    /** Całe żądanie (połączenie + wysłanie + odebranie odpowiedzi). */
    const val ZADANIE_MS = 15_000L
    /** Nawiązanie połączenia TCP/TLS. */
    const val POLACZENIE_MS = 10_000L
    /** Maksymalna przerwa między pakietami danych. */
    const val GNIAZDO_MS = 15_000L
}

/**
 * Wspólna konfiguracja JSON: ignorowanie nieznanych pól (API mogą dodawać nowe),
 * brak wymogu jawnych nulli, tolerancyjne parsowanie, zapis wartości domyślnych.
 */
val jsonApi: Json = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    isLenient = true
    coerceInputValues = true
    // Wysyłamy także pola z wartościami domyślnymi (np. priority = 3)
    encodeDefaults = true
}

/** Jedno miejsce konfiguracji klienta HTTP – używane w aplikacji i w testach (MockEngine). */
fun HttpClientConfig<*>.konfigurujKlienta() {
    // Kody 4xx/5xx zamieniane na wyjątki (ClientRequestException / ServerResponseException)
    expectSuccess = true

    install(HttpTimeout) {
        requestTimeoutMillis = LimityCzasu.ZADANIE_MS
        connectTimeoutMillis = LimityCzasu.POLACZENIE_MS
        socketTimeoutMillis = LimityCzasu.GNIAZDO_MS
    }
    install(ContentNegotiation) {
        json(jsonApi)
    }
    install(UserAgent) {
        agent = "EwakuacjaApp/1.0 (projekt studencki KMP)"
    }
    defaultRequest {
        headers.append(HttpHeaders.Accept, ContentType.Application.Json.toString())
    }
}

/** Klient z silnikiem platformowym (OkHttp na Androidzie, Darwin na iOS – wybierany automatycznie). */
fun utworzKlientaHttp(): HttpClient = HttpClient { konfigurujKlienta() }

/** Klient z podanym silnikiem (np. MockEngine w testach). */
fun utworzKlientaHttp(silnik: HttpClientEngine): HttpClient = HttpClient(silnik) { konfigurujKlienta() }
