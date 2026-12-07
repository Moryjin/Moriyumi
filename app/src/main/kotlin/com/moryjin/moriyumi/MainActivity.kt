package com.moryjin.moriyumi

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.moryjin.moriyumi.MoriyumiNavTransitions.enterTransition
import com.moryjin.moriyumi.MoriyumiNavTransitions.exitTransition
import com.moryjin.moriyumi.MoriyumiNavTransitions.popEnterTransition
import com.moryjin.moriyumi.MoriyumiNavTransitions.popExitTransition
import com.moryjin.moriyumi.core.model.MoriyumiThemeMode
import com.moryjin.moriyumi.core.ui.components.AtelierFloatingBottomBar
import com.moryjin.moriyumi.core.ui.components.MoriyumiMotion
import com.moryjin.moriyumi.core.ui.components.MoriyumiTab
import com.moryjin.moriyumi.core.ui.theme.MoriyumiAppTheme
import com.moryjin.moriyumi.core.ui.theme.MoriyumiTheme
import com.moryjin.moriyumi.ui.screens.AiChatScreen
import com.moryjin.moriyumi.ui.screens.FoldersAndTagsScreen
import com.moryjin.moriyumi.ui.screens.GamificationScreen
import com.moryjin.moriyumi.ui.screens.LockScreenOverlay
import com.moryjin.moriyumi.ui.screens.NoteEditorScreen
import com.moryjin.moriyumi.ui.screens.NotesStudioScreen
import com.moryjin.moriyumi.ui.screens.SettingsScreen
import com.moryjin.moriyumi.ui.screens.TrashScreen

class MainActivity : FragmentActivity() {
    private lateinit var vm: MoriyumiViewModel
    private var openNewNoteTrigger by mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        vm = ViewModelProvider(this)[MoriyumiViewModel::class.java]
        if (intent?.action == MoriyumiQuickNoteWidget.ACTION_QUICK_NEW_NOTE) {
            openNewNoteTrigger += 1
        }
        enableEdgeToEdge()
        setContent {
            val settings by vm.settings.collectAsState()
            val isLocked by vm.isLocked.collectAsState()

            LaunchedEffect(settings.themeMode) {
                val isDark = settings.themeMode != MoriyumiThemeMode.LIGHT
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
                    navigationBarStyle = if (isDark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
                )
            }

            MoriyumiAppTheme(mode = settings.themeMode) {
                if (isLocked) {
                    LockScreenOverlay(
                        biometricEnabled = settings.biometricEnabled,
                        onVerifyPin = { pin -> vm.verifyPinAndUnlock(pin) },
                        onTriggerBiometric = { promptBiometricUnlock() },
                    )
                } else {
                    MoriyumiShell(
                        vm = vm,
                        quickNewNoteTrigger = openNewNoteTrigger,
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == MoriyumiQuickNoteWidget.ACTION_QUICK_NEW_NOTE) {
            openNewNoteTrigger += 1
        }
    }

    override fun onResume() {
        super.onResume()
        if (::vm.isInitialized) vm.checkAutoLockOnResume()
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        if (::vm.isInitialized) vm.recordUserActivity()
    }

    private fun promptBiometricUnlock() {
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    vm.unlockWithBiometricSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    Toast.makeText(this@MainActivity, errString, Toast.LENGTH_SHORT).show()
                }
            },
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("فتح خزنة Moriyumi")
            .setSubtitle("استخدم بصمة الإصبع أو الوجه للوصول إلى ملاحظاتك")
            .setNegativeButtonText("استخدام الرمز السري")
            .build()
        runCatching { prompt.authenticate(info) }
    }
}

@Composable
private fun MoriyumiShell(
    vm: MoriyumiViewModel,
    quickNewNoteTrigger: Int = 0,
) {
    val c = MoriyumiTheme.colors
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: MoriyumiTab.NOTES.route
    val topRoutes = MoriyumiTab.entries.map { it.route }.toSet()
    val isRtlLayout = LocalLayoutDirection.current == LayoutDirection.Rtl
    val unlockedSticker by vm.recentUnlockedSticker.collectAsState()

    LaunchedEffect(quickNewNoteTrigger) {
        if (quickNewNoteTrigger > 0) {
            val id = vm.createNewNote()
            navController.navigate("editor/$id")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
        ) {
            NavHost(
                navController = navController,
                startDestination = MoriyumiTab.NOTES.route,
                enterTransition = { enterTransition(topRoutes, isRtlLayout) },
                exitTransition = { exitTransition(topRoutes, isRtlLayout) },
                popEnterTransition = { popEnterTransition(topRoutes, isRtlLayout) },
                popExitTransition = { popExitTransition(topRoutes, isRtlLayout) },
                modifier = Modifier.fillMaxSize(),
            ) {
                composable(MoriyumiTab.NOTES.route) {
                    NotesStudioScreen(
                        vm = vm,
                        onOpenNote = { id -> navController.navigate("editor/$id") },
                        onOpenFolders = { navController.navigate("folders") },
                        onOpenTrash = { navController.navigate("trash") },
                    )
                }

                composable(MoriyumiTab.CHAT.route) {
                    AiChatScreen(vm = vm)
                }

                composable(MoriyumiTab.REWARDS.route) {
                    GamificationScreen(vm = vm)
                }

                composable(MoriyumiTab.SETTINGS.route) {
                    SettingsScreen(
                        vm = vm,
                        onOpenFolders = { navController.navigate("folders") },
                        onOpenTrash = { navController.navigate("trash") },
                    )
                }

                composable(
                    route = "editor/{noteId}",
                    arguments = listOf(navArgument("noteId") { type = NavType.StringType }),
                ) { entry ->
                    val noteId = entry.arguments?.getString("noteId").orEmpty()
                    NoteEditorScreen(
                        noteId = noteId,
                        vm = vm,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable("folders") {
                    FoldersAndTagsScreen(vm = vm, onBack = { navController.popBackStack() })
                }

                composable("trash") {
                    TrashScreen(vm = vm, onBack = { navController.popBackStack() })
                }
            }

            val sticker = unlockedSticker
            if (sticker != null) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(16.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = c.surfaceTint,
                    border = BorderStroke(1.dp, c.primary),
                    shadowElevation = 8.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "فتحت شارة جديدة: ${sticker.nameAr} (+${sticker.rarity.xpBonus} XP)",
                            style = MaterialTheme.typography.titleSmall,
                            color = c.primary,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { vm.dismissStickerBanner() }) {
                            Text("رائع", color = c.foreground)
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = currentRoute in topRoutes,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically(tween(220, easing = MoriyumiMotion.EaseOut)) { it / 2 } + fadeIn(tween(180)),
                exit = slideOutVertically(tween(160, easing = MoriyumiMotion.EaseOut)) { it / 2 } + fadeOut(tween(140)),
            ) {
                AtelierFloatingBottomBar(
                    currentRoute = currentRoute,
                    onSelect = { tab ->
                        navController.navigate(tab.route) {
                            popUpTo(MoriyumiTab.NOTES.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
        }
    }
}
