// language: Kotlin, file: data/SettingsStore.kt, target: Android
package com.romio.remotecontrol.data

import android.content.Context
import com.romio.remotecontrol.data.model.AppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Lightweight persisted settings. Theme/animation are mirrored as StateFlow for Compose. */
class SettingsStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("romio_settings", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(read())
    val state: StateFlow<AppSettings> = _state.asStateFlow()

    private fun read(): AppSettings {
        // One-time migration: this build ships light as the default theme and
        // "Remote Control" as the display name. Existing installs that never
        // had the flag get the new defaults once, then user choices persist.
        if (!prefs.getBoolean("defaults_v2", false)) {
            prefs.edit()
                .putBoolean("dark_theme", false)
                .putString("app_name", "Remote Control")
                .putBoolean("defaults_v2", true)
                .apply()
        }
        return AppSettings(
            appName = prefs.getString("app_name", "Remote Control")!!,
            darkTheme = prefs.getBoolean("dark_theme", false),
            animations = prefs.getBoolean("animations", true),
            owner = prefs.getString("owner", "")!!,
            repo = prefs.getString("repo", "")!!,
            branch = prefs.getString("branch", "main")!!,
            jsonPath = prefs.getString("json_path", "config.json")!!,
            projectName = prefs.getString("project_name", "romio-config")!!,
            autoRefreshMinutes = prefs.getInt("auto_refresh", 0),
            configVersion = prefs.getInt("config_version", 1),
            githubLogin = prefs.getString("github_login", "")!!,
            lastRawUrl = prefs.getString("last_raw_url", "")!!,
            lockedRepos = prefs.getStringSet("locked_repos", emptySet())?.toSet() ?: emptySet()
        )
    }

    /** Re-reads persisted values, useful for pull-to-refresh. */
    fun reload() {
        _state.value = read()
    }

    fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(_state.value)
        prefs.edit()
            .putString("app_name", next.appName)
            .putBoolean("dark_theme", next.darkTheme)
            .putBoolean("animations", next.animations)
            .putString("owner", next.owner)
            .putString("repo", next.repo)
            .putString("branch", next.branch)
            .putString("json_path", next.jsonPath)
            .putString("project_name", next.projectName)
            .putInt("auto_refresh", next.autoRefreshMinutes)
            .putInt("config_version", next.configVersion)
            .putString("github_login", next.githubLogin)
            .putString("last_raw_url", next.lastRawUrl)
            .putStringSet("locked_repos", next.lockedRepos)
            .apply()
        _state.value = next
    }

    fun bumpVersion(): Int {
        val v = _state.value.configVersion + 1
        update { it.copy(configVersion = v) }
        return v
    }
}
