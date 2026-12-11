package pl.uczelnia.projekt

import androidx.compose.runtime.Composable
import platform.Foundation.NSURL
import platform.Foundation.NSUUID
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenNotificationSettingsURLString
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNNotification
import platform.UserNotifications.UNNotificationPresentationOptionBanner
import platform.UserNotifications.UNNotificationPresentationOptionList
import platform.UserNotifications.UNNotificationPresentationOptionSound
import platform.UserNotifications.UNNotificationPresentationOptions
import platform.UserNotifications.UNUserNotificationCenterDelegateProtocol
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/**
 * Etap 6 (zadanie 7.5): powiadomienia lokalne na iOS (UserNotifications).
 * iOS sam sprawdza zgodę przy dostarczeniu – bez zgody powiadomienie nie zostanie pokazane.
 * Delegat pozwala pokazać baner także wtedy, gdy aplikacja jest na pierwszym planie
 * (bez niego iOS pokazuje powiadomienia tylko dla aplikacji w tle).
 */
class PowiadomieniaIos : Powiadomienia {

    // Silna referencja – centrum powiadomień trzyma delegata słabo.
    private val delegat = DelegatPowiadomien()

    init {
        UNUserNotificationCenter.currentNotificationCenter().delegate = delegat
    }

    override fun sprawdzZgode(wynik: (Boolean) -> Unit) {
        UNUserNotificationCenter.currentNotificationCenter().getNotificationSettingsWithCompletionHandler { ustawienia ->
            val status = ustawienia?.authorizationStatus
            val dozwolone = status == UNAuthorizationStatusAuthorized || status == UNAuthorizationStatusProvisional
            dispatch_async(dispatch_get_main_queue()) { wynik(dozwolone) }
        }
    }

    override fun pokaz(tytul: String, tresc: String, rodzaj: RodzajPowiadomienia, opoznienieSek: Int) {
        val zawartosc = UNMutableNotificationContent().apply {
            setTitle(tytul)
            setBody(tresc)
            setSound(UNNotificationSound.defaultSound)
            // Wątek grupujący powiadomienia jednego rodzaju (odpowiednik kanału z Androida)
            setThreadIdentifier(rodzaj.name)
        }
        // Wyzwalacz czasowy wymaga odstępu większego od zera.
        val wyzwalacz = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(
            opoznienieSek.coerceAtLeast(1).toDouble(),
            repeats = false
        )
        val zadanie = UNNotificationRequest.requestWithIdentifier(
            NSUUID().UUIDString,
            zawartosc,
            wyzwalacz
        )
        UNUserNotificationCenter.currentNotificationCenter()
            .addNotificationRequest(zadanie, withCompletionHandler = null)
    }
}

private class DelegatPowiadomien : NSObject(), UNUserNotificationCenterDelegateProtocol {
    override fun userNotificationCenter(
        center: UNUserNotificationCenter,
        willPresentNotification: UNNotification,
        withCompletionHandler: (UNNotificationPresentationOptions) -> Unit
    ) {
        withCompletionHandler(
            UNNotificationPresentationOptionBanner or UNNotificationPresentationOptionList or UNNotificationPresentationOptionSound
        )
    }
}

@Composable
actual fun rememberProsbaOPowiadomienia(
    poWyniku: (Boolean) -> Unit
): () -> Unit {
    return {
        UNUserNotificationCenter.currentNotificationCenter()
            .requestAuthorizationWithOptions(
                UNAuthorizationOptionAlert or UNAuthorizationOptionSound
            ) { przyznano, _ ->
                // Odpowiedź przychodzi w wątku pomocniczym – wracamy do głównego.
                dispatch_async(dispatch_get_main_queue()) {
                    poWyniku(przyznano)
                }
            }
    }
}

@Composable
actual fun rememberOtworzUstawieniaPowiadomien(): () -> Unit {
    return {
        // iOS 16+: od razu ekran powiadomień tej aplikacji (zamiast ogólnych ustawień)
        NSURL.URLWithString(UIApplicationOpenNotificationSettingsURLString)?.let { url ->
            UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any>(), completionHandler = null)
        }
    }
}
