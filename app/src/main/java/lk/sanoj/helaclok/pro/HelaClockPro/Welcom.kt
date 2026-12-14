package lk.sanoj.helaclok.pro.HelaClockPro

import android.app.Activity
import android.app.WallpaperManager
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.FrameLayout
import android.widget.ImageView
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.carousel.HorizontalUncontainedCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.onesignal.OneSignal
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import lk.sanoj.helaclok.pro.HelaClockPro.Models.Clock
import top.defaults.colorpicker.ColorPickerView

class Welcom : ComponentActivity() {
    private var resumeCount by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawable(ColorDrawable(AndroidColor.TRANSPARENT))
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        OneSignal.initWithContext(this, "be09b248-91ab-4177-a28e-5b4acd5c5a5a")
        setContent { HelaApp(resumeCount) }
    }

    override fun onResume() {
        super.onResume()
        resumeCount++
        ClockWidget.refreshAll(this)
    }
}

private val LocalPreviewBounds = staticCompositionLocalOf<(String, Rect?) -> Unit> { { _, _ -> } }
private val LocalWallpaperSupported = staticCompositionLocalOf { false }

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun HelaApp(resumeCount: Int) {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val slideDistance = with(LocalDensity.current) { 24.dp.roundToPx() }
    val towardEnd = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1 else -1
    val colors = if (Build.VERSION.SDK_INT >= 31) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else if (dark) darkColorScheme() else lightColorScheme()
    val prefs = remember { context.getSharedPreferences("MyPrefsFile", Context.MODE_PRIVATE) }
    var revision by remember { mutableIntStateOf(0) }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> revision++ }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    var page by rememberSaveable { mutableStateOf("home") }
    var choosingFont by rememberSaveable { mutableStateOf(false) }
    var draftFont by rememberSaveable { mutableStateOf("emanee") }
    var notificationRevision by remember { mutableIntStateOf(0) }
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notificationRevision++
    }
    @Suppress("UNUSED_VARIABLE") val permissionRefresh = notificationRevision + resumeCount
    val canNotify = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(
        context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    SideEffect {
        val activity = context as Activity
        WindowCompat.getInsetsController(activity.window, activity.window.decorView).apply {
            isAppearanceLightStatusBars = !dark && page != "clock"
            isAppearanceLightNavigationBars = !dark && page != "clock"
        }
    }
    BackHandler(page != "home" || choosingFont) { if (choosingFont) choosingFont = false else page = "home" }
    val wallpaperSupported = remember(context) {
        runCatching { WallpaperManager.getInstance(context).isWallpaperSupported }.getOrDefault(false)
    }
    val previewBounds = remember { mutableStateMapOf<String, Rect>() }
    val updatePreviewBounds: (String, Rect?) -> Unit = remember {
        { id, bounds -> if (bounds == null) previewBounds.remove(id) else previewBounds[id] = bounds; Unit }
    }
    MaterialExpressiveTheme(colorScheme = colors) {
        CompositionLocalProvider(LocalPreviewBounds provides updatePreviewBounds, LocalWallpaperSupported provides wallpaperSupported) {
        val background = MaterialTheme.colorScheme.background
        val pageTransition = updateTransition(page, label = "page transition")
        val fontTransition = updateTransition(choosingFont, label = "font chooser transition")
        val homeOpacity by pageTransition.animateFloat(
            transitionSpec = {
                if (targetState == "background") tween(120)
                else if (initialState == "background") tween(180, delayMillis = 60)
                else tween(180)
            },
            label = "home wallpaper opacity"
        ) { if (it == "home") 1f else 0f }
        val settingsOpacity by fontTransition.animateFloat(
            transitionSpec = { if (targetState) tween(120) else tween(180, delayMillis = 60) },
            label = "settings wallpaper opacity"
        ) { if (it) 0f else 1f }
        val fontOpacity by fontTransition.animateFloat(
            transitionSpec = { if (targetState) tween(180, delayMillis = 60) else tween(120) },
            label = "font wallpaper opacity"
        ) { if (it) 1f else 0f }
        Box(Modifier.fillMaxSize()) {
        Box(Modifier.matchParentSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawBehind {
                drawRect(background)
                if (wallpaperSupported) {
                    fun revealWallpaper(id: String, alpha: Float) {
                        val bounds = previewBounds[id] ?: return
                        if (alpha <= 0f || bounds.width <= 0f || bounds.height <= 0f) return
                        val cutout = Path().apply {
                            addRoundRect(RoundRect(bounds, CornerRadius(16.dp.toPx())))
                        }
                        drawPath(cutout, Color.Black, alpha = alpha, blendMode = BlendMode.DstOut)
                    }
                    revealWallpaper("settings", homeOpacity * settingsOpacity)
                    revealWallpaper("font", homeOpacity * fontOpacity)
                }
            })
        pageTransition.AnimatedContent(
            transitionSpec = {
                if (targetState == "background" || initialState == "background") {
                    settingsTransition(slideDistance * towardEnd * if (targetState == "background") 1 else -1)
                } else {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(180))
                }
            }
        ) { currentPage ->
        if (currentPage == "clock") {
            DeskClock(prefs, revision)
        } else if (currentPage == "background") {
            Scaffold(
                topBar = { TopAppBar(title = { Text("Desk clock background") },
                    navigationIcon = { IconButton(onClick = { page = "home" }) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back")
                    } }) }
            ) { padding ->
                DeskAppearanceSelector(
                    initialKey = prefs.getString("ThemeName", deskThemes[0].first) ?: deskThemes[0].first,
                    onDismiss = { page = "home" },
                    onApply = { prefs.edit().putString("ThemeName", it).apply(); page = "home" },
                    modifier = Modifier.padding(padding)
                )
            }
        } else {
            Scaffold(
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onBackground,
                topBar = { TopAppBar(title = { Text("HelaClock Pro") }) }
            ) { padding ->
                fontTransition.AnimatedContent(
                    transitionSpec = {
                        settingsTransition(slideDistance * towardEnd * if (targetState) 1 else -1)
                    }
                ) { showFontChooser ->
                if (showFontChooser) {
                    Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp, vertical = 12.dp)) {
                        WidgetPreview(revision, "font", draftFont)
                        Text("Sinhala font", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 12.dp))
                        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            val picks = listOf("UN-Gurulugomi", "UN-Malithi-4", "UN-Ganganee-ru",
                                "UN-Imanee-ru", "UN-Rashmi-ru", "UN-Samantha-ru", "UN-Sandhyanee-ru")
                            val groups = listOf(
                                "" to listOf(SinhalaFonts.ALL.first()),
                                "Editor’s picks" to picks.map { SinhalaFonts.find(it) },
                                "All fonts" to SinhalaFonts.ALL.filter { it.id != "emanee" && it.id !in picks }
                            )
                            groups.forEach { (heading, fonts) ->
                                if (heading.isNotEmpty()) {
                                    Text(heading, style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
                                }
                                fonts.forEach { font ->
                                Surface(Modifier.fillMaxWidth().clickable { draftFont = font.id }, shape = MaterialTheme.shapes.medium,
                                    color = if (draftFont == font.id) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer) {
                                    Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(font.label, style = MaterialTheme.typography.titleSmall)
                                            AndroidView(factory = { android.widget.TextView(it) }, update = { view ->
                                                view.text = "වේලාව පෙරවරු"
                                                view.textSize = 18f
                                                view.setTextColor(if (dark) AndroidColor.WHITE else AndroidColor.BLACK)
                                                view.typeface = SinhalaFonts.typeface(context, font.id)
                                            })
                                        }
                                        RadioButton(selected = draftFont == font.id, onClick = { draftFont = font.id })
                                    }
                                }
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { choosingFont = false }) { Text("Cancel") }
                            Spacer(Modifier.width(8.dp))
                            Button(onClick = { prefs.edit().putString(SinhalaFonts.PREF, draftFont).apply(); ClockWidget.refreshAll(context); choosingFont = false }) { Text("Confirm") }
                        }
                    }
                } else Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (!canNotify) OutlinedButton(onClick = {
                        if (Build.VERSION.SDK_INT >= 33) notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }, modifier = Modifier.fillMaxWidth()) { Text("Enable notifications") }
                    WidgetSettings(prefs, revision, resumeCount,
                        onChooseFont = { draftFont = SinhalaFonts.selected(context); choosingFont = true },
                        onChooseBackground = { page = "background" },
                        onOpenClock = { page = "clock" })
                }
                }
            }
        }
        }
        }
        }
    }
}

