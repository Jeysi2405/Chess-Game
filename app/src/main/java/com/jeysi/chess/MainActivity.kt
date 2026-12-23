package com.jeysi.chess

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jeysi.chess.model.BoardTheme
import com.jeysi.chess.ui.screens.GameScreen
import com.jeysi.chess.ui.screens.HomeScreen
import com.jeysi.chess.ui.screens.MultiplayerLobbyScreen
import com.jeysi.chess.ui.screens.ThemeSwatchCard
import com.jeysi.chess.ui.theme.AndroidChessTheme
import com.jeysi.chess.updater.GitHubUpdater
import com.jeysi.chess.updater.UpdateState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AndroidChessTheme {
                ChessAppRoot()
            }
        }
    }
}

@Composable
private fun ChessAppRoot(vm: ChessViewModel = viewModel()) {
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    var showSettingsDialog by remember { mutableStateOf(false) }

    when (uiState.screen) {
        AppScreen.HOME -> HomeScreen(
            uiState = uiState,
            onSelectMode = vm::setGameMode,
            onSelectColor = vm::setPlayerColor,
            onSelectDifficulty = vm::setAiDifficulty,
            onSelectTimeControl = vm::setTimeControl,
            onSelectTheme = vm::setBoardTheme,
            onStartLocalGame = vm::startLocalGame,
            onOpenMultiplayerLobby = vm::openMultiplayerLobby,
            onOpenSettings = { showSettingsDialog = true },
            onCheckUpdates = { vm.checkForUpdates(silentIfUpToDate = false) }
        )

        AppScreen.MULTIPLAYER_LOBBY -> MultiplayerLobbyScreen(
            uiState = uiState,
            multiplayer = vm.multiplayer,
            onSwitchTransport = vm::openMultiplayerLobby,
            onPlayerNameChange = vm::setLocalPlayerName,
            onSelectHostColor = vm::setPlayerColor,
            onHostWifi = vm::hostWifiMatch,
            onJoinWifi = vm::joinWifiMatch,
            onHostBluetooth = vm::hostBluetoothMatch,
            onJoinBluetooth = vm::joinBluetoothMatch,
            onCancelConnection = vm::cancelMultiplayerConnection,
            onBack = vm::navigateHome
        )

        AppScreen.GAME -> GameScreen(
            uiState = uiState,
            onSquareTap = vm::onSquareTap,
            onDragMove = vm::onDragMove,
            onConfirmPromotion = vm::confirmPromotion,
            onCancelPromotion = vm::cancelPromotion,
            onRequestHint = vm::requestHint,
            onRequestUndo = vm::requestUndo,
            onRespondUndo = vm::respondUndoRequest,
            onOfferDraw = vm::offerOrAgreeDraw,
            onRespondDraw = vm::respondDrawOffer,
            onResign = vm::resignGame,
            onRematch = vm::requestRematch,
            onRespondRematch = vm::respondRematchRequest,
            onFlipBoard = vm::flipBoard,
            onOpenSettings = { showSettingsDialog = true },
            onGetPgn = vm::currentPgn,
            onBackHome = vm::navigateHome
        )
    }

    if (showSettingsDialog) {
        SettingsDialog(
            uiState = uiState,
            onSelectTheme = vm::setBoardTheme,
            onToggleCoordinates = vm::setShowCoordinates,
            onToggleLegalHints = vm::setShowLegalHints,
            onCheckUpdates = {
                showSettingsDialog = false
                vm.checkForUpdates(silentIfUpToDate = false)
            },
            onDismiss = { showSettingsDialog = false }
        )
    }

    UpdateDialogHost(
        updateState = uiState.updateState,
        onDownload = vm::downloadUpdate,
        onDismiss = vm::dismissUpdateState
    )
}

@Composable
private fun SettingsDialog(
    uiState: ChessUiState,
    onSelectTheme: (BoardTheme) -> Unit,
    onToggleCoordinates: (Boolean) -> Unit,
    onToggleLegalHints: (Boolean) -> Unit,
    onCheckUpdates: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Board Theme",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BoardTheme.entries.forEach { theme ->
                        ThemeSwatchCard(
                            theme = theme,
                            selected = uiState.boardTheme == theme,
                            onClick = { onSelectTheme(theme) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Show Board Coordinates", modifier = Modifier.weight(1f))
                    Switch(
                        checked = uiState.showCoordinates,
                        onCheckedChange = onToggleCoordinates
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Highlight Legal Moves", modifier = Modifier.weight(1f))
                    Switch(
                        checked = uiState.showLegalHints,
                        onCheckedChange = onToggleLegalHints
                    )
                }

                HorizontalDivider()

                OutlinedButton(
                    onClick = onCheckUpdates,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Check for Updates (v${BuildConfig.VERSION_NAME})")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
private fun UpdateDialogHost(
    updateState: UpdateState,
    onDownload: (com.jeysi.chess.updater.ReleaseInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    when (updateState) {
        UpdateState.Idle -> Unit

        UpdateState.Checking -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Checking for Updates") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Checking GitHub Releases for a newer version...")
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {
                    TextButton(onClick = onDismiss) { Text("Hide") }
                }
            )
        }

        is UpdateState.UpToDate -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("You're Up to Date") },
                text = { Text("Chess v${updateState.currentVersion} is the latest version.") },
                confirmButton = {
                    TextButton(onClick = onDismiss) { Text("OK") }
                }
            )
        }

        is UpdateState.UpdateAvailable -> {
            val rel = updateState.release
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Update Available: ${rel.tagName}") },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "What's new:",
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(rel.releaseNotes)
                    }
                },
                confirmButton = {
                    if (rel.apkDownloadUrl != null) {
                        Button(onClick = { onDownload(rel) }) { Text("Download & Install") }
                    } else {
                        Button(
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(rel.htmlUrl))
                                context.startActivity(intent)
                                onDismiss()
                            }
                        ) { Text("Open Release") }
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) { Text("Later") }
                }
            )
        }

        is UpdateState.Downloading -> {
            AlertDialog(
                onDismissRequest = {},
                title = { Text("Downloading ${updateState.release.tagName}") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("${updateState.progressPercent}% downloaded")
                        LinearProgressIndicator(
                            progress = { updateState.progressPercent / 100f },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {}
            )
        }

        is UpdateState.ReadyToInstall -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Update Ready") },
                text = {
                    Text("Version ${updateState.release.versionName} has been downloaded. Tap Install to upgrade.")
                },
                confirmButton = {
                    Button(
                        onClick = {
                            GitHubUpdater.launchApkInstaller(context, updateState.apkFile)
                        }
                    ) { Text("Install APK") }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) { Text("Close") }
                }
            )
        }

        is UpdateState.Error -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Update Check") },
                text = { Text(updateState.message) },
                confirmButton = {
                    TextButton(onClick = onDismiss) { Text("OK") }
                }
            )
        }
    }
}
