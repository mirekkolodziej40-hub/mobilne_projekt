package pl.uczelnia.projekt.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pl.uczelnia.projekt.data.Priorytet
import pl.uczelnia.projekt.model.Alert
import pl.uczelnia.projekt.model.KategoriaAlertu
import pl.uczelnia.projekt.model.kategoria
import pl.uczelnia.projekt.model.kodyBudynkow
import pl.uczelnia.projekt.model.nazwaMiejsca
import pl.uczelnia.projekt.model.STRAZ_AKADEMICKA
import pl.uczelnia.projekt.model.formatujNumer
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
            Text(tytul, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).semantics { heading() })
            val trwa = stan is StanEkranu.Ladowanie || (stan is StanEkranu.Dane && stan.odswiezanie)
            if (trwa) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            } else {
                IconButton(onClick = onOdswiez) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Odśwież: $tytul")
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

/** Plakietka w kolorach priorytetów z motywu aplikacji; poziom zawsze także jako tekst (nie tylko kolor). */
@Composable
internal fun Plakietka(tekst: String, poziom: Priorytet, ikona: ImageVector? = null) {
    val k = priorytetKolory(poziom)
    Surface(shape = MaterialTheme.shapes.small, color = k.tlo, contentColor = k.tekst) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (ikona != null) {
                Icon(ikona, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(tekst, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
    }
}

internal fun PriorytetAlertu.naPoziom(): Priorytet = when (this) {
    PriorytetAlertu.PILNY, PriorytetAlertu.WYSOKI -> Priorytet.WYSOKI
    PriorytetAlertu.NORMALNY -> Priorytet.SREDNI
    else -> Priorytet.NISKI
}

/** Ikona kategorii – zawsze razem z nazwą kategorii (informacja nie opiera się na samej ikonie). */
fun KategoriaAlertu.ikona(): ImageVector = when (this) {
    KategoriaAlertu.EWAKUACJA -> Icons.AutoMirrored.Filled.ExitToApp
    KategoriaAlertu.POZAR, KategoriaAlertu.ZAGROZENIE_CHEMICZNE -> Icons.Filled.Warning
    KategoriaAlertu.AWARIA -> Icons.Filled.Build
    KategoriaAlertu.ZAMKNIECIE_BUDYNKU -> Icons.Filled.Lock
    KategoriaAlertu.INNE -> Icons.Filled.Info
}

/**
 * Karta alertu (Etap 7). Kolejność dopasowana do czytania w stresie:
 * kategoria i poziom → tytuł → „Co robić” → miejsce → treść → czas i źródło → telefon do Straży.
 * Bez ucinania tekstu; dla czytnika ekranu cała karta jest jednym elementem z pełnym opisem.
 */
@Composable
fun KartaAlertu(
    alert: Alert,
    modifier: Modifier = Modifier,
    onZadzwonDoStrazy: (() -> Unit)? = null
) {
    val kategoria = alert.kategoria()
    val miejsca = alert.kodyBudynkow().joinToString(", ") { nazwaMiejsca(it) }
    val pilny = alert.priorytet == PriorytetAlertu.PILNY
    // Miejsce jest już w osobnym wierszu – linia „Miejsce: …” z treści zgłoszenia byłaby powtórzeniem
    val tresc = alert.tresc.lines().filterNot { it.startsWith("Miejsce: ") }.joinToString("\n").trim()
    val opisDlaCzytnika = buildString {
        append(if (pilny) "Pilny alert. " else "Alert, priorytet ${alert.priorytet.opis}. ")
        append(kategoria.nazwa).append(". ").append(alert.tytul).append(". ")
        append("Co robić: ").append(kategoria.akcja).append(" ")
        append("Miejsce: ").append(miejsca).append(". ")
        if (tresc.isNotBlank()) append(tresc.replace('\n', ' ')).append(". ")
        append("Wysłano ").append(alert.czas).append(". Źródło: zgłoszenie użytkownika, niezweryfikowane.")
    }
    ElevatedCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .semantics(mergeDescendants = true) { contentDescription = opisDlaCzytnika }
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(kategoria.ikona(), contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    kategoria.nazwa.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Plakietka(
                    if (pilny) "PILNY" else alert.priorytet.opis,
                    alert.priorytet.naPoziom(),
                    ikona = if (pilny) Icons.Filled.Warning else null
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(alert.tytul, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(
                "Co robić: ${kategoria.akcja}",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Place, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(miejsca, style = MaterialTheme.typography.bodyMedium)
            }
            if (tresc.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(tresc, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "${alert.czas} · zgłoszenie użytkownika (niezweryfikowane)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (pilny && onZadzwonDoStrazy != null) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onZadzwonDoStrazy, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Zadzwoń do Straży Akademickiej (${formatujNumer(STRAZ_AKADEMICKA.numer)})")
                }
            }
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
        Row(
            modifier = Modifier.padding(12.dp).semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically
        ) {
            Plakietka(t.magnituda, poziom)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(t.miejsce, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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
                "Dotyczy alertów, wysyłki zgłoszeń i trzęsień ziemi; zmiana od razu odświeża obie listy. Widoczne tylko w wersji debug.",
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
