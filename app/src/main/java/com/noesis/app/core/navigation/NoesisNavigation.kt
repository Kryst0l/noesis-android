package com.noesis.app.core.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.noesis.app.core.designsystem.CardVisualStyle
import com.noesis.app.core.designsystem.NoesisThemeTokens
import com.noesis.app.core.designsystem.rememberNoesisHaptics
import com.noesis.app.core.i18n.appStrings
import com.noesis.app.data.local.CognitiveRepository
import com.noesis.app.data.local.UserSettings
import com.noesis.app.feature.argumentation.ArgumentationScreen
import com.noesis.app.feature.calibration.CalibrationScreen
import com.noesis.app.feature.chess.ChessWebScreen
import com.noesis.app.feature.faces.RealFacesScreen
import com.noesis.app.feature.fieldops.FieldOpsScreen
import com.noesis.app.feature.focus.FocusFullScreenOverlay
import com.noesis.app.feature.focus.FocusSessionController
import com.noesis.app.feature.gatekeeper.GatekeeperScreen
import kotlinx.coroutines.launch
import com.noesis.app.feature.home.HomeScreen
import com.noesis.app.feature.notes.NotesScreen
import com.noesis.app.feature.planner.PlannerScreen
import com.noesis.app.feature.practice.PracticeHubScreen
import com.noesis.app.feature.settings.SettingsScreen
import com.noesis.app.feature.tools.ToolsHubScreen

object NoesisRoutes {
    const val FOCUS = "focus"
    const val PRACTICE = "practice"
    const val TOOLS = "tools"
    const val FACES = "faces"
    const val CHESS = "chess"
    const val PLANNER = "planner"
    const val NOTES = "notes"
    const val BLOCKER = "blocker"
    const val SETTINGS = "settings"
    const val FIELD_OPS = "field_ops"
    const val FIELD_OPS_MANAGE = "field_ops_manage"
    const val ARGUMENTATION = "argumentation"
    const val ARGUMENTATION_MODE = "argumentation/{mode}"
    const val CALIBRATION = "calibration"
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val accent: androidx.compose.ui.graphics.Color
)

