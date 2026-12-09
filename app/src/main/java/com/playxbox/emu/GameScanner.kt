package com.playxbox.emu

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile

object GameScanner {
    private const val MAX_DEPTH = 3

    fun scan(context: Context, folder: Uri, console: Console): List<Game> {
        val root = DocumentFile.fromTreeUri(context, folder) ?: return emptyList()
        val out = mutableListOf<Game>()
        walk(root, console, 0, out)
        return out.sortedBy { it.name.lowercase() }
    }

    private fun walk(dir: DocumentFile, console: Console, depth: Int, out: MutableList<Game>) {
        if (depth > MAX_DEPTH) return
        for (f in dir.listFiles()) {
            if (f.isDirectory) {
                walk(f, console, depth + 1, out)
            } else {
                val name = f.name ?: continue
                val ext = name.substringAfterLast('.', "").lowercase()
                if (ext in console.extensions) {
                    out += Game(name.substringBeforeLast('.'), f.uri)
                }
            }
        }
    }
}
