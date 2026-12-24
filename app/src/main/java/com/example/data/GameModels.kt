package com.example.data

import com.squareup.moshi.JsonClass

enum class RoleId(
    val displayName: String,
    val shortCode: String,
    val starterWeaponId: String,
    val activeSkillName: String,
    val activeSkillDesc: String,
    val skillCooldownTurns: Int,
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
        "Triage de Emergencia", "(-3 Munición) Abate 2 hostiles, cura +36 HP al equipo y cierra heridas leves.", 2,
        "+35% eficacia de botiquines y antibióticos.",
        4, 2, 3, 3, 3, 3, 0xFF52F296L,
        "Botiquín abierto. Que nadie oculte una mordida.",
        "¡Adrenalina y vendajes, sigan en pie!",
        "¡Me hirieron, cubran la enfermería!"
    ),
    FRANCOTIRADOR(
        "Francotirador", "FRA", "rifle_viejo",
        "Tiro Perforante", "(-3 Munición) Ráfaga precisa que abate 5 hostiles (prioriza especialistas) y ×2.5 daño a Jefe.", 2,
        "+15% crítico y +25% daño con armas de fuego.",
        2, 5, 2, 5, 2, 2, 0xFF4EF0D0L,
        "Desde la ventana norte veo cómo se junta la horda.",
        "¡Uno, dos, tres... al suelo!",
        "¡Perdí visibilidad en el puesto!"
    ),
    MECANICO(
        "Mecánico Industrial", "MEC", "llave_inglesa",
        "Refuerzo y Metralla", "(-3 Munición) Abate 3 hostiles cercanos y repara +85 HP de barricada.", 2,
        "-25% chatarra al mejorar salas/reparar y +15% aguante del portón.",
        4, 3, 4, 2, 2, 3, 0xFFFFB347L,
        "El portón fijo aún aguanta. Con suerte.",
        "¡Soldadura y metralla en marcha!",
        "¡Se dobló la viga principal!"
    ),
    BOMBERO(
        "Bombero", "BOM", "hacha_vieja",
        "Muro de Impacto", "(-3 Munición) Abate 3 hostiles, empuja a la horda +40m y activa cobertura (-50% daño).", 2,
        "+40 HP máximos y -45% riesgo de mordida cuerpo a cuerpo.",
        6, 4, 5, 2, 2, 2, 0xFFFF5E7EL,
        "Nadie entra al refugio mientras yo siga aquí.",
        "¡Atrás! ¡Impacto total!",
        "¡Aún sigo de pie, mantengan la línea!"
    ),
    POLICIA(
        "Oficial de Policía", "POL", "pistol_9mm",
        "Ráfaga Táctica", "(-3 Munición) Fuego coordinado que abate 4 hostiles priorizando Corredores.", 2,
        "+25% daño contra saqueadores/militares y +4 Munición inicial.",
        3, 4, 3, 4, 4, 2, 0xFF6BC5FFL,
        "Cuenten sus balas. Cada disparo cuenta.",
        "¡Fuego a discreción, perímetro limpio!",
        "¡Oficial caído en el pasillo!"
    ),
    EXPLORADOR(
        "Explorador Urbano", "EXP", "cuchillo_viejo",
        "Bengala Señuelo", "(-3 Munición) Abate 2 hostiles, frena 50% el avance enemigo esta ronda y protege al grupo.", 2,
        "-35% riesgo de secuestro y +25% botín en expediciones.",
        3, 3, 2, 4, 4, 5, 0xFFB8FF59L,
        "Conozco tres atajos si toca correr.",
        "¡Bengala fuera! ¡Frenaron el paso!",
        "¡Nos rodearon en el corredor!"
    ),
    COCINERO(
        "Cocinero de Campaña", "COC", "cuchillo_viejo",
        "Ración de Combate", "(-3 Munición) Abate 2 hostiles, cura +26 HP y recupera +12% Hambre/Sed al equipo.", 2,
        "Comida y agua rinden +35% más y +1 ración con Huerto.",
        4, 3, 3, 2, 4, 4, 0xFFFFC966L,
        "Si sobrevivimos, reparto doble ración.",
        "¡Ánimo arriba, todavía respiramos!",
        "¡Qué desastre en la cocina!"
    ),
    RADIO(
        "Técnico de Radio", "RAD", "pistola_sil",
        "Pulso Estático", "(-3 Munición) Abate 3 hostiles y aturde a la horda (0 avance esta ronda).", 2,
        "+20% éxito en rescates y +15% XP en todas las acciones.",
        2, 2, 2, 4, 4, 5, 0xFF4EF0A8L,
        "Canal 86.0 activo. Escucho pasos bajo la lluvia.",
        "¡Pulso estático activado en la calle!",
        "¡Interferencia crítica en la antena!"
    ),
    ATLETA(
        "Atleta / Corredor", "ATL", "bate_madera",
        "Asalto Relámpago", "(-3 Munición) Descarga veloz que abate 4 hostiles y reduce daño cuerpo a cuerpo.", 2,
        "+25% evasión contra mordidas y -30% fatiga en expediciones.",
        4, 4, 2, 3, 6, 3, 0xFFFF884DL,
        "Piernas listas. Ningún caminante me alcanza.",
        "¡Paso veloz! ¡Uno tras otro!",
        "¡Me acorralaron, necesito aire!"
    ),
    SAQUEADOR(
        "Saqueador", "SAQ", "escopeta_vieja",
        "Cartucho de Chatarra", "(-3 Munición) Explosión que abate 5 hostiles y recupera +8 Chatarra.", 2,
        "+35% chatarra hallada y mejor rareza de botín al salir solo.",
        3, 5, 2, 3, 3, 5, 0xFFE8C547L,
        "Si sobrevivo, me quedo con el mejor equipo.",
        "¡Sorpresa explosiva, perros!",
        "¡Esto no estaba en el trato!"
    ),
    QUIMICO(
        "Químico Clínico", "QUI", "revolver_38",
        "Suero Aerosol", "(-3 Munición) Abate 2 hostiles, cura +30 HP, limpia -15 Sv y neutraliza infección leve.", 2,
        "+35% potencia médica y -35% radiación recibida.",
        3, 2, 3, 4, 3, 4, 0xFF7BFFB2L,
        "Esta cepa muta más rápido de lo que decían en la radio.",
        "¡Ampolla rota, respiren hondo y sigan disparando!",
        "¡El ácido me quemó el antebrazo!"
    ),
    VIGILANTE(
        "Vigilante Nocturno", "VIG", "escopeta_recortada",
        "Fuego de Contención", "(-3 Munición) Abate 4 hostiles, repara +40 Barricada y activa cobertura.", 2,
        "+25% Resistencia y -25% daño a la barricada de noche.",
        4, 4, 5, 3, 3, 2, 0xFF8CA8FFL,
        "Las llaves del perímetro siguen en mi cinturón. Nadie pasa.",
        "¡Línea despejada en el portón, no cedan un metro!",
        "¡Golpearon el portón con demasiada fuerza!"
    )
}

