// language: Kotlin, file: vm/ProjectViewModel.kt, target: Android MVVM
package com.romio.remotecontrol.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.romio.remotecontrol.AppContainer
import com.romio.remotecontrol.data.local.ProjectEntity
import com.romio.remotecontrol.data.local.PublishHistoryEntity
import com.romio.remotecontrol.util.JsonCodec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.net.URI
import java.util.UUID

/** Supported project payload kinds shown in the type picker. */
object ProjectTypes {
    const val JSON = "JSON"
    const val CPP = "C++"
    const val DEX = "DEX"
    const val TEXT = "Text"

    val all = listOf(JSON, CPP, DEX, TEXT)

    fun extensionOf(type: String): String = when (type) {
        JSON -> "json"
        CPP -> "cpp"
        DEX -> "dex"
        else -> "txt"
    }
}

data class ProjectEditorState(
    val id: String? = null,
    val name: String = "",
    val type: String = ProjectTypes.JSON,
    val content: String = "",
    val rawUrl: String = "",
    val cdnUrl: String = "",
    val publishedPath: String = "",
    val repoName: String = "",
    val createdLink: Boolean = false,
    val locked: Boolean = false,
    val dirty: Boolean = false,
    val saving: Boolean = false,
    val publishing: Boolean = false,
    val status: String? = null
)

data class RestoreState(
    val running: Boolean = false,
    val message: String? = null
)

class ProjectViewModel(private val c: AppContainer) : ViewModel() {

    private val projectFlow = c.db.projectDao().observeAll()

    /** Prevents two publish taps from running at the same time. */
    @Volatile
    private var publishActive = false

