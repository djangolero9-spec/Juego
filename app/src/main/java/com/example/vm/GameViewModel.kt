package com.example.vm

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SfxType
import com.example.audio.VoiceAndSfxEngine
import com.example.data.*
import com.example.net.LanClient
import com.example.net.LanHostServer
import com.example.net.LanProtocol
import com.example.net.OnlineRoomDoc
import com.example.net.OnlineRoomRepository
import com.example.net.RoomActionDoc
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class AppScreen {
    TITLE, EQUIPMENT, LOBBY, CONSOLE_GAME, GAME_OVER
}

enum class ConsoleTab(val label: String) {
    CONSOLA("Tablero"),
    REFUGIO("Refugio")
}

enum class NetMode {
    SOLO, HOST, CLIENT, ONLINE_HOST, ONLINE_CLIENT
}

data class SavedCampaignSlot(
    val id: String,
    val roomName: String,
    val nightNumber: Int,
    val livingCount: Int,
    val lockedRoleId: RoleId,
    val isMultiplayer: Boolean,
    val runEnded: Boolean,
    val updatedAt: Long
)

data class GameUiState(
    val screen: AppScreen = AppScreen.TITLE,
    val activeTab: ConsoleTab = ConsoleTab.CONSOLA,
    val dayStage: DayStage = DayStage.SITUACION,
    val selectedExploreTier: Int = 1,
    val netMode: NetMode = NetMode.SOLO,
    val profile: PlayerProfileState = PlayerProfileState(),
    val run: RunSnapshot? = null,
    // Chronological revealed entries (oldest first, newest at bottom like a live console)
    val visibleConsoleLog: List<ConsoleEntry> = emptyList(),
    val typingEntry: ConsoleEntry? = null,
    val typingText: String = "",
    val queuedEntriesCount: Int = 0,
    val savedRunSummary: SavedRunEntity? = null,
    val savedCampaigns: List<SavedCampaignSlot> = emptyList(),
    val discoveredRooms: List<DiscoveredRoom> = emptyList(),
    val hostIp: String = "127.0.0.1",
    val hostPort: Int = LanProtocol.DEFAULT_PORT,
    val connectedCount: Int = 1,
    val lobbyRoomName: String = "Búnker-86",
    val lobbyBetrayalEnabled: Boolean = true,
    val clientConnecting: Boolean = false,
    val clientConnected: Boolean = false,
    // Online Cloud Multiplayer (Firebase Firestore + Google Sign-In)
    val onlineSignedIn: Boolean = false,
    val onlineUserName: String = "",
    val onlineRoomCode: String = "",
    val onlineRoom: OnlineRoomDoc? = null,
    val onlineBusy: Boolean = false,
    val isAiLoading: Boolean = false,
    val aiStatus: String = "",
    val errorBanner: String? = null,
    val toast: String? = null,
    val soundEnabled: Boolean = true,
    val voiceEnabled: Boolean = true
) {
    val isAnyClient: Boolean get() = netMode == NetMode.CLIENT || netMode == NetMode.ONLINE_CLIENT
    val isAnyHost: Boolean get() = netMode == NetMode.HOST || netMode == NetMode.ONLINE_HOST
    val isConsoleWriting: Boolean get() = typingEntry != null || queuedEntriesCount > 0
}

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val db = GameDatabase.getInstance(application)
    private val repo = GameRepository(db.gameDao())
    private val onlineRepo = OnlineRoomRepository(application)
    val audio = VoiceAndSfxEngine(application)

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private val knownEntryIds = LinkedHashSet<String>()
    private val pendingQueue = ArrayDeque<ConsoleEntry>()
    private val pendingToasts = ArrayDeque<String>()
    private var typewriterJob: Job? = null
    private var aiRequestJob: Job? = null

    private companion object {
        const val TYPEWRITER_CHAR_DELAY_MS = 26L
        const val TYPEWRITER_ENTRY_PAUSE_MS = 750L
        const val AI_STEP_DELAY_MS = 750L
    }

    private var onlineRoomJob: Job? = null
    private var onlineActionsJob: Job? = null
    private var onlineRevision: Long = 0L
    private var onlineHostUid: String = ""
    private val processedActionIds = HashSet<String>()

    private val authListener = FirebaseAuth.AuthStateListener { auth ->
        val u = auth.currentUser
        _uiState.update {
            it.copy(
                onlineSignedIn = u != null,
                onlineUserName = u?.displayName ?: u?.email?.substringBefore("@") ?: ""
            )
        }
    }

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
        Firebase.auth.addAuthStateListener(authListener)
        val u = Firebase.auth.currentUser
        _uiState.update {
            it.copy(
                onlineSignedIn = u != null,
                onlineUserName = u?.displayName ?: u?.email?.substringBefore("@") ?: ""
            )
        }
        viewModelScope.launch {
            val loaded = repo.loadOrCreateProfile()
            _uiState.update { it.copy(profile = loaded) }
        }
        viewModelScope.launch {
            repo.latestRunSummaryFlow.collect { sum -> _uiState.update { it.copy(savedRunSummary = sum) } }
        }
        viewModelScope.launch {
            repo.allRunsFlow.collect { entities ->
                val slots = entities.map { entity ->
                    val snap = repo.decodeRunSnapshot(entity.runJson)
                    SavedCampaignSlot(
                        id = entity.id,
                        roomName = entity.roomName,
                        nightNumber = entity.nightNumber,
                        livingCount = snap?.livingSurvivors()?.size ?: GameCatalog.TOTAL_SURVIVORS,
                        lockedRoleId = snap?.lockedRoleId ?: RoleId.MEDICO,
                        isMultiplayer = entity.isMultiplayer,
                        runEnded = snap?.runEnded == true,
                        updatedAt = entity.updatedAt
                    )
                }
                _uiState.update { it.copy(savedCampaigns = slots) }
            }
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

    fun selectExploreTier(tier: Int) {
        audio.playSfx(SfxType.CLICK)
        _uiState.update { it.copy(selectedExploreTier = tier.coerceIn(1, 5)) }
    }

    fun setDayStage(stage: DayStage) {
        val run = _uiState.value.run
        if (run != null && run.phase == GamePhase.DIA) {
            val eventResolved = run.dayEvent?.resolved == true
            if (stage == DayStage.ACCION && !eventResolved) {
                _uiState.update { it.copy(toast = "Primero resuelve la Situación del Día.") }
                return
            }
            if (stage == DayStage.CIERRE && (!eventResolved || !run.mainActionTaken)) {
                val msg = if (!eventResolved) "Primero resuelve la Situación del Día."
                else "Elige una Acción Principal (Explorar Exterior, Descansar, Guardia o Reforzar) antes del cierre."
                _uiState.update { it.copy(toast = msg) }
                return
            }
        }
        audio.playSfx(SfxType.CLICK)
        _uiState.update { it.copy(dayStage = stage) }
    }

    fun navigate(screen: AppScreen) {
        audio.playSfx(SfxType.CLICK)
        _uiState.update { it.copy(screen = screen, errorBanner = null) }
    }

    fun selectTab(tab: ConsoleTab) {
        audio.playSfx(SfxType.CLICK)
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun dismissToast() {
        val next = if (!_uiState.value.isConsoleWriting && pendingQueue.isEmpty() && pendingToasts.isNotEmpty()) {
            pendingToasts.removeFirst()
        } else null
        _uiState.update { it.copy(toast = next) }
    }

    fun dismissError() = _uiState.update { it.copy(errorBanner = null) }

    private fun emitConsoleSyncedToast(msg: String) {
        if (msg.isBlank()) return
        if (_uiState.value.isConsoleWriting || pendingQueue.isNotEmpty()) {
            if (pendingToasts.lastOrNull() != msg) {
                pendingToasts.addLast(msg)
            }
        } else {
            _uiState.update { it.copy(toast = msg) }
        }
    }

    private fun flushPendingToastIfReady() {
        if (_uiState.value.isConsoleWriting || pendingQueue.isNotEmpty()) return
        if (_uiState.value.toast != null) return
        if (pendingToasts.isNotEmpty()) {
            val next = pendingToasts.removeFirst()
            _uiState.update { it.copy(toast = next) }
        }
    }

    // --- Live Chronological Console Queue + Slow Narrative Typewriter ---
    private fun resetConsolePlayback(run: RunSnapshot) {
        typewriterJob?.cancel()
        pendingQueue.clear()
        pendingToasts.clear()
        knownEntryIds.clear()
        val chrono = run.consoleLog.reversed()
        val keepInstant = chrono.dropLast(2)
        val tailToAnimate = chrono.takeLast(2)
        keepInstant.forEach { knownEntryIds.add(it.id) }
        tailToAnimate.forEach {
            knownEntryIds.add(it.id)
            pendingQueue.addLast(it)
        }
        _uiState.update {
            it.copy(
                visibleConsoleLog = keepInstant,
                typingEntry = null,
                typingText = "",
                queuedEntriesCount = pendingQueue.size
            )
        }
        ensureTypewriterRunning()
    }

    private fun enqueueNewEntries(run: RunSnapshot) {
        val chrono = run.consoleLog.reversed()
        var added = 0
        for (entry in chrono) {
            if (knownEntryIds.add(entry.id)) {
                pendingQueue.addLast(entry)
                added += 1
            }
        }
        if (added > 0) {
            _uiState.update { it.copy(queuedEntriesCount = pendingQueue.size) }
            ensureTypewriterRunning()
        }
    }

    fun skipTypewriter() {
        typewriterJob?.cancel()
        val curTyping = _uiState.value.typingEntry
        val flushed = buildList {
            if (curTyping != null) add(curTyping)
            while (pendingQueue.isNotEmpty()) add(pendingQueue.removeFirst())
        }
        if (flushed.isNotEmpty()) {
            _uiState.update {
                it.copy(
                    visibleConsoleLog = (it.visibleConsoleLog + flushed).takeLast(140),
                    typingEntry = null,
                    typingText = "",
                    queuedEntriesCount = 0
                )
            }
        } else {
            _uiState.update { it.copy(typingEntry = null, typingText = "", queuedEntriesCount = 0) }
        }
        flushPendingToastIfReady()
        if (_uiState.value.run?.runEnded == true && _uiState.value.screen == AppScreen.CONSOLE_GAME) {
            _uiState.update { it.copy(screen = AppScreen.GAME_OVER) }
        }
        scheduleLiveAiLoopIfNeeded()
    }

    private fun ensureTypewriterRunning() {
        if (typewriterJob?.isActive == true) return
        typewriterJob = viewModelScope.launch {
            while (pendingQueue.isNotEmpty()) {
                val entry = pendingQueue.removeFirst()
                playSfxForConsoleEntry(entry)
                _uiState.update {
                    it.copy(typingEntry = entry, typingText = "", queuedEntriesCount = pendingQueue.size)
                }
                val txt = entry.text
                var idx = 0
                val step = 1
                while (idx < txt.length) {
                    idx = (idx + step).coerceAtMost(txt.length)
                    _uiState.update { it.copy(typingText = txt.substring(0, idx)) }
                    if (idx % 6 == 0) {
                        audio.playSfx(SfxType.TYPEWRITER)
                    }
                    delay(TYPEWRITER_CHAR_DELAY_MS)
                }
                _uiState.update {
                    it.copy(
                        visibleConsoleLog = (it.visibleConsoleLog + entry).takeLast(140),
                        typingEntry = null,
                        typingText = "",
                        queuedEntriesCount = pendingQueue.size
                    )
                }
                if (pendingQueue.isNotEmpty()) {
                    delay(TYPEWRITER_ENTRY_PAUSE_MS)
                }
            }
            flushPendingToastIfReady()
            if (_uiState.value.run?.runEnded == true && _uiState.value.screen == AppScreen.CONSOLE_GAME) {
                delay(850L)
                _uiState.update { it.copy(screen = AppScreen.GAME_OVER) }
            } else {
                scheduleLiveAiLoopIfNeeded()
            }
        }
    }

    private fun playSfxForConsoleEntry(entry: ConsoleEntry) {
        val lower = entry.text.lowercase()
        val sfx = when {
            entry.tag == ConsoleTag.SECUESTRO -> SfxType.KIDNAP_SIREN
            entry.tag == ConsoleTag.MUERTE -> SfxType.GAME_OVER
            entry.tag == ConsoleTag.INFECCION || "mordido" in lower || "emboscada" in lower -> SfxType.WOUND
            entry.tag == ConsoleTag.COMBATE && ("abate" in lower || "elimina" in lower) -> SfxType.ZOMBIE_GROAN
            entry.tag == ConsoleTag.COMBATE -> SfxType.GUNSHOT
            entry.tag == ConsoleTag.BOTIN -> SfxType.LOOT
            entry.tag == ConsoleTag.AMANECER || entry.tag == ConsoleTag.ACEPTADA -> SfxType.GOOD_EVENT
            entry.tag == ConsoleTag.HISTORIA -> SfxType.RADIO_STATIC
            entry.tag == ConsoleTag.PETICION -> SfxType.ALARM
            entry.tag == ConsoleTag.MASCOTA -> SfxType.VICTORY
            else -> return
        }
        audio.playSfx(sfx)
    }

    // --- Profile, Identity, Looted Weapons (Fusion!), 5-Slot Armors & Discoverable Pets ---
    fun updateAlias(alias: String) = updateProfile { it.copy(alias = alias.take(18)) }

    fun updateGender(gender: SurvivorGender) = updateProfile { it.copy(gender = gender) }

    fun updateProfileIdentity(alias: String, gender: SurvivorGender) {
        val clean = alias.trim().take(18)
        updateProfile {
            it.copy(
                alias = clean.ifBlank { if (gender == SurvivorGender.MUJER) "Elena" else "Marco" },
                gender = gender
            )
        }
    }

    fun selectRole(role: RoleId) {
        val activeRun = _uiState.value.run
        if (activeRun != null && !activeRun.runEnded) {
            _uiState.update {
                it.copy(toast = "Clase bloqueada (${activeRun.lockedRoleId.displayName}) en la campaña activa. Crea otra ranura en portada.")
            }
            return
        }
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
        var runToPersist: RunSnapshot? = null
        _uiState.update { state ->
            val updatedRun = state.run?.let { run ->
                val me = GameCatalog.buildSurvivorFromProfile(updated, isHost = !state.isAnyClient)
                val synced = run.copy(
                    sharedScrap = if (!state.isAnyClient) updated.personalScrap.coerceAtLeast(0) else run.sharedScrap,
                    survivors = run.survivors.map { s ->
                        if (s.id == updated.playerId) {
                            me.copy(
                                hp = s.hp.coerceAtMost(me.maxHp),
                                hunger = s.hunger,
                                thirst = s.thirst,
                                radiationSv = s.radiationSv,
                                medicalStatus = s.medicalStatus,
                                woundSeverityTurns = s.woundSeverityTurns,
                                lifeStatus = s.lifeStatus,
                                turnActionDone = s.turnActionDone,
                                skillCooldownLeft = s.skillCooldownLeft
                            )
                        } else s
                    }
                )
                if (synced.sharedScrap != run.sharedScrap) {
                    runToPersist = synced
                }
                synced
            }
            state.copy(profile = updated, run = updatedRun)
        }
        viewModelScope.launch {
            repo.saveProfile(updated)
            runToPersist?.let { repo.saveRun(it) }
        }
    }

    // --- Starting / Continuing / Deleting Campaign Slots ---
    fun startSoloRun(
        playerAlias: String? = null,
        playerGender: SurvivorGender? = null,
        roomName: String? = null,
        chosenRole: RoleId? = null,
        betrayalEnabled: Boolean = true
    ) {
        leaveAllMultiplayer()
        var effectiveProf = _uiState.value.profile
        if (playerGender != null) {
            effectiveProf = effectiveProf.copy(gender = playerGender)
        }
        val typedAlias = playerAlias?.trim()?.take(18).orEmpty()
        if (typedAlias.isNotBlank()) {
            effectiveProf = effectiveProf.copy(alias = typedAlias)
        } else if (effectiveProf.alias.isBlank() || effectiveProf.alias == "Superviviente") {
            effectiveProf = effectiveProf.copy(
                alias = if (effectiveProf.gender == SurvivorGender.MUJER) "Elena" else "Marco"
            )
        }
        if (chosenRole != null) {
            effectiveProf = ProfileProgression.selectRole(effectiveProf, chosenRole)
        }
        val cleanName = roomName?.trim()?.take(20).orEmpty().ifBlank { "${effectiveProf.alias}-Búnker" }
        val me = GameCatalog.buildSurvivorFromProfile(effectiveProf, isHost = true)
        val run = ConsoleTurnEngine.startNewRun(
            roomName = cleanName,
            isMultiplayer = false,
            betrayalEnabled = betrayalEnabled,
            humanSurvivors = listOf(me),
            lockedRoleId = effectiveProf.roleId
        ).copy(sharedScrap = effectiveProf.personalScrap.coerceAtLeast(0))
        val savedProf = effectiveProf.copy(totalRuns = effectiveProf.totalRuns + 1)
        _uiState.update {
            it.copy(
                netMode = NetMode.SOLO,
                profile = savedProf,
                run = run,
                screen = AppScreen.CONSOLE_GAME,
                activeTab = ConsoleTab.CONSOLA,
                dayStage = run.dayStage,
                selectedExploreTier = 1
            )
        }
        viewModelScope.launch { repo.saveProfile(savedProf) }
        resetConsolePlayback(run)
        commitRun(run)
    }

    fun continueSavedRun(runId: String? = null) {
        leaveAllMultiplayer()
        viewModelScope.launch {
            val saved = if (!runId.isNullOrBlank()) repo.loadRunById(runId) else repo.loadLatestRun()
            if (saved == null) {
                _uiState.update { it.copy(toast = "No hay partida guardada en esa ranura.") }
                return@launch
            }
            val savedHost = saved.survivors.firstOrNull { it.isHost }
            var syncedProf = ProfileProgression.selectRole(_uiState.value.profile, saved.lockedRoleId)
            if (savedHost != null) {
                syncedProf = syncedProf.copy(alias = savedHost.name, gender = savedHost.gender)
            }
            val me = GameCatalog.buildSurvivorFromProfile(syncedProf, isHost = true)
            val fixed = saved.copy(
                sharedScrap = syncedProf.personalScrap.coerceAtLeast(0),
                survivors = saved.survivors.map {
                    if (it.isHost) me.copy(
                        hp = it.hp.coerceAtMost(me.maxHp),
                        hunger = it.hunger,
                        thirst = it.thirst,
                        radiationSv = it.radiationSv,
                        medicalStatus = it.medicalStatus,
                        woundSeverityTurns = it.woundSeverityTurns,
                        lifeStatus = it.lifeStatus,
                        turnActionDone = it.turnActionDone,
                        skillCooldownLeft = it.skillCooldownLeft,
                        trustScore = it.trustScore
                    ) else it
                }
            )
            _uiState.update {
                it.copy(
                    netMode = NetMode.SOLO,
                    profile = syncedProf,
                    run = fixed,
                    screen = if (fixed.runEnded) AppScreen.GAME_OVER else AppScreen.CONSOLE_GAME,
                    activeTab = ConsoleTab.CONSOLA,
                    dayStage = fixed.dayStage
                )
            }
            viewModelScope.launch { repo.saveProfile(syncedProf) }
            resetConsolePlayback(fixed)
            scheduleLiveAiLoopIfNeeded()
        }
    }

    fun deleteCampaignSlot(runId: String) {
        viewModelScope.launch {
            repo.deleteRun(runId)
        }
        if (_uiState.value.run?.sessionId == runId) {
            _uiState.update { it.copy(run = null, toast = "Campaña eliminada.") }
        } else {
            _uiState.update { it.copy(toast = "Campaña eliminada.") }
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
        leaveAllMultiplayer()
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
                screen = AppScreen.LOBBY,
                errorBanner = null
            )
        }
        viewModelScope.launch {
            delay(260)
            _uiState.update { it.copy(hostIp = LanProtocol.getLocalIpv4Address(), hostPort = hostServer.boundPort) }
        }
    }

    fun openJoinLobby() {
        leaveAllMultiplayer()
        lanClient.startDiscovery()
        _uiState.update { it.copy(netMode = NetMode.CLIENT, screen = AppScreen.LOBBY, clientConnected = false, errorBanner = null) }
    }

    fun openOnlineLobby(asHost: Boolean) {
        leaveAllMultiplayer()
        val prof = _uiState.value.profile
        val draft = if (asHost) {
            val me = GameCatalog.buildSurvivorFromProfile(prof, isHost = true)
            ConsoleTurnEngine.startNewRun(_uiState.value.lobbyRoomName, true, _uiState.value.lobbyBetrayalEnabled, listOf(me))
        } else null
        _uiState.update {
            it.copy(
                netMode = if (asHost) NetMode.ONLINE_HOST else NetMode.ONLINE_CLIENT,
                run = draft,
                screen = AppScreen.LOBBY,
                onlineRoomCode = "",
                onlineRoom = null,
                clientConnected = false,
                errorBanner = null
            )
        }
    }

    fun connectToHost(ip: String, port: Int) {
        val prof = _uiState.value.profile
        val payload = buildJoinPayload(prof)
        _uiState.update { it.copy(clientConnecting = true, errorBanner = null) }
        lanClient.connect(ip, port, payload)
    }

    fun launchHostMatch() {
        val run = _uiState.value.run ?: return
        val updated = run.copy(roomName = _uiState.value.lobbyRoomName, betrayalEnabled = _uiState.value.lobbyBetrayalEnabled)
        commitRun(updated)
        resetConsolePlayback(updated)
        _uiState.update { it.copy(screen = AppScreen.CONSOLE_GAME, activeTab = ConsoleTab.CONSOLA, dayStage = DayStage.SITUACION) }
    }

    fun enterMatchAsClient() {
        _uiState.value.run?.let { resetConsolePlayback(it) }
        _uiState.update { it.copy(screen = AppScreen.CONSOLE_GAME, activeTab = ConsoleTab.CONSOLA, dayStage = DayStage.SITUACION) }
    }

    // --- Online Cloud Rooms (Firebase Firestore) ---
    fun refreshOnlineAuthState() {
        val u = Firebase.auth.currentUser
        _uiState.update {
            it.copy(
                onlineSignedIn = u != null,
                onlineUserName = u?.displayName ?: u?.email?.substringBefore("@") ?: ""
            )
        }
    }

    fun createOnlineRoom() {
        val s = _uiState.value
        val prof = s.profile
        val draft = s.run ?: ConsoleTurnEngine.startNewRun(
            s.lobbyRoomName, true, s.lobbyBetrayalEnabled,
            listOf(GameCatalog.buildSurvivorFromProfile(prof, isHost = true))
        )
        _uiState.update { it.copy(onlineBusy = true, errorBanner = null) }
        viewModelScope.launch {
            val res = onlineRepo.createRoom(
                roomName = s.lobbyRoomName,
                hostName = prof.alias,
                betrayalEnabled = s.lobbyBetrayalEnabled,
                snapshotJson = LanProtocol.encodeRun(draft)
            )
            res.onSuccess { doc ->
                onlineRevision = doc.revision
                onlineHostUid = doc.hostUid
                processedActionIds.clear()
                _uiState.update {
                    it.copy(
                        onlineBusy = false,
                        onlineRoomCode = doc.roomCode,
                        onlineRoom = doc,
                        run = draft,
                        connectedCount = doc.memberUids.size,
                        toast = "Sala online creada: ${doc.roomCode}"
                    )
                }
                startObservingOnlineRoom(doc.roomCode, asHost = true)
            }.onFailure { err ->
                _uiState.update { it.copy(onlineBusy = false, errorBanner = err.localizedMessage ?: "No se pudo crear la sala online.") }
            }
        }
    }

    fun joinOnlineRoom(rawCode: String) {
        val code = rawCode.trim().uppercase()
        if (code.length < 4) {
            _uiState.update { it.copy(errorBanner = "Ingresa un código válido de 6 caracteres.") }
            return
        }
        val prof = _uiState.value.profile
        _uiState.update { it.copy(onlineBusy = true, clientConnecting = true, errorBanner = null) }
        viewModelScope.launch {
            val res = onlineRepo.joinRoom(code, prof.alias)
            res.onSuccess { doc ->
                onlineHostUid = doc.hostUid
                val decoded = LanProtocol.decodeRun(doc.snapshotJson)
                _uiState.update {
                    it.copy(
                        onlineBusy = false,
                        clientConnecting = false,
                        clientConnected = true,
                        onlineRoomCode = doc.roomCode,
                        onlineRoom = doc,
                        run = decoded ?: it.run,
                        connectedCount = doc.memberUids.size,
                        toast = "Conectado a sala ${doc.roomCode}"
                    )
                }
                onlineRepo.sendAction(
                    roomCode = doc.roomCode,
                    hostUid = doc.hostUid,
                    senderName = prof.alias,
                    actionType = LanProtocol.PKT_JOIN,
                    payloadJson = LanProtocol.encodeJoin(buildJoinPayload(prof))
                )
                startObservingOnlineRoom(doc.roomCode, asHost = false)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        onlineBusy = false,
                        clientConnecting = false,
                        errorBanner = err.localizedMessage ?: "No se pudo entrar a la sala $code."
                    )
                }
            }
        }
    }

    fun launchOnlineHostMatch() {
        val s = _uiState.value
        val run = s.run ?: return
        val code = s.onlineRoomCode
        if (code.isBlank()) return
        val updated = run.copy(roomName = s.lobbyRoomName, betrayalEnabled = s.lobbyBetrayalEnabled)
        resetConsolePlayback(updated)
        _uiState.update {
            it.copy(run = updated, screen = AppScreen.CONSOLE_GAME, activeTab = ConsoleTab.CONSOLA, dayStage = DayStage.SITUACION)
        }
        viewModelScope.launch { repo.saveRun(updated) }
        pushOnlineSnapshot(updated, status = "IN_PROGRESS")
    }

    private fun startObservingOnlineRoom(roomCode: String, asHost: Boolean) {
        onlineRoomJob?.cancel()
        onlineActionsJob?.cancel()
        onlineRoomJob = viewModelScope.launch {
            onlineRepo.observeRoom(roomCode)
                .catch { error ->
                    if (error is CancellationException && error.cause == null) throw error
                    _uiState.update { it.copy(errorBanner = error.localizedMessage ?: "Error sincronizando sala online.") }
                }
                .collect { doc ->
                    if (doc == null) return@collect
                    onlineHostUid = doc.hostUid
                    val count = doc.memberUids.size
                    if (asHost) {
                        _uiState.update { it.copy(onlineRoom = doc, connectedCount = count) }
                    } else {
                        val snap = LanProtocol.decodeRun(doc.snapshotJson)
                        val prevScreen = _uiState.value.screen
                        val nextScreen = when {
                            snap?.runEnded == true || doc.status == "FINISHED" -> AppScreen.GAME_OVER
                            prevScreen == AppScreen.LOBBY && doc.status == "IN_PROGRESS" -> AppScreen.CONSOLE_GAME
                            else -> prevScreen
                        }
                        _uiState.update {
                            it.copy(
                                onlineRoom = doc,
                                connectedCount = count,
                                run = snap ?: it.run,
                                dayStage = snap?.dayStage ?: it.dayStage,
                                screen = nextScreen,
                                clientConnected = true
                            )
                        }
                        if (snap != null) {
                            if (prevScreen == AppScreen.LOBBY && nextScreen == AppScreen.CONSOLE_GAME) {
                                resetConsolePlayback(snap)
                            } else {
                                enqueueNewEntries(snap)
                            }
                        }
                    }
                }
        }
        if (asHost) {
            onlineActionsJob = viewModelScope.launch {
                onlineRepo.observeHostPendingActions(roomCode)
                    .catch { error ->
                        if (error is CancellationException && error.cause == null) throw error
                        Log.w("GameViewModel", "Action listener stopped: ${error.message}")
                    }
                    .collect { actions ->
                        actions.sortedBy { it.createdAt?.toDate()?.time ?: 0L }.forEach { act ->
                            handleOnlineHostAction(roomCode, act)
                        }
                    }
            }
        }
    }

    private fun handleOnlineHostAction(roomCode: String, act: RoomActionDoc) {
        if (act.docId.isBlank() || !processedActionIds.add(act.docId)) return
        val senderId = if (act.actionType == LanProtocol.PKT_JOIN) {
            LanProtocol.decodeJoin(act.payloadJson)?.playerId ?: act.senderUid
        } else act.senderUid
        handleHostPacket(senderId, LanPacket(type = act.actionType, senderId = senderId, payloadJson = act.payloadJson))
        viewModelScope.launch { onlineRepo.markActionProcessed(roomCode, act.docId) }
    }

    private fun pushOnlineSnapshot(run: RunSnapshot, status: String? = null) {
        val code = _uiState.value.onlineRoomCode
        if (_uiState.value.netMode != NetMode.ONLINE_HOST || code.isBlank()) return
        onlineRevision += 1L
        val targetStatus = status ?: if (run.runEnded) "FINISHED" else "IN_PROGRESS"
        val rev = onlineRevision
        viewModelScope.launch {
            onlineRepo.pushRoomSnapshot(code, targetStatus, LanProtocol.encodeRun(run), rev)
        }
    }

    private fun sendClientAction(type: String, payloadJson: String = "") {
        val s = _uiState.value
        if (s.netMode == NetMode.CLIENT) {
            lanClient.send(LanPacket(type, myId(), payloadJson))
        } else if (s.netMode == NetMode.ONLINE_CLIENT && s.onlineRoomCode.isNotBlank() && onlineHostUid.isNotBlank()) {
            viewModelScope.launch {
                val res = onlineRepo.sendAction(
                    roomCode = s.onlineRoomCode,
                    hostUid = onlineHostUid,
                    senderName = s.profile.alias,
                    actionType = type,
                    payloadJson = payloadJson
                )
                res.onFailure { err ->
                    _uiState.update { it.copy(errorBanner = err.localizedMessage ?: "No se pudo enviar tu jugada online.") }
                }
            }
        }
    }

    private fun buildJoinPayload(prof: PlayerProfileState): LanJoinPayload {
        val f = GameCatalog.buildSurvivorFromProfile(prof, isHost = false)
        return LanJoinPayload(
            playerId = prof.playerId, name = f.name, gender = f.gender, roleId = f.roleId, level = f.level,
            maxHp = f.maxHp, attack = f.attack, defense = f.defense, critChance = f.critChance,
            radiationResistance = f.radiationResistance, noiseReduce = f.noiseReduce, weaponName = f.weaponName,
            weaponRarity = f.weaponRarity, weaponStars = f.weaponStars, weaponUpgrade = f.weaponUpgrade,
            isMelee = f.isMelee, petName = f.petName, petSpecies = f.petSpecies,
            petBonusAtq = f.petBonusAtq, petBonusDef = f.petBonusDef,
            petBonusAntiStress = f.petBonusAntiStress, petBonusLoot = f.petBonusLoot
        )
    }

    fun leaveLan() = leaveAllMultiplayer()

    fun leaveAllMultiplayer() {
        aiRequestJob?.cancel()
        aiRequestJob = null
        onlineRoomJob?.cancel()
        onlineActionsJob?.cancel()
        onlineRoomJob = null
        onlineActionsJob = null
        hostServer.stop()
        lanClient.stopDiscovery()
        lanClient.disconnect()
        _uiState.update {
            it.copy(
                clientConnected = false,
                clientConnecting = false,
                connectedCount = 1,
                onlineRoomCode = "",
                onlineRoom = null
            )
        }
    }

    private fun handleHostPacket(playerId: String, pkt: LanPacket) {
        val run = _uiState.value.run ?: return
        when (pkt.type) {
            LanProtocol.PKT_JOIN -> {
                val j = LanProtocol.decodeJoin(pkt.payloadJson) ?: return
                val survivor = SurvivorState(
                    id = j.playerId, name = j.name, gender = j.gender, roleId = j.roleId, isHuman = true, isHost = false,
                    level = j.level, maxHp = j.maxHp, hp = j.maxHp, attack = j.attack, defense = j.defense,
                    critChance = j.critChance, radiationResistance = j.radiationResistance, noiseReduce = j.noiseReduce,
                    weaponName = j.weaponName, weaponRarity = j.weaponRarity, weaponStars = j.weaponStars,
                    weaponUpgrade = j.weaponUpgrade, isMelee = j.isMelee, petName = j.petName,
                    petSpecies = j.petSpecies, petBonusAtq = j.petBonusAtq, petBonusDef = j.petBonusDef,
                    petBonusAntiStress = j.petBonusAntiStress, petBonusLoot = j.petBonusLoot
                )
                val humans = run.survivors.filter { it.isHuman && it.id != j.playerId } + survivor
                val aiFill = GameCatalog.buildAiSurvivors(
                    excludeIds = humans.map { it.id }.toSet(),
                    neededCount = (GameCatalog.TOTAL_SURVIVORS - humans.size).coerceAtLeast(0),
                    excludedRoles = humans.map { it.roleId }.toSet()
                )
                val updated = ConsoleTurnEngine.log(run.copy(survivors = (humans + aiFill).take(GameCatalog.TOTAL_SURVIVORS)), ConsoleTag.SISTEMA, j.name, "se conectó al búnker (${j.roleId.displayName}).")
                commitRun(updated)
            }
            LanProtocol.PKT_DISMISS_PROLOGUE -> commitRun(ConsoleTurnEngine.dismissPrologue(run))
            LanProtocol.PKT_UPGRADE_ROOM -> commitRun(ConsoleTurnEngine.upgradeRoom(run, playerId, pkt.payloadJson))
            LanProtocol.PKT_REPAIR -> commitRun(ConsoleTurnEngine.repairBarricade(run, playerId))
            LanProtocol.PKT_REST -> commitRun(ConsoleTurnEngine.restInShelter(run, playerId).run)
            LanProtocol.PKT_GUARD -> commitRun(ConsoleTurnEngine.guardPerimeter(run, playerId).run)
            LanProtocol.PKT_USE_ITEM -> runCatching { ResourceItemType.valueOf(pkt.payloadJson) }.getOrNull()?.let {
                commitRun(ConsoleTurnEngine.useConsumable(run, playerId, it))
            }
            LanProtocol.PKT_EXPLORE_SOLO -> {
                val parts = pkt.payloadJson.split("|")
                val zoneId = parts.firstOrNull().orEmpty()
                val tier = parts.getOrNull(1)?.toIntOrNull() ?: 1
                val res = ConsoleTurnEngine.resolveExpedition(run, GameCatalog.zoneById(zoneId), listOf(playerId), soloMode = true, difficultyTier = tier)
                commitRun(res.run)
            }
            LanProtocol.PKT_EXPLORE_GROUP -> {
                val parts = pkt.payloadJson.split("|")
                val zoneId = parts.firstOrNull().orEmpty()
                val tier = parts.getOrNull(1)?.toIntOrNull() ?: 1
                commitRun(ConsoleTurnEngine.createRequest(run, playerId, RequestKind.EXPEDICION_GRUPAL, zoneId = zoneId, difficultyTier = tier, exclusive = false))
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
            LanProtocol.PKT_DAY_EVENT_CHOICE -> commitRun(ConsoleTurnEngine.applyDayEventChoiceWithResult(run, pkt.payloadJson).run)
            LanProtocol.PKT_END_TURN -> commitRun(ConsoleTurnEngine.advanceDayTurn(run))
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
        _uiState.update { it.copy(run = snap, dayStage = snap.dayStage, screen = nextScreen, isAiLoading = false, aiStatus = "") }
        if (prev.screen == AppScreen.LOBBY && nextScreen == AppScreen.CONSOLE_GAME) {
            resetConsolePlayback(snap)
        } else {
            enqueueNewEntries(snap)
        }
    }

    // --- Turn Actions (ANY player on their turn, strict Stage 1 -> Stage 2 -> Stage 3) ---
    private fun myId(): String = _uiState.value.profile.playerId

    fun dismissPrologue() {
        val s = _uiState.value
        val run = s.run ?: return
        if (s.isAnyClient) {
            sendClientAction(LanProtocol.PKT_DISMISS_PROLOGUE)
            return
        }
        audio.playSfx(SfxType.RADIO_STATIC)
        commitRun(ConsoleTurnEngine.dismissPrologue(run))
    }

    private fun checkStage2ActionAllowed(run: RunSnapshot): Boolean {
        if (run.phase != GamePhase.DIA) return true
        if (run.dayEvent?.resolved != true) {
            _uiState.update { it.copy(toast = "Primero resuelve la Situación del Día (Paso 1).") }
            return false
        }
        if (run.mainActionTaken) {
            _uiState.update { it.copy(toast = "Ya completaste tu única acción principal de este turno.") }
            return false
        }
        return true
    }

    fun upgradeRoom(roomId: String) {
        val s = _uiState.value
        val run = s.run ?: return
        if (!checkStage2ActionAllowed(run)) return
        if (s.isAnyClient) {
            sendClientAction(LanProtocol.PKT_UPGRADE_ROOM, roomId)
            return
        }
        val upgraded = ConsoleTurnEngine.upgradeRoom(run, myId(), roomId)
        audio.playSfx(SfxType.REPAIR)
        if (upgraded.mainActionTaken && !run.mainActionTaken) {
            applyLootToHostIfApplicable(LootOutcome(xpGain = 12), upgraded.nightNumber)
        }
        commitRun(upgraded)
    }

    fun repairBarricade() {
        val s = _uiState.value
        val run = s.run ?: return
        if (!checkStage2ActionAllowed(run)) return
        if (s.isAnyClient) {
            sendClientAction(LanProtocol.PKT_REPAIR)
            return
        }
        val repaired = ConsoleTurnEngine.repairBarricade(run, myId())
        audio.playSfx(SfxType.REPAIR)
        if (repaired.mainActionTaken && !run.mainActionTaken) {
            applyLootToHostIfApplicable(LootOutcome(xpGain = 8), repaired.nightNumber)
        }
        commitRun(repaired)
    }

    fun restInBunker() {
        val s = _uiState.value
        val run = s.run ?: return
        if (!checkStage2ActionAllowed(run)) return
        if (s.isAnyClient) {
            sendClientAction(LanProtocol.PKT_REST)
            return
        }
        audio.playSfx(SfxType.HEAL)
        val res = ConsoleTurnEngine.restInShelter(run, myId())
        applyLootToHostIfApplicable(res.lootOutcome, res.run.nightNumber)
        commitRun(res.run)
    }

    fun guardBunker() {
        val s = _uiState.value
        val run = s.run ?: return
        if (!checkStage2ActionAllowed(run)) return
        if (s.isAnyClient) {
            sendClientAction(LanProtocol.PKT_GUARD)
            return
        }
        audio.playSfx(SfxType.CLICK)
        val res = ConsoleTurnEngine.guardPerimeter(run, myId())
        applyLootToHostIfApplicable(res.lootOutcome, res.run.nightNumber)
        commitRun(res.run)
    }

    fun useItem(item: ResourceItemType) {
        val s = _uiState.value
        val run = s.run ?: return
        if (s.isAnyClient) {
            sendClientAction(LanProtocol.PKT_USE_ITEM, item.name)
            return
        }
        audio.playSfx(SfxType.HEAL)
        commitRun(ConsoleTurnEngine.useConsumable(run, myId(), item))
    }

    fun requestItemFromTeammates(item: ResourceItemType, targetId: String?) {
        val s = _uiState.value
        val run = s.run ?: return
        if (s.isAnyClient) {
            sendClientAction(LanProtocol.PKT_CREATE_REQ, "${item.name}|${targetId.orEmpty()}")
            return
        }
        audio.playSfx(SfxType.ALARM)
        commitRun(ConsoleTurnEngine.createRequest(run, myId(), RequestKind.ARTICULO, itemType = item, targetId = targetId))
        emitConsoleSyncedToast("Solicitud enviada a compañeros.")
    }

    fun respondToRequest(requestId: String, accept: Boolean) {
        val s = _uiState.value
        val run = s.run ?: return
        if (s.isAnyClient) {
            sendClientAction(LanProtocol.PKT_RESPOND_REQ, "$requestId|${if (accept) "1" else "0"}")
            return
        }
        audio.playSfx(if (accept) SfxType.GOOD_EVENT else SfxType.CLICK)
        val res = ConsoleTurnEngine.respondToRequest(run, myId(), requestId, accept)
        applyLootToHostIfApplicable(res.lootOutcome, res.run.nightNumber)
        commitRun(res.run)
    }

    fun exploreSolo(zoneId: String, tier: Int = _uiState.value.selectedExploreTier) {
        val s = _uiState.value
        val run = s.run ?: return
        if (!checkStage2ActionAllowed(run)) return
        val safeTier = tier.coerceIn(1, 5)
        if (s.isAnyClient) {
            sendClientAction(LanProtocol.PKT_EXPLORE_SOLO, "$zoneId|$safeTier")
            return
        }
        val prof = s.profile
        val res = ConsoleTurnEngine.resolveExpedition(
            run = run,
            zone = GameCatalog.zoneById(zoneId),
            participantIds = listOf(myId()),
            soloMode = true,
            difficultyTier = safeTier,
            profileLuck = prof.statSue,
            allowPetOfferNight = prof.nextPetOfferNight,
            hasPetAlready = prof.ownedPet != null || prof.pendingPetOffer != null
        )
        audio.playSfx(SfxType.SHOTGUN)
        applyLootToHostIfApplicable(res.lootOutcome, res.run.nightNumber)
        commitRun(res.run)
    }

    fun inviteGroupExpedition(zoneId: String, tier: Int = _uiState.value.selectedExploreTier) {
        val s = _uiState.value
        val run = s.run ?: return
        if (!checkStage2ActionAllowed(run)) return
        val safeTier = tier.coerceIn(1, 5)
        if (s.isAnyClient) {
            sendClientAction(LanProtocol.PKT_EXPLORE_GROUP, "$zoneId|$safeTier")
            return
        }
        audio.playSfx(SfxType.ALARM)
        commitRun(
            ConsoleTurnEngine.createRequest(
                run = run,
                fromId = myId(),
                kind = RequestKind.EXPEDICION_GRUPAL,
                zoneId = zoneId,
                difficultyTier = safeTier,
                exclusive = false
            )
        )
        emitConsoleSyncedToast("Invitación Nv.$safeTier enviada al grupo.")
    }

    fun requestTurnAiEvent() {
        val s = _uiState.value
        val run = s.run ?: return
        val actor = run.currentTurnSurvivor() ?: return
        if (s.isAnyClient) {
            _uiState.update { it.copy(toast = "Esperando la situación del anfitrión.") }
            return
        }
        audio.playSfx(SfxType.RADIO_STATIC)
        val generated = LocalEventDeck.generateEvent(run, actor)
        val updatedKeys = (run.recentEventKeys + generated.coreKey).takeLast(32)
        commitRun(run.copy(dayEvent = generated.event, recentEventKeys = updatedKeys, dayStage = DayStage.SITUACION))
        _uiState.update {
            it.copy(
                isAiLoading = false,
                aiStatus = "",
                errorBanner = null,
                dayStage = DayStage.SITUACION
            )
        }
        audio.speakCharacter(actor.roleId, generated.event.title, force = true)
    }

    fun resolveDayEventChoice(choiceId: String) {
        val s = _uiState.value
        val run = s.run ?: return
        if (s.isAnyClient) {
            sendClientAction(LanProtocol.PKT_DAY_EVENT_CHOICE, choiceId)
            return
        }
        audio.playSfx(SfxType.GOOD_EVENT)
        val res = ConsoleTurnEngine.applyDayEventChoiceWithResult(run, choiceId)
        applyLootToHostIfApplicable(res.lootOutcome, res.run.nightNumber)
        commitRun(res.run)
    }

    fun endTurn() {
        val s = _uiState.value
        val run = s.run ?: return
        if (run.phase == GamePhase.DIA && !run.mainActionTaken) {
            _uiState.update { it.copy(toast = "Completa tu Acción Principal antes de terminar tu turno.") }
            return
        }
        if (s.isAnyClient) {
            sendClientAction(LanProtocol.PKT_END_TURN)
            return
        }
        audio.playSfx(SfxType.CLICK)
        val next = ConsoleTurnEngine.advanceDayTurn(run)
        commitRun(next)
        if (next.phase == GamePhase.NOCHE) {
            audio.playSfx(SfxType.ALARM)
        }
        _uiState.update { it.copy(activeTab = ConsoleTab.CONSOLA) }
    }

    fun takeNightAction(action: NightAction) {
        val s = _uiState.value
        val run = s.run ?: return
        val me = run.survivors.firstOrNull { it.id == myId() }
        if (action == NightAction.HABILIDAD && me != null) {
            if (me.skillCooldownLeft > 0) {
                _uiState.update { it.copy(toast = "Habilidad en recarga: faltan ${me.skillCooldownLeft} ronda(s).") }
                return
            }
        }
        if (s.isAnyClient) {
            sendClientAction(LanProtocol.PKT_NIGHT_ACTION, action.name)
            return
        }
        audio.playSfx(
            when (action) {
                NightAction.DISPARAR -> SfxType.SHOTGUN
                NightAction.HABILIDAD -> SfxType.SKILL
                NightAction.CURAR, NightAction.ANTIBIOTICO -> SfxType.HEAL
                NightAction.REPARAR -> SfxType.REPAIR
                else -> SfxType.ZOMBIE_GROAN
            }
        )
        val res = ConsoleTurnEngine.takeNightAction(run, myId(), action)
        applyLootToHostIfApplicable(res.lootOutcome, res.run.nightNumber)
        commitRun(res.run)
        if (res.run.runEnded) {
            audio.playSfx(if (res.run.runVictory50) SfxType.VICTORY else SfxType.GAME_OVER)
            if (!_uiState.value.isConsoleWriting && pendingQueue.isEmpty()) {
                _uiState.update { it.copy(screen = AppScreen.GAME_OVER) }
            }
        }
    }

    fun surrenderCampaign() {
        val s = _uiState.value
        val run = s.run ?: return
        if (s.isAnyClient) {
            sendClientAction(LanProtocol.PKT_SURRENDER)
            return
        }
        aiRequestJob?.cancel()
        aiRequestJob = null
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
                emitConsoleSyncedToast(messages.first())
            }
        }
    }

    /**
     * Unified live turn loop for AI survivors:
     * - Waits strictly until the console finishes writing every queued line!
     * - Resolves AI-targeted PendingRequests step-by-step.
     * - Pauses immediately whenever ANY unresolved PendingRequest awaits a living human!
     * - Executes the current AI survivor's Day turn live (Stage 0 -> 1 -> 2 -> next) so the player watches everything happen turn-by-turn.
     */
    private fun scheduleLiveAiLoopIfNeeded() {
        val state = _uiState.value
        if (state.isAnyClient) return
        if (state.isConsoleWriting || pendingQueue.isNotEmpty()) return
        val run = state.run ?: return
        if (run.runEnded) return

        val waitingForHuman = run.pendingRequests.any { r ->
            !r.resolved && r.currentTargetId != null &&
                run.survivors.any { it.id == r.currentTargetId && it.isHuman && it.lifeStatus == LifeStatus.VIVO }
        }
        if (waitingForHuman) return

        val hasAiRequest = run.pendingRequests.any { r ->
            !r.resolved && r.currentTargetId != null &&
                run.survivors.any { it.id == r.currentTargetId && !it.isHuman && it.lifeStatus == LifeStatus.VIVO }
        }
        val currentTurn = run.currentTurnSurvivor()
        val isAiDayTurn = run.phase == GamePhase.DIA && currentTurn != null && (!currentTurn.isHuman || currentTurn.lifeStatus != LifeStatus.VIVO)

        if ((!hasAiRequest && !isAiDayTurn) || aiRequestJob?.isActive == true) return

        aiRequestJob = viewModelScope.launch {
            while (true) {
                while (_uiState.value.isConsoleWriting || pendingQueue.isNotEmpty()) {
                    delay(120L)
                }
                delay(AI_STEP_DELAY_MS)
                while (_uiState.value.isConsoleWriting || pendingQueue.isNotEmpty()) {
                    delay(120L)
                }

                val curState = _uiState.value
                if (curState.isAnyClient) break
                val curRun = curState.run ?: break
                if (curRun.runEnded) break

                val pauseForHuman = curRun.pendingRequests.any { r ->
                    !r.resolved && r.currentTargetId != null &&
                        curRun.survivors.any { it.id == r.currentTargetId && it.isHuman && it.lifeStatus == LifeStatus.VIVO }
                }
                if (pauseForHuman) {
                    audio.playSfx(SfxType.ALARM)
                    break
                }

                val aiReq = curRun.pendingRequests.firstOrNull { r ->
                    !r.resolved && r.currentTargetId != null &&
                        curRun.survivors.any { it.id == r.currentTargetId && !it.isHuman && it.lifeStatus == LifeStatus.VIVO }
                }
                if (aiReq != null) {
                    val targetId = aiReq.currentTargetId ?: break
                    val accept = ConsoleTurnEngine.decideAiRequestResponse(curRun, aiReq, targetId)
                    audio.playSfx(if (accept) SfxType.GOOD_EVENT else SfxType.CLICK)
                    val res = ConsoleTurnEngine.respondToRequest(curRun, targetId, aiReq.id, accept)
                    applyLootToHostIfApplicable(res.lootOutcome, res.run.nightNumber)
                    commitRun(res.run)
                    continue
                }

                val actor = curRun.currentTurnSurvivor() ?: break
                if (curRun.phase == GamePhase.DIA && (!actor.isHuman || actor.lifeStatus != LifeStatus.VIVO)) {
                    val stepRes = ConsoleTurnEngine.stepNextAiDayPhase(curRun)
                    applyLootToHostIfApplicable(stepRes.lootOutcome, stepRes.run.nightNumber)
                    if (stepRes.run.phase == GamePhase.NOCHE && curRun.phase == GamePhase.DIA) {
                        audio.playSfx(SfxType.ALARM)
                    } else {
                        audio.playSfx(SfxType.CLICK)
                    }
                    commitRun(stepRes.run)
                } else {
                    break
                }
            }
        }
    }

    private fun commitRun(run: RunSnapshot) {
        var profToSave: PlayerProfileState? = null
        _uiState.update { state ->
            val nextProf = if (!state.isAnyClient && run.sharedScrap != state.profile.personalScrap) {
                state.profile.copy(personalScrap = run.sharedScrap.coerceAtLeast(0)).also { profToSave = it }
            } else {
                state.profile
            }
            state.copy(profile = nextProf, run = run, dayStage = run.dayStage)
        }
        enqueueNewEntries(run)
        if (_uiState.value.netMode == NetMode.HOST) hostServer.broadcastRun(run)
        if (_uiState.value.netMode == NetMode.ONLINE_HOST) pushOnlineSnapshot(run)
        viewModelScope.launch {
            repo.saveRun(run)
            profToSave?.let { repo.saveProfile(it) }
        }
        scheduleLiveAiLoopIfNeeded()
    }

    override fun onCleared() {
        super.onCleared()
        Firebase.auth.removeAuthStateListener(authListener)
        typewriterJob?.cancel()
        aiRequestJob?.cancel()
        onlineRoomJob?.cancel()
        onlineActionsJob?.cancel()
        hostServer.stop()
        lanClient.stopDiscovery()
        lanClient.disconnect()
        audio.release()
    }
}
