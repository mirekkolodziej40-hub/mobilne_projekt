package pl.uczelnia.projekt.viewmodel

import pl.uczelnia.projekt.model.TrzesienieZiemi
import pl.uczelnia.projekt.network.TrzesieniaApi

/** ViewModel ekranu Start – ostatnie trzęsienia ziemi z USGS. */
class TrzesieniaViewModel(
    private val api: TrzesieniaApi,
    pobierzOdRazu: Boolean = true
) : ViewModelListy<TrzesienieZiemi>() {
    override suspend fun pobierz(): List<TrzesienieZiemi> = api.pobierzTrzesienia()

    init {
        if (pobierzOdRazu) odswiez()
    }
}
