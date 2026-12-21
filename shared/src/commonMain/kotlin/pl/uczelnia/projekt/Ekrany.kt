package pl.uczelnia.projekt

import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pl.uczelnia.projekt.model.Alert
import pl.uczelnia.projekt.model.BUDYNKI
import pl.uczelnia.projekt.model.BladZgloszenia
import pl.uczelnia.projekt.model.Budynek
import pl.uczelnia.projekt.model.KOD_KAMPUS
import pl.uczelnia.projekt.model.KategoriaAlertu
import pl.uczelnia.projekt.model.KontaktAlarmowy
import pl.uczelnia.projekt.model.MAKS_DLUGOSC_OPISU
import pl.uczelnia.projekt.model.NUMER_ALARMOWY
import pl.uczelnia.projekt.model.PriorytetAlertu
import pl.uczelnia.projekt.model.RodzajBudynku
import pl.uczelnia.projekt.model.STRAZ_AKADEMICKA
import pl.uczelnia.projekt.model.TrzesienieZiemi
import pl.uczelnia.projekt.model.dotyczy
import pl.uczelnia.projekt.model.formatujDate
import pl.uczelnia.projekt.model.formatujNumer
import pl.uczelnia.projekt.model.kodyBudynkow
import pl.uczelnia.projekt.model.nazwaMiejsca
import pl.uczelnia.projekt.network.TrybSymulacji
import pl.uczelnia.projekt.ui.KartaAlertu
import pl.uczelnia.projekt.ui.KartaTrzesienia
import pl.uczelnia.projekt.ui.SekcjaDanychZSieci
import pl.uczelnia.projekt.ui.KartaSymulacjiBledow
import pl.uczelnia.projekt.ui.StanBledu
import pl.uczelnia.projekt.ui.StanLadowania
import pl.uczelnia.projekt.ui.GwiazdkaKontur
import pl.uczelnia.projekt.ui.ikona
import pl.uczelnia.projekt.viewmodel.KomunikatWysylki
import pl.uczelnia.projekt.viewmodel.StanEkranu

/** Stan listy alertów potrzebny ekranom Alerty i Budynki. */
data class WidokAlertow(
    val stan: StanEkranu<Alert>,
    val mojeBudynki: Set<String> = emptySet(),
    val ostatniaSynchronizacja: Long? = null,
    val zPamieci: Boolean = false
) {
    val alerty: List<Alert> get() = (stan as? StanEkranu.Dane)?.elementy ?: emptyList()
}

/** Nagłówek sekcji – oznaczony dla czytnika ekranu (nawigacja po nagłówkach w TalkBack/VoiceOver). */
@Composable
fun NaglowekSekcji(tekst: String, modifier: Modifier = Modifier) {
    Text(
        tekst,
        style = MaterialTheme.typography.titleLarge,
        modifier = modifier.fillMaxWidth().semantics { heading() }
    )
}

/**
 * Wiersz z etykietą i przełącznikiem: cały wiersz jest jednym elementem `toggleable` z rolą Switch,
 * więc czytnik ekranu odczytuje nazwę razem ze stanem, a dotknięcie etykiety też przełącza.
 */
@Composable
fun WierszPrzelacznika(etykieta: String, wlaczony: Boolean, onZmiana: (Boolean) -> Unit, aktywny: Boolean = true) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = wlaczony, enabled = aktywny, role = Role.Switch, onValueChange = onZmiana),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(etykieta, modifier = Modifier.weight(1f))
        Switch(checked = wlaczony, onCheckedChange = null, enabled = aktywny)
    }
}

/** „1 alert”, „2 alerty”, „5 alertów”. */
fun liczbaAlertow(n: Int): String {
    val forma = when {
        n == 1 -> "alert"
        n % 10 in 2..4 && n % 100 !in 12..14 -> "alerty"
        else -> "alertów"
    }
    return "$n $forma"
}

// ---------------------------------------------------------------------------------------------
// 1. Alerty
// ---------------------------------------------------------------------------------------------

