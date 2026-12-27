package com.jrx.gamebooster

enum class GameMode { NORMAL, BATTERY_SAVER, PERFORMANCE }

object GameModeManager {

    var current: GameMode = GameMode.NORMAL
        private set

    fun apply(mode: GameMode) {
        when (mode) {
            GameMode.NORMAL -> BoosterEngine.run(
                "settings put global low_power 0; " +
                    "settings put global window_animation_scale 1; " +
                    "settings put global transition_animation_scale 1; " +
                    "settings put global animator_duration_scale 1"
            )
            GameMode.BATTERY_SAVER -> BoosterEngine.run(
                "settings put global low_power 1"
            )
            GameMode.PERFORMANCE -> {
                BoosterEngine.run(
                    "settings put global low_power 0; " +
                        "settings put global window_animation_scale 0; " +
                        "settings put global transition_animation_scale 0; " +
                        "settings put global animator_duration_scale 0"
                )
                BoosterEngine.run("pm trim-caches 999999999999")
            }
        }
        current = mode
    }

    /** Cycles Normal -> Battery Saver -> Performance -> Normal, returns the mode now active. */
    fun cycle(): GameMode {
        val next = when (current) {
            GameMode.NORMAL -> GameMode.BATTERY_SAVER
            GameMode.BATTERY_SAVER -> GameMode.PERFORMANCE
            GameMode.PERFORMANCE -> GameMode.NORMAL
        }
        apply(next)
        return next
    }

    fun label(context: android.content.Context, mode: GameMode): String = when (mode) {
        GameMode.NORMAL -> context.getString(R.string.mode_normal)
        GameMode.BATTERY_SAVER -> context.getString(R.string.mode_battery)
        GameMode.PERFORMANCE -> context.getString(R.string.mode_performance)
    }
}
