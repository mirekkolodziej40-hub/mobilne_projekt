package pl.uczelnia.projekt

import androidx.compose.runtime.Composable
import platform.Foundation.NSURL
import platform.UIKit.UIApplication

@Composable
actual fun rememberZadzwon(): (numer: String) -> Unit {
    return { numer ->
        NSURL.URLWithString("tel:$numer")?.let { url ->
            UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any>(), completionHandler = null)
        }
    }
}