/** Zakładka Alerty (start): pasek stanu, statystyki i lista – najpierw alerty dotyczące użytkownika. */
@Composable
fun EkranAlerty(
    widok: WidokAlertow,
    onOdswiez: () -> Unit,
    onZadzwon: (String) -> Unit,
    onWybierzBudynki: () -> Unit
) {
    ObserwatorCyklu("Ekran_Alerty")
    val moje = widok.mojeBudynki
    // Pilne na górze każdej sekcji, dalej od najnowszych (sortowanie stabilne zachowuje kolejność czasu)
    val posortowane = widok.alerty.sortedBy { if (it.priorytet == PriorytetAlertu.PILNY) 0 else 1 }
    val dotyczace = posortowane.filter { it.dotyczy(moje) }
    val pozostale = posortowane.filterNot { it.dotyczy(moje) }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PasekStanu(widok, dotyczace, onOdswiez)

        when (val stan = widok.stan) {
            is StanEkranu.Ladowanie -> StanLadowania()
            is StanEkranu.Blad -> {
                StanBledu(stan.komunikat, onPonow = onOdswiez)
                PrzyciskiAlarmowe(onZadzwon)
            }
            is StanEkranu.Pusto, is StanEkranu.Dane -> {
                // Statystyki liczone z danych (wymóg z Etapu 1)
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KartaStatystyki(if (widok.zPamieci) "Zapisane" else "Ostatnie 12 h", widok.alerty.size, Modifier.weight(1f).fillMaxHeight())
                    KartaStatystyki(
                        if (moje.isEmpty()) "Moje budynki" else "Dotyczą Ciebie",
                        if (moje.isEmpty()) 0 else dotyczace.size,
                        Modifier.weight(1f).fillMaxHeight()
                    )
                    KartaStatystyki("Pilne", widok.alerty.count { it.priorytet == PriorytetAlertu.PILNY }, Modifier.weight(1f).fillMaxHeight())
                }
                if (moje.isEmpty()) {
                    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onWybierzBudynki)) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Star, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Wybierz swoje budynki w zakładce Budynki – alerty z nich zobaczysz na górze listy.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
                if (dotyczace.isNotEmpty()) {
                    NaglowekSekcji(if (moje.isEmpty()) "Alerty na kampusie" else "Dotyczą Ciebie")
                    dotyczace.forEach { KartaAlertu(it, onZadzwonDoStrazy = { onZadzwon(STRAZ_AKADEMICKA.numer) }) }
                }
                if (pozostale.isNotEmpty()) {
                    NaglowekSekcji("Pozostałe budynki")
                    pozostale.forEach { KartaAlertu(it, onZadzwonDoStrazy = { onZadzwon(STRAZ_AKADEMICKA.numer) }) }
                }
            }
        }
    }
}

/**
 * Pasek stanu na górze zakładki Alerty. Brak danych nigdy nie wygląda jak „wszystko w porządku”:
 * zawsze widać, kiedy ostatnio udało się sprawdzić alerty i czy lista pochodzi z pamięci.
 */
