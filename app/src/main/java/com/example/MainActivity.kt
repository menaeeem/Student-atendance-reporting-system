package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SupervisorAccount
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.MatchedParentStudent
import com.example.data.model.UserAccount
import com.example.data.model.UserRole
import com.example.ui.about.AboutScreen
import com.example.ui.attendance.AttendanceScreen
import com.example.ui.attendance.AttendanceViewModel
import com.example.ui.auth.LoginScreen
import com.example.ui.components.DonationDialog
import com.example.ui.reports.ReportsScreen
import com.example.ui.roles.ControllerScreen
import com.example.ui.roles.ParentPortalScreen
import com.example.ui.roles.PrincipalDashboard
import com.example.ui.settings.SettingsScreen
import com.example.ui.students.StudentsScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.SchoolGreenPrimary
import com.example.ui.welcome.InstituteSetupScreen
import com.example.ui.welcome.WelcomeScreen
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val attendanceViewModel: AttendanceViewModel = viewModel()
            val fontPref by attendanceViewModel.fontSizePreference.collectAsStateWithLifecycle()
            val currentDensity = LocalDensity.current
            val scaledDensity = Density(
                density = currentDensity.density,
                fontScale = currentDensity.fontScale * fontPref.scaleMultiplier
            )

            CompositionLocalProvider(LocalDensity provides scaledDensity) {
                MyApplicationTheme {
                    MainAppContent(attendanceViewModel = attendanceViewModel)
                }
            }
        }
    }
}

enum class ScreenTab(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    ATTENDANCE("Attendance", Icons.Filled.HowToReg, Icons.Outlined.HowToReg, "tab_attendance"),
    STUDENTS("Students", Icons.Filled.People, Icons.Outlined.People, "tab_students"),
    REPORTS("Reports", Icons.Filled.Assessment, Icons.Outlined.Assessment, "tab_reports"),
    PRINCIPAL("Console", Icons.Filled.SupervisorAccount, Icons.Outlined.SupervisorAccount, "tab_principal"),
    SETTINGS("Settings", Icons.Filled.Settings, Icons.Outlined.Settings, "tab_settings")
}

