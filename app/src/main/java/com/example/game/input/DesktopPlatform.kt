package com.example.game.input

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.view.InputDevice

data class DesktopEnvironmentState(
    val isPcOrWindows: Boolean = false,
    val hasHardwareKeyboard: Boolean = false,
    val hasMousePointer: Boolean = false,
) {
    val isDesktopInputActive: Boolean
        get() = isPcOrWindows || (hasHardwareKeyboard && hasMousePointer)
}

object DesktopPlatform {
    private const val FEATURE_PLAY_GAMES_PC = "com.google.android.play.feature.HPE_EXPERIENCE"
    private const val FEATURE_PC = "android.hardware.type.pc"

    fun inspect(context: Context): DesktopEnvironmentState {
        val pm = context.packageManager
        val hasPcFeature = runCatching {
            pm.hasSystemFeature(FEATURE_PLAY_GAMES_PC) || pm.hasSystemFeature(FEATURE_PC)
        }.getOrDefault(false)

        val buildTokens = "${Build.MANUFACTURER} ${Build.BRAND} ${Build.MODEL} ${Build.BOARD} ${Build.DEVICE}"
            .lowercase()
        val isWindowsSubsystemHint =
            buildTokens.contains("windows") ||
                buildTokens.contains("wsa") ||
                buildTokens.contains("subsystem") ||
                buildTokens.contains("surface_wsa")

        val config = context.resources.configuration
        var hasKeyboard = config.keyboard == Configuration.KEYBOARD_QWERTY ||
            config.hardKeyboardHidden == Configuration.HARDKEYBOARDHIDDEN_NO
        var hasMouse = false

        runCatching {
            for (deviceId in InputDevice.getDeviceIds()) {
                val device = InputDevice.getDevice(deviceId) ?: continue
                if (device.isVirtual) continue
                val sources = device.sources
                if ((sources and InputDevice.SOURCE_MOUSE) == InputDevice.SOURCE_MOUSE ||
                    (sources and InputDevice.SOURCE_MOUSE_RELATIVE) == InputDevice.SOURCE_MOUSE_RELATIVE
                ) {
                    hasMouse = true
                }
                if (device.keyboardType == InputDevice.KEYBOARD_TYPE_ALPHABETIC &&
                    (sources and InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD
                ) {
                    hasKeyboard = true
                }
            }
        }

        val noTouchDesktop = config.touchscreen == Configuration.TOUCHSCREEN_NOTOUCH
        val isPc = hasPcFeature || isWindowsSubsystemHint || (noTouchDesktop && (hasKeyboard || hasMouse))

        return DesktopEnvironmentState(
            isPcOrWindows = isPc,
            hasHardwareKeyboard = hasKeyboard,
            hasMousePointer = hasMouse,
        )
    }
}
