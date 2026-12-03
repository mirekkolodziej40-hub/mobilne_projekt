package pl.uczelnia.projekt

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import pl.uczelnia.projekt.model.Alert
import pl.uczelnia.projekt.model.alertZeZgloszenia
import pl.uczelnia.projekt.network.TrybSymulacji
import pl.uczelnia.projekt.network.ZaleznosciSieci
import pl.uczelnia.projekt.ui.theme.ProjektTheme
import pl.uczelnia.projekt.viewmodel.AlertyViewModel
import pl.uczelnia.projekt.viewmodel.KomunikatWysylki
import pl.uczelnia.projekt.viewmodel.StanEkranu

@Composable
fun App(zaleznosci: Zaleznosci? = null) {
    ObserwatorCyklu("AppRoot")

    val scope = rememberCoroutineScope()
    val ustawienia = zaleznosci?.datastore?.let { remember { pl.uczelnia.projekt.data.UstawieniaDataStore(it) } }
    val trybCiemnyFlow by ustawienia?.trybCiemny?.collectAsState(initial = null) ?: remember { mutableStateOf(null) }
    val powiadomieniaFlow by ustawienia?.powiadomienia?.collectAsState(initial = null) ?: remember { mutableStateOf(null) }

    val focusManager = LocalFocusManager.current
    val systemDark = isSystemInDarkTheme()
    // Tryb ciemny z ekranu ustawień (domyślnie zgodny z systemem); zachowywany przy obrocie
    var settingDarkMode by rememberSaveable { mutableStateOf(systemDark) }
    LaunchedEffect(trybCiemnyFlow) {
        trybCiemnyFlow?.let { settingDarkMode = it }
    }

    var settingNotifications by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(powiadomieniaFlow) {
        powiadomieniaFlow?.let { settingNotifications = it }
    }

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
        val alertyVm: AlertyViewModel = viewModel { AlertyViewModel(ZaleznosciSieci.alertyApi, zaleznosci?.db) }
        val stanAlertow by alertyVm.stan.collectAsStateWithLifecycle()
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
                            onSettingNotificationsChanged = { settingNotifications = it; scope.launch { ustawienia?.zapiszPowiadomienia(it) } },
                            settingDarkMode = settingDarkMode,
                            onSettingDarkModeChanged = { settingDarkMode = it; scope.launch { ustawienia?.zapiszTrybCiemny(it) } },
                            settingOfflineMode = settingOfflineMode,
                            onSettingOfflineModeChanged = { settingOfflineMode = it },
                            stanAlertow = stanAlertow,
                            onOdswiezAlerty = alertyVm::odswiez,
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
                            onSettingNotificationsChanged = { settingNotifications = it; scope.launch { ustawienia?.zapiszPowiadomienia(it) } },
                            settingDarkMode = settingDarkMode,
                            onSettingDarkModeChanged = { settingDarkMode = it; scope.launch { ustawienia?.zapiszTrybCiemny(it) } },
                            settingOfflineMode = settingOfflineMode,
                            onSettingOfflineModeChanged = { settingOfflineMode = it },
                            stanAlertow = stanAlertow,
                            onOdswiezAlerty = alertyVm::odswiez,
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
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = screen.title,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(16.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (screen) {
                is Screen.Home -> EkranStartowy(stanAlertow, onOdswiezAlerty)
                is Screen.Search -> EkranSzukaj(searchQuery, onSearchQueryChanged, filterCategory, onFilterChanged)
                is Screen.Notifications -> EkranPowiadomienia(settingNotifications, onSettingNotificationsChanged, settingDarkMode, onSettingDarkModeChanged, settingOfflineMode, onSettingOfflineModeChanged, stanAlertow, onOdswiezAlerty, trybSymulacji, onZmienTrybSymulacji)
                is Screen.Favorites -> EkranUlubione()
                is Screen.Profile -> EkranProfil(formName, onFormNameChanged, formEmail, onFormEmailChanged, formCount, onFormCountChanged, formType, onFormTypeChanged, formIsUrgent, onFormUrgentChanged, formSubmitted, formError, onSubmitForm, wysylanie, komunikatWysylki)
            }
        }
    }
}
