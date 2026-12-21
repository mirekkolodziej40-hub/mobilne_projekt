package pl.uczelnia.projekt.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.uczelnia.projekt.data.db.AppDatabase
import pl.uczelnia.projekt.data.db.BudynekEntity
import pl.uczelnia.projekt.data.db.IncydentEntity

class DbIncydentRepository(
    private val db: AppDatabase,
    private val scope: CoroutineScope
) : IncydentRepository {

    override val incydenty: StateFlow<List<Incydent>> =
        db.incydentDao().observeAll()
            .map { list -> list.map { it.toDomain() } }
            .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    override fun dodaj(tytul: String, lokalizacja: String, opis: String, priorytet: Priorytet) {
        scope.launch(Dispatchers.IO) {
            val budynekId = getOrCreateBudynek(lokalizacja)
            db.incydentDao().insert(
                IncydentEntity(
                    tytul = tytul,
                    opis = opis,
                    priorytet = priorytet,
                    budynekId = budynekId
                )
            )
        }
    }

    override fun zapisz(incydent: Incydent) {
        scope.launch(Dispatchers.IO) {
            // copy() z wiersza w bazie: pola spoza modelu domenowego (np. rozwiazany) zostają bez zmian
            val entity = db.incydentDao().findById(incydent.id) ?: return@launch
            val budynekId = getOrCreateBudynek(incydent.lokalizacja)
            db.incydentDao().update(
                entity.copy(
                    tytul = incydent.tytul,
                    opis = incydent.opis,
                    priorytet = incydent.priorytet,
                    ulubiony = incydent.ulubiony,
                    budynekId = budynekId
                )
            )
        }
    }

    override fun usun(id: Long) {
        scope.launch(Dispatchers.IO) {
            val entity = db.incydentDao().findById(id)
            if (entity != null) {
                db.incydentDao().delete(entity)
            }
        }
    }

    override fun przelaczUlubiony(id: Long) {
        scope.launch(Dispatchers.IO) {
            val entity = db.incydentDao().findById(id)
            if (entity != null) {
                db.incydentDao().update(entity.copy(ulubiony = !entity.ulubiony))
            }
        }
    }

    override fun znajdz(id: Long): Incydent? {
        return incydenty.value.firstOrNull { it.id == id }
    }

    override fun usunWszystko() {
        scope.launch(Dispatchers.IO) {
            db.incydentDao().clearAll()
            db.budynekDao().clearAll()
        }
    }

    private suspend fun getOrCreateBudynek(nazwa: String): Long? {
        if (nazwa.isBlank()) return null
        val existing = db.budynekDao().findByNazwa(nazwa)
        if (existing != null) return existing.id
        return db.budynekDao().insert(BudynekEntity(nazwa = nazwa))
    }
}
