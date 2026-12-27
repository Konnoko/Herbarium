package com.example.ui.screens

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.preferences.SeedbedSettings
import com.example.data.preferences.WallpaperMode
import com.example.data.preferences.WallpaperTone
import com.example.service.MediaSessionHub
import com.example.service.SeedbedAccessibilityService
import com.example.service.WallpaperHelper
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.tr
import com.example.ui.state.ResolvedApp
import com.example.ui.state.SeedbedUiState
import com.example.ui.theme.IconShapeType
import com.example.ui.theme.SeedbedThemeDefaults
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.toComposeShape
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class OnboardingStep {
    WELCOME,
    PERMISSIONS,
    LAYOUT,
    APPS
}

private enum class AppPickTab {
    DOCK,
    HOME
}

private const val MAX_ONBOARDING_DOCK_APPS = 6

@Composable
fun OnboardingScreen(
    uiState: SeedbedUiState,
    onPreviewLanguage: (AppLanguage) -> Unit,
    onPreviewTheme: (ThemeMode) -> Unit,
    onUpdateSettings: ((SeedbedSettings) -> SeedbedSettings) -> Unit,
    onRequestBluetoothPermission: () -> Unit,
    onRefreshPermissions: () -> Unit,
    loadIcon: suspend (String, String?) -> ImageBitmap?,
    getCachedIcon: (String, String?) -> ImageBitmap?,
    onComplete: (
        language: AppLanguage,
        themeMode: ThemeMode,
        independentLayouts: Boolean,
        separateWallpaper: Boolean,
        dockPackages: List<String>,
        homePackages: List<String>
    ) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val ext = SeedbedThemeDefaults.colors

    var step by remember { mutableStateOf(OnboardingStep.WELCOME) }
    var selectedLanguage by remember { mutableStateOf(uiState.settings.appLanguage) }
    var selectedTheme by remember { mutableStateOf(uiState.settings.themeMode) }
    var independentLayouts by remember { mutableStateOf(false) }
    var separateWallpaper by remember { mutableStateOf(false) }

    var isAccessibilityEnabled by remember { mutableStateOf(SeedbedAccessibilityService.isEnabled(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isAccessibilityEnabled = SeedbedAccessibilityService.isEnabled(context)
                onRefreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val homeRoleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        onRefreshPermissions()
    }

    // Pre-select Dialer - Messages - Gmail - Camera for Dock and keep Home empty by default
    val dockSelection = remember { mutableStateListOf<String>() }
    val homeSelection = remember { mutableStateListOf<String>() }
    var hasSeededSelections by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.resolvedApps) {
        if (!hasSeededSelections && uiState.resolvedApps.isNotEmpty()) {
            hasSeededSelections = true
            val apps = uiState.resolvedApps
            val used = mutableSetOf<String>()
            fun findMatch(keywords: List<String>, exclude: List<String> = emptyList()): ResolvedApp? =
                apps.firstOrNull { app ->
                    if (app.packageName in used) return@firstOrNull false
                    val pkg = app.packageName.lowercase()
                    val lbl = app.originalLabel.lowercase()
                    val isExcluded = exclude.any { ex -> pkg.contains(ex) || lbl.contains(ex) }
                    !isExcluded && keywords.any { kw -> pkg.contains(kw) || lbl.contains(kw) }
                }

            val dialerApp = findMatch(
                keywords = listOf("dialer", "telecom", "phone", "teléfono", "llamadas"),
                exclude = listOf("headphone", "earphone", "bluetooth")
            )
            val messagesApp = findMatch(
                keywords = listOf("apps.messaging", "android.mms", "messaging", "messages", "mensajes", "sms")
            )
            val gmailApp = findMatch(listOf("com.google.android.gm", "gmail"))
                ?: findMatch(listOf("email", "mail", "correo"), exclude = listOf("voicemail"))
            val cameraApp = findMatch(listOf("camera", "cámara"))

            listOfNotNull(dialerApp, messagesApp, gmailApp, cameraApp).forEach { app ->
                dockSelection.add(app.packageName)
                used.add(app.packageName)
            }
        }
    }

    BackHandler(enabled = true) {
        val prev = OnboardingStep.entries.getOrNull(step.ordinal - 1)
        if (prev != null) step = prev
    }

    Surface(
        color = ext.canvas,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .fillMaxSize()
            .testTag("onboarding_root")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                // Step progress header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OnboardingStep.entries.forEach { entry ->
                        val active = entry.ordinal <= step.ordinal
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else ext.border
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val forward = targetState.ordinal >= initialState.ordinal
                        (fadeIn() + slideInHorizontally { if (forward) it / 8 else -it / 8 }) togetherWith
                            (fadeOut() + slideOutHorizontally { if (forward) -it / 8 else it / 8 })
                    },
                    label = "onboarding_step",
                    modifier = Modifier.weight(1f)
                ) { currentStep ->
                    when (currentStep) {
                        OnboardingStep.WELCOME -> WelcomeAppearanceStep(
                            selectedLanguage = selectedLanguage,
                            selectedTheme = selectedTheme,
                            onSelectLanguage = { lang ->
                                selectedLanguage = lang
                                onPreviewLanguage(lang)
                            },
                            onSelectTheme = { mode ->
                                selectedTheme = mode
                                onPreviewTheme(mode)
                            }
                        )

                        OnboardingStep.PERMISSIONS -> PermissionsStep(
                            hasBluetoothPermission = uiState.bluetoothState.hasPermission,
                            hasNotificationAccess = uiState.mediaState.hasPermission,
                            hasAccessibility = isAccessibilityEnabled,
                            isDefaultLauncher = uiState.isDefaultLauncher,
                            onRequestBluetooth = onRequestBluetoothPermission,
                            onOpenNotificationAccess = { MediaSessionHub.openNotificationAccessSettings(context) },
                            onOpenAccessibility = { SeedbedAccessibilityService.openAccessibilitySettings(context) },
                            onRequestDefaultLauncher = {
                                requestOnboardingDefaultLauncher(context) { intent ->
                                    homeRoleLauncher.launch(intent)
                                }
                            }
                        )

                        OnboardingStep.LAYOUT -> LayoutSetupStep(
                            settings = uiState.settings,
                            independentLayouts = independentLayouts,
                            separateWallpaper = separateWallpaper,
                            onToggleIndependentLayouts = { independentLayouts = it },
                            onToggleSeparateWallpaper = { enabled ->
                                separateWallpaper = enabled
                                onUpdateSettings { it.copy(separateLandscapeWallpaper = enabled) }
                            },
                            onUpdateSettings = onUpdateSettings
                        )

                        OnboardingStep.APPS -> AppSelectionStep(
                            apps = uiState.resolvedApps,
                            dockSelected = dockSelection,
                            homeSelected = homeSelection,
                            iconShape = uiState.settings.iconShape,
                            iconPackKey = uiState.settings.iconPackPackage,
                            loadIcon = loadIcon,
                            getCachedIcon = getCachedIcon,
                            onToggleDock = { pkg ->
                                if (pkg in dockSelection) {
                                    dockSelection.remove(pkg)
                                } else if (dockSelection.size < MAX_ONBOARDING_DOCK_APPS) {
                                    dockSelection.add(pkg)
                                    homeSelection.remove(pkg)
                                }
                            },
                            onToggleHome = { pkg ->
                                if (pkg in homeSelection) {
                                    homeSelection.remove(pkg)
                                } else {
                                    homeSelection.add(pkg)
                                    dockSelection.remove(pkg)
                                }
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Footer navigation bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (step.ordinal > 0) {
                        OutlinedButton(
                            onClick = { step = OnboardingStep.entries[step.ordinal - 1] },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("onboarding_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = tr("Atrás", "Back"),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr("Atrás", "Back"))
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    if (step == OnboardingStep.PERMISSIONS) {
                        TextButton(
                            onClick = { step = OnboardingStep.LAYOUT },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("onboarding_skip_permissions_button")
                        ) {
                            Text(tr("Más tarde", "Later"))
                        }
                    }

                    val isLast = step == OnboardingStep.APPS
                    Button(
                        onClick = {
                            if (isLast) {
                                onComplete(
                                    selectedLanguage,
                                    selectedTheme,
                                    independentLayouts,
                                    separateWallpaper,
                                    dockSelection.toList(),
                                    homeSelection.toList()
                                )
                            } else {
                                step = OnboardingStep.entries[step.ordinal + 1]
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag(if (isLast) "onboarding_finish_button" else "onboarding_next_button")
                    ) {
                        Text(
                            text = if (isLast) tr("Empezar", "Get started") else tr("Siguiente", "Next"),
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = if (isLast) Icons.Outlined.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeAppearanceStep(
    selectedLanguage: AppLanguage,
    selectedTheme: ThemeMode,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit
) {
    val ext = SeedbedThemeDefaults.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.primaryContainer)
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Home,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(30.dp)
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = tr("Bienvenido a Herbarium", "Welcome to Herbarium"),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = tr(
                    "Prepara tu pantalla de inicio en unos segundos. Puedes cambiar todo después desde Ajustes.",
                    "Set up your home screen in a few seconds. You can change everything later in Settings."
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = ext.mutedText
            )
        }

        // Language selector
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = tr("Idioma", "Language"),
                style = MaterialTheme.typography.titleSmall,
                color = ext.mutedText
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = selectedLanguage == AppLanguage.ENGLISH,
                    onClick = { onSelectLanguage(AppLanguage.ENGLISH) },
                    label = { Text("English") },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("onboarding_lang_en")
                )
                FilterChip(
                    selected = selectedLanguage == AppLanguage.SPANISH,
                    onClick = { onSelectLanguage(AppLanguage.SPANISH) },
                    label = { Text("Español") },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("onboarding_lang_es")
                )
            }
        }

        // Default launcher theme selector ("Tema del launcher por defecto = Preguntar")
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = tr("¿Qué tema prefieres por defecto?", "Which default theme do you prefer?"),
                style = MaterialTheme.typography.titleSmall,
                color = ext.mutedText
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ThemeChoiceCard(
                    label = tr("Claro", "Light"),
                    icon = Icons.Outlined.LightMode,
                    selected = selectedTheme == ThemeMode.LIGHT,
                    onClick = { onSelectTheme(ThemeMode.LIGHT) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("onboarding_theme_light")
                )
                ThemeChoiceCard(
                    label = tr("Oscuro", "Dark"),
                    icon = Icons.Outlined.DarkMode,
                    selected = selectedTheme == ThemeMode.DARK,
                    onClick = { onSelectTheme(ThemeMode.DARK) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("onboarding_theme_dark")
                )
                ThemeChoiceCard(
                    label = tr("Sistema", "System"),
                    icon = Icons.Outlined.SettingsBrightness,
                    selected = selectedTheme == ThemeMode.AUTO,
                    onClick = { onSelectTheme(ThemeMode.AUTO) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("onboarding_theme_auto")
                )
            }
        }
    }
}

@Composable
private fun ThemeChoiceCard(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = SeedbedThemeDefaults.colors
    val shape = RoundedCornerShape(16.dp)
    Surface(
        shape = shape,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else ext.elevatedSurface,
        modifier = modifier
            .border(
                width = if (selected) 1.5.dp else 0.75.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else ext.border,
                shape = shape
            )
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PermissionsStep(
    hasBluetoothPermission: Boolean,
    hasNotificationAccess: Boolean,
    hasAccessibility: Boolean,
    isDefaultLauncher: Boolean,
    onRequestBluetooth: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onRequestDefaultLauncher: () -> Unit
) {
    val ext = SeedbedThemeDefaults.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = tr("Permisos recomendados", "Recommended permissions"),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = tr(
                    "Herbarium solo pide lo necesario para sus widgets y gestos. Todo es opcional.",
                    "Herbarium only asks for what its widgets and gestures need. Everything is optional."
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = ext.mutedText
            )
        }

        PermissionExplanationCard(
            icon = Icons.Outlined.NotificationsActive,
            title = tr("Acceso a notificaciones", "Notification access"),
            reason = tr(
                "Necesario para controlar tu música (carátula y botones) y mostrar números de notificación en los iconos.",
                "Needed to control music (cover art & buttons) and show notification count badges on icons."
            ),
            granted = hasNotificationAccess,
            actionLabel = tr("Activar", "Enable"),
            onAction = onOpenNotificationAccess,
            testTag = "onboarding_perm_notifications"
        )

        PermissionExplanationCard(
            icon = Icons.Outlined.Bluetooth,
            title = tr("Dispositivos cercanos", "Nearby devices"),
            reason = tr(
                "Permite detectar auriculares, altavoces o relojes conectados y mostrar su % de batería en el widget.",
                "Detects connected earbuds, speakers, or watches and displays their battery % on the widget."
            ),
            granted = hasBluetoothPermission,
            actionLabel = tr("Permitir", "Allow"),
            onAction = onRequestBluetooth,
            testTag = "onboarding_perm_bluetooth"
        )

        PermissionExplanationCard(
            icon = Icons.Outlined.AccessibilityNew,
            title = tr("Accesibilidad (opcional)", "Accessibility (optional)"),
            reason = tr(
                "Usado para bloquear la pantalla con doble toque, desplegar notificaciones y hacer zoom exacto al borrar el reloj.",
                "Used for double-tap lock, swipe-down notifications, and exact zoom in the clock eraser."
            ),
            granted = hasAccessibility,
            actionLabel = tr("Abrir", "Open"),
            onAction = onOpenAccessibility,
            testTag = "onboarding_perm_accessibility"
        )

        PermissionExplanationCard(
            icon = Icons.Outlined.PhoneAndroid,
            title = tr("Lanzador predeterminado", "Default launcher"),
            reason = tr(
                "Opcional: permite que el botón de inicio abra siempre Herbarium directamente.",
                "Optional: makes the Home button open Herbarium directly."
            ),
            granted = isDefaultLauncher,
            actionLabel = tr("Elegir", "Set"),
            onAction = onRequestDefaultLauncher,
            testTag = "onboarding_perm_home"
        )
    }
}

@Composable
private fun PermissionExplanationCard(
    icon: ImageVector,
    title: String,
    reason: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
    testTag: String
) {
    val ext = SeedbedThemeDefaults.colors
    val shape = RoundedCornerShape(18.dp)
    Surface(
        shape = shape,
        color = if (granted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else ext.elevatedSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 0.75.dp,
                color = if (granted) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else ext.border,
                shape = shape
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        if (granted) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText
                )
            }
            if (granted) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = tr("Concedido", "Granted"),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            } else {
                OutlinedButton(
                    onClick = onAction,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag(testTag)
                ) {
                    Text(actionLabel, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun LayoutSetupStep(
    settings: SeedbedSettings,
    independentLayouts: Boolean,
    separateWallpaper: Boolean,
    onToggleIndependentLayouts: (Boolean) -> Unit,
    onToggleSeparateWallpaper: (Boolean) -> Unit,
    onUpdateSettings: ((SeedbedSettings) -> SeedbedSettings) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ext = SeedbedThemeDefaults.colors
    val lang = com.example.ui.i18n.LocalAppLanguage.current

    var wallpaperTab by remember { mutableStateOf(0) }
    var pickingForLandscape by remember { mutableStateOf(false) }
    var isSavingWallpaper by remember { mutableStateOf(false) }

    val wallpaperPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val targetLandscape = pickingForLandscape
            isSavingWallpaper = true
            scope.launch {
                val savedPath = WallpaperHelper.savePickedWallpaper(
                    context = context,
                    uri = uri,
                    isLandscape = targetLandscape
                )
                isSavingWallpaper = false
                if (savedPath != null) {
                    val version = System.currentTimeMillis()
                    onUpdateSettings {
                        if (targetLandscape) {
                            it.copy(
                                separateLandscapeWallpaper = true,
                                landscapeWallpaperMode = WallpaperMode.CUSTOM_PHOTO,
                                landscapeCustomWallpaperPath = savedPath,
                                landscapeCustomWallpaperVersion = version,
                                landscapeWallpaperTone = WallpaperTone.NONE,
                                landscapeSystemWallpaperDim = 0f
                            )
                        } else {
                            it.copy(
                                wallpaperMode = WallpaperMode.CUSTOM_PHOTO,
                                customWallpaperPath = savedPath,
                                customWallpaperVersion = version,
                                wallpaperTone = WallpaperTone.NONE,
                                systemWallpaperDim = 0f
                            )
                        }
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = tr("Escritorios y fondos", "Layouts & wallpapers"),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = tr(
                    "Decide si quieres una distribución y fondo distintos cuando giras el dispositivo.",
                    "Choose whether portrait and landscape use separate layouts and wallpapers."
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = ext.mutedText
            )
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ext.elevatedSurface,
            modifier = Modifier
                .fillMaxWidth()
                .border(0.75.dp, ext.border, RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleIndependentLayouts(!independentLayouts) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ScreenRotation,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Escritorios independientes", "Independent home layouts"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = tr(
                                "Ordena iconos y widgets por separado en vertical y horizontal.",
                                "Arrange icons and widgets separately for portrait and landscape."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText
                        )
                    }
                    Switch(
                        checked = independentLayouts,
                        onCheckedChange = onToggleIndependentLayouts,
                        colors = SeedbedThemeDefaults.switchColors(),
                        modifier = Modifier.testTag("onboarding_independent_layouts_switch")
                    )
                }

                HorizontalDivider(color = ext.border.copy(alpha = 0.7f))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleSeparateWallpaper(!separateWallpaper) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Wallpaper,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Fondos de pantalla independientes", "Separate wallpapers"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = tr(
                                "Usa un fondo diferente en modo horizontal.",
                                "Use a different wallpaper when in landscape mode."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText
                        )
                    }
                    Switch(
                        checked = separateWallpaper,
                        onCheckedChange = onToggleSeparateWallpaper,
                        colors = SeedbedThemeDefaults.switchColors(),
                        modifier = Modifier.testTag("onboarding_separate_wallpaper_switch")
                    )
                }
            }
        }

        AnimatedVisibility(visible = separateWallpaper) {
            val editingLandscape = wallpaperTab == 1
            val editedMode = if (editingLandscape) settings.landscapeWallpaperMode else settings.wallpaperMode
            val editedTone = if (editingLandscape) settings.landscapeWallpaperTone else settings.wallpaperTone
            val editedDim = if (editingLandscape) settings.landscapeSystemWallpaperDim else settings.systemWallpaperDim
            val editedCustomPath = if (editingLandscape) settings.landscapeCustomWallpaperPath else settings.customWallpaperPath
            val editedCustomVersion = if (editingLandscape) settings.landscapeCustomWallpaperVersion else settings.customWallpaperVersion

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ext.elevatedSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.75.dp, ext.border, RoundedCornerShape(18.dp))
                    .testTag("onboarding_separate_wallpaper_config")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PrimaryTabRow(
                        selectedTabIndex = wallpaperTab,
                        containerColor = Color.Transparent,
                        modifier = Modifier.testTag("onboarding_wallpaper_orientation_tabs")
                    ) {
                        Tab(
                            selected = wallpaperTab == 0,
                            onClick = { wallpaperTab = 0 },
                            text = { Text(tr("Vertical", "Portrait")) }
                        )
                        Tab(
                            selected = wallpaperTab == 1,
                            onClick = { wallpaperTab = 1 },
                            text = { Text(tr("Horizontal", "Landscape")) }
                        )
                    }

                    val thumbShape = RoundedCornerShape(14.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(96.dp)
                            .clip(thumbShape)
                            .border(0.75.dp, ext.border, thumbShape)
                    ) {
                        if (editedMode == WallpaperMode.SYSTEM_WALLPAPER) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            colors = if (ext.isDark) {
                                                listOf(Color(0xFF212327), Color(0xFF2D2A29), Color(0xFF1C1F24))
                                            } else {
                                                listOf(Color(0xFFE6E4DF), Color(0xFFE5DFD5), Color(0xFFD6DAE0))
                                            }
                                        )
                                    )
                            )
                            val toneOverlay = when (editedTone) {
                                WallpaperTone.NONE -> Color.Transparent
                                WallpaperTone.DARKEN -> Color.Black.copy(alpha = editedDim.coerceIn(0f, 0.85f))
                                WallpaperTone.LIGHTEN -> Color.White.copy(alpha = editedDim.coerceIn(0f, 0.85f))
                            }
                            if (toneOverlay != Color.Transparent) {
                                Box(modifier = Modifier.fillMaxSize().background(toneOverlay))
                            }
                        } else {
                            WallpaperBackdrop(
                                mode = editedMode,
                                wallpaperTone = editedTone,
                                toneIntensity = editedDim,
                                customWallpaperPath = editedCustomPath,
                                customWallpaperVersion = editedCustomVersion,
                                enableBlurTransition = settings.wallpaperBlurTransition,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.52f),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                        ) {
                            Text(
                                text = if (editingLandscape) {
                                    "${tr("Horizontal", "Landscape")} · ${editedMode.localizedLabel(lang)}"
                                } else {
                                    "${tr("Vertical", "Portrait")} · ${editedMode.localizedLabel(lang)}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    val availableModes = if (editedCustomPath != null || editedMode == WallpaperMode.CUSTOM_PHOTO) {
                        WallpaperMode.entries
                    } else {
                        listOf(WallpaperMode.SYSTEM_WALLPAPER)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableModes.forEach { mode ->
                            FilterChip(
                                selected = editedMode == mode,
                                onClick = {
                                    onUpdateSettings {
                                        if (editingLandscape) it.copy(landscapeWallpaperMode = mode)
                                        else it.copy(wallpaperMode = mode)
                                    }
                                },
                                label = { Text(mode.localizedLabel(lang)) }
                            )
                        }
                    }

                    Button(
                        onClick = {
                            pickingForLandscape = editingLandscape
                            wallpaperPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isSavingWallpaper,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_pick_wallpaper_photo_button")
                    ) {
                        Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            when {
                                isSavingWallpaper -> tr("Guardando foto…", "Saving photo…")
                                editingLandscape -> tr("Elegir foto para horizontal", "Pick photo for landscape")
                                else -> tr("Elegir foto para vertical", "Pick photo for portrait")
                            }
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WallpaperTone.entries.forEach { tone ->
                            val label = when (tone) {
                                WallpaperTone.NONE -> tr("Original", "Original")
                                WallpaperTone.DARKEN -> tr("Oscurecer", "Darken")
                                WallpaperTone.LIGHTEN -> tr("Aclarar", "Lighten")
                            }
                            FilterChip(
                                selected = editedTone == tone,
                                onClick = {
                                    onUpdateSettings {
                                        val nextDim = if (tone == WallpaperTone.NONE) 0f else editedDim.coerceAtLeast(0.18f)
                                        if (editingLandscape) {
                                            it.copy(landscapeWallpaperTone = tone, landscapeSystemWallpaperDim = nextDim)
                                        } else {
                                            it.copy(wallpaperTone = tone, systemWallpaperDim = nextDim)
                                        }
                                    }
                                },
                                label = { Text(label) }
                            )
                        }
                    }

                    if (editedTone != WallpaperTone.NONE) {
                        Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = tr("Intensidad del filtro", "Filter intensity"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ext.mutedText
                                )
                                Text(
                                    text = "${(editedDim * 100f).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.mutedText
                                )
                            }
                            Slider(
                                value = editedDim.coerceIn(0f, 0.85f),
                                onValueChange = { v ->
                                    onUpdateSettings {
                                        if (editingLandscape) it.copy(landscapeSystemWallpaperDim = v)
                                        else it.copy(systemWallpaperDim = v)
                                    }
                                },
                                valueRange = 0f..0.85f
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            runCatching {
                                val intent = Intent(Intent.ACTION_SET_WALLPAPER)
                                context.startActivity(Intent.createChooser(intent, lang.tr("Fondo del sistema", "System wallpaper")))
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_open_system_wallpaper_button")
                    ) {
                        Icon(Icons.Outlined.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("Abrir fondos del sistema", "Open system wallpapers"))
                    }
                }
            }
        }
    }
}

@Composable
private fun AppSelectionStep(
    apps: List<ResolvedApp>,
    dockSelected: List<String>,
    homeSelected: List<String>,
    iconShape: IconShapeType,
    iconPackKey: String?,
    loadIcon: suspend (String, String?) -> ImageBitmap?,
    getCachedIcon: (String, String?) -> ImageBitmap?,
    onToggleDock: (String) -> Unit,
    onToggleHome: (String) -> Unit
) {
    val ext = SeedbedThemeDefaults.colors
    var activeTab by remember { mutableStateOf(AppPickTab.DOCK) }
    var search by remember { mutableStateOf("") }

    val filtered = remember(apps, search) {
        val q = search.trim().lowercase()
        val sorted = apps.sortedBy { it.label.lowercase() }
        if (q.isEmpty()) sorted
        else sorted.filter { it.label.lowercase().contains(q) }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = tr("Elige tus aplicaciones", "Pick your apps"),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = tr(
                    "Selecciona qué iconos aparecerán en el dock y en el escritorio.",
                    "Choose which icons appear in the dock and on the home screen."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = ext.mutedText
            )
        }

        PrimaryTabRow(
            selectedTabIndex = activeTab.ordinal,
            containerColor = Color.Transparent
        ) {
            Tab(
                selected = activeTab == AppPickTab.DOCK,
                onClick = { activeTab = AppPickTab.DOCK },
                text = { Text("Dock (${dockSelected.size}/$MAX_ONBOARDING_DOCK_APPS)") },
                modifier = Modifier.testTag("onboarding_tab_dock")
            )
            Tab(
                selected = activeTab == AppPickTab.HOME,
                onClick = { activeTab = AppPickTab.HOME },
                text = { Text(tr("Inicio (${homeSelected.size})", "Home (${homeSelected.size})")) },
                modifier = Modifier.testTag("onboarding_tab_home")
            )
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text(tr("Buscar aplicación…", "Search app…")) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_app_search")
        )

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 82.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("onboarding_apps_grid"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(filtered, key = { it.packageName }) { app ->
                val isDock = app.packageName in dockSelected
                val isHome = app.packageName in homeSelected
                val selectedInTab = if (activeTab == AppPickTab.DOCK) isDock else isHome
                val otherBadge = when {
                    activeTab == AppPickTab.DOCK && isHome -> tr("Inicio", "Home")
                    activeTab == AppPickTab.HOME && isDock -> "Dock"
                    else -> null
                }
                val shape = RoundedCornerShape(16.dp)
                val cached = remember(app.packageName, iconPackKey) {
                    getCachedIcon(app.packageName, app.className)
                }
                val iconBitmap by produceState(initialValue = cached, key1 = app.packageName, key2 = iconPackKey) {
                    if (value == null) value = loadIcon(app.packageName, app.className)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(
                            if (selectedInTab) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            else ext.elevatedSurface
                        )
                        .border(
                            width = if (selectedInTab) 1.25.dp else 0.75.dp,
                            color = if (selectedInTab) MaterialTheme.colorScheme.primary else ext.border,
                            shape = shape
                        )
                        .clickable {
                            if (activeTab == AppPickTab.DOCK) onToggleDock(app.packageName)
                            else onToggleHome(app.packageName)
                        }
                        .padding(horizontal = 6.dp, vertical = 10.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(iconShape.toComposeShape())
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center
                        ) {
                            val bmp = iconBitmap
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = app.label,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.5.sp,
                                lineHeight = 14.sp,
                                fontWeight = if (selectedInTab) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (selectedInTab) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = tr("Seleccionado", "Selected"),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(18.dp)
                        )
                    } else if (otherBadge != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ext.border.copy(alpha = 0.9f),
                            modifier = Modifier.align(Alignment.TopEnd)
                        ) {
                            Text(
                                text = otherBadge,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = ext.mutedText,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun requestOnboardingDefaultLauncher(context: Context, launchForResult: (Intent) -> Unit) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val roleManager = context.getSystemService(RoleManager::class.java)
        if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
            runCatching {
                val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
                launchForResult(intent)
                return
            }
        }
    }
    val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }.onFailure {
        val chooser = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(Intent.createChooser(chooser, "Home")) }
    }
}
