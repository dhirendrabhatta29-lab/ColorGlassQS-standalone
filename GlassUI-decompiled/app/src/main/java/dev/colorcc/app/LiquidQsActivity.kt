package dev.colorcc.app

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.glassui.qs.R
import dev.colorcc.Palette
import dev.colorcc.app.ui.components.ChoiceOption
import dev.colorcc.app.ui.components.CustomColorPickerDialog
import dev.colorcc.app.ui.theme.OrionAmber
import dev.colorcc.app.ui.theme.OrionCoral
import dev.colorcc.app.ui.theme.OrionEmerald
import dev.colorcc.app.ui.theme.OrionIndigo
import dev.colorcc.app.ui.theme.OrionOrange
import dev.colorcc.app.ui.theme.OrionPink
import dev.colorcc.app.ui.theme.OrionSky
import dev.colorcc.app.ui.theme.OrionTeal
import dev.colorcc.app.ui.theme.OrionViolet
import dev.colorcc.app.ui.theme.QsGlassTheme
import dev.colorcc.settings.ControlSettings
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class M3Tab(val label: String, val icon: ImageVector) {
    STYLE("Style", Icons.Rounded.AutoAwesome),
    LAYOUT("Layout", Icons.Rounded.Dashboard),
    NOTIFS("Notifs", Icons.Rounded.Notifications),
    ICONS("Icons", Icons.Rounded.SignalCellularAlt)
}

private val ICON_SWATCHES = intArrayOf(
    Palette.BLUE, 0xFF30D158.toInt(), 0xFFFF9500.toInt(), 0xFFFF2D55.toInt(),
    0xFFAF52DE.toInt(), 0xFF5AC8FA.toInt(), 0xFF00C7BE.toInt(), 0xFFFFCC00.toInt()
)
private val TUNE_TITLES = arrayOf("Glass Tint", "Edge Shine", "Rim Width", "Edge Glow", "Frost / Diffusion", "Colour Strength", "Thickness / Depth")
private val VISIBLE_TUNE_INDICES = intArrayOf(0, 1, 3, 5, 6)
private val TUNE_MIN = floatArrayOf(0.0f, 0.0f, 0.4f, 0.0f, 0.0f, 0.3f, 0.0f)
private val TUNE_MAX = floatArrayOf(2.5f, 2.0f, 2.2f, 2.0f, 1.6f, 1.7f, 2.5f)
private val M3Ease = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)

class LiquidQsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        setContent {
            val store = remember { QsStoreBridge(this) }
            DisposableEffect(store) { store.start(); onDispose { store.stop() } }
            val dark = isSystemInDarkTheme()
            QsGlassTheme(accentColor = Color(store.accentArgb()), dark = dark) {
                GlassQsM3App(store)
            }
        }
    }
}

private fun lookIndexToChoice(raw: Int): Int = when (raw) {
    3 -> 1
    4 -> 2
    else -> 0
}

private fun choiceToLookIndex(choice: Int): Int = when (choice) {
    1 -> 3
    2 -> 4
    else -> 0
}

