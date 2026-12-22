package com.example.data

import com.squareup.moshi.JsonClass

enum class RoleId(
    val displayName: String,
    val shortCode: String,
    val defaultWeaponId: String,
    val activeSkillName: String,
    val activeSkillDesc: String,
    val skillCooldownSec: Float,
    val passiveDesc: String,
    val baseVid: Int,
    val baseAtq: Int,
    val baseDef: Int,
    val basePre: Int,
    val baseVel: Int,
    val baseSue: Int,
    val accentHex: Long,
    val nightLine: String,
    val skillLine: String,
    val hurtLine: String
) {
    MEDICO(
        "Médico de Urgencias", "MED", "pistol_9mm",
        "Inyección de Área", "Cura +35% HP a todo el grupo y reduce sangrado.", 14f,
        "+30% eficacia de botiquines y reanimación rápida.",
        4, 2, 3, 3, 3, 3, 0xFF52F296L,
        "Botiquín listo. Intenten no dejarse morder esta noche.",
        "¡Inyección de adrenalina para todos!",
        "¡Me alcanzaron! Necesito cobertura."
    ),
    FRANCOTIRADOR(
        "Francotirador", "FRA", "rifle_cerrojo",
        "Tiro Perforante", "Disparo de altísimo daño que atraviesa toda la línea.", 12f,
        "+alcance efectivo y +12% crítico en tiros a la cabeza.",
        2, 5, 2, 5, 2, 2, 0xFF4EF0D0L,
        "Blanco fijado. Cuenten los casquillos, no los muertos.",
        "¡Fuego perforante! Todos al suelo.",
        "¡Perdí el ángulo, cubran la ventana!"
    ),
    MECANICO(
        "Mecánico Industrial", "MEC", "escopeta_corta",
        "Torreta Improvisada", "Activa una torreta automática durante 10 s y repara barricada.", 16f,
        "-25% chatarra al reparar y +barricada inicial.",
        4, 3, 4, 2, 2, 3, 0xFFFFB347L,
        "Soldadura fresca. Si rompen mi puerta, se las cobran con plomo.",
        "¡Torreta en línea! ¡Saludando al apocalipsis!",
        "¡Se soltó una placa, maldita sea!"
    ),
    BOMBERO(
        "Bombero", "BOM", "hacha_pesada",
        "Onda de Choque", "Empuja hacia atrás y aturde a toda la horda cercana.", 13f,
        "+35 HP máximos y armadura pesada contra golpes.",
        6, 4, 5, 2, 2, 2, 0xFFFF5E7EL,
        "Nadie entra al refugio mientras tenga aliento.",
        "¡Atrás, malditos! ¡Impacto total!",
        "¡Aún sigo en pie, sigan disparando!"
    ),
    POLICIA(
        "Oficial de Policía", "POL", "subfusil_mp84",
        "Ráfaga Táctica", "Duplica cadencia y daño contra asaltantes por 6 s.", 13f,
        "+25% daño contra supervivientes/militares hostiles.",
        3, 4, 3, 4, 4, 2, 0xFF6BC5FFL,
        "Perímetro asegurado. Que empiece el turno nocturno.",
        "¡Fuego a discreción, todos quietos!",
        "¡Oficial herido en la barricada!"
    ),
    EXPLORADOR(
        "Explorador Urbano", "EXP", "ballesta_sil",
        "Cortina de Humo", "Oculta y reduce el daño recibido un 60% por 6 s.", 14f,
        "-40% ruido en expediciones y +20% botín hallado.",
        3, 3, 2, 4, 4, 5, 0xFFB8FF59L,
        "El viento huele mal. Vienen desde la avenida norte.",
        "¡Humo fuera! ¡Aprovechen el hueco!",
        "¡Mala ruta, me rodearon!"
    ),
    COCINERO(
        "Cocinero de Campaña", "COC", "cuchillo_tactico",
        "Estimulante Caliente", "Acelera ataque y recarga del grupo 40% por 7 s.", 14f,
        "Las raciones curan más y suben moral del refugio.",
        4, 3, 3, 2, 4, 4, 0xFFFFC966L,
        "La cena está servida... para los zombies.",
        "¡Café nuclear para todos, muévanse!",
        "¡Me quemé con este caos!"
    ),
    RADIO(
        "Técnico de Radio", "RAD", "pistola_sil",
        "Pulso PEM", "Ralentiza toda la horda 55% y desactiva enemigos rápidos.", 15f,
        "Revela pistas de las 50 noches y alertas de traición.",
        2, 2, 2, 4, 4, 5, 0xFF4EF0A8L,
        "Canal 86 activo. Oigo pasos bajo la estática.",
        "¡Pulso PEM activado! ¡Fritura electromagnética!",
        "¡Interferencia crítica en mi sector!"
    ),
    ATLETA(
        "Atleta / Corredor", "ATL", "bate_clavos",
        "Frenesí Relámpago", "Ataques ultrarrápidos y esquiva elevada por 6 s.", 11f,
        "+25% velocidad de ataque y esquiva contra corredores.",
        4, 4, 2, 3, 6, 3, 0xFFFF884DL,
        "Calentamiento listo. Vamos a correr sobre esta horda.",
        "¡Modo sprint! ¡A batear cabezas!",
        "¡Necesito aire, aguanten!"
    ),
    SAQUEADOR(
        "Saqueador", "SAQ", "recortada_doble",
        "Trampa Explosiva", "Detona metralla dañando masivamente a toda la ola.", 15f,
        "+30% chatarra y bono de daño si juega como Lobo Solitario.",
        3, 5, 2, 3, 3, 5, 0xFFE8C547L,
        "Si sobrevivo a esto, me quedo con los mejores casetes.",
        "¡Sorpresa explosiva, cariño!",
        "¡Esto no estaba en el trato!"
    )
}

