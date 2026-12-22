package com.example.vm

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.StoryDirectorAi
import com.example.audio.SfxType
import com.example.audio.VoiceAndSfxEngine
import com.example.data.*
import com.example.net.LanClient
import com.example.net.LanHostServer
import com.example.net.LanProtocol
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.roundToInt

enum class AppScreen {
    TITLE, PROFILE, LOBBY, SHELTER, EXPEDITION, NIGHT_BATTLE, GAME_OVER
}

enum class ShelterTab(val label: String) {
    REFUGIO("Refugio"),
    EXPEDICION("Salir"),
    ESCUADRON("Grupo")
}

enum class NetMode {
    SOLO, HOST, CLIENT
}

data class CinematicState(
    val title: String,
    val subtitle: String,
    val text: String,
    val backdropId: String,
    val speakerRole: RoleId,
    val speakerName: String,
    val isNightfall: Boolean
)

data class GameUiState(
    val screen: AppScreen = AppScreen.TITLE,
    val shelterTab: ShelterTab = ShelterTab.REFUGIO,
    val netMode: NetMode = NetMode.SOLO,
    val profile: PlayerProfileState = PlayerProfileState(),
    val run: RunSnapshot? = null,
    val savedRunSummary: SavedRunEntity? = null,
    val discoveredRooms: List<DiscoveredRoom> = emptyList(),
    val hostIp: String = "127.0.0.1",
    val hostPort: Int = LanProtocol.DEFAULT_PORT,
    val connectedCount: Int = 1,
    val lobbyRoomName: String = "Refugio-86",
    val lobbyBetrayalEnabled: Boolean = true,
    val clientConnecting: Boolean = false,
    val clientConnected: Boolean = false,
    val isAiLoading: Boolean = false,
    val aiStatus: String = "",
    val errorBanner: String? = null,
    val toast: String? = null,
    val cinematic: CinematicState? = null,
    val dawnSummaryVisible: Boolean = false,
    val soundEnabled: Boolean = true,
    val voiceEnabled: Boolean = true
)

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val db = GameDatabase.getInstance(application)
    private val repo = GameRepository(db.gameDao())
    private val storyAi = StoryDirectorAi()
    val audio = VoiceAndSfxEngine(application)

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var battleLoopJob: Job? = null

    private val hostServer = LanHostServer(
        context = application,
        onPacket = { pid, pkt -> handleHostPacket(pid, pkt) },
        onCountChanged = { count -> _uiState.update { it.copy(connectedCount = count) } },
        onError = { err -> _uiState.update { it.copy(errorBanner = err) } }
    )

    private val lanClient = LanClient(
        context = application,
        onRunReceived = { snap -> handleClientRunSnapshot(snap) },
        onStatusText = { status -> _uiState.update { it.copy(aiStatus = status, isAiLoading = status.isNotBlank()) } },
        onConnectionChanged = { ok, err ->
            _uiState.update { it.copy(clientConnected = ok, clientConnecting = false, errorBanner = err ?: it.errorBanner) }
        }
    )

    init {
        viewModelScope.launch {
            val loaded = repo.loadOrCreateProfile()
            _uiState.update { it.copy(profile = loaded) }
        }
        viewModelScope.launch {
            repo.latestRunSummaryFlow.collect { sum -> _uiState.update { it.copy(savedRunSummary = sum) } }
        }
        viewModelScope.launch {
            lanClient.discoveredRooms.collect { rooms -> _uiState.update { it.copy(discoveredRooms = rooms) } }
        }
    }

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        audio.soundEnabled = next
        _uiState.update { it.copy(soundEnabled = next) }
    }

    fun toggleVoice() {
        val next = !_uiState.value.voiceEnabled
        audio.voiceEnabled = next
        _uiState.update { it.copy(voiceEnabled = next) }
    }

    fun navigate(screen: AppScreen) {
        audio.playSfx(SfxType.CLICK)
        _uiState.update { it.copy(screen = screen, errorBanner = null) }
    }

    fun selectShelterTab(tab: ShelterTab) {
        audio.playSfx(SfxType.CLICK)
        _uiState.update { it.copy(shelterTab = tab) }
    }

    fun dismissToast() = _uiState.update { it.copy(toast = null) }
    fun dismissError() = _uiState.update { it.copy(errorBanner = null) }
    fun dismissDawnSummary() = _uiState.update { it.copy(dawnSummaryVisible = false) }
    fun dismissCinematic() = _uiState.update { it.copy(cinematic = null) }

    // --- Profile & Persistent Progression ---
    fun updateAlias(alias: String) = updateProfile { it.copy(alias = alias.take(18)) }
    fun selectRole(role: RoleId) {
        audio.playSfx(SfxType.CLICK)
        audio.speakCharacter(role, role.nightLine, force = true)
        updateProfile { ProfileProgression.selectRole(it, role) }
    }
    fun selectPet(pet: PetId) {
        audio.playSfx(SfxType.CLICK)
        updateProfile { it.copy(petId = pet) }
    }
    fun spendStat(key: StatKey) {
        audio.playSfx(SfxType.LEVEL_UP)
        updateProfile { ProfileProgression.spendStatPoint(it, key) }
    }
    fun unlockOrEquipWeapon(weaponId: String) {
        val (updated, msg) = ProfileProgression.unlockOrEquipWeapon(_uiState.value.profile, weaponId)
        audio.playSfx(SfxType.CLICK)
        saveAndSyncProfile(updated)
        _uiState.update { it.copy(toast = msg) }
    }
    fun upgradeWeapon(weaponId: String) {
        val (updated, msg) = ProfileProgression.upgradeWeapon(_uiState.value.profile, weaponId)
        audio.playSfx(SfxType.REPAIR)
        saveAndSyncProfile(updated)
        _uiState.update { it.copy(toast = msg) }
    }
    fun unlockOrEquipGear(gearId: String) {
        val (updated, msg) = ProfileProgression.unlockOrEquipGear(_uiState.value.profile, gearId)
        audio.playSfx(SfxType.CLICK)
        saveAndSyncProfile(updated)
        _uiState.update { it.copy(toast = msg) }
    }

    private fun updateProfile(transform: (PlayerProfileState) -> PlayerProfileState) {
        saveAndSyncProfile(transform(_uiState.value.profile))
    }

    private fun saveAndSyncProfile(updated: PlayerProfileState) {
        _uiState.update { state ->
            val updatedRun = state.run?.let { run ->
                val me = GameCatalog.buildFighterFromProfile(updated, isHost = state.netMode != NetMode.CLIENT)
                run.copy(fighters = run.fighters.map { if (it.id == updated.playerId) me else it })
            }
            state.copy(profile = updated, run = updatedRun)
        }
        viewModelScope.launch { repo.saveProfile(updated) }
    }

    // --- Starting / Continuing Runs ---
    fun startSoloRun() {
        leaveLan()
        val profile = _uiState.value.profile
        val run = buildNewRun(
            roomName = profile.alias.ifBlank { "Refugio-86" },
            isMultiplayer = false,
            betrayalEnabled = true,
            humans = listOf(GameCatalog.buildFighterFromProfile(profile, isHost = true))
        )
        val newProf = profile.copy(totalRuns = profile.totalRuns + 1)
        saveAndSyncProfile(newProf)
        _uiState.update {
            it.copy(
                netMode = NetMode.SOLO,
                run = run,
                screen = AppScreen.SHELTER,
                shelterTab = ShelterTab.REFUGIO,
                cinematic = CinematicState(
                    title = "NOCHE 1 / 50 · EL APAGÓN DE NEÓN",
                    subtitle = GameCatalog.chapterTitle(1),
                    text = GameCatalog.storySnippetForNight(1),
                    backdropId = "title",
                    speakerRole = profile.roleId,
                    speakerName = profile.alias,
                    isNightfall = false
                )
            )
        }
        audio.speakCharacter(profile.roleId, profile.roleId.nightLine, force = true)
        viewModelScope.launch { repo.saveRun(run) }
    }

    fun continueSavedRun() {
        viewModelScope.launch {
            val saved = repo.loadLatestRun() ?: return@launch
            val profile = _uiState.value.profile
            val me = GameCatalog.buildFighterFromProfile(profile, isHost = true)
            val fixed = saved.copy(
                fighters = saved.fighters.map { if (it.isHost) me else it },
                battle = saved.battle.copy(active = false, finished = false)
            )
            _uiState.update {
                it.copy(
                    netMode = NetMode.SOLO,
                    run = fixed,
                    screen = if (fixed.runEnded) AppScreen.GAME_OVER else AppScreen.SHELTER,
                    shelterTab = ShelterTab.REFUGIO
                )
            }
        }
    }

    private fun buildNewRun(
        roomName: String,
        isMultiplayer: Boolean,
        betrayalEnabled: Boolean,
        humans: List<SquadFighterState>
    ): RunSnapshot {
        val exclude = humans.map { it.roleId }.toSet()
        val npcCount = (4 - humans.size).coerceAtLeast(if (isMultiplayer) 0 else 2).coerceAtMost(3)
        val allFighters = humans + GameCatalog.buildNpcAllies(exclude, npcCount, nightScale = 1)
        val hasMech = allFighters.any { it.roleId == RoleId.MECANICO }
        val maxBarr = 220 + if (hasMech) 45 else 0
        return RunSnapshot(
            sessionId = UUID.randomUUID().toString(),
            roomName = roomName,
            isMultiplayer = isMultiplayer,
            betrayalEnabled = betrayalEnabled,
            nightNumber = 1,
            weather = GameCatalog.weatherForNight(1),
            barricadeHp = maxBarr,
            barricadeMaxHp = maxBarr,
            rooms = GameCatalog.initialRooms(),
            fighters = allFighters,
            chronicle = listOf("Noche 1: ${GameCatalog.storySnippetForNight(1)}")
        )
    }

    // --- LAN Wi-Fi Hosting & Joining ---
    fun setLobbyOptions(roomName: String? = null, betrayal: Boolean? = null) {
        _uiState.update {
            it.copy(
                lobbyRoomName = roomName?.take(20) ?: it.lobbyRoomName,
                lobbyBetrayalEnabled = betrayal ?: it.lobbyBetrayalEnabled
            )
        }
    }

    fun openHostLobby() {
        leaveLan()
        val prof = _uiState.value.profile
        val draft = buildNewRun(
            roomName = _uiState.value.lobbyRoomName,
            isMultiplayer = true,
            betrayalEnabled = _uiState.value.lobbyBetrayalEnabled,
            humans = listOf(GameCatalog.buildFighterFromProfile(prof, isHost = true))
        )
        hostServer.start(draft.roomName)
        _uiState.update {
            it.copy(
                netMode = NetMode.HOST,
                run = draft,
                hostIp = LanProtocol.getLocalIpv4Address(),
                hostPort = hostServer.boundPort,
                connectedCount = 1,
                screen = AppScreen.LOBBY
            )
        }
        viewModelScope.launch {
            delay(260)
            _uiState.update { it.copy(hostIp = LanProtocol.getLocalIpv4Address(), hostPort = hostServer.boundPort) }
        }
    }

    fun openJoinLobby() {
        leaveLan()
        lanClient.startDiscovery()
        _uiState.update { it.copy(netMode = NetMode.CLIENT, screen = AppScreen.LOBBY, clientConnected = false) }
    }

    fun connectToHost(ip: String, port: Int) {
        val prof = _uiState.value.profile
        val f = GameCatalog.buildFighterFromProfile(prof, isHost = false)
        _uiState.update { it.copy(clientConnecting = true, errorBanner = null) }
        lanClient.connect(
            ip, port,
            LanJoinPayload(
                playerId = prof.playerId, name = f.name, roleId = f.roleId, petId = f.petId,
                level = f.level, maxHp = f.maxHp, attack = f.attack, defense = f.defense,
                critChance = f.critChance, attackSpeed = f.attackSpeed, weaponName = f.weaponName,
                weaponLevel = f.weaponLevel, isShotgun = f.isShotgun
            )
        )
    }

    fun launchHostMatch() {
        val run = _uiState.value.run ?: return
        val updated = run.copy(roomName = _uiState.value.lobbyRoomName, betrayalEnabled = _uiState.value.lobbyBetrayalEnabled)
        commitRun(updated)
        _uiState.update {
            it.copy(
                screen = AppScreen.SHELTER,
                cinematic = CinematicState(
                    title = "NOCHE 1 / 50 · ${updated.roomName.uppercase()}",
                    subtitle = GameCatalog.chapterTitle(1),
                    text = GameCatalog.storySnippetForNight(1),
                    backdropId = "title",
                    speakerRole = _uiState.value.profile.roleId,
                    speakerName = _uiState.value.profile.alias,
                    isNightfall = false
                )
            )
        }
    }

    fun enterMatchAsClient() {
        _uiState.update { it.copy(screen = AppScreen.SHELTER) }
    }

    fun leaveLan() {
        stopBattleLoop()
        hostServer.stop()
        lanClient.stopDiscovery()
        lanClient.disconnect()
        _uiState.update { it.copy(clientConnected = false, clientConnecting = false, connectedCount = 1) }
    }

    private fun handleHostPacket(playerId: String, pkt: LanPacket) {
        val run = _uiState.value.run ?: return
        when (pkt.type) {
            LanProtocol.PKT_JOIN -> {
                val j = LanProtocol.decodeJoin(pkt.payloadJson) ?: return
                val fighter = SquadFighterState(
                    id = j.playerId, name = j.name, roleId = j.roleId, petId = j.petId,
                    isHuman = true, isHost = false, level = j.level, maxHp = j.maxHp, hp = j.maxHp,
                    attack = j.attack, defense = j.defense, critChance = j.critChance,
                    attackSpeed = j.attackSpeed, weaponName = j.weaponName, weaponLevel = j.weaponLevel,
                    isShotgun = j.isShotgun, skillCooldownMax = j.roleId.skillCooldownSec,
                    lastQuote = j.roleId.nightLine
                )
                val nextFighters = run.fighters.filterNot { it.id == j.playerId } + fighter
                commitRun(run.copy(fighters = nextFighters))
            }
            LanProtocol.PKT_DAY_VOTE -> resolveDayChoice(pkt.payloadJson)
            LanProtocol.PKT_BATTLE_SKILL -> activateSkill(playerId)
            LanProtocol.PKT_BATTLE_ORDER -> runCatching { SquadOrder.valueOf(pkt.payloadJson) }.getOrNull()?.let(::setSquadOrder)
            LanProtocol.PKT_REPAIR -> repairBarricadeBattle()
            LanProtocol.PKT_REVIVE -> reviveAllyBattle()
            LanProtocol.PKT_TOGGLE_LONE_WOLF -> toggleLoneWolfFor(playerId)
            LanProtocol.PKT_BETRAY_SKIM -> betraySkimFor(playerId)
        }
    }

    private fun handleClientRunSnapshot(snap: RunSnapshot) {
        val prev = _uiState.value
        val nextScreen = when {
            snap.runEnded -> AppScreen.GAME_OVER
            snap.battle.active && !snap.battle.finished -> AppScreen.NIGHT_BATTLE
            prev.screen == AppScreen.NIGHT_BATTLE && snap.battle.finished -> AppScreen.SHELTER
            prev.screen == AppScreen.LOBBY && snap.fighters.size >= 2 -> AppScreen.SHELTER
            else -> prev.screen
        }
        _uiState.update { it.copy(run = snap, screen = nextScreen, isAiLoading = false, aiStatus = "") }
    }

    // --- Day Phase: Single AI Event/Day Button (Gemini 3.5 Flash-Lite MINIMAL!) ---
    fun requestNextAiDayEvent() {
        val state = _uiState.value
        val run = state.run ?: return
        if (state.netMode == NetMode.CLIENT) {
            _uiState.update { it.copy(toast = "Solo el anfitrión pide el siguiente evento.") }
            return
        }
        viewModelScope.launch {
            audio.playSfx(SfxType.CLICK)
            _uiState.update { it.copy(isAiLoading = true, aiStatus = "Consultando radio 86...", errorBanner = null) }
            if (state.netMode == NetMode.HOST) hostServer.broadcastStatus("Sintonizando evento diario...")

            val res = storyAi.generateDayEvent(run) { progress ->
                _uiState.update { it.copy(aiStatus = progress) }
            }
            if (state.netMode == NetMode.HOST) hostServer.broadcastStatus("")

            res.onSuccess { ev ->
                val weather = runCatching { WeatherType.valueOf(ev.weatherHint) }.getOrDefault(run.weather)
                commitRun(run.copy(dayEvent = ev, weather = weather, eventVotes = emptyMap()))
                _uiState.update { it.copy(isAiLoading = false, aiStatus = "") }
                audio.speakCharacter(_uiState.value.profile.roleId, ev.title, force = true)
            }.onFailure { err ->
                Log.e("GameViewModel", "Day event AI error", err)
                _uiState.update {
                    it.copy(
                        isAiLoading = false,
                        aiStatus = "",
                        errorBanner = err.localizedMessage ?: "No se pudo generar el evento. Revisa tu conexión y reintenta."
                    )
                }
            }
        }
    }

    fun resolveDayChoice(choiceId: String) {
        val state = _uiState.value
        val run = state.run ?: return
        if (state.netMode == NetMode.CLIENT) {
            lanClient.send(LanPacket(LanProtocol.PKT_DAY_VOTE, state.profile.playerId, choiceId))
            return
        }
        val ev = run.dayEvent ?: return
        if (ev.resolved) return
        val choice = ev.choices.firstOrNull { it.id == choiceId } ?: return
        val updated = run.copy(
            food = (run.food + choice.foodDelta).coerceAtLeast(0),
            water = (run.water + choice.waterDelta).coerceAtLeast(0),
            sharedScrap = (run.sharedScrap + choice.scrapDelta).coerceAtLeast(0),
            ammo = (run.ammo + choice.ammoDelta).coerceAtLeast(0),
            medkits = (run.medkits + choice.medDelta).coerceAtLeast(0),
            barricadeHp = (run.barricadeHp + choice.barricadeDelta).coerceIn(0, run.barricadeMaxHp),
            noiseLevel = (run.noiseLevel + choice.noiseDelta).coerceIn(0, 100),
            fighters = run.fighters.map { f ->
                f.copy(hp = (f.hp + choice.hpDelta).coerceIn(1, f.maxHp))
            },
            dayEvent = ev.copy(resolved = true, resolutionText = choice.resultText),
            chronicle = (listOf("N.${run.nightNumber} · ${ev.title}: ${choice.resultText}") + run.chronicle).take(50)
        )
        awardProfileXpAndScrap(choice.xpDelta, maxOf(0, choice.scrapDelta / 2))
        audio.playSfx(if (choice.hpDelta < 0) SfxType.HIT else SfxType.HEAL)
        commitRun(updated)
    }

    // --- Shelter Upgrades ---
    fun upgradeRoom(roomId: String) {
        val run = _uiState.value.run ?: return
        val room = run.rooms.firstOrNull { it.id == roomId } ?: return
        if (room.level >= room.maxLevel) return
        val cost = room.level * 22
        if (run.sharedScrap < cost) {
            _uiState.update { it.copy(toast = "Falta chatarra compartida ($cost).") }
            return
        }
        val nextRooms = run.rooms.map { if (it.id == roomId) it.copy(level = it.level + 1) else it }
        val maxBarr = run.barricadeMaxHp + if (roomId == "barricadas") 80 else 0
        val barrHp = run.barricadeHp + if (roomId == "barricadas") 80 else 0
        audio.playSfx(SfxType.REPAIR)
        commitRun(run.copy(sharedScrap = run.sharedScrap - cost, rooms = nextRooms, barricadeMaxHp = maxBarr, barricadeHp = barrHp))
    }

    fun repairShelterBarricadeDay() {
        val run = _uiState.value.run ?: return
        if (run.sharedScrap < 10 || run.barricadeHp >= run.barricadeMaxHp) return
        audio.playSfx(SfxType.REPAIR)
        commitRun(run.copy(sharedScrap = run.sharedScrap - 10, barricadeHp = (run.barricadeHp + 60).coerceAtMost(run.barricadeMaxHp)))
    }

    // --- Tactical Expedition ---
    fun startExpedition(zone: ExpeditionZoneState, soloMode: Boolean) {
        val run = _uiState.value.run ?: return
        val me = run.fighters.firstOrNull { it.id == _uiState.value.profile.playerId } ?: run.fighters.firstOrNull() ?: return
        val started = TacticalExpeditionEngine.startExpedition(run, zone, soloMode, me)
        audio.playSfx(SfxType.ALARM)
        commitRun(started)
        _uiState.update { it.copy(screen = AppScreen.EXPEDITION) }
    }

    fun takeExpeditionTurn(action: TacticalExpeditionEngine.TacticalAction) {
        val run = _uiState.value.run ?: return
        val prof = _uiState.value.profile
        val w = GameCatalog.weaponById(prof.equippedWeaponId)
        val gear = GameCatalog.gearById(prof.equippedGearId)
        val effectiveNoise = (w.noise - gear.noiseReduce).coerceAtLeast(2)
        val updated = TacticalExpeditionEngine.takeTurn(run, prof.playerId, action, effectiveNoise)
        audio.playSfx(
            when (action) {
                TacticalExpeditionEngine.TacticalAction.SHOOT -> if (w.isShotgun) SfxType.SHOTGUN else SfxType.GUNSHOT
                TacticalExpeditionEngine.TacticalAction.SKILL -> SfxType.SKILL
                else -> SfxType.HIT
            }
        )
        if (updated.expedition.finished) {
            awardProfileXpAndScrap(updated.expedition.lootXp, updated.expedition.lootScrap / 2 + 5)
        }
        commitRun(updated)
    }

    fun closeExpedition() {
        val run = _uiState.value.run ?: return
        commitRun(run.copy(expedition = TacticalExpeditionState()))
        _uiState.update { it.copy(screen = AppScreen.SHELTER, shelterTab = ShelterTab.REFUGIO) }
    }

    // --- Night Auto-Battle (Dead Age / Zombie Warfare style!) ---
    fun startNightBattle() {
        val run = _uiState.value.run ?: return
        val started = AutoBattleEngine.startNight(run)
        val prof = _uiState.value.profile
        audio.playSfx(SfxType.ALARM)
        audio.speakCharacter(prof.roleId, prof.roleId.nightLine, force = true)
        commitRun(started)
        _uiState.update {
            it.copy(
                screen = AppScreen.NIGHT_BATTLE,
                cinematic = CinematicState(
                    title = "NOCHE ${started.nightNumber} / 50 · ${started.weather.label.uppercase()}",
                    subtitle = GameCatalog.chapterTitle(started.nightNumber),
                    text = GameCatalog.storySnippetForNight(started.nightNumber),
                    backdropId = if (started.nightNumber % 10 == 0) "bunker" else "wasteland",
                    speakerRole = prof.roleId,
                    speakerName = prof.alias,
                    isNightfall = true
                )
            )
        }
        startBattleLoop()
    }

    private fun startBattleLoop() {
        battleLoopJob?.cancel()
        battleLoopJob = viewModelScope.launch {
            var syncTick = 0
            while (true) {
                delay(50L) // ~20 ticks/sec smooth simulation
                val state = _uiState.value
                if (state.screen != AppScreen.NIGHT_BATTLE || state.cinematic != null) continue
                val run = state.run ?: break
                if (!run.battle.active || run.battle.finished) break

                val next = AutoBattleEngine.stepBattle(run, dt = 0.05f) { sfx ->
                    when (sfx) {
                        "GUNSHOT" -> if (syncTick % 3 == 0) audio.playSfx(SfxType.GUNSHOT)
                        "SHOTGUN" -> audio.playSfx(SfxType.SHOTGUN)
                        "CRIT" -> audio.playSfx(SfxType.CRIT)
                        "HIT" -> audio.playSfx(SfxType.HIT)
                        "ALARM" -> audio.playSfx(SfxType.ALARM)
                    }
                }
                _uiState.update { it.copy(run = next) }
                syncTick += 1
                if (state.netMode == NetMode.HOST && syncTick % 3 == 0) {
                    hostServer.broadcastRun(next)
                }

                if (next.battle.finished) {
                    finishNightBattle(next)
                    break
                }
            }
        }
    }

    private fun stopBattleLoop() {
        battleLoopJob?.cancel()
        battleLoopJob = null
    }

    fun activateSkill(fighterId: String = _uiState.value.profile.playerId) {
        val state = _uiState.value
        if (state.netMode == NetMode.CLIENT) {
            lanClient.send(LanPacket(LanProtocol.PKT_BATTLE_SKILL, state.profile.playerId))
            return
        }
        val run = state.run ?: return
        val (updated, line) = AutoBattleEngine.activateRoleSkill(run, fighterId)
        if (line.isNotBlank()) {
            audio.playSfx(SfxType.SKILL)
            val role = updated.fighters.firstOrNull { it.id == fighterId }?.roleId ?: RoleId.RADIO
            audio.speakCharacter(role, line, force = true)
            _uiState.update { it.copy(run = updated) }
            if (state.netMode == NetMode.HOST) hostServer.broadcastRun(updated)
        }
    }

    fun setSquadOrder(order: SquadOrder) {
        val state = _uiState.value
        if (state.netMode == NetMode.CLIENT) {
            lanClient.send(LanPacket(LanProtocol.PKT_BATTLE_ORDER, state.profile.playerId, order.name))
            return
        }
        val run = state.run ?: return
        audio.playSfx(SfxType.CLICK)
        val updated = run.copy(battle = run.battle.copy(order = order, statusBanner = "ORDEN: ${order.label}"))
        _uiState.update { it.copy(run = updated) }
        if (state.netMode == NetMode.HOST) hostServer.broadcastRun(updated)
    }

    fun repairBarricadeBattle() {
        val state = _uiState.value
        if (state.netMode == NetMode.CLIENT) {
            lanClient.send(LanPacket(LanProtocol.PKT_REPAIR, state.profile.playerId))
            return
        }
        val run = state.run ?: return
        audio.playSfx(SfxType.REPAIR)
        _uiState.update { it.copy(run = AutoBattleEngine.repairBarricadeInBattle(run)) }
    }

    fun reviveAllyBattle() {
        val state = _uiState.value
        if (state.netMode == NetMode.CLIENT) {
            lanClient.send(LanPacket(LanProtocol.PKT_REVIVE, state.profile.playerId))
            return
        }
        val run = state.run ?: return
        audio.playSfx(SfxType.HEAL)
        _uiState.update { it.copy(run = AutoBattleEngine.reviveDownedInBattle(run)) }
    }

    private fun finishNightBattle(finishedRun: RunSnapshot) {
        stopBattleLoop()
        val b = finishedRun.battle
        val prof = _uiState.value.profile
        if (b.victory) {
            val huertoLvl = finishedRun.rooms.firstOrNull { it.id == "huerto" }?.level ?: 1
            val enfLvl = finishedRun.rooms.firstOrNull { it.id == "enfermeria" }?.level ?: 1
            val antLvl = finishedRun.rooms.firstOrNull { it.id == "antena" }?.level ?: 1
            val scrapReward = (18 + b.killsThisNight * 2 + if (b.bossKilledThisNight) 45 else 0)
            val xpReward = (55 + b.killsThisNight * 4 + antLvl * 12 + if (b.bossKilledThisNight) 150 else 0)
                .let { (it * (1f + prof.statSue * 0.06f)).roundToInt() }
            val nextNight = finishedRun.nightNumber + 1
            val nextTape = GameCatalog.storySnippetForNight(nextNight)

            val updatedProf = awardProfileXpAndScrap(
                xpGain = xpReward,
                scrapGain = scrapReward,
                extraKills = b.killsThisNight,
                bossKill = b.bossKilledThisNight,
                nightReached = nextNight
            )
            val nextRun = finishedRun.copy(
                nightNumber = nextNight,
                weather = GameCatalog.weatherForNight(nextNight),
                food = (finishedRun.food + huertoLvl - 1).coerceAtLeast(0),
                water = (finishedRun.water + huertoLvl - 1).coerceAtLeast(0),
                sharedScrap = finishedRun.sharedScrap + scrapReward,
                ammo = finishedRun.ammo + 10 + (if (prof.petId == PetId.CASSETTE) 8 else 0),
                totalRunKills = finishedRun.totalRunKills + b.killsThisNight,
                fighters = finishedRun.fighters.map { f ->
                    val heal = if (f.isDead) 0 else f.hp + enfLvl * 14
                    f.copy(hp = heal.coerceAtMost(f.maxHp), isDowned = false)
                },
                dayEvent = null,
                battle = b.copy(active = false),
                chronicle = (listOf("¡Amanecer N.$nextNight! Sobrevivieron (${b.killsThisNight} bajas). $nextTape") + finishedRun.chronicle).take(50),
                lastDawnXp = xpReward,
                lastDawnScrap = scrapReward,
                lastDawnTape = nextTape,
                runVictory50 = finishedRun.nightNumber == 50 || finishedRun.runVictory50
            )
            audio.playSfx(SfxType.VICTORY)
            commitRun(nextRun)
            _uiState.update {
                it.copy(
                    screen = AppScreen.SHELTER,
                    shelterTab = ShelterTab.REFUGIO,
                    dawnSummaryVisible = true,
                    cinematic = if (finishedRun.nightNumber == 50) {
                        CinematicState(
                            "¡NOCHE 50 SUPERADA · PACIENTE CERO CAYÓ!",
                            "CAMPAÑA COMPLETADA · MODO INFINITO DESBLOQUEADO",
                            "Rompieron el silencio de 1986. Ahora el Modo Infinito (Noche 51+) mide hasta dónde aguanta el refugio.",
                            "title", updatedProf.roleId, updatedProf.alias, false
                        )
                    } else null
                )
            }
        } else {
            // Brutal wipe -> Reset to Night 1 BUT KEEP Persistent Profile (Stats, Level, Weapons, Gear, Pets!)
            val wipeXp = (20 + b.killsThisNight * 2)
            awardProfileXpAndScrap(
                xpGain = wipeXp,
                scrapGain = 12 + b.killsThisNight,
                extraKills = b.killsThisNight,
                bossKill = false,
                nightReached = finishedRun.nightNumber,
                died = true
            )
            val ended = finishedRun.copy(
                totalRunKills = finishedRun.totalRunKills + b.killsThisNight,
                battle = b.copy(active = false),
                runEnded = true,
                gameOverTitle = "EL REFUGIO CAYÓ · NOCHE ${finishedRun.nightNumber}/50",
                gameOverSummary = "Las hordas rompieron la barricada. Pierdes el refugio y reinicias en la Noche 1, pero CONSERVAS tu nivel, 6 stats, armas, equipo, mascota y cintas."
            )
            audio.playSfx(SfxType.GAME_OVER)
            commitRun(ended)
            _uiState.update { it.copy(screen = AppScreen.GAME_OVER) }
        }
    }

    // --- Co-op Social: Lone Wolf & Optional Betrayal ---
    fun toggleLoneWolfFor(memberId: String = _uiState.value.profile.playerId) {
        val state = _uiState.value
        if (state.netMode == NetMode.CLIENT) {
            lanClient.send(LanPacket(LanProtocol.PKT_TOGGLE_LONE_WOLF, memberId))
            return
        }
        val run = state.run ?: return
        if (!run.betrayalEnabled) return
        val updated = run.copy(fighters = run.fighters.map {
            if (it.id == memberId) it.copy(isLoneWolf = !it.isLoneWolf) else it
        })
        commitRun(updated)
    }

    fun betraySkimFor(memberId: String = _uiState.value.profile.playerId) {
        val state = _uiState.value
        if (state.netMode == NetMode.CLIENT) {
            lanClient.send(LanPacket(LanProtocol.PKT_BETRAY_SKIM, memberId))
            return
        }
        val run = state.run ?: return
        if (!run.betrayalEnabled || run.sharedScrap < 10) return
        val stolen = 10
        updateProfile { it.copy(personalScrap = it.personalScrap + stolen) }
        val updated = run.copy(
            sharedScrap = run.sharedScrap - stolen,
            fighters = run.fighters.map {
                if (it.id == memberId) it.copy(trustScore = (it.trustScore - 20).coerceAtLeast(0), isTraitorFlagged = true) else it
            },
            chronicle = (listOf("¡Sospecha! Alguien sisó $stolen de chatarra del refugio.") + run.chronicle).take(50)
        )
        _uiState.update { it.copy(toast = "Sisaste $stolen chatarra a tu perfil personal.") }
        commitRun(updated)
    }

    private fun awardProfileXpAndScrap(
        xpGain: Int,
        scrapGain: Int,
        extraKills: Int = 0,
        bossKill: Boolean = false,
        nightReached: Int = 1,
        died: Boolean = false
    ): PlayerProfileState {
        val current = _uiState.value.profile
        val (leveled, didLevelUp) = ProfileProgression.awardXp(current, xpGain)
        val updated = leveled.copy(
            personalScrap = leveled.personalScrap + scrapGain,
            totalKills = leveled.totalKills + extraKills,
            bossesKilled = leveled.bossesKilled + if (bossKill) 1 else 0,
            bestNight = maxOf(leveled.bestNight, nightReached),
            totalDeaths = leveled.totalDeaths + if (died) 1 else 0,
            unlockedTapes = (leveled.unlockedTapes + nightReached).distinct().sorted()
        )
        if (didLevelUp) {
            audio.playSfx(SfxType.LEVEL_UP)
            _uiState.update { it.copy(toast = "¡SUBISTE A NIVEL ${updated.level}! +2 puntos de stat en tu Perfil.") }
        }
        saveAndSyncProfile(updated)
        return updated
    }

    private fun commitRun(run: RunSnapshot) {
        _uiState.update { it.copy(run = run) }
        if (_uiState.value.netMode == NetMode.HOST) hostServer.broadcastRun(run)
        viewModelScope.launch { repo.saveRun(run) }
    }

    override fun onCleared() {
        super.onCleared()
        stopBattleLoop()
        hostServer.stop()
        lanClient.stopDiscovery()
        lanClient.disconnect()
        audio.release()
    }
}
