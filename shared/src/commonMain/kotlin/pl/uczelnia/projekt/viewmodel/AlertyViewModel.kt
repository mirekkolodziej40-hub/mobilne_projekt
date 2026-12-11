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
import pl.uczelnia.projekt.model.NowyAlert
import pl.uczelnia.projekt.model.PriorytetAlertu
import pl.uczelnia.projekt.network.AlertyApi
import pl.uczelnia.projekt.network.opiszBlad

/** Wynik wysyłki zgłoszenia – pokazywany pod formularzem, czyszczony po edycji pól. */
sealed interface KomunikatWysylki {
    val tekst: String

    data class Sukces(override val tekst: String) : KomunikatWysylki
    data class Blad(override val tekst: String) : KomunikatWysylki
}

/**
 * ViewModel alertów (ntfy.sh) z obsługą offline-first (Room DB):
 * lista w zakładce Alerty oraz wysyłka zgłoszenia z Profilu.
 *
 * Etap 6 (zadanie 7.6): to tutaj – w warstwie stanu, a nie w funkcji komponowalnej – zapada decyzja
 * o wysłaniu powiadomienia lokalnego. Zdarzenia:
 *  1. udana wysyłka własnego zgłoszenia → potwierdzenie,
 *  2. nowy pilny alert (priorytet 5) po odświeżeniu listy → alert ewakuacyjny.
 */
class AlertyViewModel(
    private val api: AlertyApi,
    private val db: AppDatabase? = null,
    pobierzOdRazu: Boolean = true,
    private val powiadomienia: Powiadomienia? = null,
    private val ustawienia: Ustawienia? = null
) : ViewModelListy<Alert>() {

    /** Stan przełącznika „Powiadomienia alarmowe” (DataStore). */
    val powiadomieniaWlaczone: StateFlow<Boolean> =
        (ustawienia?.powiadomieniaWlaczone ?: flowOf(false))
            .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** Identyfikatory alertów znanych po ostatnim pobraniu z sieci (null = jeszcze nie pobrano). */
    private var znaneId: Set<String>? = null

    /** Alerty wysłane z tego urządzenia – nie powiadamiamy o własnych zgłoszeniach dwa razy. */
    private val wlasneId = mutableSetOf<String>()

    private val _wysylanie = MutableStateFlow(false)
    val wysylanie: StateFlow<Boolean> = _wysylanie.asStateFlow()

    private val _komunikat = MutableStateFlow<KomunikatWysylki?>(null)
    val komunikat: StateFlow<KomunikatWysylki?> = _komunikat.asStateFlow()

    override suspend fun pobierz(): List<Alert> {
        return try {
            val zSieci = api.pobierzAlerty()
            db?.alertDao()?.insertAll(zSieci.map { AlertEntity.fromDomain(it) })
            powiadomOPilnych(zSieci)
            zSieci
        } catch (e: Exception) {
            val lokalne = db?.alertDao()?.getAll()
            if (!lokalne.isNullOrEmpty()) {
                lokalne.map { it.toDomain() }
            } else {
                throw e
            }
        }
    }

    /** Wysyła alert (POST). Ponowne kliknięcie w trakcie wysyłania jest ignorowane. */
    fun wyslij(alert: NowyAlert) {
        if (_wysylanie.value) return
        _wysylanie.value = true
        _komunikat.value = null
        viewModelScope.launch {
            try {
                val wyslany = api.wyslijAlert(alert)
                wlasneId += wyslany.id
                _komunikat.value = KomunikatWysylki.Sukces("Zgłoszenie wysłane jako alert „${alert.tytul}”.")
                if (czyPowiadamiac()) {
                    // Tylko typ zgłoszenia – bez imienia i liczby osób (treść widoczna na ekranie blokady).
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

    private suspend fun czyPowiadamiac(): Boolean =
        powiadomienia != null && ustawienia?.powiadomieniaWlaczone?.first() == true

    /**
     * Powiadamia o pilnych alertach, których nie było przy poprzednim pobraniu.
     * Pierwsze pobranie (start aplikacji) tylko zapamiętuje listę – bez zalewu powiadomień.
     */
    private suspend fun powiadomOPilnych(alerty: List<Alert>) {
        // Ustawienie czytamy najpierw – dalej nie ma już punktów zawieszenia, więc anulowanie
        // odświeżania nie może „zgubić” alertu oznaczonego już jako znany.
        val wlaczone = czyPowiadamiac()
        val poprzednie = znaneId
        znaneId = alerty.map { it.id }.toSet()
        // Pierwsze pobranie oraz trwająca wysyłka własnego zgłoszenia – bez powiadomień.
        if (poprzednie == null || !wlaczone || _wysylanie.value) return
        val nowePilne = alerty.filter {
            it.priorytet == PriorytetAlertu.PILNY && it.id !in poprzednie && it.id !in wlasneId
        }
        if (nowePilne.isEmpty()) return
        // Stały tekst: tytuł alertu z publicznego tematu ntfy może wpisać każdy (także dane osobowe),
        // a powiadomienie jest widoczne na ekranie blokady. Szczegóły – dopiero w aplikacji.
        val tresc = if (nowePilne.size == 1) {
            "Nowy pilny alert w okolicy. Otwórz aplikację, aby zobaczyć szczegóły."
        } else {
            "Nowe pilne alerty w okolicy: ${nowePilne.size}. Otwórz aplikację, aby zobaczyć szczegóły."
        }
        powiadomienia?.pokaz(
            tytul = "Pilny alert ewakuacyjny",
            tresc = tresc,
            rodzaj = RodzajPowiadomienia.ALERT_EWAKUACYJNY,
            opoznienieSek = 1
        )
    }

    fun wyczyscKomunikat() {
        _komunikat.value = null
    }

    init {
        if (pobierzOdRazu) odswiez()
    }
}
