package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.rosChatDataStore by preferencesDataStore(name = "roschat_settings")

class SettingsStore(private val context: Context) {
    private object Keys {
        val theme = stringPreferencesKey("theme")
        val accent = stringPreferencesKey("accent")
        val bg = stringPreferencesKey("bg")
        val glass = stringPreferencesKey("glass")
        val labels = booleanPreferencesKey("labels")
        val tabphys = stringPreferencesKey("tabphys")
        val radius = intPreferencesKey("radius")
        val density = stringPreferencesKey("density")
        val font = stringPreferencesKey("font")
        val weight = intPreferencesKey("weight")
        val fs = intPreferencesKey("fs")
        val avatars = booleanPreferencesKey("avatars")
        val names = booleanPreferencesKey("names")
        val time = booleanPreferencesKey("time")
        val enter = booleanPreferencesKey("enter")
        val typing = booleanPreferencesKey("typing")
        val mw = intPreferencesKey("mw")
        val clock = stringPreferencesKey("clock")
        val grp = booleanPreferencesKey("grp")
        val dsep = booleanPreferencesKey("dsep")
        val rxs = booleanPreferencesKey("rxs")
        val dbl = booleanPreferencesKey("dbl")
        val autoscroll = booleanPreferencesKey("autoscroll")
        val motion = stringPreferencesKey("motion")
        val cosmic = booleanPreferencesKey("cosmic")
        val sendfx = stringPreferencesKey("sendfx")
        val ambient = booleanPreferencesKey("ambient")
        val perf = booleanPreferencesKey("perf")
        val sound = booleanPreferencesKey("sound")
        val haptics = booleanPreferencesKey("haptics")
        val touchfx = stringPreferencesKey("touchfx")
        val volume = intPreferencesKey("volume")
        val ai = booleanPreferencesKey("ai")
        val aispeed = stringPreferencesKey("aispeed")
    }

    val settingsFlow: Flow<ChatSettings> = context.rosChatDataStore.data.map { p ->
        ChatSettings(
            theme = p[Keys.theme] ?: "auto",
            accent = p[Keys.accent] ?: "mono",
            bg = p[Keys.bg] ?: "plain",
            glass = p[Keys.glass] ?: "full",
            labels = p[Keys.labels] ?: true,
            tabphys = p[Keys.tabphys] ?: "bouncy",
            radius = (p[Keys.radius] ?: 22).coerceIn(8, 28),
            density = p[Keys.density] ?: "cozy",
            font = p[Keys.font] ?: "soft",
            weight = p[Keys.weight] ?: 600,
            fs = (p[Keys.fs] ?: 16).coerceIn(14, 22),
            avatars = p[Keys.avatars] ?: true,
            names = p[Keys.names] ?: true,
            time = p[Keys.time] ?: true,
            enter = p[Keys.enter] ?: true,
            typing = p[Keys.typing] ?: true,
            mw = (p[Keys.mw] ?: 84).coerceIn(60, 96),
            clock = p[Keys.clock] ?: "auto",
            grp = p[Keys.grp] ?: true,
            dsep = p[Keys.dsep] ?: true,
            rxs = p[Keys.rxs] ?: true,
            dbl = p[Keys.dbl] ?: true,
            autoscroll = p[Keys.autoscroll] ?: true,
            motion = p[Keys.motion] ?: "full",
            cosmic = p[Keys.cosmic] ?: true,
            sendfx = p[Keys.sendfx] ?: "burst",
            ambient = p[Keys.ambient] ?: false,
            perf = p[Keys.perf] ?: false,
            sound = p[Keys.sound] ?: false,
            haptics = p[Keys.haptics] ?: true,
            touchfx = p[Keys.touchfx] ?: "normal",
            volume = (p[Keys.volume] ?: 60).coerceIn(10, 100),
            ai = p[Keys.ai] ?: true,
            aispeed = p[Keys.aispeed] ?: "normal"
        )
    }

    suspend fun save(s: ChatSettings) {
        context.rosChatDataStore.edit { p ->
            p[Keys.theme] = s.theme
            p[Keys.accent] = s.accent
            p[Keys.bg] = s.bg
            p[Keys.glass] = s.glass
            p[Keys.labels] = s.labels
            p[Keys.tabphys] = s.tabphys
            p[Keys.radius] = s.radius
            p[Keys.density] = s.density
            p[Keys.font] = s.font
            p[Keys.weight] = s.weight
            p[Keys.fs] = s.fs
            p[Keys.avatars] = s.avatars
            p[Keys.names] = s.names
            p[Keys.time] = s.time
            p[Keys.enter] = s.enter
            p[Keys.typing] = s.typing
            p[Keys.mw] = s.mw
            p[Keys.clock] = s.clock
            p[Keys.grp] = s.grp
            p[Keys.dsep] = s.dsep
            p[Keys.rxs] = s.rxs
            p[Keys.dbl] = s.dbl
            p[Keys.autoscroll] = s.autoscroll
            p[Keys.motion] = s.motion
            p[Keys.cosmic] = s.cosmic
            p[Keys.sendfx] = s.sendfx
            p[Keys.ambient] = s.ambient
            p[Keys.perf] = s.perf
            p[Keys.sound] = s.sound
            p[Keys.haptics] = s.haptics
            p[Keys.touchfx] = s.touchfx
            p[Keys.volume] = s.volume
            p[Keys.ai] = s.ai
            p[Keys.aispeed] = s.aispeed
        }
    }

    suspend fun reset() {
        save(ChatSettings())
    }
}
