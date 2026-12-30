package com.example.game.input

import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import com.example.game.engine.GameEngine
import com.example.game.model.GameMode
import com.example.game.model.GameRoute
import com.example.game.model.PlayPhase
import kotlin.math.abs
import kotlin.math.hypot

data class MenuKeyCallbacks(
    val onEnterTitle: () -> Unit = {},
    val onBack: () -> Unit = {},
    val onStartSortie: () -> Unit = {},
    val onStartEndless: () -> Unit = {},
    val onOpenHangar: () -> Unit = {},
    val onOpenLeaderboard: () -> Unit = {},
    val onOpenAchievements: () -> Unit = {},
    val onToggleMute: () -> Unit = {},
    val onCycleMusic: () -> Unit = {},
    val onRemixMusic: () -> Unit = {},
    val onToggleTargetFps: () -> Unit = {},
    val onToggleHoverSteer: () -> Unit = {},
    val onSelectCampaignIndex: (Int) -> Unit = {},
    val onStepStage: (Int) -> Unit = {},
    val onStepJet: (Int) -> Unit = {},
    val onSelectMode: (GameMode) -> Unit = {},
    val onSelectLeaderboardTab: (Int) -> Unit = {},
)

/**
 * Unified hardware input handler for Windows / PC Android runners (keyboard + mouse)
 * and physical USB/Bluetooth joysticks & gamepads.
 *
 * Designed for zero per-event heap allocations during active combat and seamless
 * desktop keyboard navigation across menus, hangar, and overlays.
 */
