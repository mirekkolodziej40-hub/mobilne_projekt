package pl.uczelnia.projekt

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Place
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Pięć zakładek dolnego paska (wymóg z Laboratorium 2). Etap 7: każda zakładka ma jedno zadanie –
 * Alerty (start), Budynki (wyszukiwanie + moje budynki), Zgłoś, Pomoc (telefony + instrukcje), Profil.
 */
sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Alerty : Screen("alerty", "Alerty", Icons.Default.Notifications)
    object Budynki : Screen("budynki", "Budynki", Icons.Default.Place)
    object Zglos : Screen("zglos", "Zgłoś", Icons.Default.AddCircle)
    object Pomoc : Screen("pomoc", "Pomoc", Icons.Default.Phone)
    object Profil : Screen("profil", "Profil", Icons.Default.Person)

    companion object {
        val wszystkie: List<Screen> get() = listOf(Alerty, Budynki, Zglos, Pomoc, Profil)

        fun fromRoute(route: String): Screen = wszystkie.firstOrNull { it.route == route } ?: Alerty
    }
}
