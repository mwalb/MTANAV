package tz.mtanav

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.CanvasBasedWindow
import kotlinx.browser.localStorage
import tz.mtanav.model.AppLanguage
import tz.mtanav.model.MtanavLocale
import tz.mtanav.ui.map.LocationNavigator

external fun onWasmReady(onReady: () -> Unit)

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    try {
        val saved = localStorage.getItem("mtanav_lang")
        if (saved == "sw") MtanavLocale.current = AppLanguage.SW
        else if (saved == "en") MtanavLocale.current = AppLanguage.EN
    } catch (_: Throwable) {
        // Ignore storage restrictions
    }
    MtanavLocale.onLanguageChanged = { lang ->
        val code = if (lang == AppLanguage.SW) "sw" else "en"
        try {
            localStorage.setItem("mtanav_lang", code)
        } catch (_: Throwable) {
            // Ignore storage restrictions
        }
        try {
            val ui: dynamic = js("window.MtanavUI")
            if (ui != null && ui.setLang != null) {
                ui.setLang(code)
            }
        } catch (_: Throwable) {
            // Ignore if map UI not initialized
        }
    }
    onWasmReady {
        CanvasBasedWindow(title = "CAMPNAV", canvasElementId = "ComposeTarget") {
            App(locationNavigator = LocationNavigator())
        }
    }
}
