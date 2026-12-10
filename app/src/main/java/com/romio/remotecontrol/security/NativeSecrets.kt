// language: Kotlin, file: security/NativeSecrets.kt
package com.romio.remotecontrol.security

/**
 * UI branding strings are XOR-obfuscated and served by libromio_native.so.
 * The encrypted byte arrays below are only a fallback for devices where
 * the native library cannot be loaded; plain text never appears in the APK.
 */
object NativeSecrets {

    private val libLoaded: Boolean = runCatching { System.loadLibrary("romio_native") }.isSuccess

    external fun native_telegram_label(): String
    external fun native_telegram_url(): String
    external fun native_telegram_scheme(): String
    external fun native_developer(): String

    private fun decode(data: IntArray): String {
        val key = intArrayOf(0x2B, 0x7E, 0x15, 0xA3, 0x49)
        val bytes = ByteArray(data.size)
        for (i in data.indices) {
            val v = (data[i] xor key[i % key.size] xor ((i * 37) and 0xFF)) and 0xFF
            bytes[i] = v.toByte()
        }
        return String(bytes, Charsets.UTF_8)
    }

    private val fallback_telegram_label = intArrayOf(97, 52, 54, 162, 253, 221, 213, 100, 171, 80, 60, 133, 204, 37, 61, 97, 67, 64, 122, 158, 174, 25, 85, 149, 93)
    val telegram_label: String
        get() = if (libLoaded) {
            runCatching { native_telegram_label() }.getOrNull()?.takeIf { it.isNotBlank() }
                ?: decode(fallback_telegram_label)
        } else {
            decode(fallback_telegram_label)
        }

    private val fallback_telegram_url = intArrayOf(67, 47, 43, 188, 174, 168, 143, 57, 255, 42, 52, 140, 134, 48, 32, 109, 71, 15, 102, 155, 160, 19, 65)
    val telegram_url: String
        get() = if (libLoaded) {
            runCatching { native_telegram_url() }.getOrNull()?.takeIf { it.isNotBlank() }
                ?: decode(fallback_telegram_url)
        } else {
            decode(fallback_telegram_url)
        }

    private val fallback_telegram_scheme = intArrayOf(95, 60, 101, 227, 242, 224, 197, 101, 228, 104, 47, 140, 150, 38, 32, 109, 79, 9, 87, 203, 189, 24, 86, 153, 94, 233, 209, 157, 203, 2)
    val telegram_scheme: String
        get() = if (libLoaded) {
            runCatching { native_telegram_scheme() }.getOrNull()?.takeIf { it.isNotBlank() }
                ?: decode(fallback_telegram_scheme)
        } else {
            decode(fallback_telegram_scheme)
        }

    private val fallback_developer = intArrayOf(111, 62, 41, 169, 177, 253, 208, 115, 239, 36, 27, 144, 137, 22, 39, 101, 14, 50, 86, 155, 166, 24, 27, 163, 89, 215, 213, 153, 199)
    val developer: String
        get() = if (libLoaded) {
            runCatching { native_developer() }.getOrNull()?.takeIf { it.isNotBlank() }
                ?: decode(fallback_developer)
        } else {
            decode(fallback_developer)
        }

}
