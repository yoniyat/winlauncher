package com.example.winlauncher

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class AppInfo(val label: String, val pkg: String, val icon: ImageBitmap)

private val accents = listOf(
    Color(0xFF0078D4), Color(0xFF8E4EC6), Color(0xFF107C10), Color(0xFFE81123), Color(0xFFFF8C00)
)

class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("launcher", Context.MODE_PRIVATE)

    var pinned: List<String>?
        get() = sp.getString("pinned", null)?.split(",")?.filter { it.isNotEmpty() }
        set(v) { sp.edit().putString("pinned", v?.joinToString(",")).apply() }

    var dark: Boolean
        get() = sp.getBoolean("dark", true)
        set(v) { sp.edit().putBoolean("dark", v).apply() }

    var accent: Int
        get() = sp.getInt("accent", 0)
        set(v) { sp.edit().putInt("accent", v).apply() }
}

fun loadApps(ctx: Context): List<AppInfo> {
    val pm = ctx.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(intent, 0)
        .filter { it.activityInfo.packageName != ctx.packageName }
        .map {
            AppInfo(
                it.loadLabel(pm).toString(),
                it.activityInfo.packageName,
                it.loadIcon(pm).toBitmap(96, 96).asImageBitmap()
            )
        }
        .distinctBy { it.pkg }
        .sortedBy { it.label.lowercase() }
}

fun launchApp(ctx: Context, pkg: String) {
    ctx.packageManager.getLaunchIntentForPackage(pkg)?.let {
        it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(it)
    }
}

