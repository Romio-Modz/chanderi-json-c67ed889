// language: Kotlin, file: vm/DashboardViewModel.kt, target: Android MVVM
package com.romio.remotecontrol.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.romio.remotecontrol.AppContainer
import com.romio.remotecontrol.data.local.ProjectEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardUi(
    val projects: List<ProjectEntity> = emptyList(),
    val lastUpdated: Long = 0L,
    val githubConnected: Boolean = false,
    val githubLogin: String = "",
    val lastRawUrl: String = "",
    val rawUrlStatus: String = "Not published yet"
)

class DashboardViewModel(private val c: AppContainer) : ViewModel() {

    val ui = combine(
        c.db.projectDao().observeAll(),
        c.db.historyDao().observeAll(),
        c.settings.state
    ) { projects, history, settings ->
        val newest = history.firstOrNull()?.timestamp
            ?: projects.maxOfOrNull { it.updatedAt }
            ?: 0L
        DashboardUi(
            projects = projects,
            lastUpdated = newest,
            githubConnected = c.vault.hasToken(),
            githubLogin = settings.githubLogin,
            lastRawUrl = settings.lastRawUrl,
            rawUrlStatus = when {
                settings.lastRawUrl.isBlank() -> "Not published yet"
                else -> "Live · ${settings.branch}/${settings.jsonPath}"
            }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUi())

    init {
        viewModelScope.launch { c.config.ensureDefaults() }
    }

    fun refresh() {
        viewModelScope.launch { c.config.ensureDefaults() }
    }

    fun setLocked(project: ProjectEntity, locked: Boolean) {
        viewModelScope.launch {
            c.db.projectDao().upsert(
                project.copy(locked = locked, updatedAt = System.currentTimeMillis())
            )
        }
    }

    fun deleteProject(project: ProjectEntity) {
        if (project.locked) return
        viewModelScope.launch { c.db.projectDao().deleteById(project.id) }
    }
}