@Composable
private fun PasekStanu(widok: WidokAlertow, dotyczace: List<Alert>, onOdswiez: () -> Unit) {
    val sprawdzono = widok.ostatniaSynchronizacja?.let { formatujDate(it) }
    val pilneMoje = dotyczace.count { it.priorytet == PriorytetAlertu.PILNY }
    val (tekst, kolory, ikona) = when {
        widok.stan is StanEkranu.Ladowanie ->
            Triple("Sprawdzam alerty…", CardDefaults.cardColors(), Icons.Filled.Info)
        widok.stan is StanEkranu.Blad ->
            Triple(
                "Nie udało się sprawdzić alertów" + (sprawdzono?.let { ". Ostatnio sprawdzono: $it" } ?: "") +
                    ". W razie zagrożenia zadzwoń do Straży Akademickiej lub pod 112.",
                CardDefaults.cardColors(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer),
                Icons.Filled.Warning
            )
        widok.zPamieci ->
            Triple(
                "Brak połączenia. Pokazuję zapisane alerty" + (sprawdzono?.let { " z $it" } ?: "") + " – mogą być nieaktualne.",
                CardDefaults.cardColors(MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer),
                Icons.Filled.Warning
            )
        pilneMoje > 0 ->
            Triple(
                (if (widok.mojeBudynki.isEmpty()) "Uwaga: pilne alerty na kampusie – $pilneMoje."
                else "Uwaga: pilne alerty dotyczące Ciebie – $pilneMoje.") + (sprawdzono?.let { " Sprawdzono: $it." } ?: ""),
                CardDefaults.cardColors(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer),
                Icons.Filled.Warning
            )
        else ->
            Triple(
                (if (widok.alerty.isEmpty()) "Brak alertów z ostatnich 12 godzin."
                else if (widok.mojeBudynki.isEmpty()) "Brak pilnych alertów na kampusie."
                else "Brak pilnych alertów dotyczących Ciebie.") +
                    (sprawdzono?.let { " Sprawdzono: $it." } ?: ""),
                CardDefaults.cardColors(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer),
                Icons.Filled.CheckCircle
            )
    }
    Card(
        colors = kolory,
        // Zmiana stanu odczytywana przez czytnik ekranu bez przenoszenia fokusu
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
    ) {
        Row(Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(ikona, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(tekst, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            val trwa = widok.stan is StanEkranu.Ladowanie || (widok.stan as? StanEkranu.Dane)?.odswiezanie == true
            if (trwa) {
                CircularProgressIndicator(modifier = Modifier.padding(12.dp).size(24.dp), strokeWidth = 2.dp)
            } else {
                IconButton(onClick = onOdswiez) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Odśwież alerty")
                }
            }
        }
    }
}

@Composable
private fun KartaStatystyki(nazwa: String, liczba: Int, modifier: Modifier = Modifier) {
    ElevatedCard(modifier = modifier.semantics(mergeDescendants = true) {}) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            Text("$liczba", style = MaterialTheme.typography.headlineMedium)
            Text(nazwa, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// 2. Budynki
// ---------------------------------------------------------------------------------------------

const val FILTR_WSZYSTKIE = "Wszystkie"
const val FILTR_MOJE = "Moje"

/** Filtrowanie listy budynków – osobna funkcja, żeby dało się ją przetestować. */
fun filtrujBudynki(zapytanie: String, filtr: String, mojeBudynki: Set<String>): List<Budynek> {
    val q = zapytanie.trim().lowercase()
    return BUDYNKI.filter { b ->
        val pasujeFiltr = when (filtr) {
            FILTR_WSZYSTKIE -> true
            FILTR_MOJE -> b.kod in mojeBudynki
            else -> b.rodzaj.opis == filtr
        }
        val pasujeTekst = q.isEmpty() || q in b.nazwa.lowercase() || q in b.adres.lowercase() || q in b.kod.lowercase()
        pasujeFiltr && pasujeTekst
    }
}

/** Zakładka Budynki: wyszukiwarka, filtry (FilterChip), „moje budynki” (gwiazdka) i alerty budynku. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EkranBudynki(
    zapytanie: String,
    onZapytanie: (String) -> Unit,
    filtr: String,
    onFiltr: (String) -> Unit,
    mojeBudynki: Set<String>,
    onPrzelaczBudynek: (String) -> Unit,
    alerty: List<Alert>,
    onZadzwon: (String) -> Unit
) {
    ObserwatorCyklu("Ekran_Budynki")
    val focusManager = LocalFocusManager.current
    val lista = filtrujBudynki(zapytanie, filtr, mojeBudynki)
    val alertyKampusu = alerty.count { KOD_KAMPUS in it.kodyBudynkow() }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = zapytanie,
            onValueChange = onZapytanie,
            label = { Text("Szukaj budynku lub adresu") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            modifier = Modifier.fillMaxWidth()
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (listOf(FILTR_WSZYSTKIE) + RodzajBudynku.entries.map { it.opis } + FILTR_MOJE).forEach { f ->
                FilterChip(selected = filtr == f, onClick = { onFiltr(f) }, label = { Text(f) })
            }
        }
        if (alertyKampusu > 0) {
            Text(
                "Alerty dla całego kampusu: $alertyKampusu (w zakładce Alerty).",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
        if (lista.isEmpty()) {
            Text(
                if (filtr == FILTR_MOJE && mojeBudynki.isEmpty()) "Nie masz jeszcze swoich budynków. Oznacz je gwiazdką na liście."
                else "Brak budynków pasujących do wyszukiwania.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        lista.forEach { b ->
            KartaBudynku(
                budynek = b,
                moj = b.kod in mojeBudynki,
                onPrzelacz = { onPrzelaczBudynek(b.kod) },
                alerty = alerty.filter { b.kod in it.kodyBudynkow() },
                onZadzwon = onZadzwon
            )
        }
    }
}

@Composable
private fun KartaBudynku(
    budynek: Budynek,
    moj: Boolean,
    onPrzelacz: () -> Unit,
    alerty: List<Alert>,
    onZadzwon: (String) -> Unit
) {
    var rozwiniety by rememberSaveable(budynek.kod) { mutableStateOf(false) }
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (alerty.isEmpty()) Modifier
                        else Modifier
                            .clickable(onClickLabel = if (rozwiniety) "Zwiń alerty" else "Pokaż alerty") { rozwiniety = !rozwiniety }
                            .semantics { stateDescription = if (rozwiniety) "rozwinięte" else "zwinięte" }
                    )
                    .padding(start = 16.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(budynek.nazwa, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(budynek.adres, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (alerty.isNotEmpty()) {
                        Text(
                            liczbaAlertow(alerty.size) + if (rozwiniety) " · zwiń" else " · pokaż",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                if (alerty.isNotEmpty()) {
                    Icon(
                        if (rozwiniety) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                        contentDescription = null
                    )
                }
                // Stan pokazany kształtem (pełna / pusta gwiazdka), nie tylko kolorem; stan czyta TalkBack
                IconToggleButton(checked = moj, onCheckedChange = { onPrzelacz() }) {
                    Icon(
                        if (moj) Icons.Filled.Star else GwiazdkaKontur,
                        contentDescription = "Mój budynek: ${budynek.nazwa}",
                        tint = if (moj) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (rozwiniety) {
                Column(Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    alerty.forEach { KartaAlertu(it, onZadzwonDoStrazy = { onZadzwon(STRAZ_AKADEMICKA.numer) }) }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// 3. Zgłoś
// ---------------------------------------------------------------------------------------------

/** Zakładka Zgłoś: anonimowe zgłoszenie incydentu (bez danych osobowych) z walidacją. */
@Composable
fun EkranZglos(
    kategoria: KategoriaAlertu?,
    onKategoria: (KategoriaAlertu) -> Unit,
    kodBudynku: String?,
    onBudynek: (String) -> Unit,
    liczbaOsob: String,
    onLiczbaOsob: (String) -> Unit,
    pilne: Boolean,
    onPilne: (Boolean) -> Unit,
    opis: String,
    onOpis: (String) -> Unit,
    bledy: List<BladZgloszenia>,
    onWyslij: () -> Unit,
    wysylanie: Boolean,
    komunikat: KomunikatWysylki?,
    onZadzwon: (String) -> Unit,
    liczbaZapisanych: Int,
    onMojeZgloszenia: () -> Unit
) {
    ObserwatorCyklu("Ekran_Zglos")
    val focusManager = LocalFocusManager.current
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            colors = CardDefaults.cardColors(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(12.dp)) {
                Text("Zagrożenie życia? Najpierw zadzwoń.", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onZadzwon(NUMER_ALARMOWY.numer) }, modifier = Modifier.weight(1f)) { Text("112") }
                    OutlinedButton(onClick = { onZadzwon(STRAZ_AKADEMICKA.numer) }, modifier = Modifier.weight(1f)) { Text("Straż PL") }
                }
            }
        }

        // Lista zapisana na telefonie (Room): przeglądanie, edycja, usuwanie
        OutlinedButton(onClick = onMojeZgloszenia, modifier = Modifier.fillMaxWidth()) {
            Text("Moje zgłoszenia ($liczbaZapisanych)")
        }

        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NaglowekSekcji("Zgłoś incydent")

                ListaWyboru(
                    etykieta = "Rodzaj zagrożenia *",
                    wybrane = kategoria?.nazwa,
                    opcje = KategoriaAlertu.entries.map { it.nazwa to it },
                    onWybierz = onKategoria,
                    blad = BladZgloszenia.BRAK_KATEGORII.takeIf { it in bledy }?.komunikat,
                    aktywne = !wysylanie
                )
                ListaWyboru(
                    etykieta = "Miejsce *",
                    wybrane = kodBudynku?.let { nazwaMiejsca(it) },
                    opcje = BUDYNKI.map { it.nazwa to it.kod } + ("Cały kampus / nie wiem" to KOD_KAMPUS),
                    onWybierz = onBudynek,
                    blad = BladZgloszenia.BRAK_BUDYNKU.takeIf { it in bledy }?.komunikat,
                    aktywne = !wysylanie
                )

                val bladOsob = BladZgloszenia.ZLA_LICZBA_OSOB in bledy
                OutlinedTextField(
                    value = liczbaOsob,
                    onValueChange = { onLiczbaOsob(it.filter(Char::isDigit).take(3)) },
                    enabled = !wysylanie,
                    label = { Text("Liczba osób w grupie *") },
                    singleLine = true,
                    isError = bladOsob,
                    supportingText = if (bladOsob) {
                        { Text(BladZgloszenia.ZLA_LICZBA_OSOB.komunikat) }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = opis,
                    onValueChange = { onOpis(it.take(MAKS_DLUGOSC_OPISU)) },
                    enabled = !wysylanie,
                    label = { Text("Krótki opis (opcjonalnie)") },
                    supportingText = { Text("${opis.length}/$MAKS_DLUGOSC_OPISU · nie wpisuj danych osobowych") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    modifier = Modifier.fillMaxWidth()
                )
                WierszPrzelacznika("Pilne wezwanie pomocy", pilne, onPilne, aktywny = !wysylanie)
                Text(
                    "Nie dołączamy imienia ani e-maila z Profilu. Zgłoszenie trafia do publicznego tematu " +
                        "w usłudze ntfy.sh i jest widoczne dla wszystkich jako alert dla wybranego miejsca.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = { focusManager.clearFocus(); onWyslij() },
                    enabled = !wysylanie,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (wysylanie) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Wysyłanie…")
                    } else {
                        Text("Wyślij zgłoszenie")
                    }
                }
                when (komunikat) {
                    is KomunikatWysylki.Blad -> Text(
                        komunikat.tekst, color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive }
                    )
                    is KomunikatWysylki.Sukces -> Text(
                        komunikat.tekst, color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                    null -> Unit
                }
            }
        }
    }
}