enum class PetId(
    val displayName: String,
    val species: String,
    val abilityDesc: String,
    val bonusAtq: Int = 0,
    val bonusDef: Int = 0,
    val bonusLoot: Int = 0,
    val accentHex: Long
) {
    COBRE("Cobre", "K-9 Pastor", "Muerde zombies cerca de la barricada y olfatea munición.", bonusAtq = 6, bonusLoot = 10, accentHex = 0xFFFFB347L),
    ESTATICA("Estática", "Gato Urbano", "Reduce ruido en expediciones y da +12% esquiva.", bonusDef = 5, bonusLoot = 8, accentHex = 0xFF4EF0D0L),
    CASSETTE("Cassette", "Cuervo", "Recoge chatarra/munición caída cada oleada automáticamente.", bonusLoot = 20, accentHex = 0xFFB388FFL),
    VOLTIO("Voltio", "Hurón Eléctrico", "Aturde enemigos rápidos y brutos con chispas.", bonusAtq = 5, bonusDef = 4, accentHex = 0xFF52F296L),
    BIP84("Bip-84", "Mini-Bot 80s", "Ilumina en apagones y repara +4% barricada cada pocos segundos.", bonusDef = 8, accentHex = 0xFFFF5E7EL)
}

enum class StatKey(val label: String, val desc: String) {
    VID("VID", "+16 salud máxima por punto"),
    ATQ("ATQ", "+4 daño base de arma y habilidad"),
    DEF("DEF", "+3 armadura y mitigación"),
    PRE("PRE", "+4% probabilidad de crítico"),
    VEL("VEL", "+5% cadencia y recarga de habilidad"),
    SUE("SUE", "+6% chatarra, XP y suerte en botín")
}

enum class WeatherType(val label: String, val effectSummary: String, val enemySpeedMult: Float, val visibilityAlpha: Float) {
    DESPEJADO("Noche Despejada", "Visibilidad total, sin penalizaciones.", 1.0f, 0f),
    LLUVIA_ACIDA("Lluvia Ácida", "Los corredores resbalan pero la barricada se desgasta.", 0.90f, 0.25f),
    NIEBLA_DENSA("Niebla Densa", "Siluetas ocultas; +10% dificultad de precisión.", 1.05f, 0.42f),
    APAGON("Apagón Total", "Solo brillan los faros y neón; +15% ferocidad.", 1.12f, 0.55f),
    TORMENTA_RAD("Tormenta Radiactiva", "Relámpagos y ceniza; los enemigos llegan furiosos.", 1.18f, 0.35f)
}

enum class SquadOrder(val label: String, val desc: String) {
    FUEGO("FUEGO LIBRE", "+20% daño, -10% defensa"),
    CUBRIR("CUBRIRSE", "+30% defensa y repara barricada"),
    AVANZAR("PRESIONAR", "+25% cadencia, más riesgo")
}

enum class EnemyKind(val label: String, val baseHp: Int, val baseDmg: Int, val speed: Float, val xpReward: Int, val scrapReward: Int, val isBoss: Boolean = false) {
    CAMINANTE("Caminante", 42, 7, 26f, 8, 2),
    CORREDOR("Corredor", 28, 9, 52f, 11, 3),
    BRUTO("Bruto Blindado", 125, 16, 17f, 22, 6),
    ACIDO("Escupidor Ácido", 56, 13, 24f, 15, 4),
    ASALTANTE("Asaltante", 72, 14, 28f, 18, 6),
    JEFE_10("JEFE · Coloso de Asfalto", 520, 26, 15f, 120, 35, true),
    JEFE_20("JEFE · Sargento Bio-Cero", 920, 34, 18f, 190, 50, true),
    JEFE_30("JEFE · La Locutora Infectada", 1450, 42, 20f, 260, 70, true),
    JEFE_40("JEFE · Titán del Búnker", 2200, 52, 17f, 340, 95, true),
    JEFE_50("JEFE FINAL · PACIENTE CERO", 3400, 65, 21f, 600, 150, true)
}

