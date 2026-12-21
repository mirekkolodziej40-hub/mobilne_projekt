package pl.uczelnia.projekt

import androidx.compose.runtime.Composable

/** Systemowy przycisk / gest Wstecz na Androidzie. Na iOS nie ma odpowiednika – wraca strzałka w nagłówku. */
@Composable
expect fun ObslugaWstecz(onWstecz: () -> Unit)
