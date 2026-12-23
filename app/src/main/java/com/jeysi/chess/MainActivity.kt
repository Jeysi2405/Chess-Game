package com.jeysi.chess

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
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
    var showSettingsSheet by remember { mutableStateOf(false) }

    when (uiState.screen) {
        AppScreen.HOME -> HomeScreen(
            uiState = uiState,
            onSelectMode = vm::setGameMode,
            onSelectColor = vm::setPlayerColor,
            onSelectDifficulty = vm::setAiDifficulty,
            onSelectTimeControl = vm::setTimeControl,
            onStartLocalGame = vm::startLocalGame,
            onOpenMultiplayerLobby = vm::openMultiplayerLobby,
            onOpenSettings = { showSettingsSheet = true }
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
            onOpenSettings = { showSettingsSheet = true },
            onGetPgn = vm::currentPgn,
            onBackHome = vm::navigateHome
        )
    }

    if (showSettingsSheet) {
        SettingsBottomSheet(
            uiState = uiState,
            onSelectTheme = vm::setBoardTheme,
            onToggleCoordinates = vm::setShowCoordinates,
            onToggleLegalHints = vm::setShowLegalHints,
            onCheckUpdates = {
                showSettingsSheet = false
                vm.checkForUpdates(silentIfUpToDate = false)
            },
            onDismiss = { showSettingsSheet = false }
        )
    }

    UpdateDialogHost(
        updateState = uiState.updateState,
        onDownload = vm::downloadUpdate,
        onDismiss = vm::dismissUpdateState
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsBottomSheet(
    uiState: ChessUiState,
    onSelectTheme: (BoardTheme) -> Unit,
    onToggleCoordinates: (Boolean) -> Unit,
    onToggleLegalHints: (Boolean) -> Unit,
    onCheckUpdates: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.titleLarge
            )

            Spacer(Modifier.height(18.dp))

            Text(
                text = "BOARD THEME",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = 1.sp
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BoardTheme.entries.forEach { theme ->
                    ThemeSwatchCard(
                        theme = theme,
                        selected = uiState.boardTheme == theme,
                        onClick = { onSelectTheme(theme) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Coordinates",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = uiState.showCoordinates,
                    onCheckedChange = onToggleCoordinates
                )
            }

            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Legal Move Dots",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = uiState.showLegalHints,
                    onCheckedChange = onToggleLegalHints
                )
            }

            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onCheckUpdates)
                    .padding(vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Check for Updates",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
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
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text("Checking for Updates") },
                text = {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                },
                confirmButton = {
                    TextButton(onClick = onDismiss, shape = CircleShape) { Text("Hide") }
                }
            )
        }

        is UpdateState.UpToDate -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text("Up to Date") },
                text = { Text("Chess v${updateState.currentVersion} is the latest version.") },
                confirmButton = {
                    TextButton(onClick = onDismiss, shape = CircleShape) { Text("OK") }
                }
            )
        }

        is UpdateState.UpdateAvailable -> {
            val rel = updateState.release
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text("Update ${rel.tagName}") },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(rel.releaseNotes)
                    }
                },
                confirmButton = {
                    if (rel.apkDownloadUrl != null) {
                        Button(shape = CircleShape, onClick = { onDownload(rel) }) { Text("Update") }
                    } else {
                        Button(
                            shape = CircleShape,
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(rel.htmlUrl))
                                context.startActivity(intent)
                                onDismiss()
                            }
                        ) { Text("Open Release") }
                    }
                },
                dismissButton = {
                    TextButton(shape = CircleShape, onClick = onDismiss) { Text("Later") }
                }
            )
        }

        is UpdateState.Downloading -> {
            AlertDialog(
                onDismissRequest = {},
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text("Downloading ${updateState.release.tagName}") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("${updateState.progressPercent}%")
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
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text("Ready to Install") },
                text = {
                    Text("Version ${updateState.release.versionName} is downloaded.")
                },
                confirmButton = {
                    Button(
                        shape = CircleShape,
                        onClick = {
                            GitHubUpdater.launchApkInstaller(context, updateState.apkFile)
                        }
                    ) { Text("Install") }
                },
                dismissButton = {
                    TextButton(shape = CircleShape, onClick = onDismiss) { Text("Close") }
                }
            )
        }

        is UpdateState.Error -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text("Update Check") },
                text = { Text(updateState.message) },
                confirmButton = {
                    TextButton(onClick = onDismiss, shape = CircleShape) { Text("OK") }
                }
            )
        }
    }
}
