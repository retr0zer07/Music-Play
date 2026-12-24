package com.spheremusic.app.data

internal val defaultMusicStyles = listOf(
    "Pop",
    "Rock e indie",
    "Urbano",
    "Electrónica",
    "Latino",
    "Soul y jazz",
    "Clásica",
)

internal fun musicStyle(genre: String): String {
    val normalized = genre.split(';', '/', ',', '|')
        .map(String::trim)
        .firstOrNull(String::isNotBlank)
        .orEmpty()
        .lowercase()
    return when {
        listOf("metal", "punk", "grunge", "rock", "alternative", "indie").any(normalized::contains) -> "Rock e indie"
        listOf("hip hop", "hip-hop", "rap", "trap", "r&b", "urbano").any(normalized::contains) -> "Urbano"
        listOf("electronic", "edm", "house", "techno", "dance", "ambient").any(normalized::contains) -> "Electrónica"
        listOf("latin", "latino", "reggaeton", "salsa", "bachata", "cumbia").any(normalized::contains) -> "Latino"
        listOf("jazz", "blues", "soul", "funk").any(normalized::contains) -> "Soul y jazz"
        listOf("pop", "disco").any(normalized::contains) -> "Pop"
        listOf("classical", "clásica", "orchestra", "opera").any(normalized::contains) -> "Clásica"
        normalized.isNotBlank() && normalized != "<unknown>" -> normalized.replaceFirstChar(Char::uppercase)
        else -> "Sin clasificar"
    }
}
