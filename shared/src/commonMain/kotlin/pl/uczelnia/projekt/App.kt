package pl.uczelnia.projekt

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import pl.uczelnia.projekt.data.DaneProfilu
import pl.uczelnia.projekt.data.InMemoryIncydentRepository
import pl.uczelnia.projekt.data.UstawieniaDataStore
import pl.uczelnia.projekt.data.poprawnyEmail
import pl.uczelnia.projekt.model.BladZgloszenia
import pl.uczelnia.projekt.model.KategoriaAlertu
import pl.uczelnia.projekt.model.Zgloszenie
import pl.uczelnia.projekt.model.alertZeZgloszenia
import pl.uczelnia.projekt.model.waliduj
import pl.uczelnia.projekt.network.TrybSymulacji
import pl.uczelnia.projekt.network.ZaleznosciSieci
import pl.uczelnia.projekt.ui.EkranMojeZgloszenia
import pl.uczelnia.projekt.ui.theme.ProjektTheme
import pl.uczelnia.projekt.viewmodel.AlertyViewModel
import pl.uczelnia.projekt.viewmodel.IncydentViewModel
import pl.uczelnia.projekt.viewmodel.KomunikatWysylki
import pl.uczelnia.projekt.viewmodel.TrzesieniaViewModel

private const val KLUCZ_MOICH_ZGLOSZEN = "mojeZgloszenia"

