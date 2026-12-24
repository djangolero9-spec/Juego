package com.example.vm

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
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

enum class AppScreen {
    TITLE, EQUIPMENT, LOBBY, CONSOLE_GAME, GAME_OVER
}

enum class ConsoleTab(val label: String) {
    CONSOLA("Tablero")
}

enum class FloatingPanel {
    NONE, EXPLORE, SUPPLIES, REFUGIO, ACTIONS
}

enum class NetMode {
    SOLO, HOST, CLIENT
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
    val openPanel: FloatingPanel = FloatingPanel.NONE,
    val dayStage: DayStage = DayStage.SITUACION,
    val selectedExploreTier: Int = 1,
    val exploreTierPicked: Boolean = false,
    val equipmentInitialTab: Int = 0,
    val netMode: NetMode = NetMode.SOLO,
    val activeProfileSlot: Int = 1,
    val profileSlots: List<ProfileSlotItem> = emptyList(),
    val needsFirstProfileSetup: Boolean = false,
    val showOptionsDialog: Boolean = false,
    val showCreateProfileSlot: Int? = null,
    val profile: PlayerProfileState = PlayerProfileState(),
    val run: RunSnapshot? = null,
    val visibleConsoleLog: List<ConsoleEntry> = emptyList(),
    val typingEntry: ConsoleEntry? = null,
    val typingText: String = "",
    val queuedEntriesCount: Int = 0,
    val savedRunSummary: SavedRunEntity? = null,
    val savedCampaigns: List<SavedCampaignSlot> = emptyList(),
    val discoveredRooms: List<DiscoveredRoom> = emptyList(),
    val hostIp: String = "127.0.0.1",
    val hostPort: Int = LanProtocol.DEFAULT_PORT,
    val lastLanIp: String = "",
    val lastLanPort: Int = LanProtocol.DEFAULT_PORT,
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
    val musicEnabled: Boolean = true,
    val voiceEnabled: Boolean = false,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.ALTA
) {
    val isAnyClient: Boolean get() = netMode == NetMode.CLIENT
    val isAnyHost: Boolean get() = netMode == NetMode.HOST
    val isConsoleWriting: Boolean get() = typingEntry != null || queuedEntriesCount > 0
    val hasLastLanSession: Boolean get() = lastLanIp.isNotBlank()
}

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val db = GameDatabase.getInstance(application)
    private val repo = GameRepository(db.gameDao())
    val audio = VoiceAndSfxEngine(application)

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private val knownEntryIds = LinkedHashSet<String>()
    private val pendingQueue = ArrayDeque<ConsoleEntry>()
    private val pendingToasts = ArrayDeque<String>()
    private var typewriterJob: Job? = null
    private var aiRequestJob: Job? = null

    private companion object {
        const val PREFS_NAME = "frecuencia_cero_prefs"
        const val KEY_ACTIVE_SLOT = "active_profile_slot"
        const val KEY_SOUND = "sound_enabled"
        const val KEY_MUSIC = "music_enabled"
        const val KEY_VOICE = "voice_enabled"
        const val KEY_GRAPHICS = "graphics_quality"
        const val KEY_LAST_LAN_IP = "last_lan_ip"
        const val KEY_LAST_LAN_PORT = "last_lan_port"
        const val KEY_SETUP_DONE = "first_profile_setup_done"
        const val TYPEWRITER_CHAR_DELAY_MS = 32L
        const val TYPEWRITER_ENTRY_PAUSE_MS = 850L
        const val AI_STEP_DELAY_MS = 850L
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
        val savedSound = prefs.getBoolean(KEY_SOUND, true)
        val savedMusic = prefs.getBoolean(KEY_MUSIC, true)
        val savedVoice = prefs.getBoolean(KEY_VOICE, false)
        val savedGfx = runCatching {
            GraphicsQuality.valueOf(prefs.getString(KEY_GRAPHICS, GraphicsQuality.ALTA.name) ?: GraphicsQuality.ALTA.name)
        }.getOrDefault(GraphicsQuality.ALTA)
        val savedSlot = prefs.getInt(KEY_ACTIVE_SLOT, 1).coerceIn(1, 3)
        val lastIp = prefs.getString(KEY_LAST_LAN_IP, "").orEmpty()
        val lastPort = prefs.getInt(KEY_LAST_LAN_PORT, LanProtocol.DEFAULT_PORT)

        audio.soundEnabled = savedSound
        audio.musicEnabled = savedMusic
        audio.voiceEnabled = savedVoice

        _uiState.update {
            it.copy(
                activeProfileSlot = savedSlot,
                soundEnabled = savedSound,
                musicEnabled = savedMusic,
                voiceEnabled = savedVoice,
                graphicsQuality = savedGfx,
                lastLanIp = lastIp,
                lastLanPort = lastPort
            )
        }

        viewModelScope.launch {
            val all = repo.loadAllProfiles()
            val setupDone = prefs.getBoolean(KEY_SETUP_DONE, false)
            if (all.isEmpty() && !setupDone) {
                _uiState.update {
                    it.copy(
                        profileSlots = emptyList(),
                        needsFirstProfileSetup = true,
                        showCreateProfileSlot = 1
                    )
                }
            } else {
                val activeSlot = all.firstOrNull { it.slot == savedSlot }?.slot
                    ?: all.firstOrNull()?.slot
                    ?: 1
                val loaded = repo.loadOrCreateProfile(activeSlot)
                val updatedAll = repo.loadAllProfiles()
                prefs.edit().putInt(KEY_ACTIVE_SLOT, activeSlot).putBoolean(KEY_SETUP_DONE, true).apply()
                _uiState.update {
                    it.copy(
                        activeProfileSlot = activeSlot,
                        profile = loaded,
                        profileSlots = updatedAll,
                        needsFirstProfileSetup = false
                    )
                }
            }
        }
        viewModelScope.launch {
            repo.allProfilesFlow.collect { slots ->
                _uiState.update { it.copy(profileSlots = slots) }
            }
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

    // --- Options & 3 Persistent Profiles ---
    fun openOptions() {
        audio.playSfx(SfxType.CLICK)
        _uiState.update { it.copy(showOptionsDialog = true) }
    }

    fun closeOptions() {
        audio.playSfx(SfxType.CLICK)
        _uiState.update { it.copy(showOptionsDialog = false) }
    }

    fun openCreateProfileDialog(slot: Int) {
        audio.playSfx(SfxType.CLICK)
        _uiState.update { it.copy(showCreateProfileSlot = slot.coerceIn(1, 3)) }
    }

    fun closeCreateProfileDialog() {
        if (_uiState.value.needsFirstProfileSetup) return
        _uiState.update { it.copy(showCreateProfileSlot = null) }
    }

    fun createProfileInSlot(slot: Int, alias: String, gender: SurvivorGender, roleId: RoleId) {
        val safeSlot = slot.coerceIn(1, 3)
        val cleanAlias = alias.trim().take(18).ifBlank {
            if (gender == SurvivorGender.MUJER) "Elena" else "Marco"
        }
        val base = ProfileProgression.selectRole(
            PlayerProfileState(
                playerId = java.util.UUID.randomUUID().toString().take(12),
                alias = cleanAlias,
                gender = gender,
                roleId = roleId,
                personalScrap = 35
            ),
            roleId
        )
        prefs.edit().putInt(KEY_ACTIVE_SLOT, safeSlot).putBoolean(KEY_SETUP_DONE, true).apply()
        audio.playSfx(SfxType.LEVEL_UP)
        viewModelScope.launch {
            repo.saveProfile(base, safeSlot)
            val all = repo.loadAllProfiles()
            _uiState.update {
                it.copy(
                    activeProfileSlot = safeSlot,
                    profile = base,
                    profileSlots = all,
                    needsFirstProfileSetup = false,
                    showCreateProfileSlot = null,
                    toast = "Perfil $safeSlot creado: $cleanAlias · ${roleId.displayName}"
                )
            }
        }
    }

    fun switchProfileSlot(slot: Int) {
        val safeSlot = slot.coerceIn(1, 3)
        audio.playSfx(SfxType.CLICK)
        viewModelScope.launch {
            val loaded = repo.loadOrCreateProfile(safeSlot)
            prefs.edit().putInt(KEY_ACTIVE_SLOT, safeSlot).apply()
            _uiState.update {
                it.copy(
                    activeProfileSlot = safeSlot,
                    profile = loaded,
                    toast = "Perfil activo: ${loaded.alias} (Nv.${loaded.level})"
                )
            }
        }
    }

    fun deleteProfileSlot(slot: Int) {
        val safeSlot = slot.coerceIn(1, 3)
        val slots = _uiState.value.profileSlots
        if (slots.size <= 1) {
            _uiState.update { it.copy(toast = "Debes mantener al menos un perfil activo.") }
            return
        }
        audio.playSfx(SfxType.CLICK)
        viewModelScope.launch {
            repo.deleteProfile(safeSlot)
            val remaining = repo.loadAllProfiles()
            if (_uiState.value.activeProfileSlot == safeSlot && remaining.isNotEmpty()) {
                val next = remaining.first()
                prefs.edit().putInt(KEY_ACTIVE_SLOT, next.slot).apply()
                _uiState.update {
                    it.copy(
                        activeProfileSlot = next.slot,
                        profile = next.profile,
                        profileSlots = remaining,
                        toast = "Perfil $safeSlot eliminado. Activo: ${next.profile.alias}"
                    )
                }
            } else {
                _uiState.update { it.copy(profileSlots = remaining, toast = "Perfil $safeSlot eliminado.") }
            }
        }
    }

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        audio.soundEnabled = next
        prefs.edit().putBoolean(KEY_SOUND, next).apply()
        _uiState.update { it.copy(soundEnabled = next) }
        if (next) audio.playSfx(SfxType.CLICK)
    }

    fun toggleMusic() {
        val next = !_uiState.value.musicEnabled
        audio.musicEnabled = next
        prefs.edit().putBoolean(KEY_MUSIC, next).apply()
        _uiState.update { it.copy(musicEnabled = next) }
    }

    fun toggleVoice() {
        val next = !_uiState.value.voiceEnabled
        audio.voiceEnabled = next
        prefs.edit().putBoolean(KEY_VOICE, next).apply()
        _uiState.update { it.copy(voiceEnabled = next) }
    }

    fun setGraphicsQuality(quality: GraphicsQuality) {
        audio.playSfx(SfxType.CLICK)
        prefs.edit().putString(KEY_GRAPHICS, quality.name).apply()
        _uiState.update { it.copy(graphicsQuality = quality) }
    }

    // --- Floating Menus & Navigation ---
    fun setFloatingPanel(panel: FloatingPanel) {
        audio.playSfx(SfxType.CLICK)
        _uiState.update {
            it.copy(
                openPanel = panel,
                exploreTierPicked = if (panel == FloatingPanel.EXPLORE) false else it.exploreTierPicked
            )
        }
    }

    fun closeFloatingPanel() {
        audio.playSfx(SfxType.CLICK)
        _uiState.update { it.copy(openPanel = FloatingPanel.NONE, exploreTierPicked = false) }
    }

    fun selectExploreTier(tier: Int) {
        audio.playSfx(SfxType.CLICK)
        _uiState.update { it.copy(selectedExploreTier = tier.coerceIn(1, 3), exploreTierPicked = true) }
    }

    fun resetExploreTierPick() {
        audio.playSfx(SfxType.CLICK)
        _uiState.update { it.copy(exploreTierPicked = false) }
    }

    fun setDayStage(stage: DayStage) {
        _uiState.update { it.copy(dayStage = stage) }
    }

    fun openEquipment(tabIndex: Int = 0) {
        audio.playSfx(SfxType.CLICK)
        _uiState.update {
            it.copy(
                equipmentInitialTab = tabIndex.coerceIn(0, 2),
                screen = AppScreen.EQUIPMENT,
                openPanel = FloatingPanel.NONE,
                errorBanner = null
            )
        }
    }

    fun navigate(screen: AppScreen) {
        audio.playSfx(SfxType.CLICK)
        _uiState.update { it.copy(screen = screen, errorBanner = null, openPanel = FloatingPanel.NONE) }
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
            if (pendingToasts.lastOrNull() != msg) pendingToasts.addLast(msg)
        } else {
            _uiState.update { it.copy(toast = msg) }
        }
    }

    private fun flushPendingToastIfReady() {
        if (_uiState.value.isConsoleWriting || pendingQueue.isNotEmpty()) return
        if (_uiState.value.toast != null) return
        if (pendingToasts.isNotEmpty()) {
            _uiState.update { it.copy(toast = pendingToasts.removeFirst()) }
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
                while (idx < txt.length) {
                    idx = (idx + 1).coerceAtMost(txt.length)
                    _uiState.update { it.copy(typingText = txt.substring(0, idx)) }
                    if (idx % 7 == 0) {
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
                delay(900L)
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
            entry.tag == ConsoleTag.INFECCION || "mordida" in lower || "mordió" in lower -> SfxType.BITE
            "sangrado" in lower || "fractura" in lower || "herida" in lower -> SfxType.WOUND
            "sv" in lower && "+" in entry.text -> SfxType.RADIATION_GEIGER
            "abatid" in lower -> SfxType.ZOMBIE_KILL
            entry.tag == ConsoleTag.COMBATE && "golpe" in lower -> SfxType.MELEE_HIT
            entry.tag == ConsoleTag.COMBATE && "dispar" in lower -> SfxType.RIFLE
            entry.tag == ConsoleTag.AMANECER -> SfxType.DAWN
            entry.tag == ConsoleTag.BOTIN || entry.tag == ConsoleTag.GANANCIA -> SfxType.LOOT
            entry.tag == ConsoleTag.HISTORIA && "carta" in lower -> SfxType.CARD_FLIP
            entry.tag == ConsoleTag.HISTORIA -> SfxType.RADIO_STATIC
            entry.tag == ConsoleTag.PETICION -> SfxType.ALARM
            entry.tag == ConsoleTag.MASCOTA -> SfxType.PET_BARK
            else -> return
        }
        audio.playSfx(sfx)
    }

    // --- Progression, Dual-Weapon Armory, Armor & Pet (trained with Alimento de Mascota!) ---
    fun spendStat(key: StatKey) {
        val cur = _uiState.value.profile
        val cost = ProfileProgression.statUpgradeCost(ProfileProgression.currentInvested(cur, key))
        if (cur.statPoints < cost) {
            _uiState.update { it.copy(toast = "Necesitas $cost punto(s) para subir ${key.label}.") }
            return
        }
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

    fun recycleWeapon(weaponId: String) {
        val (u, msg) = ProfileProgression.recycleWeapon(_uiState.value.profile, weaponId)
        audio.playSfx(SfxType.LOOT)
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

    fun recycleArmor(armorId: String) {
        val (u, msg) = ProfileProgression.recycleArmor(_uiState.value.profile, armorId)
        audio.playSfx(SfxType.LOOT)
        saveAndSyncProfile(u)
        _uiState.update { it.copy(toast = msg) }
    }

    fun adoptPet(customName: String) {
        val u = ProfileProgression.adoptPendingPet(_uiState.value.profile, customName)
        audio.playSfx(SfxType.PET_BARK)
        saveAndSyncProfile(u)
        _uiState.update { it.copy(toast = "¡Adoptaste a ${u.ownedPet?.customName ?: "tu mascota"}!") }
    }

    fun rejectPet() {
        val night = _uiState.value.run?.nightNumber ?: 1
        val u = ProfileProgression.rejectPendingPet(_uiState.value.profile, night)
        saveAndSyncProfile(u)
        _uiState.update { it.copy(toast = "Dejaste ir a la mascota.") }
    }

    fun upgradePet() {
        val s = _uiState.value
        val availableFood = s.run?.petFood ?: 0
        val (nextProf, foodSpent, msg) = ProfileProgression.upgradePetWithFood(s.profile, availableFood)
        if (foodSpent > 0 && s.run != null) {
            audio.playSfx(SfxType.PET_FOOD)
            val nextRun = s.run.copy(petFood = (s.run.petFood - foodSpent).coerceAtLeast(0))
            saveAndSyncProfile(nextProf)
            commitRun(nextRun)
        } else {
            audio.playSfx(SfxType.CLICK)
        }
        _uiState.update { it.copy(toast = msg) }
    }

    fun selectActivePet(petId: String) {
        val (u, msg) = ProfileProgression.selectActivePet(_uiState.value.profile, petId)
        audio.playSfx(SfxType.PET_BARK)
        saveAndSyncProfile(u)
        _uiState.update { it.copy(toast = msg) }
    }

    fun fusePet(petId: String) {
        val (u, msg) = ProfileProgression.fusePetsOfSameSpecies(_uiState.value.profile, petId)
        audio.playSfx(SfxType.LEVEL_UP)
        saveAndSyncProfile(u)
        _uiState.update { it.copy(toast = msg) }
    }

    private fun updateProfile(transform: (PlayerProfileState) -> PlayerProfileState) {
        saveAndSyncProfile(transform(_uiState.value.profile))
    }

    private fun saveAndSyncProfile(updated: PlayerProfileState) {
        val slot = _uiState.value.activeProfileSlot
        var runToPersist: RunSnapshot? = null
        _uiState.update { state ->
            val updatedRun = state.run?.let { run ->
                val me = GameCatalog.buildSurvivorFromProfile(updated, isHost = !state.isAnyClient)
                val synced = run.copy(
                    sharedScrap = if (!state.isAnyClient) updated.personalScrap.coerceAtLeast(0) else run.sharedScrap,
                    survivors = run.survivors.map { s ->
                        if (s.id == updated.playerId) {
                            me.copy(
                                ammo = s.ammo,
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
                if (synced.sharedScrap != run.sharedScrap) runToPersist = synced
                synced
            }
            state.copy(profile = updated, run = updatedRun)
        }
        viewModelScope.launch {
            repo.saveProfile(updated, slot)
            runToPersist?.let { repo.saveRun(it) }
        }
    }

    // --- Starting / Continuing / Deleting Campaign Slots (uses active profile directly!) ---
    fun startSoloRun(roomName: String? = null) {
        leaveAllMultiplayer()
        val effectiveProf = _uiState.value.profile
        val cleanName = roomName?.trim()?.take(20).orEmpty().ifBlank { "${effectiveProf.alias}-Búnker" }
        val me = GameCatalog.buildSurvivorFromProfile(effectiveProf, isHost = true)
        val run = ConsoleTurnEngine.startNewRun(
            roomName = cleanName,
            isMultiplayer = false,
            betrayalEnabled = true,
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
                openPanel = FloatingPanel.NONE,
                dayStage = run.dayStage,
                selectedExploreTier = 1,
                exploreTierPicked = false
            )
        }
        audio.playSfx(SfxType.EXPLOSION)
        viewModelScope.launch { repo.saveProfile(savedProf, _uiState.value.activeProfileSlot) }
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
            val prof = _uiState.value.profile
            val me = GameCatalog.buildSurvivorFromProfile(prof, isHost = true)
            val fixed = saved.copy(
                sharedScrap = prof.personalScrap.coerceAtLeast(0),
                survivors = saved.survivors.map {
                    if (it.isHost) me.copy(
                        ammo = it.ammo,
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
                    run = fixed,
                    screen = if (fixed.runEnded) AppScreen.GAME_OVER else AppScreen.CONSOLE_GAME,
                    activeTab = ConsoleTab.CONSOLA,
                    openPanel = FloatingPanel.NONE,
                    dayStage = fixed.dayStage
                )
            }
            resetConsolePlayback(fixed)
            scheduleLiveAiLoopIfNeeded()
        }
    }

    fun deleteCampaignSlot(runId: String) {
        viewModelScope.launch { repo.deleteRun(runId) }
        _uiState.update {
            it.copy(
                run = if (it.run?.sessionId == runId) null else it.run,
                toast = "Campaña eliminada."
            )
        }
    }

    // --- Local Wi-Fi LAN Hosting, Auto-Discovery & Reconnect ---
    fun setLobbyOptions(roomName: String? = null) {
        _uiState.update { it.copy(lobbyRoomName = roomName?.take(20) ?: it.lobbyRoomName) }
    }

    fun openHostLobby() {
        leaveAllMultiplayer()
        val prof = _uiState.value.profile
        val me = GameCatalog.buildSurvivorFromProfile(prof, isHost = true)
        val draft = ConsoleTurnEngine.startNewRun(_uiState.value.lobbyRoomName, true, true, listOf(me))
            .copy(sharedScrap = prof.personalScrap.coerceAtLeast(0))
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

    fun refreshLanDiscovery() {
        audio.playSfx(SfxType.RADIO_STATIC)
        lanClient.stopDiscovery()
        lanClient.startDiscovery()
        _uiState.update { it.copy(toast = "Escaneando salas Wi-Fi locales…") }
    }

    fun connectToHost(ip: String, port: Int) {
        val cleanIp = ip.trim()
        val prof = _uiState.value.profile
        val payload = buildJoinPayload(prof)
        prefs.edit().putString(KEY_LAST_LAN_IP, cleanIp).putInt(KEY_LAST_LAN_PORT, port).apply()
        _uiState.update { it.copy(clientConnecting = true, errorBanner = null, lastLanIp = cleanIp, lastLanPort = port) }
        lanClient.connect(cleanIp, port, payload)
    }

    fun reconnectLastLan() {
        val ip = _uiState.value.lastLanIp
        val port = _uiState.value.lastLanPort
        if (ip.isBlank()) return
        audio.playSfx(SfxType.RADIO_STATIC)
        _uiState.update { it.copy(netMode = NetMode.CLIENT, screen = AppScreen.LOBBY, clientConnecting = true, errorBanner = null) }
        lanClient.connect(ip, port, buildJoinPayload(_uiState.value.profile))
    }

    fun launchHostMatch() {
        val run = _uiState.value.run ?: return
        val updated = run.copy(roomName = _uiState.value.lobbyRoomName, betrayalEnabled = true)
        commitRun(updated)
        resetConsolePlayback(updated)
        _uiState.update { it.copy(screen = AppScreen.CONSOLE_GAME, openPanel = FloatingPanel.NONE, dayStage = DayStage.SITUACION) }
    }

    fun enterMatchAsClient() {
        _uiState.value.run?.let { resetConsolePlayback(it) }
        _uiState.update { it.copy(screen = AppScreen.CONSOLE_GAME, openPanel = FloatingPanel.NONE, dayStage = DayStage.SITUACION) }
    }

    private fun buildJoinPayload(prof: PlayerProfileState): LanJoinPayload {
        val computed = ProfileProgression.computeStats(prof)
        val wOwned = prof.ownedWeapons.firstOrNull { it.weaponId == prof.equippedWeaponId } ?: prof.ownedWeapons.first()
        val wDef = GameCatalog.weaponById(wOwned.weaponId)
        val pet = prof.effectiveActivePet()
        val startAmmo = 16 + (if (prof.roleId == RoleId.POLICIA) 4 else 0) + (prof.level / 2)
        return LanJoinPayload(
            playerId = prof.playerId, name = prof.alias, gender = prof.gender, roleId = prof.roleId,
            level = prof.level, maxHp = computed.maxHp, attack = computed.attack, defense = computed.defense,
            critChance = computed.critChance, radiationResistance = computed.defense, noiseReduce = 0,
            ammo = startAmmo,
            weaponName = wDef.name, weaponRarity = wOwned.rarity, weaponStars = wOwned.qualityStars,
            weaponUpgrade = wOwned.upgradeLevel, isMelee = wDef.isMelee,
            petName = pet?.customName, petSpecies = pet?.species, petBonusAtq = pet?.bonusAtq ?: 0,
            petBonusDef = pet?.bonusDef ?: 0, petBonusAntiStress = pet?.bonusAntiStress ?: 0, petBonusLoot = pet?.bonusLoot ?: 0
        )
    }

    private fun sendClientAction(type: String, payloadJson: String = "") {
        val s = _uiState.value
        if (s.netMode == NetMode.CLIENT) {
            lanClient.send(LanPacket(type = type, senderId = myId(), payloadJson = payloadJson))
        }
    }

    fun leaveLan() = leaveAllMultiplayer()

    fun leaveAllMultiplayer() {
        aiRequestJob?.cancel()
        aiRequestJob = null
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
                val existing = run.survivors.firstOrNull { it.id == j.playerId }
                if (existing != null) {
                    // Rejoin after minimize/reopen: resend current state immediately without resetting!
                    hostServer.broadcastRun(run)
                    return
                }
                val survivor = SurvivorState(
                    id = j.playerId, name = j.name, gender = j.gender, roleId = j.roleId, isHuman = true, isHost = false,
                    level = j.level, maxHp = j.maxHp, hp = j.maxHp, attack = j.attack, defense = j.defense,
                    critChance = j.critChance, radiationResistance = j.defense, noiseReduce = 0,
                    ammo = j.ammo,
                    weaponName = j.weaponName, weaponRarity = j.weaponRarity, weaponStars = j.weaponStars,
                    weaponUpgrade = j.weaponUpgrade, isMelee = j.isMelee, petName = j.petName,
                    petSpecies = j.petSpecies, petBonusAtq = j.petBonusAtq, petBonusDef = j.petBonusDef,
                    petBonusAntiStress = j.petBonusAntiStress, petBonusLoot = j.petBonusLoot
                )
                val humans = run.survivors.filter { it.isHuman && it.id != j.playerId } + survivor
                val avgLvl = humans.map { it.level }.average().toInt().coerceAtLeast(1)
                val aiFill = GameCatalog.buildAiSurvivors(
                    excludeIds = humans.map { it.id }.toSet(),
                    neededCount = (GameCatalog.TOTAL_SURVIVORS - humans.size).coerceAtLeast(0),
                    excludedRoles = humans.map { it.roleId }.toSet(),
                    targetLevel = avgLvl
                )
                val updated = ConsoleTurnEngine.log(
                    run.copy(survivors = (humans + aiFill).take(GameCatalog.TOTAL_SURVIVORS)),
                    ConsoleTag.SISTEMA, j.name,
                    "se conectó por Wi-Fi (${j.roleId.displayName})."
                )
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
                commitRun(ConsoleTurnEngine.startExpeditionCombat(run, GameCatalog.zoneById(zoneId), listOf(playerId), soloMode = true, difficultyTier = tier))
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
                val reqAmt = if (item == ResourceItemType.MUNICION) 4 else 1
                commitRun(ConsoleTurnEngine.createRequest(run, playerId, RequestKind.ARTICULO, itemType = item, targetId = targetId, amount = reqAmt))
            }
            LanProtocol.PKT_RESPOND_REQ -> {
                val parts = pkt.payloadJson.split("|")
                val reqId = parts.firstOrNull() ?: return
                val accept = parts.getOrNull(1) == "1"
                val res = ConsoleTurnEngine.respondToRequest(run, playerId, reqId, accept)
                commitRun(res.run)
            }
            LanProtocol.PKT_DAY_EVENT_CHOICE -> commitRun(ConsoleTurnEngine.applyDayEventChoiceWithResult(run, pkt.payloadJson).run)
            LanProtocol.PKT_REQUEST_DAY_EVENT -> {
                val actor = run.currentTurnSurvivor() ?: run.survivors.firstOrNull { it.id == playerId } ?: return
                val generated = LocalEventDeck.generateEvent(run, actor)
                val updatedKeys = (run.recentEventKeys + generated.coreKey).takeLast(150)
                commitRun(run.copy(dayEvent = generated.event, recentEventKeys = updatedKeys, dayStage = DayStage.SITUACION))
            }
            LanProtocol.PKT_EXPEDITION_RETREAT -> {
                commitRun(ConsoleTurnEngine.retreatFromExpedition(run, playerId))
            }
            LanProtocol.PKT_END_TURN -> commitRun(ConsoleTurnEngine.advanceDayTurn(run))
            LanProtocol.PKT_NIGHT_ACTION -> runCatching { NightAction.valueOf(pkt.payloadJson) }.getOrNull()?.let {
                val res = if (run.expeditionCombat.active) {
                    ConsoleTurnEngine.takeExpeditionAction(run, playerId, it, hasPetAlready = false)
                } else {
                    ConsoleTurnEngine.takeNightAction(run, playerId, it)
                }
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

    // --- Turn Actions ---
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
            _uiState.update { it.copy(toast = "Primero saca y resuelve la carta del día.") }
            return false
        }
        if (run.mainActionTaken) {
            _uiState.update { it.copy(toast = "Ya completaste tu acción principal de este turno.") }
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
            closeFloatingPanel()
            return
        }
        val upgraded = ConsoleTurnEngine.upgradeRoom(run, myId(), roomId)
        audio.playSfx(SfxType.REPAIR)
        if (upgraded.mainActionTaken && !run.mainActionTaken) {
            applyLootToHostIfApplicable(LootOutcome(xpGain = 12), upgraded.nightNumber)
        }
        closeFloatingPanel()
        commitRun(upgraded)
    }

    fun repairBarricade() {
        val s = _uiState.value
        val run = s.run ?: return
        if (!checkStage2ActionAllowed(run)) return
        if (s.isAnyClient) {
            sendClientAction(LanProtocol.PKT_REPAIR)
            closeFloatingPanel()
            return
        }
        val repaired = ConsoleTurnEngine.repairBarricade(run, myId())
        audio.playSfx(SfxType.REPAIR)
        if (repaired.mainActionTaken && !run.mainActionTaken) {
            applyLootToHostIfApplicable(LootOutcome(xpGain = 8), repaired.nightNumber)
        }
        closeFloatingPanel()
        commitRun(repaired)
    }

    fun restInBunker() {
        val s = _uiState.value
        val run = s.run ?: return
        if (!checkStage2ActionAllowed(run)) return
        if (s.isAnyClient) {
            sendClientAction(LanProtocol.PKT_REST)
            closeFloatingPanel()
            return
        }
        audio.playSfx(SfxType.HEAL)
        val res = ConsoleTurnEngine.restInShelter(run, myId())
        applyLootToHostIfApplicable(res.lootOutcome, res.run.nightNumber)
        closeFloatingPanel()
        commitRun(res.run)
    }

    fun guardBunker() {
        val s = _uiState.value
        val run = s.run ?: return
        if (!checkStage2ActionAllowed(run)) return
        if (s.isAnyClient) {
            sendClientAction(LanProtocol.PKT_GUARD)
            closeFloatingPanel()
            return
        }
        audio.playSfx(SfxType.CLICK)
        val res = ConsoleTurnEngine.guardPerimeter(run, myId())
        applyLootToHostIfApplicable(res.lootOutcome, res.run.nightNumber)
        closeFloatingPanel()
        commitRun(res.run)
    }

    fun useItem(item: ResourceItemType) {
        val s = _uiState.value
        val run = s.run ?: return
        if (s.isAnyClient) {
            sendClientAction(LanProtocol.PKT_USE_ITEM, item.name)
            return
        }
        audio.playSfx(
            when (item) {
                ResourceItemType.ANTIBIOTICO -> SfxType.ANTIBIOTIC
                ResourceItemType.PASTILLAS_YODO -> SfxType.IODINE
                ResourceItemType.ALIMENTO_MASCOTA -> SfxType.PET_FOOD
                else -> SfxType.HEAL
            }
        )
        commitRun(ConsoleTurnEngine.useConsumable(run, myId(), item))
    }

    fun requestItemFromTeammates(item: ResourceItemType, targetId: String?) {
        val s = _uiState.value
        val run = s.run ?: return
        if (s.isAnyClient) {
            sendClientAction(LanProtocol.PKT_CREATE_REQ, "${item.name}|${targetId.orEmpty()}")
            return
        }
        val reqAmount = if (item == ResourceItemType.MUNICION) 4 else 1
        audio.playSfx(SfxType.ALARM)
        commitRun(ConsoleTurnEngine.createRequest(run, myId(), RequestKind.ARTICULO, itemType = item, targetId = targetId, amount = reqAmount))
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
        val safeTier = tier.coerceIn(1, 3)
        if (s.isAnyClient) {
            sendClientAction(LanProtocol.PKT_EXPLORE_SOLO, "$zoneId|$safeTier")
            closeFloatingPanel()
            return
        }
        val started = ConsoleTurnEngine.startExpeditionCombat(
            run = run,
            zone = GameCatalog.zoneById(zoneId),
            participantIds = listOf(myId()),
            soloMode = true,
            difficultyTier = safeTier
        )
        audio.playSfx(SfxType.ALARM)
        closeFloatingPanel()
        commitRun(started)
    }

    fun inviteGroupExpedition(zoneId: String, tier: Int = _uiState.value.selectedExploreTier) {
        val s = _uiState.value
        val run = s.run ?: return
        if (!checkStage2ActionAllowed(run)) return
        val safeTier = tier.coerceIn(1, 3)
        if (s.isAnyClient) {
            sendClientAction(LanProtocol.PKT_EXPLORE_GROUP, "$zoneId|$safeTier")
            closeFloatingPanel()
            return
        }
        audio.playSfx(SfxType.ALARM)
        closeFloatingPanel()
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
        emitConsoleSyncedToast("Invitación Nv.$safeTier enviada a todos los compañeros.")
    }

    fun requestTurnAiEvent() {
        val s = _uiState.value
        val run = s.run ?: return
        val actor = run.currentTurnSurvivor() ?: return
        if (s.isAnyClient) {
            audio.playSfx(SfxType.CARD_FLIP)
            sendClientAction(LanProtocol.PKT_REQUEST_DAY_EVENT)
            return
        }
        audio.playSfx(SfxType.CARD_FLIP)
        val generated = LocalEventDeck.generateEvent(run, actor)
        val updatedKeys = (run.recentEventKeys + generated.coreKey).takeLast(150)
        commitRun(run.copy(dayEvent = generated.event, recentEventKeys = updatedKeys, dayStage = DayStage.SITUACION))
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
        if (run.phase == GamePhase.DIA && run.pendingRequests.any { !it.resolved && it.fromId == myId() && it.kind == RequestKind.EXPEDICION_GRUPAL }) {
            _uiState.update { it.copy(toast = "Espera a que respondan tus compañeros.") }
            return
        }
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
    }

    fun takeCombatAction(action: NightAction) {
        val s = _uiState.value
        val run = s.run ?: return
        if (run.expeditionCombat.active) {
            takeExpeditionAction(action)
        } else {
            takeNightAction(action)
        }
    }

    fun takeExpeditionAction(action: NightAction) {
        val s = _uiState.value
        val run = s.run ?: return
        if (!run.expeditionCombat.active) return
        val me = run.survivors.firstOrNull { it.id == myId() }
        if (action == NightAction.HABILIDAD && me != null) {
            if (me.skillCooldownLeft > 0) {
                _uiState.update { it.copy(toast = "Habilidad en recarga: faltan ${me.skillCooldownLeft} ronda(s).") }
                return
            }
            if (me.ammo < 3) {
                _uiState.update { it.copy(toast = "Necesitas 3 Munición propia (tienes ${me.ammo}).") }
                return
            }
        }
        if (action == NightAction.DISPARAR && me != null && me.ammo < 1) {
            _uiState.update { it.copy(toast = "Sin munición propia (0 Munición).") }
            return
        }
        if (action == NightAction.CUERPO && run.expeditionCombat.closestEnemyDistance() > 30) {
            _uiState.update { it.copy(toast = "Enemigos aún a ${run.expeditionCombat.closestEnemyDistance()}m (requiere ≤30m).") }
            return
        }
        if (s.isAnyClient) {
            sendClientAction(LanProtocol.PKT_NIGHT_ACTION, action.name)
            return
        }
        playActionSfx(action, me)
        val prof = s.profile
        val res = ConsoleTurnEngine.takeExpeditionAction(
            run = run,
            actorId = myId(),
            action = action,
            profileLuck = prof.statSue,
            allowPetOfferNight = prof.nextPetOfferNight,
            hasPetAlready = false
        )
        applyLootToHostIfApplicable(res.lootOutcome, res.run.nightNumber)
        commitRun(res.run)
    }

    fun retreatExpedition() {
        val s = _uiState.value
        val run = s.run ?: return
        if (!run.expeditionCombat.active) return
        if (s.isAnyClient) {
            sendClientAction(LanProtocol.PKT_EXPEDITION_RETREAT)
            return
        }
        audio.playSfx(SfxType.CLICK)
        commitRun(ConsoleTurnEngine.retreatFromExpedition(run, myId()))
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
            if (me.ammo < 3) {
                _uiState.update { it.copy(toast = "Necesitas 3 Munición propia (tienes ${me.ammo}).") }
                return
            }
        }
        if (action == NightAction.DISPARAR && me != null && me.ammo < 1) {
            _uiState.update { it.copy(toast = "Sin munición propia (0 Munición).") }
            return
        }
        if (action == NightAction.CUERPO && run.nightCombat.closestEnemyDistance() > 30) {
            _uiState.update { it.copy(toast = "Horda aún a ${run.nightCombat.closestEnemyDistance()}m (requiere ≤30m).") }
            return
        }
        if (s.isAnyClient) {
            sendClientAction(LanProtocol.PKT_NIGHT_ACTION, action.name)
            return
        }
        playActionSfx(action, me)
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

    private fun playActionSfx(action: NightAction, actor: SurvivorState?) {
        when (action) {
            NightAction.DISPARAR -> audio.playWeaponSfx(actor?.weaponName.orEmpty(), isMelee = false)
            NightAction.CUERPO -> audio.playWeaponSfx(actor?.secondaryWeaponName.orEmpty(), isMelee = true)
            NightAction.HABILIDAD -> audio.playSfx(SfxType.SKILL)
            NightAction.CURAR -> audio.playSfx(SfxType.HEAL)
            NightAction.ANTIBIOTICO -> audio.playSfx(SfxType.ANTIBIOTIC)
            NightAction.PASTILLAS_YODO -> audio.playSfx(SfxType.IODINE)
            NightAction.REPARAR -> audio.playSfx(SfxType.REPAIR)
            NightAction.CUBRIR -> audio.playSfx(SfxType.CLICK)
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
        if (loot.foundPetOffer != null && prof.pendingPetOffer == null) {
            prof = prof.copy(pendingPetOffer = loot.foundPetOffer); changed = true
            messages.add("¡Encontraste una mascota (${loot.foundPetOffer.species.speciesName} · ${loot.foundPetOffer.rarity.label})! Revisa Mascotas.")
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
            if (messages.isNotEmpty()) emitConsoleSyncedToast(messages.first())
        }
    }

    private fun scheduleLiveAiLoopIfNeeded() {
        val state = _uiState.value
        if (state.isAnyClient || state.isConsoleWriting || pendingQueue.isNotEmpty()) return
        val run = state.run ?: return
        if (run.runEnded || run.expeditionCombat.active) return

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
                while (_uiState.value.isConsoleWriting || pendingQueue.isNotEmpty()) delay(120L)
                delay(AI_STEP_DELAY_MS)
                while (_uiState.value.isConsoleWriting || pendingQueue.isNotEmpty()) delay(120L)

                val curState = _uiState.value
                if (curState.isAnyClient) break
                val curRun = curState.run ?: break
                if (curRun.runEnded || curRun.expeditionCombat.active) break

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
            } else state.profile
            state.copy(profile = nextProf, run = run, dayStage = run.dayStage)
        }
        enqueueNewEntries(run)
        if (_uiState.value.netMode == NetMode.HOST) hostServer.broadcastRun(run)
        viewModelScope.launch {
            repo.saveRun(run)
            profToSave?.let { repo.saveProfile(it, _uiState.value.activeProfileSlot) }
        }
        scheduleLiveAiLoopIfNeeded()
    }

    override fun onCleared() {
        super.onCleared()
        typewriterJob?.cancel()
        aiRequestJob?.cancel()
        hostServer.stop()
        lanClient.stopDiscovery()
        lanClient.disconnect()
        audio.release()
    }
}
