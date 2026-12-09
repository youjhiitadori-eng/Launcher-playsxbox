package com.playxbox.emu

import android.content.Context

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("multiemu", Context.MODE_PRIVATE)

    fun romFolder(c: Console): String? = sp.getString("rom_${c.name}", null)
    fun setRomFolder(c: Console, uri: String) = sp.edit().putString("rom_${c.name}", uri).apply()

    fun emulator(c: Console): String? = sp.getString("emu_${c.name}", null)
    fun setEmulator(c: Console, pkg: String) = sp.edit().putString("emu_${c.name}", pkg).apply()

    fun bootSeen(): Boolean = sp.getBoolean("boot_seen", false)
    fun setBootSeen() = sp.edit().putBoolean("boot_seen", true).apply()
}
