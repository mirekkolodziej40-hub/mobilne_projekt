package pl.uczelnia.projekt

import androidx.compose.ui.window.ComposeUIViewController

// Etap 6: zależności platformowe (baza, DataStore, powiadomienia) tworzone raz na kontroler.
fun MainViewController() = ComposeUIViewController {
    App(androidx.compose.runtime.remember { zaleznosciIos() })
}
