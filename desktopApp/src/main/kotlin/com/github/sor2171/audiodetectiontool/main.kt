package com.github.sor2171.audiodetectiontool

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import audiodetectiontool.shared.generated.resources.Res
import audiodetectiontool.shared.generated.resources.app_name
import audiodetectiontool.shared.generated.resources.icon
import com.github.sor2171.audiodetectiontool.core.service.SettingsRepository
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import java.io.File

private fun resolveDesktopSettingsPath(): String {
    val osName = System.getProperty("os.name").orEmpty().lowercase()
    val userHome = System.getProperty("user.home") ?: "."
    val configDir = when {
        osName.contains("win") -> {
            val appData = System.getenv("APPDATA")
            if (!appData.isNullOrBlank()) File(appData, "ADT")
            else File(userHome, "AppData/Roaming/ADT")
        }
        osName.contains("mac") -> File(userHome, "Library/Application Support/ADT")
        else -> {
            val xdg = System.getenv("XDG_CONFIG_HOME")
            if (!xdg.isNullOrBlank()) File(xdg, "ADT")
            else File(userHome, ".config/ADT")
        }
    }
    if (!configDir.exists()) {
        configDir.mkdirs()
    }
    return File(configDir, SettingsRepository.DATA_STORE_FILE_NAME).absolutePath
}

fun main() {
    SettingsRepository.initialize(resolveDesktopSettingsPath())
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = stringResource(Res.string.app_name),
            state = rememberWindowState(width = 1100.dp, height = 800.dp),
            icon = painterResource(Res.drawable.icon)
        ) {
            App()
        }
    }
}