@JsonClass(generateAdapter = true)
data class WeaponDef(
    val id: String,
    val name: String,
    val category: String,
    val baseDamage: Int,
    val fireRate: Float, // attacks per second
    val noise: Int,
    val range: Float,
    val unlockCostScrap: Int,
    val isShotgun: Boolean = false,
    val pierceCount: Int = 1
)

@JsonClass(generateAdapter = true)
data class GearDef(
    val id: String,
    val name: String,
    val desc: String,
    val bonusVid: Int = 0,
    val bonusDef: Int = 0,
    val bonusAtq: Int = 0,
    val bonusPre: Int = 0,
    val noiseReduce: Int = 0,
    val costScrap: Int
)

@JsonClass(generateAdapter = true)
data class PlayerProfileState(
    val playerId: String = "",
    val alias: String = "Superviviente",
    val roleId: RoleId = RoleId.MEDICO,
    val petId: PetId = PetId.COBRE,
    val level: Int = 1,
    val xp: Int = 0,
    val statPoints: Int = 2,
    val statVid: Int = 0,
    val statAtq: Int = 0,
    val statDef: Int = 0,
    val statPre: Int = 0,
    val statVel: Int = 0,
    val statSue: Int = 0,
    val equippedWeaponId: String = "pistol_9mm",
    val weaponLevels: Map<String, Int> = mapOf("pistol_9mm" to 0),
    val unlockedWeapons: List<String> = listOf("pistol_9mm"),
    val equippedGearId: String = "chaqueta_80s",
    val unlockedGear: List<String> = listOf("chaqueta_80s"),
    val personalScrap: Int = 25,
    val bestNight: Int = 1,
    val totalKills: Int = 0,
    val bossesKilled: Int = 0,
    val totalRevives: Int = 0,
    val totalRuns: Int = 0,
    val totalDeaths: Int = 0,
    val unlockedTapes: List<Int> = emptyList(),
    val storyDecisions: List<String> = emptyList()
) {
    fun xpForNextLevel(): Int = 100 + (level - 1) * 55
}

@JsonClass(generateAdapter = true)
data class ShelterRoomState(
    val id: String,
    val name: String,
    val desc: String,
    val level: Int = 1,
    val maxLevel: Int = 5
)

@JsonClass(generateAdapter = true)
data class DayChoiceState(
    val id: String,
    val label: String,
    val resultText: String,
    val foodDelta: Int = 0,
    val waterDelta: Int = 0,
    val scrapDelta: Int = 0,
    val ammoDelta: Int = 0,
    val medDelta: Int = 0,
    val barricadeDelta: Int = 0,
    val noiseDelta: Int = 0,
    val xpDelta: Int = 20,
    val hpDelta: Int = 0
)

@JsonClass(generateAdapter = true)
data class DayEventState(
    val id: String,
    val nightNumber: Int,
    val title: String,
    val story: String,
    val speakerName: String = "Radio 86",
    val weatherHint: String = "DESPEJADO",
    val choices: List<DayChoiceState> = emptyList(),
    val resolved: Boolean = false,
    val resolutionText: String = ""
)

@JsonClass(generateAdapter = true)
data class SquadFighterState(
    val id: String,
    val name: String,
    val roleId: RoleId,
    val petId: PetId,
    val isHuman: Boolean,
    val isHost: Boolean = false,
    val level: Int = 1,
    val maxHp: Int = 120,
    val hp: Int = 120,
    val attack: Int = 18,
    val defense: Int = 6,
    val critChance: Int = 12,
    val attackSpeed: Float = 1.2f,
    val weaponName: String = "Pistola 9mm",
    val weaponLevel: Int = 0,
    val isShotgun: Boolean = false,
    val skillCooldownMax: Float = 13f,
    val skillCooldownLeft: Float = 0f,
    val isDowned: Boolean = false,
    val isDead: Boolean = false,
    val isLoneWolf: Boolean = false,
    val trustScore: Int = 80,
    val isTraitorFlagged: Boolean = false,
    val lastQuote: String = "",
    val xPos: Float = 0.24f,
    val attackAnim: Float = 0f
)

@JsonClass(generateAdapter = true)
data class EnemyUnitState(
    val id: String,
    val kind: EnemyKind,
    val hp: Int,
    val maxHp: Int,
    val dmg: Int,
    val xPos: Float, // 1.0 right edge -> 0.16 barricade
    val yLane: Float, // 0..1 vertical lane offset
    val speed: Float,
    val stunTimer: Float = 0f,
    val slowTimer: Float = 0f,
    val hitFlash: Float = 0f
)

