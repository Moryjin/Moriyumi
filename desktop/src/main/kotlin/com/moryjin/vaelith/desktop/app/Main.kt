package com.moryjin.vaelith.desktop.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.moryjin.moriyumi.core.model.MoriyumiReleaseInfo
import com.moryjin.moriyumi.core.model.MoriyumiThemeMode
import com.moryjin.moriyumi.core.security.MoriyumiSecurityEngine
import com.moryjin.vaelith.desktop.state.DesktopVaultController
import com.moryjin.vaelith.desktop.state.TabsCoordinator
import com.moryjin.vaelith.desktop.storage.DesktopMarkdownMirrorService
import com.moryjin.vaelith.desktop.storage.DesktopVaultRepository
import com.moryjin.vaelith.desktop.storage.LegacyV6VaultMigrator
import com.moryjin.vaelith.desktop.storage.MigrationStatus
import com.moryjin.vaelith.desktop.storage.UnlockResult
import com.moryjin.vaelith.desktop.storage.VaelithBackupService
import com.moryjin.vaelith.desktop.storage.VaelithDesktopDatabase
import com.moryjin.vaelith.desktop.storage.VaultKeyManager
import com.moryjin.vaelith.desktop.storage.VaultStorageMode
import com.moryjin.vaelith.desktop.ui.shell.LockOverlay
import com.moryjin.vaelith.desktop.ui.shell.VaelithDesktopApp
import com.moryjin.vaelith.desktop.ui.theme.VaelithDesktopTheme
import com.moryjin.vaelith.desktop.ui.theme.VaelithGlassBackdrop
import com.moryjin.vaelith.desktop.ui.theme.VaelithGlassCard
import com.moryjin.vaelith.desktop.ui.theme.VaelithPrimaryButton
import com.moryjin.vaelith.desktop.win32.DwmWindowEffects
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.awt.Dimension
import java.nio.file.Files
import java.nio.file.Path

private data class VaultLaunchConfig(
    val vaultDir: Path,
    val mode: VaultStorageMode,
)

private sealed interface VaultAppSession {
    data class Locked(val errorMessage: String? = null) : VaultAppSession
    data class Unlocked(
        val db: VaelithDesktopDatabase,
        val repo: DesktopVaultRepository,
        val scope: CoroutineScope,
        val controller: DesktopVaultController,
    ) : VaultAppSession
    data class FatalError(val message: String) : VaultAppSession
}

private fun resolveVaultLaunchConfig(): VaultLaunchConfig {
    val userDir = Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize()
    val portableFlag = userDir.resolve("portable.flag")
    if (Files.isRegularFile(portableFlag)) {
        return VaultLaunchConfig(
            vaultDir = userDir.resolve("VaelithData"),
            mode = VaultStorageMode.PORTABLE,
        )
    }

    val appData = System.getenv("APPDATA")?.takeIf { it.isNotBlank() }
    val standardDir = if (appData != null) {
        Path.of(appData).resolve("Vaelith")
    } else {
        Path.of(System.getProperty("user.home")).resolve(".vaelith")
    }
    return VaultLaunchConfig(
        vaultDir = standardDir.toAbsolutePath().normalize(),
        mode = VaultStorageMode.STANDARD,
    )
}

private fun openUnlockedSession(
    config: VaultLaunchConfig,
    keyManager: VaultKeyManager,
    success: UnlockResult.Success,
): VaultAppSession {
    val dbPath = config.vaultDir.resolve("vaelith.db")
    return try {
        val db = VaelithDesktopDatabase(dbPath, success.dbKeyHex)
        val repo = DesktopVaultRepository(config.vaultDir, db, success.secretNoteKey)
        val backupService = VaelithBackupService(repo, keyManager)
        val mirrorService = DesktopMarkdownMirrorService(repo)
        val tabs = TabsCoordinator()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val controller = DesktopVaultController(
            repo = repo,
            backupService = backupService,
            mirrorService = mirrorService,
            tabs = tabs,
            storageMode = config.mode,
            scope = scope,
        )

        // Safe legacy v6 auto-migration check (never modifies source file, skips if vault non-empty)
        scope.launch(Dispatchers.IO) {
            runCatching {
                if (repo.activeSummaries.value.isEmpty()) {
                    val migrator = LegacyV6VaultMigrator()
                    val legacyFiles = migrator.detectLegacyVaults()
                    for (legacyFile in legacyFiles) {
                        val report = migrator.migrateIfNeeded(legacyFile, repo)
                        if (report.status == MigrationStatus.MIGRATED) {
                            controller.postStatusMessage("تم ترحيل ${report.migratedNotes} ملاحظة من خزنة قديمة بأمان")
                            break
                        }
                    }
                }
            }
        }

        VaultAppSession.Unlocked(
            db = db,
            repo = repo,
            scope = scope,
            controller = controller,
        )
    } catch (t: Throwable) {
        VaultAppSession.FatalError(
            "تعذّر فتح قاعدة البيانات المشفّرة: ${t.message ?: t::class.simpleName}",
        )
    } finally {
        MoriyumiSecurityEngine.wipe(success.secretNoteKey)
    }
}

