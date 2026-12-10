// language: Kotlin, file: util/JsonCodec.kt, target: Android (Gson)
package com.romio.remotecontrol.util

import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.romio.remotecontrol.data.model.DialogButton
import com.romio.remotecontrol.data.model.DialogConfig
import com.romio.remotecontrol.data.model.FeatureFlag
import com.romio.remotecontrol.data.model.RemoteConfig

/**
 * Single source of truth for the published configuration shape.
 * Everything the app publishes is built here so the visual and raw editors
 * can never drift apart.
 */
object JsonCodec {

    private val gson = GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create()

    fun isValid(raw: String): Boolean = try {
        if (raw.isBlank()) false else {
            JsonParser.parseString(raw)
            true
        }
    } catch (_: Exception) {
        false
    }

    fun pretty(raw: String): String = gson.toJson(JsonParser.parseString(raw))

    /**
     * Matches a bare (unquoted) date/datetime used as a JSON value, e.g.
     * `"valid_from": 09/12/2026` or `"date": 2026-12-09`.
     */
    private val unquotedDate = Regex(
        """(:\s*)(\d{1,4}[/.\-]\d{1,2}[/.\-]\d{1,4}(?:[ T]\d{1,2}:\d{2}(?::\d{2})?)?Z?)(\s*[,}\]])"""
    )
    private val trailingComma = Regex(""",(\s*[}\]])""")

    /**
     * Fixes the most common hand-written JSON mistakes so a config is not
     * rejected just because a date was typed without quotes. Only applied when
     * the original text is invalid; the caller can then validate the result.
     */
    fun repair(raw: String): String {
        var out = raw
        out = unquotedDate.replace(out) { m ->
            "${m.groupValues[1]}\"${m.groupValues[2]}\"${m.groupValues[3]}"
        }
        out = trailingComma.replace(out) { m -> m.groupValues[1] }
        return out
    }

    fun build(project: String, dialog: DialogConfig?, features: List<FeatureFlag>): String {
        val root = JsonObject()
        root.addProperty("project", project)
        root.addProperty("version", System.currentTimeMillis())

        if (dialog != null) {
            val d = JsonObject()
            d.addProperty("enabled", dialog.enabled && !isExpired(dialog))
            d.addProperty("visible", dialog.visible)
            d.addProperty("title", dialog.title)
            d.addProperty("message", dialog.message)
            d.addProperty("image", dialog.image)
            d.addProperty("background", dialog.background)
            d.addProperty("priority", dialog.priority)
            dialog.expiresAt?.let { d.addProperty("expires_at", it) }
            val buttons = JsonArray()
            dialog.buttons.forEach { b ->
                val bo = JsonObject()
                bo.addProperty("text", b.text)
                bo.addProperty("action", b.action)
                b.url?.takeIf { it.isNotBlank() }?.let { bo.addProperty("url", it) }
                buttons.add(bo)
            }
            d.add("buttons", buttons)
            root.add("dialog", d)
        }

        val f = JsonObject()
        features.forEach { f.addProperty(it.key, it.enabled) }
        root.add("features", f)

        return gson.toJson(root)
    }

    fun buildFromMap(project: String, dialog: JsonObject?, features: Map<String, Boolean>): String {
        val root = JsonObject()
        root.addProperty("project", project)
        root.addProperty("version", System.currentTimeMillis())
        dialog?.let { root.add("dialog", it) }
        val f = JsonObject()
        features.forEach { (k, v) -> f.addProperty(k, v) }
        root.add("features", f)
        return gson.toJson(root)
    }

    fun parseRemote(raw: String): RemoteConfig? = try {
        val root = JsonParser.parseString(raw).asJsonObject
        val dialog = root.getAsJsonObject("dialog")?.let { d ->
            val btns = mutableListOf<DialogButton>()
            d.getAsJsonArray("buttons")?.forEach { el ->
                val b = el.asJsonObject
                btns += DialogButton(
                    text = b.get("text")?.asString ?: "CLOSE",
                    action = b.get("action")?.asString ?: "dismiss",
                    url = b.get("url")?.takeIf { !it.isJsonNull }?.asString
                )
            }
            DialogConfig(
                enabled = d.get("enabled")?.asBoolean ?: true,
                visible = d.get("visible")?.asBoolean ?: true,
                title = d.get("title")?.asString ?: "",
                message = d.get("message")?.asString ?: "",
                image = d.get("image")?.asString ?: "",
                background = d.get("background")?.asString ?: "",
                buttons = btns.ifEmpty { listOf(DialogButton()) },
                priority = d.get("priority")?.asInt ?: 0,
                expiresAt = d.get("expires_at")?.takeIf { !it.isJsonNull }?.asLong
            )
        }
        val features = mutableMapOf<String, Boolean>()
        root.getAsJsonObject("features")?.entrySet()?.forEach { (k, v) ->
            runCatching { features[k] = v.asBoolean }
        }
        RemoteConfig(dialog, features)
    } catch (_: Exception) {
        null
    }

    fun buttonsToJson(buttons: List<DialogButton>): String {
        val arr = JsonArray()
        buttons.forEach { b ->
            val o = JsonObject()
            o.addProperty("text", b.text)
            o.addProperty("action", b.action)
            b.url?.takeIf { it.isNotBlank() }?.let { o.addProperty("url", it) }
            arr.add(o)
        }
        return gson.toJson(arr)
    }

    fun buttonsFromJson(raw: String): List<DialogButton> = try {
        val arr = JsonParser.parseString(raw).asJsonArray
        arr.map { el ->
            val o = el.asJsonObject
            DialogButton(
                text = o.get("text")?.asString ?: "CLOSE",
                action = o.get("action")?.asString ?: "dismiss",
                url = o.get("url")?.takeIf { !it.isJsonNull }?.asString
            )
        }
    } catch (_: Exception) {
        emptyList()
    }

    fun isExpired(dialog: DialogConfig): Boolean =
        dialog.expiresAt != null && dialog.expiresAt < System.currentTimeMillis()
}
