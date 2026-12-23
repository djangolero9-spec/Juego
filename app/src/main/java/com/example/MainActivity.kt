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
import com.example.vm.ConsoleTab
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

    val openEquipmentFrom: (AppScreen) -> Unit = { from ->
        previousBeforeEquipment = from
        vm.navigate(AppScreen.EQUIPMENT)
    }

    Surface(color = CrtVoid, modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (state.screen) {
                AppScreen.TITLE -> TitleScreen(
                    state = state,
                    onContinueSlot = { slotId -> vm.continueSavedRun(slotId) },
                    onDeleteSlot = vm::deleteCampaignSlot,
                    onStartNewCampaign = { alias, gender, roomName, role, betrayal ->
                        vm.startSoloRun(alias, gender, roomName, role, betrayal)
                    },
                    onHostOnline = { vm.openOnlineLobby(asHost = true) },
                    onJoinOnline = { vm.openOnlineLobby(asHost = false) },
                    onHostWifi = vm::openHostLobby,
                    onJoinWifi = vm::openJoinLobby,
                    onOpenEquipment = { openEquipmentFrom(AppScreen.TITLE) },
                    onToggleSound = vm::toggleSound,
                    onToggleVoice = vm::toggleVoice
                )

                AppScreen.EQUIPMENT -> {
                    BackHandler { vm.navigate(previousBeforeEquipment) }
                    EquipmentScreen(
                        state = state,
                        onBack = { vm.navigate(previousBeforeEquipment) },
                        onAliasChange = vm::updateAlias,
                        onGenderChange = vm::updateGender,
                        onSelectRole = vm::selectRole,
                        onSpendStat = vm::spendStat,
                        onEquipWeapon = vm::equipWeapon,
                        onUpgradeWeapon = vm::upgradeWeapon,
                        onFuseWeapon = vm::fuseWeapon,
                        onEquipArmor = vm::equipArmor,
                        onUpgradeArmor = vm::upgradeArmor,
                        onAdoptPet = vm::adoptPet,
                        onRejectPet = vm::rejectPet,
                        onRenamePet = vm::renamePet,
                        onUpgradePet = vm::upgradePet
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
                        onLobbyOptionsChange = vm::setLobbyOptions,
                        onConnectToHost = vm::connectToHost,
                        onLaunchHost = vm::launchHostMatch,
                        onEnterClient = vm::enterMatchAsClient,
                        onCreateOnlineRoom = vm::createOnlineRoom,
                        onJoinOnlineRoom = vm::joinOnlineRoom,
                        onLaunchOnlineHost = vm::launchOnlineHostMatch,
                        onOnlineAuthChanged = vm::refreshOnlineAuthState,
                        onDismissError = vm::dismissError
                    )
                }

                AppScreen.CONSOLE_GAME -> {
                    BackHandler {
                        if (state.activeTab != ConsoleTab.CONSOLA) {
                            vm.selectTab(ConsoleTab.CONSOLA)
                        } else {
                            vm.leaveAllMultiplayer()
                            vm.navigate(AppScreen.TITLE)
                        }
                    }
                    ConsoleGameScreen(
                        state = state,
                        onSelectTab = vm::selectTab,
                        onSelectDayStage = vm::setDayStage,
                        onSelectExploreTier = vm::selectExploreTier,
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
                        onNightAction = vm::takeNightAction,
                        onSurrender = vm::surrenderCampaign,
                        onOpenEquipment = { openEquipmentFrom(AppScreen.CONSOLE_GAME) },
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
                        onOpenEquipment = { openEquipmentFrom(AppScreen.GAME_OVER) },
                        onRestartNight1 = {
                            val role = state.run?.lockedRoleId ?: state.profile.roleId
                            vm.startSoloRun(chosenRole = role)
                        },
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
