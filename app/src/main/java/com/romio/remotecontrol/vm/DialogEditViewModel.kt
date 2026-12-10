// language: Kotlin, file: vm/DialogEditViewModel.kt, target: Android MVVM
package com.romio.remotecontrol.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.romio.remotecontrol.AppContainer
import com.romio.remotecontrol.data.local.DialogEntity
import com.romio.remotecontrol.data.model.DialogButton
import com.romio.remotecontrol.util.JsonCodec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class DialogEditState(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "ROMIO MODZ",
    val message: String = "New update available!",
    val imageUrl: String = "",
    val background: String = "",
    val buttons: List<DialogButton> = listOf(
        DialogButton("UPDATE", "open_url", "https://example.com"),
        DialogButton("CLOSE", "dismiss")
    ),
    val enabled: Boolean = true,
    val visible: Boolean = true,
    val priority: Int = 0,
    val expiresInDays: Int = 0,
    val loaded: Boolean = false,
    val saved: Boolean = false,
    val error: String? = null
)

class DialogEditViewModel(private val c: AppContainer) : ViewModel() {

    private val _state = MutableStateFlow(DialogEditState())
    val state = _state.asStateFlow()

    fun load(id: String?) {
        if (_state.value.loaded) return
        if (id.isNullOrBlank()) {
            _state.update { it.copy(loaded = true) }
            return
        }
        viewModelScope.launch {
            val entity = c.db.dialogDao().findById(id)
            if (entity == null) {
                _state.update { it.copy(loaded = true, error = "Dialog not found") }
                return@launch
            }
            _state.value = DialogEditState(
                id = entity.id,
                title = entity.title,
                message = entity.message,
                imageUrl = entity.imageUrl,
                background = entity.background,
                buttons = JsonCodec.buttonsFromJson(entity.buttonsJson)
                    .ifEmpty { listOf(DialogButton()) },
                enabled = entity.enabled,
                visible = entity.visible,
                priority = entity.priority,
                expiresInDays = entity.expiresAt?.let { expires ->
                    val days = ((expires - System.currentTimeMillis()) / 86_400_000L).toInt()
                    days.coerceAtLeast(0)
                } ?: 0,
                loaded = true
            )
        }
    }

    fun update(transform: (DialogEditState) -> DialogEditState) {
        _state.update { transform(it) }
    }

    fun addButton() {
        _state.update { it.copy(buttons = it.buttons + DialogButton("BUTTON", "dismiss")) }
    }

    fun removeButton(index: Int) {
        _state.update {
            if (it.buttons.size <= 1) it
            else it.copy(buttons = it.buttons.filterIndexed { i, _ -> i != index })
        }
    }

    fun updateButton(index: Int, transform: (DialogButton) -> DialogButton) {
        _state.update { s ->
            s.copy(buttons = s.buttons.mapIndexed { i, b -> if (i == index) transform(b) else b })
        }
    }

    fun save(onSaved: () -> Unit) {
        val s = _state.value
        if (s.title.isBlank()) {
            _state.update { it.copy(error = "Title cannot be empty") }
            return
        }
        val expiresAt = if (s.expiresInDays > 0) {
            System.currentTimeMillis() + s.expiresInDays * 86_400_000L
        } else null
        viewModelScope.launch {
            c.db.dialogDao().upsert(
                DialogEntity(
                    id = s.id,
                    title = s.title.trim(),
                    message = s.message,
                    imageUrl = s.imageUrl.trim(),
                    background = s.background.trim(),
                    buttonsJson = JsonCodec.buttonsToJson(s.buttons),
                    enabled = s.enabled,
                    visible = s.visible,
                    priority = s.priority,
                    expiresAt = expiresAt,
                    updatedAt = System.currentTimeMillis()
                )
            )
            _state.update { it.copy(saved = true, error = null) }
            onSaved()
        }
    }
}
