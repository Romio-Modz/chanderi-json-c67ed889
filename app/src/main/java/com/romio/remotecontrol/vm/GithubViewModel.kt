// language: Kotlin, file: vm/GithubViewModel.kt, target: Android MVVM
package com.romio.remotecontrol.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.romio.remotecontrol.AppContainer
import com.romio.remotecontrol.data.local.PublishHistoryEntity
import com.romio.remotecontrol.data.remote.ContentDto
import com.romio.remotecontrol.data.remote.RepoDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GithubUiState(
    val login: String = "",
    val connected: Boolean = false,
    val busy: Boolean = false,
    val repos: List<RepoDto> = emptyList(),
    val branches: List<String> = emptyList(),
    val files: List<ContentDto> = emptyList(),
    val owner: String = "",
    val repo: String = "",
    val branch: String = "main",
    val path: String = "config.json",
    val lockedRepos: Set<String> = emptySet(),
    val status: String? = null
)

class GithubViewModel(private val c: AppContainer) : ViewModel() {

    private val _ui = MutableStateFlow(
        c.settings.state.value.let {
            GithubUiState(
                login = it.githubLogin,
                connected = c.vault.hasToken(),
                owner = it.owner,
                repo = it.repo,
                branch = it.branch,
                path = it.jsonPath,
                lockedRepos = it.lockedRepos
            )
        }
    )
    val ui = _ui.asStateFlow()

