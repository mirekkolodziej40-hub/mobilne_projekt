package pl.uczelnia.projekt.viewmodel

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.uczelnia.projekt.Powiadomienia
import pl.uczelnia.projekt.RodzajPowiadomienia
import pl.uczelnia.projekt.data.Ustawienia
import pl.uczelnia.projekt.data.db.AlertEntity
import pl.uczelnia.projekt.data.db.AppDatabase
import pl.uczelnia.projekt.model.Alert
import pl.uczelnia.projekt.model.KOD_KAMPUS
import pl.uczelnia.projekt.model.NowyAlert
import pl.uczelnia.projekt.model.PriorytetAlertu
import pl.uczelnia.projekt.model.dotyczy
import pl.uczelnia.projekt.model.kategoria
import pl.uczelnia.projekt.model.kodyBudynkow
import pl.uczelnia.projekt.model.znajdzBudynek
import pl.uczelnia.projekt.network.AlertyApi
import pl.uczelnia.projekt.network.opiszBlad
import kotlin.time.Clock

/** Wynik wysyłki zgłoszenia – pokazywany pod formularzem, czyszczony po edycji pól. */
sealed interface KomunikatWysylki {
    val tekst: String

    data class Sukces(override val tekst: String) : KomunikatWysylki
    data class Blad(override val tekst: String) : KomunikatWysylki
}

/**
 * ViewModel alertów (ntfy.sh) z obsługą offline-first (Room DB):
 * lista w zakładkach Alerty i Budynki oraz wysyłka zgłoszenia z zakładki Zgłoś.
 *
 * Etap 6 (zadanie 7.6): decyzja o powiadomieniu lokalnym zapada tutaj, w warstwie stanu:
 *  1. udana wysyłka własnego zgłoszenia → potwierdzenie,
 *  2. nowy pilny alert (priorytet 5) dotyczący moich budynków lub całego kampusu → alert ewakuacyjny.
 *
 * Etap 7: „moje budynki”, informacja o danych z pamięci (offline) i czasie ostatniej synchronizacji,
 * retencja – w bazie zostają tylko alerty z ostatniego pobrania (okno 12 h).
 */
