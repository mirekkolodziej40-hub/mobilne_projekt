package pl.uczelnia.projekt

import androidx.compose.runtime.Composable

/**
 * Zwraca funkcję otwierającą wybieranie numeru (zakładka Pomoc, karta alertu).
 * Android: ACTION_DIAL – bez uprawnienia CALL_PHONE, użytkownik sam zatwierdza połączenie.
 * iOS: adres tel: (system pyta o potwierdzenie).
 */
@Composable
expect fun rememberZadzwon(): (numer: String) -> Unit

/**
 * Narzędzia deweloperskie (symulacja błędów sieci) widoczne tylko w wersji debug.
 * Ustawiane przez zależności platformowe: Android – flaga FLAG_DEBUGGABLE, iOS – Platform.isDebugBinary.
 */
object TrybDeweloperski {
    var wlaczony: Boolean = false
        internal set
}
