package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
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
import com.example.ui.components.CinematicOverlay
import com.example.ui.screens.*
import com.example.ui.theme.CrtVoid
import com.example.ui.theme.FrecuenciaCeroTheme
import com.example.vm.AppScreen
import com.example.vm.GameUiState
import com.example.vm.GameViewModel
import com.example.vm.ShelterTab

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
    var previousScreenBeforeProfile by remember { mutableStateOf(AppScreen.TITLE) }

    LaunchedEffect(state.toast) {
        state.toast?.let { msg ->
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            vm.dismissToast()
        }
    }

    val openProfileFrom: (AppScreen) -> Unit = { from ->
        previousScreenBeforeProfile = from
        vm.navigate(AppScreen.PROFILE)
    }

    Surface(color = CrtVoid, modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (state.screen) {
                AppScreen.TITLE -> TitleScreen(
                    state = state,
                    onContinueRun = vm::continueSavedRun,
                    onPlaySolo = vm::startSoloRun,
                    onHostWifi = vm::openHostLobby,
                    onJoinWifi = vm::openJoinLobby,
                    onOpenProfile = { openProfileFrom(AppScreen.TITLE) },
                    onToggleSound = vm::toggleSound,
                    onToggleVoice = vm::toggleVoice
                )

                AppScreen.PROFILE -> {
                    BackHandler { vm.navigate(previousScreenBeforeProfile) }
                    ProfileArmoryScreen(
                        state = state,
                        onBack = { vm.navigate(previousScreenBeforeProfile) },
                        onAliasChange = vm::updateAlias,
                        onSelectRole = vm::selectRole,
                        onSelectPet = vm::selectPet,
                        onSpendStat = vm::spendStat,
                        onWeaponAction = vm::unlockOrEquipWeapon,
                        onUpgradeWeapon = vm::upgradeWeapon,
                        onGearAction = vm::unlockOrEquipGear
                    )
                }

                AppScreen.LOBBY -> {
                    BackHandler {
                        vm.leaveLan()
                        vm.navigate(AppScreen.TITLE)
                    }
                    LanLobbyScreen(
                        state = state,
                        onBack = {
                            vm.leaveLan()
                            vm.navigate(AppScreen.TITLE)
                        },
                        onLobbyOptionsChange = vm::setLobbyOptions,
                        onConnectToHost = vm::connectToHost,
                        onLaunchHost = vm::launchHostMatch,
                        onEnterClient = vm::enterMatchAsClient,
                        onDismissError = vm::dismissError
                    )
                }

                AppScreen.SHELTER -> {
                    BackHandler {
                        if (state.cinematic != null) {
                            vm.dismissCinematic()
                        } else if (state.shelterTab != ShelterTab.REFUGIO) {
                            vm.selectShelterTab(ShelterTab.REFUGIO)
                        } else {
                            vm.leaveLan()
                            vm.navigate(AppScreen.TITLE)
                        }
                    }
                    ShelterScreen(
                        state = state,
                        onSelectTab = vm::selectShelterTab,
                        onRequestAiEvent = vm::requestNextAiDayEvent,
                        onResolveChoice = vm::resolveDayChoice,
                        onUpgradeRoom = vm::upgradeRoom,
                        onRepairBarricade = vm::repairShelterBarricadeDay,
                        onStartExpedition = vm::startExpedition,
                        onStartNightBattle = vm::startNightBattle,
                        onToggleLoneWolf = { vm.toggleLoneWolfFor() },
                        onBetraySkim = { vm.betraySkimFor() },
                        onOpenProfile = { openProfileFrom(AppScreen.SHELTER) },
                        onExitToTitle = {
                            vm.leaveLan()
                            vm.navigate(AppScreen.TITLE)
                        },
                        onDismissError = vm::dismissError,
                        onDismissDawnSummary = vm::dismissDawnSummary,
                        onToggleSound = vm::toggleSound,
                        onToggleVoice = vm::toggleVoice
                    )
                }

                AppScreen.EXPEDITION -> {
                    BackHandler {
                        if (state.run?.expedition?.finished == true) {
                            vm.closeExpedition()
                        }
                    }
                    ExpeditionScreen(
                        state = state,
                        onAction = vm::takeExpeditionTurn,
                        onClose = vm::closeExpedition
                    )
                }

                AppScreen.NIGHT_BATTLE -> {
                    BackHandler {
                        if (state.cinematic != null) {
                            vm.dismissCinematic()
                        }
                    }
                    NightBattleScreen(
                        state = state,
                        onActivateSkill = { vm.activateSkill() },
                        onOrderChange = vm::setSquadOrder,
                        onRepair = vm::repairBarricadeBattle,
                        onRevive = vm::reviveAllyBattle,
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
                        onOpenProfile = { openProfileFrom(AppScreen.GAME_OVER) },
                        onRestartNight1 = vm::startSoloRun,
                        onReturnTitle = {
                            vm.leaveLan()
                            vm.navigate(AppScreen.TITLE)
                        }
                    )
                }
            }

            // Story / Dawn / Nightfall Cinematic Overlay
            state.cinematic?.let { cin ->
                CinematicOverlay(
                    cinematic = cin,
                    onContinue = vm::dismissCinematic,
                    modifier = Modifier.fillMaxSize()
                )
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
