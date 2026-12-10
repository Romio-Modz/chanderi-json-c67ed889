// language: Kotlin, file: vm/JsonEditorViewModel.kt, target: Android MVVM
package com.romio.remotecontrol.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.romio.remotecontrol.AppContainer
import com.romio.remotecontrol.data.local.JsonDocEntity
import com.romio.remotecontrol.data.local.PublishHistoryEntity
import com.romio.remotecontrol.data.local.SavedUrlEntity
import com.romio.remotecontrol.data.model.DialogButton
import com.romio.remotecontrol.data.model.DialogConfig
import com.romio.remotecontrol.util.JsonCodec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class JsonEditorState(
    val docs: List<JsonDocEntity> = emptyList(),
    val currentId: String? = null,
    val docName: String = "config.json",
    val text: String = "",
    val visualMode: Boolean = false,
    val isValid: Boolean = true,
    val dirty: Boolean = false,
    val status: String? = null,
    val publishing: Boolean = false,
    val lastPublishUrl: String = "",
    val lastPublishCdnUrl: String = "",
    val search: String = "",
    val replace: String = "",
    val canUndo: Boolean = false,
    val canRedo: Boolean = false
)

class JsonEditorViewModel(private val c: AppContainer) : ViewModel() {

    private val _state = MutableStateFlow(JsonEditorState())
    val state = _state.asStateFlow()

    private val undoStack = ArrayDeque<String>()
    private val redoStack = ArrayDeque<String>()

    init {
        viewModelScope.launch {
            c.config.ensureDefaults()
            val first = c.db.jsonDocDao().observeAll().first()
            if (first.isNotEmpty()) {
                loadDoc(first.first())
            }
            c.db.jsonDocDao().observeAll().collect { docs ->
                _state.update { it.copy(docs = docs) }
            }
        }
    }

    private fun loadDoc(doc: JsonDocEntity) {
        undoStack.clear()
        redoStack.clear()
        _state.update {
            it.copy(
                currentId = doc.id,
                docName = doc.name,
                text = doc.content,
                dirty = false,
                isValid = JsonCodec.isValid(doc.content),
                visualMode = false,
                canUndo = false,
                canRedo = false,
                status = null
            )
        }
    }

    fun selectDoc(doc: JsonDocEntity) = loadDoc(doc)

    fun onTextChange(newText: String) {
        val previous = _state.value.text
        if (previous == newText) return
        if (previous.isNotEmpty()) {
            undoStack.addLast(previous)
            if (undoStack.size > 200) undoStack.removeFirst()
        }
        redoStack.clear()
        _state.update {
            it.copy(
                text = newText,
                dirty = true,
                isValid = newText.isBlank() || JsonCodec.isValid(newText),
                canUndo = undoStack.isNotEmpty(),
                canRedo = false,
                status = null
            )
        }
    }

    /** Silent replacement used by formatters/visual edits; records one undo step. */
    private fun setText(newText: String) {
        val previous = _state.value.text
        if (previous == newText) return
        undoStack.addLast(previous)
        if (undoStack.size > 200) undoStack.removeFirst()
        redoStack.clear()
        _state.update {
            it.copy(
                text = newText,
                dirty = true,
                isValid = JsonCodec.isValid(newText),
                canUndo = true,
                canRedo = false
            )
        }
    }