class HardwareInputController(
    private val engine: GameEngine,
) {
    private var leftHeld = false
    private var rightHeld = false
    private var upHeld = false
    private var downHeld = false
    private var numpadLeftHeld = false
    private var numpadRightHeld = false
    private var numpadUpHeld = false
    private var numpadDownHeld = false
    private var numpadUpLeftHeld = false
    private var numpadUpRightHeld = false
    private var numpadDownLeftHeld = false
    private var numpadDownRightHeld = false
    private var keyFireHeld = false
    private var gamepadFireHeld = false
    private var triggerFireHeld = false
    private var triggerBombArmed = true
    private var keyShiftHeld = false
    private var gamepadFocusHeld = false

    fun reset() {
        leftHeld = false
        rightHeld = false
        upHeld = false
        downHeld = false
        numpadLeftHeld = false
        numpadRightHeld = false
        numpadUpHeld = false
        numpadDownHeld = false
        numpadUpLeftHeld = false
        numpadUpRightHeld = false
        numpadDownLeftHeld = false
        numpadDownRightHeld = false
        keyFireHeld = false
        gamepadFireHeld = false
        triggerFireHeld = false
        triggerBombArmed = true
        keyShiftHeld = false
        gamepadFocusHeld = false
        engine.clearAllExternalInputs()
    }

    fun handleKeyEvent(
        event: KeyEvent,
        isPlayingRoute: Boolean,
        onToggleMute: () -> Unit = {},
        onCycleMusic: () -> Unit = {},
        onRemixMusic: () -> Unit = {},
        onToggleTargetFps: () -> Unit = {},
        onToggleHoverSteer: () -> Unit = {},
    ): Boolean {
        if (!isPlayingRoute) return false
        return processKey(
            keyCode = event.keyCode,
            action = event.action,
            repeatCount = event.repeatCount,
            onToggleMute = onToggleMute,
            onCycleMusic = onCycleMusic,
            onRemixMusic = onRemixMusic,
            onToggleTargetFps = onToggleTargetFps,
            onToggleHoverSteer = onToggleHoverSteer,
        )
    }

    fun handleRouteKeyEvent(
        event: KeyEvent,
        route: GameRoute,
        callbacks: MenuKeyCallbacks,
    ): Boolean {
        if (route == GameRoute.PLAYING) {
            return handleKeyEvent(
                event = event,
                isPlayingRoute = true,
                onToggleMute = callbacks.onToggleMute,
                onCycleMusic = callbacks.onCycleMusic,
                onRemixMusic = callbacks.onRemixMusic,
                onToggleTargetFps = callbacks.onToggleTargetFps,
                onToggleHoverSteer = callbacks.onToggleHoverSteer,
            )
        }
        return processMenuKey(
            keyCode = event.keyCode,
            action = event.action,
            repeatCount = event.repeatCount,
            route = route,
            callbacks = callbacks,
        )
    }

    /**
     * Testable menu/navigation key handler for Windows & desktop keyboard shortcuts.
     */
    fun processMenuKey(
        keyCode: Int,
        action: Int,
        repeatCount: Int = 0,
        route: GameRoute,
        callbacks: MenuKeyCallbacks,
    ): Boolean {
        if (action != KeyEvent.ACTION_DOWN) return false

        // Global audio mute shortcut works anywhere
        if (keyCode == KeyEvent.KEYCODE_M) {
            if (repeatCount == 0) callbacks.onToggleMute()
            return true
        }

        when (route) {
            GameRoute.SPLASH -> {
                if (keyCode == KeyEvent.KEYCODE_ENTER ||
                    keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER ||
                    keyCode == KeyEvent.KEYCODE_SPACE ||
                    keyCode == KeyEvent.KEYCODE_BUTTON_A
                ) {
                    if (repeatCount == 0) callbacks.onEnterTitle()
                    return true
                }
            }
            GameRoute.TITLE -> {
                if (repeatCount != 0) return false
                return when (keyCode) {
                    KeyEvent.KEYCODE_F5, KeyEvent.KEYCODE_G -> {
                        callbacks.onStartSortie()
                        true
                    }
                    KeyEvent.KEYCODE_E -> {
                        callbacks.onStartEndless()
                        true
                    }
                    KeyEvent.KEYCODE_H, KeyEvent.KEYCODE_F2 -> {
                        callbacks.onOpenHangar()
                        true
                    }
                    KeyEvent.KEYCODE_L, KeyEvent.KEYCODE_F3 -> {
                        callbacks.onOpenLeaderboard()
                        true
                    }
                    KeyEvent.KEYCODE_V, KeyEvent.KEYCODE_F4 -> {
                        callbacks.onOpenAchievements()
                        true
                    }
                    KeyEvent.KEYCODE_B -> {
                        callbacks.onCycleMusic()
                        true
                    }
                    KeyEvent.KEYCODE_F -> {
                        callbacks.onToggleTargetFps()
                        true
                    }
                    KeyEvent.KEYCODE_1, KeyEvent.KEYCODE_NUMPAD_1 -> {
                        callbacks.onSelectCampaignIndex(1)
                        true
                    }
                    KeyEvent.KEYCODE_2, KeyEvent.KEYCODE_NUMPAD_2 -> {
                        callbacks.onSelectCampaignIndex(2)
                        true
                    }
                    KeyEvent.KEYCODE_3, KeyEvent.KEYCODE_NUMPAD_3 -> {
                        callbacks.onSelectCampaignIndex(3)
                        true
                    }
                    KeyEvent.KEYCODE_LEFT_BRACKET, KeyEvent.KEYCODE_PAGE_UP -> {
                        callbacks.onStepStage(-1)
                        true
                    }
                    KeyEvent.KEYCODE_RIGHT_BRACKET, KeyEvent.KEYCODE_PAGE_DOWN -> {
                        callbacks.onStepStage(1)
                        true
                    }
                    else -> false
                }
            }
            GameRoute.HANGAR -> {
                if (repeatCount != 0) return false
                return when (keyCode) {
                    KeyEvent.KEYCODE_ESCAPE -> {
                        callbacks.onBack()
                        true
                    }
                    KeyEvent.KEYCODE_F5 -> {
                        callbacks.onStartSortie()
                        true
                    }
                    KeyEvent.KEYCODE_LEFT_BRACKET, KeyEvent.KEYCODE_Q -> {
                        callbacks.onStepJet(-1)
                        true
                    }
                    KeyEvent.KEYCODE_RIGHT_BRACKET, KeyEvent.KEYCODE_E -> {
                        callbacks.onStepJet(1)
                        true
                    }
                    KeyEvent.KEYCODE_1, KeyEvent.KEYCODE_NUMPAD_1 -> {
                        callbacks.onSelectMode(GameMode.ARCADE)
                        true
                    }
                    KeyEvent.KEYCODE_2, KeyEvent.KEYCODE_NUMPAD_2 -> {
                        callbacks.onSelectMode(GameMode.ENDLESS)
                        true
                    }
                    KeyEvent.KEYCODE_3, KeyEvent.KEYCODE_NUMPAD_3 -> {
                        callbacks.onSelectMode(GameMode.TRAINING)
                        true
                    }
                    else -> false
                }
            }
            GameRoute.LEADERBOARD -> {
                if (repeatCount != 0) return false
                return when (keyCode) {
                    KeyEvent.KEYCODE_ESCAPE -> {
                        callbacks.onBack()
                        true
                    }
                    KeyEvent.KEYCODE_1, KeyEvent.KEYCODE_NUMPAD_1 -> {
                        callbacks.onSelectLeaderboardTab(0)
                        true
                    }
                    KeyEvent.KEYCODE_2, KeyEvent.KEYCODE_NUMPAD_2 -> {
                        callbacks.onSelectLeaderboardTab(1)
                        true
                    }
                    KeyEvent.KEYCODE_3, KeyEvent.KEYCODE_NUMPAD_3 -> {
                        callbacks.onSelectLeaderboardTab(2)
                        true
                    }
                    KeyEvent.KEYCODE_4, KeyEvent.KEYCODE_NUMPAD_4 -> {
                        callbacks.onSelectLeaderboardTab(3)
                        true
                    }
                    else -> false
                }
            }
            GameRoute.ACHIEVEMENTS, GameRoute.DATA_MANAGEMENT -> {
                if (keyCode == KeyEvent.KEYCODE_ESCAPE && repeatCount == 0) {
                    callbacks.onBack()
                    return true
                }
            }
            GameRoute.PLAYING -> return false
        }
        return false
    }

    /**
     * Testable primitive entry point that does not require constructing platform KeyEvents in JVM unit tests.
     */
    fun processKey(
        keyCode: Int,
        action: Int,
        repeatCount: Int = 0,
        onToggleMute: () -> Unit = {},
        onCycleMusic: () -> Unit = {},
        onRemixMusic: () -> Unit = {},
        onToggleTargetFps: () -> Unit = {},
        onToggleHoverSteer: () -> Unit = {},
    ): Boolean {
        val isDown = action == KeyEvent.ACTION_DOWN
        val isUp = action == KeyEvent.ACTION_UP
        if (!isDown && !isUp) return false

        val simActive = engine.isSimulationActive()
        val currentPhase = engine.snapshot().phase

        // Pause / Resume works in both active flight and paused overlay
        if (keyCode == KeyEvent.KEYCODE_P ||
            keyCode == KeyEvent.KEYCODE_ESCAPE ||
            keyCode == KeyEvent.KEYCODE_BREAK ||
            keyCode == KeyEvent.KEYCODE_BUTTON_START
        ) {
            if (isDown && repeatCount == 0) {
                if (simActive) {
                    reset()
                    engine.pauseGame()
                    return true
                } else if (currentPhase == PlayPhase.PAUSED) {
                    engine.resumeGame()
                    return true
                }
            }
            return simActive || currentPhase == PlayPhase.PAUSED
        }

        // Quick desktop audio/FPS/hover shortcuts work during gameplay and non-active overlays
        if (keyCode == KeyEvent.KEYCODE_M) {
            if (isDown && repeatCount == 0) onToggleMute()
            return true
        }
        if (keyCode == KeyEvent.KEYCODE_H && (simActive || currentPhase == PlayPhase.PAUSED)) {
            if (isDown && repeatCount == 0) onToggleHoverSteer()
            return true
        }
        if (keyCode == KeyEvent.KEYCODE_F && (simActive || currentPhase == PlayPhase.PAUSED)) {
            if (isDown && repeatCount == 0) onToggleTargetFps()
            return true
        }
        if (keyCode == KeyEvent.KEYCODE_TAB && simActive) {
            if (isDown && repeatCount == 0) onCycleMusic()
            return true
        }

        // Quick overlay shortcuts when paused / stage clear / game over / victory
        if (!simActive) {
            if (isUp) {
                clearDirectionalAndFireState(keyCode)
                return false
            }
            if (isDown && repeatCount == 0) {
                if (keyCode == KeyEvent.KEYCODE_R &&
                    (currentPhase == PlayPhase.PAUSED ||
                        currentPhase == PlayPhase.GAME_OVER ||
                        currentPhase == PlayPhase.VICTORY ||
                        currentPhase == PlayPhase.STAGE_CLEAR)
                ) {
                    reset()
                    engine.retryCurrentStage()
                    return true
                }
                if (keyCode == KeyEvent.KEYCODE_N && currentPhase == PlayPhase.STAGE_CLEAR) {
                    reset()
                    engine.advanceToNextStage()
                    return true
                }
            }
            // Let D-pad/Tab/Enter navigate Compose pause & debrief buttons normally.
            return false
        }

        when (keyCode) {
            KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_DPAD_LEFT -> {
                leftHeld = isDown
                syncKeyboardMovement()
                return true
            }
            KeyEvent.KEYCODE_D, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                rightHeld = isDown
                syncKeyboardMovement()
                return true
            }
            KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_DPAD_UP -> {
                upHeld = isDown
                syncKeyboardMovement()
                return true
            }
            KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_DPAD_DOWN -> {
                downHeld = isDown
                syncKeyboardMovement()
                return true
            }
            // Numpad 8-way flight support for full-size Windows keyboards
            KeyEvent.KEYCODE_NUMPAD_4 -> {
                numpadLeftHeld = isDown
                syncKeyboardMovement()
                return true
            }
            KeyEvent.KEYCODE_NUMPAD_6 -> {
                numpadRightHeld = isDown
                syncKeyboardMovement()
                return true
            }
            KeyEvent.KEYCODE_NUMPAD_8 -> {
                numpadUpHeld = isDown
                syncKeyboardMovement()
                return true
            }
            KeyEvent.KEYCODE_NUMPAD_2 -> {
                numpadDownHeld = isDown
                syncKeyboardMovement()
                return true
            }
            KeyEvent.KEYCODE_NUMPAD_7 -> {
                numpadUpLeftHeld = isDown
                syncKeyboardMovement()
                return true
            }
            KeyEvent.KEYCODE_NUMPAD_9 -> {
                numpadUpRightHeld = isDown
                syncKeyboardMovement()
                return true
            }
            KeyEvent.KEYCODE_NUMPAD_1 -> {
                numpadDownLeftHeld = isDown
                syncKeyboardMovement()
                return true
            }
            KeyEvent.KEYCODE_NUMPAD_3 -> {
                numpadDownRightHeld = isDown
                syncKeyboardMovement()
                return true
            }
            KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT -> {
                keyShiftHeld = isDown
                syncPrecisionState()
                return true
            }
            KeyEvent.KEYCODE_BUTTON_L1 -> {
                gamepadFocusHeld = isDown
                syncPrecisionState()
                return true
            }
            KeyEvent.KEYCODE_SPACE,
            KeyEvent.KEYCODE_Z,
            KeyEvent.KEYCODE_J,
            KeyEvent.KEYCODE_CTRL_LEFT,
            KeyEvent.KEYCODE_CTRL_RIGHT,
            -> {
                keyFireHeld = isDown
                syncFireState()
                return true
            }
            KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_BUTTON_R2, KeyEvent.KEYCODE_BUTTON_1 -> {
                gamepadFireHeld = isDown
                syncFireState()
                return true
            }
            KeyEvent.KEYCODE_X,
            KeyEvent.KEYCODE_K,
            KeyEvent.KEYCODE_B,
            KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_NUMPAD_ENTER,
            KeyEvent.KEYCODE_NUMPAD_0,
            KeyEvent.KEYCODE_BUTTON_B,
            KeyEvent.KEYCODE_BUTTON_X,
            KeyEvent.KEYCODE_BUTTON_2,
            -> {
                if (isDown && repeatCount == 0) {
                    engine.triggerBomb()
                }
                return true
            }
            KeyEvent.KEYCODE_C,
            KeyEvent.KEYCODE_L,
            KeyEvent.KEYCODE_E,
            KeyEvent.KEYCODE_Q,
            KeyEvent.KEYCODE_BUTTON_Y,
            KeyEvent.KEYCODE_BUTTON_R1,
            KeyEvent.KEYCODE_BUTTON_3,
            -> {
                if (isDown && repeatCount == 0) {
                    engine.triggerSpecialMove()
                }
                return true
            }
            KeyEvent.KEYCODE_N -> {
                if (isDown && repeatCount == 0) {
                    onRemixMusic()
                }
                return true
            }
        }
        return false
    }

    fun handleGenericMotionEvent(event: MotionEvent, isPlayingRoute: Boolean): Boolean {
        if (!isPlayingRoute || !engine.isSimulationActive()) return false
        if (event.action != MotionEvent.ACTION_MOVE) return false

        val src = event.source
        val isJoystickOrPad =
            (src and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK ||
                (src and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
                (src and InputDevice.SOURCE_DPAD) == InputDevice.SOURCE_DPAD
        if (!isJoystickOrPad) return false

        val device = event.device
        val rawStickX = getCenteredAxis(event, device, MotionEvent.AXIS_X)
        val rawStickY = getCenteredAxis(event, device, MotionEvent.AXIS_Y)
        val hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X)
        val hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y)

        val stickMag = hypot(rawStickX, rawStickY)
        val flatX = device?.getMotionRange(MotionEvent.AXIS_X, src)?.flat ?: 0f
        val flatY = device?.getMotionRange(MotionEvent.AXIS_Y, src)?.flat ?: 0f
        val deadzone = maxOf(0.14f, flatX, flatY).coerceAtMost(0.45f)

        var normStickX = 0f
        var normStickY = 0f
        if (stickMag > deadzone) {
            val scaled = ((stickMag - deadzone) / (1f - deadzone)).coerceIn(0f, 1f)
            normStickX = (rawStickX / stickMag) * scaled
            normStickY = (rawStickY / stickMag) * scaled
        }

        val combinedX = (normStickX + if (abs(hatX) > 0.25f) hatX else 0f).coerceIn(-1f, 1f)
        val combinedY = (normStickY + if (abs(hatY) > 0.25f) hatY else 0f).coerceIn(-1f, 1f)
        engine.setHardwareStickInput(combinedX, combinedY)

        // Analog triggers: R2/RT/Gas -> Primary Fire, L2/LT/Brake -> Bomb edge trigger
        val rTrigger = maxOf(
            event.getAxisValue(MotionEvent.AXIS_RTRIGGER),
            event.getAxisValue(MotionEvent.AXIS_GAS),
        )
        val lTrigger = maxOf(
            event.getAxisValue(MotionEvent.AXIS_LTRIGGER),
            event.getAxisValue(MotionEvent.AXIS_BRAKE),
        )
        val nextTriggerFire = rTrigger > 0.35f
        if (nextTriggerFire != triggerFireHeld) {
            triggerFireHeld = nextTriggerFire
            syncFireState()
        }

        if (lTrigger > 0.58f && triggerBombArmed) {
            triggerBombArmed = false
            engine.triggerBomb()
        } else if (lTrigger < 0.25f) {
            triggerBombArmed = true
        }

        return true
    }

    private fun clearDirectionalAndFireState(keyCode: Int) {
        when (keyCode) {
            KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_DPAD_LEFT -> leftHeld = false
            KeyEvent.KEYCODE_D, KeyEvent.KEYCODE_DPAD_RIGHT -> rightHeld = false
            KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_DPAD_UP -> upHeld = false
            KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_DPAD_DOWN -> downHeld = false
            KeyEvent.KEYCODE_NUMPAD_4 -> numpadLeftHeld = false
            KeyEvent.KEYCODE_NUMPAD_6 -> numpadRightHeld = false
            KeyEvent.KEYCODE_NUMPAD_8 -> numpadUpHeld = false
            KeyEvent.KEYCODE_NUMPAD_2 -> numpadDownHeld = false
            KeyEvent.KEYCODE_NUMPAD_7 -> numpadUpLeftHeld = false
            KeyEvent.KEYCODE_NUMPAD_9 -> numpadUpRightHeld = false
            KeyEvent.KEYCODE_NUMPAD_1 -> numpadDownLeftHeld = false
            KeyEvent.KEYCODE_NUMPAD_3 -> numpadDownRightHeld = false
            KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT -> keyShiftHeld = false
            KeyEvent.KEYCODE_BUTTON_L1 -> gamepadFocusHeld = false
            KeyEvent.KEYCODE_SPACE,
            KeyEvent.KEYCODE_Z,
            KeyEvent.KEYCODE_J,
            KeyEvent.KEYCODE_CTRL_LEFT,
            KeyEvent.KEYCODE_CTRL_RIGHT,
            -> keyFireHeld = false
            KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_BUTTON_R2, KeyEvent.KEYCODE_BUTTON_1 -> gamepadFireHeld = false
        }
        syncKeyboardMovement()
        syncFireState()
        syncPrecisionState()
    }

    private fun syncKeyboardMovement() {
        val left = leftHeld || numpadLeftHeld || numpadUpLeftHeld || numpadDownLeftHeld
        val right = rightHeld || numpadRightHeld || numpadUpRightHeld || numpadDownRightHeld
        val up = upHeld || numpadUpHeld || numpadUpLeftHeld || numpadUpRightHeld
        val down = downHeld || numpadDownHeld || numpadDownLeftHeld || numpadDownRightHeld
        val kx = (if (right) 1f else 0f) - (if (left) 1f else 0f)
        val ky = (if (down) 1f else 0f) - (if (up) 1f else 0f)
        engine.setKeyboardMoveInput(kx, ky)
    }

    private fun syncFireState() {
        engine.setHardwareFirePressed(keyFireHeld || gamepadFireHeld || triggerFireHeld)
    }

    private fun syncPrecisionState() {
        engine.setPrecisionModeHeld(keyShiftHeld || gamepadFocusHeld)
    }

    private fun getCenteredAxis(event: MotionEvent, device: InputDevice?, axis: Int): Float {
        val range = device?.getMotionRange(axis, event.source)
        val value = event.getAxisValue(axis)
        if (range != null && abs(value) <= range.flat) {
            return 0f
        }
        return value
    }
}