enum class SurvivorGender(
    val label: String,
    val pronoun: String,
    val articleIndef: String,
    val companionWord: String,
    val bonusDesc: String
) {
    HOMBRE("Hombre", "él", "un", "compañero", "+2 Fuerza (ATQ) · +1 Vida (VID)"),
    MUJER("Mujer", "ella", "una", "compañera", "+2 Resistencia (RES) · +15% XP e Inteligencia")
}

enum class GraphicsQuality(val label: String, val desc: String) {
    BAJA("Baja", "Sin efectos de brillo ni partículas (máx. fluidez)"),
    MEDIA("Media", "CRT suave y animaciones ligeras"),
    ALTA("Alta", "Brillo CRT, scanlines y ceniza radiactiva")
}

fun inflectSpanish(
    template: String,
    actorGender: SurvivorGender,
    mateGender: SurvivorGender = SurvivorGender.HOMBRE
): String {
    val aMale = actorGender == SurvivorGender.HOMBRE
    val mMale = mateGender == SurvivorGender.HOMBRE
    return template
        .replace("{OA}", if (aMale) "o" else "a")
        .replace("{EL_ELLA}", if (aMale) "él" else "ella")
        .replace("{UN_UNA}", if (aMale) "un" else "una")
        .replace("{DEL_DE_LA}", if (aMale) "del" else "de la")
        .replace("{AL_A_LA}", if (aMale) "al" else "a la")
        .replace("{COMPANERO}", if (aMale) "compañero" else "compañera")
        .replace("{COMPANERO_CAP}", if (aMale) "Compañero" else "Compañera")
        .replace("{HERIDO_A}", if (aMale) "herido" else "herida")
        .replace("{CANSADO_A}", if (aMale) "cansado" else "cansada")
        .replace("{SECUESTRADO_A}", if (aMale) "secuestrado" else "secuestrada")
        .replace("{INFECTADO_A}", if (aMale) "infectado" else "infectada")
        .replace("{LISTO_A}", if (aMale) "listo" else "lista")
        .replace("{SOLO_A}", if (aMale) "solo" else "sola")
        .replace("{MATE_OA}", if (mMale) "o" else "a")
        .replace("{MATE_EL_ELLA}", if (mMale) "él" else "ella")
        .replace("{MATE_UN_UNA}", if (mMale) "un" else "una")
        .replace("{MATE_DEL_DE_LA}", if (mMale) "del" else "de la")
        .replace("{MATE_AL_A_LA}", if (mMale) "al" else "a la")
        .replace("{MATE_COMPANERO}", if (mMale) "compañero" else "compañera")
        .replace("{MATE_HERIDO_A}", if (mMale) "herido" else "herida")
        .replace("{MATE_CANSADO_A}", if (mMale) "cansado" else "cansada")
        .replace("{MATE_LISTO_A}", if (mMale) "listo" else "lista")
}