    fun undo() {
        val previous = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(_state.value.text)
        _state.update {
            it.copy(
                text = previous,
                dirty = true,
                isValid = JsonCodec.isValid(previous),
                canUndo = undoStack.isNotEmpty(),
                canRedo = true
            )
        }
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(_state.value.text)
        _state.update {
            it.copy(
                text = next,
                dirty = true,
                isValid = JsonCodec.isValid(next),
                canUndo = true,
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    /** Pulls the Dialog Manager + Feature Manager state into the editor text. */
    fun syncFromManagers() {
        viewModelScope.launch {
            val project = c.settings.state.value.projectName
            val remote = c.config.buildRemote(project)
            setText(remote)
            _state.update {
                it.copy(status = "Synced from Dialog & Feature managers", visualMode = false)
            }
        }
    }

    fun format() {
        var text = _state.value.text
        if (!JsonCodec.isValid(text)) {
            text = JsonCodec.repair(text)
        }
        if (!JsonCodec.isValid(text)) {
            _state.update { it.copy(status = "Cannot format: invalid JSON") }
            return
        }
        setText(JsonCodec.pretty(text))
        _state.update { it.copy(status = "Formatted") }
    }

    fun validate() {
        val ok = JsonCodec.isValid(_state.value.text)
        _state.update {
            it.copy(
                isValid = ok,
                status = if (ok) "JSON is valid" else "Invalid JSON — check brackets, commas, quotes"
            )
        }
    }

    fun toggleMode() {
        val s = _state.value
        if (!s.visualMode && !JsonCodec.isValid(s.text)) {
            _state.update { it.copy(status = "Fix JSON errors before opening the visual editor") }
            return
        }
        _state.update { it.copy(visualMode = !it.visualMode, status = null) }
    }

    // ---------- Visual editor operations (mutate the same text the raw editor sees) ----------

    private fun mutate(block: (JsonObject) -> Unit) {
        val raw = _state.value.text
        val root = try {
            JsonParser.parseString(raw).asJsonObject
        } catch (_: Exception) {
            JsonObject()
        }
        block(root)
        setText(JsonCodec.pretty(root.toString()))
    }

    private fun ensureDialog(root: JsonObject): JsonObject =
        root.getAsJsonObject("dialog") ?: JsonObject().apply {
            addProperty("enabled", true)
            addProperty("visible", true)
            addProperty("title", "ROMIO MODZ")
            addProperty("message", "")
            addProperty("image", "")
            addProperty("background", "")
            addProperty("priority", 0)
            add("buttons", JsonArray())
            root.add("dialog", this)
        }

    private fun ensureFeatures(root: JsonObject): JsonObject =
        root.getAsJsonObject("features") ?: JsonObject().apply { root.add("features", this) }

    fun setDialogBool(field: String, value: Boolean) = mutate {
        ensureDialog(it).addProperty(field, value)
    }

    fun setDialogString(field: String, value: String) = mutate {
        ensureDialog(it).addProperty(field, value)
    }

    fun setDialogInt(field: String, value: Int) = mutate {
        ensureDialog(it).addProperty(field, value)
    }

    fun setFeature(key: String, value: Boolean) = mutate {
        ensureFeatures(it).addProperty(key, value)
    }

    fun addButton() = mutate {
        val d = ensureDialog(it)
        val arr = d.getAsJsonArray("buttons") ?: JsonArray().also { a -> d.add("buttons", a) }
        arr.add(JsonObject().apply {
            addProperty("text", "BUTTON")
            addProperty("action", "dismiss")
        })
    }

    fun updateButton(index: Int, field: String, value: String) = mutate {
        val arr = ensureDialog(it).getAsJsonArray("buttons") ?: return@mutate
        if (index !in 0 until arr.size()) return@mutate
        val btn = arr[index].asJsonObject
        if (field == "url" && value.isBlank()) btn.remove("url")
        else btn.addProperty(field, value)
    }

    fun removeButton(index: Int) = mutate {
        val d = ensureDialog(it)
        val arr = d.getAsJsonArray("buttons") ?: return@mutate
        if (index !in 0 until arr.size()) return@mutate
        val next = JsonArray()
        arr.forEachIndexed { i, el -> if (i != index) next.add(el) }
        d.add("buttons", next)
    }

    fun visualDialog(): DialogConfig? = JsonCodec.parseRemote(_state.value.text)?.dialog

    fun visualFeatures(): Map<String, Boolean> =
        JsonCodec.parseRemote(_state.value.text)?.features ?: emptyMap()

    // ---------- Search / replace ----------

    fun setSearch(value: String) = _state.update { it.copy(search = value) }
    fun setReplace(value: String) = _state.update { it.copy(replace = value) }

    fun replaceNext() {
        val s = _state.value
        if (s.search.isEmpty()) return
        val idx = s.text.indexOf(s.search)
        if (idx < 0) {
            _state.update { it.copy(status = "No match for \"${s.search}\"") }
            return
        }
        setText(s.text.replaceRange(idx, idx + s.search.length, s.replace))
        _state.update { it.copy(status = "Replaced 1 occurrence") }
    }

    fun replaceAll() {
        val s = _state.value
        if (s.search.isEmpty()) return
        val count = s.text.windowed(s.search.length, 1).count { it == s.search }
        if (count == 0) {
            _state.update { it.copy(status = "No match for \"${s.search}\"") }
            return
        }
        setText(s.text.replace(s.search, s.replace))
        _state.update { it.copy(status = "Replaced $count occurrence(s)") }
    }

    // ---------- Persistence / versioning ----------

    fun save() {
        val s = _state.value
        if (!JsonCodec.isValid(s.text)) {
            _state.update { it.copy(status = "Cannot save invalid JSON") }
            return
        }
        viewModelScope.launch {
            val id = s.currentId ?: UUID.randomUUID().toString()
            c.db.jsonDocDao().upsert(
                JsonDocEntity(
                    id = id,
                    name = s.docName,
                    content = s.text,
                    updatedAt = System.currentTimeMillis()
                )
            )
            _state.update {
                it.copy(
                    currentId = id,
                    dirty = false,
                    isValid = true,
                    status = "Saved ${it.docName}"
                )
            }
        }
    }

    fun createDoc(name: String) {
        val clean = if (name.endsWith(".json")) name.trim() else "${name.trim()}.json"
        if (clean.isBlank() || clean == ".json") return
        viewModelScope.launch {
            val content = JsonCodec.build(
                project = clean.removeSuffix(".json"),
                dialog = null,
                features = emptyList()
            )
            c.db.jsonDocDao().upsert(JsonDocEntity(name = clean, content = content))
        }
    }

    fun renameDoc(name: String) {
        val s = _state.value
        val clean = if (name.endsWith(".json")) name.trim() else "${name.trim()}.json"
        if (clean.isBlank() || s.currentId == null) return
        viewModelScope.launch {
            c.db.jsonDocDao().upsert(
                JsonDocEntity(
                    id = s.currentId,
                    name = clean,
                    content = s.text,
                    updatedAt = System.currentTimeMillis()
                )
            )
            _state.update { it.copy(docName = clean) }
        }
    }

    fun deleteDoc(doc: JsonDocEntity) {
        viewModelScope.launch {
            c.db.jsonDocDao().deleteById(doc.id)
            val remaining = c.db.jsonDocDao().observeAll().first()
            if (_state.value.currentId == doc.id) {
                if (remaining.isEmpty()) {
                    _state.update {
                        it.copy(currentId = null, docName = "config.json", text = "", dirty = false)
                    }
                } else {
                    loadDoc(remaining.first())
                }
            }
        }
    }

    fun importJson(raw: String) {
        var content = raw
        if (!JsonCodec.isValid(content)) content = JsonCodec.repair(content)
        if (!JsonCodec.isValid(content)) {
            _state.update { it.copy(status = "Import failed: invalid JSON") }
            return
        }
        val fixed = content
        viewModelScope.launch {
            val name = "imported-${System.currentTimeMillis()}.json"
            val doc = JsonDocEntity(name = name, content = JsonCodec.pretty(fixed))
            c.db.jsonDocDao().upsert(doc)
            loadDoc(doc)
            _state.update { it.copy(status = "Imported $name") }
        }
    }

    fun restore(history: PublishHistoryEntity) {
        setText(history.json)
        _state.update {
            it.copy(
                status = "Restored version ${history.version} — review, then publish",
                visualMode = false
            )
        }
    }

    fun publish(projectName: String) {
        var s = _state.value
        // Hand-written configs often contain dates like 09/12/2026 without
        // quotes. Repair them instead of refusing to publish; if the file still
        // has a quirk it is uploaded exactly as written.
        var text = s.text
        if (!JsonCodec.isValid(text)) {
            val repaired = JsonCodec.repair(text)
            if (JsonCodec.isValid(repaired)) {
                text = repaired
                setText(text)
                s = _state.value
            }
        }
        if (text.isBlank()) {
            _state.update { it.copy(status = "Write or import JSON first") }
            return
        }
        val settings = c.settings.state.value
        if (!c.vault.hasToken()) {
            _state.update { it.copy(status = "Connect GitHub first (GitHub Manager)") }
            return
        }
        val ownerLogin = settings.githubLogin.ifBlank { settings.owner }.trim()
        if (ownerLogin.isBlank()) {
            _state.update { it.copy(status = "Reconnect GitHub so the app knows your account") }
            return
        }
        viewModelScope.launch {
            _state.update {
                it.copy(
                    publishing = true,
                    status = if (JsonCodec.isValid(text)) "Publishing…"
                    else "Publishing as written (JSON has minor issues)…"
                )
            }
            // persist the exact payload before the network round-trip
            val id = s.currentId ?: UUID.randomUUID().toString()
            c.db.jsonDocDao().upsert(
                JsonDocEntity(id, s.docName, text, System.currentTimeMillis())
            )

            // Use the repository set in GitHub Manager when present; otherwise
            // give this config its own repository, same as project publishing.
            val repoName = settings.repo.trim().ifBlank {
                repoNameFor(projectName.ifBlank { s.docName.removeSuffix(".json") })
            }
            val repo = c.github.ensureRepo(ownerLogin, repoName).getOrElse { error ->
                _state.update {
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
            val path = if (settings.repo.isBlank() || settings.jsonPath.isBlank()) {
                s.docName
            } else {
                settings.jsonPath
            }

            val version = c.settings.bumpVersion()
            val result = c.github.publish(
                owner = targetOwner,
                repo = targetRepo,
                branch = branch,
                path = path,
                json = text,
                message = "ROMIO config v$version · ${s.docName}",
                version = version
            )
            result.onSuccess { published ->
                c.db.historyDao().insert(
                    PublishHistoryEntity(
                        project = projectName.ifBlank { settings.projectName },
                        rawUrl = published.rawUrl,
                        version = published.version,
                        status = "published",
                        json = text
                    )
                )
                c.db.savedUrlDao().upsert(
                    SavedUrlEntity(
                        name = s.docName,
                        project = projectName.ifBlank { settings.projectName },
                        url = published.rawUrl,
                        lastSync = System.currentTimeMillis()
                    )
                )
                _state.update {
                    it.copy(
                        currentId = id,
                        dirty = false,
                        publishing = false,
                        lastPublishUrl = published.rawUrl,
                        lastPublishCdnUrl = published.cdnUrl,
                        status = "Published v${published.version}"
                    )
                }
            }.onFailure { error ->
                _state.update {
                    it.copy(
                        publishing = false,
                        status = "Publish failed: ${error.message ?: "unknown error"}"
                    )
                }
            }
        }
    }

    /** GitHub repository name derived from a config/project name. */
    private fun repoNameFor(name: String): String {
        val base = name.trim()
            .lowercase()
            .replace(Regex("[^a-z0-9._-]+"), "-")
            .trim('-', '.', '_')
        return base.ifBlank { "romio-config" }
    }
}
