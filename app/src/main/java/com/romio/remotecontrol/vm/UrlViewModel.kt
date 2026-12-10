// language: Kotlin, file: vm/UrlViewModel.kt, target: Android MVVM
package com.romio.remotecontrol.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.romio.remotecontrol.AppContainer
import com.romio.remotecontrol.data.local.SavedUrlEntity
import com.romio.remotecontrol.util.JsonCodec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class UrlUiState(
    val busyUrl: String? = null,
    val message: String? = null,
    val fetchedJson: String? = null
)

class UrlViewModel(private val c: AppContainer) : ViewModel() {

    val urls = c.db.savedUrlDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _ui = MutableStateFlow(UrlUiState())
    val ui = _ui.asStateFlow()

    fun add(name: String, project: String, url: String) {
        val clean = url.trim()
        if (!clean.startsWith("https://")) {
            _ui.update { it.copy(message = "Only HTTPS URLs are accepted") }
            return
        }
        viewModelScope.launch {
            c.db.savedUrlDao().upsert(
                SavedUrlEntity(
                    id = UUID.randomUUID().toString(),
                    name = name.trim().ifBlank { "Untitled config" },
                    project = project.trim().ifBlank { c.settings.state.value.projectName },
                    url = clean
                )
            )
            _ui.update { it.copy(message = "Saved") }
        }
    }

    fun edit(row: SavedUrlEntity) {
        viewModelScope.launch {
            c.db.savedUrlDao().upsert(row)
            _ui.update { it.copy(message = "Updated") }
        }
    }

    fun delete(row: SavedUrlEntity) {
        viewModelScope.launch {
            c.db.savedUrlDao().delete(row)
            _ui.update { it.copy(message = "Deleted") }
        }
    }

    fun test(row: SavedUrlEntity) {
        viewModelScope.launch {
            _ui.update { it.copy(busyUrl = row.id, message = null) }
            val result = c.github.testUrl(row.url)
            if (result.ok) {
                val valid = result.body?.let(JsonCodec::isValid) == true
                c.db.savedUrlDao().upsert(row.copy(lastSync = System.currentTimeMillis()))
                _ui.update {
                    it.copy(
                        busyUrl = null,
                        message = if (valid) "Reachable · valid JSON" else "Reachable · response is not valid JSON",
                        fetchedJson = result.body
                    )
                }
            } else {
                _ui.update {
                    it.copy(busyUrl = null, message = "Test failed: ${result.message}")
                }
            }
        }
    }

    fun fetch(row: SavedUrlEntity) {
        viewModelScope.launch {
            _ui.update { it.copy(busyUrl = row.id, message = null) }
            val result = c.github.testUrl(row.url)
            if (result.ok) {
                c.db.savedUrlDao().upsert(row.copy(lastSync = System.currentTimeMillis()))
                _ui.update {
                    it.copy(
                        busyUrl = null,
                        message = "Fetched ${result.body?.length ?: 0} bytes",
                        fetchedJson = result.body
                    )
                }
            } else {
                _ui.update {
                    it.copy(busyUrl = null, message = "Fetch failed: ${result.message}")
                }
            }
        }
    }

    fun clearFetched() = _ui.update { it.copy(fetchedJson = null) }
    fun clearMessage() = _ui.update { it.copy(message = null) }
}
