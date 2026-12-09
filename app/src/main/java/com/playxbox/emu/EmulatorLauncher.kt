package com.playxbox.emu

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract

data class InstalledApp(val label: String, val pkg: String)

object EmulatorLauncher {

    private const val NETHERSX2_PKG = "xyz.aethersx2.android"
    private const val NETHERSX2_ACTIVITY = "xyz.aethersx2.android.EmulationActivity"

    /** All apps that have a launcher icon, so the user can pick their emulator. */
    fun installedApps(context: Context): List<InstalledApp> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .map { InstalledApp(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
            .filter { it.pkg != context.packageName }
            .distinctBy { it.pkg }
            .sortedBy { it.label.lowercase() }
    }

    /** content://...externalstorage... document -> real file path (internal / SD card). */
    fun toFilePath(uri: Uri): String? {
        if (uri.authority != "com.android.externalstorage.documents") return null
        val id = runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull() ?: return null
        val vol = id.substringBefore(':')
        val rest = id.substringAfter(':', "")
        return if (vol.equals("primary", true)) "/storage/emulated/0/$rest" else "/storage/$vol/$rest"
    }

    /** Returns a message to show the user. */
    fun launch(context: Context, pkg: String?, game: Uri): String {
        if (pkg == null) return "Pilih emulator dulu (menu ⚙)"
        if (context.packageManager.getLaunchIntentForPackage(pkg) == null)
            return "Emulator belum terinstall"

        // 1) Emulator-specific direct boot
        if (pkg == NETHERSX2_PKG) {
            val path = toFilePath(game)
            if (path != null) {
                val i = Intent(Intent.ACTION_MAIN).apply {
                    component = ComponentName(pkg, NETHERSX2_ACTIVITY)
                    putExtra("bootPath", path)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                }
                try {
                    context.startActivity(i)
                    return "Menjalankan game..."
                } catch (_: Exception) {
                }
            }
        }

        // 2) Generic: hand the ROM to the emulator
        val view = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(game, "*/*")
            setPackage(pkg)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(view)
            return "Menjalankan game..."
        } catch (_: ActivityNotFoundException) {
        } catch (_: SecurityException) {
        }

        // 3) Fallback: just open the emulator
        val launch = context.packageManager.getLaunchIntentForPackage(pkg)!!
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launch)
        return "Emulator dibuka, pilih game dari dalam emulator"
    }
}