private fun closeSessionCleanly(session: VaultAppSession) {
    if (session is VaultAppSession.Unlocked) {
        runCatching {
            runBlocking { session.controller.flushPendingSave() }
        }
        runCatching { session.scope.cancel() }
        runCatching { session.repo.close() }
    }
}

fun main() = application {
    val config = remember { resolveVaultLaunchConfig() }
    val keyManager = remember(config) { VaultKeyManager(config.vaultDir, config.mode) }
    var session by remember {
        mutableStateOf<VaultAppSession>(
            when (val initial = keyManager.unlockOrInitialize(pin = null)) {
                is UnlockResult.Success -> openUnlockedSession(config, keyManager, initial)
                UnlockResult.PinRequired -> VaultAppSession.Locked()
                UnlockResult.InvalidPin -> VaultAppSession.Locked("رمز PIN غير صالح")
                is UnlockResult.CorruptedKeyFile -> VaultAppSession.FatalError(
                    "تعذّر قراءة ملف مفتاح الخزنة (لم يتم المساس بقاعدة البيانات): ${initial.reason}",
                )
            },
        )
    }

    val windowState = rememberWindowState(
        width = 1360.dp,
        height = 860.dp,
        position = WindowPosition(Alignment.Center),
    )

    fun exitAppCleanly() {
        closeSessionCleanly(session)
        exitApplication()
    }

    Window(
        onCloseRequest = ::exitAppCleanly,
        state = windowState,
        title = MoriyumiReleaseInfo.DISPLAY_TAG_FULL,
        undecorated = true,
        resizable = true,
    ) {
        LaunchedEffect(window) {
            window.minimumSize = Dimension(960, 620)
            DwmWindowEffects.applyWindowsBackdrop(window, isDark = true)
        }

        DisposableEffect(Unit) {
            onDispose {
                closeSessionCleanly(session)
            }
        }

        when (val active = session) {
            is VaultAppSession.Unlocked -> {
                VaelithDesktopApp(
                    controller = active.controller,
                    windowScope = this,
                    isMaximized = windowState.placement == WindowPlacement.Maximized,
                    onMinimize = { windowState.isMinimized = true },
                    onToggleMaximize = {
                        windowState.placement = if (windowState.placement == WindowPlacement.Maximized) {
                            WindowPlacement.Floating
                        } else {
                            WindowPlacement.Maximized
                        }
                    },
                    onCloseRequest = ::exitAppCleanly,
                    onLockNow = {
                        val keyState = keyManager.inspectState()
                        if (keyState.pinRequired) {
                            closeSessionCleanly(active)
                            session = VaultAppSession.Locked()
                        } else {
                            active.controller.postStatusMessage("فعّل رمز PIN من الإعدادات لتفعيل القفل الفوري")
                        }
                    },
                )
            }
            is VaultAppSession.Locked -> {
                VaelithDesktopTheme(mode = MoriyumiThemeMode.MORI_GLASS) {
                    LockOverlay(
                        isPortableMode = config.mode == VaultStorageMode.PORTABLE,
                        errorMessage = active.errorMessage,
                        onUnlock = { enteredPin ->
                            when (val res = keyManager.unlockOrInitialize(pin = enteredPin)) {
                                is UnlockResult.Success -> {
                                    session = openUnlockedSession(config, keyManager, res)
                                }
                                UnlockResult.InvalidPin -> {
                                    session = VaultAppSession.Locked("رمز PIN غير صحيح — حاول مرة أخرى")
                                }
                                UnlockResult.PinRequired -> {
                                    session = VaultAppSession.Locked("يرجى إدخال رمز PIN للخزنة")
                                }
                                is UnlockResult.CorruptedKeyFile -> {
                                    session = VaultAppSession.FatalError(
                                        "ملف مفتاح الخزنة تالف (لم يتم المساس ببياناتك): ${res.reason}",
                                    )
                                }
                            }
                        },
                    )
                }
            }
            is VaultAppSession.FatalError -> {
                VaultFatalErrorScreen(
                    message = active.message,
                    onExit = ::exitAppCleanly,
                )
            }
        }
    }
}

@Composable
private fun VaultFatalErrorScreen(
    message: String,
    onExit: () -> Unit,
) {
    VaelithDesktopTheme(mode = MoriyumiThemeMode.MORI_GLASS) {
        val c = VaelithDesktopTheme.colors
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            VaelithGlassBackdrop()
            VaelithGlassCard(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .padding(24.dp),
                containerColor = c.surfaceElevated,
                contentPadding = PaddingValues(28.dp),
            ) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = c.error,
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "تنبيه أمان الخزنة",
                    style = MaterialTheme.typography.titleLarge,
                    color = c.foreground,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(20.dp))
                VaelithPrimaryButton(
                    text = "إغلاق التطبيق بأمان",
                    onClick = onExit,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
