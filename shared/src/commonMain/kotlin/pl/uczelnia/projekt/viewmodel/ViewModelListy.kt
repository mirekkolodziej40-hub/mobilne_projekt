package pl.uczelnia.projekt.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import pl.uczelnia.projekt.network.opiszBlad

/**
 * Wspólna logika ViewModelu listy pobieranej z sieci: stan jako StateFlow,
 * odświeżanie, obsługa błędów. Podklasy wywołują `odswiez()` w swoim `init`
 * (po inicjalizacji własnych pól), więc dane są pobierane raz przy utworzeniu –
 * ViewModel przeżywa obrót ekranu, więc obrót nie powoduje ponownego zapytania.
 */
abstract class ViewModelListy<T> : ViewModel() {

    private val _stan = MutableStateFlow<StanEkranu<T>>(StanEkranu.Ladowanie)
    val stan: StateFlow<StanEkranu<T>> = _stan.asStateFlow()

    private var zadanie: Job? = null

    /** Właściwe pobranie danych (wywołanie API). */
    protected abstract suspend fun pobierz(): List<T>

    /** Pobiera dane ponownie; poprzednie trwające żądanie jest anulowane. */
    fun odswiez() {
        zadanie?.cancel()
        // Stan „ładowanie” ustawiany od razu; przy odświeżaniu lista zostaje widoczna
        val poprzedni = _stan.value
        _stan.value = if (poprzedni is StanEkranu.Dane) poprzedni.copy(odswiezanie = true) else StanEkranu.Ladowanie
        zadanie = viewModelScope.launch {
            try {
                val dane = pobierz()
                _stan.value = if (dane.isEmpty()) StanEkranu.Pusto else StanEkranu.Dane(dane)
            } catch (e: CancellationException) {
                // Anulowanie (np. zamknięcie ekranu, nowe odświeżenie) nie jest błędem – przekazujemy dalej
                throw e
            } catch (e: Exception) {
                println("SIEC [${this@ViewModelListy::class.simpleName}]: błąd ${e::class.simpleName}: ${e.message}")
                _stan.value = StanEkranu.Blad(opiszBlad(e))
            }
        }
    }

    /** Przerywa trwające pobieranie i ustawia stan (np. po usunięciu danych). */
    protected fun przerwijIUstaw(nowy: StanEkranu<T>) {
        zadanie?.cancel()
        zadanie = null
        _stan.value = nowy
    }

    /** Ponowienie po błędzie (przycisk „Spróbuj ponownie”). */
    fun ponow() = odswiez()
}