/** Lista rozwijana (przycisk + DropdownMenu) z komunikatem błędu pod spodem. */
@Composable
private fun <T> ListaWyboru(
    etykieta: String,
    wybrane: String?,
    opcje: List<Pair<String, T>>,
    onWybierz: (T) -> Unit,
    blad: String?,
    aktywne: Boolean = true
) {
    var rozwiniete by remember { mutableStateOf(false) }
    Column {
        // Etykieta widoczna nad przyciskiem; czytnik ekranu dostaje ją razem z wartością i błędem
        Text(etykieta, style = MaterialTheme.typography.labelLarge, modifier = Modifier.clearAndSetSemantics {})
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { rozwiniete = true },
                enabled = aktywne,
                modifier = Modifier.fillMaxWidth().semantics {
                    contentDescription = "${etykieta.removeSuffix(" *")}: ${wybrane ?: "nie wybrano"}"
                    if (blad != null) error(blad)
                }
            ) {
                Text(wybrane ?: "Wybierz…", modifier = Modifier.weight(1f))
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null)
            }
            DropdownMenu(expanded = rozwiniete, onDismissRequest = { rozwiniete = false }) {
                opcje.forEach { (tekst, wartosc) ->
                    DropdownMenuItem(text = { Text(tekst) }, onClick = { onWybierz(wartosc); rozwiniete = false })
                }
            }
        }
        if (blad != null) {
            Text(blad, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// 4. Pomoc
// ---------------------------------------------------------------------------------------------

/**
 * Zakładka Pomoc: telefony alarmowe jednym dotknięciem i instrukcje (działają bez internetu),
 * a na dole – informacyjnie – ostatnie silne trzęsienia ziemi z USGS (drugie API z Etapu 4).
 */
@Composable
fun EkranPomoc(
    onZadzwon: (String) -> Unit,
    trzesienia: StanEkranu<TrzesienieZiemi>,
    onOdswiezTrzesienia: () -> Unit
) {
    ObserwatorCyklu("Ekran_Pomoc")
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        NaglowekSekcji("Telefony alarmowe")
        PrzyciskiAlarmowe(onZadzwon, zOpisem = true)
        NaglowekSekcji("Co robić")
        KategoriaAlertu.entries.forEach { KartaInstrukcji(it) }
        Spacer(Modifier.height(4.dp))
        SekcjaDanychZSieci(
            tytul = "Trzęsienia ziemi na świecie (USGS)",
            stan = trzesienia,
            tekstPusto = "Brak trzęsień ziemi o magnitudzie 4,5 lub większej w ostatnim czasie.",
            onOdswiez = onOdswiezTrzesienia
        ) { KartaTrzesienia(it) }
        Text(
            "Ostatnie zdarzenia o magnitudzie co najmniej 4,5 według U.S. Geological Survey. " +
                "Informacyjnie – nie są alertami dla kampusu.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Dwa duże przyciski: 112 i Straż Akademicka (cel dotyku ≥ 48 dp, numer także w tekście). */
@Composable
fun PrzyciskiAlarmowe(onZadzwon: (String) -> Unit, zOpisem: Boolean = false) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PrzyciskTelefonu(NUMER_ALARMOWY, onZadzwon, glowny = true, zOpisem = zOpisem)
        PrzyciskTelefonu(STRAZ_AKADEMICKA, onZadzwon, glowny = false, zOpisem = zOpisem)
    }
}

@Composable
private fun PrzyciskTelefonu(kontakt: KontaktAlarmowy, onZadzwon: (String) -> Unit, glowny: Boolean, zOpisem: Boolean) {
    Column(Modifier.fillMaxWidth()) {
        val tresc: @Composable RowScope.() -> Unit = {
            Icon(Icons.Filled.Call, contentDescription = null)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(kontakt.nazwa, fontWeight = FontWeight.Bold)
                Text(formatujNumer(kontakt.numer), style = MaterialTheme.typography.titleMedium)
            }
        }
        val mod = Modifier.fillMaxWidth().heightIn(min = 64.dp)
        if (glowny) {
            Button(
                onClick = { onZadzwon(kontakt.numer) }, modifier = mod,
                colors = ButtonDefaults.buttonColors(MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.onError),
                content = tresc
            )
        } else {
            FilledTonalButton(onClick = { onZadzwon(kontakt.numer) }, modifier = mod, content = tresc)
        }
        if (zOpisem) {
            Text(kontakt.opis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp))
        }
    }
}