class MainActivity : ComponentActivity() {
    private val menuOpen = mutableStateOf(false)
    private val refresh = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { Launcher(menuOpen, refresh.intValue) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_MAIN) menuOpen.value = false
    }

    override fun onResume() {
        super.onResume()
        refresh.intValue++
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Launcher(menuOpen: MutableState<Boolean>, refresh: Int) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    var apps by remember { mutableStateOf(emptyList<AppInfo>()) }
    var pinnedPref by remember { mutableStateOf(prefs.pinned) }
    var dark by remember { mutableStateOf(prefs.dark) }
    var accentIdx by remember { mutableIntStateOf(prefs.accent) }
    var query by remember { mutableStateOf("") }
    var now by remember { mutableStateOf(LocalDateTime.now()) }

    LaunchedEffect(refresh) { apps = withContext(Dispatchers.IO) { loadApps(ctx) } }
    LaunchedEffect(Unit) { while (true) { now = LocalDateTime.now(); delay(1000) } }
    LaunchedEffect(menuOpen.value) { if (!menuOpen.value) query = "" }
    BackHandler(menuOpen.value) { menuOpen.value = false }

    val pinned = pinnedPref ?: apps.take(6).map { it.pkg }
    val pinnedApps = pinned.mapNotNull { p -> apps.find { it.pkg == p } }
    val results = if (query.isBlank()) apps else apps.filter { it.label.contains(query, ignoreCase = true) }

    val accent = accents[accentIdx % accents.size]
    val panel = if (dark) Color(0xF2202020) else Color(0xF2F3F3F3)
    val fieldBg = if (dark) Color(0xFF2D2D2D) else Color(0xFFFFFFFF)
    val text = if (dark) Color.White else Color(0xFF1A1A1A)

    val togglePin = { a: AppInfo ->
        val new = if (a.pkg in pinned) pinned - a.pkg else pinned + a.pkg
        pinnedPref = new
        prefs.pinned = new
        Toast.makeText(ctx, if (a.pkg in pinned) "Unpinned ${a.label}" else "Pinned ${a.label}", Toast.LENGTH_SHORT).show()
    }
    val open = { a: AppInfo -> menuOpen.value = false; launchApp(ctx, a.pkg) }

    Box(
        Modifier.fillMaxSize().background(
            Brush.linearGradient(listOf(Color(0xFF0B1F4B), accent, Color(0xFF6FB1FC)))
        )
    ) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.radialGradient(listOf(Color.White.copy(alpha = 0.18f), Color.Transparent))
            )
        )

        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Column(Modifier.weight(1f).fillMaxWidth().padding(28.dp)) {
                Text(
                    now.format(DateTimeFormatter.ofPattern("h:mm")),
                    color = Color.White, fontSize = 64.sp, fontWeight = FontWeight.Light
                )
                Text(
                    now.format(DateTimeFormatter.ofPattern("EEEE, MMMM d")),
                    color = Color.White.copy(alpha = 0.85f), fontSize = 16.sp
                )
            }

            // Taskbar
            Box(Modifier.fillMaxWidth().height(56.dp).background(panel)) {
                Box(Modifier.align(Alignment.Center).padding(horizontal = 64.dp)) {
                    LazyRow(
                        Modifier.wrapContentWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item {
                            Box(
                                Modifier.size(44.dp).clip(RoundedCornerShape(8.dp))
                                    .clickable { menuOpen.value = !menuOpen.value },
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(Modifier.size(20.dp)) {
                                    val g = size.width * 0.08f
                                    val q = (size.width - g) / 2
                                    val c = Color(0xFF4CC2FF)
                                    for (x in 0..1) for (y in 0..1) {
                                        drawRect(c, Offset(x * (q + g), y * (q + g)), Size(q, q))
                                    }
                                }
                            }
                        }
                        item {
                            Box(
                                Modifier.size(44.dp).clip(RoundedCornerShape(8.dp))
                                    .clickable { menuOpen.value = true },
                                contentAlignment = Alignment.Center
                            ) { Icon(Icons.Default.Search, null, tint = text) }
                        }
                        items(pinnedApps, key = { it.pkg }) { app ->
                            Box(
                                Modifier.size(44.dp).clip(RoundedCornerShape(8.dp))
                                    .combinedClickable(onClick = { open(app) }, onLongClick = { togglePin(app) }),
                                contentAlignment = Alignment.Center
                            ) { Image(app.icon, app.label, Modifier.size(30.dp)) }
                        }
                    }
                }
                Column(
                    Modifier.align(Alignment.CenterEnd).padding(end = 12.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(now.format(DateTimeFormatter.ofPattern("h:mm a")), color = text, fontSize = 11.sp)
                    Text(now.format(DateTimeFormatter.ofPattern("M/d/yyyy")), color = text, fontSize = 11.sp)
                }
            }
        }

        // Start menu overlay
        Box(Modifier.fillMaxSize().systemBarsPadding().padding(bottom = 60.dp)) {
            if (menuOpen.value) {
                Box(
                    Modifier.fillMaxSize().clickable(
                        interactionSource = remember { MutableInteractionSource() }, indication = null
                    ) { menuOpen.value = false }
                )
            }
            AnimatedVisibility(
                visible = menuOpen.value,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically { it / 4 } + fadeIn(),
                exit = slideOutVertically { it / 4 } + fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp), color = panel, shadowElevation = 12.dp,
                    modifier = Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.72f).padding(bottom = 8.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        TextField(
                            value = query, onValueChange = { query = it },
                            placeholder = { Text("Search apps") },
                            leadingIcon = { Icon(Icons.Default.Search, null) },
                            singleLine = true, shape = RoundedCornerShape(24.dp),
                            colors = TextFieldDefaults.colors(
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                focusedContainerColor = fieldBg, unfocusedContainerColor = fieldBg,
                                focusedTextColor = text, unfocusedTextColor = text
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { results.firstOrNull()?.let { open(it) } }),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        LazyVerticalGrid(GridCells.Fixed(4), Modifier.weight(1f)) {
                            if (query.isBlank()) {
                                item(span = { GridItemSpan(maxLineSpan) }) { Header("Pinned", text) }
                                items(pinnedApps, key = { "p" + it.pkg }) { AppTile(it, text, { a -> open(a) }, { a -> togglePin(a) }) }
                                item(span = { GridItemSpan(maxLineSpan) }) { Header("All apps", text) }
                                items(apps, key = { "a" + it.pkg }) { AppTile(it, text, { a -> open(a) }, { a -> togglePin(a) }) }
                            } else {
                                items(results, key = { it.pkg }) { AppTile(it, text, { a -> open(a) }, { a -> togglePin(a) }) }
                            }
                        }
                        Row(
                            Modifier.fillMaxWidth().padding(top = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Long-press to pin", color = text.copy(alpha = 0.6f), fontSize = 12.sp, modifier = Modifier.weight(1f))
                            TextButton(onClick = { dark = !dark; prefs.dark = dark }) {
                                Text(if (dark) "Light" else "Dark", color = text)
                            }
                            Box(
                                Modifier.size(26.dp).clip(CircleShape).background(accent).clickable {
                                    accentIdx = (accentIdx + 1) % accents.size; prefs.accent = accentIdx
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Header(title: String, color: Color) {
    Text(title, color = color, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(vertical = 8.dp))
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppTile(app: AppInfo, color: Color, onClick: (AppInfo) -> Unit, onLongClick: (AppInfo) -> Unit) {
    Column(
        Modifier.padding(2.dp).clip(RoundedCornerShape(8.dp))
            .combinedClickable(onClick = { onClick(app) }, onLongClick = { onLongClick(app) })
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(app.icon, app.label, Modifier.size(44.dp))
        Spacer(Modifier.height(4.dp))
        Text(app.label, color = color, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}
