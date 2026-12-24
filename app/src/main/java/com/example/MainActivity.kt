package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.GameRepository
import com.example.data.LocalCacheDataStore
import com.example.data.local.NeonCircuitDatabase
import com.example.ui.components.CyberGridBackdrop
import com.example.ui.dialogs.ProfileSettingsDialog
import com.example.ui.dialogs.TutorialDialog
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.theme.CyberObsidian
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.NeonCircuitTheme
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        setContent {
            NeonCircuitTheme {
                AppContent()
            }
        }
    }
}

private enum class MainDestination(val labelTh: String) {
    HOME("หน้าหลัก"),
    LEADERBOARD("อันดับคะแนน")
}

@Composable
fun AppContent() {
    val mainViewModel: MainViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dao = NeonCircuitDatabase.getInstance(app).neonCircuitDao()
                val gameRepo = GameRepository(dao, LocalCacheDataStore(app))
                MainViewModel(gameRepo)
            }
        }
    )
    OfflineAppShell(viewModel = mainViewModel)
}

@Composable
private fun OfflineAppShell(
    viewModel: MainViewModel
) {
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val localLeaderboard by viewModel.localLeaderboard.collectAsStateWithLifecycle()
    val recentScores by viewModel.recentScores.collectAsStateWithLifecycle()
    val gameplayState by viewModel.gameplayState.collectAsStateWithLifecycle()
    val hapticsEnabled by viewModel.hapticsEnabled.collectAsStateWithLifecycle()
    val hasSeenTutorial by viewModel.hasSeenTutorial.collectAsStateWithLifecycle()
    val profileFeedback by viewModel.profileFeedback.collectAsStateWithLifecycle()

    var destination by remember { mutableStateOf(MainDestination.HOME) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showTutorialDialog by remember { mutableStateOf(false) }

    LaunchedEffect(hasSeenTutorial) {
        if (!hasSeenTutorial) {
            showTutorialDialog = true
        }
    }

    if (gameplayState.isPlaying) {
        GameScreen(
            state = gameplayState,
            hapticsEnabled = hapticsEnabled,
            onTileTapped = viewModel::onTileTapped,
            onUseHint = viewModel::useHint,
            onResetBoard = viewModel::resetCurrentBoard,
            onNextLevel = viewModel::advanceToNextLevel,
            onRestartTimeAttack = viewModel::restartTimeAttack,
            onExit = viewModel::exitGameplay,
            onOpenTutorial = { showTutorialDialog = true }
        )
    } else {
        if (destination == MainDestination.LEADERBOARD) {
            BackHandler { destination = MainDestination.HOME }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            CyberGridBackdrop()

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.statusBars,
                bottomBar = {
                    NavigationBar(
                        containerColor = CyberSurface,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        NavigationBarItem(
                            selected = destination == MainDestination.HOME,
                            onClick = { destination = MainDestination.HOME },
                            icon = {
                                Icon(
                                    imageVector = if (destination == MainDestination.HOME) {
                                        Icons.Rounded.Home
                                    } else {
                                        Icons.Outlined.Home
                                    },
                                    contentDescription = MainDestination.HOME.labelTh
                                )
                            },
                            label = {
                                Text(
                                    text = MainDestination.HOME.labelTh,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = CyberObsidian,
                                selectedTextColor = NeonCyan,
                                indicatorColor = NeonCyan,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("nav_home")
                        )

                        NavigationBarItem(
                            selected = destination == MainDestination.LEADERBOARD,
                            onClick = { destination = MainDestination.LEADERBOARD },
                            icon = {
                                Icon(
                                    imageVector = if (destination == MainDestination.LEADERBOARD) {
                                        Icons.Rounded.EmojiEvents
                                    } else {
                                        Icons.Outlined.EmojiEvents
                                    },
                                    contentDescription = MainDestination.LEADERBOARD.labelTh
                                )
                            },
                            label = {
                                Text(
                                    text = MainDestination.LEADERBOARD.labelTh,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = CyberObsidian,
                                selectedTextColor = NeonCyan,
                                indicatorColor = NeonCyan,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("nav_leaderboard")
                        )
                    }
                }
            ) { innerPadding ->
                when (destination) {
                    MainDestination.HOME -> {
                        HomeScreen(
                            profile = profile,
                            onStartMode = viewModel::startMode,
                            onOpenProfile = {
                                viewModel.clearProfileFeedback()
                                showProfileDialog = true
                            },
                            onOpenTutorial = { showTutorialDialog = true },
                            contentPadding = innerPadding
                        )
                    }
                    MainDestination.LEADERBOARD -> {
                        LeaderboardScreen(
                            profiles = localLeaderboard,
                            recentScores = recentScores,
                            currentProfileId = profile.id,
                            contentPadding = innerPadding
                        )
                    }
                }
            }
        }
    }

    if (showProfileDialog) {
        ProfileSettingsDialog(
            profile = profile,
            allProfiles = localLeaderboard,
            hapticsEnabled = hapticsEnabled,
            actionState = profileFeedback,
            onToggleHaptics = viewModel::setHapticsEnabled,
            onUpdateProfile = viewModel::updateProfile,
            onCreateProfile = viewModel::createLocalProfile,
            onSwitchProfile = viewModel::switchProfile,
            onDeleteProfile = viewModel::deleteProfile,
            onResetStats = viewModel::resetCurrentProfileStats,
            onDismiss = { showProfileDialog = false }
        )
    }

    if (showTutorialDialog) {
        TutorialDialog(
            onDismiss = {
                showTutorialDialog = false
                viewModel.markTutorialSeen()
            }
        )
    }
}