private fun settingsTransition(offset: Int) =
    (slideInHorizontally(tween(240)) { offset } + fadeIn(tween(180, delayMillis = 60))) togetherWith
        (slideOutHorizontally(tween(240)) { -offset } + fadeOut(tween(120)))

@Composable
private fun WidgetPreview(revision: Int, id: String, fontId: String? = null) {
    val context = LocalContext.current
    val wallpaperSupported = LocalWallpaperSupported.current
    val updateBounds = LocalPreviewBounds.current
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(1000); tick++ } }
    DisposableEffect(id) { onDispose { updateBounds(id, null) } }
    val widgetColor = ClockWidgetRenderer.resolveConfiguredColor(context)
    val fallback = if (androidx.core.graphics.ColorUtils.calculateLuminance(widgetColor) > 0.5)
        Color(0xff242424) else Color(0xfff0f0f0)
    Surface(
        modifier = Modifier.onGloballyPositioned { updateBounds(id, it.boundsInRoot()) },
        color = if (wallpaperSupported) Color.Transparent else fallback,
        shape = MaterialTheme.shapes.large
    ) {
        AndroidView(factory = { FrameLayout(it) }, modifier = Modifier.fillMaxWidth().height(220.dp), update = {
            @Suppress("UNUSED_VARIABLE") val refreshKey = revision + tick
            ClockWidgetRenderer.renderPreview(it.context, it, fontId)
        })
    }
}

