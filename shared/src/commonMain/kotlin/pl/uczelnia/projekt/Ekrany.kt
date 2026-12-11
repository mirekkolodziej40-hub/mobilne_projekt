package pl.uczelnia.projekt

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pl.uczelnia.projekt.model.Alert
import pl.uczelnia.projekt.model.TrzesienieZiemi
import pl.uczelnia.projekt.network.TRYB_DEWELOPERSKI
import pl.uczelnia.projekt.network.TrybSymulacji
import pl.uczelnia.projekt.ui.KartaAlertu
import pl.uczelnia.projekt.ui.KartaSymulacjiBledow
import pl.uczelnia.projekt.ui.KartaTrzesienia
import pl.uczelnia.projekt.ui.SekcjaDanychZSieci
import pl.uczelnia.projekt.viewmodel.KomunikatWysylki
import pl.uczelnia.projekt.viewmodel.StanEkranu

/** Ekran Start – wyświetla powitanie oraz przykładowe i nadesłane alerty ewakuacyjne. */
@Composable
fun EkranStartowy(
    stanAlertow: StanEkranu<Alert>,
    onOdswiezAlerty: () -> Unit
) {
    ObserwatorCyklu("Ekran_Start")

    val przykladoweAlerty = remember {
        listOf(
            Alert("a1", "Zagrożenie pożarowe", "Zgłaszający: Jan Kowalski\nLiczba osób w grupie: 4\nPILNE wezwanie pomocy", "30.11.2026 12:05", pl.uczelnia.projekt.model.PriorytetAlertu.PILNY),
            Alert("a2", "Awaria zasilania", "Zgłaszający: Anna Nowak\nLiczba osób w grupie: 1\nZgłoszenie zwykłe (niepilne)", "30.11.2026 10:40", pl.uczelnia.projekt.model.PriorytetAlertu.NORMALNY)
        )
    }

    val elementy = when (stanAlertow) {
        is StanEkranu.Dane -> if (stanAlertow.elementy.isNotEmpty()) stanAlertow.elementy else przykladoweAlerty
        else -> przykladoweAlerty
    }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SekcjaDanychZSieci(
            tytul = "Ostatnie alerty ewakuacyjne",
            stan = StanEkranu.Dane(elementy),
            tekstPusto = "Brak alertów ewakuacyjnych.",
            onOdswiez = onOdswiezAlerty
        ) { KartaAlertu(it) }
    }
}

@Composable
fun EkranSzukaj(
    searchQuery: String,
    onSearchQueryChanged: (String) -> Unit,
    filterCategory: String,
    onFilterChanged: (String) -> Unit
) {
    ObserwatorCyklu("Ekran_Szukaj")
    val focusManager = LocalFocusManager.current
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChanged,
            label = { Text("Szukaj budynku / punktu zbiórki...") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            modifier = Modifier.fillMaxWidth()
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = filterCategory == "Wszystkie", onClick = { onFilterChanged("Wszystkie") }, label = { Text("Wszystkie") })
            FilterChip(selected = filterCategory == "Budynki", onClick = { onFilterChanged("Budynki") }, label = { Text("Budynki") })
            FilterChip(selected = filterCategory == "Schronienia", onClick = { onFilterChanged("Schronienia") }, label = { Text("Schronienia") })
        }
        Text("Wyniki dla: \"$searchQuery\" [Kategoria: $filterCategory]")
    }
}

@Composable
fun EkranPowiadomienia(
    settingNotifications: Boolean,
    onSettingNotificationsChanged: (Boolean) -> Unit,
    settingDarkMode: Boolean,
    onSettingDarkModeChanged: (Boolean) -> Unit,
    settingOfflineMode: Boolean,
    onSettingOfflineModeChanged: (Boolean) -> Unit,
    stanAlertow: StanEkranu<Alert>,
    onOdswiezAlerty: () -> Unit,
    trybSymulacji: TrybSymulacji,
    onZmienTrybSymulacji: (TrybSymulacji) -> Unit,
    odmowaPowiadomien: Boolean = false,
    onOtworzUstawieniaPowiadomien: () -> Unit = {}
) {
    ObserwatorCyklu("Ekran_Powiadomienia")
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Powiadomienia i Ustawienia", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Powiadomienia alarmowe")
                    Switch(checked = settingNotifications, onCheckedChange = onSettingNotificationsChanged)
                }
                // Etap 6: cel powiadomień widoczny przy przełączniku (zadanie 7.7)
                Text(
                    "Nowe pilne alerty ewakuacyjne (po odświeżeniu listy) i potwierdzenia wysłania zgłoszeń.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                // Zadanie 7.8: odmowa nie blokuje aplikacji – informujemy, jak zmienić decyzję
                if (odmowaPowiadomien) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Brak zgody systemu – powiadomienia nie będą wyświetlane. " +
                            "Włącz je dla tej aplikacji w ustawieniach urządzenia (przycisk poniżej).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    TextButton(onClick = onOtworzUstawieniaPowiadomien) { Text("Otwórz ustawienia powiadomień") }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Tryb ciemny")
                    Switch(checked = settingDarkMode, onCheckedChange = onSettingDarkModeChanged)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Praca offline")
                    Switch(checked = settingOfflineMode, onCheckedChange = onSettingOfflineModeChanged)
                }
            }
        }

        // Narzędzie do testu scenariuszy błędów (zadanie 5.8) – tylko w trybie deweloperskim
        if (TRYB_DEWELOPERSKI) {
            KartaSymulacjiBledow(tryb = trybSymulacji, onZmienTryb = onZmienTrybSymulacji)
        }

        // Etap 4: alerty ewakuacyjne z ntfy.sh (ostatnie 12 h)
        SekcjaDanychZSieci(
            tytul = "Alerty ewakuacyjne (ntfy.sh)",
            stan = stanAlertow,
            tekstPusto = "Brak alertów z ostatnich 12 godzin. Wyślij zgłoszenie z zakładki Profil lub odśwież listę.",
            onOdswiez = onOdswiezAlerty
        ) { KartaAlertu(it) }
    }
}