enum class ItemRarity(val label: String, val hex: Long, val powerMult: Float, val starBonus: Float) {
    COMUN("Común", 0xFF9AA6A3L, 1.0f, 0.12f),
    POCO_COMUN("Poco Común", 0xFF4EF0A8L, 1.22f, 0.15f),
    RARA("Rara", 0xFF6BC5FFL, 1.48f, 0.18f),
    EPICA("Épica", 0xFFFFB347L, 1.80f, 0.22f),
    LEGENDARIA("Legendaria", 0xFFFF5E7EL, 2.25f, 0.28f)
}

enum class EquipSlot(val label: String) {
    CABEZA("Cabeza"),
    TORSO("Torso"),
    PANTALON("Pantalón"),
    CALZADO("Calzado"),
    GUANTES("Guantes")
}

enum class PetSpecies(
    val speciesName: String,
    val defaultName: String,
    val abilityDesc: String,
    val baseAtq: Int,
    val baseDef: Int,
    val baseAntiStress: Int,
    val baseLoot: Int,
    val accentHex: Long
) {
    PERRO_K9("Pastor K-9", "Cobre", "Ataca infectados en combate y olfatea munición extra.", 6, 2, 4, 8, 0xFFFFB347L),
    GATO_CALLE("Gato Urbano", "Estática", "Aumenta Resistencia a radiación y evita emboscadas.", 2, 3, 12, 6, 0xFF4EF0D0L),
    CUERVO("Cuervo Adiestrado", "Cassette", "Trae chatarra y objetos útiles tras cada salida.", 3, 1, 5, 16, 0xFFB388FFL),
    HURON("Hurón Eléctrico", "Voltio", "Distrae enemigos y amortigua mordidas.", 5, 6, 4, 6, 0xFF52F296L),
    MINI_BOT("Mini-Bot 80s", "Bip-84", "Repara la barricada y filtra radiación cada amanecer.", 3, 7, 6, 10, 0xFFFF5E7EL)
}

enum class StatKey(val label: String, val shortCode: String, val desc: String) {
    VID("Vida", "VID", "+18 HP máximo por nivel"),
    ATQ("Ataque", "ATQ", "+5 daño con tus armas de fuego y golpe"),
    DEF("Resistencia", "RES", "+4 defensa, menos daño de heridas y radiación"),
    PRE("Precisión", "PRE", "+4% probabilidad de golpe crítico"),
    VEL("Velocidad", "VEL", "+4% evasión contra ataques y mordidas"),
    SUE("Suerte", "SUE", "+6% rareza de botín, XP y éxito en rescates")
}

enum class WeatherType(val label: String, val enemyDmgMult: Float, val stressPenalty: Int, val accuracyPenalty: Int) {
    DESPEJADO("Noche Despejada", 1.0f, 0, 0),
    LLUVIA_ACIDA("Lluvia Ácida", 1.08f, 4, 5),
    NIEBLA_DENSA("Niebla Densa", 1.05f, 6, 12),
    APAGON("Apagón Total", 1.16f, 10, 10),
    TORMENTA_RAD("Tormenta Radiactiva", 1.24f, 12, 8)
}

