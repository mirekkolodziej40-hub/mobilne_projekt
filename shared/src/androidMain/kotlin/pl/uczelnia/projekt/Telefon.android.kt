package pl.uczelnia.projekt

import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun rememberZadzwon(): (numer: String) -> Unit {
    val context = LocalContext.current
    return { numer ->
        val intencja = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$numer"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        // Urządzenie bez aplikacji telefonu (np. tablet) – nic nie robimy zamiast awarii.
        runCatching { context.startActivity(intencja) }
    }
}