    val projects = projectFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList<ProjectEntity>())

    private val _loaded = MutableStateFlow(false)
    val loaded = _loaded.asStateFlow()

    private val _editor = MutableStateFlow(ProjectEditorState())
    val editor = _editor.asStateFlow()

    private val _restore = MutableStateFlow(RestoreState())
    val restore = _restore.asStateFlow()

    val settings = c.settings.state

    init {
        viewModelScope.launch {
            projectFlow.collect { _loaded.value = true }
        }
    }

    fun open(id: String) {
        viewModelScope.launch {
            val project = c.db.projectDao().findById(id)
            if (project == null) {
                _editor.update { it.copy(status = "Project not found") }
                return@launch
            }
            _editor.value = ProjectEditorState(
                id = project.id,
                name = project.name,
                type = project.type,
                content = project.content,
                rawUrl = project.rawUrl,
                cdnUrl = cdnFrom(project.rawUrl),
                publishedPath = project.publishedPath,
                repoName = project.repoName,
                locked = project.locked
            )
        }
    }

    /** Pull-to-refresh for the editor; never discards unsaved edits. */
    fun refresh(id: String) {
        if (_editor.value.dirty) {
            _editor.update { it.copy(status = "Save or discard changes before refreshing") }
            return
        }
        open(id)
    }

    fun setName(value: String) = _editor.update {
        if (it.locked) it else it.copy(name = value, dirty = true)
    }

    fun setType(value: String) = _editor.update {
        if (it.locked) it else it.copy(type = value, dirty = true)
    }

    fun setContent(value: String) = _editor.update {
        if (it.locked) it else it.copy(content = value, dirty = true, status = null)
    }

    fun create(name: String, type: String, onCreated: (String) -> Unit) {
        val clean = name.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            val project = ProjectEntity(
                id = UUID.randomUUID().toString(),
                name = clean,
                type = type,
                content = if (type == ProjectTypes.JSON) "{\n  \n}" else ""
            )
            c.db.projectDao().upsert(project)
            onCreated(project.id)
        }
    }

    /**
     * Pulls every app-managed project back from GitHub. Useful after the app
     * data is cleared: the links and JSON files are still in the repositories.
     */
    fun restoreFromGitHub() {
        if (_restore.value.running) return
        val settings = c.settings.state.value
        if (!c.vault.hasToken()) {
            _restore.value = RestoreState(message = "Connect GitHub first (Settings → Manage)")
            return
        }
        val login = settings.githubLogin.ifBlank { settings.owner }.trim()
        if (login.isBlank()) {
            _restore.value = RestoreState(message = "Reconnect GitHub so the app knows your account")
            return
        }
        viewModelScope.launch {
            _restore.value = RestoreState(running = true, message = "GitHub se projects dhoondh rahe hain…")
            val found = c.github.restoreProjects(login).getOrElse { error ->
                _restore.value = RestoreState(
                    message = "Restore failed: ${error.message ?: "unknown error"}"
                )
                return@launch
            }
            if (found.isEmpty()) {
                _restore.value = RestoreState(
                    message = "GitHub par koi published project nahi mila"
                )
                return@launch
            }
            val existing = runCatching { c.db.projectDao().allOnce() }
                .getOrDefault(emptyList())
            val existingUrls = existing.map { it.rawUrl }.toMutableSet()
            val existingKeys = existing
                .map { it.repoName.lowercase() to it.publishedPath }
                .toMutableSet()
            var added = 0
            for (remote in found) {
                if (remote.rawUrl in existingUrls) continue
                val key = remote.repo.lowercase() to remote.path
                if (key in existingKeys) continue
                c.db.projectDao().upsert(
                    ProjectEntity(
                        id = UUID.randomUUID().toString(),
                        name = remote.name.ifBlank { remote.repo },
                        type = typeFromExtension(remote.extension),
                        content = remote.content,
                        rawUrl = remote.rawUrl,
                        publishedPath = remote.path,
                        repoName = remote.repo,
                        updatedAt = System.currentTimeMillis()
                    )
                )
                existingUrls += remote.rawUrl
                existingKeys += key
                added++
            }
            _restore.value = RestoreState(
                message = if (added > 0) {
                    "$added project(s) GitHub se restore ho gaye"
                } else {
                    "Sab projects pehle se maujood hain"
                }
            )
        }
    }

    private fun typeFromExtension(ext: String): String = when (ext.lowercase()) {
        "cpp" -> ProjectTypes.CPP
        "dex" -> ProjectTypes.DEX
        "txt" -> ProjectTypes.TEXT
        else -> ProjectTypes.JSON
    }

    fun save() {
        val s = _editor.value
        if (s.locked) {
            _editor.update { it.copy(status = "This project is locked") }
            return
        }
        if (s.name.isBlank()) {
            _editor.update { it.copy(status = "Give the project a name first") }
            return
        }
        viewModelScope.launch {
            _editor.update { it.copy(saving = true, status = "Saving…") }
            val id = s.id ?: UUID.randomUUID().toString()
            c.db.projectDao().upsert(
                ProjectEntity(
                    id = id,
                    name = s.name.trim(),
                    type = s.type,
                    content = s.content,
                    rawUrl = s.rawUrl,
                    publishedPath = s.publishedPath,
                    repoName = s.repoName,
                    locked = s.locked,
                    updatedAt = System.currentTimeMillis()
                )
            )
            _editor.update {
                it.copy(id = id, saving = false, dirty = false, status = "Saved on this device")
            }
        }
    }

    /** Creates this project's own raw link when it does not exist yet. */
    fun generateRawLink() {
        if (_editor.value.rawUrl.isNotBlank()) return
        publishContent()
    }

    /** Updates the published file; the existing raw link never changes. */
    fun publish() {
        if (_editor.value.rawUrl.isBlank()) {
            _editor.update { it.copy(status = "Generate Raw Link first") }
            return
        }
        publishContent()
    }

    private fun publishContent() {
        if (publishActive || _editor.value.publishing) return
        val s = _editor.value
        if (s.locked) {
            _editor.update { it.copy(status = "This project is locked") }
            return
        }
        if (s.name.isBlank()) {
            _editor.update { it.copy(status = "Give the project a name first") }
            return
        }
        if (s.content.isBlank()) {
            _editor.update { it.copy(status = "Add some code or JSON before publishing") }
            return
        }
        var content = s.content
        if (s.type == ProjectTypes.JSON && !JsonCodec.isValid(content)) {
            val repaired = JsonCodec.repair(content)
            content = repaired
            // Never block the user: paste it to GitHub even if a hand-written
            // config still has a quirk. The repaired text is written back into
            // the editor so the user can see exactly what was published.
            _editor.update {
                it.copy(
                    content = content,
                    dirty = content != s.content,
                    status = if (JsonCodec.isValid(content)) {
                        "JSON auto-fixed — publishing…"
                    } else {
                        "JSON still has minor issues — publishing as written…"
                    }
                )
            }
        }
        val settings = c.settings.state.value
        if (!c.vault.hasToken()) {
            _editor.update { it.copy(status = "Connect GitHub first (GitHub Manager)") }
            return
        }
        val ownerLogin = settings.githubLogin.ifBlank { settings.owner }.trim()
        if (ownerLogin.isBlank()) {
            _editor.update { it.copy(status = "Reconnect GitHub so the app knows your account") }
            return
        }
        publishActive = true
        viewModelScope.launch {
          try {
            _editor.update { it.copy(publishing = true, status = "Preparing GitHub repository…") }
            val id = s.id ?: UUID.randomUUID().toString()
            // Keep the project folder safely on this device even if the network
            // call fails; the raw URL is attached after a successful publish.
            c.db.projectDao().upsert(
                ProjectEntity(
                    id = id,
                    name = s.name.trim(),
                    type = s.type,
                    content = content,
                    rawUrl = s.rawUrl,
                    publishedPath = s.publishedPath,
                    repoName = s.repoName,
                    locked = s.locked,
                    updatedAt = System.currentTimeMillis()
                )
            )
            _editor.update { it.copy(id = id) }

            // Reuse the repository already owned by this project so updating
            // the JSON never changes its raw link. Only a brand-new project (or
            // a project migrated from an older version) gets a fresh, unique
            // repository name, which guarantees no two projects share a link.
            val existingRepo = s.repoName.trim().ifBlank { repoFromUrl(s.rawUrl) }
            val isNewLink = existingRepo.isBlank()
            val repoName = existingRepo.ifBlank { uniqueRepoName(s.name, id) }
            val repo = c.github.ensureRepo(ownerLogin, repoName).getOrElse { error ->
                _editor.update {
                    it.copy(
                        publishing = false,
                        status = "Publish failed: ${error.message ?: "repository error"}"
                    )
                }
                return@launch
            }
            val targetOwner = repo.owner?.login?.trim().orEmpty().ifBlank { ownerLogin }
            val targetRepo = repo.name?.trim().orEmpty().ifBlank { repoName }
            val branch = repo.defaultBranch?.trim().orEmpty().ifBlank { settings.branch }
            // Keep the exact published path so renaming a project does not move
            // the file and therefore does not change its raw link.
            val path = s.publishedPath.trim()
                .ifBlank { pathFromUrl(s.rawUrl) }
                .ifBlank { fileName(s.name, s.type) }
            val version = c.settings.bumpVersion()

            _editor.update { it.copy(status = "Publishing to $targetOwner/$targetRepo…") }
            val result = c.github.publish(
                owner = targetOwner,
                repo = targetRepo,
                branch = branch,
                path = path,
                json = content,
                message = "ROMIO project ${s.name.trim()} v$version",
                version = version
            )
            result.onSuccess { published ->
                c.db.projectDao().upsert(
                    ProjectEntity(
                        id = id,
                        name = s.name.trim(),
                        type = s.type,
                        content = content,
                        rawUrl = published.rawUrl,
                        publishedPath = published.path,
                        repoName = targetRepo,
                        locked = s.locked,
                        updatedAt = System.currentTimeMillis()
                    )
                )
                c.db.historyDao().insert(
                    PublishHistoryEntity(
                        project = s.name.trim(),
                        rawUrl = published.rawUrl,
                        version = published.version,
                        status = "published",
                        json = content
                    )
                )
                _editor.update {
                    it.copy(
                        id = id,
                        publishing = false,
                        dirty = false,
                        rawUrl = published.rawUrl,
                        cdnUrl = published.cdnUrl,
                        publishedPath = published.path,
                        repoName = targetRepo,
                        createdLink = isNewLink,
                        status = if (isNewLink) {
                            "Published v${published.version} · raw link created"
                        } else {
                            "Published v${published.version}"
                        }
                    )
                }
            }.onFailure { error ->
                _editor.update {
                    it.copy(
                        publishing = false,
                        status = "Publish failed: ${error.message ?: "unknown error"}"
                    )
                }
            }
          } finally {
            publishActive = false
          }
        }
    }

    fun toggleLock() {
        val s = _editor.value
        val id = s.id ?: return
        viewModelScope.launch {
            c.db.projectDao().upsert(
                ProjectEntity(
                    id = id,
                    name = s.name.trim(),
                    type = s.type,
                    content = s.content,
                    rawUrl = s.rawUrl,
                    publishedPath = s.publishedPath,
                    repoName = s.repoName,
                    locked = !s.locked,
                    updatedAt = System.currentTimeMillis()
                )
            )
            _editor.update {
                it.copy(
                    locked = !s.locked,
                    status = if (!s.locked) "Project locked" else "Project unlocked"
                )
            }
        }
    }

    /** Lock state is also togglable from Home without opening the editor. */
    fun setLocked(project: ProjectEntity, locked: Boolean) {
        viewModelScope.launch {
            c.db.projectDao().upsert(project.copy(locked = locked, updatedAt = System.currentTimeMillis()))
        }
    }

    fun deleteProject(project: ProjectEntity) {
        if (project.locked) return
        viewModelScope.launch { c.db.projectDao().deleteById(project.id) }
    }

    fun deleteCurrent() {
        val s = _editor.value
        val id = s.id ?: return
        if (s.locked) {
            _editor.update { it.copy(status = "This project is locked") }
            return
        }
        viewModelScope.launch {
            c.db.projectDao().deleteById(id)
            _editor.value = ProjectEditorState(status = "Project deleted")
        }
    }

    fun clearStatus() = _editor.update { it.copy(status = null) }

    private fun fileName(name: String, type: String): String {
        val base = name.trim()
            .ifBlank { "project" }
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
        val ext = ProjectTypes.extensionOf(type)
        return if (base.endsWith(".$ext", ignoreCase = true)) base else "$base.$ext"
    }

    /**
     * Builds a repository name that is unique to this project id. Two projects
     * with the same name therefore never share a raw link.
     */
    private fun uniqueRepoName(name: String, id: String): String {
        val base = name.trim()
            .lowercase()
            .replace(Regex("[^a-z0-9._-]+"), "-")
            .trim('-', '.', '_')
            .take(48)
            .ifBlank { "romio-project" }
        val suffix = id.replace("-", "").take(8).lowercase()
        return "$base-$suffix"
    }

    /** Extracts the repository name from any link the app may have stored. */
    private fun repoFromUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return ""
        return runCatching {
            val uri = URI(trimmed)
            val parts = uri.path.orEmpty().trim('/').split('/')
            when (uri.host) {
                "raw.githubusercontent.com" -> parts.getOrNull(1).orEmpty()
                "github.com" ->
                    if (parts.getOrNull(2) == "releases") parts.getOrNull(1).orEmpty() else ""
                "cdn.jsdelivr.net" ->
                    if (parts.getOrNull(0) == "gh") {
                        parts.getOrNull(2).orEmpty().substringBefore('@')
                    } else ""
                else -> ""
            }
        }.getOrNull().orEmpty()
    }

    /** Extracts the file path from any link the app may have stored. */
    private fun pathFromUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return ""
        return runCatching {
            val uri = URI(trimmed)
            val parts = uri.path.orEmpty().trim('/').split('/')
            when (uri.host) {
                "raw.githubusercontent.com" ->
                    if (parts.size > 3) parts.drop(3).joinToString("/") else ""
                "github.com" ->
                    if (parts.getOrNull(2) == "releases") parts.lastOrNull().orEmpty() else ""
                "cdn.jsdelivr.net" ->
                    if (parts.getOrNull(0) == "gh" && parts.size > 3) {
                        parts.drop(3).joinToString("/")
                    } else ""
                else -> ""
            }
        }.getOrNull().orEmpty()
    }

    /** Converts a GitHub raw link into its jsDelivr mirror, when possible. */
    private fun cdnFrom(raw: String): String {
        val prefix = "https://raw.githubusercontent.com/"
        if (!raw.startsWith(prefix)) return ""
        val parts = raw.removePrefix(prefix).split('/', limit = 4)
        if (parts.size < 4) return ""
        return "https://cdn.jsdelivr.net/gh/${parts[0]}/${parts[1]}@${parts[2]}/${parts[3]}"
    }
}
