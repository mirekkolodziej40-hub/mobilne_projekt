package pl.uczelnia.projekt

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable

@Composable
actual fun ObslugaWstecz(onWstecz: () -> Unit) = BackHandler(onBack = onWstecz)
