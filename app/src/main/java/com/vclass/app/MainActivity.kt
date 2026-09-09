package com.vclass.app

import android.os.Build
import android.os.Bundle
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.vclass.app.data.local.SavedLogin
import com.vclass.app.data.local.SettingsRepository
import com.vclass.app.data.model.*
import com.vclass.app.data.remote.RemoteConfigManager
import com.vclass.app.data.repository.MoodleRepository
import com.vclass.app.data.worker.DeadlineCheckWorker
import com.vclass.app.ui.components.ErrorScreen
import com.vclass.app.ui.screens.*
import com.vclass.app.ui.theme.VClassTheme
import com.vclass.app.viewmodel.AuthViewModel
import com.vclass.app.viewmodel.VClassViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    // Registered as a field so the launcher is retained and registration happens
    // before the activity is STARTED (avoids IllegalStateException on some devices).
    private val requestNotificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // POST_NOTIFICATIONS only exists on Android 13+ (API 33).
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestNotificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }

        // Note: the deadline worker is scheduled from VClassApp using the user's saved
        // settings (enabled flag + interval), so it respects their preferences.

        setContent {
            val appViewModel: VClassViewModel = viewModel()
            val authViewModel: AuthViewModel = viewModel()
            val settingsRepo = remember { SettingsRepository(this@MainActivity) }
            val authState by authViewModel.uiState.collectAsState()
            val isDarkMode by settingsRepo.darkMode.collectAsState(initial = false)

            VClassTheme(darkTheme = isDarkMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    when {
                        authState.isLoading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        !authState.isLoggedIn -> {
                            LoginScreen(
                                initialUsername = authState.initialUsername,
                                initialPassword = "",
                                initialRememberLogin = authState.rememberLogin,
                                isLoading = authState.isLoggingIn,
                                errorMessage = authState.errorMessage,
                                onLogin = { username, password, rememberLogin ->
                                    authViewModel.login(username, password, rememberLogin)
                                }
                            )
                        }
                        else -> {
                            key(authState.isLoggedIn) {
                                AuthenticatedVClassApp(
                                    viewModel = appViewModel,
                                    settingsRepo = settingsRepo,
                                    onLogoutToLogin = { authViewModel.logout() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedVClassApp(
    viewModel: VClassViewModel,
    settingsRepo: SettingsRepository,
    onLogoutToLogin: () -> Unit
) {
    val isDarkMode by settingsRepo.darkMode.collectAsState(initial = false)

    LaunchedEffect(isDarkMode) {
        viewModel.setDarkMode(isDarkMode)
    }

    LaunchedEffect(Unit) {
        android.util.Log.d("VClassApp", "LaunchedEffect fired, calling initLoadIfLoggedIn")
        RemoteConfigManager.refresh()
        viewModel.initLoadIfLoggedIn()
    }

    VClassApp(viewModel, settingsRepo, onLogoutToLogin)
}

@Composable
fun VClassApp(
    viewModel: VClassViewModel,
    settingsRepo: SettingsRepository,
    onLogoutToLogin: () -> Unit
) {
    val navController = rememberNavController()
    val dashboardState by viewModel.dashboardState.collectAsState()
    val profileState by viewModel.profileState.collectAsState()
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val notificationsEnabled by settingsRepo.notificationsEnabled.collectAsState(initial = true)
    val refreshInterval by settingsRepo.refreshInterval.collectAsState(initial = 15)
    val savedLogin by settingsRepo.savedLogin.collectAsState(initial = SavedLogin())
    val savedAccounts by settingsRepo.savedAccounts.collectAsState(initial = emptyList())

    var selectedForum by remember { mutableStateOf<Forum?>(null) }

    // Schedule (or cancel) the deadline worker based on the user's saved settings.
    LaunchedEffect(notificationsEnabled, refreshInterval) {
        val ctx = navController.context
        if (notificationsEnabled) {
            DeadlineCheckWorker.schedule(ctx, intervalMinutes = refreshInterval)
        } else {
            DeadlineCheckWorker.cancel(ctx)
        }
    }

    NavHost(
        navController = navController,
        startDestination = "dashboard"
    ) {
        composable("dashboard") {
            DashboardScreen(
                viewModel = viewModel,
                onNavigate = { route -> navController.navigate(route) }
            )
        }

        composable("assignments") {
            AssignmentScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable("quizzes") {
            QuizListScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onQuizClick = { quiz ->
                    viewModel.loadQuizDetail(quiz.instance ?: quiz.id)
                    navController.navigate("quiz_detail/${quiz.id}/${quiz.instance ?: quiz.id}/${quiz.courseid ?: 0}/${Uri.encode(quiz.name)}")
                }
            )
        }

        composable("courses") {
            CourseListScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onCourseClick = { course ->
                    // Load the course's detail BEFORE navigating, otherwise the detail
                    // screen sticks on the loading spinner forever.
                    viewModel.loadCourseDetail(course)
                    navController.navigate("course_detail")
                }
            )
        }

        composable("course_detail") {
            CourseDetailScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onForumClick = { forum ->
                    selectedForum = forum
                    navController.navigate("forum_detail")
                },
                onQuizClick = { quiz ->
                    viewModel.loadQuizDetail(quiz.instance ?: quiz.id)
                    navController.navigate("quiz_detail/${quiz.id}/${quiz.instance ?: quiz.id}/${quiz.courseid ?: 0}/${Uri.encode(quiz.name)}")
                }
            )
        }

        composable("forum_detail") {
            selectedForum?.let { forum ->
                ForumDetailScreen(
                    viewModel = viewModel,
                    forum = forum,
                    onBack = { navController.popBackStack() }
                )
            } ?: ErrorScreen(
                message = "Forum tidak ditemukan",
                onRetry = { navController.popBackStack() }
            )
        }

        composable("quiz_detail/{quizId}/{quizInstance}/{courseId}/{quizName}") { backStackEntry ->
            val quizId = backStackEntry.arguments?.getString("quizId")?.toIntOrNull() ?: 0
            val quizInstance = backStackEntry.arguments?.getString("quizInstance")?.toIntOrNull() ?: quizId
            val courseId = backStackEntry.arguments?.getString("courseId")?.toIntOrNull()
            val quizName = Uri.decode(backStackEntry.arguments?.getString("quizName") ?: "")
            val quiz = CourseModule(
                id = quizId,
                instance = quizInstance,
                courseid = courseId,
                name = quizName,
                modname = "quiz",
                modicon = null,
                description = null,
                url = null,
                visible = 1,
                contents = null
            )
            QuizDetailScreen(
                viewModel = viewModel,
                quiz = quiz,
                onBack = { navController.popBackStack() }
            )
        }

        composable("grades") {
            GradesScreen(
                viewModel = viewModel,
                courses = dashboardState.courses,
                onBack = { navController.popBackStack() }
            )
        }

        composable("calendar") {
            CalendarScreen(
                events = dashboardState.calendarEvents,
                isLoading = dashboardState.isLoading,
                onBack = { navController.popBackStack() }
            )
        }

        composable("baak") {
            BaakScreen(
                onBack = { navController.popBackStack() },
                onOpenWeb = { title, url ->
                    navController.navigate("web_view/${Uri.encode(title)}/${Uri.encode(url)}")
                }
            )
        }

        composable("studentsite") {
            StudentSiteScreen(
                onBack = { navController.popBackStack() },
                onOpenWeb = { title, url ->
                    navController.navigate("web_view/${Uri.encode(title)}/${Uri.encode(url)}")
                }
            )
        }

        composable("profile") {
            val scope = rememberCoroutineScope()
            ProfileScreen(
                siteInfo = profileState.siteInfo,
                isLoading = profileState.isLoading,
                savedAccounts = savedAccounts,
                currentUsername = savedLogin.username.ifBlank { profileState.siteInfo?.username.orEmpty() },
                onRetry = { viewModel.loadProfile() },
                onSwitchAccount = { account ->
                    scope.launch {
                        settingsRepo.switchAccount(account)
                        MoodleRepository.setSessionToken(account.token)
                        navController.navigate("dashboard") {
                            popUpTo("dashboard") { inclusive = true }
                        }
                    }
                },
                onAddAccount = {
                    scope.launch {
                        settingsRepo.clearLogin(clearAccounts = false)
                        MoodleRepository.setSessionToken("")
                        onLogoutToLogin()
                    }
                },
                onLogout = {
                    scope.launch {
                        settingsRepo.clearLogin(clearAccounts = false)
                        MoodleRepository.setSessionToken("")
                        onLogoutToLogin()
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable("settings") {
            val scope = rememberCoroutineScope()
            SettingsScreen(
                isDarkMode = isDarkMode,
                notificationsEnabled = notificationsEnabled,
                refreshInterval = refreshInterval,
                onDarkModeChange = { enabled ->
                    viewModel.setDarkMode(enabled)
                    scope.launch { settingsRepo.setDarkMode(enabled) }
                },
                onNotificationsChange = { enabled ->
                    scope.launch { settingsRepo.setNotificationsEnabled(enabled) }
                    val ctx = navController.context
                    if (!enabled) {
                        DeadlineCheckWorker.cancel(ctx)
                    } else {
                        DeadlineCheckWorker.schedule(ctx)
                    }
                },
                onRefreshIntervalChange = { minutes ->
                    scope.launch { settingsRepo.setRefreshInterval(minutes) }
                    val ctx = navController.context
                    DeadlineCheckWorker.cancel(ctx)
                    DeadlineCheckWorker.schedule(ctx, intervalMinutes = minutes)
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable("web_view/{title}/{encodedUrl}") { backStackEntry ->
            val title = Uri.decode(backStackEntry.arguments?.getString("title") ?: "V-Class")
            val url = Uri.decode(backStackEntry.arguments?.getString("encodedUrl") ?: "https://v-class.gunadarma.ac.id")
            MoodleWebScreen(
                title = title,
                url = url,
                onBack = { navController.popBackStack() }
            )
        }
    }

    // Show assignment detail as overlay
    val selectedAssignment by viewModel.selectedAssignment.collectAsState()
    if (selectedAssignment != null) {
        Box(modifier = Modifier.fillMaxSize()) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f)
            ) {}

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 40.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                AssignmentDetailSheet(
                    viewModel = viewModel,
                    onDismiss = { viewModel.clearSelectedAssignment() }
                )
            }
        }
    }
}