@Composable
fun MainAppContent(attendanceViewModel: AttendanceViewModel = viewModel()) {
    val context = LocalContext.current
    val authUser by attendanceViewModel.currentAuthUser.collectAsStateWithLifecycle()
    val schoolProfile by attendanceViewModel.schoolProfile.collectAsStateWithLifecycle()

    // Parent login state
    var isParentLoggedIn by rememberSaveable { mutableStateOf(false) }
    var parentPhoneNumber by rememberSaveable { mutableStateOf("") }
    var matchedParentStudents by rememberSaveable { mutableStateOf<List<MatchedParentStudent>>(emptyList()) }

    var selectedTabPosition by rememberSaveable { mutableIntStateOf(0) }
    var showAboutScreen by rememberSaveable { mutableStateOf(false) }
    var showDonationDialog by rememberSaveable { mutableStateOf(false) }
    var showWelcomeScreenExplicitly by rememberSaveable { mutableStateOf(false) }
    var isSplashVisible by rememberSaveable { mutableStateOf(true) }

    // Inactivity auto-logout tracking (10 minutes)
    var lastInteractionTime by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }

    // ---- Back Navigation Handlers ----
    BackHandler(enabled = showDonationDialog) {
        showDonationDialog = false
    }

    BackHandler(enabled = showWelcomeScreenExplicitly) {
        showWelcomeScreenExplicitly = false
    }

    BackHandler(enabled = showAboutScreen) {
        showAboutScreen = false
    }

    BackHandler(enabled = !showAboutScreen && selectedTabPosition != 0 && authUser != null) {
        selectedTabPosition = 0
    }

    LaunchedEffect(attendanceViewModel) {
        attendanceViewModel.errorMessages.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(authUser, isParentLoggedIn) {
        if (authUser != null || isParentLoggedIn) {
            while (true) {
                delay(60000L) // check every 1 minute
                val inactiveMinutes = (System.currentTimeMillis() - lastInteractionTime) / (60 * 1000L)
                if (inactiveMinutes >= 10) {
                    // Auto-logout after 10 minutes of inactivity
                    attendanceViewModel.setCurrentAuthUser(null)
                    isParentLoggedIn = false
                    Toast.makeText(context, "Session expired due to 10 minutes of inactivity. Please log in again.", Toast.LENGTH_LONG).show()
                    break
                }
            }
        }
    }

    // 0. SPLASH SCREEN (Shown on every app launch, checks saved session, min 2s - max 4s)
    if (isSplashVisible) {
        com.example.ui.welcome.SplashScreen(
            viewModel = attendanceViewModel,
            authRepository = attendanceViewModel.authRepository,
            onSplashComplete = { savedUser, isParent ->
                isSplashVisible = false
                if (savedUser != null) {
                    attendanceViewModel.setCurrentAuthUser(savedUser)
                    lastInteractionTime = System.currentTimeMillis()
                } else if (isParent) {
                    isParentLoggedIn = true
                    lastInteractionTime = System.currentTimeMillis()
                }
            }
        )
        return
    }

    if (showDonationDialog) {
        DonationDialog(onDismiss = { showDonationDialog = false })
    }

    // Explicit Welcome Screen (if triggered from settings)
    if (showWelcomeScreenExplicitly) {
        WelcomeScreen(
            isRegistered = true,
            isInstituteConfigured = true,
            onProceed = { showWelcomeScreenExplicitly = false },
            onOpenDonation = { showDonationDialog = true }
        )
        return
    }

    // 1. GATEWAY: If neither Staff nor Parent is logged in -> SHOW LOGIN SCREEN
    if (authUser == null && !isParentLoggedIn) {
        LoginScreen(
            authRepository = attendanceViewModel.authRepository,
            onLoginSuccess = { user ->
                attendanceViewModel.setCurrentAuthUser(user)
                lastInteractionTime = System.currentTimeMillis()
                selectedTabPosition = 0
            },
            onParentLoginSuccess = { phone, matched ->
                parentPhoneNumber = phone
                matchedParentStudents = matched
                isParentLoggedIn = true
                lastInteractionTime = System.currentTimeMillis()
            }
        )
        return
    }

    // 2. PARENT ROLE ROUTE
    if (isParentLoggedIn) {
        ParentPortalScreen(
            parentPhone = parentPhoneNumber,
            matchedStudents = matchedParentStudents,
            attendanceViewModel = attendanceViewModel,
            onLogout = {
                isParentLoggedIn = false
                parentPhoneNumber = ""
                matchedParentStudents = emptyList()
                Toast.makeText(context, "Logged out successfully", Toast.LENGTH_SHORT).show()
            }
        )
        return
    }

    val currentRole = authUser?.role ?: UserRole.TEACHER

    // 3. CONTROLLER OF EXAMINATION ROLE ROUTE
    if (currentRole == UserRole.CONTROLLER) {
        ControllerScreen(
            authRepository = attendanceViewModel.authRepository,
            attendanceViewModel = attendanceViewModel,
            currentUser = authUser!!,
            onOpenReports = { selectedTabPosition = 2 }
        )
        return
    }

    // 4. TEACHER & PRINCIPAL ROLE NAVIGATION
    // Dynamically filter bottom tabs based on role: Principal gets "Console" tab, Teacher does not
    val availableTabs = if (currentRole == UserRole.PRINCIPAL) {
        listOf(ScreenTab.ATTENDANCE, ScreenTab.STUDENTS, ScreenTab.REPORTS, ScreenTab.PRINCIPAL, ScreenTab.SETTINGS)
    } else {
        listOf(ScreenTab.ATTENDANCE, ScreenTab.STUDENTS, ScreenTab.REPORTS, ScreenTab.SETTINGS)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar(
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .testTag("bottom_nav_bar"),
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                availableTabs.forEachIndexed { index, tab ->
                    val isSelected = !showAboutScreen && selectedTabPosition == index
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = {
                            showAboutScreen = false
                            selectedTabPosition = index
                            lastInteractionTime = System.currentTimeMillis()
                        },
                        icon = {
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.title
                            )
                        },
                        label = { Text(tab.title) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedTextColor = SchoolGreenPrimary
                        ),
                        modifier = Modifier.testTag(tab.testTag)
                    )
                }
            }
        }
    ) { innerPadding ->
        if (showAboutScreen) {
            AboutScreen(
                schoolProfile = schoolProfile,
                onNavigateBack = { showAboutScreen = false },
                onEnterProfile = {
                    showAboutScreen = false
                    selectedTabPosition = availableTabs.indexOf(ScreenTab.SETTINGS).coerceAtLeast(0)
                },
                modifier = Modifier.padding(innerPadding)
            )
        } else {
            val currentTab = availableTabs.getOrNull(selectedTabPosition) ?: ScreenTab.ATTENDANCE
            when (currentTab) {
                ScreenTab.ATTENDANCE -> AttendanceScreen(
                    viewModel = attendanceViewModel,
                    onNavigateToStudents = { selectedTabPosition = 1 },
                    onOpenFontSize = { selectedTabPosition = availableTabs.indexOf(ScreenTab.SETTINGS).coerceAtLeast(0) },
                    onOpenAbout = { showAboutScreen = true },
                    modifier = Modifier.padding(innerPadding)
                )
                ScreenTab.STUDENTS -> StudentsScreen(
                    viewModel = attendanceViewModel,
                    onOpenFontSize = { selectedTabPosition = availableTabs.indexOf(ScreenTab.SETTINGS).coerceAtLeast(0) },
                    onOpenAbout = { showAboutScreen = true },
                    modifier = Modifier.padding(innerPadding)
                )
                ScreenTab.REPORTS -> ReportsScreen(
                    viewModel = attendanceViewModel,
                    onOpenAbout = { showAboutScreen = true },
                    modifier = Modifier.padding(innerPadding)
                )
                ScreenTab.PRINCIPAL -> PrincipalDashboard(
                    authRepository = attendanceViewModel.authRepository,
                    attendanceViewModel = attendanceViewModel,
                    currentUser = authUser!!,
                    onNavigateToAttendance = { selectedTabPosition = 0 },
                    onNavigateToStudents = { selectedTabPosition = 1 },
                    onNavigateToReports = { selectedTabPosition = 2 },
                    modifier = Modifier.padding(innerPadding)
                )
                ScreenTab.SETTINGS -> SettingsScreen(
                    viewModel = attendanceViewModel,
                    onOpenAbout = { showAboutScreen = true },
                    onOpenSignUp = null,
                    onOpenWelcome = { showWelcomeScreenExplicitly = true },
                    onLogout = {
                        attendanceViewModel.setCurrentAuthUser(null)
                        selectedTabPosition = 0
                        Toast.makeText(context, "Logged out successfully", Toast.LENGTH_SHORT).show()
                    },
                    onOpenPrincipalConsole = if (currentRole == UserRole.PRINCIPAL) {
                        { selectedTabPosition = availableTabs.indexOf(ScreenTab.PRINCIPAL) }
                    } else null,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }
}

// Preserve Greeting composable for tests
@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(text = "Student Attendence & Reporting System: $name", modifier = modifier)
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    MyApplicationTheme { Greeting("Attendance System") }
}