enum class MedicalStatus(val label: String, val hex: Long, val treatmentHint: String) {
    SANO("Sano", 0xFF4EF0A8L, ""),
    SANGRADO("Sangrado", 0xFFFF7A59L, "Requiere Botiquín: pierde salud cada turno."),
    TRAUMA("Trauma", 0xFFFFB347L, "Requiere Botiquín: reduce tu ataque."),
    FRACTURA("Fractura", 0xFFE8C547L, "Requiere Botiquín: reduce tu resistencia y evasión."),
    HERIDO("Herido", 0xFFE8C547L, "Requiere Botiquín."),
    ENFERMO("Enfermo", 0xFFFF9E44L, "Requiere Antibiótico: empeora el desgaste."),
    INFECCION("Infección", 0xFFFF5E7EL, "Mordida activa: requiere Antibiótico urgente.");

    fun isPhysicalWound(): Boolean = this == SANGRADO || this == TRAUMA || this == FRACTURA || this == HERIDO
    fun isToxicCondition(): Boolean = this == INFECCION || this == ENFERMO
    fun needsBotiquin(): Boolean = isPhysicalWound()
    fun needsAntibiotico(): Boolean = isToxicCondition()
}

enum class LifeStatus(val label: String) {
    VIVO("Vivo"),
    SECUESTRADO("Secuestrado"),
    MUERTO("Muerto")
}

enum class GamePhase(val label: String) {
    DIA("DÍA"),
    NOCHE("NOCHE"),
    FIN_CAMPANA("FIN")
}

enum class DayStage(val step: Int, val label: String) {
    SITUACION(1, "Situación"),
    ACCION(2, "Acción"),
    CIERRE(3, "Cierre")
}

enum class EventScope(val label: String) {
    SOLO("Individual"),
    DOS_PERSONAS("Entre dos"),
    GRUPO("Grupal")
}

enum class ConsoleTag(val prefix: String, val hex: Long) {
    SISTEMA("SYS", 0xFF9AA6A3L),
    TURNO("TURNO", 0xFFFFB347L),
    HISTORIA("RADIO", 0xFF6BC5FFL),
    ACCION("ACCIÓN", 0xFFEAE5D9L),
    BOTIN("BOTÍN", 0xFFE8C547L),
    PETICION("SOLICITUD", 0xFFFFB347L),
    ACEPTADA("ACEPTA", 0xFF4EF0A8L),
    RECHAZADA("RECHAZA", 0xFFFF5E7EL),
    SECUESTRO("SECUESTRO", 0xFFFF5E7EL),
    INFECCION("INFECCIÓN", 0xFFFF5E7EL),
    ESTRES("ESTRÉS", 0xFFB388FFL),
    COMBATE("NOCHE", 0xFFFF884DL),
    MUERTE("CAÍDO", 0xFFFF5E7EL),
    AMANECER("AMANECER", 0xFF4EF0A8L),
    MASCOTA("MASCOTA", 0xFF4EF0D0L),
    GANANCIA("+", 0xFF4EF0A8L),
    PERDIDA("-", 0xFFFF5E7EL),
    TOTAL("TOTAL", 0xFFFFB347L)
}

enum class ResourceItemType(val label: String, val unitDesc: String) {
    COMIDA("Comida", "Baja hambre +35 y +10 HP"),
    AGUA("Agua", "Baja sed +40 y limpia algo de radiación"),
    MUNICION("Munición", "Balas para combate nocturno y expedición"),
    CHATARRA("Chatarra", "Construir, reparar y mejorar armas o armaduras"),
    BOTIQUIN("Botiquín", "Cura +60 HP y detiene Sangrado, Trauma o Fractura"),
    ANTIBIOTICO("Antibiótico", "Cura Infección por mordida o Enfermedad tóxica"),
    PASTILLAS_YODO("Pastillas de Yodo", "Reduce -45 Sv de radiación acumulada"),
    ALIMENTO_MASCOTA("Alimento de Mascota", "Entrena y sube de nivel a tu mascota fiel")
}

enum class RequestKind(val label: String) {
    ARTICULO("PRÉSTAMO / ARTÍCULO"),
    AYUDA_EVENTO("AYUDA EN EVENTO"),
    EXPEDICION_GRUPAL("EXPEDICIÓN EN GRUPO"),
    RESCATE_SECUESTRO("¡RESCATE DE SECUESTRO!")
}

