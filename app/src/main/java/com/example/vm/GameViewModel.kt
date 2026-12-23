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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class AppScreen {
    TITLE, EQUIPMENT, LOBBY, CONSOLE_GAME, GAME_OVER
}

enum class ConsoleTab(val label: String) {
    CONSOLA("Consola"),
    ACCIONES("Turno"),
    PETICIONES("Peticiones"),
    REFUGIO("Refugio")
}

enum class NetMode {
    SOLO, HOST, CLIENT
}

data class GameUiState(
    val screen: AppScreen = AppScreen.TITLE,
    val activeTab: ConsoleTab = ConsoleTab.CONSOLA,
    val netMode: NetMode = NetMode.SOLO,
    val profile: PlayerProfileState = PlayerProfileState(),
    val run: RunSnapshot? = null,
    val savedRunSummary: SavedRunEntity? = null,
    val discoveredRooms: List<DiscoveredRoom> = emptyList(),
    val hostIp: String = "127.0.0.1",
    val hostPort: Int = LanProtocol.DEFAULT_PORT,
    val connectedCount: Int = 1,
    val lobbyRoomName: String = "Búnker-86",
    val lobbyBetrayalEnabled: Boolean = true,
    val clientConnecting: Boolean = false,
    val clientConnected: Boolean = false,
    val isAiLoading: Boolean = false,
    val aiStatus: String = "",
    val errorBanner: String? = null,
    val toast: String? = null,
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

    fun selectTab(tab: ConsoleTab) {
        audio.playSfx(SfxType.CLICK)
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun dismissToast() = _uiState.update { it.copy(toast = null) }
    fun dismissError() = _uiState.update { it.copy(errorBanner = null) }

    // --- Profile, Looted Weapons (Fusion!), 5-Slot Armors & Discoverable Pets ---
    fun updateAlias(alias: String) = updateProfile { it.copy(alias = alias.take(18)) }

    fun selectRole(role: RoleId) {
        audio.playSfx(SfxType.CLICK)
        audio.speakCharacter(role, role.nightLine, force = true)
        updateProfile { ProfileProgression.selectRole(it, role) }
    }

    fun spendStat(key: StatKey) {
        audio.playSfx(SfxType.LEVEL_UP)
        updateProfile { ProfileProgression.spendStatPoint(it, key) }
    }

    fun equipWeapon(weaponId: String) {
        val (u, msg) = ProfileProgression.equipWeapon(_uiState.value.profile, weaponId)
        audio.playSfx(SfxType.CLICK)
        saveAndSyncProfile(u)
        _uiState.update { it.copy(toast = msg) }
    }

    fun upgradeWeapon(weaponId: String) {
        val (u, msg) = ProfileProgression.upgradeWeapon(_uiState.value.profile, weaponId)
        audio.playSfx(SfxType.REPAIR)
        saveAndSyncProfile(u)
        _uiState.update { it.copy(toast = msg) }
    }

    fun fuseWeapon(weaponId: String) {
        val (u, msg) = ProfileProgression.fuseDuplicateWeapon(_uiState.value.profile, weaponId)
        audio.playSfx(SfxType.LEVEL_UP)
        saveAndSyncProfile(u)
        _uiState.update { it.copy(toast = msg) }
    }

    fun equipArmor(armorId: String) {
        val (u, msg) = ProfileProgression.equipArmor(_uiState.value.profile, armorId)
        audio.playSfx(SfxType.CLICK)
        saveAndSyncProfile(u)
        _uiState.update { it.copy(toast = msg) }
    }

    fun upgradeArmor(armorId: String) {
        val (u, msg) = ProfileProgression.upgradeArmor(_uiState.value.profile, armorId)
        audio.playSfx(SfxType.REPAIR)
        saveAndSyncProfile(u)
        _uiState.update { it.copy(toast = msg) }
    }

    fun adoptPet(customName: String) {
        val u = ProfileProgression.adoptPendingPet(_uiState.value.profile, customName)
        audio.playSfx(SfxType.VICTORY)
        saveAndSyncProfile(u)
        _uiState.update { it.copy(toast = "¡Adoptaste a ${u.ownedPet?.customName ?: "tu mascota"}!") }
    }

    fun rejectPet() {
        val night = _uiState.value.run?.nightNumber ?: 1
        val u = ProfileProgression.rejectPendingPet(_uiState.value.profile, night)
        saveAndSyncProfile(u)
        _uiState.update { it.copy(toast = "Dejaste ir a la mascota. Quizá encuentres otra hacia la Noche ${u.nextPetOfferNight}.") }
    }

    fun renamePet(name: String) {
        updateProfile { ProfileProgression.renamePet(it, name) }
    }

    fun upgradePet() {
        val (u, msg) = ProfileProgression.upgradePet(_uiState.value.profile)
        audio.playSfx(SfxType.LEVEL_UP)
        saveAndSyncProfile(u)
        _uiState.update { it.copy(toast = msg) }
    }

    private fun updateProfile(transform: (PlayerProfileState) -> PlayerProfileState) {
        saveAndSyncProfile(transform(_uiState.value.profile))
    }

    private fun saveAndSyncProfile(updated: PlayerProfileState) {
        _uiState.update { state ->
            val updatedRun = state.run?.let { run ->
                val me = GameCatalog.buildSurvivorFromProfile(updated, isHost = state.netMode != NetMode.CLIENT)
                run.copy(survivors = run.survivors.map { s ->
                    if (s.id == updated.playerId) {
                        me.copy(
                            hp = s.hp.coerceAtMost(me.maxHp),
                            hunger = s.hunger,
                            thirst = s.thirst,
                            stress = s.stress,
                            medicalStatus = s.medicalStatus,
                            lifeStatus = s.lifeStatus,
                            turnActionDone = s.turnActionDone
                        )
                    } else s
                })
            }
            state.copy(profile = updated, run = updatedRun)
        }
        viewModelScope.launch { repo.saveProfile(updated) }
    }

    // --- Starting / Continuing Runs ---
    fun startSoloRun() {
        leaveLan()
        val prof = _uiState.value.profile
        val me = GameCatalog.buildSurvivorFromProfile(prof, isHost = true)
        val run = ConsoleTurnEngine.startNewRun(
            roomName = "${prof.alias}-Búnker",
            isMultiplayer = false,
            betrayalEnabled = true,
            humanSurvivors = listOf(me)
        )
        saveAndSyncProfile(prof.copy(totalRuns = prof.totalRuns + 1))
        _uiState.update {
            it.copy(
                netMode = NetMode.SOLO,
                run = run,
                screen = AppScreen.CONSOLE_GAME,
                activeTab = ConsoleTab.CONSOLA
            )
        }
        viewModelScope.launch { repo.saveRun(run) }
    }

    fun continueSavedRun() {
        viewModelScope.launch {
            val saved = repo.loadLatestRun() ?: return@launch
            val prof = _uiState.value.profile
            val me = GameCatalog.buildSurvivorFromProfile(prof, isHost = true)
            val fixed = saved.copy(
                survivors = saved.survivors.map { if (it.isHost) me.copy(hp = it.hp.coerceAtMost(me.maxHp), hunger = it.hunger, thirst = it.thirst, stress = it.stress, medicalStatus = it.medicalStatus, lifeStatus = it.lifeStatus) else it }
            )
            _uiState.update {
                it.copy(
                    netMode = NetMode.SOLO,
                    run = fixed,
                    screen = if (fixed.runEnded) AppScreen.GAME_OVER else AppScreen.CONSOLE_GAME,
                    activeTab = ConsoleTab.CONSOLA
                )
            }
        }
    }

    // --- Wi-Fi Local Hosting & Joining ---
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
        val me = GameCatalog.buildSurvivorFromProfile(prof, isHost = true)
        val draft = ConsoleTurnEngine.startNewRun(_uiState.value.lobbyRoomName, true, _uiState.value.lobbyBetrayalEnabled, listOf(me))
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
        val f = GameCatalog.buildSurvivorFromProfile(prof, isHost = false)
        _uiState.update { it.copy(clientConnecting = true, errorBanner = null) }
        lanClient.connect(
            ip, port,
            LanJoinPayload(
                playerId = prof.playerId, name = f.name, roleId = f.roleId, level = f.level,
                maxHp = f.maxHp, attack = f.attack, defense = f.defense, critChance = f.critChance,
                antiStress = f.antiStress, noiseReduce = f.noiseReduce, weaponName = f.weaponName,
                weaponRarity = f.weaponRarity, weaponStars = f.weaponStars, weaponUpgrade = f.weaponUpgrade,
                isMelee = f.isMelee, petName = f.petName, petSpecies = f.petSpecies,
                petBonusAtq = f.petBonusAtq, petBonusDef = f.petBonusDef,
                petBonusAntiStress = f.petBonusAntiStress, petBonusLoot = f.petBonusLoot
            )
        )
    }

    fun launchHostMatch() {
        val run = _uiState.value.run ?: return
        val updated = run.copy(roomName = _uiState.value.lobbyRoomName, betrayalEnabled = _uiState.value.lobbyBetrayalEnabled)
        commitRun(updated)
        _uiState.update { it.copy(screen = AppScreen.CONSOLE_GAME, activeTab = ConsoleTab.CONSOLA) }
    }

    fun enterMatchAsClient() {
        _uiState.update { it.copy(screen = AppScreen.CONSOLE_GAME, activeTab = ConsoleTab.CONSOLA) }
    }

    fun leaveLan() {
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
                val survivor = SurvivorState(
                    id = j.playerId, name = j.name, roleId = j.roleId, isHuman = true, isHost = false,
                    level = j.level, maxHp = j.maxHp, hp = j.maxHp, attack = j.attack, defense = j.defense,
                    critChance = j.critChance, antiStress = j.antiStress, noiseReduce = j.noiseReduce,
                    weaponName = j.weaponName, weaponRarity = j.weaponRarity, weaponStars = j.weaponStars,
                    weaponUpgrade = j.weaponUpgrade, isMelee = j.isMelee, petName = j.petName,
                    petSpecies = j.petSpecies, petBonusAtq = j.petBonusAtq, petBonusDef = j.petBonusDef,
                    petBonusAntiStress = j.petBonusAntiStress, petBonusLoot = j.petBonusLoot
                )
                val humans = run.survivors.filter { it.isHuman && it.id != j.playerId } + survivor
                val aiFill = GameCatalog.buildAiSurvivors(humans.map { it.id }.toSet(), (GameCatalog.TOTAL_SURVIVORS - humans.size).coerceAtLeast(0))
                val updated = ConsoleTurnEngine.log(run.copy(survivors = (humans + aiFill).take(GameCatalog.TOTAL_SURVIVORS)), ConsoleTag.SISTEMA, j.name, "se conectó al búnker (${j.roleId.displayName}).")
                commitRun(updated)
            }
            LanProtocol.PKT_UPGRADE_ROOM -> commitRun(ConsoleTurnEngine.upgradeRoom(run, playerId, pkt.payloadJson))
            LanProtocol.PKT_REPAIR -> commitRun(ConsoleTurnEngine.repairBarricade(run, playerId))
            LanProtocol.PKT_USE_ITEM -> runCatching { ResourceItemType.valueOf(pkt.payloadJson) }.getOrNull()?.let {
                commitRun(ConsoleTurnEngine.useConsumable(run, playerId, it))
            }
            LanProtocol.PKT_EXPLORE_SOLO -> {
                val res = ConsoleTurnEngine.resolveExpedition(run, GameCatalog.zoneById(pkt.payloadJson), listOf(playerId), soloMode = true)
                commitRun(res.run)
            }
            LanProtocol.PKT_EXPLORE_GROUP -> {
                commitRun(ConsoleTurnEngine.createRequest(run, playerId, RequestKind.EXPEDICION_GRUPAL, zoneId = pkt.payloadJson, exclusive = false))
            }
            LanProtocol.PKT_CREATE_REQ -> {
                val parts = pkt.payloadJson.split("|")
                val item = runCatching { ResourceItemType.valueOf(parts.first()) }.getOrNull() ?: return
                val targetId = parts.getOrNull(1)?.takeIf { it.isNotBlank() }
                commitRun(ConsoleTurnEngine.createRequest(run, playerId, RequestKind.ARTICULO, itemType = item, targetId = targetId))
            }
            LanProtocol.PKT_RESPOND_REQ -> {
                val parts = pkt.payloadJson.split("|")
                val reqId = parts.firstOrNull() ?: return
                val accept = parts.getOrNull(1) == "1"
                val res = ConsoleTurnEngine.respondToRequest(run, playerId, reqId, accept)
                commitRun(res.run)
            }
            LanProtocol.PKT_DAY_EVENT_CHOICE -> commitRun(ConsoleTurnEngine.applyDayEventChoice(run, pkt.payloadJson))
            LanProtocol.PKT_END_TURN -> {
                val res = ConsoleTurnEngine.endTurnAndAdvance(run)
                commitRun(res.run)
            }
            LanProtocol.PKT_NIGHT_ACTION -> runCatching { NightAction.valueOf(pkt.payloadJson) }.getOrNull()?.let {
                val res = ConsoleTurnEngine.takeNightAction(run, playerId, it)
                applyLootToHostIfApplicable(res.lootOutcome, res.run.nightNumber)
                commitRun(res.run)
            }
            LanProtocol.PKT_SURRENDER -> commitRun(ConsoleTurnEngine.surrenderCampaign(run))
        }
    }

    private fun handleClientRunSnapshot(snap: RunSnapshot) {
        val prev = _uiState.value
        val nextScreen = when {
            snap.runEnded -> AppScreen.GAME_OVER
            prev.screen == AppScreen.LOBBY && snap.survivors.size >= 2 -> AppScreen.CONSOLE_GAME
            else -> prev.screen
        }
        _uiState.update { it.copy(run = snap, screen = nextScreen, isAiLoading = false, aiStatus = "") }
    }

    // --- Turn Actions (ANY player on their turn!) ---
    private fun myId(): String = _uiState.value.profile.playerId

    fun upgradeRoom(roomId: String) {
        val s = _uiState.value
        val run = s.run ?: return
        if (s.netMode == NetMode.CLIENT) {
            lanClient.send(LanPacket(LanProtocol.PKT_UPGRADE_ROOM, myId(), roomId))
            return
        }
        audio.playSfx(SfxType.REPAIR)
        commitRun(ConsoleTurnEngine.upgradeRoom(run, myId(), roomId))
    }

    fun repairBarricade() {
        val s = _uiState.value
        val run = s.run ?: return
        if (s.netMode == NetMode.CLIENT) {
            lanClient.send(LanPacket(LanProtocol.PKT_REPAIR, myId()))
            return
        }
        audio.playSfx(SfxType.REPAIR)
        commitRun(ConsoleTurnEngine.repairBarricade(run, myId()))
    }

    fun useItem(item: ResourceItemType) {
        val s = _uiState.value
        val run = s.run ?: return
        if (s.netMode == NetMode.CLIENT) {
            lanClient.send(LanPacket(LanProtocol.PKT_USE_ITEM, myId(), item.name))
            return
        }
        audio.playSfx(SfxType.HEAL)
        commitRun(ConsoleTurnEngine.useConsumable(run, myId(), item))
    }

    fun requestItemFromTeammates(item: ResourceItemType, targetId: String?) {
        val s = _uiState.value
        val run = s.run ?: return
        if (s.netMode == NetMode.CLIENT) {
            lanClient.send(LanPacket(LanProtocol.PKT_CREATE_REQ, myId(), "${item.name}|${targetId.orEmpty()}"))
            return
        }
        audio.playSfx(SfxType.ALARM)
        commitRun(ConsoleTurnEngine.createRequest(run, myId(), RequestKind.ARTICULO, itemType = item, targetId = targetId))
        _uiState.update { it.copy(toast = "Solicitud enviada a compañeros.") }
    }

    fun respondToRequest(requestId: String, accept: Boolean) {
        val s = _uiState.value
        val run = s.run ?: return
        if (s.netMode == NetMode.CLIENT) {
            lanClient.send(LanPacket(LanProtocol.PKT_RESPOND_REQ, myId(), "$requestId|${if (accept) "1" else "0"}"))
            return
        }
        audio.playSfx(if (accept) SfxType.HEAL else SfxType.CLICK)
        val res = ConsoleTurnEngine.respondToRequest(run, myId(), requestId, accept)
        applyLootToHostIfApplicable(res.lootOutcome, res.run.nightNumber)
        commitRun(res.run)
    }

    fun exploreSolo(zoneId: String) {
        val s = _uiState.value
        val run = s.run ?: return
        if (s.netMode == NetMode.CLIENT) {
            lanClient.send(LanPacket(LanProtocol.PKT_EXPLORE_SOLO, myId(), zoneId))
            return
        }
        val prof = s.profile
        val res = ConsoleTurnEngine.resolveExpedition(
            run = run,
            zone = GameCatalog.zoneById(zoneId),
            participantIds = listOf(myId()),
            soloMode = true,
            profileLuck = prof.statSue,
            allowPetOfferNight = prof.nextPetOfferNight,
            hasPetAlready = prof.ownedPet != null || prof.pendingPetOffer != null
        )
        audio.playSfx(SfxType.SHOTGUN)
        applyLootToHostIfApplicable(res.lootOutcome, res.run.nightNumber)
        commitRun(res.run)
    }

    fun inviteGroupExpedition(zoneId: String) {
        val s = _uiState.value
        val run = s.run ?: return
        if (s.netMode == NetMode.CLIENT) {
            lanClient.send(LanPacket(LanProtocol.PKT_EXPLORE_GROUP, myId(), zoneId))
            return
        }
        audio.playSfx(SfxType.CLICK)
        commitRun(ConsoleTurnEngine.createRequest(run, myId(), RequestKind.EXPEDICION_GRUPAL, zoneId = zoneId, exclusive = false))
        _uiState.update { it.copy(activeTab = ConsoleTab.PETICIONES, toast = "Invitación de expedición enviada al grupo.") }
    }

    fun requestTurnAiEvent() {
        val s = _uiState.value
        val run = s.run ?: return
        val actor = run.currentTurnSurvivor() ?: return
        if (s.netMode == NetMode.CLIENT) {
            _uiState.update { it.copy(toast = "Solo el anfitrión pide el evento IA de turno.") }
            return
        }
        viewModelScope.launch {
            audio.playSfx(SfxType.CLICK)
            _uiState.update { it.copy(isAiLoading = true, aiStatus = "Consultando radio 86...", errorBanner = null) }
            if (s.netMode == NetMode.HOST) hostServer.broadcastStatus("Generando evento de turno...")
            val res = storyAi.generateTurnEvent(run, actor) { progress ->
                _uiState.update { it.copy(aiStatus = progress) }
            }
            if (s.netMode == NetMode.HOST) hostServer.broadcastStatus("")
            res.onSuccess { ev ->
                val weather = runCatching { WeatherType.valueOf(ev.weatherHint) }.getOrDefault(run.weather)
                commitRun(run.copy(dayEvent = ev, weather = weather))
                _uiState.update { it.copy(isAiLoading = false, aiStatus = "") }
                audio.speakCharacter(actor.roleId, ev.title, force = true)
            }.onFailure { err ->
                Log.e("GameViewModel", "Turn AI event error", err)
                _uiState.update {
                    it.copy(
                        isAiLoading = false,
                        aiStatus = "",
                        errorBanner = err.localizedMessage ?: "No se pudo generar el evento IA. Reintenta."
                    )
                }
            }
        }
    }

    fun resolveDayEventChoice(choiceId: String) {
        val s = _uiState.value
        val run = s.run ?: return
        if (s.netMode == NetMode.CLIENT) {
            lanClient.send(LanPacket(LanProtocol.PKT_DAY_EVENT_CHOICE, myId(), choiceId))
            return
        }
        audio.playSfx(SfxType.CLICK)
        commitRun(ConsoleTurnEngine.applyDayEventChoice(run, choiceId))
    }

    fun endTurn() {
        val s = _uiState.value
        val run = s.run ?: return
        if (s.netMode == NetMode.CLIENT) {
            lanClient.send(LanPacket(LanProtocol.PKT_END_TURN, myId()))
            return
        }
        audio.playSfx(SfxType.CLICK)
        val res = ConsoleTurnEngine.endTurnAndAdvance(run)
        applyLootToHostIfApplicable(res.lootOutcome, res.run.nightNumber)
        commitRun(res.run)
        if (res.run.phase == GamePhase.NOCHE) {
            audio.playSfx(SfxType.ALARM)
            _uiState.update { it.copy(activeTab = ConsoleTab.ACCIONES) }
        }
    }

    fun takeNightAction(action: NightAction) {
        val s = _uiState.value
        val run = s.run ?: return
        if (s.netMode == NetMode.CLIENT) {
            lanClient.send(LanPacket(LanProtocol.PKT_NIGHT_ACTION, myId(), action.name))
            return
        }
        audio.playSfx(when (action) {
            NightAction.DISPARAR -> SfxType.SHOTGUN
            NightAction.HABILIDAD -> SfxType.SKILL
            NightAction.CURAR, NightAction.ANTIBIOTICO, NightAction.CALMANTE -> SfxType.HEAL
            NightAction.REPARAR -> SfxType.REPAIR
            else -> SfxType.HIT
        })
        val res = ConsoleTurnEngine.takeNightAction(run, myId(), action)
        applyLootToHostIfApplicable(res.lootOutcome, res.run.nightNumber)
        commitRun(res.run)
        if (res.run.runEnded) {
            audio.playSfx(SfxType.GAME_OVER)
            _uiState.update { it.copy(screen = AppScreen.GAME_OVER) }
        }
    }

    fun surrenderCampaign() {
        val s = _uiState.value
        val run = s.run ?: return
        if (s.netMode == NetMode.CLIENT) {
            lanClient.send(LanPacket(LanProtocol.PKT_SURRENDER, myId()))
            return
        }
        val ended = ConsoleTurnEngine.surrenderCampaign(run)
        updateProfile { it.copy(totalDeaths = it.totalDeaths + 1, bestNight = maxOf(it.bestNight, ended.nightNumber)) }
        commitRun(ended)
        _uiState.update { it.copy(screen = AppScreen.GAME_OVER) }
    }

    private fun applyLootToHostIfApplicable(loot: LootOutcome, night: Int) {
        var prof = _uiState.value.profile
        var changed = false
        val messages = mutableListOf<String>()

        if (loot.weaponId != null && loot.weaponRarity != null) {
            val (next, msg) = ProfileProgression.addLootedWeapon(prof, loot.weaponId, loot.weaponRarity)
            prof = next; changed = true; messages.add(msg)
        }
        if (loot.armorId != null && loot.armorRarity != null) {
            val (next, msg) = ProfileProgression.addLootedArmor(prof, loot.armorId, loot.armorRarity)
            prof = next; changed = true; messages.add(msg)
        }
        if (loot.foundPetOffer != null && prof.ownedPet == null && prof.pendingPetOffer == null) {
            prof = prof.copy(pendingPetOffer = loot.foundPetOffer); changed = true
            messages.add("¡Encontraste una mascota (${loot.foundPetOffer.rarity.label})! Revisa Equipo.")
        }
        if (loot.xpGain > 0 || loot.personalScrapGain > 0 || loot.rescuedCount > 0) {
            val (lvl, didLvl) = ProfileProgression.awardXp(prof, loot.xpGain)
            prof = lvl.copy(
                personalScrap = lvl.personalScrap + loot.personalScrapGain,
                totalRescues = lvl.totalRescues + loot.rescuedCount,
                bestNight = maxOf(lvl.bestNight, night),
                unlockedTapes = (lvl.unlockedTapes + night).distinct().sorted()
            )
            changed = true
            if (didLvl) messages.add("¡SUBISTE A NIVEL ${prof.level}! +2 pts de stat.")
        }
        if (changed) {
            saveAndSyncProfile(prof)
            if (messages.isNotEmpty()) {
                _uiState.update { it.copy(toast = messages.first()) }
            }
        }
    }

    private fun commitRun(run: RunSnapshot) {
        _uiState.update { it.copy(run = run) }
        if (_uiState.value.netMode == NetMode.HOST) hostServer.broadcastRun(run)
        viewModelScope.launch { repo.saveRun(run) }
    }

    override fun onCleared() {
        super.onCleared()
        hostServer.stop()
        lanClient.stopDiscovery()
        lanClient.disconnect()
        audio.release()
    }
}