@Composable
fun EkranUlubione() {
    ObserwatorCyklu("Ekran_Ulubione")
    // Wartości wyliczane z danych
    val razem = przykladoweElementy.size
    val poKategoriach = przykladoweElementy.groupingBy { it.kategoria }.eachCount()
    val gotowe = przykladoweElementy.count { it.status == "Gotowy" }
    val procent = if (razem == 0) 0f else gotowe.toFloat() / razem

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Statystyki", style = MaterialTheme.typography.titleLarge)
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KartaStatystyki("Wszystkie", razem, Modifier.weight(1f).fillMaxHeight())
            poKategoriach.forEach { (kategoria, liczba) ->
                KartaStatystyki(kategoria, liczba, Modifier.weight(1f).fillMaxHeight())
            }
        }
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Gotowość operacyjna: $gotowe z $razem")
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(progress = { procent }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(4.dp))
                Text("${(procent * 100).toInt()}% gotowych", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun KartaStatystyki(nazwa: String, liczba: Int, modifier: Modifier = Modifier) {
    ElevatedCard(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("$liczba", style = MaterialTheme.typography.headlineMedium)
            Text(nazwa, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun EkranProfil(
    formName: String,
    onFormNameChanged: (String) -> Unit,
    formEmail: String,
    onFormEmailChanged: (String) -> Unit,
    formCount: String,
    onFormCountChanged: (String) -> Unit,
    formType: String,
    onFormTypeChanged: (String) -> Unit,
    formIsUrgent: Boolean,
    onFormUrgentChanged: (Boolean) -> Unit,
    formSubmitted: Boolean,
    formError: Boolean,
    onSubmitForm: () -> Unit,
    wysylanie: Boolean = false,
    komunikatWysylki: KomunikatWysylki? = null
) {
    ObserwatorCyklu("Ekran_Profil")
    val focusManager = LocalFocusManager.current
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Profil użytkownika i Formularz", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = formName,
                onValueChange = onFormNameChanged,
                label = { Text("Imię i nazwisko *") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                isError = formError && formName.isBlank(),
                modifier = Modifier.fillMaxWidth()
            )
            if (formError && formName.isBlank()) {
                Text("Pole wymagane!", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = formEmail,
                onValueChange = onFormEmailChanged,
                label = { Text("E-mail kontaktowy *") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                isError = formError && formEmail.isBlank(),
                modifier = Modifier.fillMaxWidth()
            )
            if (formError && formEmail.isBlank()) {
                Text("Pole wymagane!", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = formCount,
                onValueChange = onFormCountChanged,
                label = { Text("Liczba osób w grupie") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))

            // Lista rozwijana: typ zgłoszenia
            var rozwiniete by remember { mutableStateOf(false) }
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { rozwiniete = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Typ zgłoszenia: $formType", modifier = Modifier.weight(1f))
                    Text("▾")
                }
                DropdownMenu(expanded = rozwiniete, onDismissRequest = { rozwiniete = false }) {
                    listOf("Zagrożenie pożarowe", "Zagrożenie chemiczne", "Awaria zasilania", "Inne").forEach { opcja ->
                        DropdownMenuItem(text = { Text(opcja) }, onClick = { onFormTypeChanged(opcja); rozwiniete = false })
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Pilne wezwanie pomocy")
                Switch(checked = formIsUrgent, onCheckedChange = onFormUrgentChanged)
            }
            Spacer(modifier = Modifier.height(16.dp))

            // Etap 4: wysyłka zgłoszenia jako alert (POST do ntfy.sh); przycisk zablokowany w trakcie
            Button(
                onClick = { focusManager.clearFocus(); onSubmitForm() },
                enabled = !wysylanie,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (wysylanie) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Wysyłanie…")
                } else {
                    Text("Zapisz profil / wyślij zgłoszenie")
                }
            }

            when {
                komunikatWysylki is KomunikatWysylki.Blad -> {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(komunikatWysylki.tekst, color = MaterialTheme.colorScheme.error)
                }
                formSubmitted && !wysylanie -> {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        (komunikatWysylki as? KomunikatWysylki.Sukces)?.tekst ?: "Zgłoszenie wysłane pomyślnie!",
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
