package com.omnicast.remote

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.HapticFeedbackConstants
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

data class CustomButtonSpec(
    val id: String,
    val label: String,
    val actionKey: String,
    val colSpan: Int = 1,
    val heightDp: Int = 54,
    val shape: String = "rounded", // rounded, pill, circle, square, soft
    val finish: String = "graphite" // graphite, accent, crimson, emerald, cobalt, stealth
)

data class StreamTargetOption(
    val id: String,
    val label: String,
    val actionKey: String
)

data class TvMacro(
    val id: String,
    val name: String,
    val steps: List<Pair<String, String>>
)

private val STREAM_TARGETS = listOf(
    StreamTargetOption("youtube", "YouTube", "AppYouTube"),
    StreamTargetOption("netflix", "Netflix", "AppNetflix"),
    StreamTargetOption("prime", "Prime", "AppPrime"),
    StreamTargetOption("disney", "Disney+", "AppDisney"),
    StreamTargetOption("hulu", "Hulu", "AppHulu"),
    StreamTargetOption("tubi", "Tubi", "AppTubi"),
    StreamTargetOption("watchfree", "WatchFree+", "AppWatchFree"),
    StreamTargetOption("all", "All TV", "Search")
)

private val CATALOG_BUTTONS = listOf(
    "Power" to "Power",
    "Power On" to "PowerOn",
    "Power Off" to "PowerOff",
    "Input" to "InputCycle",
    "HDMI 1" to "InputHDMI1",
    "HDMI 2" to "InputHDMI2",
    "HDMI 3" to "InputHDMI3",
    "Vol +" to "VolumeUp",
    "Vol -" to "VolumeDown",
    "Mute" to "VolumeMute",
    "CH +" to "ChannelUp",
    "CH -" to "ChannelDown",
    "Home" to "Home",
    "Back" to "Back",
    "Menu" to "Info",
    "OK" to "Select",
    "Up" to "Up",
    "Down" to "Down",
    "Left" to "Left",
    "Right" to "Right",
    "Play" to "Play",
    "Pause" to "Pause",
    "Rewind" to "Rev",
    "Forward" to "Fwd",
    "Replay" to "InstantReplay",
    "Captions" to "ClosedCaptions",
    "Picture" to "PictureMode",
    "Audio" to "AudioMode",
    "YouTube" to "AppYouTube",
    "Netflix" to "AppNetflix",
    "Prime Video" to "AppPrime",
    "Disney+" to "AppDisney",
    "Hulu" to "AppHulu",
    "Tubi" to "AppTubi",
    "WatchFree+" to "AppWatchFree"
)

private fun defaultCustomButtons(): List<CustomButtonSpec> = listOf(
    CustomButtonSpec("pwr", "Power", "Power", colSpan = 1, heightDp = 54, shape = "pill", finish = "crimson"),
    CustomButtonSpec("input", "Input", "InputCycle", colSpan = 1, heightDp = 54, shape = "rounded", finish = "graphite"),
    CustomButtonSpec("home", "Home", "Home", colSpan = 1, heightDp = 54, shape = "rounded", finish = "accent"),
    CustomButtonSpec("mute", "Mute", "VolumeMute", colSpan = 1, heightDp = 54, shape = "pill", finish = "stealth"),
    CustomButtonSpec("vol_dn", "Vol -", "VolumeDown", colSpan = 1, heightDp = 64, shape = "soft", finish = "graphite"),
    CustomButtonSpec("vol_up", "Vol +", "VolumeUp", colSpan = 1, heightDp = 64, shape = "soft", finish = "cobalt"),
    CustomButtonSpec("ch_dn", "CH -", "ChannelDown", colSpan = 1, heightDp = 54, shape = "rounded", finish = "graphite"),
    CustomButtonSpec("ch_up", "CH +", "ChannelUp", colSpan = 1, heightDp = 54, shape = "rounded", finish = "graphite"),
    CustomButtonSpec("back", "Back", "Back", colSpan = 1, heightDp = 52, shape = "rounded", finish = "stealth"),
    CustomButtonSpec("menu", "Menu", "Info", colSpan = 1, heightDp = 52, shape = "rounded", finish = "stealth"),
    CustomButtonSpec("play", "Play / Pause", "Play", colSpan = 2, heightDp = 56, shape = "pill", finish = "emerald"),
    CustomButtonSpec("cc", "Captions", "ClosedCaptions", colSpan = 1, heightDp = 50, shape = "square", finish = "graphite"),
    CustomButtonSpec("pic", "Picture", "PictureMode", colSpan = 1, heightDp = 50, shape = "square", finish = "graphite"),
    CustomButtonSpec("youtube", "YouTube", "AppYouTube", colSpan = 1, heightDp = 54, shape = "rounded", finish = "crimson"),
    CustomButtonSpec("netflix", "Netflix", "AppNetflix", colSpan = 1, heightDp = 54, shape = "rounded", finish = "crimson"),
    CustomButtonSpec("wf", "WatchFree+", "AppWatchFree", colSpan = 2, heightDp = 54, shape = "pill", finish = "accent"),
    CustomButtonSpec("prime", "Prime Video", "AppPrime", colSpan = 1, heightDp = 52, shape = "rounded", finish = "cobalt"),
    CustomButtonSpec("disney", "Disney+", "AppDisney", colSpan = 1, heightDp = 52, shape = "rounded", finish = "cobalt")
)