@Composable
private fun KartaInstrukcji(kategoria: KategoriaAlertu) {
    var rozwinieta by rememberSaveable(kategoria.name) { mutableStateOf(false) }
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(
                Modifier.fillMaxWidth().clickable { rozwinieta = !rozwinieta }.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(kategoria.ikona(), contentDescription = null)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(kategoria.nazwa, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(kategoria.akcja, style = MaterialTheme.typography.bodySmall)
                }
                Icon(
                    if (rozwinieta) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = if (rozwinieta) "Zwiń instrukcję: ${kategoria.nazwa}" else "Pokaż instrukcję: ${kategoria.nazwa}"
                )
            }
            if (rozwinieta) {
                Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    kategoria.instrukcja.forEachIndexed { i, krok ->
                        Row {
                            Text("${i + 1}.", fontWeight = FontWeight.Bold, modifier = Modifier.width(24.dp))
                            Text(krok, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// 5. Profil
// ---------------------------------------------------------------------------------------------

/** Zakładka Profil: dane użytkownika (tylko lokalnie), powiadomienia, wygląd, prywatność. */
@Composable
fun EkranProfil(
    edycja: EdycjaProfilu,
    powiadomienia: Boolean,
    onPowiadomienia: (Boolean) -> Unit,
    odmowaPowiadomien: Boolean,
    onOtworzUstawieniaPowiadomien: () -> Unit,
    mojeBudynki: Set<String>,
    trybCiemny: Boolean,
    onTrybCiemny: (Boolean) -> Unit,
    onUsunDane: () -> Unit,
    trybSymulacji: TrybSymulacji,
    onZmienTrybSymulacji: (TrybSymulacji) -> Unit
) {
    ObserwatorCyklu("Ekran_Profil")
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KartaDanychProfilu(edycja)

        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                NaglowekSekcji("Powiadomienia")
                Spacer(Modifier.height(8.dp))
                WierszPrzelacznika("Powiadomienia alarmowe", powiadomienia, onPowiadomienia)
                Text(
                    if (mojeBudynki.isEmpty()) "Pilne alerty z całego kampusu (po odświeżeniu listy) i potwierdzenia wysłania zgłoszeń."
                    else "Pilne alerty z Twoich budynków (${mojeBudynki.size}) i dla całego kampusu oraz potwierdzenia zgłoszeń.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                // Etap 6 (zadanie 7.8): odmowa nie blokuje aplikacji – informujemy, jak zmienić decyzję
                if (odmowaPowiadomien) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Brak zgody systemu – powiadomienia nie będą wyświetlane. " +
                            "Włącz je dla tej aplikacji w ustawieniach urządzenia (przycisk poniżej).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    TextButton(onClick = onOtworzUstawieniaPowiadomien) { Text("Otwórz ustawienia powiadomień") }
                }
            }
        }

        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                NaglowekSekcji("Wygląd")
                WierszPrzelacznika("Tryb ciemny", trybCiemny, onTrybCiemny)
            }
        }

        KartaPrywatnosci(onUsunDane)

        // Narzędzie do testu scenariuszy błędów (zadanie 5.8) – tylko w wersji debug
        if (TrybDeweloperski.wlaczony) {
            KartaSymulacjiBledow(tryb = trybSymulacji, onZmienTryb = onZmienTrybSymulacji)
        }
    }
}

