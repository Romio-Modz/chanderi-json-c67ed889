// language: Kotlin, file: vm/DialogViewModel.kt, target: Android MVVM
package com.romio.remotecontrol.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.romio.remotecontrol.AppContainer
import com.romio.remotecontrol.data.local.DialogEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DialogViewModel(private val c: AppContainer) : ViewModel() {

    val dialogs = c.db.dialogDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun toggleEnabled(entity: DialogEntity, enabled: Boolean) {
        viewModelScope.launch {
            c.db.dialogDao().upsert(
                entity.copy(enabled = enabled, updatedAt = System.currentTimeMillis())
            )
        }
    }

    fun toggleVisible(entity: DialogEntity, visible: Boolean) {
        viewModelScope.launch {
            c.db.dialogDao().upsert(
                entity.copy(visible = visible, updatedAt = System.currentTimeMillis())
            )
        }
    }

    fun delete(entity: DialogEntity) {
        viewModelScope.launch { c.db.dialogDao().delete(entity) }
    }

    fun duplicate(entity: DialogEntity) {
        viewModelScope.launch {
            c.db.dialogDao().upsert(
                entity.copy(
                    id = java.util.UUID.randomUUID().toString(),
                    title = "${entity.title} copy",
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }
}