@Composable
private fun WidgetSettings(
    prefs: SharedPreferences, revision: Int, resumeCount: Int,
    onChooseFont: () -> Unit, onChooseBackground: () -> Unit, onOpenClock: () -> Unit
) {
    val context = LocalContext.current
    @Suppress("UNUSED_VARIABLE") val changed = revision + resumeCount
    val mode = ClockWidgetRenderer.getConfiguredColorMode(context)
    val hint = prefs.getInt("hint", 0) != 1
    var showPicker by remember { mutableStateOf(false) }
    var showResetConfirmation by rememberSaveable { mutableStateOf(false) }
    Text("Widget", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    WidgetPreview(revision, "settings")
    val choices = buildList {
        if (Build.VERSION.SDK_INT >= 31) add(ClockWidgetRenderer.COLOR_MODE_SYSTEM to "System")
        add(ClockWidgetRenderer.COLOR_MODE_CUSTOM to "Custom")
        add(ClockWidgetRenderer.COLOR_MODE_WHITE to "White")
    }
    val groupColor = MaterialTheme.colorScheme.surfaceContainer
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Surface(color = groupColor, shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 4.dp, bottomEnd = 4.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Clock color", style = MaterialTheme.typography.titleMedium)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    choices.forEachIndexed { index, (value, label) ->
                        SegmentedButton(
                            selected = mode == value,
                            onClick = {
                                prefs.edit().putInt("clock_color_mode", value).apply()
                                ClockWidget.refreshAll(context)
                                if (value == ClockWidgetRenderer.COLOR_MODE_CUSTOM) showPicker = true
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = choices.size),
                            label = { Text(label, maxLines = 1) }
                        )
                    }
                }
            }
        }
        Surface(color = groupColor, shape = RoundedCornerShape(4.dp)) {
            Row(Modifier.fillMaxWidth().clickable(onClick = onChooseFont).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Sinhala font")
                    Text(SinhalaFonts.find(SinhalaFonts.selected(context)).label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("›", style = MaterialTheme.typography.headlineSmall)
            }
        }
        Surface(color = groupColor, shape = RoundedCornerShape(4.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Show hint image", Modifier.weight(1f))
                Switch(checked = hint, onCheckedChange = {
                    prefs.edit().putInt("hint", if (it) 0 else 1).apply()
                    ClockWidget.refreshAll(context)
                })
            }
        }
        Surface(color = groupColor, shape = RoundedCornerShape(4.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Drop shadow", Modifier.weight(1f))
                Switch(checked = prefs.getBoolean("widget_shadow", false), onCheckedChange = {
                    prefs.edit().putBoolean("widget_shadow", it).apply()
                    ClockWidget.refreshAll(context)
                })
            }
        }
        Surface(color = groupColor, shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 20.dp, bottomEnd = 20.dp)) {
            Box(Modifier.fillMaxWidth().clickable {
                showResetConfirmation = true
            }.padding(horizontal = 16.dp, vertical = 20.dp)) {
                Text("Reset settings")
            }
        }
    }
    if (Build.VERSION.SDK_INT >= 31 && ClockWidget.hasWidgets(context) && !ClockWidget.canScheduleExact(context)) {
        Text("Allow precise alarms for timely clock updates. Without access, updates may be delayed.", style = MaterialTheme.typography.bodyMedium)
        OutlinedButton(onClick = {
            runCatching { context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                Uri.parse("package:${context.packageName}"))) }
        }) { Text("Allow precise updates") }
    }
    Text("Desk clock", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    val backgroundKey = prefs.getString("ThemeName", deskThemes[0].first)
    val backgroundLabel = deskThemes.firstOrNull { it.first == backgroundKey }?.second ?: deskThemes[0].second
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Surface(color = groupColor, shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 4.dp, bottomEnd = 4.dp)) {
            Row(Modifier.fillMaxWidth().clickable(onClick = onOpenClock).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Open desk clock", Modifier.weight(1f))
                Text("›", style = MaterialTheme.typography.headlineSmall)
            }
        }
        Surface(color = groupColor, shape = RoundedCornerShape(4.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Layout", style = MaterialTheme.typography.titleMedium)
                val layout = prefs.getString("desk_clock_layout", "classic")
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf("classic" to "Classic", "widget" to "Widget style").forEachIndexed { index, (value, label) ->
                        SegmentedButton(
                            selected = layout == value,
                            onClick = { prefs.edit().putString("desk_clock_layout", value).apply() },
                            shape = SegmentedButtonDefaults.itemShape(index, 2),
                            label = { Text(label) }
                        )
                    }
                }
                if (layout == "widget") {
                    Text("Clock size", style = MaterialTheme.typography.titleMedium)
                    val size = deskWidgetSize(prefs)
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        deskWidgetSizes.forEachIndexed { index, value ->
                            SegmentedButton(
                                selected = size == value,
                                onClick = { prefs.edit().putInt("desk_clock_widget_size", value).apply() },
                                shape = SegmentedButtonDefaults.itemShape(index, deskWidgetSizes.size),
                                label = { Text("$value%") }
                            )
                        }
                    }
                }
            }
        }
        Surface(color = groupColor, shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 20.dp, bottomEnd = 20.dp)) {
            Row(Modifier.fillMaxWidth().clickable(onClick = onChooseBackground).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Background")
                    Text(backgroundLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("›", style = MaterialTheme.typography.headlineSmall)
            }
        }
    }
    Text("About", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    val uriHandler = LocalUriHandler.current
    Surface(color = groupColor, shape = MaterialTheme.shapes.large) {
        Column(
            Modifier.fillMaxWidth().clickable { uriHandler.openUri("https://github.com/bhashanaliyanage") }.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Made with ❤️ by Bhashana", style = MaterialTheme.typography.titleMedium)
            Text("github.com/bhashanaliyanage ↗", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary)
        }
    }
    if (showResetConfirmation) {
        AlertDialog(
            onDismissRequest = { showResetConfirmation = false },
            title = { Text("Reset settings?") },
            text = { Text("All settings will be restored to their defaults.") },
            confirmButton = {
                TextButton(onClick = {
                    prefs.edit().clear().apply()
                    ClockWidget.refreshAll(context)
                    showResetConfirmation = false
                }) { Text("Reset") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmation = false }) { Text("Cancel") }
            }
        )
    }
    if (showPicker) {
        ColorDialog(prefs.getInt("textc", AndroidColor.WHITE).let { if (it == 0) AndroidColor.WHITE else it },
            onDismiss = { showPicker = false }, onSave = { color ->
                prefs.edit().putInt("textc", color).putString("colour", String.format("#%06X", 0xFFFFFF and color))
                    .putInt("clock_color_mode", ClockWidgetRenderer.COLOR_MODE_CUSTOM).apply()
                ClockWidget.refreshAll(context)
                showPicker = false
            })
    }
}