@Composable
fun App(zaleznosci: Zaleznosci? = null) {
    ObserwatorCyklu("AppRoot")

    val scope = rememberCoroutineScope()
    val ustawienia = zaleznosci?.datastore?.let { remember { UstawieniaDataStore(it) } }
    val trybCiemnyFlow by ustawienia?.trybCiemny?.collectAsState(initial = null) ?: remember { mutableStateOf(null) }
    // null = profil jeszcze nie wczytany z DataStore (nie nadpisujemy wtedy kopii roboczej)
    val profil by ustawienia?.profil?.collectAsState(initial = null) ?: remember { mutableStateOf(DaneProfilu()) }

    val focusManager = LocalFocusManager.current
    val systemDark = isSystemInDarkTheme()
    // Tryb ciemny z Profilu (domyślnie zgodny z systemem); zachowywany przy obrocie
    var settingDarkMode by rememberSaveable { mutableStateOf(systemDark) }
    LaunchedEffect(trybCiemnyFlow) {
        trybCiemnyFlow?.let { settingDarkMode = it }
    }

    ProjektTheme(darkTheme = settingDarkMode) {
        PaskiSystemowe(settingDarkMode)

        // Zachowanie wybranej zakładki (rememberSaveable)
        var selectedRoute by rememberSaveable { mutableStateOf(Screen.Alerty.route) }
        val selectedScreen = Screen.fromRoute(selectedRoute)

        // Etap 4: ViewModel z danymi z API. Przeżywa obrót ekranu (ViewModelStore aktywności).
        val alertyVm: AlertyViewModel = viewModel {
            AlertyViewModel(
                api = ZaleznosciSieci.alertyApi,
                db = zaleznosci?.db,
                powiadomienia = zaleznosci?.powiadomienia,
                ustawienia = ustawienia
            )
        }
        // Drugie API z Etapu 4 (USGS) – sekcja informacyjna w zakładce Pomoc
        val trzesieniaVm: TrzesieniaViewModel = viewModel { TrzesieniaViewModel(ZaleznosciSieci.trzesieniaApi) }
        val stanTrzesien by trzesieniaVm.stan.collectAsStateWithLifecycle()
        // CRUD z Etapu 3 – „Moje zgłoszenia” w zakładce Zgłoś (Room; bez zależności – w pamięci)
        val incydentVm: IncydentViewModel = viewModel {
            IncydentViewModel(zaleznosci?.zgloszenia ?: InMemoryIncydentRepository())
        }
        val mojeZgloszenia by incydentVm.incydenty.collectAsStateWithLifecycle()
        val stanAlertow by alertyVm.stan.collectAsStateWithLifecycle()
        val mojeBudynki by alertyVm.mojeBudynki.collectAsStateWithLifecycle()
        val ostatniaSynchronizacja by alertyVm.ostatniaSynchronizacja.collectAsStateWithLifecycle()
        val zPamieci by alertyVm.zPamieci.collectAsStateWithLifecycle()
        val wysylanie by alertyVm.wysylanie.collectAsStateWithLifecycle()
        val komunikatWysylki by alertyVm.komunikat.collectAsStateWithLifecycle()
        val trybSymulacji by ZaleznosciSieci.symulacja.tryb.collectAsStateWithLifecycle()
        val widokAlertow = WidokAlertow(stanAlertow, mojeBudynki, ostatniaSynchronizacja, zPamieci)

        val zadzwon = rememberZadzwon()

        // --- Budynki: wyszukiwanie i filtr (rememberSaveable – przeżywają obrót) ---
        var zapytanie by rememberSaveable { mutableStateOf("") }
        var filtrBudynkow by rememberSaveable { mutableStateOf(FILTR_WSZYSTKIE) }

        // --- Zgłoś: stan formularza z walidacją ---
        var kategoria by rememberSaveable { mutableStateOf<String?>(null) }
        var kodBudynku by rememberSaveable { mutableStateOf<String?>(null) }
        var liczbaOsob by rememberSaveable { mutableStateOf("1") }
        var pilne by rememberSaveable { mutableStateOf(false) }
        var opis by rememberSaveable { mutableStateOf("") }
        var pokazBledy by rememberSaveable { mutableStateOf(false) }
        val zgloszenie = Zgloszenie(KategoriaAlertu.zKodu(kategoria), kodBudynku, liczbaOsob, pilne, opis)
        val bledyZgloszenia: List<BladZgloszenia> = if (pokazBledy) waliduj(zgloszenie) else emptyList()
        val edycjaZgloszenia: () -> Unit = { alertyVm.wyczyscKomunikat() }

        // Po udanej wysyłce czyścimy formularz, żeby nie wysłać tego samego zgłoszenia drugi raz
        LaunchedEffect(komunikatWysylki) {
            if (komunikatWysylki is KomunikatWysylki.Sukces) {
                kategoria = null; kodBudynku = null; liczbaOsob = "1"; pilne = false; opis = ""; pokazBledy = false
            }
        }
        val onWyslijZgloszenie: () -> Unit = {
            if (waliduj(zgloszenie).isEmpty()) {
                pokazBledy = false
                alertyVm.wyslij(alertZeZgloszenia(zgloszenie), poWyslaniu = { incydentVm.zapiszWyslane(zgloszenie) })
            } else {
                pokazBledy = true
            }
        }

        // --- Zgłoś → Moje zgłoszenia: lista i formularz edycji zamiast formularza wysyłki ---
        var pokazMojeZgloszenia by rememberSaveable { mutableStateOf(false) }
        var edytowaneId by rememberSaveable { mutableStateOf<Long?>(null) }
        // Niezapisana edycja przeżywa przejście na inną zakładkę
        val stanMoichZgloszen = rememberSaveableStateHolder()
        val zamknijMojeZgloszenia: () -> Unit = {
            pokazMojeZgloszenia = false
            edytowaneId = null
            stanMoichZgloszen.removeState(KLUCZ_MOICH_ZGLOSZEN)
        }

        // --- Profil: kopia robocza pól (przeżywa obrót i zmianę zakładki) ---
        var imieRobocze by rememberSaveable { mutableStateOf<String?>(null) }
        var emailRobocze by rememberSaveable { mutableStateOf<String?>(null) }
        var bladEmail by rememberSaveable { mutableStateOf(false) }
        var zapisano by rememberSaveable { mutableStateOf(false) }
        LaunchedEffect(profil) {
            val p = profil ?: return@LaunchedEffect
            if (imieRobocze == null) imieRobocze = p.imie
            if (emailRobocze == null) emailRobocze = p.email
        }
        val edycjaProfilu = EdycjaProfilu(
            imie = imieRobocze ?: "",
            email = emailRobocze ?: "",
            bladEmail = bladEmail,
            zapisano = zapisano,
            onImie = { imieRobocze = it; zapisano = false },
            onEmail = { emailRobocze = it; bladEmail = false; zapisano = false },
            onZapisz = {
                val email = (emailRobocze ?: "").trim()
                if (!poprawnyEmail(email)) {
                    bladEmail = true
                } else {
                    scope.launch { ustawienia?.zapiszProfil(DaneProfilu((imieRobocze ?: "").trim(), email)) }
                    zapisano = true
                }
            }
        )

        val onZmienTrybSymulacji: (TrybSymulacji) -> Unit = {
            ZaleznosciSieci.symulacja.ustaw(it)
            alertyVm.odswiez()
            trzesieniaVm.odswiez()
        }

        // --- Etap 6 (zadania 7.7, 7.8): przełącznik powiadomień, wyjaśnienie, prośba o zgodę, odmowa ---
        // Stan przełącznika pochodzi z DataStore (przez ViewModel); bez zależności (podgląd) – stan lokalny.
        val powiadomieniaZUstawien by alertyVm.powiadomieniaWlaczone.collectAsStateWithLifecycle()
        var powiadomieniaLokalne by rememberSaveable { mutableStateOf(false) }
        val settingNotifications = if (ustawienia != null) powiadomieniaZUstawien else powiadomieniaLokalne
        var odmowaPowiadomien by rememberSaveable { mutableStateOf(false) }
        var pokazWyjasnienie by rememberSaveable { mutableStateOf(false) }
        var zgodaSystemu by remember { mutableStateOf(true) }
        val poprosOZgode = rememberProsbaOPowiadomienia { przyznano ->
            odmowaPowiadomien = !przyznano
            zgodaSystemu = przyznano
            powiadomieniaLokalne = przyznano
            alertyVm.ustawPowiadomienia(przyznano)
        }
        val otworzUstawieniaPowiadomien = rememberOtworzUstawieniaPowiadomien()
        // Zgoda mogła zostać wycofana w ustawieniach systemu – sprawdzamy przy każdym powrocie do aplikacji.
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
            zaleznosci?.powiadomienia?.sprawdzZgode { dozwolone ->
                zgodaSystemu = dozwolone
                if (dozwolone) odmowaPowiadomien = false
            }
        }
        val brakZgody = odmowaPowiadomien || (settingNotifications && !zgodaSystemu)
        // Ekran tylko zgłasza zmianę; o zgodę prosimy dopiero po włączeniu opcji i po wyjaśnieniu celu.
        val onSettingNotificationsChanged: (Boolean) -> Unit = { wlacz ->
            if (wlacz) {
                pokazWyjasnienie = true
            } else {
                powiadomieniaLokalne = false
                alertyVm.ustawPowiadomienia(false)
            }
        }
        if (pokazWyjasnienie) {
            OknoWyjasnieniaPowiadomien(
                onDalej = { pokazWyjasnienie = false; poprosOZgode() },
                onAnuluj = { pokazWyjasnienie = false }
            )
        }

        val zawartoscEkranu: @Composable () -> Unit = {
            when (selectedScreen) {
                Screen.Alerty -> EkranAlerty(
                    widok = widokAlertow,
                    onOdswiez = alertyVm::odswiez,
                    onZadzwon = zadzwon,
                    onWybierzBudynki = { selectedRoute = Screen.Budynki.route }
                )
                Screen.Budynki -> EkranBudynki(
                    zapytanie = zapytanie, onZapytanie = { zapytanie = it },
                    filtr = filtrBudynkow, onFiltr = { filtrBudynkow = it },
                    mojeBudynki = mojeBudynki, onPrzelaczBudynek = alertyVm::przelaczBudynek,
                    alerty = widokAlertow.alerty,
                    onZadzwon = zadzwon
                )
                Screen.Zglos -> EkranZglos(
                    kategoria = KategoriaAlertu.zKodu(kategoria), onKategoria = { kategoria = it.name; edycjaZgloszenia() },
                    kodBudynku = kodBudynku, onBudynek = { kodBudynku = it; edycjaZgloszenia() },
                    liczbaOsob = liczbaOsob, onLiczbaOsob = { liczbaOsob = it; edycjaZgloszenia() },
                    pilne = pilne, onPilne = { pilne = it; edycjaZgloszenia() },
                    opis = opis, onOpis = { opis = it; edycjaZgloszenia() },
                    bledy = bledyZgloszenia,
                    onWyslij = onWyslijZgloszenie,
                    wysylanie = wysylanie,
                    komunikat = komunikatWysylki,
                    onZadzwon = zadzwon,
                    liczbaZapisanych = mojeZgloszenia.size,
                    onMojeZgloszenia = { focusManager.clearFocus(); pokazMojeZgloszenia = true }
                )
                Screen.Pomoc -> EkranPomoc(
                    onZadzwon = zadzwon,
                    trzesienia = stanTrzesien,
                    onOdswiezTrzesienia = trzesieniaVm::odswiez
                )
                Screen.Profil -> EkranProfil(
                    edycja = edycjaProfilu,
                    powiadomienia = settingNotifications,
                    onPowiadomienia = onSettingNotificationsChanged,
                    odmowaPowiadomien = brakZgody,
                    onOtworzUstawieniaPowiadomien = otworzUstawieniaPowiadomien,
                    mojeBudynki = mojeBudynki,
                    trybCiemny = settingDarkMode,
                    onTrybCiemny = { settingDarkMode = it; scope.launch { ustawienia?.zapiszTrybCiemny(it) } },
                    onUsunDane = {
                        alertyVm.usunDaneUzytkownika()
                        incydentVm.usunWszystko()
                        zamknijMojeZgloszenia()
                        imieRobocze = ""; emailRobocze = ""; bladEmail = false; zapisano = false
                    },
                    trybSymulacji = trybSymulacji,
                    onZmienTrybSymulacji = onZmienTrybSymulacji
                )
            }
        }

        // Lista „Moje zgłoszenia” sama się przewija (LazyColumn), więc nie trafia do przewijanej RamkaEkranu
        val ekran: @Composable (Modifier) -> Unit = { modifier ->
            if (selectedScreen == Screen.Zglos && pokazMojeZgloszenia) {
                ObslugaWstecz { if (edytowaneId != null) edytowaneId = null else zamknijMojeZgloszenia() }
                stanMoichZgloszen.SaveableStateProvider(KLUCZ_MOICH_ZGLOSZEN) {
                    EkranMojeZgloszenia(
                        zgloszenia = mojeZgloszenia,
                        edytowaneId = edytowaneId,
                        onEdytuj = { edytowaneId = it },
                        onZapisz = incydentVm::zapisz,
                        onUsun = incydentVm::usun,
                        onPrzelaczUlubione = incydentVm::przelaczUlubiony,
                        onWroc = zamknijMojeZgloszenia,
                        modifier = modifier
                    )
                }
            } else {
                RamkaEkranu(selectedScreen, modifier, zawartoscEkranu)
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
        ) {
            val isWideScreen = maxWidth >= 600.dp
            val wybierz: (Screen) -> Unit = {
                focusManager.clearFocus()
                // Ponowne dotknięcie wybranej zakładki Zgłoś wraca do formularza wysyłki
                if (it == Screen.Zglos && selectedScreen == Screen.Zglos) zamknijMojeZgloszenia()
                selectedRoute = it.route
            }

            if (isWideScreen) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail {
                        Spacer(modifier = Modifier.weight(1f))
                        Screen.wszystkie.forEach { screen ->
                            NavigationRailItem(
                                icon = { Icon(screen.icon, contentDescription = null) },
                                label = { Text(screen.title, maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelSmall) },
                                selected = selectedScreen == screen,
                                onClick = { wybierz(screen) }
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    Box(modifier = Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.TopCenter) {
                        ekran(Modifier.widthIn(max = 720.dp))
                    }
                }
            } else {
                Scaffold(
                    bottomBar = {
                        NavigationBar {
                            Screen.wszystkie.forEach { screen ->
                                NavigationBarItem(
                                    // Etykieta jest widoczna, więc ikona nie dubluje opisu dla czytnika ekranu
                                    icon = { Icon(screen.icon, contentDescription = null) },
                                    label = { Text(screen.title, maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelSmall) },
                                    selected = selectedScreen == screen,
                                    onClick = { wybierz(screen) }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    // consumeWindowInsets: imePadding nie dolicza wysokości dolnego paska drugi raz
                    Box(
                        modifier = Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        ekran(Modifier)
                    }
                }
            }
        }
    }
}

/** Nagłówek zakładki i przewijana zawartość (przewijanie palcem chowa klawiaturę). */
@Composable
private fun RamkaEkranu(screen: Screen, modifier: Modifier, zawartosc: @Composable () -> Unit) {
    val scrollState = rememberScrollState()
    val focusManager = LocalFocusManager.current
    // Tylko przeciągnięcie palcem: po otwarciu klawiatury system sam przewija do pola (też isScrollInProgress),
    // a zabranie fokusu w tym momencie od razu zamykało klawiaturę (iOS).
    LaunchedEffect(scrollState) {
        scrollState.interactionSource.interactions.collect {
            if (it is DragInteraction.Start) focusManager.clearFocus()
        }
    }
    // Po zmianie zakładki zaczynamy od góry; po obrocie (odtworzenie kompozycji) pozycja zostaje
    var ostatniaZakladka by rememberSaveable { mutableStateOf(screen.route) }
    LaunchedEffect(screen) {
        if (ostatniaZakladka != screen.route) {
            ostatniaZakladka = screen.route
            scrollState.scrollTo(0)
        }
    }

    Column(modifier = modifier.fillMaxSize().imePadding()) {
        Text(
            text = screen.title,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp).semantics { heading() }
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .padding(bottom = 16.dp)
        ) {
            zawartosc()
        }
    }
}

/** Zadanie 7.7: krótkie wyjaśnienie przed systemowym oknem zgody. */
@Composable
fun OknoWyjasnieniaPowiadomien(onDalej: () -> Unit, onAnuluj: () -> Unit) {
    AlertDialog(
        onDismissRequest = onAnuluj,
        title = { Text("Włączyć powiadomienia?") },
        text = {
            Text(
                "Aplikacja powiadomi Cię, gdy po odświeżeniu listy pojawi się nowy pilny alert " +
                    "dla Twoich budynków lub całego kampusu, oraz potwierdzi wysłanie Twojego zgłoszenia – " +
                    "także gdy przejdziesz do innej aplikacji. Powiadomienia nie zawierają danych osobowych.\n\n" +
                    "Jeśli system zapyta o zgodę, wybierz „Zezwól”."
            )
        },
        confirmButton = { TextButton(onClick = onDalej) { Text("Dalej") } },
        dismissButton = { TextButton(onClick = onAnuluj) { Text("Nie teraz") } }
    )
}
