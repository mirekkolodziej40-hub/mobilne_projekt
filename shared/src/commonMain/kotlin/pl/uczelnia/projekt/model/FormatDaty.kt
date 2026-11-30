package pl.uczelnia.projekt.model

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** Formatuje czas (ms od epoki Unix) jako „dd.MM.yyyy HH:mm” w podanej strefie (działa na Androidzie i iOS). */
fun formatujDate(epokaMs: Long, strefa: TimeZone = TimeZone.currentSystemDefault()): String {
    val t = Instant.fromEpochMilliseconds(epokaMs).toLocalDateTime(strefa)
    fun Int.dwieCyfry() = toString().padStart(2, '0')
    return "${t.day.dwieCyfry()}.${t.month.ordinal.plus(1).dwieCyfry()}.${t.year} " +
        "${t.hour.dwieCyfry()}:${t.minute.dwieCyfry()}"
}