    val history = c.db.historyDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList<PublishHistoryEntity>())

    init {
        // Show every repository as soon as the screen opens.
        if (c.vault.hasToken()) loadRepos()
    }

    fun connect(token: String) {
        if (token.isBlank()) {
            _ui.update { it.copy(status = "Paste a classic personal access token (ghp_…)") }
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(busy = true, status = "Verifying token…") }
            c.github.connect(token).onSuccess { user ->
                _ui.update {
                    it.copy(
                        busy = false,
                        connected = true,
                        login = user.login,
                        owner = user.login,
                        status = "Connected as ${user.login}"
                    )
                }
                loadRepos()
            }.onFailure { error ->
                _ui.update {
                    it.copy(
                        busy = false,
                        connected = false,
                        login = "",
                        status = "Connection failed: ${error.message ?: "unauthorized"}"
                    )
                }
            }
        }
    }

    fun disconnect() {
        viewModelScope.launch {
            c.github.disconnect()
            _ui.update {
                it.copy(
                    connected = false,
                    login = "",
                    repos = emptyList(),
                    branches = emptyList(),
                    status = "Disconnected"
                )
            }
        }
    }

    fun loadRepos() {
        viewModelScope.launch {
            _ui.update { it.copy(busy = true) }
            c.github.allRepos().onSuccess { repos ->
                _ui.update {
                    it.copy(
                        busy = false,
                        repos = repos,
                        status = "${repos.size} repositories loaded"
                    )
                }
                // Repair a stale/invalid saved target automatically: match the
                // saved repository name (case-insensitive) or use the only repo.
                val state = _ui.value
                val matched = repos.firstOrNull { repo ->
                    repo.name?.equals(state.repo, ignoreCase = true) == true
                } ?: repos.singleOrNull()
                if (matched != null) {
                    val owner = matched.owner?.login?.trim().orEmpty()
                    val name = matched.name?.trim().orEmpty()
                    if (owner.isNotBlank() && name.isNotBlank()) {
                        val branchName = matched.defaultBranch ?: state.branch
                        c.settings.update {
                            it.copy(owner = owner, repo = name, branch = branchName)
                        }
                        _ui.update {
                            it.copy(
                                owner = owner,
                                repo = name,
                                branch = branchName,
                                status = "Selected ${matched.fullName ?: name}"
                            )
                        }
                    }
                }
            }.onFailure { error ->
                _ui.update {
                    it.copy(busy = false, status = "Repo list failed: ${error.message}")
                }
            }
        }
    }

    fun selectRepo(repo: RepoDto) {
        val owner = repo.owner?.login?.trim().orEmpty()
        val name = repo.name?.trim().orEmpty()
        if (owner.isBlank() || name.isBlank()) {
            _ui.update { it.copy(status = "Repository details are incomplete") }
            return
        }
        val branchName = repo.defaultBranch ?: _ui.value.branch
        c.settings.update {
            it.copy(owner = owner, repo = name, branch = branchName)
        }
        _ui.update {
            it.copy(
                owner = owner,
                repo = name,
                branch = branchName,
                status = "Selected ${repo.fullName ?: name}"
            )
        }
        loadBranches()
        loadRepoFiles()
    }

    fun loadBranches() {
        val s = _ui.value
        if (s.owner.isBlank() || s.repo.isBlank()) return
        viewModelScope.launch {
            _ui.update { it.copy(busy = true) }
            c.github.branches(s.owner, s.repo).onSuccess { branches ->
                _ui.update {
                    it.copy(
                        busy = false,
                        branches = branches.mapNotNull { b -> b.name },
                        status = "${branches.size} branches loaded"
                    )
                }
            }.onFailure { error ->
                _ui.update {
                    it.copy(busy = false, status = "Branches failed: ${error.message}")
                }
            }
        }
    }

    fun loadRepoFiles() {
        val s = _ui.value
        if (s.owner.isBlank() || s.repo.isBlank()) {
            _ui.update { it.copy(status = "Select a repository first") }
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(busy = true) }
            c.github.listFiles(s.owner, s.repo, s.branch).onSuccess { files ->
                val visible = files.filter { it.type == "file" }
                _ui.update {
                    it.copy(
                        busy = false,
                        files = visible,
                        status = "${visible.size} file(s) in repository root"
                    )
                }
            }.onFailure { error ->
                _ui.update {
                    it.copy(busy = false, status = "File list failed: ${error.message}")
                }
            }
        }
    }

    fun updateDefaults(owner: String, repo: String, branch: String, path: String) {
        c.settings.update {
            it.copy(owner = owner, repo = repo, branch = branch, jsonPath = path)
        }
        _ui.update {
            it.copy(
                owner = owner,
                repo = repo,
                branch = branch,
                path = path,
                status = "Defaults saved"
            )
        }
    }

    fun clearStatus() = _ui.update { it.copy(status = null) }

    fun repoKey(fullName: String): String = fullName.trim().lowercase()

    fun toggleRepoLock(fullName: String) {
        val key = repoKey(fullName)
        if (key.isBlank()) return
        val locked = !_ui.value.lockedRepos.contains(key)
        c.settings.update { settings ->
            settings.copy(
                lockedRepos = if (locked) settings.lockedRepos + key
                else settings.lockedRepos - key
            )
        }
        _ui.update {
            it.copy(
                lockedRepos = if (locked) it.lockedRepos + key else it.lockedRepos - key,
                status = if (locked) "Locked $fullName — delete disabled"
                else "Unlocked $fullName"
            )
        }
    }

    fun deleteRepo(repo: RepoDto) {
        val owner = repo.owner?.login?.trim().orEmpty()
        val name = repo.name?.trim().orEmpty()
        if (owner.isBlank() || name.isBlank()) {
            _ui.update { it.copy(status = "Repository details are incomplete") }
            return
        }
        val fullName = "$owner/$name"
        val key = repoKey(fullName)
        if (_ui.value.lockedRepos.contains(key)) {
            _ui.update { it.copy(status = "Locked repositories cannot be deleted") }
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(busy = true, status = "Deleting $fullName…") }
            c.github.deleteRepo(owner, name).onSuccess {
                c.settings.update { settings ->
                    settings.copy(lockedRepos = settings.lockedRepos - key)
                }
                _ui.update { state ->
                    state.copy(
                        busy = false,
                        repos = state.repos.filterNot { item ->
                            item.owner?.login?.equals(owner, ignoreCase = true) == true &&
                                item.name?.equals(name, ignoreCase = true) == true
                        },
                        lockedRepos = state.lockedRepos - key,
                        status = "Deleted $fullName from GitHub"
                    )
                }
            }.onFailure { error ->
                _ui.update {
                    it.copy(
                        busy = false,
                        status = "Delete failed: ${error.message ?: "unknown error"}"
                    )
                }
            }
        }
    }

    fun testRawUrl(url: String = "") {
        val settings = c.settings.state.value
        val direct = url.trim().ifBlank { settings.lastRawUrl.trim() }
        if (direct.isBlank()) {
            _ui.update {
                it.copy(status = "Not published yet — open a project and tap Save & Publish.")
            }
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(busy = true, status = "Testing Raw URL…") }
            val result = c.github.testUrl(direct)
            _ui.update {
                it.copy(
                    busy = false,
                    status = when {
                        result.ok -> "Raw URL reachable · HTTP ${result.statusCode}"
                        result.statusCode == 404 ->
                            "No published file at this URL yet. Open a project and tap Save & Publish."
                        else -> "Raw URL failed: ${result.message}"
                    }
                )
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch { c.db.historyDao().clear() }
    }
}
