package pl.uczelnia.projekt.network

import kotlinx.datetime.TimeZone
import pl.uczelnia.projekt.model.Alert
import pl.uczelnia.projekt.model.NowyAlert
import pl.uczelnia.projekt.model.PriorytetAlertu
import pl.uczelnia.projekt.model.TrzesienieZiemi
import pl.uczelnia.projekt.model.formatujDate
import pl.uczelnia.projekt.network.dto.NtfyPublikacjaDto
import pl.uczelnia.projekt.network.dto.NtfyWiadomoscDto
import pl.uczelnia.projekt.network.dto.UsgsZdarzenieDto
import kotlin.math.roundToInt

/** ntfy → model. `time` w ntfy jest w sekundach. */
fun NtfyWiadomoscDto.naModel(strefa: TimeZone = TimeZone.currentSystemDefault()): Alert = Alert(
    id = id,
    tytul = title?.takeIf { it.isNotBlank() } ?: "Alert bez tytułu",
    tresc = message.orEmpty(),
    czas = formatujDate(time * 1000, strefa),
    priorytet = PriorytetAlertu.zWartosci(priority),
    tagi = tags.orEmpty()
)

/** Model → żądanie publikacji ntfy. */
fun NowyAlert.naDto(temat: String): NtfyPublikacjaDto = NtfyPublikacjaDto(
    topic = temat,
    title = tytul,
    message = tresc,
    priority = priorytet.wartosc,
    tags = tagi
)

/** USGS → model. `time` w USGS jest w milisekundach. */
fun UsgsZdarzenieDto.naModel(strefa: TimeZone = TimeZone.currentSystemDefault()): TrzesienieZiemi {
    val p = properties
    return TrzesienieZiemi(
        id = id,
        miejsce = p.place?.takeIf { it.isNotBlank() } ?: "Nieznana lokalizacja",
        magnituda = p.mag?.let { "M ${zaokraglij1(it)}" } ?: "M ?",
        czas = p.time?.let { formatujDate(it, strefa) } ?: "brak daty",
        glebokoscKm = geometry?.coordinates?.getOrNull(2),
        poziomAlarmu = opisPoziomuAlarmu(p.alert),
        ostrzezenieTsunami = p.tsunami == 1,
        adres = p.url
    )
}

/** Poziom alarmu PAGER (USGS) po polsku. */
fun opisPoziomuAlarmu(alert: String?): String = when (alert?.lowercase()) {
    "green" -> "zielony"
    "yellow" -> "żółty"
    "orange" -> "pomarańczowy"
    "red" -> "czerwony"
    else -> "brak oceny"
}

/** Zaokrąglenie do 1 miejsca po przecinku bez String.format (niedostępny w commonMain). */
private fun zaokraglij1(x: Double): String {
    val dziesiate = (x * 10).roundToInt()
    val znak = if (dziesiate < 0) "-" else ""
    val abs = kotlin.math.abs(dziesiate)
    return "$znak${abs / 10}.${abs % 10}"
}