@JsonClass(generateAdapter = true)
data class FloatingTextState(
    val id: String,
    val text: String,
    val xPos: Float,
    val yLane: Float,
    val life: Float,
    val isCrit: Boolean = false,
    val isHeal: Boolean = false
)

@JsonClass(generateAdapter = true)
data class AutoBattleState(
    val active: Boolean = false,
    val nightNumber: Int = 1,
    val weather: WeatherType = WeatherType.DESPEJADO,
    val order: SquadOrder = SquadOrder.FUEGO,
    val barricadeHp: Int = 200,
    val barricadeMaxHp: Int = 200,
    val enemiesRemainingToSpawn: Int = 8,
    val totalEnemiesForNight: Int = 8,
    val killsThisNight: Int = 0,
    val bossKilledThisNight: Boolean = false,
    val turretTimer: Float = 0f,
    val smokeTimer: Float = 0f,
    val hasteTimer: Float = 0f,
    val empTimer: Float = 0f,
    val elapsedSec: Float = 0f,
    val enemies: List<EnemyUnitState> = emptyList(),
    val floatingTexts: List<FloatingTextState> = emptyList(),
    val finished: Boolean = false,
    val victory: Boolean = false,
    val statusBanner: String = ""
)

@JsonClass(generateAdapter = true)
data class ExpeditionEnemyState(
    val id: String,
    val kind: EnemyKind,
    val hp: Int,
    val maxHp: Int,
    val dmg: Int,
    val inCover: Boolean = false
)

@JsonClass(generateAdapter = true)
data class ExpeditionZoneState(
    val id: String,
    val name: String,
    val desc: String,
    val danger: Int,
    val scrapReward: Int,
    val foodReward: Int,
    val waterReward: Int,
    val ammoReward: Int,
    val xpReward: Int
)

@JsonClass(generateAdapter = true)
data class TacticalExpeditionState(
    val active: Boolean = false,
    val zoneId: String = "",
    val zoneName: String = "",
    val noise: Int = 10,
    val ammoLeft: Int = 12,
    val playerInCover: Boolean = false,
    val soloMode: Boolean = false,
    val enemies: List<ExpeditionEnemyState> = emptyList(),
    val lootScrap: Int = 0,
    val lootFood: Int = 0,
    val lootWater: Int = 0,
    val lootAmmo: Int = 0,
    val lootXp: Int = 0,
    val battleLog: List<String> = emptyList(),
    val finished: Boolean = false,
    val won: Boolean = false
)

@JsonClass(generateAdapter = true)
data class RunSnapshot(
    val sessionId: String = "",
    val roomName: String = "Refugio-86",
    val isMultiplayer: Boolean = false,
    val betrayalEnabled: Boolean = true,
    val nightNumber: Int = 1,
    val weather: WeatherType = WeatherType.DESPEJADO,
    val food: Int = 12,
    val water: Int = 12,
    val energy: Int = 60,
    val ammo: Int = 40,
    val medkits: Int = 3,
    val sharedScrap: Int = 40,
    val noiseLevel: Int = 15,
    val barricadeHp: Int = 220,
    val barricadeMaxHp: Int = 220,
    val rooms: List<ShelterRoomState> = emptyList(),
    val fighters: List<SquadFighterState> = emptyList(),
    val dayEvent: DayEventState? = null,
    val eventVotes: Map<String, String> = emptyMap(),
    val expedition: TacticalExpeditionState = TacticalExpeditionState(),
    val battle: AutoBattleState = AutoBattleState(),
    val chronicle: List<String> = emptyList(),
    val totalRunKills: Int = 0,
    val runEnded: Boolean = false,
    val runVictory50: Boolean = false,
    val gameOverTitle: String = "",
    val gameOverSummary: String = "",
    val lastDawnXp: Int = 0,
    val lastDawnScrap: Int = 0,
    val lastDawnTape: String = ""
)

@JsonClass(generateAdapter = true)
data class DiscoveredRoom(
    val roomName: String,
    val hostIp: String,
    val port: Int
)

@JsonClass(generateAdapter = true)
data class LanPacket(
    val type: String,
    val senderId: String = "",
    val payloadJson: String = ""
)

@JsonClass(generateAdapter = true)
data class LanJoinPayload(
    val playerId: String,
    val name: String,
    val roleId: RoleId,
    val petId: PetId,
    val level: Int,
    val maxHp: Int,
    val attack: Int,
    val defense: Int,
    val critChance: Int,
    val attackSpeed: Float,
    val weaponName: String,
    val weaponLevel: Int,
    val isShotgun: Boolean
)
