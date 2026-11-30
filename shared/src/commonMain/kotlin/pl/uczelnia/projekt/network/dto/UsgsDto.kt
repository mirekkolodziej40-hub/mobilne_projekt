package pl.uczelnia.projekt.network.dto

import kotlinx.serialization.Serializable

/** Odpowiedź GeoJSON z USGS (`/fdsnws/event/1/query?format=geojson`). Używamy tylko potrzebnych pól. */
@Serializable
data class UsgsOdpowiedzDto(
    val features: List<UsgsZdarzenieDto> = emptyList()
)

@Serializable
data class UsgsZdarzenieDto(
    val id: String = "",
    val properties: UsgsWlasciwosciDto = UsgsWlasciwosciDto(),
    val geometry: UsgsGeometriaDto? = null
)

@Serializable
data class UsgsWlasciwosciDto(
    val mag: Double? = null,
    val place: String? = null,
    /** Czas zdarzenia w milisekundach od epoki Unix. */
    val time: Long? = null,
    val url: String? = null,
    val tsunami: Int? = null,
    /** Poziom alarmu PAGER: green / yellow / orange / red albo null. */
    val alert: String? = null
)

@Serializable
data class UsgsGeometriaDto(
    /** [długość, szerokość, głębokość w km]. */
    val coordinates: List<Double> = emptyList()
)
