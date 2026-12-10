// language: Kotlin, file: security/ShaikhCheck.kt
package com.romio.remotecontrol.security

import android.content.Context

/**
 * Package-name guard backed by libShaikhCheck.so.
 *
 * The expected package name is XOR-encrypted inside the native library. On
 * startup the library reads the real package name from the running Context and
 * compares it; any mismatch (repackaged / renamed APK) triggers a native trap.
 *
 * The library is loaded eagerly and without a try/catch on purpose: if the
 * guard library is removed, loading fails and the app cannot start either.
 */
object ShaikhCheck {
    init {
        System.loadLibrary("ShaikhCheck")
    }

    external fun verify(context: Context)
}
