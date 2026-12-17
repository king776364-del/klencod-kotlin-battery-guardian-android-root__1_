package com.batteryguardian.app

import java.io.BufferedReader
import java.io.InputStreamReader

class RootController {
    data class Capability(
        val rootAvailable: Boolean,
        val fastChargePath: String?,
        val chargeLimitPath: String?,
        val powerSaveAvailable: Boolean
    )

    private fun runRoot(command: String): String? = runCatching {
        val process = Runtime.getRuntime().exec(arrayOf("su", "-c", command))
        val output = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }
        process.waitFor()
        output.trim().takeIf { process.exitValue() == 0 }
    }.getOrNull()

    fun detect(): Capability {
        val id = runRoot("id") ?: return Capability(false, null, null, false)
        if (!id.contains("uid=0")) return Capability(false, null, null, false)

        val paths = runRoot("find /sys/class/power_supply -type f 2>/dev/null")?.lines().orEmpty()
        val fast = paths.firstOrNull { it.endsWith("constant_charge_current_max") || it.endsWith("fast_charge") }
        val limit = paths.firstOrNull { it.endsWith("charge_control_end_threshold") || it.endsWith("charge_limit") }
        return Capability(true, fast, limit, true)
    }

    /** لا يكتب في sysfs. التغيير الفعلي يحتاج مسارًا مؤكدًا لطراز الهاتف. */
    fun readValue(path: String): String? = runRoot("cat '$path'")
}
