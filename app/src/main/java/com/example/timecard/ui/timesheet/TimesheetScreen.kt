package com.example.timecard.ui.timesheet

import com.example.timecard.ui.common.rememberUploadedImage
import com.example.timecard.ui.snowball.ThemedSnowballIcon
import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.setValue
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.activity.compose.LocalActivity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.timecard.data.repository.FileRepository
import com.example.timecard.domain.StatsPeriod
import com.example.timecard.ui.alerts.AlertModal
import com.example.timecard.ui.alerts.AlertsViewModel
import com.example.timecard.ui.alerts.PastAlertsModal
import com.example.timecard.ui.charts.ChartsSection
import com.example.timecard.ui.components.ThemeToggle
import com.example.timecard.ui.stats.StatsModal
import com.example.timecard.ui.stats.StatsViewModel
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import android.widget.Toast
import com.example.timecard.ui.shop.ShopViewModel
import com.example.timecard.ui.shop.ShopThrowSnowball
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

import androidx.compose.ui.layout.ContentScale
import com.example.timecard.ui.theme.AntonioFontFamily
import com.example.timecard.ui.theme.ErrorRed
import com.example.timecard.ui.theme.LcarsBlueBell
import com.example.timecard.ui.theme.LcarsFrame
import com.example.timecard.ui.theme.LcarsOrange
import com.example.timecard.ui.theme.LcarsPurple
import com.example.timecard.ui.theme.LcarsRed
import com.example.timecard.ui.theme.LcarsTan
import com.example.timecard.ui.theme.LcarsYellow
import com.example.timecard.ui.theme.LocalTimecardColors
import com.example.timecard.ui.theme.SaveGreen
import com.example.timecard.ui.theme.SyncingBlue
import com.example.timecard.ui.theme.LcarsAnakiwa
import com.example.timecard.ui.theme.LcarsMelrose
import com.example.timecard.ui.theme.LcarsButton
import com.example.timecard.ui.theme.LcarsButtonShape
import com.example.timecard.ui.theme.ThemeState
import com.example.timecard.ui.theme.RetroFrame
import com.example.timecard.ui.theme.RetroButton
import com.example.timecard.ui.theme.retroRainbowBackground
import com.example.timecard.ui.theme.RetroSurface
import com.example.timecard.ui.theme.RetroTextHeading
import com.example.timecard.ui.theme.RetroTextPrimary
import com.example.timecard.ui.theme.RetroTextSecondary
import com.example.timecard.ui.theme.RetroAccent
import com.example.timecard.ui.theme.RetroAccentTeal
import com.example.timecard.ui.theme.VT323FontFamily
import com.example.timecard.ui.theme.doubleBeveledBorder
import com.example.timecard.kkcnav.KKC_LCARS_NAV_HEIGHT
import androidx.compose.foundation.layout.ColumnScope
import com.example.timecard.ui.timesheet.lcars.LcarsClassic
import com.example.timecard.ui.timesheet.lcars.LcarsClassicFrame
import com.example.timecard.ui.timesheet.lcars.LcarsPanel
import com.example.timecard.ui.timesheet.lcars.LcarsPill
import com.example.timecard.ui.timesheet.lcars.LcarsSaveStatus
import com.example.timecard.ui.timesheet.lcars.LcarsTimesheetBody
import com.example.timecard.ui.timesheet.lcars.lcarsWeekNumber
import com.example.timecard.ui.timesheet.standard.AvatarTile
import com.example.timecard.ui.timesheet.standard.GridActions
import com.example.timecard.ui.timesheet.standard.StandardHeader
import com.example.timecard.ui.timesheet.standard.StandardLockedNotice
import com.example.timecard.ui.timesheet.standard.StandardTimesheetBody
import com.example.timecard.ui.timesheet.standard.currentStandardLook
import com.example.timecard.ui.timesheet.standard.rememberActiveJobs
import com.example.timecard.ui.timesheet.standard.weekOfLabel
import com.example.timecard.kkcnav.KkcLcarsNavButtons