enum class NightAction(val label: String, val desc: String) {
    DISPARAR("DISPARAR", "Ataque a distancia con tu arma principal (gasta munición)."),
    CUERPO("GOLPEAR", "0 munición: ataca con tu arma cuerpo a cuerpo secundaria."),
    HABILIDAD("HABILIDAD", "Usa la habilidad especial de tu clase."),
    CURAR("BOTIQUÍN", "Cura +55 HP y cierra heridas físicas."),
    ANTIBIOTICO("ANTIBIÓTICO", "Cura una infección por mordida o enfermedad."),
    PASTILLAS_YODO("YODO", "Reduce -45 Sv de radiación."),
    REPARAR("REPARAR", "Gasta 10 CH para reforzar la barricada."),
    CUBRIR("CUBRIRSE", "Reduce daño recibido en la contraofensiva.")
}

enum class LootTheme(val label: String) {
    CIVIL("Ropa y equipo civil"),
    MILITAR("Equipo militar"),
    POLICIAL("Táctico y policial"),
    INDUSTRIAL("Industrial y obra"),
    MEDICO("Médico y NBQ"),
    SUPERVIVENCIA("Supervivencia")
}

@JsonClass(generateAdapter = true)
data class WeaponDef(
    val id: String,
    val name: String,
    val category: String,
    val baseDamage: Int,
    val noise: Int,
    val hitsCount: Int = 1,
    val ammoPerShot: Int = 3,
    val isMelee: Boolean = false,
    val minZoneDanger: Int = 1,
    val theme: LootTheme = LootTheme.SUPERVIVENCIA
)

@JsonClass(generateAdapter = true)
data class ArmorDef(
    val id: String,
    val name: String,
    val slot: EquipSlot,
    val desc: String,
    val baseVid: Int = 0,
    val baseDef: Int = 0,
    val baseAtq: Int = 0,
    val basePre: Int = 0,
    val baseVel: Int = 0,
    val baseAntiStress: Int = 0,
    val baseNoiseReduce: Int = 0,
    val minZoneDanger: Int = 1,
    val theme: LootTheme = LootTheme.SUPERVIVENCIA
)

@JsonClass(generateAdapter = true)
data class OwnedWeapon(
    val weaponId: String,
    val rarity: ItemRarity = ItemRarity.COMUN,
    val upgradeLevel: Int = 0, // +0..+8
    val qualityStars: Int = 1, // 1..5 via duplicate fusion!
    val duplicates: Int = 0
)

@JsonClass(generateAdapter = true)
data class OwnedArmor(
    val itemId: String,
    val slot: EquipSlot,
    val rarity: ItemRarity = ItemRarity.COMUN,
    val upgradeLevel: Int = 0,
    val duplicates: Int = 0
)

@JsonClass(generateAdapter = true)
data class OwnedPet(
    val species: PetSpecies,
    val customName: String,
    val rarity: ItemRarity,
    val level: Int = 1,
    val xp: Int = 0,
    val bonusAtq: Int,
    val bonusDef: Int,
    val bonusAntiStress: Int,
    val bonusLoot: Int,
    val id: String = ""
)

@JsonClass(generateAdapter = true)
data class PendingPetOffer(
    val id: String,
    val species: PetSpecies,
    val rarity: ItemRarity,
    val suggestedName: String,
    val storyText: String,
    val bonusAtq: Int,
    val bonusDef: Int,
    val bonusAntiStress: Int,
    val bonusLoot: Int
)

