// language: Kotlin, file: data/model/Models.kt, target: Android (Compose, MVVM)
package com.romio.remotecontrol.data.model

import java.util.UUID

/** One button rendered inside a remote dialog. action = dismiss | open_url | copy | update */
data class DialogButton(
    val text: String = "CLOSE",
    val action: String = "dismiss",
    val url: String? = null
)

data class DialogConfig(
    val id: String = UUID.randomUUID().toString(),
    val enabled: Boolean = true,
    val visible: Boolean = true,
    val title: String = "ROMIO MODZ",
    val message: String = "",
    val image: String = "",
    val background: String = "",
    val buttons: List<DialogButton> = listOf(DialogButton("CLOSE", "dismiss")),
    val priority: Int = 0,
    /** Epoch millis. Null = never expires. */
    val expiresAt: Long? = null
)

data class FeatureFlag(
    val key: String,
    val label: String,
    val enabled: Boolean
)

data class RemoteConfig(
    val dialog: DialogConfig? = null,
    val features: Map<String, Boolean> = emptyMap()
)

data class GithubUser(
    val login: String,
    val name: String?,
    val avatarUrl: String?
)

data class PublishResult(
    val rawUrl: String,
    val commitSha: String,
    val version: Int,
    val path: String = "",
    /** jsDelivr mirror of the same file. Works on networks that block raw.githubusercontent.com. */
    val cdnUrl: String = "",
    /** The actual raw.githubusercontent.com file URL (cached up to 5 minutes). */
    val fileUrl: String = ""
)

data class RemoteProject(
    val owner: String,
    val repo: String,
    val branch: String,
    val path: String,
    val name: String,
    val extension: String,
    val content: String,
    val rawUrl: String
)

data class UrlTestResult(
    val ok: Boolean,
    val statusCode: Int?,
    val message: String,
    val body: String? = null
)

data class AppSettings(
    val appName: String = "Remote Control",
    val darkTheme: Boolean = false,
    val animations: Boolean = true,
    val owner: String = "",
    val repo: String = "",
    val branch: String = "main",
    val jsonPath: String = "config.json",
    val projectName: String = "romio-config",
    val autoRefreshMinutes: Int = 0,
    val configVersion: Int = 1,
    val githubLogin: String = "",
    val lastRawUrl: String = "",
    /** Repositories the user locked inside the app so they cannot be deleted by mistake. */
    val lockedRepos: Set<String> = emptySet()
)

object DefaultFeatures {
    val entries = listOf(
        "premium_dialog" to "Premium Dialog",
        "update_notification" to "Update Notifications",
        "maintenance_mode" to "Maintenance Mode",
        "module_one" to "Module One",
        "module_two" to "Module Two"
    )
}
