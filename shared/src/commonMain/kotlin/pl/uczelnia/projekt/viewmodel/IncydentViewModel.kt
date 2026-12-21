package pl.uczelnia.projekt.viewmodel

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.StateFlow
import pl.uczelnia.projekt.data.Incydent
import pl.uczelnia.projekt.data.IncydentRepository
import pl.uczelnia.projekt.data.Priorytet
import pl.uczelnia.projekt.model.Zgloszenie
import pl.uczelnia.projekt.model.nazwaMiejsca

/**
 * „Moje zgłoszenia” w zakładce Zgłoś: zapis lokalny (CRUD), pośrednik między UI a repozytorium.
 * Zmiany na tej liście nie wpływają na alerty opublikowane już w ntfy.
 */
class IncydentViewModel(private val repozytorium: IncydentRepository) : ViewModel() {
    val incydenty: StateFlow<List<Incydent>> = repozytorium.incydenty

    fun znajdz(id: Long): Incydent? = repozytorium.znajdz(id)

    /** Zapisuje nowy (id == null) lub edytowany element. Zwraca false, gdy dane są niepoprawne. */
    fun zapisz(id: Long?, tytul: String, lokalizacja: String, opis: String, priorytet: Priorytet): Boolean {
        if (tytul.isBlank()) return false
        val istniejacy = id?.let { repozytorium.znajdz(it) }
        if (istniejacy != null) {
            repozytorium.zapisz(
                istniejacy.copy(
                    tytul = tytul.trim(), lokalizacja = lokalizacja.trim(),
                    opis = opis.trim(), priorytet = priorytet
                )
            )
        } else {
            repozytorium.dodaj(tytul.trim(), lokalizacja.trim(), opis.trim(), priorytet)
        }
        return true
    }

    /** Kopia zgłoszenia wysłanego z formularza – trafia na listę po udanej wysyłce. */
    fun zapiszWyslane(z: Zgloszenie) {
        val kategoria = z.kategoria ?: return
        val kod = z.kodBudynku ?: return
        repozytorium.dodaj(
            tytul = kategoria.nazwa,
            lokalizacja = nazwaMiejsca(kod),
            opis = listOf("Liczba osób: ${z.liczbaOsob.trim()}", z.opis.trim()).filter { it.isNotEmpty() }.joinToString("\n"),
            priorytet = if (z.pilne) Priorytet.WYSOKI else Priorytet.SREDNI
        )
    }

    fun usun(id: Long) = repozytorium.usun(id)
    fun przelaczUlubiony(id: Long) = repozytorium.przelaczUlubiony(id)
    fun usunWszystko() = repozytorium.usunWszystko()
}
