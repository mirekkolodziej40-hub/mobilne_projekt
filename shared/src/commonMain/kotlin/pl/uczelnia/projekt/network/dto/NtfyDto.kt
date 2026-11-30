package pl.uczelnia.projekt.network.dto

import kotlinx.serialization.Serializable

/**
 * Jedno zdarzenie z ntfy.sh (linia NDJSON z `GET /{topic}/json?poll=1`
 * lub odpowiedź na publikację). Pola opcjonalne mają wartości domyślne.
 */
@Serializable
data class NtfyWiadomoscDto(
    val id: String = "",
    val time: Long = 0L,
    val event: String = "",
    val topic: String = "",
    val message: String? = null,
    val title: String? = null,
    val priority: Int? = null,
    val tags: List<String>? = null
)

/** Treść żądania publikacji w formacie JSON (`POST https://ntfy.sh/`). */
@Serializable
data class NtfyPublikacjaDto(
    val topic: String,
    val title: String,
    val message: String,
    val priority: Int = 3,
    val tags: List<String> = emptyList()
)
