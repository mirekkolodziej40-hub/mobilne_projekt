package pl.uczelnia.projekt.viewmodel

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import pl.uczelnia.projekt.data.db.AlertEntity
import pl.uczelnia.projekt.data.db.AppDatabase
import pl.uczelnia.projekt.model.Alert
import pl.uczelnia.projekt.model.NowyAlert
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
 */
class AlertyViewModel(
    private val api: AlertyApi,
    private val db: AppDatabase? = null,
    pobierzOdRazu: Boolean = true
) : ViewModelListy<Alert>() {

    private val _wysylanie = MutableStateFlow(false)
    val wysylanie: StateFlow<Boolean> = _wysylanie.asStateFlow()

    private val _komunikat = MutableStateFlow<KomunikatWysylki?>(null)
    val komunikat: StateFlow<KomunikatWysylki?> = _komunikat.asStateFlow()

    override suspend fun pobierz(): List<Alert> {
        return try {
            val zSieci = api.pobierzAlerty()
            db?.alertDao()?.insertAll(zSieci.map { AlertEntity.fromDomain(it) })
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
                api.wyslijAlert(alert)
                _komunikat.value = KomunikatWysylki.Sukces("Zgłoszenie wysłane jako alert „${alert.tytul}”.")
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

    fun wyczyscKomunikat() {
        _komunikat.value = null
    }

    init {
        if (pobierzOdRazu) odswiez()
    }
}
