package com.playxbox.emu

import android.net.Uri

enum class Console(
    val label: String,
    val accent: Long,
    val extensions: Set<String>,
    /** Package names to auto-detect if the emulator is already installed. */
    val knownPackages: List<String>,
    /** Where the user can download the emulator. */
    val downloadUrl: String
) {
    PS2(
        "PS2",
        0xFF3B6FF0,
        setOf("iso", "bin", "chd", "cso", "gz", "mdf", "nrg"),
        listOf("xyz.aethersx2.android"),
        "https://github.com/Trixarian/NetherSX2-classic/releases"
    ),
    PS3(
        "PS3",
        0xFFF28C28,
        setOf("iso", "pkg", "ps3"),
        listOf("com.sbro.emucorec"),
        "https://github.com/sashkinbro/EmuCoreC"
    ),
    XBOX360(
        "Xbox 360",
        0xFF2FB34A,
        setOf("iso", "xiso", "xex", "zar"),
        emptyList(),
        "https://github.com/Ashnar2602/X360-Mobile---OFFICIAL/releases"
    )
}

data class Game(val name: String, val uri: Uri)
