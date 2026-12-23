package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.*
import com.example.ui.theme.CrtVoid
import com.example.ui.theme.FrecuenciaCeroTheme
import com.example.vm.AppScreen
import com.example.vm.FloatingPanel
import com.example.vm.GameUiState
import com.example.vm.GameViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // REQUIRED: Configure Firebase App Check with launch intent before setContent/ViewModels.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            FrecuenciaCeroTheme {
                val vm: GameViewModel = viewModel()
                val state by vm.uiState.collectAsStateWithLifecycle()
                FrecuenciaCeroApp(state = state, vm = vm)
            }
        }
    }
}

@Composable
private fun FrecuenciaCeroApp(
    state: GameUiState,
    vm: GameViewModel
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var previousBeforeEquipment by remember { mutableStateOf(AppScreen.TITLE) }

    LaunchedEffect(state.toast) {
        state.toast?.let { msg ->
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            vm.dismissToast()
        }
    }

    val openEquipmentFrom: (AppScreen, Int) -> Unit = { from, tab ->
        previousBeforeEquipment = from
        vm.openEquipment(tab)
    }

    Surface(color = CrtVoid, modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (state.screen) {
                AppScreen.TITLE -> TitleScreen(
                    state = state,
                    onContinueSlot = { slotId -> vm.continueSavedRun(slotId) },
                    onDeleteSlot = vm::deleteCampaignSlot,
                    onStartNewCampaign = { roomName -> vm.startSoloRun(roomName) },
                    onHostWifi = vm::openHostLobby,
                    onJoinWifi = vm::openJoinLobby,
                    onReconnectWifi = vm::reconnectLastLan,
                    onOpenEquipment = { openEquipmentFrom(AppScreen.TITLE, 0) },
                    onOpenOptions = vm::openOptions,
                    onCloseOptions = vm::closeOptions,
                    onOpenCreateProfile = vm::openCreateProfileDialog,
                    onCloseCreateProfile = vm::closeCreateProfileDialog,
                    onCreateProfile = vm::createProfileInSlot,
                    onSwitchProfile = vm::switchProfileSlot,
                    onDeleteProfile = vm::deleteProfileSlot,
                    onToggleSound = vm::toggleSound,
                    onToggleMusic = vm::toggleMusic,
                    onToggleVoice = vm::toggleVoice,
                    onSetGraphicsQuality = vm::setGraphicsQuality
                )

                AppScreen.EQUIPMENT -> {
                    BackHandler { vm.navigate(previousBeforeEquipment) }
                    EquipmentScreen(
                        state = state,
                        onBack = { vm.navigate(previousBeforeEquipment) },
                        onSpendStat = vm::spendStat,
                        onEquipWeapon = vm::equipWeapon,
                        onUpgradeWeapon = vm::upgradeWeapon,
                        onRecycleWeapon = vm::recycleWeapon,
                        onFuseWeapon = vm::fuseWeapon,
                        onEquipArmor = vm::equipArmor,
                        onUpgradeArmor = vm::upgradeArmor,
                        onRecycleArmor = vm::recycleArmor,
                        onAdoptPet = vm::adoptPet,
                        onRejectPet = vm::rejectPet,
                        onUpgradePet = vm::upgradePet,
                        onSelectActivePet = vm::selectActivePet,
                        onFusePet = vm::fusePet,
                        initialTab = state.equipmentInitialTab
                    )
                }

                AppScreen.LOBBY -> {
                    BackHandler {
                        vm.leaveAllMultiplayer()
                        vm.navigate(AppScreen.TITLE)
                    }
                    LanLobbyScreen(
                        state = state,
                        onBack = {
                            vm.leaveAllMultiplayer()
                            vm.navigate(AppScreen.TITLE)
                        },
                        onLobbyRoomNameChange = { vm.setLobbyOptions(it) },
                        onRefreshScan = vm::refreshLanDiscovery,
                        onConnectToHost = vm::connectToHost,
                        onReconnectLast = vm::reconnectLastLan,
                        onLaunchHost = vm::launchHostMatch,
                        onEnterClient = vm::enterMatchAsClient,
                        onDismissError = vm::dismissError
                    )
                }

                AppScreen.CONSOLE_GAME -> {
                    BackHandler {
                        if (state.openPanel != FloatingPanel.NONE) {
                            vm.closeFloatingPanel()
                        } else {
                            vm.leaveAllMultiplayer()
                            vm.navigate(AppScreen.TITLE)
                        }
                    }
                    ConsoleGameScreen(
                        state = state,
                        onOpenPanel = vm::setFloatingPanel,
                        onClosePanel = vm::closeFloatingPanel,
                        onSelectExploreTier = vm::selectExploreTier,
                        onResetExploreTier = vm::resetExploreTierPick,
                        onDismissPrologue = vm::dismissPrologue,
                        onSkipTypewriter = vm::skipTypewriter,
                        onRequestAiEvent = vm::requestTurnAiEvent,
                        onResolveEventChoice = vm::resolveDayEventChoice,
                        onUpgradeRoom = vm::upgradeRoom,
                        onRepairBarricade = vm::repairBarricade,
                        onRestInBunker = vm::restInBunker,
                        onGuardBunker = vm::guardBunker,
                        onUseItem = vm::useItem,
                        onRequestItem = vm::requestItemFromTeammates,
                        onRespondRequest = vm::respondToRequest,
                        onExploreSolo = vm::exploreSolo,
                        onInviteGroupExpedition = vm::inviteGroupExpedition,
                        onEndTurn = vm::endTurn,
                        onCombatAction = vm::takeCombatAction,
                        onRetreatExpedition = vm::retreatExpedition,
                        onSurrender = vm::surrenderCampaign,
                        onOpenEquipment = { openEquipmentFrom(AppScreen.CONSOLE_GAME, 0) },
                        onOpenPets = { openEquipmentFrom(AppScreen.CONSOLE_GAME, 2) },
                        onExitToTitle = {
                            vm.leaveAllMultiplayer()
                            vm.navigate(AppScreen.TITLE)
                        },
                        onDismissError = vm::dismissError,
                        onToggleSound = vm::toggleSound,
                        onToggleVoice = vm::toggleVoice
                    )
                }

                AppScreen.GAME_OVER -> {
                    BackHandler {
                        vm.leaveLan()
                        vm.navigate(AppScreen.TITLE)
                    }
                    GameOverScreen(
                        state = state,
                        onOpenEquipment = { openEquipmentFrom(AppScreen.GAME_OVER, 0) },
                        onRestartNight1 = { vm.startSoloRun() },
                        onReturnTitle = {
                            vm.leaveLan()
                            vm.navigate(AppScreen.TITLE)
                        }
                    )
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 12.dp)
            )
        }
    }
}