/** Kopia robocza pól Profilu – trzymana w App (rememberSaveable), żeby przeżyła obrót i zmianę zakładki. */
data class EdycjaProfilu(
    val imie: String,
    val email: String,
    val bladEmail: Boolean,
    val zapisano: Boolean,
    val onImie: (String) -> Unit,
    val onEmail: (String) -> Unit,
    val onZapisz: () -> Unit
)

@Composable
private fun KartaDanychProfilu(e: EdycjaProfilu) {
    val focusManager = LocalFocusManager.current
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            NaglowekSekcji("Twoje dane")
            OutlinedTextField(
                value = e.imie,
                onValueChange = e.onImie,
                label = { Text("Imię i nazwisko (opcjonalnie)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = e.email,
                onValueChange = e.onEmail,
                label = { Text("E-mail (opcjonalnie)") },
                singleLine = true,
                isError = e.bladEmail,
                supportingText = if (e.bladEmail) {
                    { Text("Niepoprawny adres e-mail.") }
                } else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                "Dane są zapisane tylko w aplikacji na tym urządzeniu. Nie są dołączane do zgłoszeń ani wysyłane do serwera.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = { focusManager.clearFocus(); e.onZapisz() },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Zapisz dane") }
            if (e.zapisano) {
                Text("Zapisano.", color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
        }
    }
}

@Composable
private fun KartaPrywatnosci(onUsunDane: () -> Unit) {
    var potwierdz by remember { mutableStateOf(false) }
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            NaglowekSekcji("Prywatność i źródło alertów")
            Text(
                "Alerty pochodzą ze zgłoszeń użytkowników aplikacji (usługa ntfy.sh) i nie są jeszcze " +
                    "weryfikowane przez uczelnię. W razie wątpliwości zadzwoń do Straży Akademickiej.",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                "Aplikacja nie korzysta z lokalizacji. Po każdym udanym odświeżeniu w pamięci zostają tylko alerty z ostatnich 12 godzin.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(onClick = { potwierdz = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Usuń moje dane", color = MaterialTheme.colorScheme.error)
            }
        }
    }
    if (potwierdz) {
        AlertDialog(
            onDismissRequest = { potwierdz = false },
            title = { Text("Usunąć dane?") },
            text = { Text("Usuniemy imię i e-mail, listę Twoich budynków, „Moje zgłoszenia” oraz zapisane na urządzeniu alerty. Tej operacji nie można cofnąć. Alerty pojawią się znowu po odświeżeniu listy.") },
            confirmButton = {
                TextButton(onClick = { potwierdz = false; onUsunDane() }) {
                    Text("Usuń", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { potwierdz = false }) { Text("Anuluj") } }
        )
    }
}
