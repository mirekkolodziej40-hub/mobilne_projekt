package pl.uczelnia.projekt

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

private const val KANAL_ALERTY = "alerty_ewakuacyjne"
private const val KANAL_ZGLOSZENIA = "potwierdzenia_zgloszen"

/**
 * Etap 6 (zadanie 7.4): powiadomienia lokalne na Androidzie.
 * Dwa kanały o polskich nazwach – użytkownik może wyciszyć każdy osobno.
 */
class PowiadomieniaAndroid(
    private val app: Context
) : Powiadomienia {

    init {
        // Kanały istnieją od Androida 8 (API 26); tworzymy je, zanim pojawi się pierwsze powiadomienie.
        if (Build.VERSION.SDK_INT >= 26) {
            val menedzer = app.getSystemService(NotificationManager::class.java)
            menedzer.createNotificationChannel(
                NotificationChannel(
                    KANAL_ALERTY,
                    "Alerty ewakuacyjne",
                    // Wysoka ważność: dźwięk i baner – pilny alert dotyczy bezpieczeństwa ludzi.
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "Nowe pilne alerty ewakuacyjne w okolicy" }
            )
            menedzer.createNotificationChannel(
                NotificationChannel(
                    KANAL_ZGLOSZENIA,
                    "Potwierdzenia zgłoszeń",
                    // Domyślna ważność: dźwięk bez banera – to tylko potwierdzenie własnej akcji.
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = "Potwierdzenie, że Twoje zgłoszenie zostało wysłane" }
            )
        }
    }

    override fun pokaz(tytul: String, tresc: String, rodzaj: RodzajPowiadomienia, opoznienieSek: Int) {
        Handler(Looper.getMainLooper()).postDelayed(
            { wyslij(tytul, tresc, rodzaj) },
            opoznienieSek.coerceAtLeast(0) * 1000L
        )
    }

    override fun sprawdzZgode(wynik: (Boolean) -> Unit) {
        wynik(NotificationManagerCompat.from(app).areNotificationsEnabled())
    }

    @SuppressLint("MissingPermission")
    private fun wyslij(tytul: String, tresc: String, rodzaj: RodzajPowiadomienia) {
        val menedzer = NotificationManagerCompat.from(app)
        // Zgoda mogła zostać wycofana w ustawieniach systemu po jej udzieleniu – sprawdzamy za każdym razem.
        if (!menedzer.areNotificationsEnabled()) return

        // Dotknięcie powiadomienia otwiera (lub przywraca) aplikację.
        val intencja = app.packageManager.getLaunchIntentForPackage(app.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            ?: return
        val akcja = PendingIntent.getActivity(
            app, 0, intencja, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val alert = rodzaj == RodzajPowiadomienia.ALERT_EWAKUACYJNY
        val powiadomienie = NotificationCompat.Builder(app, if (alert) KANAL_ALERTY else KANAL_ZGLOSZENIA)
            .setSmallIcon(if (alert) android.R.drawable.ic_dialog_alert else android.R.drawable.ic_dialog_info)
            .setContentTitle(tytul)
            .setContentText(tresc)
            .setPriority(if (alert) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(if (alert) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_STATUS)
            // Treść nie zawiera danych osobowych, więc może być widoczna na ekranie blokady.
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(akcja)
            .setAutoCancel(true)
            .build()
        menedzer.notify(System.currentTimeMillis().toInt(), powiadomienie)
    }
}

@Composable
actual fun rememberProsbaOPowiadomienia(
    poWyniku: (Boolean) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val okno = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
        poWyniku
    )
    return {
        if (Build.VERSION.SDK_INT >= 33) {
            okno.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            // Android 12 i starsze: brak okna zgody, liczy się tylko przełącznik w ustawieniach systemu.
            poWyniku(NotificationManagerCompat.from(context).areNotificationsEnabled())
        }
    }
}

@Composable
actual fun rememberOtworzUstawieniaPowiadomien(): () -> Unit {
    val context = LocalContext.current
    return {
        val intencja = if (Build.VERSION.SDK_INT >= 26) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
        }
        context.startActivity(intencja.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
