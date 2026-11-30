package pl.uczelnia.projekt.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import pl.uczelnia.projekt.EkranPowiadomienia
import pl.uczelnia.projekt.EkranStartowy
import pl.uczelnia.projekt.model.Alert
import pl.uczelnia.projekt.model.PriorytetAlertu
import pl.uczelnia.projekt.model.TrzesienieZiemi
import pl.uczelnia.projekt.network.TrybSymulacji
import pl.uczelnia.projekt.ui.theme.ProjektTheme
import pl.uczelnia.projekt.viewmodel.StanEkranu

// Podglądy (@Preview) każdego z czterech stanów obu ekranów z danymi z sieci (zadanie 5.7).

private val przykladoweTrzesienia = listOf(
    TrzesienieZiemi("us1", "northern Mid-Atlantic Ridge", "M 5.3", "30.11.2026 14:13", 10.0, "brak oceny", false, null),
    TrzesienieZiemi("us2", "63 km NNE of Isangel, Vanuatu", "M 5.0", "30.11.2026 14:12", 35.0, "zielony", false, null),
    TrzesienieZiemi("us3", "off the east coast of Honshu, Japan", "M 6.4", "29.11.2026 03:41", 22.5, "żółty", true, null)
)

private val przykladoweAlerty = listOf(
    Alert("a1", "Zagrożenie pożarowe", "Zgłaszający: Jan Kowalski\nLiczba osób w grupie: 4\nPILNE wezwanie pomocy", "30.11.2026 12:05", PriorytetAlertu.PILNY),
    Alert("a2", "Awaria zasilania", "Zgłaszający: Anna Nowak\nLiczba osób w grupie: 1\nZgłoszenie zwykłe (niepilne)", "30.11.2026 10:40", PriorytetAlertu.NORMALNY)
)

private const val BLAD_PRZYKLAD =
    "Brak połączenia z internetem lub serwer jest nieosiągalny. Sprawdź sieć i spróbuj ponownie."

@Composable
private fun Ramka(content: @Composable () -> Unit) {
    ProjektTheme(darkTheme = false) {
        Column(Modifier.background(MaterialTheme.colorScheme.background).padding(16.dp)) { content() }
    }
}

@Composable
private fun PodgladStart(stan: StanEkranu<TrzesienieZiemi>) = Ramka { EkranStartowy(stan, onOdswiezTrzesienia = {}) }

@Composable
private fun PodgladAlerty(stan: StanEkranu<Alert>) = Ramka {
    EkranPowiadomienia(
        settingNotifications = true, onSettingNotificationsChanged = {},
        settingDarkMode = false, onSettingDarkModeChanged = {},
        settingOfflineMode = true, onSettingOfflineModeChanged = {},
        stanAlertow = stan, onOdswiezAlerty = {},
        trybSymulacji = TrybSymulacji.BRAK, onZmienTrybSymulacji = {}
    )
}

@Preview
@Composable
fun PodgladStartLadowanie() = PodgladStart(StanEkranu.Ladowanie)

@Preview
@Composable
fun PodgladStartDane() = PodgladStart(StanEkranu.Dane(przykladoweTrzesienia))

@Preview
@Composable
fun PodgladStartBlad() = PodgladStart(StanEkranu.Blad(BLAD_PRZYKLAD))

@Preview
@Composable
fun PodgladStartPusto() = PodgladStart(StanEkranu.Pusto)

@Preview
@Composable
fun PodgladAlertyLadowanie() = PodgladAlerty(StanEkranu.Ladowanie)

@Preview
@Composable
fun PodgladAlertyDane() = PodgladAlerty(StanEkranu.Dane(przykladoweAlerty))

@Preview
@Composable
fun PodgladAlertyBlad() = PodgladAlerty(StanEkranu.Blad("Nie znaleziono zasobu (błąd 404). Adres usługi mógł się zmienić."))

@Preview
@Composable
fun PodgladAlertyPusto() = PodgladAlerty(StanEkranu.Pusto)
