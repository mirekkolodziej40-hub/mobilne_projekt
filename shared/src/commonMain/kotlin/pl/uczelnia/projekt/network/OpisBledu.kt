package pl.uczelnia.projekt.network

import io.ktor.client.call.NoTransformationFoundException
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.RedirectResponseException
import io.ktor.client.plugins.ServerResponseException
import io.ktor.serialization.ContentConvertException
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException

/**
 * Zamienia wyjątek z warstwy sieci na zrozumiały komunikat po polsku (zadanie 5.8).
 * Kolejność ma znaczenie: wyjątki przekroczenia czasu dziedziczą po IOException.
 */
fun opiszBlad(blad: Throwable): String = when (blad) {
    is HttpRequestTimeoutException,
    is ConnectTimeoutException,
    is SocketTimeoutException ->
        "Przekroczono czas oczekiwania na odpowiedź serwera. Sprawdź połączenie i spróbuj ponownie."

    is ClientRequestException -> when (blad.response.status.value) {
        404 -> "Nie znaleziono zasobu (błąd 404). Adres usługi mógł się zmienić."
        429 -> "Zbyt wiele zapytań (błąd 429). Odczekaj chwilę i spróbuj ponownie."
        401, 403 -> "Brak dostępu do usługi (błąd ${blad.response.status.value})."
        else -> "Błędne zapytanie do serwera (błąd ${blad.response.status.value})."
    }

    is ServerResponseException ->
        "Serwer jest chwilowo niedostępny (błąd ${blad.response.status.value}). Spróbuj później."

    is RedirectResponseException ->
        "Nieoczekiwane przekierowanie (błąd ${blad.response.status.value})."

    is SerializationException, is ContentConvertException, is NoTransformationFoundException ->
        "Otrzymano dane w nieoczekiwanym formacie. Nie udało się ich odczytać."

    is IOException ->
        "Brak połączenia z internetem lub serwer jest nieosiągalny. Sprawdź sieć i spróbuj ponownie."

    else -> if (wygladaNaBladSieci(blad)) {
        "Brak połączenia z internetem lub serwer jest nieosiągalny. Sprawdź sieć i spróbuj ponownie."
    } else {
        "Wystąpił nieoczekiwany błąd: ${blad.message ?: blad::class.simpleName ?: "nieznany"}"
    }
}

/**
 * Na niektórych platformach błędy DNS/połączenia mają typy spoza commonMain
 * (np. UnresolvedAddressException na JVM, DarwinHttpRequestException na iOS) –
 * rozpoznajemy je po nazwie klasy.
 */
private fun wygladaNaBladSieci(blad: Throwable): Boolean {
    var biezacy: Throwable? = blad
    while (biezacy != null) {
        val nazwa = biezacy::class.simpleName.orEmpty()
        if (biezacy is IOException ||
            nazwa.contains("UnresolvedAddress") ||
            nazwa.contains("UnknownHost") ||
            nazwa.contains("Darwin") ||
            nazwa.contains("Connect")
        ) return true
        biezacy = biezacy.cause
    }
    return false
}