@Composable
fun TimesheetScreen(
    employeeId: String,
    employeeDisplayName: String,
    repository: FileRepository?,
    themeState: ThemeState,
    timesheetViewModel: TimesheetViewModel,
    alertsViewModel: AlertsViewModel,
    statsViewModel: StatsViewModel,
    profileViewModel: com.example.timecard.ui.profile.ProfileViewModel? = null,
    leaderboardViewModel: com.example.timecard.ui.profile.LeaderboardViewModel? = null,
    challengesViewModel: com.example.timecard.ui.challenges.ChallengesViewModel? = null,
    shopViewModel: com.example.timecard.ui.shop.ShopViewModel? = null,
    employees: List<com.example.timecard.data.model.Employee> = emptyList(),
    onLogout: () -> Unit,
    onNameMeasured: ((com.example.timecard.ui.login.HeaderMetrics) -> Unit)? = null,
    launchedByKkc: Boolean = false,
    // Only set when the LCARS theme is equipped and KKC launched us: the KKC destinations then live
    // in the LCARS frame's bottom band instead of the floating glass bar (kkcnav/KkcLcarsNav.kt).
    kkcNavBar: com.example.timecard.kkcnav.KkcNavBarPayload? = null,
    kkcRetroNavBar: com.example.timecard.kkcnav.KkcNavBarPayload? = null,
    // Terminal theme: the KKC destinations as a status line / side pane in TerminalFrame (kkcnav/KkcTerminalNav.kt).
    kkcTerminalNavBar: com.example.timecard.kkcnav.KkcNavBarPayload? = null,
    // Landscape launch from KKC (KKC's right rail): the standard layout leaves room on its right for
    // the glass rail (kkcnav/KkcNavRail.kt; background still runs full width under the glass), LCARS
    // puts the destination blocks in a right spine, Retro docks its taskbar on the right edge.
    kkcLandscapeNav: Boolean = false,
    // Colors for the standard layout (ui/timesheet/standard/StandardLook.kt); null → current HT theme.
    standardLook: com.example.timecard.ui.timesheet.standard.StandardLook? = null,
    onKkcNavigate: (String) -> Unit = {},
    kkcLcarsAnim: com.example.timecard.kkcnav.KkcLcarsBlockAnim = com.example.timecard.kkcnav.KkcLcarsBlockAnim.None,
    // KKC sent "animations off": the Christmas snow and other movers stay still.
    kkcAnimDisabled: Boolean = false
) {
    val uiState by timesheetViewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalTimecardColors.current
    val navController = rememberNavController()
    val configuration = LocalConfiguration.current
    val activity = LocalActivity.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val screenWidth = configuration.screenWidthDp

    var showCharts by remember { mutableStateOf(false) }
    var activeLcarsTab by remember { mutableStateOf("timesheet") }
    var activeRetroTab by remember { mutableStateOf("timesheet") }
    var activeTermTab by remember { mutableStateOf(com.example.timecard.ui.timesheet.terminal.TermTab.Hours) }
    var termBoardSort by remember { mutableStateOf(com.example.timecard.ui.timesheet.terminal.TermBoardSort.Week) }
    var termBoardFeed by remember { mutableStateOf(false) }
    var showTermHelp by remember { mutableStateOf(false) }
    var showTermAlerts by remember { mutableStateOf(false) }
    var termAddRowRequest by remember { mutableIntStateOf(0) }
    var termStatsRange by remember { mutableStateOf(false) }
    var termStatsGrep by remember { mutableIntStateOf(0) }
    val termLog = remember(employeeId) { com.example.timecard.ui.timesheet.terminal.TerminalLog() }
    var showSnowballShortcut by remember(employeeId) { mutableStateOf(false) }
    var awaitingSnowballResult by remember(employeeId) { mutableStateOf(false) }
    val shortcutScope = rememberCoroutineScope()
    val shortcutContext = LocalContext.current
    val onSnowballShortcut: (() -> Unit)? = if (shopViewModel?.snowballShortcut != null) {
        {
            shortcutScope.launch {
                runCatching { shopViewModel.refreshSnowballShortcut() }
                    .onSuccess {
                        if (shopViewModel.snowballShortcut != null) {
                            shopViewModel.dismissLimitedClaimResult()
                            showSnowballShortcut = true
                        } else {
                            Toast.makeText(shortcutContext, "Snowballs are no longer in the shop.", Toast.LENGTH_SHORT).show()
                        }
                    }
                    .onFailure { Toast.makeText(shortcutContext, "Couldn't check the shop. Try again.", Toast.LENGTH_SHORT).show() }
            }
        }
    } else null

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(employeeId, shopViewModel, lifecycle) {
        if (shopViewModel == null) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                runCatching { shopViewModel.refreshSnowballShortcut(force = false) }
                delay(5_000)
            }
        }
    }
    val snowballResult = shopViewModel?.limitedClaimResult
    LaunchedEffect(snowballResult, awaitingSnowballResult) {
        if (awaitingSnowballResult && snowballResult != null) {
            Toast.makeText(shortcutContext, snowballResult, Toast.LENGTH_LONG).show()
            shopViewModel?.dismissLimitedClaimResult()
            awaitingSnowballResult = false
        }
    }

    LaunchedEffect(employeeId) {
        timesheetViewModel.initialize(employeeId, repository)
        alertsViewModel.initialize(employeeId, employeeDisplayName, repository)
        statsViewModel.initialize(employeeId, repository, timesheetViewModel)
    }

    // Dialogs (Settings, Shop, Stats…) are separate windows; give them the same standard-layout colors.
    androidx.compose.runtime.CompositionLocalProvider(com.example.timecard.ui.timesheet.standard.LocalStandardLook provides (standardLook ?: currentStandardLook())) {
    if (showSnowballShortcut && shopViewModel != null) {
        ShopThrowSnowball(shopViewModel, onThrowStarted = { awaitingSnowballResult = true }) {
            showSnowballShortcut = false
        }
    }
    NavHost(navController = navController, startDestination = "main", modifier = Modifier.fillMaxSize()) {
        composable("main") {
            val isCompact = remember(screenWidth) { screenWidth < 900 }

            if (colors.isLcars) {
                // ── LCARS full-frame layout ───────────────────────────────────
                // Classic TNG frame (ui/timesheet/lcars/, 2026-11-19 mockup). Tabs still open inline below.
                val lcarsAnimate = kkcNavBar?.animDisabled != true
                val lcarsActiveJobs = rememberActiveJobs(repository)
                val nameForMeasure = profileViewModel?.profile?.displayName ?: employeeDisplayName
                val rightSpineContent: (@Composable ColumnScope.() -> Unit)? = if (kkcNavBar != null && kkcLandscapeNav) {
                    { KkcLcarsNavButtons(payload = kkcNavBar, onNavigate = onKkcNavigate, anim = kkcLcarsAnim, vertical = true) }
                } else null
                val canSwitchWeek = uiState.isDataLoaded && uiState.saveStatus == SaveStatus.SAVED && !uiState.isAnimatingWeekSwitch
                LcarsClassicFrame(
                    modifier = Modifier.statusBarsPadding(),
                    title = "HOURS • WEEK ${lcarsWeekNumber(uiState.activeWeekDate)}",
                    headerCode = "02-${employeeId.takeLast(4).uppercase()}",
                    animate = lcarsAnimate,
                    subtitle = {
                        // Reserves the slot the collapsed NameCard chip animates into (the card draws the name).
                        Box(
                            modifier = Modifier
                                .widthIn(min = if (isCompact) 100.dp else 120.dp)
                                .height(24.dp)
                                .onGloballyPositioned { coords ->
                                    val pos = coords.positionInRoot()
                                    val sz = coords.size
                                    onNameMeasured?.invoke(
                                        com.example.timecard.ui.login.HeaderMetrics(
                                            x = pos.x,
                                            centerY = pos.y + sz.height / 2f,
                                            widthPx = sz.width.toFloat(),
                                            heightPx = sz.height.toFloat()
                                        )
                                    )
                                }
                        ) {
                            Text(text = nameForMeasure, fontSize = 18.sp, maxLines = 1, softWrap = false, color = Color.Transparent)
                        }
                        LcarsSaveStatus(uiState.saveStatus, animate = lcarsAnimate, onSave = { timesheetViewModel.saveData() })
                    },
                    panels = listOfNotNull(
                        // Week switch lives in the side bar (owner: clearer than header pills). Lit = the week shown.
                        LcarsPanel("01-THIS WEEK", LcarsClassic.Red, height = 70.dp, selected = !uiState.isViewingPrevious) {
                            activeLcarsTab = "timesheet"
                            if (uiState.isViewingPrevious && canSwitchWeek) timesheetViewModel.togglePrevWeek()
                        },
                        LcarsPanel("02-LAST WEEK", LcarsClassic.Orange, selected = uiState.isViewingPrevious) {
                            activeLcarsTab = "timesheet"
                            if (!uiState.isViewingPrevious && canSwitchWeek) timesheetViewModel.togglePrevWeek()
                        },
                        LcarsPanel("03-STATS", LcarsClassic.Butter, selected = activeLcarsTab == "stats") {
                            if (activeLcarsTab == "stats") activeLcarsTab = "timesheet" else {
                                statsViewModel.loadStats(com.example.timecard.domain.StatsPeriod.ThisWeek)
                                activeLcarsTab = "stats"
                            }
                        },
                        leaderboardViewModel?.let { vm ->
                            LcarsPanel("04-BOARD", LcarsClassic.Violet, selected = activeLcarsTab == "leaderboard") {
                                if (activeLcarsTab == "leaderboard") activeLcarsTab = "timesheet" else {
                                    vm.load(employees.filter { !it.excluded }, uiState.activeWeekDate, repository)
                                    activeLcarsTab = "leaderboard"
                                }
                            }
                        },
                        challengesViewModel?.let {
                            LcarsPanel("05-TARGETS", LcarsClassic.Bluey, selected = activeLcarsTab == "challenges") {
                                activeLcarsTab = if (activeLcarsTab == "challenges") "timesheet" else "challenges"
                            }
                        },
                        shopViewModel?.let {
                            LcarsPanel("06-SHOP", LcarsClassic.Barley, selected = activeLcarsTab == "shop") {
                                activeLcarsTab = if (activeLcarsTab == "shop") "timesheet" else "shop"
                            }
                        },
                        profileViewModel?.let {
                            LcarsPanel("07-PROFILE", LcarsClassic.Mauve, selected = activeLcarsTab == "settings" || activeLcarsTab == "alerts") {
                                activeLcarsTab = if (activeLcarsTab == "settings" || activeLcarsTab == "alerts") "timesheet" else "settings"
                            }
                        },
                        if (launchedByKkc) LcarsPanel("08-KKC", LcarsClassic.Lilac) { activity?.finish() } else null,
                        LcarsPanel("09-LOGOUT", LcarsClassic.Sienna) { timesheetViewModel.logout(); onLogout() }
                    ),
                    bottomBand = if (kkcNavBar != null && !kkcLandscapeNav) {
                        { KkcLcarsNavButtons(payload = kkcNavBar, onNavigate = onKkcNavigate, anim = kkcLcarsAnim) }
                    } else null,
                    bottomLabel = "TIMECARD SYSTEM // ${employeeDisplayName.uppercase()}",
                    rightSpine = rightSpineContent,
                    entranceDelayMs = if (launchedByKkc) com.example.timecard.ui.timesheet.lcars.LCARS_LAUNCH_FADE_MS else 0
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Shop banner
                        val newShopItemsLcars = shopViewModel?.newSpecialItems ?: emptyList()
                        AnimatedVisibility(
                            visible = newShopItemsLcars.isNotEmpty(),
                            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(LcarsOrange)
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                    .clickable { activeLcarsTab = "shop" },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                val bannerText = if (newShopItemsLcars.size == 1) {
                                    "NEW IN SHOP: ${newShopItemsLcars.first().title.uppercase()}"
                                } else {
                                    "${newShopItemsLcars.size} NEW ITEMS IN THE SHOP"
                                }
                                Text(text = bannerText, color = Color.Black, fontFamily = AntonioFontFamily, fontWeight = FontWeight.Bold, fontSize = if (isCompact) 11.sp else 13.sp, letterSpacing = 1.sp, modifier = Modifier.weight(1f))
                                Text(text = "VISIT SHOP >>", color = Color.Black, fontFamily = AntonioFontFamily, fontWeight = FontWeight.Bold, fontSize = if (isCompact) 11.sp else 13.sp, letterSpacing = 1.sp, modifier = Modifier.padding(start = 8.dp))
                            }
                        }

                        // Content (Animated swap of tabs)
                        Box(modifier = Modifier.fillMaxSize().weight(1f)) {
                            AnimatedContent(
                                targetState = activeLcarsTab,
                                transitionSpec = {
                                    if (targetState == "timesheet") {
                                        (slideInHorizontally { -it } + fadeIn()) togetherWith (slideOutHorizontally { it } + fadeOut())
                                    } else {
                                        (slideInHorizontally { it } + fadeIn()) togetherWith (slideOutHorizontally { -it } + fadeOut())
                                    }
                                },
                                label = "lcarsContentTransition",
                                modifier = Modifier.fillMaxSize()
                            ) { tab ->
                                when (tab) {
                                    "stats" -> {
                                        StatsModal(
                                            viewModel = statsViewModel,
                                            onDismiss = { activeLcarsTab = "timesheet" }
                                        )
                                    }
                                    "leaderboard" -> {
                                        if (leaderboardViewModel != null) {
                                            val feedEmployees = remember(employees) {
                                                employees.filter { !it.excluded }
                                            }
                                            com.example.timecard.ui.profile.LeaderboardModal(
                                                viewModel = leaderboardViewModel,
                                                myId = employeeId,
                                                myDisplayName = employeeDisplayName,
                                                badgeImages = profileViewModel?.badgeImages ?: emptyMap(),
                                                feedEmployeeNames = feedEmployees,
                                                onFeedTabSelected = { leaderboardViewModel.loadFeed(feedEmployees, repository) },
                                                onDismiss = { activeLcarsTab = "timesheet" }
                                            )
                                        }
                                    }
                                    "challenges" -> {
                                        if (challengesViewModel != null && profileViewModel != null) {
                                            com.example.timecard.ui.challenges.ChallengesModal(
                                                viewModel = challengesViewModel,
                                                onLoad = {
                                                    challengesViewModel.load(
                                                        employeeName = employeeId,
                                                        weekDate = uiState.activeWeekDate,
                                                        profile = profileViewModel.profile,
                                                        repository = repository
                                                    )
                                                },
                                                onDismiss = { activeLcarsTab = "timesheet" }
                                            )
                                        }
                                    }
                                    "shop" -> {
                                        if (shopViewModel != null && profileViewModel != null) {
                                            com.example.timecard.ui.shop.ShopModal(
                                                onDismiss = { activeLcarsTab = "timesheet" },
                                                shopViewModel = shopViewModel,
                                                profileViewModel = profileViewModel
                                            )
                                        }
                                    }
                                    "settings" -> {
                                        if (profileViewModel != null) {
                                            com.example.timecard.ui.profile.SettingsModal(
                                                profileViewModel = profileViewModel,
                                                actualName = employeeDisplayName,
                                                onDismiss = { activeLcarsTab = "timesheet" },
                                                onNavigateToAlerts = { activeLcarsTab = "alerts" },
                                                onOpenShop = { activeLcarsTab = "shop" }
                                            )
                                        }
                                    }
                                    "alerts" -> {
                                        PastAlertsModal(
                                            viewModel = alertsViewModel,
                                            onDismiss = { activeLcarsTab = "settings" }
                                        )
                                    }
                                    else -> {
                                        LcarsTimesheetBody(
                                            uiState = uiState,
                                            activeJobs = lcarsActiveJobs,
                                            canUndo = timesheetViewModel.canUndo(),
                                            canRedo = timesheetViewModel.canRedo(),
                                            actions = GridActions(
                                                onJobChange = timesheetViewModel::setJob,
                                                onHoursChange = timesheetViewModel::setHours,
                                                onSnapHours = timesheetViewModel::snapHours,
                                                onFillShop = timesheetViewModel::fillShopHours,
                                                onToggleNoLunch = timesheetViewModel::toggleNoLunch,
                                                onAddRow = {
                                                    val index = timesheetViewModel.uiState.value.numRows
                                                    timesheetViewModel.addRow()
                                                    index
                                                },
                                                onUndo = timesheetViewModel::undo,
                                                onRedo = timesheetViewModel::redo
                                            ),
                                            animate = lcarsAnimate,
                                            onSnowball = onSnowballShortcut
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (colors.isTerminal) {
                // ── Terminal full-frame layout ────────────────────────────────
                // tmux-style windows, F-key bar and CRT glass (ui/timesheet/terminal/, 2026-12-15 mockups).
                // Every window is drawn inline: hours, stats, board, goals, shop and profile (with mail).
                val termPal = com.example.timecard.ui.timesheet.terminal.currentTermPalette()
                val termActiveJobs = rememberActiveJobs(repository)
                val termUserName = com.example.timecard.ui.timesheet.terminal.termUser(profileViewModel?.profile?.displayName ?: employeeDisplayName)
                val nameForMeasure = profileViewModel?.profile?.displayName ?: employeeDisplayName
                val canSwitchWeek = uiState.isDataLoaded && uiState.saveStatus == SaveStatus.SAVED && !uiState.isAnimatingWeekSwitch
                val termTabs = com.example.timecard.ui.timesheet.terminal.termTabs(
                    board = leaderboardViewModel != null,
                    goals = challengesViewModel != null && profileViewModel != null,
                    shop = shopViewModel != null && profileViewModel != null,
                    profile = profileViewModel != null
                )
                val termTab = activeTermTab
                val openTermTab: (com.example.timecard.ui.timesheet.terminal.TermTab) -> Unit = { tab ->
                    when (tab) {
                        com.example.timecard.ui.timesheet.terminal.TermTab.Stats -> statsViewModel.loadStats(com.example.timecard.domain.StatsPeriod.ThisWeek)
                        com.example.timecard.ui.timesheet.terminal.TermTab.Board -> leaderboardViewModel?.load(employees.filter { !it.excluded }, uiState.activeWeekDate, repository)
                        else -> {}
                    }
                    if (tab == com.example.timecard.ui.timesheet.terminal.TermTab.Profile) showTermAlerts = false
                    activeTermTab = if (tab == activeTermTab) com.example.timecard.ui.timesheet.terminal.TermTab.Hours else tab
                }
                val backToHours = { activeTermTab = com.example.timecard.ui.timesheet.terminal.TermTab.Hours }
                val saveLabel = when (uiState.saveStatus) {
                    SaveStatus.SAVED -> "Save"
                    SaveStatus.SYNCING -> "Sync"
                    SaveStatus.ERROR -> "Err!"
                }
                val termKeys = when (termTab) {
                    com.example.timecard.ui.timesheet.terminal.TermTab.Board -> com.example.timecard.ui.timesheet.terminal.termWindowKeys(
                        snowball = onSnowballShortcut != null,
                        extra = com.example.timecard.ui.timesheet.terminal.TermBoardSort.entries.mapIndexed { i, s ->
                            com.example.timecard.ui.timesheet.terminal.TermKey(i + 1, s.label.replaceFirstChar { it.uppercase() }.take(5), "sort_" + s.name)
                        } + com.example.timecard.ui.timesheet.terminal.TermKey(5, if (termBoardFeed) "Table" else "Feed", "feed")
                    )
                    com.example.timecard.ui.timesheet.terminal.TermTab.Shop -> com.example.timecard.ui.timesheet.terminal.termWindowKeys(snowball = onSnowballShortcut != null)
                    com.example.timecard.ui.timesheet.terminal.TermTab.Stats -> com.example.timecard.ui.timesheet.terminal.termStatsKeys(snowball = onSnowballShortcut != null)
                    com.example.timecard.ui.timesheet.terminal.TermTab.Goals -> com.example.timecard.ui.timesheet.terminal.termGoalsKeys(snowball = onSnowballShortcut != null)
                    com.example.timecard.ui.timesheet.terminal.TermTab.Profile -> com.example.timecard.ui.timesheet.terminal.termProfileKeys(snowball = onSnowballShortcut != null, mail = showTermAlerts)
                    else -> com.example.timecard.ui.timesheet.terminal.termHoursKeys(snowball = onSnowballShortcut != null).map {
                        if (it.action == com.example.timecard.ui.timesheet.terminal.TermActions.SAVE) it.copy(label = saveLabel) else it
                    }
                }
                val termDays = com.example.timecard.ui.timesheet.terminal.terminalDays(uiState)
                val termKkcBack: (() -> Unit)? = if (launchedByKkc) { { activity?.finish() } } else null
                val onTermKey: (com.example.timecard.ui.timesheet.terminal.TermKey) -> Unit = { key ->
                    val A = com.example.timecard.ui.timesheet.terminal.TermActions
                    when (key.action) {
                        A.THIS_WEEK -> {
                            backToHours()
                            if (uiState.isViewingPrevious && canSwitchWeek) timesheetViewModel.togglePrevWeek()
                        }
                        A.LAST_WEEK -> {
                            backToHours()
                            if (!uiState.isViewingPrevious && canSwitchWeek) timesheetViewModel.togglePrevWeek()
                        }
                        A.SAVE -> { termLog.add(com.example.timecard.ui.timesheet.terminal.TermTag.INFO, "saving ..."); timesheetViewModel.saveData() }
                        A.UNDO -> if (timesheetViewModel.canUndo()) timesheetViewModel.undo() else termLog.add(com.example.timecard.ui.timesheet.terminal.TermTag.INFO, "nothing to undo")
                        A.REDO -> if (timesheetViewModel.canRedo()) timesheetViewModel.redo() else termLog.add(com.example.timecard.ui.timesheet.terminal.TermTag.INFO, "nothing to redo")
                        A.ADD_ROW -> { backToHours(); termAddRowRequest++ }
                        A.FILL -> {
                            val day = com.example.timecard.ui.timesheet.terminal.termFillDay(termDays)
                            if (day != null) {
                                val d = termDays[day]
                                timesheetViewModel.fillShopHours(day)
                                termLog.add(com.example.timecard.ui.timesheet.terminal.TermTag.OK, "${d.label}: +${com.example.timecard.ui.timesheet.standard.formatHours(d.shortBy)} h shop")
                            } else termLog.add(com.example.timecard.ui.timesheet.terminal.TermTag.INFO, "no short days to fill")
                        }
                        A.SNOWBALL -> onSnowballShortcut?.invoke()
                        A.HELP -> showTermHelp = true
                        A.EXIT -> if (launchedByKkc) activity?.finish() else { timesheetViewModel.logout(); onLogout() }
                        A.BACK -> backToHours()
                        "feed" -> termBoardFeed = !termBoardFeed
                        "range" -> termStatsRange = true
                        "grep" -> termStatsGrep++
                        "goals_reload" -> if (challengesViewModel != null && profileViewModel != null) {
                            challengesViewModel.load(employeeName = employeeId, weekDate = uiState.activeWeekDate, profile = profileViewModel.profile, repository = repository)
                        }
                        "profile_mail" -> showTermAlerts = true
                        "profile_main" -> showTermAlerts = false
                        "profile_shop" -> { showTermAlerts = false; activeTermTab = com.example.timecard.ui.timesheet.terminal.TermTab.Shop }
                        else -> if (key.action.startsWith("period_")) {
                            com.example.timecard.ui.timesheet.terminal.TERM_STATS_PERIODS.getOrNull(key.action.removePrefix("period_").toIntOrNull() ?: -1)?.let { statsViewModel.loadStats(it) }
                        } else if (key.action.startsWith("sort_")) {
                            termBoardFeed = false
                            termBoardSort = com.example.timecard.ui.timesheet.terminal.TermBoardSort.valueOf(key.action.removePrefix("sort_"))
                        }
                    }
                }
                com.example.timecard.ui.timesheet.terminal.TerminalFrame(
                    pal = termPal,
                    tabs = termTabs,
                    activeTab = termTab,
                    onTab = openTermTab,
                    keys = termKeys,
                    onKey = onTermKey,
                    animate = !kkcAnimDisabled,
                    kkcAnimDisabled = kkcAnimDisabled,
                    modifier = Modifier.statusBarsPadding(),
                    onKkcBack = termKkcBack,
                    nameSlot = {
                        // Reserves the slot the collapsed NameCard chip animates into (same contract as LCARS / Retro).
                        Box(
                            modifier = Modifier
                                .widthIn(min = if (isCompact) 100.dp else 120.dp)
                                .height(24.dp)
                                .onGloballyPositioned { coords ->
                                    val pos = coords.positionInRoot()
                                    val sz = coords.size
                                    onNameMeasured?.invoke(
                                        com.example.timecard.ui.login.HeaderMetrics(
                                            x = pos.x,
                                            centerY = pos.y + sz.height / 2f,
                                            widthPx = sz.width.toFloat(),
                                            heightPx = sz.height.toFloat()
                                        )
                                    )
                                }
                        ) {
                            Text(text = nameForMeasure, fontFamily = VT323FontFamily, fontSize = 18.sp, maxLines = 1, softWrap = false, color = Color.Transparent)
                        }
                    },
                    kkcBar = kkcTerminalNavBar?.takeIf { !kkcLandscapeNav }?.let { payload ->
                        { com.example.timecard.kkcnav.KkcTerminalNavBar(payload = payload, onNavigate = onKkcNavigate) }
                    },
                    kkcPane = kkcTerminalNavBar?.takeIf { kkcLandscapeNav }?.let { payload ->
                        { com.example.timecard.kkcnav.KkcTerminalNavPane(payload = payload, onNavigate = onKkcNavigate) }
                    },
                    helpLines = com.example.timecard.ui.timesheet.terminal.termHelpLines(termTabs, launchedByKkc),
                    showHelp = showTermHelp,
                    onCloseHelp = { showTermHelp = false }
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // New in the shop: one inverse line, tap to open the shop window.
                        val newShopItemsTerm = shopViewModel?.newSpecialItems ?: emptyList()
                        if (newShopItemsTerm.isNotEmpty() && termTab != com.example.timecard.ui.timesheet.terminal.TermTab.Shop && profileViewModel != null) {
                            com.example.timecard.ui.timesheet.terminal.TermButton(
                                if (newShopItemsTerm.size == 1) "new in shop: ${newShopItemsTerm.first().title.lowercase()}" else "${newShopItemsTerm.size} new in shop",
                                { activeTermTab = com.example.timecard.ui.timesheet.terminal.TermTab.Shop },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                inverse = true,
                                color = termPal.warn
                            )
                        }
                        Box(modifier = Modifier.fillMaxSize().weight(1f)) {
                            when (termTab) {
                                com.example.timecard.ui.timesheet.terminal.TermTab.Board -> if (leaderboardViewModel != null) {
                                    val feedEmployees = remember(employees) { employees.filter { !it.excluded } }
                                    com.example.timecard.ui.profile.TerminalBoard(
                                        viewModel = leaderboardViewModel,
                                        myId = employeeId,
                                        badgeImages = profileViewModel?.badgeImages ?: emptyMap(),
                                        sort = termBoardSort,
                                        onSort = { termBoardSort = it; termBoardFeed = false },
                                        showFeed = termBoardFeed,
                                        onLoadFeed = { leaderboardViewModel.loadFeed(feedEmployees, repository) }
                                    )
                                }
                                com.example.timecard.ui.timesheet.terminal.TermTab.Shop -> if (shopViewModel != null && profileViewModel != null) {
                                    com.example.timecard.ui.shop.ShopModal(
                                        onDismiss = backToHours,
                                        shopViewModel = shopViewModel,
                                        profileViewModel = profileViewModel
                                    )
                                }
                                com.example.timecard.ui.timesheet.terminal.TermTab.Stats -> com.example.timecard.ui.stats.TerminalStats(
                                    viewModel = statsViewModel,
                                    rangeOpen = termStatsRange,
                                    onRangeOpen = { termStatsRange = true },
                                    onRangeClose = { termStatsRange = false },
                                    grepRequest = termStatsGrep
                                )
                                com.example.timecard.ui.timesheet.terminal.TermTab.Goals -> if (challengesViewModel != null && profileViewModel != null) {
                                    com.example.timecard.ui.challenges.TerminalGoals(
                                        viewModel = challengesViewModel,
                                        weekNumber = com.example.timecard.ui.timesheet.terminal.termWeekNumber(
                                            com.example.timecard.ui.timesheet.standard.weekStartOf(uiState.activeWeekDate)
                                        ),
                                        onLoad = {
                                            challengesViewModel.load(
                                                employeeName = employeeId,
                                                weekDate = uiState.activeWeekDate,
                                                profile = profileViewModel.profile,
                                                repository = repository
                                            )
                                        }
                                    )
                                }
                                com.example.timecard.ui.timesheet.terminal.TermTab.Profile -> if (profileViewModel != null) {
                                    if (showTermAlerts) {
                                        com.example.timecard.ui.alerts.TerminalMail(viewModel = alertsViewModel, user = termUserName)
                                    } else {
                                        com.example.timecard.ui.profile.TerminalProfile(
                                            profileViewModel = profileViewModel,
                                            actualName = employeeDisplayName,
                                            user = termUserName,
                                            themeState = themeState,
                                            onOpenMail = { showTermAlerts = true },
                                            onOpenShop = { activeTermTab = com.example.timecard.ui.timesheet.terminal.TermTab.Shop }
                                        )
                                    }
                                }
                                else -> {
                                    com.example.timecard.ui.timesheet.terminal.TerminalTimesheet(
                                        uiState = uiState,
                                        user = termUserName,
                                        activeJobs = termActiveJobs,
                                        canUndo = timesheetViewModel.canUndo(),
                                        canRedo = timesheetViewModel.canRedo(),
                                        actions = GridActions(
                                            onJobChange = timesheetViewModel::setJob,
                                            onHoursChange = timesheetViewModel::setHours,
                                            onSnapHours = timesheetViewModel::snapHours,
                                            onFillShop = timesheetViewModel::fillShopHours,
                                            onToggleNoLunch = timesheetViewModel::toggleNoLunch,
                                            onAddRow = {
                                                val index = timesheetViewModel.uiState.value.numRows
                                                timesheetViewModel.addRow()
                                                index
                                            },
                                            onUndo = timesheetViewModel::undo,
                                            onRedo = timesheetViewModel::redo
                                        ),
                                        log = termLog,
                                        onSnowball = onSnowballShortcut,
                                        addRowRequest = termAddRowRequest
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (colors.isRetro) {
                // ── Retro full-frame layout ───────────────────────────
                RetroFrame(
                    modifier = Modifier.statusBarsPadding(),
                    bottomBar = kkcRetroNavBar?.takeIf { !kkcLandscapeNav }?.let { payload ->
                        { com.example.timecard.kkcnav.KkcRetroNavBar(payload = payload, onNavigate = onKkcNavigate) }
                    },
                    sideBar = kkcRetroNavBar?.takeIf { kkcLandscapeNav }?.let { payload ->
                        { com.example.timecard.kkcnav.KkcRetroNavRail(payload = payload, onNavigate = onKkcNavigate) }
                    },
                    headerContent = {
                        // Reserves the slot the collapsed NameCard chip animates into (same contract as LCARS)
                        val nameForMeasure = profileViewModel?.profile?.displayName ?: employeeDisplayName
                        Box(
                            modifier = Modifier
                                .widthIn(min = if (isCompact) 100.dp else 120.dp)
                                .height(24.dp)
                                .onGloballyPositioned { coords ->
                                    val pos = coords.positionInRoot()
                                    val sz = coords.size
                                    onNameMeasured?.invoke(
                                        com.example.timecard.ui.login.HeaderMetrics(
                                            x = pos.x,
                                            centerY = pos.y + sz.height / 2f,
                                            widthPx = sz.width.toFloat(),
                                            heightPx = sz.height.toFloat()
                                        )
                                    )
                                }
                        ) {
                            Text(
                                text = nameForMeasure,
                                fontFamily = VT323FontFamily,
                                fontSize = 18.sp,
                                maxLines = 1,
                                softWrap = false,
                                color = Color.Transparent
                            )
                        }

                        Text(
                            text = "WEEK OF ${uiState.activeWeekDate}",
                            fontFamily = VT323FontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = RetroTextHeading,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )

                        // This Week / Last Week are the Excel sheet tabs now (ui/timesheet/retro/).

                        if (launchedByKkc) {
                            RetroButton(
                                onClick = { activity?.finish() },
                                label = "◀ KKC RETURN",
                                backgroundColor = RetroAccentTeal,
                                textColor = Color.Black,
                                modifier = Modifier.height(26.dp)
                            )
                        }
                    },
                    footerContent = {
                        Text(
                            text = "USER: ${employeeDisplayName.uppercase()}",
                            fontFamily = VT323FontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = RetroTextPrimary
                        )
                    },
                    sidebarContent = {
                        val btnModifier = Modifier
                            .fillMaxWidth()
                            .height(if (isCompact) 28.dp else 32.dp)

                        RetroButton(
                            onClick = { activeRetroTab = "timesheet" },
                            label = "TIMESHEET",
                            icon = "🕒",
                            isSelected = activeRetroTab == "timesheet",
                            modifier = btnModifier
                        )

                        RetroButton(
                            onClick = {
                                if (activeRetroTab == "stats") {
                                    activeRetroTab = "timesheet"
                                } else {
                                    statsViewModel.loadStats(com.example.timecard.domain.StatsPeriod.ThisWeek)
                                    activeRetroTab = "stats"
                                }
                            },
                            label = "STATISTICS",
                            icon = "📊",
                            isSelected = activeRetroTab == "stats",
                            modifier = btnModifier
                        )

                        if (leaderboardViewModel != null) {
                            RetroButton(
                                onClick = {
                                    if (activeRetroTab == "leaderboard") {
                                        activeRetroTab = "timesheet"
                                    } else {
                                        leaderboardViewModel.load(
                                            employees.filter { !it.excluded },
                                            uiState.activeWeekDate,
                                            repository
                                        )
                                        activeRetroTab = "leaderboard"
                                    }
                                },
                                label = "RANKINGS",
                                icon = "🏆",
                                isSelected = activeRetroTab == "leaderboard",
                                modifier = btnModifier
                            )
                        }

                        if (challengesViewModel != null) {
                            RetroButton(
                                onClick = {
                                    activeRetroTab = if (activeRetroTab == "challenges") "timesheet" else "challenges"
                                },
                                label = "TARGETS",
                                icon = "🎯",
                                isSelected = activeRetroTab == "challenges",
                                modifier = btnModifier
                            )
                        }

                        RetroButton(
                            onClick = {
                                activeRetroTab = "timesheet"
                                showCharts = !showCharts
                            },
                            label = "CHARTS",
                            icon = "📈",
                            isSelected = activeRetroTab == "timesheet" && showCharts,
                            modifier = btnModifier
                        )

                        if (shopViewModel != null) {
                            RetroButton(
                                onClick = {
                                    activeRetroTab = if (activeRetroTab == "shop") "timesheet" else "shop"
                                },
                                label = "SHOP",
                                icon = "🛍️",
                                isSelected = activeRetroTab == "shop",
                                modifier = btnModifier
                            )
                        }

                        if (onSnowballShortcut != null) {
                            RetroButton(
                                onClick = onSnowballShortcut,
                                label = "THROW SNOWBALL",
                                modifier = btnModifier,
                                leading = { ThemedSnowballIcon(Modifier.size(22.dp)) }
                            )
                        }

                        if (profileViewModel != null) {
                            RetroButton(
                                onClick = {
                                    activeRetroTab = if (activeRetroTab == "settings" || activeRetroTab == "alerts") "timesheet" else "settings"
                                },
                                label = "CONFIG",
                                icon = "⚙️",
                                isSelected = activeRetroTab == "settings" || activeRetroTab == "alerts",
                                modifier = btnModifier
                            )
                        }

                        val saveColor = when (uiState.saveStatus) {
                            SaveStatus.SAVED -> Color(0xFFC4EBC4)
                            SaveStatus.SYNCING -> Color(0xFFFBE4C3)
                            SaveStatus.ERROR -> Color(0xFFF5C6C6)
                        }
                        val saveLabel = when (uiState.saveStatus) {
                            SaveStatus.SAVED -> "SAVED OK"
                            SaveStatus.SYNCING -> "SAVING..."
                            SaveStatus.ERROR -> "SAVE ERROR"
                        }
                        RetroButton(
                            onClick = { timesheetViewModel.saveData() },
                            label = saveLabel,
                            icon = "💾",
                            backgroundColor = saveColor,
                            modifier = btnModifier,
                            enabled = uiState.saveStatus != SaveStatus.SYNCING
                        )

                        Spacer(modifier = Modifier.weight(1f))

                        RetroButton(
                            onClick = { timesheetViewModel.logout(); onLogout() },
                            label = "LOGOUT",
                            icon = "🚪",
                            backgroundColor = Color(0xFFCC6666),
                            textColor = Color.White,
                            modifier = btnModifier
                        )
                    }
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Shop Banner
                        val newShopItemsRetro = shopViewModel?.newSpecialItems ?: emptyList()
                        AnimatedVisibility(
                            visible = newShopItemsRetro.isNotEmpty(),
                            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .retroRainbowBackground(durationMs = 2200, saturation = 0.5f)
                                    .doubleBeveledBorder(isInset = false)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .clickable { activeRetroTab = "shop" },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                val bannerText = if (newShopItemsRetro.size == 1) {
                                    "★ NEW AT THE SHOP: ${newShopItemsRetro.first().title.uppercase()} ★"
                                } else {
                                    "★ ${newShopItemsRetro.size} NEW ITEMS AT THE SHOP ★"
                                }
                                Text(
                                    text = bannerText,
                                    color = RetroTextHeading,
                                    fontFamily = VT323FontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "ENTER SHOP ▶",
                                    color = RetroAccent,
                                    fontFamily = VT323FontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }
                        }

                        // Tab content
                        Box(modifier = Modifier.fillMaxSize().weight(1f)) {
                            AnimatedContent(
                                targetState = activeRetroTab,
                                label = "retroContentTransition",
                                modifier = Modifier.fillMaxSize()
                            ) { tab ->
                                when (tab) {
                                    "stats" -> {
                                        StatsModal(
                                            viewModel = statsViewModel,
                                            onDismiss = { activeRetroTab = "timesheet" }
                                        )
                                    }
                                    "leaderboard" -> {
                                        if (leaderboardViewModel != null) {
                                            val feedEmployees = remember(employees) {
                                                employees.filter { !it.excluded }
                                            }
                                            com.example.timecard.ui.profile.LeaderboardModal(
                                                viewModel = leaderboardViewModel,
                                                myId = employeeId,
                                                myDisplayName = employeeDisplayName,
                                                badgeImages = profileViewModel?.badgeImages ?: emptyMap(),
                                                feedEmployeeNames = feedEmployees,
                                                onFeedTabSelected = { leaderboardViewModel.loadFeed(feedEmployees, repository) },
                                                onDismiss = { activeRetroTab = "timesheet" }
                                            )
                                        }
                                    }
                                    "challenges" -> {
                                        if (challengesViewModel != null && profileViewModel != null) {
                                            com.example.timecard.ui.challenges.ChallengesModal(
                                                viewModel = challengesViewModel,
                                                onLoad = {
                                                    challengesViewModel.load(
                                                        employeeName = employeeId,
                                                        weekDate = uiState.activeWeekDate,
                                                        profile = profileViewModel.profile,
                                                        repository = repository
                                                    )
                                                },
                                                onDismiss = { activeRetroTab = "timesheet" }
                                            )
                                        }
                                    }
                                    "shop" -> {
                                        if (shopViewModel != null && profileViewModel != null) {
                                            com.example.timecard.ui.shop.ShopModal(
                                                onDismiss = { activeRetroTab = "timesheet" },
                                                shopViewModel = shopViewModel,
                                                profileViewModel = profileViewModel
                                            )
                                        }
                                    }
                                    "settings" -> {
                                        if (profileViewModel != null) {
                                            // KKCspace's Top 8 comes from this week's leaderboard.
                                            LaunchedEffect(Unit) {
                                                if (leaderboardViewModel != null && leaderboardViewModel.entries.isEmpty()) {
                                                    leaderboardViewModel.load(employees.filter { !it.excluded }, uiState.activeWeekDate, repository)
                                                }
                                            }
                                            com.example.timecard.ui.profile.SettingsModal(
                                                profileViewModel = profileViewModel,
                                                actualName = employeeDisplayName,
                                                onDismiss = { activeRetroTab = "timesheet" },
                                                onNavigateToAlerts = { activeRetroTab = "alerts" },
                                                onOpenShop = { activeRetroTab = "shop" },
                                                friends = leaderboardViewModel?.entries ?: emptyList(),
                                                myId = employeeId
                                            )
                                        }
                                    }
                                    "alerts" -> {
                                        PastAlertsModal(
                                            viewModel = alertsViewModel,
                                            onDismiss = { activeRetroTab = "settings" }
                                        )
                                    }
                                    else -> {
                                        if (uiState.isLockedByAnotherUser) {
                                            Box(
                                                modifier = Modifier.fillMaxSize(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text("🔒", fontSize = 64.sp)
                                                    Spacer(modifier = Modifier.height(16.dp))
                                                    Text("TIMECARD LOCKED (BUSY)", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary, fontFamily = VT323FontFamily, letterSpacing = 2.sp)
                                                    Spacer(modifier = Modifier.height(16.dp))
                                                    Text(
                                                        "This timecard is currently being modified by another tablet.\n\nPlease wait 5 minutes or contact your supervisor.",
                                                        fontSize = 17.sp, color = colors.textSecondary, fontFamily = VT323FontFamily, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(horizontal = 32.dp)
                                                    )
                                                }
                                            }
                                        } else {
                                            // Excel 95 window (Retro A mockup, 2026-11-19).
                                            val retroActiveJobs = rememberActiveJobs(repository)
                                            val retroCanSwitchWeek = uiState.isDataLoaded && uiState.saveStatus == SaveStatus.SAVED && !uiState.isAnimatingWeekSwitch
                                            com.example.timecard.ui.timesheet.retro.RetroExcelTimesheet(
                                                uiState = uiState,
                                                activeJobs = retroActiveJobs,
                                                canUndo = timesheetViewModel.canUndo(),
                                                canRedo = timesheetViewModel.canRedo(),
                                                actions = GridActions(
                                                    onJobChange = timesheetViewModel::setJob,
                                                    onHoursChange = timesheetViewModel::setHours,
                                                    onSnapHours = timesheetViewModel::snapHours,
                                                    onFillShop = timesheetViewModel::fillShopHours,
                                                    onToggleNoLunch = timesheetViewModel::toggleNoLunch,
                                                    onAddRow = {
                                                        val index = timesheetViewModel.uiState.value.numRows
                                                        timesheetViewModel.addRow()
                                                        index
                                                    },
                                                    onUndo = timesheetViewModel::undo,
                                                    onRedo = timesheetViewModel::redo
                                                ),
                                                sheet = when {
                                                    showCharts -> com.example.timecard.ui.timesheet.retro.XlSheet.Chart
                                                    uiState.isViewingPrevious -> com.example.timecard.ui.timesheet.retro.XlSheet.LastWeek
                                                    else -> com.example.timecard.ui.timesheet.retro.XlSheet.ThisWeek
                                                },
                                                canSwitchWeek = retroCanSwitchWeek,
                                                onSelectSheet = { picked ->
                                                    when (picked) {
                                                        com.example.timecard.ui.timesheet.retro.XlSheet.Chart -> showCharts = true
                                                        else -> {
                                                            showCharts = false
                                                            val wantPrevious = picked == com.example.timecard.ui.timesheet.retro.XlSheet.LastWeek
                                                            if (wantPrevious != uiState.isViewingPrevious && retroCanSwitchWeek) timesheetViewModel.togglePrevWeek()
                                                        }
                                                    }
                                                },
                                                onSave = { timesheetViewModel.saveData() },
                                                chartSheet = {
                                                    ChartsSection(currentData = timesheetViewModel.collectTimecardData(), previousData = uiState.previousWeekData, expanded = true, onToggle = {}, showToggle = false, modifier = Modifier.fillMaxSize())
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // ── Standard layout: KKC look (ui/timesheet/standard/) ─────────────────────
                val look = standardLook ?: currentStandardLook()
                val activeJobs = rememberActiveJobs(repository)
                val newShopItems = shopViewModel?.newSpecialItems ?: emptyList()
                val shopLabel = when {
                    newShopItems.isEmpty() -> null
                    newShopItems.size == 1 -> "New: ${newShopItems.first().title}"
                    else -> "${newShopItems.size} new in the Shop"
                }
                val openStats = { statsViewModel.loadStats(StatsPeriod.ThisWeek); navController.navigate("stats") }
                // Christmas themes (ui/theme/ChristmasTheme.kt): a scene behind the cards, a trim under the
                // header and snow. The snow sleeps 45 s after the last touch (see ChristmasChrome.kt).
                val christmas = look.christmas
                // Galaxy (ui/theme/GalaxyTheme.kt) shares the same clock and effects: drifting stars, light-speed jump.
                val galaxy = look.galaxy
                val surfaceSnow = com.example.timecard.ui.theme.LocalChristmasSnowClock.current
                val christmasMotion = surfaceSnow?.motion ?: remember { com.example.timecard.ui.timesheet.standard.ChristmasMotion() }
                val christmasClock = surfaceSnow?.seconds ?: com.example.timecard.ui.timesheet.standard.rememberChristmasClock(christmasMotion, kkcAnimDisabled, enabled = christmas != null || galaxy != null)
                // Extras (ChristmasExtras.kt): snow burst when a day's hours are met, shake to snow, ring the tree.
                val christmasFx = com.example.timecard.ui.timesheet.standard.rememberChristmasEffects(christmasMotion, kkcAnimDisabled)
                val christmasMovesOk = com.example.timecard.ui.theme.rememberRetroMotion() && !kkcAnimDisabled
                com.example.timecard.ui.timesheet.standard.ChristmasShakeToSnow(christmasFx, enabled = christmas != null && christmasMovesOk)
                androidx.compose.runtime.CompositionLocalProvider(
                    com.example.timecard.ui.timesheet.standard.LocalChristmasEffects provides (if (christmas != null || galaxy != null) christmasFx else null)
                ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (christmas != null || galaxy != null) Modifier.pointerInput(christmasMotion) {
                                awaitPointerEventScope {
                                    while (true) {
                                        awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                                        christmasMotion.touch()
                                    }
                                }
                            } else if (look.rain != null) Modifier // Oregon Rain: the backdrop below paints it
                            else Modifier.background(look.background)
                        )
                ) {
                    if (christmas != null) {
                        com.example.timecard.ui.timesheet.standard.ChristmasBackdrop(christmas, christmasClock)
                    }
                    // Oregon Rain (ui/theme/OregonRainTheme.kt): misty firs that the glass cards blur, and the
                    // far rain. The water on the cards is drawn over the window by TimecardApp (RainFrontWater).
                    if (look.rain != null) {
                        com.example.timecard.ui.timesheet.standard.OregonRainBackdrop()
                    }
                    // Galaxy: deep space, a nebula, drifting stars and a ringed planet behind the panels.
                    if (galaxy != null) {
                        com.example.timecard.ui.timesheet.standard.GalaxyBackdrop(christmasClock)
                    }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(end = if (kkcLandscapeNav) com.example.timecard.kkcnav.KkcLandscapeRailClearance else 0.dp)
                ) {
                    com.example.timecard.ui.timesheet.standard.StandardText(look) { Column(modifier = Modifier.fillMaxSize()) {
                        StandardHeader(
                            look = look,
                            nameForMeasure = profileViewModel?.profile?.displayName ?: employeeDisplayName,
                            weekLabel = weekOfLabel(uiState.activeWeekDate),
                            isViewingPrevious = uiState.isViewingPrevious,
                            canSwitchWeek = uiState.isDataLoaded && uiState.saveStatus == SaveStatus.SAVED && !uiState.isAnimatingWeekSwitch,
                            onToggleWeek = { timesheetViewModel.togglePrevWeek() },
                            saveStatus = uiState.saveStatus,
                            onSave = { timesheetViewModel.saveData() },
                            onStats = openStats,
                            onLeaderboard = leaderboardViewModel?.let { vm ->
                                { vm.load(employees.filter { !it.excluded }, uiState.activeWeekDate, repository); navController.navigate("leaderboard") }
                            },
                            onChallenges = challengesViewModel?.let { { navController.navigate("challenges") } },
                            onLogout = { timesheetViewModel.logout(); onLogout() },
                            themeState = themeState,
                            showKkcBack = launchedByKkc,
                            onKkcBack = { activity?.finish() },
                            avatar = {
                                if (profileViewModel != null) {
                                    val profile = profileViewModel.profile
                                    val avatarImage = profileViewModel.avatarImage
                                    AvatarTile(look, profile.streaks.currentDaily, onClick = { navController.navigate("settings") }) {
                                        val bitmap = rememberUploadedImage(avatarImage.takeIf { profile.avatar == "custom" }, 44)
                                        if (bitmap != null) {
                                            Image(bitmap = bitmap, contentDescription = "Profile", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        } else {
                                            com.example.timecard.ui.components.InitialsAvatar(name = profile.displayName ?: employeeDisplayName, size = 44.dp, fontSize = 18.sp, bgColor = look.soft)
                                        }
                                    }
                                }
                            },
                            onNameMeasured = onNameMeasured
                        )
                        if (christmas != null) {
                            com.example.timecard.ui.timesheet.standard.ChristmasHeaderTrim(look, christmas, christmasClock)
                        }
                        if (look.rain != null) {
                            com.example.timecard.ui.timesheet.standard.OregonRainHeaderTrim()
                        }
                        if (galaxy != null) {
                            com.example.timecard.ui.timesheet.standard.GalaxyHeaderTrim()
                        }
                        if (uiState.isLockedByAnotherUser) {
                            StandardLockedNotice(look, Modifier.weight(1f))
                        } else {
                            StandardTimesheetBody(
                                look = look,
                                uiState = uiState,
                                activeJobs = activeJobs,
                                canUndo = timesheetViewModel.canUndo(),
                                canRedo = timesheetViewModel.canRedo(),
                                actions = GridActions(
                                    onJobChange = timesheetViewModel::setJob,
                                    onHoursChange = timesheetViewModel::setHours,
                                    onSnapHours = timesheetViewModel::snapHours,
                                    onFillShop = timesheetViewModel::fillShopHours,
                                    onToggleNoLunch = timesheetViewModel::toggleNoLunch,
                                    onAddRow = {
                                        val index = timesheetViewModel.uiState.value.numRows
                                        timesheetViewModel.addRow()
                                        index
                                    },
                                    onUndo = timesheetViewModel::undo,
                                    onRedo = timesheetViewModel::redo
                                ),
                                shopLabel = shopLabel,
                                onShop = { navController.navigate("shop") },
                                onSnowball = onSnowballShortcut,
                                onStats = openStats,
                                // The KKC glass bar floats over the bottom in portrait; leave room to scroll past it.
                                bottomPadding = if (launchedByKkc && !kkcLandscapeNav) 112.dp else 24.dp,
                                modifier = Modifier.weight(1f),
                                coins = profileViewModel?.profile?.coins ?: 0,
                                firstName = (profileViewModel?.profile?.displayName ?: employeeDisplayName).trim().substringBefore(' ')
                            )
                        }
                    } }
                }
                    if (christmas != null) {
                        com.example.timecard.ui.timesheet.standard.ChristmasEffectsLayer(christmas, christmasFx)
                    }
                    if (galaxy != null) {
                        com.example.timecard.ui.timesheet.standard.GalaxyEffectsLayer(christmasFx)
                    }
                }
                } // CompositionLocalProvider
            }
        } // end of main composable

        dialog("stats") {
            StatsModal(
                viewModel = statsViewModel,
                onDismiss = { navController.popBackStack() }
            )
        }
        
        dialog("alerts") {
            PastAlertsModal(
                viewModel = alertsViewModel,
                onDismiss = { navController.popBackStack() }
            )
        }
        
        dialog("settings") {
            if (profileViewModel != null) {
                com.example.timecard.ui.profile.SettingsModal(
                    profileViewModel = profileViewModel,
                    actualName = employeeDisplayName,
                    onDismiss = { navController.popBackStack() },
                    onNavigateToAlerts = { navController.navigate("alerts") },
                    onOpenShop = { navController.navigate("shop") {
                        popUpTo("settings") { inclusive = true }
                    } },
                    themeState = themeState
                )
            }
        }
        
        dialog("shop") {
            if (shopViewModel != null && profileViewModel != null) {
                com.example.timecard.ui.shop.ShopModal(
                    onDismiss = { navController.popBackStack() },
                    shopViewModel = shopViewModel,
                    profileViewModel = profileViewModel
                )
            }
        }
        
        dialog("leaderboard") {
            if (leaderboardViewModel != null) {
                val feedEmployees = remember(employees) {
                    employees.filter { !it.excluded }
                }
                com.example.timecard.ui.profile.LeaderboardModal(
                    viewModel = leaderboardViewModel,
                    myId = employeeId,
                    myDisplayName = employeeDisplayName,
                    badgeImages = profileViewModel?.badgeImages ?: emptyMap(),
                    feedEmployeeNames = feedEmployees,
                    onFeedTabSelected = { leaderboardViewModel.loadFeed(feedEmployees, repository) },
                    onDismiss = { navController.popBackStack() }
                )
            }
        }

        dialog("challenges") {
            if (challengesViewModel != null && profileViewModel != null) {
                com.example.timecard.ui.challenges.ChallengesModal(
                    viewModel = challengesViewModel,
                    onLoad = {
                        challengesViewModel.load(
                            employeeName = employeeId,
                            weekDate = uiState.activeWeekDate,
                            profile = profileViewModel.profile,
                            repository = repository
                        )
                    },
                    onDismiss = { navController.popBackStack() }
                )
            }
        }
    }

    // Alert modal (auto-shown for unacknowledged alerts on launch, not part of regular nav actions)
    if (alertsViewModel.showAlertModal) {
        AlertModal(viewModel = alertsViewModel)
    }
    }
}

@Composable
fun SaveButton(
    status: SaveStatus,
    onClick: () -> Unit,
    isCompact: Boolean = false
) {
    val colors = LocalTimecardColors.current
    val btnHeight = 40.dp
    val btnWidth = if (isCompact) 62.dp else 75.dp
    val syncWidth = if (isCompact) 30.dp else 36.dp
    val spinnerSize = if (isCompact) 20.dp else 24.dp
    val fontSize = if (isCompact) 11.sp else 13.sp

    val targetWidth = if (status == SaveStatus.SYNCING) syncWidth else btnWidth
    val targetColor = when (status) {
        SaveStatus.SAVED -> colors.textGreen
        SaveStatus.SYNCING -> colors.accent
        SaveStatus.ERROR -> colors.textOrange
    }

    val width by androidx.compose.animation.core.animateDpAsState(
        targetValue = targetWidth,
        label = "width"
    )

    val color by androidx.compose.animation.animateColorAsState(
        targetValue = targetColor,
        label = "color"
    )

    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = colors.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, color),
        shape = com.example.timecard.ui.theme.timecardShape(RoundedCornerShape(8.dp)),
        modifier = Modifier.height(btnHeight).width(width),
        contentPadding = PaddingValues(0.dp)
    ) {
        androidx.compose.animation.AnimatedContent(
            targetState = status,
            transitionSpec = {
                androidx.compose.animation.fadeIn() togetherWith androidx.compose.animation.fadeOut()
            },
            label = "content"
        ) { currentStatus ->
            when (currentStatus) {
                SaveStatus.SYNCING -> {
                    androidx.compose.material3.CircularProgressIndicator(
                        modifier = Modifier.size(spinnerSize),
                        color = color,
                        strokeWidth = 2.dp
                    )
                }
                SaveStatus.SAVED -> {
                    Text("SAVED", color = color, fontSize = fontSize, fontWeight = FontWeight.Bold)
                }
                SaveStatus.ERROR -> {
                    Text("ERROR", color = color, fontSize = fontSize, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────