@Composable
fun NoesisAppRoot(repository: CognitiveRepository) {
    val navController = rememberNavController()
    val colors = NoesisThemeTokens.colors
    val strings = appStrings()
    val haptics = rememberNoesisHaptics()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val settings by repository.prefs.settingsFlow.collectAsState(initial = UserSettings())
    val focusState by FocusSessionController.state.collectAsState()
    val scope = rememberCoroutineScope()

    var fullscreenEditorOpen by remember { mutableStateOf(false) }
    var showFullScreenClock by remember { mutableStateOf(false) }
    var plannerRequestedTab by remember { mutableIntStateOf(-1) }

    LaunchedEffect(focusState.isRunning) {
        if (!focusState.isRunning) {
            showFullScreenClock = false
        }
    }

    val showFacesInsidePractice = settings.showFacesTab && !settings.facesInBottomBar
    val showFieldOpsInsidePractice = settings.showFieldOpsModule && !settings.fieldOpsInBottomBar
    val showArgInsidePractice = settings.showArgumentationModule && !settings.argumentationInBottomBar
    val showCalInsidePractice = settings.showCalibrationModule && !settings.calibrationInBottomBar
    val showPracticeTab = settings.showPracticeHubInBar && (
        !settings.toolsInBottomBar ||
            showFacesInsidePractice ||
            showFieldOpsInsidePractice ||
            showArgInsidePractice ||
            showCalInsidePractice ||
            settings.showArgumentationModule ||
            settings.showCalibrationModule
        )

    val tabs = buildList {
        settings.bottomNavOrderList.forEach { key ->
            when (key) {
                "focus" -> add(BottomNavTab(NoesisRoutes.FOCUS, strings.tabFocus, Icons.Rounded.Bolt, colors.accentChess))
                "planner" -> add(BottomNavTab(NoesisRoutes.PLANNER, strings.tabPlanner, Icons.Rounded.Checklist, colors.accentStrategy))
                "faces" -> if (settings.showFacesTab && settings.facesInBottomBar) {
                    add(BottomNavTab(NoesisRoutes.FACES, strings.tabFaces, Icons.Rounded.RemoveRedEye, colors.accentEq))
                }
                "chess" -> if (settings.webTabMode != "hidden") {
                    val isBrowser = settings.webTabMode == "browser"
                    add(
                        BottomNavTab(
                            route = NoesisRoutes.CHESS,
                            label = if (isBrowser) strings.tabBrowser else strings.tabChess,
                            icon = if (isBrowser) Icons.Rounded.Language else Icons.Rounded.GridOn,
                            accent = colors.accentCyber
                        )
                    )
                }
                "practice" -> if (showPracticeTab) {
                    add(BottomNavTab(NoesisRoutes.PRACTICE, strings.tabPractice, Icons.Rounded.Explore, colors.accentMemory))
                }
                "notes" -> if (settings.showNotesModule) {
                    add(BottomNavTab(NoesisRoutes.NOTES, strings.tabNotes, Icons.Rounded.Description, colors.accentFocus))
                }
                "blocker" -> add(BottomNavTab(NoesisRoutes.BLOCKER, strings.tabBlocker, Icons.Rounded.Shield, colors.accentBarrier))
                "field_ops" -> if (settings.showFieldOpsModule && settings.fieldOpsInBottomBar) {
                    add(BottomNavTab(NoesisRoutes.FIELD_OPS, if (strings.isRussian) "Миссии" else "Ops", Icons.Rounded.Explore, colors.accentMemory))
                }
                "argumentation" -> if (settings.showArgumentationModule && settings.argumentationInBottomBar) {
                    add(BottomNavTab(NoesisRoutes.ARGUMENTATION, if (strings.isRussian) "Спор" else "Frame", Icons.Rounded.Forum, colors.accentStrategy))
                }
                "calibration" -> if (settings.showCalibrationModule && settings.calibrationInBottomBar) {
                    add(BottomNavTab(NoesisRoutes.CALIBRATION, if (strings.isRussian) "Прогнозы" else "Odds", Icons.Rounded.TrackChanges, colors.accentFocus))
                }
                "tools" -> if (settings.toolsInBottomBar) {
                    add(BottomNavTab(NoesisRoutes.TOOLS, if (strings.isRussian) "Инструменты" else "Tools", Icons.Rounded.AutoAwesome, colors.accentChess))
                }
            }
        }
    }

    val showBottomBar = !fullscreenEditorOpen && tabs.any { it.route == currentRoute }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val liveStatusTopDp = with(density) { WindowInsets.statusBars.getTop(this).toDp() }
    val liveNavBottomDp = with(density) { WindowInsets.navigationBars.getBottom(this).toDp() }
    var stableStatusTopDp by remember { mutableStateOf(liveStatusTopDp) }
    var stableNavBottomDp by remember { mutableStateOf(liveNavBottomDp) }
    SideEffect {
        if (!showFullScreenClock) {
            if (liveStatusTopDp > 0.dp && stableStatusTopDp != liveStatusTopDp) {
                stableStatusTopDp = liveStatusTopDp
            }
            if (liveNavBottomDp != stableNavBottomDp) {
                stableNavBottomDp = liveNavBottomDp
            }
        }
    }

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = colors.bgVoid,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showBottomBar) {
                    NoesisBottomBar(
                        tabs = tabs,
                        currentRoute = currentRoute,
                        navBottomPadding = stableNavBottomDp,
                        onSelect = { route ->
                            haptics.tick()
                            navigateTopTab(route)
                        }
                    )
                }
            }
        ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bgVoid)
        ) {
            if (colors.cardStyle == CardVisualStyle.LIQUID_GLASS || (colors.cardStyle == CardVisualStyle.FLAT && colors.isDark)) {
                val glowAlpha1 = if (colors.isGlass) 0.22f else 0.11f
                val glowAlpha2 = if (colors.isGlass) 0.15f else 0.08f
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r1 = size.width * 0.85f
                    val r2 = size.width * 0.78f
                    if (size.width <= 1f || size.height <= 1f || r1 <= 1f || r2 <= 1f) return@Canvas
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(colors.ambientGlowPrimary.copy(alpha = glowAlpha1), Color.Transparent),
                            center = Offset(size.width * 0.86f, size.height * 0.08f),
                            radius = r1
                        ),
                        radius = r1,
                        center = Offset(size.width * 0.86f, size.height * 0.08f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(colors.ambientGlowSecondary.copy(alpha = glowAlpha2), Color.Transparent),
                            center = Offset(size.width * 0.14f, size.height * 0.84f),
                            radius = r2
                        ),
                        radius = r2,
                        center = Offset(size.width * 0.14f, size.height * 0.84f)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = stableStatusTopDp, bottom = innerPadding.calculateBottomPadding())
            ) {
                NavHost(
                    navController = navController,
                    startDestination = NoesisRoutes.FOCUS
                ) {
                    composable(NoesisRoutes.FOCUS) {
                        HomeScreen(
                            repository = repository,
                            onOpenSettings = { navController.navigate(NoesisRoutes.SETTINGS) },
                            onOpenFaces = { navigateTopTab(NoesisRoutes.FACES) },
                            onOpenChess = { navigateTopTab(NoesisRoutes.CHESS) },
                            onOpenPlannerGoals = {
                                plannerRequestedTab = 1
                                navigateTopTab(NoesisRoutes.PLANNER)
                            },
                            onShowFullScreenClock = { showFullScreenClock = true },
                            isFullScreenClockShowing = showFullScreenClock
                        )
                    }
                    composable(NoesisRoutes.PRACTICE) {
                        PracticeHubScreen(
                            repository = repository,
                            onOpenTools = { navController.navigate(NoesisRoutes.TOOLS) },
                            onOpenFaces = { navController.navigate(NoesisRoutes.FACES) },
                            onOpenFieldOps = { navController.navigate(NoesisRoutes.FIELD_OPS) },
                            onOpenArgumentation = { mode -> navController.navigate("${NoesisRoutes.ARGUMENTATION}/$mode") },
                            onOpenCalibration = { navController.navigate(NoesisRoutes.CALIBRATION) },
                            onOpenSettings = { navController.navigate(NoesisRoutes.SETTINGS) }
                        )
                    }
                    composable(NoesisRoutes.TOOLS) {
                        ToolsHubScreen(
                            repository = repository,
                            onBack = if (settings.toolsInBottomBar) null else ({ navController.popBackStack() }),
                            onOpenSettings = { navController.navigate(NoesisRoutes.SETTINGS) }
                        )
                    }
                    composable(NoesisRoutes.FACES) {
                        RealFacesScreen(
                            repository = repository,
                            onOpenSettings = { navController.navigate(NoesisRoutes.SETTINGS) }
                        )
                    }
                    composable(NoesisRoutes.CHESS) {
                        ChessWebScreen(repository = repository)
                    }
                    composable(NoesisRoutes.PLANNER) {
                        PlannerScreen(
                            repository = repository,
                            requestedTab = plannerRequestedTab,
                            onConsumeRequestedTab = { plannerRequestedTab = -1 },
                            onEditorVisibilityChange = { open -> fullscreenEditorOpen = open },
                            onOpenSettings = { navController.navigate(NoesisRoutes.SETTINGS) }
                        )
                    }
                    composable(NoesisRoutes.NOTES) {
                        NotesScreen(
                            repository = repository,
                            onEditorVisibilityChange = { open -> fullscreenEditorOpen = open }
                        )
                    }
                    composable(NoesisRoutes.BLOCKER) {
                        GatekeeperScreen(
                            repository = repository,
                            onOpenSettings = { navController.navigate(NoesisRoutes.SETTINGS) }
                        )
                    }
                    composable(NoesisRoutes.SETTINGS) {
                        SettingsScreen(
                            repository = repository,
                            onBack = { navController.popBackStack() },
                            onOpenFieldOpsManager = { navController.navigate(NoesisRoutes.FIELD_OPS_MANAGE) }
                        )
                    }
                    composable(NoesisRoutes.FIELD_OPS) {
                        FieldOpsScreen(
                            repository = repository,
                            onBack = if (settings.fieldOpsInBottomBar) null else ({ navController.popBackStack() }),
                            openManageInitially = false
                        )
                    }
                    composable(NoesisRoutes.FIELD_OPS_MANAGE) {
                        FieldOpsScreen(
                            repository = repository,
                            onBack = { navController.popBackStack() },
                            openManageInitially = true
                        )
                    }
                    composable(NoesisRoutes.ARGUMENTATION) {
                        ArgumentationScreen(
                            repository = repository,
                            initialMode = 0,
                            onBack = if (settings.argumentationInBottomBar) null else ({ navController.popBackStack() }),
                            onOpenSettings = { navController.navigate(NoesisRoutes.SETTINGS) }
                        )
                    }
                    composable(NoesisRoutes.ARGUMENTATION_MODE) { backStackEntry ->
                        val m = backStackEntry.arguments?.getString("mode")?.toIntOrNull() ?: 0
                        ArgumentationScreen(
                            repository = repository,
                            initialMode = m,
                            onBack = { navController.popBackStack() },
                            onOpenSettings = { navController.navigate(NoesisRoutes.SETTINGS) }
                        )
                    }
                    composable(NoesisRoutes.CALIBRATION) {
                        CalibrationScreen(
                            repository = repository,
                            onBack = if (settings.calibrationInBottomBar) null else ({ navController.popBackStack() }),
                            onOpenSettings = { navController.navigate(NoesisRoutes.SETTINGS) }
                        )
                    }
                }
            }
        }
    }

        // True Top-to-Bottom Full-Screen Edge-to-Edge Flip / Minimal Focus Clock Overlay
        if (showFullScreenClock && focusState.isRunning) {
            FocusFullScreenOverlay(
                focusState = focusState,
                clockStyle = settings.focusZenClockStyle,
                isRu = strings.isRussian,
                onSelectClockStyle = { style ->
                    scope.launch { repository.prefs.setFocusZenClockStyle(style) }
                },
                onDismiss = { showFullScreenClock = false }
            )
        }
    }
}

