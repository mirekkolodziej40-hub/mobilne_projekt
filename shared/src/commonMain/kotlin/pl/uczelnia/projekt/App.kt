package pl.uczelnia.projekt

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.uczelnia.projekt.model.Alert
import pl.uczelnia.projekt.model.TrzesienieZiemi
import pl.uczelnia.projekt.model.alertZeZgloszenia
import pl.uczelnia.projekt.network.TrybSymulacji
import pl.uczelnia.projekt.network.ZaleznosciSieci
import pl.uczelnia.projekt.ui.theme.ProjektTheme
import pl.uczelnia.projekt.viewmodel.AlertyViewModel
import pl.uczelnia.projekt.viewmodel.KomunikatWysylki
import pl.uczelnia.projekt.viewmodel.StanEkranu
import pl.uczelnia.projekt.viewmodel.TrzesieniaViewModel

@Composable
fun App() {
    ObserwatorCyklu("AppRoot")

    val focusManager = LocalFocusManager.current
    val systemDark = isSystemInDarkTheme()
    // Tryb ciemny z ekranu ustawień (domyślnie zgodny z systemem); zachowywany przy obrocie
    var settingDarkMode by rememberSaveable { mutableStateOf(systemDark) }

    ProjektTheme(darkTheme = settingDarkMode) {
        PaskiSystemowe(settingDarkMode)
        val items = listOf(
            Screen.Home,
            Screen.Search,
            Screen.Notifications,
            Screen.Favorites,
            Screen.Profile
        )

        // Zachowanie wybranej zakładki (rememberSaveable)
        var selectedRoute by rememberSaveable { mutableStateOf(Screen.Home.route) }
        val selectedScreen = Screen.fromRoute(selectedRoute)

        // Stany ekranów zachowywane przy obrocie i wstrzymaniu (rememberSaveable)
        var searchQuery by rememberSaveable { mutableStateOf("") }
        var filterCategory by rememberSaveable { mutableStateOf("Wszystkie") }
        
        // Stan formularza z walidacją (Zadanie 2.8)
        var formName by rememberSaveable { mutableStateOf("") }
        var formEmail by rememberSaveable { mutableStateOf("") }
        var formCount by rememberSaveable { mutableStateOf("1") }
        var formIsUrgent by rememberSaveable { mutableStateOf(false) }
        var formSubmitted by rememberSaveable { mutableStateOf(false) }
        var formError by rememberSaveable { mutableStateOf(false) }
        var formType by rememberSaveable { mutableStateOf("Zagrożenie pożarowe") }

        // Stan ustawień (Zadanie 2.9)
        var settingNotifications by rememberSaveable { mutableStateOf(true) }
        var settingOfflineMode by rememberSaveable { mutableStateOf(true) }

        // Etap 4: ViewModele z danymi z API. Przeżywają obrót ekranu (ViewModelStore aktywności),
        // więc po obrocie nie ma ponownego pobierania; giną razem z procesem.
        val alertyVm: AlertyViewModel = viewModel { AlertyViewModel(ZaleznosciSieci.alertyApi) }
        val trzesieniaVm: TrzesieniaViewModel = viewModel { TrzesieniaViewModel(ZaleznosciSieci.trzesieniaApi) }
        val stanAlertow by alertyVm.stan.collectAsStateWithLifecycle()
        val stanTrzesien by trzesieniaVm.stan.collectAsStateWithLifecycle()
        val wysylanie by alertyVm.wysylanie.collectAsStateWithLifecycle()
        val komunikatWysylki by alertyVm.komunikat.collectAsStateWithLifecycle()
        val trybSymulacji by ZaleznosciSieci.symulacja.tryb.collectAsStateWithLifecycle()

        // Sukces wysyłki zapisujemy w stanie formularza (rememberSaveable), jak w Etapie 2
        LaunchedEffect(komunikatWysylki) {
            if (komunikatWysylki is KomunikatWysylki.Sukces) formSubmitted = true
        }

        // Walidacja formularza, a po niej wysyłka zgłoszenia jako alert (zadanie 5.9)
        val onSubmitForm: () -> Unit = {
            if (formName.isBlank() || formEmail.isBlank()) {
                formError = true
                formSubmitted = false
            } else {
                formError = false
                formSubmitted = false
                alertyVm.wyslij(alertZeZgloszenia(formType, formName, formCount, formIsUrgent))
            }
        }
        val onZmienTrybSymulacji: (TrybSymulacji) -> Unit = {
            ZaleznosciSieci.symulacja.ustaw(it)
            alertyVm.odswiez()
            trzesieniaVm.odswiez()
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
            val isWideScreen = maxWidth >= 600.dp

            if (isWideScreen) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail {
                        Spacer(modifier = Modifier.weight(1f))
                        items.forEach { screen ->
                            NavigationRailItem(
                                icon = { Icon(screen.icon, contentDescription = screen.title) },
                                label = { Text(screen.etykieta, maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelSmall) },
                                selected = selectedScreen == screen,
                                onClick = { focusManager.clearFocus(); selectedRoute = screen.route }
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        ScreenContentRouter(
                            screen = selectedScreen,
                            searchQuery = searchQuery,
                            onSearchQueryChanged = { searchQuery = it },
                            filterCategory = filterCategory,
                            onFilterChanged = { filterCategory = it },
                            formName = formName,
                            onFormNameChanged = { formName = it; formError = false; alertyVm.wyczyscKomunikat() },
                            formEmail = formEmail,
                            onFormEmailChanged = { formEmail = it; formError = false; alertyVm.wyczyscKomunikat() },
                            formCount = formCount,
                            onFormCountChanged = { formCount = it },
                            formType = formType,
                            onFormTypeChanged = { formType = it },
                            formIsUrgent = formIsUrgent,
                            onFormUrgentChanged = { formIsUrgent = it },
                            formSubmitted = formSubmitted,
                            formError = formError,
                            onSubmitForm = onSubmitForm,
                            settingNotifications = settingNotifications,
                            onSettingNotificationsChanged = { settingNotifications = it },
                            settingDarkMode = settingDarkMode,
                            onSettingDarkModeChanged = { settingDarkMode = it },
                            settingOfflineMode = settingOfflineMode,
                            onSettingOfflineModeChanged = { settingOfflineMode = it },
                            stanAlertow = stanAlertow,
                            onOdswiezAlerty = alertyVm::odswiez,
                            stanTrzesien = stanTrzesien,
                            onOdswiezTrzesienia = trzesieniaVm::odswiez,
                            trybSymulacji = trybSymulacji,
                            onZmienTrybSymulacji = onZmienTrybSymulacji,
                            wysylanie = wysylanie,
                            komunikatWysylki = komunikatWysylki
                        )
                    }
                }
            } else {
                Scaffold(
                    bottomBar = {
                        NavigationBar {
                            items.forEach { screen ->
                                NavigationBarItem(
                                    icon = { Icon(screen.icon, contentDescription = screen.title) },
                                    label = { Text(screen.etykieta, maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelSmall) },
                                    selected = selectedScreen == screen,
                                    onClick = { focusManager.clearFocus(); selectedRoute = screen.route }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        ScreenContentRouter(
                            screen = selectedScreen,
                            searchQuery = searchQuery,
                            onSearchQueryChanged = { searchQuery = it },
                            filterCategory = filterCategory,
                            onFilterChanged = { filterCategory = it },
                            formName = formName,
                            onFormNameChanged = { formName = it; formError = false; alertyVm.wyczyscKomunikat() },
                            formEmail = formEmail,
                            onFormEmailChanged = { formEmail = it; formError = false; alertyVm.wyczyscKomunikat() },
                            formCount = formCount,
                            onFormCountChanged = { formCount = it },
                            formType = formType,
                            onFormTypeChanged = { formType = it },
                            formIsUrgent = formIsUrgent,
                            onFormUrgentChanged = { formIsUrgent = it },
                            formSubmitted = formSubmitted,
                            formError = formError,
                            onSubmitForm = onSubmitForm,
                            settingNotifications = settingNotifications,
                            onSettingNotificationsChanged = { settingNotifications = it },
                            settingDarkMode = settingDarkMode,
                            onSettingDarkModeChanged = { settingDarkMode = it },
                            settingOfflineMode = settingOfflineMode,
                            onSettingOfflineModeChanged = { settingOfflineMode = it },
                            stanAlertow = stanAlertow,
                            onOdswiezAlerty = alertyVm::odswiez,
                            stanTrzesien = stanTrzesien,
                            onOdswiezTrzesienia = trzesieniaVm::odswiez,
                            trybSymulacji = trybSymulacji,
                            onZmienTrybSymulacji = onZmienTrybSymulacji,
                            wysylanie = wysylanie,
                            komunikatWysylki = komunikatWysylki
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ScreenContentRouter(
    screen: Screen,
    searchQuery: String,
    onSearchQueryChanged: (String) -> Unit,
    filterCategory: String,
    onFilterChanged: (String) -> Unit,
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
    settingNotifications: Boolean,
    onSettingNotificationsChanged: (Boolean) -> Unit,
    settingDarkMode: Boolean,
    onSettingDarkModeChanged: (Boolean) -> Unit,
    settingOfflineMode: Boolean,
    onSettingOfflineModeChanged: (Boolean) -> Unit,
    stanAlertow: StanEkranu<Alert>,
    onOdswiezAlerty: () -> Unit,
    stanTrzesien: StanEkranu<TrzesienieZiemi>,
    onOdswiezTrzesienia: () -> Unit,
    trybSymulacji: TrybSymulacji,
    onZmienTrybSymulacji: (TrybSymulacji) -> Unit,
    wysylanie: Boolean,
    komunikatWysylki: KomunikatWysylki?
) {
    val scrollState = rememberScrollState()
    val focusManager = LocalFocusManager.current
    // Przewijanie chowa klawiaturę
    LaunchedEffect(scrollState.isScrollInProgress) {
        if (scrollState.isScrollInProgress) focusManager.clearFocus()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            // Dotknięcie tła chowa klawiaturę
            .pointerInput(Unit) { detectTapGestures(onTap = { focusManager.clearFocus() }) }
            .verticalScroll(scrollState)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(text = "Ekran: ${screen.title}", style = MaterialTheme.typography.headlineMedium)

        when (screen) {
            is Screen.Home -> EkranStartowy(stanTrzesien, onOdswiezTrzesienia)
            is Screen.Search -> EkranSzukaj(searchQuery, onSearchQueryChanged, filterCategory, onFilterChanged)
            is Screen.Notifications -> EkranPowiadomienia(settingNotifications, onSettingNotificationsChanged, settingDarkMode, onSettingDarkModeChanged, settingOfflineMode, onSettingOfflineModeChanged, stanAlertow, onOdswiezAlerty, trybSymulacji, onZmienTrybSymulacji)
            is Screen.Favorites -> EkranUlubione()
            is Screen.Profile -> EkranProfil(formName, onFormNameChanged, formEmail, onFormEmailChanged, formCount, onFormCountChanged, formType, onFormTypeChanged, formIsUrgent, onFormUrgentChanged, formSubmitted, formError, onSubmitForm, wysylanie, komunikatWysylki)
        }
    }
}
