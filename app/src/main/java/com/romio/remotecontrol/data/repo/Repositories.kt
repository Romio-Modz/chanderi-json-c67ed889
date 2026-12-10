// language: Kotlin, file: data/repo/Repositories.kt, target: Android (MVVM, repository pattern)
package com.romio.remotecontrol.data.repo

import com.romio.remotecontrol.data.local.AppDatabase
import com.romio.remotecontrol.data.local.DialogEntity
import com.romio.remotecontrol.data.local.FeatureEntity
import com.romio.remotecontrol.data.local.JsonDocEntity
import com.romio.remotecontrol.data.model.DefaultFeatures
import com.romio.remotecontrol.data.model.DialogConfig
import com.romio.remotecontrol.data.model.FeatureFlag
import com.romio.remotecontrol.util.JsonCodec
import kotlinx.coroutines.flow.first

fun DialogEntity.toConfig(): DialogConfig = DialogConfig(
    id = id,
    enabled = enabled,
    visible = visible,
    title = title,
    message = message,
    image = imageUrl,
    background = background,
    buttons = JsonCodec.buttonsFromJson(buttonsJson).ifEmpty {
        listOf(com.romio.remotecontrol.data.model.DialogButton())
    },
    priority = priority,
    expiresAt = expiresAt
)

/**
 * Assembles the published configuration from the live Room state.
 * Also seeds the first-run defaults (feature flags + starter JSON document).
 */
class ConfigRepository(private val db: AppDatabase) {

    suspend fun ensureDefaults() {
        db.featureDao().insertIgnore(
            DefaultFeatures.entries.map { (key, label) ->
                FeatureEntity(
                    key = key,
                    label = label,
                    enabled = key != "module_two"
                )
            }
        )

        if (db.jsonDocDao().observeAll().first().isEmpty()) {
            val seedFeatures = DefaultFeatures.entries.map { (key, label) ->
                FeatureFlag(key, label, key != "module_two")
            }
            val content = JsonCodec.build(
                project = "romio-config",
                dialog = DialogConfig(
                    title = "ROMIO MODZ",
                    message = "New update available!",
                    buttons = listOf(
                        com.romio.remotecontrol.data.model.DialogButton(
                            "UPDATE", "open_url", "https://example.com"
                        ),
                        com.romio.remotecontrol.data.model.DialogButton("CLOSE", "dismiss")
                    )
                ),
                features = seedFeatures
            )
            db.jsonDocDao().upsert(
                JsonDocEntity(name = "config.json", content = content)
            )
        }
    }

    suspend fun buildRemote(project: String): String {
        val dialogs = db.dialogDao().observeAll().first()
        val features = db.featureDao().observeAll().first()
        val primary = dialogs
            .filter { it.enabled && it.visible && !JsonCodec.isExpired(it.toConfig()) }
            .maxByOrNull { it.priority }
        return JsonCodec.build(
            project = project,
            dialog = primary?.toConfig(),
            features = features.map { FeatureFlag(it.key, it.label, it.enabled) }
        )
    }
}
