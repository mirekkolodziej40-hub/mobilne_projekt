package pl.uczelnia.projekt.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pl.uczelnia.projekt.data.Priorytet
import pl.uczelnia.projekt.model.Alert
import pl.uczelnia.projekt.model.PriorytetAlertu
import pl.uczelnia.projekt.model.TrzesienieZiemi
import pl.uczelnia.projekt.network.TrybSymulacji
import pl.uczelnia.projekt.ui.theme.priorytetKolory
import pl.uczelnia.projekt.viewmodel.StanEkranu

/**
 * Bezstanowa sekcja listy z danymi z sieci – obsługuje cztery stany (zadanie 5.7):
 * ładowanie, dane, błąd (z „Spróbuj ponownie”) oraz brak danych (z „Odśwież”).
 * Lista jest zwykłą kolumną (maks. 20 elementów), bo ekran nadrzędny jest już przewijany.
 */
@Composable
fun <T> SekcjaDanychZSieci(
    tytul: String,
    stan: StanEkranu<T>,
    tekstPusto: String,
    onOdswiez: () -> Unit,
    modifier: Modifier = Modifier,
    element: @Composable (T) -> Unit
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(tytul, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            val trwa = stan is StanEkranu.Ladowanie || (stan is StanEkranu.Dane && stan.odswiezanie)
            if (trwa) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            } else {
                IconButton(onClick = onOdswiez) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Odśwież")
                }
            }
        }
        when (stan) {
            is StanEkranu.Ladowanie -> StanLadowania()
            is StanEkranu.Blad -> StanBledu(stan.komunikat, onPonow = onOdswiez)
            is StanEkranu.Pusto -> StanPusty(tekstPusto, onOdswiez = onOdswiez)
            is StanEkranu.Dane -> stan.elementy.forEach { element(it) }
        }
    }
}

@Composable
fun StanLadowania(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator()
        Spacer(Modifier.height(12.dp))
        Text("Pobieranie danych…", style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun StanBledu(komunikat: String, onPonow: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Filled.Warning, contentDescription = null, modifier = Modifier.size(36.dp))
            Spacer(Modifier.height(8.dp))
            Text(komunikat, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(12.dp))
            Button(onClick = onPonow) { Text("Spróbuj ponownie") }
        }
    }
}

@Composable
fun StanPusty(tekst: String, onOdswiez: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(36.dp))
        Spacer(Modifier.height(8.dp))
        Text(tekst, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onOdswiez) { Text("Odśwież") }
    }
}

/** Plakietka w kolorach priorytetów z motywu aplikacji. */
@Composable
private fun Plakietka(tekst: String, poziom: Priorytet) {
    val k = priorytetKolory(poziom)
    Surface(shape = MaterialTheme.shapes.small, color = k.tlo, contentColor = k.tekst) {
        Text(tekst, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
    }
}

private fun PriorytetAlertu.naPoziom(): Priorytet = when (this) {
    PriorytetAlertu.PILNY, PriorytetAlertu.WYSOKI -> Priorytet.WYSOKI
    PriorytetAlertu.NORMALNY -> Priorytet.SREDNI
    else -> Priorytet.NISKI
}

@Composable
fun KartaAlertu(alert: Alert, modifier: Modifier = Modifier) {
    ElevatedCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    alert.tytul, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Plakietka(alert.priorytet.opis, alert.priorytet.naPoziom())
            }
            if (alert.tresc.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(alert.tresc, style = MaterialTheme.typography.bodyMedium, maxLines = 4, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(4.dp))
            Text(alert.czas, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun KartaTrzesienia(t: TrzesienieZiemi, modifier: Modifier = Modifier) {
    val wartosc = t.magnituda.removePrefix("M ").toDoubleOrNull() ?: 0.0
    val poziom = when {
        wartosc >= 6.0 -> Priorytet.WYSOKI
        wartosc >= 5.0 -> Priorytet.SREDNI
        else -> Priorytet.NISKI
    }
    ElevatedCard(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Plakietka(t.magnituda, poziom)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(t.miejsce, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val glebokosc = t.glebokoscKm?.let { "głęb. ${it.toInt()} km" } ?: "głęb. ?"
                Text(
                    "${t.czas} · $glebokosc · alarm: ${t.poziomAlarmu}" + if (t.ostrzezenieTsunami) " · TSUNAMI" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Karta narzędzia deweloperskiego do wywoływania scenariuszy błędów (zadanie 5.8). */
@Composable
fun KartaSymulacjiBledow(
    tryb: TrybSymulacji,
    onZmienTryb: (TrybSymulacji) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("Tryb deweloperski: symuluj błąd sieci", style = MaterialTheme.typography.titleSmall)
            Text(
                "Dotyczy alertów i trzęsień ziemi; zmiana od razu odświeża obie listy.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TrybSymulacji.entries.forEach { opcja ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(selected = tryb == opcja, onClick = { onZmienTryb(opcja) }, role = Role.RadioButton)
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = tryb == opcja, onClick = null)
                    Spacer(Modifier.width(8.dp))
                    Text(opcja.opis)
                }
            }
        }
    }
}
