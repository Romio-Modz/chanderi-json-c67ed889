// language: Kotlin, file: vm/FeatureViewModel.kt, target: Android MVVM
package com.romio.remotecontrol.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.romio.remotecontrol.AppContainer
import com.romio.remotecontrol.data.local.FeatureEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FeatureViewModel(private val c: AppContainer) : ViewModel() {

    val features = c.db.featureDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch { c.config.ensureDefaults() }
    }

    fun toggle(entity: FeatureEntity, enabled: Boolean) {
        viewModelScope.launch {
            c.db.featureDao().upsert(
                entity.copy(enabled = enabled, updatedAt = System.currentTimeMillis())
            )
        }
    }

    fun add(key: String, label: String, enabled: Boolean) {
        val cleanKey = key.trim().lowercase().replace(" ", "_")
        if (cleanKey.isBlank()) return
        viewModelScope.launch {
            c.db.featureDao().upsert(
                FeatureEntity(
                    key = cleanKey,
                    label = label.trim().ifBlank { cleanKey },
                    enabled = enabled
                )
            )
        }
    }

    fun remove(key: String) {
        viewModelScope.launch { c.db.featureDao().deleteByKey(key) }
    }
}