@JsonClass(generateAdapter = true)
data class PlayerProfileState(
    val playerId: String = "",
    val alias: String = "Superviviente",
    val gender: SurvivorGender = SurvivorGender.HOMBRE,
    val roleId: RoleId = RoleId.MEDICO,
    val level: Int = 1,
    val xp: Int = 0,
    val statPoints: Int = 2,
    val statVid: Int = 0,
    val statAtq: Int = 0,
    val statDef: Int = 0,
    val statPre: Int = 0,
    val statVel: Int = 0,
    val statSue: Int = 0,
    // REAL looted inventory only (starts with just starter weapons & worn clothes!)
    val equippedWeaponId: String = "pistol_9mm",
    val equippedSecondaryWeaponId: String = "cuchillo_viejo",
    val ownedWeapons: List<OwnedWeapon> = listOf(
        OwnedWeapon("pistol_9mm", ItemRarity.COMUN, 0, 1, 0),
        OwnedWeapon("cuchillo_viejo", ItemRarity.COMUN, 0, 1, 0)
    ),
    val equippedArmorIds: Map<String, String> = mapOf(
        "CABEZA" to "gorra_gastada",
        "TORSO" to "camisa_rota",
        "PANTALON" to "jeans_gastados",
        "CALZADO" to "tenis_viejos",
        "GUANTES" to "guantes_tela"
    ),
    val ownedArmors: List<OwnedArmor> = listOf(
        OwnedArmor("gorra_gastada", EquipSlot.CABEZA, ItemRarity.COMUN),
        OwnedArmor("camisa_rota", EquipSlot.TORSO, ItemRarity.COMUN),
        OwnedArmor("jeans_gastados", EquipSlot.PANTALON, ItemRarity.COMUN),
        OwnedArmor("tenis_viejos", EquipSlot.CALZADO, ItemRarity.COMUN),
        OwnedArmor("guantes_tela", EquipSlot.GUANTES, ItemRarity.COMUN)
    ),
    // EVERYONE starts WITHOUT a pet! Multiple pets supported with same-species fusion.
    val ownedPet: OwnedPet? = null,
    val ownedPets: List<OwnedPet> = emptyList(),
    val activePetId: String? = null,
    val pendingPetOffer: PendingPetOffer? = null,
    val nextPetOfferNight: Int = 1,
    val personalScrap: Int = 30,
    val bestNight: Int = 1,
    val totalKills: Int = 0,
    val bossesKilled: Int = 0,
    val totalRescues: Int = 0,
    val totalRuns: Int = 0,
    val totalDeaths: Int = 0,
    val unlockedTapes: List<Int> = listOf(1)
) {
    fun xpForNextLevel(): Int = 100 + (level - 1) * 65 + ((level - 1) * (level - 1)) * 2
    fun allPets(): List<OwnedPet> = when {
        ownedPets.isNotEmpty() -> ownedPets
        ownedPet != null -> listOf(ownedPet.copy(id = ownedPet.id.ifBlank { "pet_legacy_1" }))
        else -> emptyList()
    }
    fun effectiveActivePet(): OwnedPet? {
        val list = allPets()
        return list.firstOrNull { it.id.isNotBlank() && it.id == activePetId } ?: ownedPet ?: list.firstOrNull()
    }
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
data class ExpeditionZoneState(
    val id: String,
    val name: String,
    val focusTag: String,
    val desc: String,
    val danger: Int, // 1..5
    val kidnapChancePct: Int,
    val weaponDropPct: Int,
    val armorDropPct: Int,
    val foodWaterWeight: Int,
    val medWeight: Int,
    val stressItemWeight: Int,
    val energyScrapWeight: Int,
    val ammoWeight: Int,
    val lootTheme: LootTheme = LootTheme.SUPERVIVENCIA
)

@JsonClass(generateAdapter = true)
data class ConsoleEntry(
    val id: String,
    val nightNumber: Int,
    val phase: GamePhase,
    val tag: ConsoleTag,
    val author: String,
    val text: String,
    val tone: String = "" // "", "GAIN", "LOSS", "TOTAL_POS", "TOTAL_NEG"
)

@JsonClass(generateAdapter = true)
data class PendingRequest(
    val id: String,
    val kind: RequestKind,
    val fromId: String,
    val fromName: String,
    val title: String,
    val description: String,
    val itemType: ResourceItemType? = null,
    val amount: Int = 1,
    val zoneId: String? = null,
    val difficultyTier: Int = 1,
    val exclusive: Boolean = true,
    val candidateQueue: List<String> = emptyList(),
    val currentTargetId: String? = null,
    val acceptedIds: List<String> = emptyList(),
    val rejectedIds: List<String> = emptyList(),
    val riskText: String = "",
    val createdNight: Int = 1,
    val resolved: Boolean = false
)

@JsonClass(generateAdapter = true)
data class DayChoiceState(
    val id: String,
    val label: String,
    val resultText: String,
    val foodDelta: Int = 0,
    val waterDelta: Int = 0,
    val energyDelta: Int = 0,
    val scrapDelta: Int = 0,
    val ammoDelta: Int = 0,
    val medDelta: Int = 0,
    val antibioticDelta: Int = 0,
    val calmDelta: Int = 0,
    val petFoodDelta: Int = 0,
    val barricadeDelta: Int = 0,
    val noiseDelta: Int = 0,
    val hpDelta: Int = 0,
    val stressDelta: Int = 0,
    val affinityDelta: Int = 0,
    val woundOnPick: MedicalStatus? = null,
    val xpReward: Int = 0,
    val requestHelpItem: String = "" // optional: spawns a request to teammates!
)

@JsonClass(generateAdapter = true)
data class DayEventState(
    val id: String,
    val nightNumber: Int,
    val actorId: String,
    val actorName: String,
    val title: String,
    val story: String,
    val speakerName: String = "Radio 86",
    val weatherHint: String = "DESPEJADO",
    val conditionTag: String = "",
    val scope: EventScope = EventScope.SOLO,
    val actorGender: SurvivorGender = SurvivorGender.HOMBRE,
    val secondaryActorId: String = "",
    val secondaryActorName: String = "",
    val secondaryActorGender: SurvivorGender = SurvivorGender.HOMBRE,
    val choices: List<DayChoiceState> = emptyList(),
    val resolved: Boolean = false
)

@JsonClass(generateAdapter = true)
data class SurvivorState(
    val id: String,
    val name: String,
    val gender: SurvivorGender = SurvivorGender.HOMBRE,
    val roleId: RoleId,
    val isHuman: Boolean,
    val isHost: Boolean = false,
    val level: Int = 1,
    val maxHp: Int = 120,
    val hp: Int = 120,
    val hunger: Int = 85, // 100 full -> 0 starving
    val thirst: Int = 85, // 100 hydrated -> 0 dehydrated
    val radiationSv: Int = 0, // 0 Sv safe -> 100 Sv radiation sickness / death!
    val medicalStatus: MedicalStatus = MedicalStatus.SANO,
    val woundSeverityTurns: Int = 0,
    val lifeStatus: LifeStatus = LifeStatus.VIVO,
    val attack: Int = 18,
    val defense: Int = 6,
    val critChance: Int = 12,
    val radiationResistance: Int = 0,
    val noiseReduce: Int = 0,
    val weaponName: String = "Pistola 9mm",
    val secondaryWeaponName: String = "Cuchillo Oxidado",
    val secondaryWeaponRarity: ItemRarity = ItemRarity.COMUN,
    val secondaryWeaponDamage: Int = 18,
    val weaponRarity: ItemRarity = ItemRarity.COMUN,
    val weaponStars: Int = 1,
    val weaponUpgrade: Int = 0,
    val isMelee: Boolean = false,
    val petName: String? = null,
    val petSpecies: PetSpecies? = null,
    val petBonusAtq: Int = 0,
    val petBonusDef: Int = 0,
    val petBonusAntiStress: Int = 0,
    val petBonusLoot: Int = 0,
    val skillCooldownLeft: Int = 0,
    val isGuarding: Boolean = false,
    val trustScore: Int = 80,
    val turnActionDone: Boolean = false,
    val kidnappedNight: Int = 0,
    val ammo: Int = 18
)

@JsonClass(generateAdapter = true)
data class NightCombatState(
    val active: Boolean = false,
    val hordeInitial: Int = 0,
    val hordeRemaining: Int = 0,
    val runnersRemaining: Int = 0,
    val shamblersRemaining: Int = 0,
    val specialistsRemaining: Int = 0,
    val runnersDistance: Int = 120,
    val specialistsDistance: Int = 120,
    val shamblersDistance: Int = 120,
    val breachPressure: Int = 0,
    val hordeSector: String = "Calle Superior",
    val hordeDmgPerStrike: Int = 8,
    val bossActive: Boolean = false,
    val bossName: String = "",
    val bossHp: Int = 0,
    val bossMaxHp: Int = 0,
    val nightTurnIndex: Int = 0,
    val roundNumber: Int = 1,
    val killsThisNight: Int = 0,
    val bitesThisNight: Int = 0,
    val distanceMeters: Int = 120,
    val freezeAdvanceRounds: Int = 0,
    val slowAdvancePct: Int = 0
) {
    fun closestEnemyDistance(): Int {
        val list = buildList {
            if (runnersRemaining > 0) add(runnersDistance)
            if (specialistsRemaining > 0) add(specialistsDistance)
            if (shamblersRemaining > 0) add(shamblersDistance)
        }
        return list.minOrNull() ?: distanceMeters
    }
}

@JsonClass(generateAdapter = true)
data class ExpeditionCombatState(
    val active: Boolean = false,
    val zoneId: String = "",
    val zoneName: String = "",
    val difficultyTier: Int = 1,
    val soloMode: Boolean = true,
    val participantIds: List<String> = emptyList(),
    val enemiesInitial: Int = 0,
    val enemiesRemaining: Int = 0,
    val runnersRemaining: Int = 0,
    val shamblersRemaining: Int = 0,
    val specialistsRemaining: Int = 0,
    val runnersDistance: Int = 120,
    val specialistsDistance: Int = 120,
    val shamblersDistance: Int = 120,
    val specialistLabel: String = "Irradiados",
    val distanceMeters: Int = 120,
    val roundNumber: Int = 1,
    val turnInTeamIndex: Int = 0,
    val killsThisExp: Int = 0,
    val ammoSpent: Int = 0,
    val radiationGained: Int = 0,
    val freezeAdvanceRounds: Int = 0,
    val slowAdvancePct: Int = 0
) {
    fun closestEnemyDistance(): Int {
        val list = buildList {
            if (runnersRemaining > 0) add(runnersDistance)
            if (specialistsRemaining > 0) add(specialistsDistance)
            if (shamblersRemaining > 0) add(shamblersDistance)
        }
        return list.minOrNull() ?: distanceMeters
    }
}

@JsonClass(generateAdapter = true)
data class RunSnapshot(
    val sessionId: String = "",
    val roomName: String = "Búnker-86",
    val lockedRoleId: RoleId = RoleId.MEDICO,
    val isMultiplayer: Boolean = false,
    val betrayalEnabled: Boolean = true,
    val prologueDismissed: Boolean = false,
    val nightNumber: Int = 1,
    val phase: GamePhase = GamePhase.DIA,
    val dayStage: DayStage = DayStage.SITUACION,
    val mainActionTaken: Boolean = false,
    val aiStepStage: Int = 0,
    val turnSummaryLines: List<String> = emptyList(),
    val weather: WeatherType = WeatherType.DESPEJADO,
    val food: Int = 14,
    val water: Int = 14,
    val ammo: Int = 42,
    val sharedScrap: Int = 35,
    val medkits: Int = 3,
    val antibiotics: Int = 2,
    val iodineTablets: Int = 3,
    val petFood: Int = 2,
    val noiseLevel: Int = 12,
    val barricadeHp: Int = 220,
    val barricadeMaxHp: Int = 220,
    val rooms: List<ShelterRoomState> = emptyList(),
    val survivors: List<SurvivorState> = emptyList(),
    val turnIndex: Int = 0, // strict linear turn order 0..3!
    val dayEvent: DayEventState? = null,
    val pendingRequests: List<PendingRequest> = emptyList(),
    val affinities: Map<String, Int> = emptyMap(),
    val consoleLog: List<ConsoleEntry> = emptyList(),
    val nightCombat: NightCombatState = NightCombatState(),
    val expeditionCombat: ExpeditionCombatState = ExpeditionCombatState(),
    val totalRunKills: Int = 0,
    val totalRescues: Int = 0,
    val totalDeaths: Int = 0,
    val runEnded: Boolean = false,
    val runVictory50: Boolean = false,
    val endTitle: String = "",
    val endSummary: String = "",
    val recentEventKeys: List<String> = emptyList()
) {
    fun currentTurnSurvivor(): SurvivorState? = survivors.getOrNull(turnIndex)
    fun livingSurvivors(): List<SurvivorState> = survivors.filter { it.lifeStatus == LifeStatus.VIVO }
    fun canSurrender(): Boolean = livingSurvivors().size <= 1 || barricadeHp <= 0 || nightNumber >= 1
}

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
    val gender: SurvivorGender = SurvivorGender.HOMBRE,
    val roleId: RoleId,
    val level: Int,
    val maxHp: Int,
    val attack: Int,
    val defense: Int,
    val critChance: Int,
    val radiationResistance: Int,
    val noiseReduce: Int,
    val weaponName: String,
    val weaponRarity: ItemRarity,
    val weaponStars: Int,
    val weaponUpgrade: Int,
    val isMelee: Boolean,
    val petName: String? = null,
    val petSpecies: PetSpecies? = null,
    val petBonusAtq: Int = 0,
    val petBonusDef: Int = 0,
    val petBonusAntiStress: Int = 0,
    val petBonusLoot: Int = 0,
    val ammo: Int = 18
)
