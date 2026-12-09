package com.playxbox.emu

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.absoluteValue

private val Bg = Color(0xFF0E1116)
private val Panel = Color(0xFF1B1F27)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(background = Bg, surface = Bg)) {
                Surface(Modifier.fillMaxSize(), color = Bg) { Root() }
            }
        }
    }
}

diff --git a/app/src/main/java/com/playxbox/emu/MainActivity.kt b/app/src/main/java/com/playxbox/emu/MainActivity.kt
--- a/app/src/main/java/com/playxbox/emu/MainActivity.kt
+++ b/app/src/main/java/com/playxbox/emu/MainActivity.kt
@@
 @Composable
 fun Root() {
     val prefs = remember { Prefs(LocalContext.current) }
     var selected by rememberSaveable { mutableStateOf<String?>(null) }
     var booted by rememberSaveable { mutableStateOf(BOOT_ONLY_FIRST_RUN && prefs.bootSeen()) }
-    if (!booted) {
-        BootScreen { prefs.setBootSeen(); booted = true }
-        return
-    }
-    val c = selected?.let { Console.valueOf(it) }
-    if (c == null) {
-        HomeScreen(prefs) { selected = it.name }
+    if (booted) {
+        val c = selected?.let { Console.valueOf(it) }
+        if (c == null) {
+            HomeScreen(prefs) { selected = it.name }
+        } else {
+            BackHandler { selected = null }
+            LibraryScreen(c, prefs) { selected = null }
+        }
     } else {
-        BackHandler { selected = null }
-        LibraryScreen(c, prefs) { selected = null }
+        BootScreen(
+            onDone = {
+                prefs.setBootSeen()
+                booted = true
+            }
+        )
     }
}

/* ---------------- HOME: console carousel ---------------- */

@Composable
fun HomeScreen(prefs: Prefs, onOpen: (Console) -> Unit) {
    val ctx = LocalContext.current
    val consoles = Console.values()
    val pagerState = rememberPagerState { consoles.size }
    val scope = rememberCoroutineScope()
    val pageSize = 210.dp
    val sidePad = ((LocalConfiguration.current.screenWidthDp.dp - pageSize) / 2).coerceAtLeast(0.dp)

    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(vertical = 24.dp)
    ) {
        Column(Modifier.padding(horizontal = 24.dp)) {
            Text("PlaysXbox", fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Text(
                "Seluruh library game dalam satu launcher",
                color = Color.White.copy(alpha = 0.6f)
            )
        }
        Spacer(Modifier.weight(1f))

        HorizontalPager(
            state = pagerState,
            pageSize = PageSize.Fixed(pageSize),
            contentPadding = PaddingValues(horizontal = sidePad),
            pageSpacing = 8.dp
        ) { page ->
            val c = consoles[page]
            val offset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                .absoluteValue.coerceIn(0f, 1f)
            val scale = lerp(0.72f, 1f, 1f - offset)
            Box(
                Modifier
                    .size(pageSize)
                    .graphicsLayer { scaleX = scale; scaleY = scale; alpha = lerp(0.5f, 1f, 1f - offset) }
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(c.accent), Color(c.accent).copy(alpha = 0.45f))))
                    .clickable {
                        if (pagerState.currentPage == page) onOpen(c)
                        else scope.launch { pagerState.animateScrollToPage(page) }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(c.label, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
            }
        }

        Spacer(Modifier.weight(1f))

        val cur = consoles[pagerState.currentPage]
        val emu = prefs.emulator(cur) ?: cur.knownPackages.firstOrNull {
            ctx.packageManager.getLaunchIntentForPackage(it) != null
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(cur.label, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(
                if (emu != null) "Emulator: $emu" else "Emulator belum dipilih (buka lalu ⚙)",
                color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = { onOpen(cur) }) { Text("Buka library") }
        }
    }
}

/* ---------------- LIBRARY: game grid ---------------- */

@Composable
fun LibraryScreen(console: Console, prefs: Prefs, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val accent = Color(console.accent)

    var folder by remember(console) { mutableStateOf(prefs.romFolder(console)) }
    var emu by remember(console) {
        val saved = prefs.emulator(console)
        val auto = console.knownPackages.firstOrNull { ctx.packageManager.getLaunchIntentForPackage(it) != null }
        if (saved == null && auto != null) prefs.setEmulator(console, auto)
        mutableStateOf(saved ?: auto)
    }
    var games by remember(console) { mutableStateOf(emptyList<Game>()) }
    var loading by remember(console) { mutableStateOf(false) }
    var showMenu by remember(console) { mutableStateOf(false) }
    var showPicker by remember(console) { mutableStateOf(false) }

    val folderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            prefs.setRomFolder(console, uri.toString())
            folder = uri.toString()
        }
    }

    LaunchedEffect(console, folder) {
        val f = folder
        if (f == null) {
            games = emptyList()
        } else {
            loading = true
            games = withContext(Dispatchers.IO) {
                runCatching { GameScanner.scan(ctx, Uri.parse(f), console) }.getOrDefault(emptyList())
            }
            loading = false
        }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().background(Panel).padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("‹ Home") }
            Column(Modifier.weight(1f)) {
                Text(console.label, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = accent)
                Text("${games.size} game", fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f))
            }
            TextButton(onClick = { showMenu = true }) { Text("⚙ Pengaturan") }
        }

        Box(Modifier.fillMaxSize().padding(12.dp)) {
            when {
                loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                folder == null -> Text(
                    "Pilih folder ROM dulu lewat ⚙ Pengaturan.",
                    Modifier.align(Alignment.Center)
                )
                games.isEmpty() -> Text(
                    "Tidak ada game ditemukan di folder ini.",
                    Modifier.align(Alignment.Center)
                )
                else -> LazyVerticalGrid(
                    columns = GridCells.Adaptive(140.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(games, key = { it.uri.toString() }) { g ->
                        Column(Modifier.clickable {
                            Toast.makeText(ctx, EmulatorLauncher.launch(ctx, emu, g.uri), Toast.LENGTH_SHORT).show()
                        }) {
                            Box(
                                Modifier.fillMaxWidth().aspectRatio(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Brush.linearGradient(listOf(accent, Panel))),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(initials(g.name), fontSize = 36.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(g.name, maxLines = 2, overflow = TextOverflow.Ellipsis, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }

    if (showMenu) {
        AlertDialog(
            onDismissRequest = { showMenu = false },
            confirmButton = { TextButton(onClick = { showMenu = false }) { Text("Tutup") } },
            title = { Text("Pengaturan ${console.label}") },
            text = {
                Column {
                    TextButton(onClick = { showMenu = false; folderPicker.launch(null) }) { Text("Pilih folder ROM") }
                    TextButton(onClick = { showMenu = false; showPicker = true }) { Text("Pilih emulator") }
                    TextButton(onClick = {
                        showMenu = false
                        ctx.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(console.downloadUrl))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }) { Text("Unduh emulator ${console.label}") }
                    Text(
                        "Emulator: " + (emu ?: "belum dipilih"),
                        fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f)
                    )
                }
            }
        )
    }

    if (showPicker) {
        val apps = remember { EmulatorLauncher.installedApps(ctx) }
        AlertDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = { TextButton(onClick = { showPicker = false }) { Text("Tutup") } },
            title = { Text("Emulator untuk ${console.label}") },
            text = {
                LazyColumn {
                    items(apps, key = { it.pkg }) { a ->
                        Text(
                            a.label,
                            Modifier.fillMaxWidth().clickable {
                                prefs.setEmulator(console, a.pkg)
                                emu = a.pkg
                                showPicker = false
                            }.padding(vertical = 12.dp)
                        )
                    }
                }
            }
        )
    }
}

private fun initials(name: String): String =
    name.split(' ', '_', '-', '.').filter { it.isNotBlank() }.take(2)
        .joinToString("") { it.first().uppercase() }.ifEmpty { "?" }