@Composable
private fun NoesisBottomBar(
    tabs: List<BottomNavTab>,
    currentRoute: String?,
    navBottomPadding: androidx.compose.ui.unit.Dp,
    onSelect: (String) -> Unit
) {
    val colors = NoesisThemeTokens.colors
    val scrollable = tabs.size >= 6
    val scrollState = rememberScrollState()

    val isFloatingCapsule = colors.cardStyle == CardVisualStyle.LIQUID_GLASS
    val dockShape = if (isFloatingCapsule) RoundedCornerShape(999.dp) else RoundedCornerShape(24.dp)
    val dockBrush = when (colors.cardStyle) {
        CardVisualStyle.LIQUID_GLASS -> Brush.verticalGradient(listOf(Color(0xEB2A3144), Color(0xF5151925)))
        CardVisualStyle.BRUSHED_METAL -> Brush.verticalGradient(listOf(Color(0xF5191921), Color(0xFA0B0B0F)))
        CardVisualStyle.SOFT_ELEVATED -> Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFFAF6F0)))
        CardVisualStyle.FLAT -> if (colors.isDark) {
            Brush.verticalGradient(listOf(Color(0xF519202F), Color(0xFA101520)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF7F9FD)))
        }
    }
    val edgeFadeColor = when (colors.cardStyle) {
        CardVisualStyle.LIQUID_GLASS -> Color(0xEE1A1F2E)
        CardVisualStyle.BRUSHED_METAL -> Color(0xF5101015)
        CardVisualStyle.SOFT_ELEVATED -> Color(0xFFFCF9F4)
        CardVisualStyle.FLAT -> if (colors.isDark) Color(0xF5131823) else Color(0xFFFFFFFF)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = navBottomPadding)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(dockShape)
                .background(dockBrush)
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to if (colors.isDark) colors.glassHighlightTop.copy(alpha = 0.45f) else colors.borderStrong,
                            0.5f to colors.borderSubtle,
                            1.0f to colors.borderSubtle
                        )
                    ),
                    shape = dockShape
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (scrollable) Modifier.horizontalScroll(scrollState) else Modifier)
                    .padding(horizontal = 7.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val selected = currentRoute == tab.route
                    val itemMod = if (scrollable) {
                        Modifier.widthIn(min = 64.dp).padding(horizontal = 2.dp)
                    } else {
                        Modifier.weight(1f).padding(horizontal = 2.dp)
                    }
                    val pillBg by animateColorAsState(
                        targetValue = when {
                            !selected -> Color.Transparent
                            isFloatingCapsule -> tab.accent.copy(alpha = 0.22f)
                            colors.isDark -> tab.accent.copy(alpha = 0.16f)
                            else -> tab.accent.copy(alpha = 0.13f)
                        },
                        animationSpec = tween(180),
                        label = "dock_pill_bg"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (selected) tab.accent else colors.textTertiary,
                        animationSpec = tween(180),
                        label = "dock_icon_tint"
                    )
                    val labelColor by animateColorAsState(
                        targetValue = if (selected) colors.textPrimary else colors.textTertiary,
                        animationSpec = tween(180),
                        label = "dock_lbl_tint"
                    )

                    Column(
                        modifier = itemMod
                            .defaultMinSize(minHeight = 56.dp)
                            .clip(if (isFloatingCapsule) RoundedCornerShape(999.dp) else RoundedCornerShape(18.dp))
                            .background(pillBg)
                            .then(
                                if (selected) Modifier.border(
                                    width = 1.dp,
                                    color = tab.accent.copy(alpha = if (colors.isDark) 0.35f else 0.28f),
                                    shape = if (isFloatingCapsule) RoundedCornerShape(999.dp) else RoundedCornerShape(18.dp)
                                ) else Modifier
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab
                            ) { onSelect(tab.route) }
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = iconTint,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = labelColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            BottomBarOverflowFades(
                scrollable = scrollable,
                scrollState = scrollState,
                edgeColor = edgeFadeColor,
                arrowColor = colors.textSecondary.copy(alpha = 0.72f),
                height = 68.dp
            )
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.BottomBarOverflowFades(
    scrollable: Boolean,
    scrollState: ScrollState,
    edgeColor: Color,
    arrowColor: Color,
    height: androidx.compose.ui.unit.Dp
) {
    if (!scrollable) return
    if (scrollState.canScrollBackward) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(24.dp)
                .height(height)
                .background(Brush.horizontalGradient(listOf(edgeColor, edgeColor.copy(alpha = 0.65f), Color.Transparent))),
            contentAlignment = Alignment.CenterStart
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = null,
                tint = arrowColor,
                modifier = Modifier.padding(start = 1.dp).size(14.dp)
            )
        }
    }
    if (scrollState.canScrollForward) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(24.dp)
                .height(height)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, edgeColor.copy(alpha = 0.65f), edgeColor))),
            contentAlignment = Alignment.CenterEnd
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = arrowColor,
                modifier = Modifier.padding(end = 1.dp).size(14.dp)
            )
        }
    }
}