@Composable
private fun ColorDialog(initial: Int, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    var picker by remember { mutableStateOf<ColorPickerView?>(null) }
    var hex by remember { mutableStateOf(String.format("#%06X", 0xFFFFFF and initial)) }
    var error by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Custom color") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AndroidView(factory = { context -> ColorPickerView(context).apply {
                setEnabledBrightness(true); setEnabledAlpha(true); setInitialColor(initial); picker = this
            } }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = hex, onValueChange = {
                hex = it; error = false
                if (it.matches(Regex("#[0-9a-fA-F]{6}"))) picker?.setInitialColor(AndroidColor.parseColor(it))
            }, label = { Text("Hex color") }, isError = error, singleLine = true)
        }
    }, confirmButton = { TextButton(onClick = {
        if (!hex.matches(Regex("#[0-9a-fA-F]{6}"))) error = true else onSave(picker?.color ?: initial)
    }) { Text("Apply") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

private val deskThemes = listOf("AssXSDrrfgssdbh" to "Blank", "WdhbgfhghhdwaSSDfgdfg" to "Pattern",
    "HlknsdakjKJHfdskljhs" to "Grunge", "dAsdsQWdsfdSDfdsfS" to "Rock wall",
    "amoled_aurora" to "Teal aurora", "amoled_orbits" to "Violet orbits",
    "amoled_contours" to "Amber contours", "amoled_nebula" to "Crimson nebula")

@Composable
private fun DeskAppearanceSelector(initialKey: String, onDismiss: () -> Unit, onApply: (String) -> Unit, modifier: Modifier = Modifier) {
    var selectedIndex by rememberSaveable { mutableIntStateOf(deskThemes.indexOfFirst { it.first == initialKey }.coerceAtLeast(0)) }
    Column(modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            (listOf(4, 5, 6, 7, 0, 1, 2, 3)).forEach { index ->
                if (index == 4 || index == 0) {
                    Text(if (index == 4) "AMOLED" else "Legacy", style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(vertical = 8.dp))
                }
                val (key, label) = deskThemes[index]
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable { selectedIndex = index },
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = if (selectedIndex == index) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        DeskClockSample(key, Modifier.fillMaxWidth().height(150.dp))
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                            RadioButton(selected = selectedIndex == index, onClick = { selectedIndex = index })
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onDismiss) { Text("Cancel") }
            Spacer(Modifier.width(8.dp))
            Button(onClick = { onApply(deskThemes[selectedIndex].first) }) { Text("Apply") }
        }
    }
}

@Composable
private fun DeskClockSample(key: String, modifier: Modifier = Modifier) {
    val drawable = deskBackgroundDrawable(key)
    Box(modifier.background(Color.Black, RoundedCornerShape(20.dp)), contentAlignment = Alignment.Center) {
        if (drawable != null) {
            Image(painterResource(drawable), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("පෙ.ව. හයයි", color = Color.White, style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center, maxLines = 1)
            Text("6:00", color = Color.White, style = MaterialTheme.typography.labelMedium)
        }
    }
}

private fun deskBackgroundDrawable(key: String): Int? = when (key) {
    deskThemes[1].first -> R.drawable.sndbackgrund
    deskThemes[2].first -> R.drawable.sndsback
    deskThemes[3].first -> R.drawable.lastbck
    "amoled_aurora" -> R.drawable.amoled_aurora
    "amoled_orbits" -> R.drawable.amoled_orbits
    "amoled_contours" -> R.drawable.amoled_contours
    "amoled_nebula" -> R.drawable.amoled_nebula
    else -> null
}

private val deskWidgetSizes = listOf(50, 75, 100)

private fun deskWidgetSize(prefs: SharedPreferences): Int =
    prefs.getInt("desk_clock_widget_size", 50).takeIf { it in deskWidgetSizes } ?: 50

@Composable
private fun DeskClock(prefs: SharedPreferences, revision: Int) {
    val activity = LocalContext.current as Activity
    val selectedFont = remember(activity, revision) {
        FontFamily(SinhalaFonts.typeface(activity, SinhalaFonts.selected(activity)))
    }
    DisposableEffect(activity) {
        activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        WindowCompat.getInsetsController(activity.window, activity.window.decorView)
            .hide(WindowInsetsCompat.Type.statusBars())
        onDispose {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (!activity.isChangingConfigurations) {
                WindowCompat.getInsetsController(activity.window, activity.window.decorView)
                    .show(WindowInsetsCompat.Type.statusBars())
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }
    val shiftPositions = remember {
        listOf(0 to 0, -8 to -8, 0 to -8, 8 to -8, -8 to 0, 8 to 0, -8 to 8, 0 to 8, 8 to 8)
    }
    var shift by remember { mutableStateOf(shiftPositions.first()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            shift = shiftPositions.filter { it != shift }.random()
        }
    }
    val clockOffset = Modifier.offset(x = shift.first.dp, y = shift.second.dp)
    var time by remember { mutableStateOf(Clock().time) }
    LaunchedEffect(Unit) { while (true) { delay(1000); time = Clock().time } }
    @Suppress("UNUSED_VARIABLE") val changed = revision
    val background = deskBackgroundDrawable(prefs.getString("ThemeName", null) ?: deskThemes[0].first)
    val words = ClockWidgetRenderer.clockWords(time)
    if (time.minutes == "00") words[2] = "තත්පර කීපයකි"
    if (time.minutes == "49") words[2] = "විනාඩි හතලිස් නවයයි"
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        val clockSize = minOf(maxHeight.value * 0.15f, maxWidth.value * 0.07f).sp
        if (background != null) Image(painterResource(background), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        if (prefs.getString("desk_clock_layout", "classic") == "widget") {
            val bitmap = remember(time.hours, time.minutes, time.meridiem, revision) {
                ClockWidgetRenderer(activity, time, true, AndroidColor.WHITE).renderComposition()
            }
            val sizePercent = deskWidgetSize(prefs)
            AndroidView(
                factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
                modifier = clockOffset.fillMaxSize().padding(24.dp).graphicsLayer {
                    scaleX = sizePercent / 100f
                    scaleY = sizePercent / 100f
                },
                update = { it.setImageBitmap(bitmap) }
            )
        } else Column(clockOffset.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            words.forEach { Text(it, color = Color.White, fontFamily = selectedFont,
                fontSize = clockSize, lineHeight = clockSize * 1.1f, textAlign = TextAlign.Center, maxLines = 1) }
            Spacer(Modifier.height(16.dp))
            Text("${time.hours}  ${time.minutes}  ${time.meridiem}", color = Color.White)
        }
    }
}
