package com.aether.launcher.data

import android.content.Context
import com.aether.launcher.model.AnimationConfig
import com.aether.launcher.model.LauncherState
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class LauncherStateStorage(private val context: Context) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val stateFile: File
        get() = File(context.filesDir, "aether_launcher_state.json")

    private val backupFile: File
        get() = File(context.filesDir, "aether_launcher_backup.json")

    fun loadState(): LauncherState {
        if (!stateFile.exists()) return LauncherState()
        return try {
            val raw = stateFile.readText(Charsets.UTF_8)
            json.decodeFromString<LauncherState>(raw)
        } catch (_: Throwable) {
            LauncherState()
        }
    }

    fun saveState(state: LauncherState) {
        try {
            stateFile.writeText(json.encodeToString(state), Charsets.UTF_8)
        } catch (_: Throwable) {
        }
    }

    fun createBackupSnapshot(state: LauncherState): String {
        val serialized = json.encodeToString(state)
        backupFile.writeText(serialized, Charsets.UTF_8)
        return serialized
    }

    fun restoreFromBackupFile(): LauncherState? {
        if (!backupFile.exists()) return null
        return try {
            val raw = backupFile.readText(Charsets.UTF_8)
            json.decodeFromString<LauncherState>(raw)
        } catch (_: Throwable) {
            null
        }
    }

    fun importStateFromJson(rawJson: String): LauncherState? {
        return try {
            json.decodeFromString<LauncherState>(rawJson)
        } catch (_: Throwable) {
            null
        }
    }

    fun exportAnimationConfigJson(config: AnimationConfig): String {
        return json.encodeToString(config)
    }

    fun importAnimationConfigJson(rawJson: String): AnimationConfig? {
        return try {
            json.decodeFromString<AnimationConfig>(rawJson)
        } catch (_: Throwable) {
            null
        }
    }
}