private fun lookDisplayName(raw: Int): String = when (raw) {
    3 -> "Plain Minimal"
    4 -> "Glass Outline"
    else -> "Liquid"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GlassQsM3App(store: QsStoreBridge) {
    @Suppress("UNUSED_VARIABLE") val ver = store.version
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableStateOf(M3Tab.STYLE) }
    var showSystemPage by remember { mutableStateOf(false) }
    var dialogTag by remember { mutableStateOf<String?>(null) }
    var updateResult by remember { mutableStateOf<UpdateCheckResult?>(null) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var exportingLog by remember { mutableStateOf(false) }

    val floatDrafts = remember { mutableStateMapOf<String, Float>() }
    val intDrafts = remember { mutableStateMapOf<String, Int>() }
    fun liveFloat(key: String, def: Float): Float = floatDrafts[key] ?: store.decimal(key, def)
    fun liveInt(key: String): Int = intDrafts[key] ?: store.number(key)

    val look = store.number("look").let { if (it == 1 || it == 2) 0 else it.coerceIn(0, 4) }
    val blurLabels = listOf("Off", "Normal", "Heavy", "Custom")
    val plainLabels = listOf("Auto", "Light", "Dark")
    val iconColorLabels = listOf("Default", "App Accent", "Custom")
    val rowLabels = listOf("1 Row", "2 Rows", "3 Rows", "4 Rows")
    val running = store.isRunning()

    val signalNames = stringArrayResource(R.array.styles_signal)
    val wifiNames = stringArrayResource(R.array.styles_wifi)
    val dataNames = stringArrayResource(R.array.styles_data)
    val statusNames = stringArrayResource(R.array.styles_status)

    BackHandler(enabled = showSystemPage) {
        showSystemPage = false
    }

    LaunchedEffect(Unit) {
        updateResult = SystemTools.checkLatestRelease()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                navigationIcon = {
                    if (showSystemPage) {
                        IconButton(onClick = { showSystemPage = false }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            if (showSystemPage) "System & Developer" else "Glass QS",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (!showSystemPage) {
                            val badgeBg = if (running) OrionEmerald.copy(alpha = 0.18f) else OrionCoral.copy(alpha = 0.18f)
                            val badgeFg = if (running) OrionEmerald else OrionCoral
                            Surface(
                                color = badgeBg,
                                contentColor = badgeFg,
                                shape = CircleShape
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        if (running) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        if (running) "v${SystemTools.CURRENT_VERSION}" else "Inactive",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                },
                actions = {
                    if (!showSystemPage) {
                        FilledTonalIconButton(
                            onClick = {
                                store.openLiveQs {
                                    Toast.makeText(context, "Swipe down from top-right to preview QS", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Preview QS")
                        }
                        FilledTonalIconButton(
                            onClick = { showSystemPage = true },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = "System & Developer")
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (!showSystemPage) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    M3Tab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            alwaysShowLabel = true
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        val listStates = remember { M3Tab.entries.associateWith { androidx.compose.foundation.lazy.LazyListState() } }
        val sysListState = remember { androidx.compose.foundation.lazy.LazyListState() }
        AnimatedContent(
            targetState = if (showSystemPage) null else activeTab,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            transitionSpec = {
                val forward = (targetState?.ordinal ?: 4) >= (initialState?.ordinal ?: 4)
                val enter = fadeIn(tween(240, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f))) +
                    slideInHorizontally(spring(dampingRatio = 0.90f, stiffness = 420f)) { w -> if (forward) w / 12 else -w / 12 }
                val exit = fadeOut(tween(160, easing = CubicBezierEasing(0.4f, 0f, 1f, 1f))) +
                    slideOutHorizontally(spring(dampingRatio = 0.90f, stiffness = 420f)) { w -> if (forward) -w / 16 else w / 16 }
                (enter togetherWith exit).using(androidx.compose.animation.SizeTransform(clip = false))
            },
            label = "m3Screen"
        ) { tab ->
            LazyColumn(
                state = if (tab != null) listStates.getValue(tab) else sysListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (tab) {
                    M3Tab.STYLE -> {
                        item(key = "hero_style") {
                            M3ExpressivePreviewCard(
                                title = lookDisplayName(look),
                                subtitle = "Blur: ${blurLabels[store.number("blur").coerceIn(0, 3)]} · Radius: ${liveInt("notifRadius")} dp",
                                look = look,
                                plainBorder = store.flag(ControlSettings.PLAIN_BORDER),
                                borderAlpha = if (look == 3) liveFloat(ControlSettings.PLAIN_BORDER_ALPHA, 0.36f) else liveFloat(ControlSettings.OUTLINE_BORDER_ALPHA, 0.36f),
                                cornerFraction = (liveInt("notifRadius") / 48f).coerceIn(0f, 1f)
                            )
                        }

                        item(key = "quick_actions") {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        store.openLiveQs {
                                            Toast.makeText(context, "Swipe down from top-right to preview QS", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Preview", maxLines = 1)
                                }
                                FilledTonalButton(
                                    onClick = {
                                        store.restartSystemUi { ok ->
                                            Toast.makeText(context, if (ok) "SystemUI restarted" else "Root permission required", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Rounded.Refresh, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Restart", maxLines = 1)
                                }
                                FilledTonalButton(
                                    onClick = {
                                        if (!exportingLog) {
                                            exportingLog = true
                                            scope.launch {
                                                val report = SystemTools.generateDiagnosticLogs(context, store)
                                                exportingLog = false
                                                SystemTools.shareText(context, report)
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Rounded.BugReport, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Logs", maxLines = 1)
                                }
                            }
                        }

                        item(key = "presets_lbl") { M3SectionHeader("Glass presets (keeps live blur)") }
                        item(key = "presets_grid") {
                            val currentRefr = liveFloat(ControlSettings.GLASS_REFRACTION, 1.0f)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                GLASS_PRESETS.chunked(2).forEach { pair ->
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        pair.forEach { preset ->
                                            val isSelected = look == preset.look && when (preset.look) {
                                                3 -> store.flag(ControlSettings.PLAIN_BORDER) == preset.plainBorder
                                                4 -> abs(liveFloat(ControlSettings.OUTLINE_BORDER_ALPHA, 0.36f) - preset.outlineBorderAlpha) < 0.08f
                                                else -> abs(currentRefr - preset.refraction) < 0.08f
                                            }
                                            val swatch = Color(preset.swatchArgb)
                                            Surface(
                                                color = if (isSelected) swatch.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerLow,
                                                shape = RoundedCornerShape(16.dp),
                                                border = BorderStroke(
                                                    width = if (isSelected) 1.5.dp else 1.dp,
                                                    color = if (isSelected) swatch else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .clickable {
                                                        floatDrafts.keys.filter { it.startsWith("tune_") || it == ControlSettings.GLASS_REFRACTION }.toList().forEach { floatDrafts.remove(it) }
                                                        store.applyPreset(preset)
                                                    }
                                            ) {
                                                Row(
                                                    Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Box(
                                                        Modifier
                                                            .size(14.dp)
                                                            .clip(CircleShape)
                                                            .background(swatch)
                                                    )
                                                    Column(Modifier.weight(1f)) {
                                                        Text(
                                                            preset.name,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            preset.tag,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = if (isSelected) swatch else MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1
                                                        )
                                                    }
                                                    if (isSelected) {
                                                        Icon(Icons.Rounded.Check, null, tint = swatch, modifier = Modifier.size(16.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "mat_lbl") { M3SectionHeader("Material & corner radius") }
                        item(key = "mat_group") {
                            Column(
                                modifier = Modifier.animateContentSize(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                val hasPlainExtras = look == 3
                                val hasBorderSlider = look == 3 && store.flag(ControlSettings.PLAIN_BORDER)
                                val hasCustomBlur = store.number("blur") == 3
                                val totalRows = 3 + (if (hasPlainExtras) 2 else 0) + (if (hasBorderSlider) 1 else 0) + (if (hasCustomBlur) 1 else 0)
                                var idx = 0

                                M3ChoiceRow("Glass style", lookDisplayName(look), Icons.Rounded.AutoAwesome, OrionIndigo, shape = segmentedShape(idx++, totalRows)) { dialogTag = "look" }
                                if (hasPlainExtras) {
                                    M3ChoiceRow("Plain surface colour", plainLabels[store.number(ControlSettings.KEY_PLAIN).coerceIn(0, 2)], Icons.Rounded.ColorLens, OrionViolet, shape = segmentedShape(idx++, totalRows)) { dialogTag = "plain" }
                                    M3SwitchRow("Outline border", "Add crisp glass outline around Plain Minimal", store.flag(ControlSettings.PLAIN_BORDER), Icons.Rounded.RoundedCorner, OrionSky, shape = segmentedShape(idx++, totalRows)) {
                                        store.putBool(ControlSettings.PLAIN_BORDER, it)
                                    }
                                    if (hasBorderSlider) {
                                        M3FloatSliderRow(
                                            "Border brightness", "Outline rim intensity",
                                            liveFloat(ControlSettings.PLAIN_BORDER_ALPHA, 0.36f), 0.36f, 0.05f, 0.90f,
                                            { "${(it * 100).roundToInt()}%" },
                                            Icons.Rounded.LightMode, OrionAmber,
                                            shape = segmentedShape(idx++, totalRows),
                                            onDraft = { floatDrafts[ControlSettings.PLAIN_BORDER_ALPHA] = it },
                                            onCommit = { floatDrafts.remove(ControlSettings.PLAIN_BORDER_ALPHA); store.putFloat(ControlSettings.PLAIN_BORDER_ALPHA, it) },
                                            onReset = { floatDrafts.remove(ControlSettings.PLAIN_BORDER_ALPHA); store.putFloat(ControlSettings.PLAIN_BORDER_ALPHA, 0.36f) }
                                        )
                                    }
                                }
                                M3ChoiceRow("Background blur", blurLabels[store.number("blur").coerceIn(0, 3)], Icons.Rounded.BlurOn, OrionTeal, shape = segmentedShape(idx++, totalRows)) { dialogTag = "blur" }
                                if (hasCustomBlur) {
                                    M3FloatSliderRow(
                                        "Custom blur strength", "",
                                        liveFloat("blurCustom", 1.0f), 1.0f, 0.0f, 2.5f,
                                        { "${(it * 100).roundToInt()}%" },
                                        Icons.Rounded.Tune, OrionTeal,
                                        shape = segmentedShape(idx++, totalRows),
                                        onDraft = { floatDrafts["blurCustom"] = it },
                                        onCommit = { floatDrafts.remove("blurCustom"); store.putFloat("blurCustom", it) },
                                        onReset = { floatDrafts.remove("blurCustom"); store.putFloat("blurCustom", 1.0f) }
                                    )
                                }
                                M3IntSliderRow(
                                    "Unified corner radius", "0 dp = sharp rectangle · applies to QS, sliders & notifs",
                                    liveInt("notifRadius"), 34, 0, 48, " dp",
                                    Icons.Rounded.RoundedCorner, OrionPink,
                                    shape = segmentedShape(idx, totalRows),
                                    onDraft = { intDrafts["notifRadius"] = it },
                                    onCommit = { intDrafts.remove("notifRadius"); store.putInt("notifRadius", it) },
                                    onReset = { intDrafts.remove("notifRadius"); store.putInt("notifRadius", 34) }
                                )
                            }
                        }

                        if (look == 4) {
                            item(key = "outline_lbl") { M3SectionHeader("Glass outline") }
                            item(key = "outline_group") {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    M3FloatSliderRow(
                                        "Outline border brightness", "Luminous rim intensity",
                                        liveFloat(ControlSettings.OUTLINE_BORDER_ALPHA, 0.36f), 0.36f, 0.05f, 0.90f,
                                        { "${(it * 100).roundToInt()}%" },
                                        Icons.Rounded.Flare, OrionSky,
                                        shape = segmentedShape(0, 2),
                                        onDraft = { floatDrafts[ControlSettings.OUTLINE_BORDER_ALPHA] = it },
                                        onCommit = { floatDrafts.remove(ControlSettings.OUTLINE_BORDER_ALPHA); store.putFloat(ControlSettings.OUTLINE_BORDER_ALPHA, it) },
                                        onReset = { floatDrafts.remove(ControlSettings.OUTLINE_BORDER_ALPHA); store.putFloat(ControlSettings.OUTLINE_BORDER_ALPHA, 0.36f) }
                                    )
                                    M3FloatSliderRow(
                                        "Glass interior tint opacity", "Dark interior tint behind tiles",
                                        liveFloat(ControlSettings.OUTLINE_FILL_ALPHA, 0.22f), 0.22f, 0.00f, 0.60f,
                                        { "${(it * 100).roundToInt()}%" },
                                        Icons.Rounded.Layers, OrionViolet,
                                        shape = segmentedShape(1, 2),
                                        onDraft = { floatDrafts[ControlSettings.OUTLINE_FILL_ALPHA] = it },
                                        onCommit = { floatDrafts.remove(ControlSettings.OUTLINE_FILL_ALPHA); store.putFloat(ControlSettings.OUTLINE_FILL_ALPHA, it) },
                                        onReset = { floatDrafts.remove(ControlSettings.OUTLINE_FILL_ALPHA); store.putFloat(ControlSettings.OUTLINE_FILL_ALPHA, 0.22f) }
                                    )
                                }
                            }
                        } else if (look == 0) {
                            item(key = "shader_lbl") { M3SectionHeader("Shader tuning") }
                            item(key = "shader_group") {
                                val tunes = store.tunesMatrix()
                                val total = 2 + VISIBLE_TUNE_INDICES.size
                                val tuneColors = listOf(OrionIndigo, OrionSky, OrionAmber, OrionPink, OrionViolet, OrionTeal, OrionEmerald)
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    M3FloatSliderRow(
                                        "Lens refraction", "Optical bending & inner edge prism halo",
                                        liveFloat(ControlSettings.GLASS_REFRACTION, 1.0f), 1.0f, 0.0f, 2.0f,
                                        { "${(it * 100).roundToInt()}%" },
                                        Icons.Rounded.AutoAwesome, OrionIndigo,
                                        shape = segmentedShape(0, total),
                                        onDraft = { floatDrafts[ControlSettings.GLASS_REFRACTION] = it },
                                        onCommit = { floatDrafts.remove(ControlSettings.GLASS_REFRACTION); store.putFloat(ControlSettings.GLASS_REFRACTION, it) },
                                        onReset = { floatDrafts.remove(ControlSettings.GLASS_REFRACTION); store.putFloat(ControlSettings.GLASS_REFRACTION, 1.0f) }
                                    )
                                    VISIBLE_TUNE_INDICES.forEachIndexed { pos, idx ->
                                        val draftKey = "tune_${look}_$idx"
                                        val curVal = floatDrafts[draftKey] ?: tunes[look][idx]
                                        M3FloatSliderRow(
                                            TUNE_TITLES[idx], "", curVal, 1.0f, TUNE_MIN[idx], TUNE_MAX[idx],
                                            { "${(it * 100).roundToInt()}%" },
                                            Icons.Rounded.Tune, tuneColors[idx % tuneColors.size],
                                            shape = segmentedShape(pos + 1, total),
                                            onDraft = { floatDrafts[draftKey] = it },
                                            onCommit = { floatDrafts.remove(draftKey); store.setTune(look, idx, it) },
                                            onReset = { floatDrafts.remove(draftKey); store.setTune(look, idx, 1.0f) }
                                        )
                                    }
                                    M3ActionRow("Reset shader tuning", "Restore default optical values", Icons.Rounded.Refresh, OrionCoral, shape = segmentedShape(total - 1, total)) {
                                        floatDrafts.keys.filter { it.startsWith("tune_") || it == ControlSettings.GLASS_REFRACTION }.toList().forEach { floatDrafts.remove(it) }
                                        store.resetTunesForLook(look)
                                    }
                                }
                            }
                        }
                    }

                    M3Tab.LAYOUT -> {
                        item(key = "port_lbl") { M3SectionHeader("Portrait quick settings") }
                        item(key = "port_group") {
                            val showCustomSwatch = store.number("iconColours") == 2
                            val earbudsPkg = store.text(ControlSettings.EARBUDS_APP_PKG)
                            val earbudsLabel = remember(earbudsPkg) {
                                if (earbudsPkg.isBlank()) "Auto (Detect)"
                                else runCatching {
                                    context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(earbudsPkg, 0)).toString()
                                }.getOrDefault(earbudsPkg)
                            }
                            val total = 11 + (if (showCustomSwatch) 1 else 0)
                            var idx = 0
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                M3SwitchRow("Show tile labels", "Display text beneath tile icons", store.flag("tileNames"), Icons.Rounded.Label, OrionSky, shape = segmentedShape(idx++, total)) { store.putBool("tileNames", it) }
                                M3ChoiceRow("Tile rows per page", rowLabels[(store.number("tileRows") - 1).coerceIn(0, 3)], Icons.Rounded.GridView, OrionIndigo, shape = segmentedShape(idx++, total)) { dialogTag = "tileRows" }
                                M3SwitchRow("Wide Wi-Fi card", "Show Wi-Fi as a 2x1 pill card", store.flag(ControlSettings.WIDE_WIFI), Icons.Rounded.Wifi, OrionEmerald, shape = segmentedShape(idx++, total)) { store.putBool(ControlSettings.WIDE_WIFI, it) }
                                M3SwitchRow("Wide Bluetooth card", "Show Bluetooth as a 2x1 pill card", store.flag(ControlSettings.WIDE_BLUETOOTH), Icons.Rounded.Bluetooth, OrionSky, shape = segmentedShape(idx++, total)) { store.putBool(ControlSettings.WIDE_BLUETOOTH, it) }
                                M3SwitchRow("Wide Mobile Data card", "Show Mobile Data as a 2x1 pill card", store.flag(ControlSettings.WIDE_MOBILE_DATA), Icons.Rounded.CellTower, OrionTeal, shape = segmentedShape(idx++, total)) { store.putBool(ControlSettings.WIDE_MOBILE_DATA, it) }
                                M3SwitchRow("Media cover colours", "Tint media cards from album artwork", store.flag("mediaCoverColors"), Icons.Rounded.MusicNote, OrionPink, shape = segmentedShape(idx++, total)) { store.putBool("mediaCoverColors", it) }
                                M3SwitchRow("Arrival stroke", "Luminous rim highlight when tiles activate", store.flag("arrivalStroke"), Icons.Rounded.Flare, OrionAmber, shape = segmentedShape(idx++, total)) { store.putBool("arrivalStroke", it) }
                                M3ChoiceRow("Earbuds companion app", earbudsLabel, Icons.Rounded.Headphones, OrionTeal, shape = segmentedShape(idx++, total)) { dialogTag = "earbudsApp" }
                                M3IntSliderRow("Pull split threshold", "Left = Notifications · Right = Control Centre", liveInt("pullSplit"), 50, 20, 80, "%", Icons.Rounded.DragHandle, OrionViolet, shape = segmentedShape(idx++, total), onDraft = { intDrafts["pullSplit"] = it }, onCommit = { intDrafts.remove("pullSplit"); store.putInt("pullSplit", it) }, onReset = { intDrafts.remove("pullSplit"); store.putInt("pullSplit", 50) })
                                M3ChoiceRow("Tile icon accent", iconColorLabels[store.number("iconColours").coerceIn(0, 2)], Icons.Rounded.Palette, OrionOrange, shape = segmentedShape(idx++, total)) { dialogTag = "iconColours" }
                                if (showCustomSwatch) {
                                    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = segmentedShape(idx++, total)) {
                                        Row(
                                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            ICON_SWATCHES.forEach { argb ->
                                                val sel = store.number("customColour") == argb
                                                Box(
                                                    Modifier
                                                        .size(28.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(argb))
                                                        .border(if (sel) 2.5.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                                        .clickable { store.putInt("customColour", argb) }
                                                )
                                            }
                                            Spacer(Modifier.weight(1f))
                                            IconButton(onClick = { dialogTag = "customColorPicker" }) {
                                                Icon(Icons.Rounded.Palette, contentDescription = "Custom Color")
                                            }
                                        }
                                    }
                                }
                                M3ActionRow("Reset portrait layout", "Restore default tile arrangement", Icons.Rounded.Refresh, OrionCoral, shape = segmentedShape(idx, total)) { store.resetOrientationLayout(false) }
                            }
                        }

                        item(key = "land_lbl") { M3SectionHeader("Landscape quick settings") }
                        item(key = "land_group") {
                            val sepLand = store.flag(ControlSettings.LAND_SEPARATE)
                            val total = if (sepLand) 8 else 1
                            var idx = 0
                            Column(
                                modifier = Modifier.animateContentSize(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                M3SwitchRow("Separate landscape layout", "Keep landscape tiles & spans independent", sepLand, Icons.Rounded.ViewColumn, OrionIndigo, shape = segmentedShape(idx++, total)) { store.putBool(ControlSettings.LAND_SEPARATE, it) }
                                if (sepLand) {
                                    M3SwitchRow("Landscape tile labels", "", store.flag(ControlSettings.LAND_TILE_NAMES), Icons.Rounded.Label, OrionSky, shape = segmentedShape(idx++, total)) { store.putBool(ControlSettings.LAND_TILE_NAMES, it) }
                                    M3ChoiceRow("Landscape rows", rowLabels[(store.number(ControlSettings.LAND_TILE_ROWS) - 1).coerceIn(0, 3)], Icons.Rounded.GridView, OrionViolet, shape = segmentedShape(idx++, total)) { dialogTag = "landTileRows" }
                                    M3ChoiceRow("2-Pane sizing", listOf("Compact", "Balanced", "Cozy")[store.number(ControlSettings.LAND_DENSITY).coerceIn(0, 2)], Icons.Rounded.Dashboard, OrionTeal, shape = segmentedShape(idx++, total)) { dialogTag = "landDensity" }
                                    M3SwitchRow("Wide Wi-Fi (landscape)", "", store.flag(ControlSettings.LAND_WIDE_WIFI), Icons.Rounded.Wifi, OrionEmerald, shape = segmentedShape(idx++, total)) { store.putBool(ControlSettings.LAND_WIDE_WIFI, it) }
                                    M3SwitchRow("Wide Bluetooth (landscape)", "", store.flag(ControlSettings.LAND_WIDE_BLUETOOTH), Icons.Rounded.Bluetooth, OrionSky, shape = segmentedShape(idx++, total)) { store.putBool(ControlSettings.LAND_WIDE_BLUETOOTH, it) }
                                    M3SwitchRow("Wide Mobile Data (landscape)", "", store.flag(ControlSettings.LAND_WIDE_MOBILE_DATA), Icons.Rounded.CellTower, OrionTeal, shape = segmentedShape(idx++, total)) { store.putBool(ControlSettings.LAND_WIDE_MOBILE_DATA, it) }
                                    M3ActionRow("Reset landscape layout", "Restore default 2-pane arrangement", Icons.Rounded.Refresh, OrionCoral, shape = segmentedShape(idx, total)) { store.resetOrientationLayout(true) }
                                }
                            }
                        }
                    }

                    M3Tab.NOTIFS -> {
                        val sepNotif = store.flag(ControlSettings.NOTIF_GLASS_SEPARATE)
                        val sepLook = store.number(ControlSettings.NOTIF_GLASS_LOOK).let { if (it == 1 || it == 2) 0 else it.coerceIn(0, 4) }
                        item(key = "notif_lbl") { M3SectionHeader("Notification cards") }
                        item(key = "notif_group") {
                            val sepExtras = if (!sepNotif) 0 else if (sepLook == 3) 2 else if (sepLook == 0) 3 else 1
                            val total = 5 + sepExtras
                            var idx = 0
                            Column(
                                modifier = Modifier.animateContentSize(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                M3SwitchRow("Glaze notification cards", "Apply glass shader to notification shade cards", store.flag("notifGlass"), Icons.Rounded.Notifications, OrionIndigo, shape = segmentedShape(idx++, total)) { store.putBool("notifGlass", it) }
                                M3SwitchRow("Footer button glass", "Glaze Clear & Notification settings pills", store.flag("footerGlass"), Icons.Rounded.RoundedCorner, OrionTeal, shape = segmentedShape(idx++, total)) { store.putBool("footerGlass", it) }
                                M3IntSliderRow("Card corner radius", "0 dp = sharp rectangle · synced with QS tiles", liveInt("notifRadius"), 34, 0, 48, " dp", Icons.Rounded.RoundedCorner, OrionSky, shape = segmentedShape(idx++, total), onDraft = { intDrafts["notifRadius"] = it }, onCommit = { intDrafts.remove("notifRadius"); store.putInt("notifRadius", it) }, onReset = { intDrafts.remove("notifRadius"); store.putInt("notifRadius", 34) })
                                M3IntSliderRow("Clock–notification gap", "Distance below shade clock", liveInt(ControlSettings.NOTIF_CLOCK_GAP), 6, 0, 32, " dp", Icons.Rounded.Tune, OrionEmerald, shape = segmentedShape(idx++, total), onDraft = { intDrafts[ControlSettings.NOTIF_CLOCK_GAP] = it }, onCommit = { intDrafts.remove(ControlSettings.NOTIF_CLOCK_GAP); store.putInt(ControlSettings.NOTIF_CLOCK_GAP, it) }, onReset = { intDrafts.remove(ControlSettings.NOTIF_CLOCK_GAP); store.putInt(ControlSettings.NOTIF_CLOCK_GAP, 6) })
                                M3SwitchRow("Separate notification glass", "Use a distinct glass look for notifications", sepNotif, Icons.Rounded.AutoAwesome, OrionViolet, shape = segmentedShape(idx++, total)) { store.putBool(ControlSettings.NOTIF_GLASS_SEPARATE, it) }
                                if (sepNotif) {
                                    M3ChoiceRow("Notification glass style", lookDisplayName(sepLook), Icons.Rounded.ColorLens, OrionIndigo, shape = segmentedShape(idx++, total)) { dialogTag = "notifGlassLook" }
                                    if (sepLook == 3) {
                                        M3ChoiceRow("Notification plain colour", plainLabels[store.number(ControlSettings.NOTIF_GLASS_PLAIN).coerceIn(0, 2)], Icons.Rounded.Palette, OrionAmber, shape = segmentedShape(idx, total)) { dialogTag = "notifGlassPlain" }
                                    } else if (sepLook == 0) {
                                        M3FloatSliderRow("Notification glass tint", "", liveFloat(ControlSettings.NOTIF_GLASS_TINT, 1.0f), 1.0f, 0.0f, 2.5f, { "${(it * 100).roundToInt()}%" }, Icons.Rounded.Tune, OrionSky, shape = segmentedShape(idx++, total), onDraft = { floatDrafts[ControlSettings.NOTIF_GLASS_TINT] = it }, onCommit = { floatDrafts.remove(ControlSettings.NOTIF_GLASS_TINT); store.putFloat(ControlSettings.NOTIF_GLASS_TINT, it) }, onReset = { floatDrafts.remove(ControlSettings.NOTIF_GLASS_TINT); store.putFloat(ControlSettings.NOTIF_GLASS_TINT, 1.0f) })
                                        M3FloatSliderRow("Notification edge shine", "", liveFloat(ControlSettings.NOTIF_GLASS_SHINE, 1.0f), 1.0f, 0.0f, 2.0f, { "${(it * 100).roundToInt()}%" }, Icons.Rounded.Flare, OrionAmber, shape = segmentedShape(idx, total), onDraft = { floatDrafts[ControlSettings.NOTIF_GLASS_SHINE] = it }, onCommit = { floatDrafts.remove(ControlSettings.NOTIF_GLASS_SHINE); store.putFloat(ControlSettings.NOTIF_GLASS_SHINE, it) }, onReset = { floatDrafts.remove(ControlSettings.NOTIF_GLASS_SHINE); store.putFloat(ControlSettings.NOTIF_GLASS_SHINE, 1.0f) })
                                    }
                                }
                            }
                        }

                        item(key = "haptics_lbl") { M3SectionHeader("Haptics & feedback") }
                        item(key = "haptics_group") {
                            val swipeHap = store.flag(ControlSettings.SWIPE_HAPTICS)
                            val total = 3 + (if (swipeHap) 2 else 0)
                            var idx = 0
                            Column(
                                modifier = Modifier.animateContentSize(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                M3SwitchRow("Notification swipe haptics", "Progressive MetroTaptic ticks on swipe-to-dismiss", store.flag(ControlSettings.NOTIF_SWIPE_HAPTICS), Icons.Rounded.Vibration, OrionOrange, shape = segmentedShape(idx++, total)) { store.putBool(ControlSettings.NOTIF_SWIPE_HAPTICS, it) }
                                M3SwitchRow("Panel-switch haptics", "Tactile click when swiping between panels", swipeHap, Icons.Rounded.TouchApp, OrionEmerald, shape = segmentedShape(idx++, total)) { store.putBool(ControlSettings.SWIPE_HAPTICS, it) }
                                if (swipeHap) {
                                    M3ChoiceRow("Haptic style", listOf("Crisp Tick", "Glass Tap", "Soft Thud", "Double Pulse")[store.number(ControlSettings.SWIPE_HAPTIC_STYLE).coerceIn(0, 3)], Icons.Rounded.Waves, OrionViolet, shape = segmentedShape(idx++, total)) { dialogTag = "hapticStyle" }
                                    M3IntSliderRow("Haptic strength", "", liveInt(ControlSettings.SWIPE_HAPTIC_STRENGTH), 65, 10, 100, "%", Icons.Rounded.Tune, OrionAmber, shape = segmentedShape(idx++, total), onDraft = { intDrafts[ControlSettings.SWIPE_HAPTIC_STRENGTH] = it }, onCommit = { intDrafts.remove(ControlSettings.SWIPE_HAPTIC_STRENGTH); store.putInt(ControlSettings.SWIPE_HAPTIC_STRENGTH, it); store.playSwipeHapticSample(strength = it) }, onReset = { intDrafts.remove(ControlSettings.SWIPE_HAPTIC_STRENGTH); store.putInt(ControlSettings.SWIPE_HAPTIC_STRENGTH, 65) })
                                }
                                M3SwitchRow("Rich UI haptics", "Extra feedback on QS buttons & sliders", store.flag(ControlSettings.RICH_HAPTICS), Icons.Rounded.AutoAwesome, OrionPink, shape = segmentedShape(idx, total)) { store.putBool(ControlSettings.RICH_HAPTICS, it) }
                            }
                        }
                    }

                    M3Tab.ICONS -> {
                        val sigStyle = store.number(ControlSettings.GB_STYLE_SIGNAL).coerceIn(0, signalNames.lastIndex)
                        val wifiStyle = store.number(ControlSettings.GB_STYLE_WIFI).coerceIn(0, wifiNames.lastIndex)
                        val style5g = store.number(ControlSettings.GB_STYLE_5G).coerceIn(0, dataNames.lastIndex)
                        val style4g = store.number(ControlSettings.GB_STYLE_4G).coerceIn(0, dataNames.lastIndex)
                        val statusStyle = store.number(ControlSettings.GB_STYLE_STATUS).coerceIn(0, statusNames.lastIndex)

                        val sigSize = liveInt(ControlSettings.GB_SIZE_SIGNAL)
                        val wifiSize = liveInt(ControlSettings.GB_SIZE_WIFI)
                        val size5g = liveInt(ControlSettings.GB_SIZE_5G)
                        val size4g = liveInt(ControlSettings.GB_SIZE_4G)
                        val statusSize = liveInt(ControlSettings.GB_SIZE_STATUS)

                        item(key = "gb_preview") {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Surface(
                                    color = Color.Transparent,
                                    shape = segmentedShape(0, 2)
                                ) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(
                                                        OrionIndigo.copy(alpha = 0.24f),
                                                        OrionViolet.copy(alpha = 0.18f),
                                                        OrionSky.copy(alpha = 0.22f)
                                                    )
                                                )
                                            )
                                    ) {
                                        Row(
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 18.dp, vertical = 15.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("12:30", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                val alarmRes = glyphPreviewRes(context, "gb_ic_alarm", statusStyle)
                                                val wifiRes = glyphPreviewRes(context, "gb_ic_wifi_3", wifiStyle)
                                                val fiveGRes = glyphPreviewRes(context, "gb_ic_5g_mobiledata_updated", style5g)
                                                val sigRes = glyphPreviewRes(context, "gb_ic_mobile_4_4_bar", sigStyle)
                                                if (alarmRes != 0) Icon(painterResource(alarmRes), null, modifier = Modifier.size((16f * statusSize / 100f).dp))
                                                if (wifiRes != 0) Icon(painterResource(wifiRes), null, modifier = Modifier.size((17f * wifiSize / 100f).dp))
                                                if (fiveGRes != 0) Icon(painterResource(fiveGRes), null, modifier = Modifier.size((18f * size5g / 100f).dp))
                                                if (sigRes != 0) Icon(painterResource(sigRes), null, modifier = Modifier.size((17f * sigSize / 100f).dp))
                                                Box(
                                                    Modifier
                                                        .clip(RoundedCornerShape(5.dp))
                                                        .background(OrionSky)
                                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text("100✓", color = Color(0xFF0A1218), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                                }
                                            }
                                        }
                                    }
                                }
                                M3SwitchRow("Custom status bar icons", "Restyle Signal, Wi-Fi, 5G, 4G/LTE & System", store.flag(ControlSettings.GB_ENABLED), Icons.Rounded.SignalCellularAlt, OrionIndigo, shape = segmentedShape(1, 2)) {
                                    store.putBool(ControlSettings.GB_ENABLED, it)
                                }
                            }
                        }

                        item(key = "gb_packs_lbl") { M3SectionHeader("Icon packs & sizing") }
                        item(key = "gb_packs_group") {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                GlyphStyleRow("Signal bars", signalNames[sigStyle], glyphPreviewRes(context, "gb_ic_mobile_4_4_bar", sigStyle), Icons.Rounded.SignalCellularAlt, OrionEmerald, segmentedShape(0, 10)) { dialogTag = "gb_signal" }
                                M3IntSliderRow("Signal size", "", sigSize, 70, 50, 150, "%", Icons.Rounded.Tune, OrionEmerald, segmentedShape(1, 10), { intDrafts[ControlSettings.GB_SIZE_SIGNAL] = it }, { intDrafts.remove(ControlSettings.GB_SIZE_SIGNAL); store.putInt(ControlSettings.GB_SIZE_SIGNAL, it) }, { intDrafts.remove(ControlSettings.GB_SIZE_SIGNAL); store.putInt(ControlSettings.GB_SIZE_SIGNAL, 70) })
                                GlyphStyleRow("Wi-Fi icon", wifiNames[wifiStyle], glyphPreviewRes(context, "gb_ic_wifi_3", wifiStyle), Icons.Rounded.Wifi, OrionSky, segmentedShape(2, 10)) { dialogTag = "gb_wifi" }
                                M3IntSliderRow("Wi-Fi size", "", wifiSize, 70, 50, 150, "%", Icons.Rounded.Tune, OrionSky, segmentedShape(3, 10), { intDrafts[ControlSettings.GB_SIZE_WIFI] = it }, { intDrafts.remove(ControlSettings.GB_SIZE_WIFI); store.putInt(ControlSettings.GB_SIZE_WIFI, it) }, { intDrafts.remove(ControlSettings.GB_SIZE_WIFI); store.putInt(ControlSettings.GB_SIZE_WIFI, 70) })
                                GlyphStyleRow("5G badge", dataNames[style5g], glyphPreviewRes(context, "gb_ic_5g_mobiledata_updated", style5g), Icons.Rounded.Speed, OrionViolet, segmentedShape(4, 10)) { dialogTag = "gb_5g" }
                                M3IntSliderRow("5G size", "", size5g, 70, 50, 150, "%", Icons.Rounded.Tune, OrionViolet, segmentedShape(5, 10), { intDrafts[ControlSettings.GB_SIZE_5G] = it }, { intDrafts.remove(ControlSettings.GB_SIZE_5G); store.putInt(ControlSettings.GB_SIZE_5G, it) }, { intDrafts.remove(ControlSettings.GB_SIZE_5G); store.putInt(ControlSettings.GB_SIZE_5G, 70) })
                                GlyphStyleRow("4G / LTE badge", dataNames[style4g], glyphPreviewRes(context, "gb_ic_4g_mobiledata_updated", style4g), Icons.Rounded.CellTower, OrionTeal, segmentedShape(6, 10)) { dialogTag = "gb_4g" }
                                M3IntSliderRow("4G / LTE size", "", size4g, 70, 50, 150, "%", Icons.Rounded.Tune, OrionTeal, segmentedShape(7, 10), { intDrafts[ControlSettings.GB_SIZE_4G] = it }, { intDrafts.remove(ControlSettings.GB_SIZE_4G); store.putInt(ControlSettings.GB_SIZE_4G, it) }, { intDrafts.remove(ControlSettings.GB_SIZE_4G); store.putInt(ControlSettings.GB_SIZE_4G, 70) })
                                GlyphStyleRow("System status (Alarm, BT, DND)", statusNames[statusStyle], glyphPreviewRes(context, "gb_ic_alarm", statusStyle), Icons.Rounded.Notifications, OrionAmber, segmentedShape(8, 10)) { dialogTag = "gb_status" }
                                M3IntSliderRow("System status size", "", statusSize, 70, 50, 150, "%", Icons.Rounded.Tune, OrionAmber, segmentedShape(9, 10), { intDrafts[ControlSettings.GB_SIZE_STATUS] = it }, { intDrafts.remove(ControlSettings.GB_SIZE_STATUS); store.putInt(ControlSettings.GB_SIZE_STATUS, it) }, { intDrafts.remove(ControlSettings.GB_SIZE_STATUS); store.putInt(ControlSettings.GB_SIZE_STATUS, 70) })
                            }
                        }

                        item(key = "gb_battery_lbl") { M3SectionHeader("Battery & charging FX") }
                        item(key = "gb_battery_group") {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                M3SwitchRow("Custom battery pill", "Teal charging, sky-blue 100%✓, indigo-violet protection", store.flag(ControlSettings.GB_BATTERY_ENABLED), Icons.Rounded.BatteryChargingFull, OrionEmerald, segmentedShape(0, 4)) { store.putBool(ControlSettings.GB_BATTERY_ENABLED, it) }
                                M3SwitchRow("Percentage inside battery", "Render numeric percentage inside pill", store.flag(ControlSettings.GB_BATTERY_PERCENT_INSIDE), Icons.Rounded.Label, OrionSky, segmentedShape(1, 4)) { store.putBool(ControlSettings.GB_BATTERY_PERCENT_INSIDE, it) }
                                M3SwitchRow("Charging status chip", "Animated pill chip when charger connects", store.flag(ControlSettings.GB_CHARGING_CHIP), Icons.Rounded.AutoAwesome, OrionTeal, segmentedShape(2, 4)) { store.putBool(ControlSettings.GB_CHARGING_CHIP, it) }
                                M3SwitchRow("Charging screen ripple", "AGSL energy ripple shader on plug-in", store.flag(ControlSettings.GB_CHARGING_RIPPLE), Icons.Rounded.Waves, OrionPink, segmentedShape(3, 4)) { store.putBool(ControlSettings.GB_CHARGING_RIPPLE, it) }
                            }
                        }
                    }

                    null -> {
                        // System & Developer sub-page
                        item(key = "sys_lbl") { M3SectionHeader("System & diagnostics") }
                        item(key = "sys_group") {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                M3ActionRow("Restart SystemUI (Root)", "Reload hooks and apply all changes cleanly", Icons.Rounded.Refresh, OrionCoral, segmentedShape(0, 4)) {
                                    store.restartSystemUi { ok ->
                                        Toast.makeText(context, if (ok) "SystemUI restarted" else "Root permission required", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = segmentedShape(1, 4)) {
                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = !checkingUpdate) {
                                                checkingUpdate = true
                                                scope.launch {
                                                    updateResult = SystemTools.checkLatestRelease()
                                                    checkingUpdate = false
                                                    val res = updateResult
                                                    if (res?.error != null) {
                                                        Toast.makeText(context, res.error, Toast.LENGTH_SHORT).show()
                                                    } else if (res != null && !res.isUpdateAvailable) {
                                                        Toast.makeText(context, "Up to date (v${SystemTools.CURRENT_VERSION})", Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            }
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        M3ColorBadge(Icons.Rounded.SystemUpdate, OrionEmerald)
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                if (updateResult?.isUpdateAvailable == true) "Update available: ${updateResult?.latestTag}" else "Check for updates",
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            Text(
                                                when {
                                                    checkingUpdate -> "Checking GitHub releases..."
                                                    updateResult?.isUpdateAvailable == true -> "Tap Download to view release"
                                                    updateResult?.error != null -> updateResult?.error ?: "Tap to check"
                                                    else -> "Current version: v${SystemTools.CURRENT_VERSION}"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (updateResult?.isUpdateAvailable == true || updateResult?.error != null) {
                                            FilledTonalButton(onClick = {
                                                val url = updateResult?.releaseUrl ?: return@FilledTonalButton
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                            }) {
                                                Text(if (updateResult?.isUpdateAvailable == true) "Download" else "Releases")
                                            }
                                        }
                                    }
                                }
                                M3ActionRow(
                                    "Generate & share diagnostic logs",
                                    if (exportingLog) "Collecting SystemUI logs & prefs..." else "Export SystemUI logcat, crash trace & prefs",
                                    Icons.Rounded.BugReport, OrionAmber,
                                    segmentedShape(2, 4)
                                ) {
                                    if (!exportingLog) {
                                        exportingLog = true
                                        scope.launch {
                                            val report = SystemTools.generateDiagnosticLogs(context, store)
                                            exportingLog = false
                                            SystemTools.shareText(context, report)
                                        }
                                    }
                                }
                                M3ActionRow("Header & tile gestures", "Tap/long-press shortcuts for clock, date & wide tiles", Icons.Rounded.Code, OrionIndigo, segmentedShape(3, 5)) {
                                    dialogTag = "gestures"
                                }
                                M3ActionRow("Reset all settings", "Restore Glass QS defaults across all tabs", Icons.Rounded.Refresh, OrionCoral, segmentedShape(4, 5)) {
                                    dialogTag = "resetAll"
                                }
                            }
                        }

                        item(key = "dev_lbl") { M3SectionHeader("Panel swipe & motion") }
                        item(key = "dev_group") {
                            val panelAnim = store.flag(ControlSettings.PANEL_SWIPE_ANIM)
                            val total = 9 + (if (panelAnim) 1 else 0)
                            var idx = 0
                            Column(
                                modifier = Modifier.animateContentSize(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                M3SwitchRow("Disable panel swiping", "Prevent swiping horizontally between Notifications & QS", store.flag(ControlSettings.DISABLE_PANEL_SWIPE), Icons.Rounded.Swipe, OrionCoral, segmentedShape(idx++, total)) { store.putBool(ControlSettings.DISABLE_PANEL_SWIPE, it) }
                                M3SwitchRow("Panel-switch slide animation", "Smooth spring slide between QS & Notifications", panelAnim, Icons.Rounded.Speed, OrionIndigo, segmentedShape(idx++, total)) { store.putBool(ControlSettings.PANEL_SWIPE_ANIM, it) }
                                if (panelAnim) {
                                    M3IntSliderRow("Panel-switch speed", "Lower = faster snap", liveInt(ControlSettings.PANEL_SWIPE_SPEED), 320, 120, 600, " ms", Icons.Rounded.Tune, OrionIndigo, segmentedShape(idx++, total), { intDrafts[ControlSettings.PANEL_SWIPE_SPEED] = it }, { intDrafts.remove(ControlSettings.PANEL_SWIPE_SPEED); store.putInt(ControlSettings.PANEL_SWIPE_SPEED, it) }, { intDrafts.remove(ControlSettings.PANEL_SWIPE_SPEED); store.putInt(ControlSettings.PANEL_SWIPE_SPEED, 320) })
                                }
                                M3SwitchRow("Notification row swipe follow", "Notification cards glide with sideways swipe", store.flag("notifSwipe"), Icons.Rounded.Notifications, OrionSky, segmentedShape(idx++, total)) { store.putBool("notifSwipe", it) }
                                M3SwitchRow("Layered overscroll", "Parallax spring depth when pulling past open", store.flag(ControlSettings.LAYERED_OVERSCROLL), Icons.Rounded.Layers, OrionViolet, segmentedShape(idx++, total)) { store.putBool(ControlSettings.LAYERED_OVERSCROLL, it) }
                                M3SwitchRow("Smooth FLIP tile popups", "Origin-anchored tile sheet open & close", store.flag(ControlSettings.SMOOTH_POPUP_ANIM), Icons.Rounded.AutoAwesome, OrionTeal, segmentedShape(idx++, total)) { store.putBool(ControlSettings.SMOOTH_POPUP_ANIM, it) }
                                M3FloatSliderRow("Slider jelly elasticity", "", liveFloat("jelly", 1.0f), 1.0f, 0.0f, 1.5f, { "${(it * 100).roundToInt()}%" }, Icons.Rounded.Waves, OrionPink, segmentedShape(idx++, total), { floatDrafts["jelly"] = it }, { floatDrafts.remove("jelly"); store.putFloat("jelly", it) }, { floatDrafts.remove("jelly"); store.putFloat("jelly", 1.0f) })
                                M3SwitchRow("Living flow", "Finger-following fluid light on glass surfaces", store.flag("livingFlow"), Icons.Rounded.Flare, OrionAmber, segmentedShape(idx++, total)) { store.putBool("livingFlow", it) }
                                M3SwitchRow("Prisma Brisa", "Chromatic light sweep along active sliders", store.flag(ControlSettings.PRISMA_BRISA), Icons.Rounded.ColorLens, OrionEmerald, segmentedShape(idx++, total)) { store.putBool(ControlSettings.PRISMA_BRISA, it) }
                                M3SwitchRow("Action splash", "Tactile glass ring burst on tile taps", store.flag(ControlSettings.ACTION_SPLASH), Icons.Rounded.TouchApp, OrionOrange, segmentedShape(idx, total)) { store.putBool(ControlSettings.ACTION_SPLASH, it) }
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialogs
    M3ChoiceDialog(dialogTag == "look", "Glass Material Style", listOf(ChoiceOption("Liquid", "Clear refractive glass with specular edge"), ChoiceOption("Plain Minimal", "Minimal flat surface with optional glass border"), ChoiceOption("Glass Outline", "Clear dark tint with crisp luminous outline")), lookIndexToChoice(look), { store.putInt("look", choiceToLookIndex(it)) }) { dialogTag = null }
    M3ChoiceDialog(dialogTag == "plain", "Plain Surface Colour", plainLabels.map { ChoiceOption(it, "") }, store.number(ControlSettings.KEY_PLAIN).coerceIn(0, 2), { store.putInt(ControlSettings.KEY_PLAIN, it) }) { dialogTag = null }
    M3ChoiceDialog(dialogTag == "blur", "Background Blur Preset", blurLabels.map { ChoiceOption(it, "") }, store.number("blur").coerceIn(0, 3), { store.putInt("blur", it) }) { dialogTag = null }
    M3ChoiceDialog(dialogTag == "iconColours", "Tile Icon Accent", iconColorLabels.map { ChoiceOption(it, "") }, store.number("iconColours").coerceIn(0, 2), { store.putInt("iconColours", it) }) { dialogTag = null }
    M3ChoiceDialog(dialogTag == "tileRows", "Portrait Tile Rows Per Page", rowLabels.map { ChoiceOption(it, "") }, (store.number("tileRows") - 1).coerceIn(0, 3), { store.putInt("tileRows", it + 1) }) { dialogTag = null }
    M3ChoiceDialog(dialogTag == "landTileRows", "Landscape Tile Rows Per Page", rowLabels.map { ChoiceOption(it, "") }, (store.number(ControlSettings.LAND_TILE_ROWS) - 1).coerceIn(0, 3), { store.putInt(ControlSettings.LAND_TILE_ROWS, it + 1) }) { dialogTag = null }
    M3ChoiceDialog(dialogTag == "landDensity", "Landscape 2-Pane Sizing", listOf(ChoiceOption("Compact", "Extra breathing room on smaller screens"), ChoiceOption("Balanced", "Clean 2-pane proportions"), ChoiceOption("Cozy", "Slightly larger tiles")), store.number(ControlSettings.LAND_DENSITY).coerceIn(0, 2), { store.putInt(ControlSettings.LAND_DENSITY, it) }) { dialogTag = null }
    M3ChoiceDialog(dialogTag == "hapticStyle", "Panel-Switch Haptic Style", listOf(ChoiceOption("Crisp Tick", "Ultra-short sharp 11 ms tick"), ChoiceOption("Glass Tap", "Balanced 17 ms tactile click"), ChoiceOption("Soft Thud", "Gentle deeper 26 ms pulse"), ChoiceOption("Double Pulse", "Two-beat tactile glass feedback")), store.number(ControlSettings.SWIPE_HAPTIC_STYLE).coerceIn(0, 3), { store.putInt(ControlSettings.SWIPE_HAPTIC_STYLE, it); store.playSwipeHapticSample(style = it) }) { dialogTag = null }
    val sepCur = store.number(ControlSettings.NOTIF_GLASS_LOOK).let { if (it == 1 || it == 2) 0 else it.coerceIn(0, 4) }
    M3ChoiceDialog(dialogTag == "notifGlassLook", "Notification Glass Style", listOf(ChoiceOption("Liquid", "Clear refractive notification glass"), ChoiceOption("Plain Minimal", "Flat minimal notification surface"), ChoiceOption("Glass Outline", "Clear dark tint with crisp luminous outline")), lookIndexToChoice(sepCur), { store.putInt(ControlSettings.NOTIF_GLASS_LOOK, choiceToLookIndex(it)) }) { dialogTag = null }
    M3ChoiceDialog(dialogTag == "notifGlassPlain", "Notification Plain Colour", plainLabels.map { ChoiceOption(it, "") }, store.number(ControlSettings.NOTIF_GLASS_PLAIN).coerceIn(0, 2), { store.putInt(ControlSettings.NOTIF_GLASS_PLAIN, it) }) { dialogTag = null }
    CustomColorPickerDialog(visible = dialogTag == "customColorPicker", initialArgb = store.number("customColour"), onSelect = { store.putInt("customColour", it) }, onDismiss = { dialogTag = null })

    GlyphStyleDialog(dialogTag == "gb_signal", "Signal Bar Style", signalNames, "gb_ic_mobile_4_4_bar", store.number(ControlSettings.GB_STYLE_SIGNAL).coerceIn(0, signalNames.lastIndex), { store.putInt(ControlSettings.GB_STYLE_SIGNAL, it) }) { dialogTag = null }
    GlyphStyleDialog(dialogTag == "gb_wifi", "Wi-Fi Icon Style", wifiNames, "gb_ic_wifi_3", store.number(ControlSettings.GB_STYLE_WIFI).coerceIn(0, wifiNames.lastIndex), { store.putInt(ControlSettings.GB_STYLE_WIFI, it) }) { dialogTag = null }
    GlyphStyleDialog(dialogTag == "gb_5g", "5G Badge Style", dataNames, "gb_ic_5g_mobiledata_updated", store.number(ControlSettings.GB_STYLE_5G).coerceIn(0, dataNames.lastIndex), { store.putInt(ControlSettings.GB_STYLE_5G, it) }) { dialogTag = null }
    GlyphStyleDialog(dialogTag == "gb_4g", "4G / LTE Badge Style", dataNames, "gb_ic_4g_mobiledata_updated", store.number(ControlSettings.GB_STYLE_4G).coerceIn(0, dataNames.lastIndex), { store.putInt(ControlSettings.GB_STYLE_4G, it) }) { dialogTag = null }
    GlyphStyleDialog(dialogTag == "gb_status", "System Status Style", statusNames, "gb_ic_alarm", store.number(ControlSettings.GB_STYLE_STATUS).coerceIn(0, statusNames.lastIndex), { store.putInt(ControlSettings.GB_STYLE_STATUS, it) }) { dialogTag = null }
    EarbudsAppPickerDialog(
        visible = dialogTag == "earbudsApp",
        selectedPkg = store.text(ControlSettings.EARBUDS_APP_PKG),
        onSelect = { store.putString(ControlSettings.EARBUDS_APP_PKG, it) },
        onDismiss = { dialogTag = null }
    )

    if (dialogTag == "gestures") {
        AlertDialog(
            onDismissRequest = { dialogTag = null },
            title = { Text("Header & Tile Gestures") },
            text = {
                Text(
                    "• Tap Clock → Alarms  ·  Long-press → Timers\n" +
                        "• Tap Date → Calendar\n" +
                        "• Tap Carrier → Glass QS  ·  Long-press → Settings\n" +
                        "• Wide Tiles: Tap icon to toggle · Tap card for popup · Long-press for Settings\n" +
                        "• Small Tiles: Tap to toggle · Long-press for popup or App",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = { TextButton(onClick = { dialogTag = null }) { Text("Close") } }
        )
    }

    if (dialogTag == "resetAll") {
        AlertDialog(
            onDismissRequest = { dialogTag = null },
            title = { Text("Reset All Settings?") },
            text = { Text("Restore glass style, blur, corner radius, clock gap, and portrait/landscape layouts to defaults?") },
            confirmButton = {
                TextButton(onClick = {
                    floatDrafts.clear()
                    intDrafts.clear()
                    store.resetAllToDefaults()
                    dialogTag = null
                    Toast.makeText(context, "Settings reset to defaults", Toast.LENGTH_SHORT).show()
                }) { Text("Reset") }
            },
            dismissButton = { TextButton(onClick = { dialogTag = null }) { Text("Cancel") } }
        )
    }
}

private fun segmentedShape(index: Int, count: Int): Shape {
    val outer = 22.dp
    val inner = 6.dp
    return when {
        count <= 1 -> RoundedCornerShape(outer)
        index == 0 -> RoundedCornerShape(topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner)
        index == count - 1 -> RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = outer)
        else -> RoundedCornerShape(inner)
    }
}

@Composable
private fun M3SectionHeader(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 6.dp, top = 4.dp)
    )
}

@Composable
private fun M3ColorBadge(icon: ImageVector, tint: Color) {
    Box(
        Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(tint.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun M3ExpressivePreviewCard(
    title: String,
    subtitle: String,
    look: Int,
    plainBorder: Boolean,
    borderAlpha: Float,
    cornerFraction: Float
) {
    val radDp = (22f * cornerFraction.coerceIn(0f, 1f)).dp
    Surface(
        color = Color.Transparent,
        shape = RoundedCornerShape(26.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            OrionIndigo.copy(alpha = 0.22f),
                            OrionViolet.copy(alpha = 0.16f),
                            OrionSky.copy(alpha = 0.18f)
                        )
                    )
                )
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                Modifier
                    .size(width = 112.dp, height = 74.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(OrionIndigo.copy(alpha = 0.85f), radius = size.height * 0.36f, center = Offset(size.width * 0.30f, size.height * 0.56f))
                    drawCircle(OrionPink.copy(alpha = 0.75f), radius = size.height * 0.28f, center = Offset(size.width * 0.72f, size.height * 0.40f))
                    drawCircle(OrionTeal.copy(alpha = 0.65f), radius = size.height * 0.22f, center = Offset(size.width * 0.52f, size.height * 0.78f))
                }
                val fill = when (look) {
                    4 -> Color.Black.copy(alpha = 0.16f)
                    3 -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f)
                    else -> Color.White.copy(alpha = 0.22f)
                }
                val strokeA = when {
                    look == 4 -> borderAlpha.coerceIn(0.20f, 0.95f)
                    look == 3 && !plainBorder -> 0.0f
                    look == 3 -> borderAlpha.coerceIn(0.20f, 0.95f)
                    else -> 0.65f
                }
                Box(
                    Modifier
                        .size(width = 68.dp, height = 38.dp)
                        .clip(RoundedCornerShape(radDp))
                        .background(fill)
                        .let { if (strokeA > 0.01f) it.border(1.2.dp, Color.White.copy(alpha = strokeA), RoundedCornerShape(radDp)) else it }
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Surface(color = OrionIndigo.copy(alpha = 0.20f), shape = CircleShape) {
                    Text(
                        "Active Material",
                        style = MaterialTheme.typography.labelMedium,
                        color = OrionSky,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun M3SwitchRow(title: String, summary: String, checked: Boolean, icon: ImageVector, badgeColor: Color, shape: Shape, onCheckedChange: (Boolean) -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = shape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f))
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { onCheckedChange(!checked) }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            M3ColorBadge(icon, badgeColor)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                if (summary.isNotEmpty()) {
                    Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                thumbContent = if (checked) {
                    { Icon(Icons.Rounded.Check, null, Modifier.size(SwitchDefaults.IconSize)) }
                } else null
            )
        }
    }
}

@Composable
private fun M3ChoiceRow(title: String, valueLabel: String, icon: ImageVector, badgeColor: Color, shape: Shape, onClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = shape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f))
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            M3ColorBadge(icon, badgeColor)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(valueLabel, style = MaterialTheme.typography.bodySmall, color = badgeColor, fontWeight = FontWeight.Medium)
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun M3ActionRow(title: String, subtitle: String, icon: ImageVector, badgeColor: Color, shape: Shape, onClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = shape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f))
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            M3ColorBadge(icon, badgeColor)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                if (subtitle.isNotEmpty()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun M3FloatSliderRow(
    title: String,
    summary: String,
    value: Float,
    defaultValue: Float,
    min: Float,
    max: Float,
    format: (Float) -> String,
    icon: ImageVector,
    badgeColor: Color,
    shape: Shape,
    onDraft: (Float) -> Unit,
    onCommit: (Float) -> Unit,
    onReset: () -> Unit
) {
    var local by remember(value) { mutableStateOf(value.coerceIn(min, max)) }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = shape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f))
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                M3ColorBadge(icon, badgeColor)
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleSmall)
                    if (summary.isNotEmpty()) Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (abs(local - defaultValue) > 0.02f) {
                        IconButton(onClick = { local = defaultValue; onReset() }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.Refresh, "Reset", modifier = Modifier.size(18.dp))
                        }
                    }
                    Surface(color = badgeColor.copy(alpha = 0.18f), shape = CircleShape) {
                        Text(format(local), style = MaterialTheme.typography.labelMedium, color = badgeColor, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp))
                    }
                }
            }
            Slider(
                value = local,
                onValueChange = { local = it; onDraft(it) },
                onValueChangeFinished = { onCommit(local) },
                valueRange = min..max
            )
        }
    }
}

@Composable
private fun M3IntSliderRow(
    title: String,
    summary: String,
    value: Int,
    defaultValue: Int,
    min: Int,
    max: Int,
    unit: String,
    icon: ImageVector,
    badgeColor: Color,
    shape: Shape,
    onDraft: (Int) -> Unit,
    onCommit: (Int) -> Unit,
    onReset: () -> Unit
) {
    var local by remember(value) { mutableIntStateOf(value.coerceIn(min, max)) }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = shape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f))
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                M3ColorBadge(icon, badgeColor)
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleSmall)
                    if (summary.isNotEmpty()) Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (local != defaultValue) {
                        IconButton(onClick = { local = defaultValue; onReset() }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.Refresh, "Reset", modifier = Modifier.size(18.dp))
                        }
                    }
                    Surface(color = badgeColor.copy(alpha = 0.18f), shape = CircleShape) {
                        Text("$local$unit", style = MaterialTheme.typography.labelMedium, color = badgeColor, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp))
                    }
                }
            }
            Slider(
                value = local.toFloat(),
                onValueChange = { local = it.roundToInt().coerceIn(min, max); onDraft(local) },
                onValueChangeFinished = { onCommit(local) },
                valueRange = min.toFloat()..max.toFloat()
            )
        }
    }
}

@Composable
private fun M3ChoiceDialog(
    visible: Boolean,
    title: String,
    options: List<ChoiceOption>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    if (!visible) return
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                options.forEachIndexed { idx, opt ->
                    val sel = idx == selectedIndex
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (sel) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                            .clickable { onSelect(idx); onDismiss() }
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RadioButton(selected = sel, onClick = null)
                        Column(Modifier.weight(1f)) {
                            Text(opt.title, style = MaterialTheme.typography.titleSmall)
                            if (opt.summary.isNotEmpty()) {
                                Text(opt.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

private fun glyphPreviewRes(context: android.content.Context, baseName: String, styleIndex: Int): Int {
    val name = if (styleIndex <= 0) baseName else "${baseName}_s$styleIndex"
    val id = context.resources.getIdentifier(name, "drawable", context.packageName)
    return if (id != 0) id else context.resources.getIdentifier(baseName, "drawable", context.packageName)
}

@Composable
private fun GlyphStyleRow(title: String, styleName: String, previewRes: Int, icon: ImageVector, badgeColor: Color, shape: Shape, onClick: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = shape) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            M3ColorBadge(icon, badgeColor)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(styleName, style = MaterialTheme.typography.bodySmall, color = badgeColor, fontWeight = FontWeight.Medium)
            }
            if (previewRes != 0) {
                Icon(painterResource(previewRes), contentDescription = styleName, modifier = Modifier.size(24.dp))
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun GlyphStyleDialog(
    visible: Boolean,
    title: String,
    names: Array<String>,
    baseDrawable: String,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    if (!visible) return
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            LazyColumn(Modifier.heightIn(max = 360.dp)) {
                items(names.size) { index ->
                    val resId = glyphPreviewRes(context, baseDrawable, index)
                    val isSel = index == selectedIndex
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSel) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                            .clickable { onSelect(index); onDismiss() }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (resId != 0) {
                            Icon(painterResource(resId), contentDescription = names[index], modifier = Modifier.size(22.dp))
                        }
                        Text(
                            names[index],
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.weight(1f)
                        )
                        if (isSel) Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun EarbudsAppPickerDialog(
    visible: Boolean,
    selectedPkg: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    if (!visible) return
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val apps = remember {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val audioHints = listOf("buds", "headset", "melody", "wearable", "sound", "audio", "ear", "nothing", "sony", "bose", "jbl", "beats", "sennheiser", "airpods")
        pm.queryIntentActivities(intent, 0)
            .map { ri ->
                val pkg = ri.activityInfo.packageName
                val label = ri.loadLabel(pm).toString()
                pkg to label
            }
            .distinctBy { it.first }
            .sortedWith(
                compareByDescending<Pair<String, String>> { (pkg, label) ->
                    val hay = "$pkg $label".lowercase()
                    audioHints.any { hay.contains(it) }
                }.thenBy { it.second.lowercase() }
            )
    }
    val filtered = remember(query, apps) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) apps
        else apps.filter { (pkg, label) -> label.lowercase().contains(q) || pkg.lowercase().contains(q) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Earbuds Companion App") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search apps...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(Modifier.heightIn(max = 320.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    item(key = "auto") {
                        val sel = selectedPkg.isBlank()
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (sel) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                                .clickable { onSelect(""); onDismiss() }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            RadioButton(selected = sel, onClick = null)
                            Column(Modifier.weight(1f)) {
                                Text("Auto (Detect)", style = MaterialTheme.typography.titleSmall)
                                Text("Samsung Buds native, HeyMelody, or Bluetooth Settings", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    items(filtered.size, key = { filtered[it].first }) { idx ->
                        val (pkg, label) = filtered[idx]
                        val sel = selectedPkg == pkg
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (sel) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                                .clickable { onSelect(pkg); onDismiss() }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            RadioButton(selected = sel, onClick = null)
                            Column(Modifier.weight(1f)) {
                                Text(label, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(pkg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
