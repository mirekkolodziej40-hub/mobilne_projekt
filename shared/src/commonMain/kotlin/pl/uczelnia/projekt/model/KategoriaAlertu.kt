package pl.uczelnia.projekt.model

/**
 * Kategoria alertu z krótką akcją („co robić”) i instrukcją postępowania.
 * Instrukcje są wbudowane w aplikację, więc działają bez internetu.
 */
enum class KategoriaAlertu(
    val nazwa: String,
    val akcja: String,
    val instrukcja: List<String>
) {
    EWAKUACJA(
        "Ewakuacja",
        "Opuść budynek najbliższym wyjściem ewakuacyjnym.",
        listOf(
            "Przerwij pracę i zachowaj spokój.",
            "Wyjdź najbliższym oznakowanym wyjściem ewakuacyjnym. Nie korzystaj z wind.",
            "Pomóż osobom, które potrzebują wsparcia, jeśli możesz to zrobić bezpiecznie.",
            "Udaj się do punktu zbiórki i nie wracaj do budynku bez zgody służb.",
            "Stosuj się do poleceń Straży Akademickiej i prowadzących zajęcia."
        )
    ),
    POZAR(
        "Pożar",
        "Opuść zagrożony obszar i zadzwoń pod 112.",
        listOf(
            "Zaalarmuj osoby w pobliżu i zadzwoń pod 112.",
            "Opuść budynek, nie korzystaj z wind. Zamykaj za sobą drzwi.",
            "W zadymieniu poruszaj się nisko przy podłodze.",
            "Gaś pożar tylko w jego zarodku i tylko jeśli to bezpieczne.",
            "Powiadom Straż Akademicką o miejscu pożaru."
        )
    ),
    ZAGROZENIE_CHEMICZNE(
        "Zagrożenie chemiczne",
        "Oddal się od miejsca zdarzenia i nie dotykaj substancji.",
        listOf(
            "Nie dotykaj substancji i nie wdychaj oparów.",
            "Opuść pomieszczenie, zamknij drzwi, nie wracaj po rzeczy.",
            "Odejdź w kierunku przeciwnym do wiatru, jeśli jesteś na zewnątrz.",
            "Zadzwoń pod 112 i powiadom Straż Akademicką.",
            "Osoby narażone na kontakt z substancją niech czekają na pomoc w bezpiecznym miejscu."
        )
    ),
    AWARIA(
        "Awaria",
        "Zachowaj spokój i stosuj się do komunikatów uczelni.",
        listOf(
            "Przy braku prądu nie korzystaj z wind i używaj oświetlenia awaryjnego.",
            "Przy awarii wody lub ogrzewania postępuj zgodnie z komunikatami uczelni.",
            "Zgłoś awarię przez aplikację lub Straży Akademickiej.",
            "Nie próbuj samodzielnie naprawiać instalacji."
        )
    ),
    ZAMKNIECIE_BUDYNKU(
        "Zamknięcie budynku",
        "Nie wchodź do budynku do odwołania komunikatu.",
        listOf(
            "Nie wchodź do zamkniętego budynku.",
            "Sprawdź komunikaty uczelni o zajęciach zastępczych.",
            "Jeśli jesteś w środku, opuść budynek zgodnie z poleceniami obsługi."
        )
    ),
    INNE(
        "Inne zagrożenie",
        "Zachowaj ostrożność i w razie potrzeby zadzwoń do Straży Akademickiej.",
        listOf(
            "Oceń, czy jesteś bezpieczny/a. Jeśli nie, oddal się od zagrożenia.",
            "W razie zagrożenia życia zadzwoń pod 112.",
            "Powiadom Straż Akademicką."
        )
    );

    companion object {
        fun zKodu(kod: String?): KategoriaAlertu? = entries.firstOrNull { it.name == kod }
    }
}