private fun loadCustomButtons(prefs: SharedPreferences): List<CustomButtonSpec> {
    val raw = prefs.getString("custom_buttons_json_v2", null) ?: return defaultCustomButtons()
    return try {
        val arr = JSONArray(raw)
        if (arr.length() == 0) return defaultCustomButtons()
        val parsed = mutableListOf<CustomButtonSpec>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            parsed.add(
                CustomButtonSpec(
                    id = obj.getString("id"),
                    label = obj.getString("label"),
                    actionKey = obj.getString("actionKey"),
                    colSpan = obj.optInt("colSpan", 1).coerceIn(1, 4),
                    heightDp = obj.optInt("heightDp", 54).coerceIn(42, 108),
                    shape = obj.optString("shape", "rounded"),
                    finish = obj.optString("finish", "graphite")
                )
            )
        }
        parsed
    } catch (_: Exception) {
        defaultCustomButtons()
    }
}

private fun saveCustomButtons(prefs: SharedPreferences, buttons: List<CustomButtonSpec>) {
    val arr = JSONArray()
    buttons.forEach { btn ->
        arr.put(
            JSONObject().apply {
                put("id", btn.id)
                put("label", btn.label)
                put("actionKey", btn.actionKey)
                put("colSpan", btn.colSpan)
                put("heightDp", btn.heightDp)
                put("shape", btn.shape)
                put("finish", btn.finish)
            }
        )
    }
    prefs.edit().putString("custom_buttons_json_v2", arr.toString()).apply()
}

private fun shapeForKey(shapeKey: String): Shape = when (shapeKey) {
    "pill" -> RoundedCornerShape(999.dp)
    "circle" -> CircleShape
    "square" -> RoundedCornerShape(4.dp)
    "soft" -> RoundedCornerShape(22.dp)
    else -> RoundedCornerShape(12.dp)
}

private fun colorForFinish(finishKey: String): Color = when (finishKey) {
    "accent" -> Color(0xFFF97316)
    "crimson" -> Color(0xFF7F1D1D)
    "emerald" -> Color(0xFF065F46)
    "cobalt" -> Color(0xFF1E3A8A)
    "stealth" -> Color(0xFF12151B)
    else -> Color(0xFF1B2028)
}

private fun buildGridRows(buttons: List<CustomButtonSpec>, maxCols: Int): List<List<CustomButtonSpec>> {
    val rows = mutableListOf<List<CustomButtonSpec>>()
    var currentRow = mutableListOf<CustomButtonSpec>()
    var usedCols = 0

    for (btn in buttons) {
        val span = btn.colSpan.coerceIn(1, maxCols)
        if (usedCols + span > maxCols && currentRow.isNotEmpty()) {
            rows.add(currentRow)
            currentRow = mutableListOf()
            usedCols = 0
        }
        currentRow.add(btn)
        usedCols += span
        if (usedCols >= maxCols) {
            rows.add(currentRow)
            currentRow = mutableListOf()
            usedCols = 0
        }
    }
    if (currentRow.isNotEmpty()) {
        rows.add(currentRow)
    }
    return rows
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            OmniCastAndroidApp()
        }
    }
}

