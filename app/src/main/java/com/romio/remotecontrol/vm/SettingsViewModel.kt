// language: Kotlin, file: vm/SettingsViewModel.kt, target: Android MVVM
package com.romio.remotecontrol.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.romio.remotecontrol.AppContainer
import com.romio.remotecontrol.data.local.JsonDocEntity
import com.romio.remotecontrol.data.local.PublishHistoryEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(private val c: AppContainer) : ViewModel() {

    val settings = c.settings.state

    val history = c.db.historyDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList<PublishHistoryEntity>())

    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    fun refresh() = c.settings.reload()

    fun setDarkTheme(dark: Boolean) = c.settings.update { it.copy(darkTheme = dark) }
    fun setAnimations(enabled: Boolean) = c.settings.update { it.copy(animations = enabled) }
    fun setAppName(name: String) = c.settings.update { it.copy(appName = name) }
    fun setOwner(owner: String) = c.settings.update { it.copy(owner = owner) }
    fun setRepo(repo: String) = c.settings.update { it.copy(repo = repo) }
    fun setBranch(branch: String) = c.settings.update { it.copy(branch = branch) }
    fun setPath(path: String) = c.settings.update { it.copy(jsonPath = path) }
    fun setProjectName(name: String) = c.settings.update { it.copy(projectName = name) }
    fun setAutoRefresh(minutes: Int) = c.settings.update { it.copy(autoRefreshMinutes = minutes) }

    fun clearHistory() {
        viewModelScope.launch {
            c.db.historyDao().clear()
            _message.value = "Publish history cleared"
        }
    }

    fun restore(entry: PublishHistoryEntity) {
        viewModelScope.launch {
            val docs = c.db.jsonDocDao().observeAll()
            // create a fresh document so the restored version is reviewable, never silent
            c.db.jsonDocDao().upsert(
                JsonDocEntity(
                    name = "restored-v${entry.version}.json",
                    content = entry.json
                )
            )
            _message.value = "Restored as restored-v${entry.version}.json — open JSON Editor"
        }
    }

    fun disconnectGithub() {
        viewModelScope.launch {
            c.github.disconnect()
            _message.value = "GitHub token removed from Keystore"
        }
    }

    fun clearMessage() {
        _message.value = null
    }
}
