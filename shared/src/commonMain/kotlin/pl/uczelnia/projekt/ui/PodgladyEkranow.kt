package pl.uczelnia.projekt.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import pl.uczelnia.projekt.EkranAlerty
import pl.uczelnia.projekt.EkranPomoc
import pl.uczelnia.projekt.WidokAlertow
import pl.uczelnia.projekt.model.Alert
import pl.uczelnia.projekt.model.PriorytetAlertu
import pl.uczelnia.projekt.model.TrzesienieZiemi
import pl.uczelnia.projekt.ui.theme.ProjektTheme
import pl.uczelnia.projekt.viewmodel.StanEkranu

// Podglądy (@Preview) stanów zakładki Alerty (Etap 7) i zakładki Pomoc. Dane tylko do podglądu w IDE.

private val alertyDoPodgladu = listOf(
    Alert(
        "a1", "Pożar – Wydział Elektrotechniki i Informatyki",
        "Miejsce: Wydział Elektrotechniki i Informatyki\nLiczba osób w grupie: 4\nPILNE wezwanie pomocy",
        "11.12.2026 12:05", PriorytetAlertu.PILNY, listOf("kat:POZAR", "bud:WEII")
    ),
    Alert(
        "a2", "Awaria – Cały kampus",
        "Miejsce: Cały kampus\nLiczba osób w grupie: 1\nZgłoszenie zwykłe (niepilne)",
        "11.12.2026 10:40", PriorytetAlertu.NORMALNY, listOf("kat:AWARIA", "bud:KAMPUS")
    )
)

private const val BLAD_PRZYKLAD =
    "Brak połączenia z internetem lub serwer jest nieosiągalny. Sprawdź sieć i spróbuj ponownie."

@Composable
private fun Ramka(ciemny: Boolean = false, content: @Composable () -> Unit) {
    ProjektTheme(darkTheme = ciemny) {
        Column(Modifier.background(MaterialTheme.colorScheme.background).padding(16.dp)) { content() }
    }
}

@Composable
private fun PodgladAlerty(widok: WidokAlertow, ciemny: Boolean = false) = Ramka(ciemny) {
    EkranAlerty(widok, onOdswiez = {}, onZadzwon = {}, onWybierzBudynki = {})
}

@Preview
@Composable
fun PodgladAlertyLadowanie() = PodgladAlerty(WidokAlertow(StanEkranu.Ladowanie))

@Preview
@Composable
fun PodgladAlertyDane() = PodgladAlerty(WidokAlertow(StanEkranu.Dane(alertyDoPodgladu), setOf("WEII"), 1796034839363))

@Preview
@Composable
fun PodgladAlertyDaneCiemny() = PodgladAlerty(WidokAlertow(StanEkranu.Dane(alertyDoPodgladu), setOf("WEII"), 1796034839363), ciemny = true)

@Preview
@Composable
fun PodgladAlertyOffline() = PodgladAlerty(WidokAlertow(StanEkranu.Dane(alertyDoPodgladu), emptySet(), 1796034839363, zPamieci = true))

@Preview
@Composable
fun PodgladAlertyBlad() = PodgladAlerty(WidokAlertow(StanEkranu.Blad(BLAD_PRZYKLAD)))

@Preview
@Composable
fun PodgladAlertyPusto() = PodgladAlerty(WidokAlertow(StanEkranu.Pusto, ostatniaSynchronizacja = 1796034839363))

@Preview
@Composable
fun PodgladPomoc() = Ramka {
    EkranPomoc(
        onZadzwon = {},
        trzesienia = StanEkranu.Dane(
            listOf(TrzesienieZiemi("us1", "northern Mid-Atlantic Ridge", "M 5.3", "11.12.2026 09:13", 10.0, "brak oceny", false, null))
        ),
        onOdswiezTrzesienia = {}
    )
}

@Preview
@Composable
fun PodgladPomocTrzesieniaBlad() = Ramka { EkranPomoc(onZadzwon = {}, trzesienia = StanEkranu.Blad(BLAD_PRZYKLAD), onOdswiezTrzesienia = {}) }