@Composable
fun OmniCastAndroidApp() {
    val view = LocalView.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val prefs = remember { context.getSharedPreferences("omnicast_55s4v1_prefs", Context.MODE_PRIVATE) }
    val hasIrBlaster = remember { VizioIrBlaster.hasIrEmitter(context) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var tvIp by remember { mutableStateOf(prefs.getString("tv_ip", "192.168.1.114") ?: "192.168.1.114") }
    var tvPort by remember { mutableIntStateOf(prefs.getInt("tv_port", 7345)) }
    var authToken by remember { mutableStateOf(prefs.getString("vizio_auth_token", "") ?: "") }
    var preferIr by remember { mutableStateOf(false) }

    var activeCodeBank by remember { mutableStateOf(OnnTvDatabase.codeBanks.first()) }
    var statusText by remember {
        mutableStateOf(
            if (authToken.isNotBlank()) "Paired · Onn. 55S4V1 (W4K55M-1030)"
            else "Preprogrammed · Onn. 55S4V1 (Code 1758)"
        )
    }

    // Stream search state
    var streamQuery by remember { mutableStateOf("") }
    var selectedStreamTarget by remember { mutableStateOf(STREAM_TARGETS.first()) }
    var isSearchingStream by remember { mutableStateOf(false) }
    var recentSearches by remember { mutableStateOf(listOf("4K HDR Demo", "Live News", "Lo-Fi Beats")) }

    // Custom Remote state (persisted)
    var customButtons by remember { mutableStateOf(loadCustomButtons(prefs)) }
    var customGridCols by remember { mutableIntStateOf(prefs.getInt("custom_grid_cols", 3).coerceIn(2, 4)) }
    var isCustomizeMode by remember { mutableStateOf(false) }
    var selectedCustomBtnId by remember { mutableStateOf<String?>(null) }
    var swapSourceId by remember { mutableStateOf<String?>(null) }
    var showAddCatalog by remember { mutableStateOf(false) }

    // Pairing flow state
    var pendingChallenge by remember { mutableStateOf<VizioPairingChallenge?>(null) }
    var pinInput by remember { mutableStateOf("") }
    var pairingFeedback by remember { mutableStateOf<String?>(null) }
    var isPairingBusy by remember { mutableStateOf(false) }

    val macros = remember {
        mutableStateListOf(
            TvMacro("m1", "Movie Night (Netflix)", listOf("Power On" to "PowerOn", "Picture Mode" to "PictureMode", "Netflix" to "AppNetflix")),
            TvMacro("m2", "WatchFree+ Live TV", listOf("Power On" to "PowerOn", "WatchFree+" to "AppWatchFree")),
            TvMacro("m3", "Console Gaming", listOf("Power On" to "PowerOn", "Switch Input" to "InputCycle", "Picture Mode" to "PictureMode")),
            TvMacro("m4", "Bedtime All Off", listOf("Mute" to "VolumeMute", "Power Off" to "PowerOff"))
        )
    }

    fun updateCustomButtons(next: List<CustomButtonSpec>) {
        customButtons = next
        saveCustomButtons(prefs, next)
    }

    fun updateGridCols(cols: Int) {
        val safeCols = cols.coerceIn(2, 4)
        customGridCols = safeCols
        prefs.edit().putInt("custom_grid_cols", safeCols).apply()
    }

    fun saveTvConfig(newIp: String, newPort: Int, newToken: String = authToken) {
        tvIp = newIp
        tvPort = newPort
        authToken = newToken
        prefs.edit()
            .putString("tv_ip", newIp)
            .putInt("tv_port", newPort)
            .putString("vizio_auth_token", newToken)
            .apply()
    }

    fun dispatchKey(label: String, actionKey: String) {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        if (preferIr && hasIrBlaster) {
            val irOk = VizioIrBlaster.transmitAction(context, actionKey)
            statusText = if (irOk) "IR Sent $label · 0x20DF" else "IR code unavailable for $label"
            return
        }
        statusText = "Sending $label → $tvIp:$tvPort..."
        scope.launch {
            val ok = WifiTvController.sendCommand(tvIp, tvPort, actionKey, authToken.ifBlank { null })
            statusText = when {
                ok -> "Sent $label · 55S4V1 OK"
                hasIrBlaster && VizioIrBlaster.transmitAction(context, actionKey) ->
                    "Wi-Fi timeout — Sent $label via IR Blaster"
                tvPort in setOf(7345, 9000) && authToken.isBlank() ->
                    "Open Pair TV tab to enter 4-digit TV PIN first"
                else -> "No response from $tvIp:$tvPort"
            }
        }
    }

    fun runStreamSearch(queryOverride: String? = null) {
        val q = (queryOverride ?: streamQuery).trim()
        if (q.isEmpty()) return
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        isSearchingStream = true
        statusText = "Searching ${selectedStreamTarget.label} for \"$q\"..."
        recentSearches = (listOf(q) + recentSearches.filterNot { it.equals(q, ignoreCase = true) }).take(5)
        scope.launch {
            val result = WifiTvController.searchStream(
                ip = tvIp,
                port = tvPort,
                query = q,
                appActionKey = selectedStreamTarget.actionKey,
                authToken = authToken.ifBlank { null }
            )
            isSearchingStream = false
            statusText = result.message
        }
    }

    fun sendTypedTextOnly() {
        val q = streamQuery.trim()
        if (q.isEmpty()) return
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        isSearchingStream = true
        statusText = "Typing \"$q\" on TV..."
        scope.launch {
            val ok = WifiTvController.sendText(tvIp, tvPort, q, authToken.ifBlank { null })
            isSearchingStream = false
            statusText = if (ok) "Typed \"$q\" on TV" else "Open TV keyboard first or check Wi-Fi"
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            val mapped = WifiTvController.parseVoiceCommand(spoken)
            if (mapped.isNotEmpty()) {
                statusText = "Voice \"$spoken\" → ${mapped.joinToString()}"
                mapped.forEach { key -> dispatchKey("Voice", key) }
            } else {
                statusText = "Voice \"$spoken\" not matched"
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak TV Command (e.g. Open WatchFree, Volume up)")
            }
            voiceLauncher.launch(intent)
        }
    }

    val bgDark = Color(0xFF0B0D10)
    val surfaceDark = Color(0xFF13161B)
    val keyDark = Color(0xFF1B2028)
    val accentOrange = Color(0xFFF97316)

    Scaffold(
        containerColor = bgDark,
        bottomBar = {
            NavigationBar(containerColor = surfaceDark) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.SettingsRemote, contentDescription = "Remote") },
                    label = { Text("Remote", maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 11.sp) }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Tune, contentDescription = "Custom") },
                    label = { Text("Custom", maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 11.sp) }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.List, contentDescription = "Codes") },
                    label = { Text("Codes", maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 11.sp) }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.Wifi, contentDescription = "Pair TV") },
                    label = { Text("Pair TV", maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 11.sp) }
                )
                NavigationBarItem(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 },
                    icon = { Icon(Icons.Default.Bolt, contentDescription = "Macros") },
                    label = { Text("Macros", maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 11.sp) }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            // Top Header Summary
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Onn. VIZIO 55S4V1",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$tvIp:$tvPort · $statusText",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = {
                        val hasPerm = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            }
                            voiceLauncher.launch(intent)
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(accentOrange)
                ) {
                    Icon(Icons.Default.Mic, contentDescription = "Voice Command", tint = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (selectedTab) {
                0 -> {
                    // Remote Control Tab: D-Pad + Stream Search Box + Quick Launchers
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (hasIrBlaster && preferIr) "Mode: Infrared (0x20DF)" else "W4K55M-1030 · SmartCast",
                                    color = Color(0xFFCBD5E1),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (hasIrBlaster) {
                                        TextButton(onClick = { preferIr = !preferIr }) {
                                            Text(if (preferIr) "Use Wi-Fi" else "Use IR", color = Color(0xFF38BDF8))
                                        }
                                    }
                                    TextButton(onClick = { selectedTab = 1; isCustomizeMode = true }) {
                                        Text("Custom Studio", color = accentOrange)
                                    }
                                }
                            }
                        }

                        // Search YouTube & Streams Box
                        item {
                            StreamSearchCard(
                                query = streamQuery,
                                onQueryChange = { streamQuery = it },
                                selectedTarget = selectedStreamTarget,
                                onSelectTarget = { selectedStreamTarget = it },
                                isBusy = isSearchingStream,
                                recentSearches = recentSearches,
                                onSearch = { runStreamSearch() },
                                onSendTextOnly = { sendTypedTextOnly() },
                                onPickRecent = { q ->
                                    streamQuery = q
                                    runStreamSearch(q)
                                },
                                surfaceDark = surfaceDark,
                                keyDark = keyDark,
                                accentOrange = accentOrange
                            )
                        }

                        // Tactile D-Pad Ring
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(184.dp)
                                        .clip(CircleShape)
                                        .background(surfaceDark)
                                        .border(1.dp, Color(0xFF27272A), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    IconButton(
                                        onClick = { dispatchKey("Up", "Up") },
                                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp)
                                    ) {
                                        Icon(Icons.Default.KeyboardArrowUp, "Up", tint = Color.White)
                                    }
                                    IconButton(
                                        onClick = { dispatchKey("Down", "Down") },
                                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp)
                                    ) {
                                        Icon(Icons.Default.KeyboardArrowDown, "Down", tint = Color.White)
                                    }
                                    IconButton(
                                        onClick = { dispatchKey("Left", "Left") },
                                        modifier = Modifier.align(Alignment.CenterStart).padding(start = 6.dp)
                                    ) {
                                        Icon(Icons.Default.KeyboardArrowLeft, "Left", tint = Color.White)
                                    }
                                    IconButton(
                                        onClick = { dispatchKey("Right", "Right") },
                                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = 6.dp)
                                    ) {
                                        Icon(Icons.Default.KeyboardArrowRight, "Right", tint = Color.White)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(68.dp)
                                            .clip(CircleShape)
                                            .background(accentOrange)
                                            .clickable { dispatchKey("OK", "Select") },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("OK", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        // Quick Core Rows
                        val quickRows = customButtons.take(10).chunked(2)
                        items(quickRows) { pair ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                pair.forEach { btn ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(shapeForKey(btn.shape))
                                            .background(colorForFinish(btn.finish))
                                            .clickable { dispatchKey(btn.label, btn.actionKey) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = btn.label,
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // Fully Customizable Universal Remote Tab
                    val selectedBtn = customButtons.find { it.id == selectedCustomBtnId }
                    val gridRows = remember(customButtons, customGridCols) {
                        buildGridRows(customButtons, customGridCols)
                    }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Top Controls Bar (Use / Customize + Grid Columns + Add / Reset)
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(surfaceDark)
                                    .border(1.dp, Color(0xFF27272A), RoundedCornerShape(14.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Custom Universal Remote",
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ChipButton(
                                            label = if (isCustomizeMode) "Done" else "Customize",
                                            selected = isCustomizeMode,
                                            accent = accentOrange,
                                            onClick = {
                                                isCustomizeMode = !isCustomizeMode
                                                if (!isCustomizeMode) {
                                                    swapSourceId = null
                                                    selectedCustomBtnId = null
                                                    showAddCatalog = false
                                                }
                                            }
                                        )
                                    }
                                }

                                if (isCustomizeMode) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("Cols:", color = Color(0xFF94A3B8), fontSize = 12.sp)
                                            listOf(2, 3, 4).forEach { cols ->
                                                ChipButton(
                                                    label = "${cols}x",
                                                    selected = customGridCols == cols,
                                                    accent = accentOrange,
                                                    onClick = { updateGridCols(cols) }
                                                )
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            ChipButton(
                                                label = if (showAddCatalog) "Close" else "+ Add",
                                                selected = showAddCatalog,
                                                accent = Color(0xFF10B981),
                                                onClick = { showAddCatalog = !showAddCatalog }
                                            )
                                            ChipButton(
                                                label = "Reset",
                                                selected = false,
                                                accent = accentOrange,
                                                onClick = {
                                                    updateCustomButtons(defaultCustomButtons())
                                                    swapSourceId = null
                                                    selectedCustomBtnId = null
                                                    statusText = "Reset custom remote layout"
                                                }
                                            )
                                        }
                                    }

                                    Text(
                                        text = if (swapSourceId != null) {
                                            "Tap a second button to swap positions, or edit below."
                                        } else {
                                            "Tap any button to edit size/shape/color or start a Swap."
                                        },
                                        color = if (swapSourceId != null) accentOrange else Color(0xFF94A3B8),
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }

                        // Stream Search Box right inside Custom Remote
                        item {
                            StreamSearchCard(
                                query = streamQuery,
                                onQueryChange = { streamQuery = it },
                                selectedTarget = selectedStreamTarget,
                                onSelectTarget = { selectedStreamTarget = it },
                                isBusy = isSearchingStream,
                                recentSearches = recentSearches,
                                onSearch = { runStreamSearch() },
                                onSendTextOnly = { sendTypedTextOnly() },
                                onPickRecent = { q ->
                                    streamQuery = q
                                    runStreamSearch(q)
                                },
                                surfaceDark = surfaceDark,
                                keyDark = keyDark,
                                accentOrange = accentOrange
                            )
                        }

                        // Optional Add Button Catalog Drawer
                        if (isCustomizeMode && showAddCatalog) {
                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(surfaceDark)
                                        .border(1.dp, Color(0xFF10B981).copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Tap a command to add to your remote:",
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        IconButton(
                                            onClick = { showAddCatalog = false },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Default.Close, "Close", tint = Color(0xFF94A3B8))
                                        }
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        CATALOG_BUTTONS.forEach { (btnLabel, actionKey) ->
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(keyDark)
                                                    .clickable {
                                                        val newBtn = CustomButtonSpec(
                                                            id = "btn_${System.currentTimeMillis()}_${customButtons.size}",
                                                            label = btnLabel,
                                                            actionKey = actionKey
                                                        )
                                                        updateCustomButtons(customButtons + newBtn)
                                                        selectedCustomBtnId = newBtn.id
                                                        statusText = "Added $btnLabel button"
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Add,
                                                    contentDescription = null,
                                                    tint = accentOrange,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(btnLabel, color = Color.White, fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Selected Button Editor Card (Swap, Size, Shape, Color, Label, Delete)
                        if (isCustomizeMode && selectedBtn != null) {
                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(surfaceDark)
                                        .border(1.dp, accentOrange.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Edit: ${selectedBtn.label}",
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            ChipButton(
                                                label = if (swapSourceId == selectedBtn.id) "Cancel Swap" else "Swap Button",
                                                selected = swapSourceId == selectedBtn.id,
                                                accent = Color(0xFF38BDF8),
                                                onClick = {
                                                    swapSourceId = if (swapSourceId == selectedBtn.id) null else selectedBtn.id
                                                }
                                            )
                                            IconButton(
                                                onClick = {
                                                    updateCustomButtons(customButtons.filterNot { it.id == selectedBtn.id })
                                                    if (swapSourceId == selectedBtn.id) swapSourceId = null
                                                    selectedCustomBtnId = null
                                                },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(Icons.Default.Delete, "Delete button", tint = Color(0xFFF87171))
                                            }
                                        }
                                    }

                                    OutlinedTextField(
                                        value = selectedBtn.label,
                                        onValueChange = { nextLabel ->
                                            updateCustomButtons(
                                                customButtons.map {
                                                    if (it.id == selectedBtn.id) it.copy(label = nextLabel) else it
                                                }
                                            )
                                        },
                                        label = { Text("Button Label") },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White,
                                            focusedBorderColor = accentOrange,
                                            unfocusedBorderColor = Color(0xFF27272A),
                                            focusedLabelColor = accentOrange,
                                            unfocusedLabelColor = Color(0xFF94A3B8),
                                            cursorColor = accentOrange
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    // Width Span
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Width:", color = Color(0xFF94A3B8), fontSize = 11.sp)
                                        (1..customGridCols).forEach { span ->
                                            ChipButton(
                                                label = "${span}x",
                                                selected = selectedBtn.colSpan == span,
                                                accent = accentOrange,
                                                onClick = {
                                                    updateCustomButtons(
                                                        customButtons.map {
                                                            if (it.id == selectedBtn.id) it.copy(colSpan = span) else it
                                                        }
                                                    )
                                                }
                                            )
                                        }
                                    }

                                    // Height / Size
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Size:", color = Color(0xFF94A3B8), fontSize = 11.sp)
                                        listOf("Compact" to 44, "Std" to 54, "Tall" to 74, "Jumbo" to 96).forEach { (name, h) ->
                                            ChipButton(
                                                label = name,
                                                selected = selectedBtn.heightDp == h,
                                                accent = accentOrange,
                                                onClick = {
                                                    updateCustomButtons(
                                                        customButtons.map {
                                                            if (it.id == selectedBtn.id) it.copy(heightDp = h) else it
                                                        }
                                                    )
                                                }
                                            )
                                        }
                                    }

                                    // Shape Selector
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Shape:", color = Color(0xFF94A3B8), fontSize = 11.sp)
                                        listOf(
                                            "Rounded" to "rounded",
                                            "Pill" to "pill",
                                            "Circle" to "circle",
                                            "Square" to "square",
                                            "Soft" to "soft"
                                        ).forEach { (label, shapeKey) ->
                                            ChipButton(
                                                label = label,
                                                selected = selectedBtn.shape == shapeKey,
                                                accent = accentOrange,
                                                onClick = {
                                                    updateCustomButtons(
                                                        customButtons.map {
                                                            if (it.id == selectedBtn.id) it.copy(shape = shapeKey) else it
                                                        }
                                                    )
                                                }
                                            )
                                        }
                                    }

                                    // Color / Finish Selector
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Color:", color = Color(0xFF94A3B8), fontSize = 11.sp)
                                        listOf(
                                            "Graphite" to "graphite",
                                            "Orange" to "accent",
                                            "Crimson" to "crimson",
                                            "Emerald" to "emerald",
                                            "Cobalt" to "cobalt",
                                            "Stealth" to "stealth"
                                        ).forEach { (label, finishKey) ->
                                            ChipButton(
                                                label = label,
                                                selected = selectedBtn.finish == finishKey,
                                                accent = colorForFinish(finishKey).let {
                                                    if (finishKey == "graphite" || finishKey == "stealth") accentOrange else it
                                                },
                                                onClick = {
                                                    updateCustomButtons(
                                                        customButtons.map {
                                                            if (it.id == selectedBtn.id) it.copy(finish = finishKey) else it
                                                        }
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Variable-Span & Variable-Shape Button Grid
                        items(gridRows) { rowButtons ->
                            val usedSpan = rowButtons.sumOf { it.colSpan.coerceIn(1, customGridCols) }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                rowButtons.forEach { btn ->
                                    val span = btn.colSpan.coerceIn(1, customGridCols)
                                    val isSelected = isCustomizeMode && selectedCustomBtnId == btn.id
                                    val isSwapSource = isCustomizeMode && swapSourceId == btn.id
                                    val borderColor = when {
                                        isSwapSource -> Color(0xFF38BDF8)
                                        isSelected -> accentOrange
                                        isCustomizeMode -> Color(0xFF334155)
                                        else -> Color.White.copy(alpha = 0.08f)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(span.toFloat())
                                            .height(btn.heightDp.dp)
                                            .clip(shapeForKey(btn.shape))
                                            .background(colorForFinish(btn.finish))
                                            .border(if (isSelected || isSwapSource) 2.dp else 1.dp, borderColor, shapeForKey(btn.shape))
                                            .clickable {
                                                if (!isCustomizeMode) {
                                                    dispatchKey(btn.label, btn.actionKey)
                                                } else if (swapSourceId != null && swapSourceId != btn.id) {
                                                    val idxA = customButtons.indexOfFirst { it.id == swapSourceId }
                                                    val idxB = customButtons.indexOfFirst { it.id == btn.id }
                                                    if (idxA >= 0 && idxB >= 0) {
                                                        val mutable = customButtons.toMutableList()
                                                        val tmp = mutable[idxA]
                                                        mutable[idxA] = mutable[idxB]
                                                        mutable[idxB] = tmp
                                                        updateCustomButtons(mutable)
                                                        statusText = "Swapped buttons"
                                                    }
                                                    swapSourceId = null
                                                    selectedCustomBtnId = btn.id
                                                } else {
                                                    selectedCustomBtnId = btn.id
                                                }
                                            }
                                            .padding(horizontal = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (isSwapSource) {
                                                Icon(
                                                    Icons.Default.SwapHoriz,
                                                    contentDescription = "Swap",
                                                    tint = Color(0xFF38BDF8),
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                            Text(
                                                text = btn.label.ifBlank { btn.actionKey },
                                                color = Color.White,
                                                fontSize = if (btn.heightDp >= 74) 15.sp else 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                if (usedSpan < customGridCols) {
                                    Spacer(modifier = Modifier.weight((customGridCols - usedSpan).toFloat()))
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // Preprogrammed Onn Brand & Vizio OS Smart TV Code Banks
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(OnnTvDatabase.codeBanks) { bank ->
                            val isBound = bank.id == activeCodeBank.id
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(surfaceDark)
                                    .border(
                                        1.dp,
                                        if (isBound) accentOrange else Color(0xFF27272A),
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        activeCodeBank = bank
                                        saveTvConfig(tvIp, bank.defaultPort)
                                        statusText = "Bound ${bank.name}"
                                    }
                                    .padding(14.dp)
                            ) {
                                Text(bank.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "4-Digit: ${bank.fourDigitCodes.joinToString()} · 5-Digit: ${bank.fiveDigitCodes.first()}",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "${bank.protocol} · Header ${bank.necHeader}",
                                    color = Color(0xFF64748B),
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                3 -> {
                    // Wi-Fi Discovery + 2-Step Vizio SmartCast 4-Digit PIN Pairing
                    var discovered by remember { mutableStateOf<List<DiscoveredWifiTv>>(emptyList()) }
                    var isScanning by remember { mutableStateOf(false) }

                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(surfaceDark)
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Pair Onn. 55S4V1 (W4K55M-1030)",
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = "Connect your phone to the same Wi-Fi network, scan or enter your TV IP, then tap Request TV PIN.",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 12.sp
                                )
                                OutlinedTextField(
                                    value = tvIp,
                                    onValueChange = { saveTvConfig(it.trim(), tvPort) },
                                    label = { Text("TV Wi-Fi IP Address") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        focusedBorderColor = accentOrange,
                                        unfocusedBorderColor = Color(0xFF27272A),
                                        focusedLabelColor = accentOrange,
                                        unfocusedLabelColor = Color(0xFF94A3B8),
                                        cursorColor = accentOrange
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            isScanning = true
                                            pairingFeedback = "Scanning Wi-Fi (_viziocast._tcp. & SSDP)..."
                                            scope.launch {
                                                discovered = WifiTvController.discoverLocalTvs(context)
                                                isScanning = false
                                                pairingFeedback = if (discovered.isNotEmpty()) {
                                                    "Found ${discovered.size} TV(s) on local Wi-Fi. Tap one below."
                                                } else {
                                                    "No mDNS response yet. Find your TV IP in TV Menu → System → System Information."
                                                }
                                            }
                                        },
                                        enabled = !isScanning,
                                        colors = ButtonDefaults.buttonColors(containerColor = keyDark),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(if (isScanning) "Scanning..." else "Scan Wi-Fi")
                                    }
                                    Button(
                                        onClick = {
                                            isPairingBusy = true
                                            pairingFeedback = "Requesting 4-digit PIN on TV screen..."
                                            scope.launch {
                                                val res = WifiTvController.startVizioPairing(tvIp, 7345)
                                                isPairingBusy = false
                                                if (res.ok) {
                                                    pendingChallenge = res
                                                    pinInput = ""
                                                    pairingFeedback = "Enter the 4-digit PIN shown on your Onn. 55S4V1 screen:"
                                                } else {
                                                    pairingFeedback = res.error
                                                }
                                            }
                                        },
                                        enabled = !isPairingBusy,
                                        colors = ButtonDefaults.buttonColors(containerColor = accentOrange),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(if (isPairingBusy) "Pairing..." else "Request TV PIN")
                                    }
                                }

                                val challenge = pendingChallenge
                                if (challenge != null) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = pinInput,
                                            onValueChange = { pinInput = it.filter(Char::isDigit).take(4) },
                                            label = { Text("4-Digit TV PIN") },
                                            singleLine = true,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedTextColor = Color.White,
                                                unfocusedTextColor = Color.White,
                                                focusedBorderColor = accentOrange,
                                                unfocusedBorderColor = Color(0xFF27272A),
                                                focusedLabelColor = accentOrange,
                                                unfocusedLabelColor = Color(0xFF94A3B8),
                                                cursorColor = accentOrange
                                            ),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Button(
                                            onClick = {
                                                isPairingBusy = true
                                                scope.launch {
                                                    val done = WifiTvController.completeVizioPairing(
                                                        ip = tvIp,
                                                        port = 7345,
                                                        deviceId = challenge.deviceId,
                                                        pairingReqToken = challenge.pairingReqToken,
                                                        challengeType = challenge.challengeType,
                                                        pin = pinInput
                                                    )
                                                    isPairingBusy = false
                                                    if (done.ok && !done.authToken.isNullOrBlank()) {
                                                        saveTvConfig(tvIp, 7345, done.authToken)
                                                        pendingChallenge = null
                                                        pinInput = ""
                                                        pairingFeedback = "Paired! Switching to remote..."
                                                        statusText = "Paired · Onn. 55S4V1 (W4K55M-1030)"
                                                        selectedTab = 0
                                                    } else {
                                                        pairingFeedback = done.error
                                                    }
                                                }
                                            },
                                            enabled = pinInput.length == 4 && !isPairingBusy,
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                                        ) {
                                            Text("Confirm")
                                        }
                                    }
                                }

                                if (!pairingFeedback.isNullOrBlank()) {
                                    Text(
                                        text = pairingFeedback!!,
                                        color = Color(0xFFFDBA74),
                                        fontSize = 12.sp
                                    )
                                }

                                if (authToken.isNotBlank()) {
                                    Text(
                                        text = "SmartCast Auth Token saved on this phone for $tvIp:7345",
                                        color = Color(0xFF34D399),
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }

                        items(discovered) { dev ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(surfaceDark)
                                    .clickable {
                                        saveTvConfig(dev.ip, dev.port)
                                        pairingFeedback = "Selected ${dev.name} (${dev.ip}:${dev.port})."
                                    }
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(dev.name, color = Color.White, fontWeight = FontWeight.Medium)
                                    Text(
                                        text = "${dev.ip}:${dev.port}",
                                        color = Color(0xFF94A3B8),
                                        fontSize = 12.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                                Text("Select", color = accentOrange, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                else -> {
                    // Macro Automation Runner
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(macros) { macro ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(surfaceDark)
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(macro.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = macro.steps.joinToString(" → ") { it.first },
                                        color = Color(0xFF94A3B8),
                                        fontSize = 12.sp
                                    )
                                }
                                Button(
                                    onClick = {
                                        scope.launch {
                                            macro.steps.forEach { (stepLabel, key) ->
                                                dispatchKey(stepLabel, key)
                                                delay(450)
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = accentOrange)
                                ) {
                                    Text("Run")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StreamSearchCard(
    query: String,
    onQueryChange: (String) -> Unit,
    selectedTarget: StreamTargetOption,
    onSelectTarget: (StreamTargetOption) -> Unit,
    isBusy: Boolean,
    recentSearches: List<String>,
    onSearch: () -> Unit,
    onSendTextOnly: () -> Unit,
    onPickRecent: (String) -> Unit,
    surfaceDark: Color,
    keyDark: Color,
    accentOrange: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(surfaceDark)
            .border(1.dp, Color(0xFF27272A), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Search YouTube & Streams",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = selectedTarget.label,
                color = accentOrange,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            STREAM_TARGETS.forEach { target ->
                ChipButton(
                    label = target.label,
                    selected = target.id == selectedTarget.id,
                    accent = accentOrange,
                    onClick = { onSelectTarget(target) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = {
                    Text(
                        "Search ${selectedTarget.label} (movies, channels, videos)...",
                        color = Color(0xFF64748B),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = accentOrange,
                    unfocusedBorderColor = Color(0xFF27272A),
                    cursorColor = accentOrange
                ),
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onSearch,
                enabled = query.isNotBlank() && !isBusy,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (query.isNotBlank()) accentOrange else keyDark)
            ) {
                Icon(Icons.Default.Search, contentDescription = "Search Stream", tint = Color.White)
            }
            IconButton(
                onClick = onSendTextOnly,
                enabled = query.isNotBlank() && !isBusy,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(keyDark)
            ) {
                Icon(Icons.Default.Send, contentDescription = "Send Text", tint = Color.White)
            }
        }

        if (recentSearches.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Recent:", color = Color(0xFF64748B), fontSize = 11.sp)
                recentSearches.forEach { recent ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(keyDark)
                            .clickable { onPickRecent(recent) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(recent, color = Color(0xFFCBD5E1), fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChipButton(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) accent else Color(0xFF1B2028))
            .border(
                1.dp,
                if (selected) accent else Color(0xFF27272A),
                RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1
        )
    }
}