class AlertyViewModel(
    private val api: AlertyApi,
    private val db: AppDatabase? = null,
    pobierzOdRazu: Boolean = true,
    private val powiadomienia: Powiadomienia? = null,
    private val ustawienia: Ustawienia? = null,
    private val zegar: () -> Long = { Clock.System.now().toEpochMilliseconds() }
) : ViewModelListy<Alert>() {

    /** Stan przełącznika „Powiadomienia alarmowe” (DataStore). */
    val powiadomieniaWlaczone: StateFlow<Boolean> =
        (ustawienia?.powiadomieniaWlaczone ?: flowOf(false))
            .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** Budynki wybrane przez użytkownika (gwiazdka w zakładce Budynki). */
    val mojeBudynki: StateFlow<Set<String>> =
        (ustawienia?.mojeBudynki ?: flowOf(emptySet()))
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    /** Czas ostatniego udanego pobrania z sieci (ms) – null, gdy jeszcze nigdy się nie udało. */
    private val _ostatniaSynchronizacja = MutableStateFlow<Long?>(null)
    val ostatniaSynchronizacja: StateFlow<Long?> = _ostatniaSynchronizacja.asStateFlow()

    /** true – sieć zawiodła i lista pochodzi z bazy (może być nieaktualna). */
    private val _zPamieci = MutableStateFlow(false)
    val zPamieci: StateFlow<Boolean> = _zPamieci.asStateFlow()

    /** Identyfikatory alertów znanych po ostatnim pobraniu z sieci (null = jeszcze nie pobrano). */
    private var znaneId: Set<String>? = null

    /** Alerty wysłane z tego urządzenia – nie powiadamiamy o własnych zgłoszeniach dwa razy. */
    private val wlasneId = mutableSetOf<String>()

    private val _wysylanie = MutableStateFlow(false)
    val wysylanie: StateFlow<Boolean> = _wysylanie.asStateFlow()

    private val _komunikat = MutableStateFlow<KomunikatWysylki?>(null)
    val komunikat: StateFlow<KomunikatWysylki?> = _komunikat.asStateFlow()

    override suspend fun pobierz(): List<Alert> {
        if (_ostatniaSynchronizacja.value == null) {
            _ostatniaSynchronizacja.value = ustawienia?.ostatniaSynchronizacja?.first()
        }
        return try {
            val zSieci = api.pobierzAlerty()
            // Retencja: baza trzyma tylko bieżące okno alertów, starsze (z danymi zgłaszających) są usuwane.
            db?.alertDao()?.zastap(zSieci.map { AlertEntity.fromDomain(it) })
            val teraz = zegar()
            _ostatniaSynchronizacja.value = teraz
            ustawienia?.zapiszSynchronizacje(teraz)
            _zPamieci.value = false
            powiadomOPilnych(zSieci)
            zSieci
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val lokalne = db?.alertDao()?.getAll()
            if (!lokalne.isNullOrEmpty()) {
                _zPamieci.value = true
                lokalne.map { it.toDomain() }
            } else {
                throw e
            }
        }
    }

    /**
     * Wysyła alert (POST). Ponowne kliknięcie w trakcie wysyłania jest ignorowane.
     * [poWyslaniu] wykonuje się raz, tylko po udanej wysyłce (także gdy ekran został w tym czasie obrócony).
     */
    fun wyslij(alert: NowyAlert, poWyslaniu: () -> Unit = {}) {
        if (_wysylanie.value) return
        _wysylanie.value = true
        _komunikat.value = null
        viewModelScope.launch {
            try {
                val wyslany = api.wyslijAlert(alert)
                wlasneId += wyslany.id
                poWyslaniu()
                _komunikat.value = KomunikatWysylki.Sukces("Zgłoszenie wysłane: „${alert.tytul}”.")
                if (czyPowiadamiac()) {
                    // Tytuł zbudowany z wybranej kategorii i budynku z listy – bez danych osobowych.
                    powiadomienia?.pokaz(
                        tytul = "Zgłoszenie wysłane",
                        tresc = "Zgłoszenie „${alert.tytul}” zostało przekazane.",
                        rodzaj = RodzajPowiadomienia.POTWIERDZENIE_ZGLOSZENIA
                    )
                }
                odswiez()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                println("SIEC [AlertyViewModel]: błąd wysyłki ${e::class.simpleName}: ${e.message}")
                _komunikat.value = KomunikatWysylki.Blad("Nie wysłano zgłoszenia. ${opiszBlad(e)}")
            } finally {
                _wysylanie.value = false
            }
        }
    }

    /** Zmiana przełącznika – wywoływana po decyzji użytkownika w oknie zgody (lub przy wyłączaniu). */
    fun ustawPowiadomienia(wlaczone: Boolean) {
        viewModelScope.launch { ustawienia?.ustawPowiadomienia(wlaczone) }
    }

    /** Gwiazdka przy budynku – dodaje go do „moich budynków” albo usuwa. */
    fun przelaczBudynek(kod: String) {
        viewModelScope.launch { ustawienia?.przelaczBudynek(kod) }
    }

    /**
     * „Usuń moje dane”: przerywa trwające odświeżanie (żeby nie zapisało danych z powrotem),
     * czyści bazę alertów i dane w DataStore, a lista na ekranie staje się pusta do następnego odświeżenia.
     */
    fun usunDaneUzytkownika() {
        przerwijIUstaw(StanEkranu.Pusto)
        _ostatniaSynchronizacja.value = null
        _zPamieci.value = false
        viewModelScope.launch {
            db?.alertDao()?.clearAll()
            ustawienia?.usunDaneUzytkownika()
        }
    }

    private suspend fun czyPowiadamiac(): Boolean =
        powiadomienia != null && ustawienia?.powiadomieniaWlaczone?.first() == true

    /**
     * Powiadamia o pilnych alertach dotyczących użytkownika, których nie było przy poprzednim pobraniu.
     * Pierwsze pobranie (start aplikacji) tylko zapamiętuje listę – bez zalewu powiadomień.
     */
    private suspend fun powiadomOPilnych(alerty: List<Alert>) {
        // Odczyty z DataStore najpierw – dalej nie ma już punktów zawieszenia, więc anulowanie
        // odświeżania nie może „zgubić” alertu oznaczonego już jako znany.
        val wlaczone = czyPowiadamiac()
        val moje = ustawienia?.mojeBudynki?.first() ?: emptySet()
        val poprzednie = znaneId
        znaneId = alerty.map { it.id }.toSet()
        // Pierwsze pobranie oraz trwająca wysyłka własnego zgłoszenia – bez powiadomień.
        if (poprzednie == null || !wlaczone || _wysylanie.value) return
        val nowePilne = alerty.filter {
            it.priorytet == PriorytetAlertu.PILNY && it.id !in poprzednie && it.id !in wlasneId && it.dotyczy(moje)
        }
        if (nowePilne.isEmpty()) return
        // Stały tekst + nazwa budynku z wbudowanej listy: tytuł alertu z publicznego tematu ntfy może
        // wpisać każdy (także dane osobowe), a powiadomienie jest widoczne na ekranie blokady.
        val tresc = if (nowePilne.size == 1) {
            "${opisMiejscaDlaPowiadomienia(nowePilne.first())} Otwórz aplikację, aby zobaczyć szczegóły."
        } else {
            "Nowe pilne alerty w okolicy: ${nowePilne.size}. Otwórz aplikację, aby zobaczyć szczegóły."
        }
        // Tytuł z wbudowanej nazwy kategorii (pilna awaria to nie ewakuacja)
        val kategorie = nowePilne.map { it.kategoria() }.distinct()
        val tytul = if (kategorie.size == 1) "Pilny alert: ${kategorie.first().nazwa}" else "Pilne alerty na kampusie"
        powiadomienia?.pokaz(
            tytul = tytul,
            tresc = tresc,
            rodzaj = RodzajPowiadomienia.ALERT_EWAKUACYJNY,
            opoznienieSek = 1
        )
    }

    private fun opisMiejscaDlaPowiadomienia(alert: Alert): String {
        val kody = alert.kodyBudynkow()
        if (KOD_KAMPUS in kody) return "Dotyczy całego kampusu."
        // Tylko nazwy z wbudowanej listy – nieznany kod (dowolny tekst z tagu) nie trafia na ekran blokady.
        val nazwy = kody.mapNotNull { znajdzBudynek(it)?.nazwa }
        return if (nazwy.isEmpty()) "Nowy pilny alert w okolicy." else "Dotyczy: ${nazwy.joinToString(", ")}."
    }

    fun wyczyscKomunikat() {
        _komunikat.value = null
    }

    init {
        if (pobierzOdRazu) odswiez()
    }
}
