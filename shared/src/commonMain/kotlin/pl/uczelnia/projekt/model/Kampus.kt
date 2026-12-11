package pl.uczelnia.projekt.model

/** Rodzaj obiektu – filtr w zakładce Budynki. */
enum class RodzajBudynku(val opis: String) {
    WYDZIAL("Wydziały"),
    AKADEMIK("Akademiki"),
    INNE("Inne")
}

/** Budynek lub teren kampusu, do którego może być skierowany alert. */
data class Budynek(
    val kod: String,
    val nazwa: String,
    val adres: String,
    val rodzaj: RodzajBudynku
)

/** Kod oznaczający alert dla całego kampusu (wszyscy użytkownicy). */
const val KOD_KAMPUS = "KAMPUS"

/**
 * Budynki Politechniki Lubelskiej wg oficjalnej mapy kampusu
 * (https://rekrutacja.pollub.pl/poznaj-kampus/, stan: grudzień 2026).
 */
val BUDYNKI: List<Budynek> = listOf(
    Budynek("WM", "Wydział Mechaniczny", "ul. Nadbystrzycka 36", RodzajBudynku.WYDZIAL),
    Budynek("ASPPECT", "Asppect", "ul. Nadbystrzycka 36 A", RodzajBudynku.INNE),
    Budynek("CS", "Centrum Sportowe", "ul. Nadbystrzycka 36 B", RodzajBudynku.INNE),
    Budynek("CIZT", "Centrum Innowacji i Zaawansowanych Technologii (Rdzewiak)", "ul. Nadbystrzycka 36 C", RodzajBudynku.INNE),
    Budynek("WZ", "Wydział Zarządzania", "ul. Nadbystrzycka 38", RodzajBudynku.WYDZIAL),
    Budynek("WMIT", "Wydział Matematyki i Informatyki Technicznej", "ul. Nadbystrzycka 38", RodzajBudynku.WYDZIAL),
    Budynek("WEII", "Wydział Elektrotechniki i Informatyki", "ul. Nadbystrzycka 38 A", RodzajBudynku.WYDZIAL),
    Budynek("CENTECH", "CEN-TECH", "ul. Nadbystrzycka 38 B", RodzajBudynku.INNE),
    Budynek("REKTORAT", "Rektorat", "ul. Nadbystrzycka 38 D", RodzajBudynku.INNE),
    Budynek("WBIA", "Wydział Budownictwa i Architektury", "ul. Nadbystrzycka 40", RodzajBudynku.WYDZIAL),
    Budynek("WISE", "Wydział Inżynierii Środowiska i Energetyki", "ul. Nadbystrzycka 40 B", RodzajBudynku.WYDZIAL),
    Budynek("STOLOWKA", "Stołówka", "kampus, ul. Nadbystrzycka", RodzajBudynku.INNE),
    Budynek("SPICHLERZ", "Spichlerz", "kampus, ul. Nadbystrzycka", RodzajBudynku.INNE),
    Budynek("DS", "Domy studenckie", "kampus, ul. Nadbystrzycka", RodzajBudynku.AKADEMIK),
    Budynek("TEREN", "Teren otwarty (tereny zielone, siłownia zewnętrzna, boiska)", "kampus", RodzajBudynku.INNE)
)

fun znajdzBudynek(kod: String): Budynek? = BUDYNKI.firstOrNull { it.kod == kod }

/** Nazwa miejsca do wyświetlenia: budynek, „Cały kampus” albo surowy kod (nieznany budynek). */
fun nazwaMiejsca(kod: String): String =
    if (kod == KOD_KAMPUS) "Cały kampus" else znajdzBudynek(kod)?.nazwa ?: kod

/** Kontakt alarmowy w zakładce Pomoc. */
data class KontaktAlarmowy(val nazwa: String, val numer: String, val opis: String)

/** Źródło: https://pollub.pl/bezpieczenstwo/straz-akademicka (dyżur całodobowy). */
val STRAZ_AKADEMICKA = KontaktAlarmowy(
    nazwa = "Straż Akademicka PL",
    numer = "797477743",
    opis = "Dyżur całodobowy. Siedziba: budynek Rdzewiak (ul. Nadbystrzycka 36 C), drzwi na prawo od głównego wejścia."
)

val NUMER_ALARMOWY = KontaktAlarmowy(
    nazwa = "Numer alarmowy",
    numer = "112",
    opis = "Zagrożenie życia lub zdrowia, pożar, przestępstwo."
)

/** „797477743” → „797 477 743” (czytelniej i lepiej odczytywane przez czytnik ekranu). */
fun formatujNumer(numer: String): String = numer.chunked(3).joinToString(" ")
