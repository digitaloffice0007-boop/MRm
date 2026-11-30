package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.curriculum.CurriculumCatalog
import com.example.data.remote.CodeExecutionService
import com.example.data.remote.PlaygroundLanguage
import com.example.data.repository.AuthManager
import com.example.data.repository.CodeLingoRepository
import com.example.data.repository.authStateFlow
import com.example.i18n.Localization
import com.example.model.Course
import com.example.model.Lesson
import com.example.model.UserProfile
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AiTeacherScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.LearningPathScreen
import com.example.ui.screens.LessonPlayerScreen
import com.example.ui.screens.PlaygroundScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.CodeLingoTheme
import com.example.ui.viewmodel.CodeLingoViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.WallpaperPreferences
import com.example.util.WallpaperStyle
import com.example.util.configureAppCheck
import com.example.worker.AutonomousCurriculumScheduler
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            CodeLingoRoot()
        }
    }
}

private enum class MainTab(val route: String) {
    HOME("home"),
    PATH("path"),
    PLAYGROUND("playground"),
    AI_TEACHER("ai_teacher"),
    LEAGUES("leagues"),
    PROFILE("profile"),
    ADMIN("admin")
}

@Composable
fun CodeLingoRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    LaunchedEffect(Unit) {
        AuthManager.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {},
            onUnauthenticated = {},
            scope = scope
        )
    }

    val currentUser by Firebase.auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val user = currentUser
    if (user == null) {
        CodeLingoTheme {
            AuthScreen(onAuthSuccess = {})
        }
    } else {
        key(user.uid) {
            AuthenticatedCodeLingoApp(
                currentUserId = user.uid,
                onSignOut = {
                    AutonomousCurriculumScheduler.cancelAll(context)
                    AuthManager.signOut(credentialManager, scope)
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedCodeLingoApp(
    currentUserId: String,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val viewModel: CodeLingoViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                CodeLingoViewModel(
                    repository = CodeLingoRepository(db),
                    executionService = CodeExecutionService(),
                    currentUserId = currentUserId,
                    onScheduleAutonomousSync = { courseId, triggerReason ->
                        AutonomousCurriculumScheduler.enqueueImmediateSync(
                            context = app,
                            courseId = courseId,
                            triggerReason = triggerReason
                        )
                    }
                )
            }
        }
    )

    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val courses by viewModel.courses.collectAsStateWithLifecycle()
    val progressMap by viewModel.lessonProgress.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboard.collectAsStateWithLifecycle()
    val savedSnippets by viewModel.savedSnippets.collectAsStateWithLifecycle()
    val certificates by viewModel.certificates.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val missionProgress by viewModel.missionProgress.collectAsStateWithLifecycle()
    val xpHistory by viewModel.xpTransactions.collectAsStateWithLifecycle()
    val announcements by viewModel.announcements.collectAsStateWithLifecycle()
    val pgLang by viewModel.playgroundLang.collectAsStateWithLifecycle()
    val pgCode by viewModel.playgroundCode.collectAsStateWithLifecycle()
    val pgRunning by viewModel.playgroundRunning.collectAsStateWithLifecycle()
    val pgOutput by viewModel.playgroundOutput.collectAsStateWithLifecycle()
    val certVerifyStatus by viewModel.certVerifyStatus.collectAsStateWithLifecycle()
    val adminUsers by viewModel.adminUsers.collectAsStateWithLifecycle()
    val lastLessonSummary by viewModel.lastLessonSummary.collectAsStateWithLifecycle()
    val toastMsg by viewModel.toastMessage.collectAsStateWithLifecycle()

    // AI Teacher StateFlows
    val aiLessons by viewModel.aiLessons.collectAsStateWithLifecycle()
    val chatHistory by viewModel.chatHistory.collectAsStateWithLifecycle()
    val learningAnalytics by viewModel.learningAnalytics.collectAsStateWithLifecycle()
    val aiGlobalSettings by viewModel.aiGlobalSettings.collectAsStateWithLifecycle()
    val adminAiUsageLogs by viewModel.adminAiUsageLogs.collectAsStateWithLifecycle()
    val aiStreamingReply by viewModel.aiStreamingReply.collectAsStateWithLifecycle()
    val aiGeneratingLesson by viewModel.aiGeneratingLesson.collectAsStateWithLifecycle()
    val aiChatBusy by viewModel.aiChatBusy.collectAsStateWithLifecycle()
    val aiConnectionStatus by viewModel.aiConnectionStatus.collectAsStateWithLifecycle()
    val activeAiQuizLesson by viewModel.activeAiQuizLesson.collectAsStateWithLifecycle()
    val studyLineExplanations by viewModel.studyLineExplanations.collectAsStateWithLifecycle()
    val studyExplainBusy by viewModel.studyExplainBusy.collectAsStateWithLifecycle()
    val wrongAnswerAiExplanation by viewModel.wrongAnswerAiExplanation.collectAsStateWithLifecycle()
    val wrongExplainBusy by viewModel.wrongExplainBusy.collectAsStateWithLifecycle()
    val playgroundAiDebugResult by viewModel.playgroundAiDebugResult.collectAsStateWithLifecycle()
    val playgroundAiLineNotes by viewModel.playgroundAiLineNotes.collectAsStateWithLifecycle()
    val playgroundAiBusy by viewModel.playgroundAiBusy.collectAsStateWithLifecycle()
    val lastAutoGeneratedLesson by viewModel.lastAutoGeneratedLesson.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val themePref = profile?.darkModePreference ?: "system"
    val strings = Localization.get(profile?.interfaceLanguage ?: "en")
    val scope = rememberCoroutineScope()
    val wallpaperStyle by WallpaperPreferences.observeWallpaperStyle(context)
        .collectAsStateWithLifecycle(initialValue = WallpaperStyle.FOX_MASCOT)
    val autonomousWorkRunning by AutonomousCurriculumScheduler.observeImmediateSyncRunning(context)
        .collectAsStateWithLifecycle(initialValue = false)
    val isPreparingAdaptiveLessons = aiGeneratingLesson || autonomousWorkRunning

    LaunchedEffect(currentUserId) {
        AutonomousCurriculumScheduler.schedulePeriodicSync(context)
    }

    var activeTab by remember { mutableStateOf(MainTab.HOME) }
    var activeLesson by remember { mutableStateOf<Lesson?>(null) }
    var activeLessonCourse by remember { mutableStateOf<Course?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMsg) {
        if (toastMsg != null) {
            snackbarHostState.showSnackbar(toastMsg!!)
            viewModel.clearToast()
        }
    }

    val isDarkTheme = when (themePref) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }

    CodeLingoTheme(darkThemePreference = themePref) {
        if (profile == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (profileState is UiState.Error) {
                    Text((profileState as UiState.Error).message, color = MaterialTheme.colorScheme.error)
                } else {
                    CircularProgressIndicator()
                }
            }
            return@CodeLingoTheme
        }

        if (profile.isSuspended) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text("This account has been suspended by an administrator.", color = MaterialTheme.colorScheme.error)
            }
            return@CodeLingoTheme
        }

        val currentCourse = courses.find { it.id == profile.selectedCourseId }
            ?: courses.firstOrNull()
            ?: CurriculumCatalog.builtInCourses.first()

        LaunchedEffect(currentCourse.id, progressMap.size, aiLessons.size) {
            viewModel.ensureUpcomingLessonForCourse(currentCourse)
        }

        val lessonToPlay = activeLesson ?: activeAiQuizLesson
        if (lessonToPlay != null) {
            val lessonCourse = activeLessonCourse ?: currentCourse
            LessonPlayerScreen(
                course = lessonCourse,
                lesson = lessonToPlay,
                lang = profile.interfaceLanguage,
                strings = strings,
                hearts = profile.hearts,
                gems = profile.gems,
                completionSummary = lastLessonSummary,
                onDeductHeart = { viewModel.deductHeartOnWrongAnswer() },
                onRefillHearts = { viewModel.refillHeartsWithGems() },
                onCompleteLesson = { correct, total, debugCount ->
                    viewModel.completeLesson(lessonCourse, lessonToPlay, correct, total, debugCount)
                },
                onExit = {
                    viewModel.clearLessonSummary()
                    viewModel.clearStudyAiExplanations()
                    viewModel.clearWrongAnswerAiExplanation()
                    viewModel.clearActiveAiQuiz()
                    activeLesson = null
                    activeLessonCourse = null
                },
                aiEnabled = aiGlobalSettings.aiEnabled,
                studyLineExplanations = studyLineExplanations,
                studyExplainBusy = studyExplainBusy,
                onRequestStudyAiExplain = { viewModel.explainCodeInStudy(lessonCourse, lessonToPlay) },
                wrongAnswerAiExplanation = wrongAnswerAiExplanation,
                wrongExplainBusy = wrongExplainBusy,
                onRequestWrongAnswerAi = { q, ans -> viewModel.explainWrongAnswer(q, ans) },
                onClearWrongAnswerAi = { viewModel.clearWrongAnswerAiExplanation() },
                aiGeneratingNextLesson = isPreparingAdaptiveLessons,
                nextAutoGeneratedLesson = lastAutoGeneratedLesson,
                onStartNextAiLesson = { nextAiLesson ->
                    viewModel.clearLessonSummary()
                    viewModel.clearStudyAiExplanations()
                    viewModel.clearWrongAnswerAiExplanation()
                    viewModel.clearActiveAiQuiz()
                    activeLesson = nextAiLesson
                }
            )
            return@CodeLingoTheme
        }

        val isAdmin = viewModel.isCurrentUserAdmin(profile)
        val navItems = buildList {
            add(Triple(MainTab.HOME, strings.navHome, Icons.Filled.Home))
            add(Triple(MainTab.PATH, strings.navPath, Icons.Filled.Map))
            add(Triple(MainTab.PLAYGROUND, strings.navPlayground, Icons.Filled.Terminal))
            add(Triple(MainTab.AI_TEACHER, strings.navAiTeacher, Icons.Filled.AutoAwesome))
            add(Triple(MainTab.LEAGUES, strings.navLeagues, Icons.Filled.EmojiEvents))
            add(Triple(MainTab.PROFILE, strings.navProfile, Icons.Filled.Person))
            if (isAdmin) add(Triple(MainTab.ADMIN, strings.navAdmin, Icons.Filled.AdminPanelSettings))
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            val useRail = maxWidth >= 600.dp

            wallpaperStyle.drawableResId?.let { resId ->
                Image(
                    painter = painterResource(id = resId),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(if (isDarkTheme) 0.16f else 0.08f)
                )
            }

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(windowInsets = WindowInsets.navigationBars) {
                            navItems.forEach { (tab, label, icon) ->
                                NavigationBarItem(
                                    selected = activeTab == tab,
                                    onClick = { activeTab = tab },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = {
                                        Text(
                                            text = label,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag("nav_${tab.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail {
                            navItems.forEach { (tab, label, icon) ->
                                NavigationRailItem(
                                    selected = activeTab == tab,
                                    onClick = { activeTab = tab },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("rail_${tab.route}")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (activeTab) {
                            MainTab.HOME -> DashboardScreen(
                                profile = profile,
                                strings = strings,
                                courses = courses,
                                currentCourse = currentCourse,
                                progressMap = progressMap,
                                missionProgress = missionProgress,
                                announcements = announcements,
                                onSelectCourse = { viewModel.selectCourse(it) },
                                onContinueLearning = { lesson ->
                                    viewModel.clearLessonSummary()
                                    viewModel.clearStudyAiExplanations()
                                    viewModel.clearWrongAnswerAiExplanation()
                                    activeLessonCourse = currentCourse
                                    activeLesson = lesson
                                },
                                onOpenPath = { activeTab = MainTab.PATH },
                                onOpenPlayground = {
                                    val matchingLang = PlaygroundLanguage.entries.find { it.id == currentCourse.languageKey }
                                    if (matchingLang != null) viewModel.selectPlaygroundLanguage(matchingLang)
                                    activeTab = MainTab.PLAYGROUND
                                },
                                onClaimMission = { viewModel.claimMission(it) },
                                onOpenCoursePath = { course ->
                                    viewModel.selectCourse(course)
                                    activeTab = MainTab.PATH
                                },
                                onStartCourseLesson = { course, lesson ->
                                    viewModel.selectCourse(course)
                                    viewModel.clearLessonSummary()
                                    viewModel.clearStudyAiExplanations()
                                    viewModel.clearWrongAnswerAiExplanation()
                                    activeLessonCourse = course
                                    activeLesson = lesson
                                },
                                analytics = learningAnalytics,
                                aiEnabled = aiGlobalSettings.aiEnabled,
                                onOpenAiTeacher = { activeTab = MainTab.AI_TEACHER }
                            )

                            MainTab.PATH -> LearningPathScreen(
                                profile = profile,
                                strings = strings,
                                course = currentCourse,
                                progressMap = progressMap,
                                onStartLesson = { lesson ->
                                    viewModel.clearLessonSummary()
                                    viewModel.clearStudyAiExplanations()
                                    viewModel.clearWrongAnswerAiExplanation()
                                    activeLessonCourse = currentCourse
                                    activeLesson = lesson
                                },
                                onLockedClick = { msg ->
                                    viewModel.showToast(msg)
                                },
                                aiGeneratingLesson = isPreparingAdaptiveLessons
                            )

                            MainTab.PLAYGROUND -> PlaygroundScreen(
                                strings = strings,
                                selectedLang = pgLang,
                                code = pgCode,
                                isRunning = pgRunning,
                                output = pgOutput,
                                savedSnippets = savedSnippets,
                                onSelectLanguage = { viewModel.selectPlaygroundLanguage(it) },
                                onCodeChange = { viewModel.updatePlaygroundCode(it) },
                                onRunCode = { viewModel.runPlaygroundCode() },
                                onResetCode = { viewModel.resetPlaygroundCode() },
                                onClearOutput = { viewModel.clearPlaygroundOutput() },
                                onSaveSnippet = { viewModel.savePlaygroundSnippet(it) },
                                onLoadSnippet = { viewModel.loadSnippet(it) },
                                onDeleteSnippet = { viewModel.deleteSnippet(it) },
                                onShowMessage = { msg -> viewModel.showToast(msg) },
                                aiEnabled = aiGlobalSettings.aiEnabled,
                                aiBusy = playgroundAiBusy,
                                aiLineNotes = playgroundAiLineNotes,
                                aiDebugResult = playgroundAiDebugResult,
                                onAiExplainCode = { viewModel.explainPlaygroundCode() },
                                onAiDebugCode = { viewModel.debugPlaygroundCode() },
                                onClearAiAssist = { viewModel.clearPlaygroundAiAssist() }
                            )

                            MainTab.AI_TEACHER -> AiTeacherScreen(
                                strings = strings,
                                lang = profile.interfaceLanguage,
                                userGems = profile.gems,
                                currentCourse = currentCourse,
                                chatHistory = chatHistory,
                                streamingReply = aiStreamingReply,
                                aiChatBusy = aiChatBusy,
                                analytics = learningAnalytics,
                                aiSettings = aiGlobalSettings,
                                onSendChat = { msg, snippet, c -> viewModel.sendAiChatMessage(msg, snippet, c) },
                                onClearChat = { viewModel.clearAiChatHistory() }
                            )

                            MainTab.LEAGUES -> LeaderboardScreen(
                                profile = profile,
                                strings = strings,
                                leaderboardState = leaderboardState,
                                onTogglePublic = { pub ->
                                    viewModel.updateProfileDetails(
                                        profile.displayName,
                                        profile.username,
                                        profile.dailyGoalXp,
                                        pub,
                                        profile.notificationsEnabled,
                                        profile.dailyReminderEnabled,
                                        profile.streakReminderEnabled
                                    )
                                }
                            )

                            MainTab.PROFILE -> ProfileScreen(
                                profile = profile,
                                strings = strings,
                                certificates = certificates,
                                notifications = notifications,
                                xpHistory = xpHistory,
                                certVerifyStatus = certVerifyStatus,
                                currentWallpaper = wallpaperStyle,
                                onChangeLanguage = { viewModel.setInterfaceLanguage(it) },
                                onChangeTheme = { viewModel.setDarkModePreference(it) },
                                onChangeWallpaper = { style ->
                                    scope.launch {
                                        WallpaperPreferences.setWallpaperStyle(context, style)
                                    }
                                },
                                onSaveWallpaper = { style ->
                                    scope.launch {
                                        WallpaperPreferences.saveWallpaperToPictures(context, style)
                                            .onSuccess { msg -> viewModel.showToast(msg) }
                                            .onFailure { err ->
                                                viewModel.showToast(err.message ?: "Unable to save wallpaper")
                                            }
                                    }
                                },
                                onUpdateProfile = { name, uname, goal, pub, notif, dailyR, streakR ->
                                    viewModel.updateProfileDetails(name, uname, goal, pub, notif, dailyR, streakR)
                                },
                                onRefillHearts = { viewModel.refillHeartsWithGems() },
                                onBuyStreakFreeze = { viewModel.buyStreakFreeze() },
                                onExportCertificate = { cert -> viewModel.exportCertificatePdf(context, cert) },
                                onVerifyCertificateId = { code -> viewModel.verifyCertificate(code) },
                                onMarkNotificationRead = { id -> viewModel.markNotificationRead(id) },
                                onSignOut = onSignOut
                            )

                            MainTab.ADMIN -> if (isAdmin) {
                                AdminScreen(
                                    strings = strings,
                                    courses = courses,
                                    adminUsers = adminUsers,
                                    onLoadUsers = { viewModel.loadAdminUsers() },
                                    onToggleSuspend = { uid, susp -> viewModel.toggleUserSuspension(uid, susp) },
                                    onCreateCourse = { id, t, sub, lvl, lk -> viewModel.adminCreateCourse(id, t, sub, lvl, lk) },
                                    onAddLesson = { cid, ut, lt, intro, exp, code, out, xp, qp, opts, corr, hint, qexp ->
                                        viewModel.adminAddLesson(cid, ut, lt, intro, exp, code, out, xp, qp, opts, corr, hint, qexp)
                                    },
                                    onPublishAnnouncement = { t, m, b -> viewModel.adminPublishAnnouncement(t, m, b) },
                                    aiSettings = aiGlobalSettings,
                                    aiUsageLogs = adminAiUsageLogs,
                                    aiConnectionStatus = aiConnectionStatus,
                                    onLoadAiUsageLogs = { viewModel.adminLoadAiUsageLogs() },
                                    onSaveAiSettings = { m, en, ll, cl, ql, ad ->
                                        viewModel.adminSaveAiSettings(m, en, ll, cl, ql, ad)
                                    },
                                    onTestAiConnection = { m -> viewModel.adminTestAiConnection(m) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
