package com.example.data

object GameCatalog {

    val weapons: List<WeaponDef> = listOf(
        WeaponDef("pistol_9mm", "Pistola 9mm", "Ligera", 18, 1.55f, 12, 0.72f, 0),
        WeaponDef("pistola_sil", "Pistola Silenciada", "Sigilo", 17, 1.65f, 4, 0.70f, 35),
        WeaponDef("cuchillo_tactico", "Cuchillo Táctico", "Cuerpo a Cuerpo", 22, 1.95f, 2, 0.35f, 0),
        WeaponDef("bate_clavos", "Bate con Clavos", "Cuerpo a Cuerpo", 28, 1.55f, 4, 0.38f, 30),
        WeaponDef("hacha_pesada", "Hacha de Bombero", "Pesada", 36, 1.20f, 5, 0.40f, 45),
        WeaponDef("ballesta_sil", "Ballesta Silenciosa", "Sigilo", 32, 1.15f, 3, 0.85f, 50),
        WeaponDef("escopeta_corta", "Escopeta Corta", "Escopeta", 26, 0.95f, 22, 0.56f, 40, isShotgun = true),
        WeaponDef("recortada_doble", "Recortada Doble", "Escopeta", 38, 0.85f, 26, 0.58f, 75, isShotgun = true),
        WeaponDef("subfusil_mp84", "Subfusil MP-84", "Automática", 16, 2.85f, 18, 0.74f, 65),
        WeaponDef("rifle_cerrojo", "Rifle de Cerrojo", "Precisión", 54, 0.85f, 20, 0.96f, 80, pierceCount = 2),
        WeaponDef("carabina_plasma", "Carabina Volt-86", "Experimental", 46, 1.85f, 14, 0.90f, 160, pierceCount = 2)
    )

    val gears: List<GearDef> = listOf(
        GearDef("chaqueta_80s", "Chaqueta Neón 80s", "Básica pero con actitud.", bonusVid = 10, bonusDef = 2, costScrap = 0),
        GearDef("casco_antigas", "Casco Antigas", "Protege contra ácido y mordidas.", bonusVid = 25, bonusDef = 6, costScrap = 40),
        GearDef("chaleco_kevlar", "Chaleco Kevlar", "Armadura seria contra asaltantes.", bonusVid = 45, bonusDef = 12, costScrap = 85),
        GearDef("silenciador_kit", "Silenciador Pro", "Reduce mucho el ruido en expedición.", bonusPre = 8, noiseReduce = 6, costScrap = 70),
        GearDef("mira_laser", "Mira Láser CRT", "Más daño y precisión crítica.", bonusAtq = 10, bonusPre = 14, costScrap = 95),
        GearDef("exotrajes_86", "Blindaje Directorio", "Equipo pesado de supervivencia máxima.", bonusVid = 90, bonusDef = 20, bonusAtq = 12, costScrap = 190)
    )

    val expeditionZones: List<ExpeditionZoneState> = listOf(
        ExpeditionZoneState("super", "Supermercado Sol-84", "Latas, agua y caminantes entre pasillos oscuros.", 1, 16, 4, 4, 8, 45),
        ExpeditionZoneState("gasolinera", "Gasolinera Estrella", "Chatarra, herramientas y corredores rápidos.", 2, 24, 2, 3, 12, 65),
        ExpeditionZoneState("comisaria", "Comisaría Distrito 7", "Armas, munición y asaltantes armados.", 3, 30, 2, 2, 22, 85),
        ExpeditionZoneState("hospital", "Hospital Santa Bruma", "Botiquines, infectados ácidos y brutos.", 3, 34, 3, 4, 14, 95),
        ExpeditionZoneState("radio_fm", "Torre Radio FM-86", "Cintas de historia y piezas de electrónica rara.", 4, 44, 2, 3, 18, 125),
        ExpeditionZoneState("bunker_mil", "Base Militar Cero", "Alto riesgo, hordas duras y botín legendario.", 5, 65, 4, 4, 30, 170)
    )

    fun initialRooms(): List<ShelterRoomState> = listOf(
        ShelterRoomState("barricadas", "Barricadas", "+80 HP máx de defensa nocturna por nivel.", 1, 5),
        ShelterRoomState("armeria", "Armería", "Aumenta +10% daño de todo el escuadrón por nivel.", 1, 5),
        ShelterRoomState("enfermeria", "Enfermería", "Recupera HP tras cada noche sobrevivida.", 1, 5),
        ShelterRoomState("huerto", "Huerto Hidropónico", "Produce comida y agua cada amanecer.", 1, 5),
        ShelterRoomState("generador", "Generador de Focos", "Reduce penalizaciones de apagón y niebla.", 1, 5),
        ShelterRoomState("antena", "Antena Walkie-Talkie", "+XP y más pistas de la historia de 50 noches.", 1, 5)
    )

    fun weaponById(id: String): WeaponDef = weapons.firstOrNull { it.id == id } ?: weapons.first()
    fun gearById(id: String): GearDef = gears.firstOrNull { it.id == id } ?: gears.first()

    fun chapterTitle(night: Int): String = when {
        night <= 10 -> "CAP. I · El Apagón de Neón (N.1–10)"
        night <= 20 -> "CAP. II · Cuarentena del Directorio (N.11–20)"
        night <= 30 -> "CAP. III · La Frecuencia Infectada (N.21–30)"
        night <= 40 -> "CAP. IV · Guerra de los Refugios (N.31–40)"
        night <= 50 -> "CAP. V · Paciente Cero (N.41–50)"
        else -> "MODO INFINITO · Sobrevive al Olvido"
    }

    fun storySnippetForNight(night: Int): String = when (night) {
        1 -> "La radio del refugio despierta con una voz alegre de 1985: «¡Mantengan la calma, solo es una gripe muy entusiasta!». Afuera, las farolas rosas alumbran siluetas que arrastran los pies."
        2 -> "Encuentran un casete pegado en el portón: «Día 2 del brote. No abran a los vecinos si piden sal... ni si no la piden»."
        5 -> "Los primeros corredores empiezan a agruparse bajo la lluvia. Alguien del barrio marcó vuestro refugio con pintura fluorescente."
        10 -> "¡ALERTA DE JEFE! Un gigante cubierto de asfalto y cadenas bloquea la avenida. Dicen que fue el jefe de obra del metro sellado."
        11 -> "Tras vencer al Coloso, captáis una transmisión del Directorio Cero: «El muro de cuarentena sigue en pie. Nadie saldrá vivo»."
        15 -> "Un grupo de asaltantes ofrece tregua falsa por vuestros botiquines. La comida escasea y los nervios en cabina están al límite."
        20 -> "¡ALERTA DE JEFE! El Sargento Bio-Cero, envuelto en su traje militar rasgado, lidera una escuadra de infectados y mercenarios."
        25 -> "La frecuencia 86.0 emite una canción infantil invertida. Los que la oyen demasiado tiempo comienzan a caminar hacia la niebla."
        30 -> "¡ALERTA DE JEFE! La Locutora Infectada transmite desde un altavoz móvil; su voz descontrola las hordas cercanas."
        35 -> "Las barricadas tiemblan cada noche. Descubrís que el brote nació en el proyecto 'Sonrisa-86' para crear trabajadores incansables."
        40 -> "¡ALERTA DE JEFE! El Titán del Búnker derrumba los postes de la esquina. Quedan solo diez noches para llegar al origen."
        45 -> "El cielo nocturno brilla con ceniza verde y estática constante. Cada bala pesa oro y cada compañero caído duele el doble."
        49 -> "Última víspera. La señal del Paciente Cero late justo frente a vuestro refugio. Preparad cada arma y cada habilidad."
        50 -> "¡NOCHE FINAL 50! PACIENTE CERO emerge de la niebla eléctrica. Si sobreviven a esta horda, habrán roto la maldición de 1986."
        else -> {
            val templates = listOf(
                "Noche $night: el asfalto aún huele a ozono y cintas quemadas. El grupo revisa cargadores en silencio.",
                "Noche $night: una emisión de walkie-talkie advierte de pasos rápidos al este. La lluvia borra las huellas.",
                "Noche $night: la moral cuelga de un hilo, pero los reflectores siguen encendidos. Otro amanecer hay que ganárselo.",
                "Noche $night: el vecindario se llena de sombras más duras cada día. Solo los preparados ven la salida."
            )
            templates[night % templates.size]
        }
    }

    fun weatherForNight(night: Int): WeatherType {
        if (night % 10 == 0) return WeatherType.TORMENTA_RAD
        return when ((night * 3 + 1) % 5) {
            0 -> WeatherType.DESPEJADO
            1 -> WeatherType.LLUVIA_ACIDA
            2 -> WeatherType.NIEBLA_DENSA
            3 -> WeatherType.APAGON
            else -> WeatherType.TORMENTA_RAD
        }
    }

    fun buildNpcAllies(excludeRoleIds: Set<RoleId>, count: Int, nightScale: Int): List<SquadFighterState> {
        val pool = listOf(
            Triple("Vela", RoleId.RADIO, PetId.CASSETTE),
            Triple("Bramante", RoleId.MECANICO, PetId.BIP84),
            Triple("Dra. Soria", RoleId.MEDICO, PetId.ESTATICA),
            Triple("Rocco", RoleId.BOMBERO, PetId.COBRE),
            Triple("Nuria", RoleId.FRANCOTIRADOR, PetId.VOLTIO)
        ).filter { it.second !in excludeRoleIds }

        val levelBonus = (nightScale / 6).coerceIn(0, 6)
        return pool.take(count).mapIndexed { idx, (name, role, pet) ->
            val w = weaponById(role.defaultWeaponId)
            val maxHp = 110 + role.baseVid * 16 + levelBonus * 14
            SquadFighterState(
                id = "npc_${role.name.lowercase()}",
                name = name,
                roleId = role,
                petId = pet,
                isHuman = false,
                level = 1 + levelBonus,
                maxHp = maxHp,
                hp = maxHp,
                attack = w.baseDamage + role.baseAtq * 4 + levelBonus * 3,
                defense = 4 + role.baseDef * 3 + levelBonus * 2,
                critChance = 8 + role.basePre * 4,
                attackSpeed = w.fireRate * (1f + role.baseVel * 0.04f),
                weaponName = w.name,
                weaponLevel = (levelBonus / 2).coerceAtMost(3),
                isShotgun = w.isShotgun,
                skillCooldownMax = role.skillCooldownSec,
                lastQuote = role.nightLine,
                xPos = 0.22f + (idx % 2) * 0.05f
            )
        }
    }

    fun buildFighterFromProfile(profile: PlayerProfileState, isHost: Boolean): SquadFighterState {
        val role = profile.roleId
        val pet = profile.petId
        val w = weaponById(profile.equippedWeaponId)
        val wLvl = profile.weaponLevels[w.id] ?: 0
        val gear = gearById(profile.equippedGearId)
        val maxHp = 110 + (role.baseVid + profile.statVid) * 16 + gear.bonusVid
        val atq = w.baseDamage + wLvl * 7 + (role.baseAtq + profile.statAtq) * 4 + gear.bonusAtq + pet.bonusAtq
        val def = 4 + (role.baseDef + profile.statDef) * 3 + gear.bonusDef + pet.bonusDef
        val crit = (8 + (role.basePre + profile.statPre) * 4 + gear.bonusPre).coerceIn(5, 75)
        val velMult = 1f + (role.baseVel + profile.statVel) * 0.05f
        return SquadFighterState(
            id = profile.playerId,
            name = profile.alias,
            roleId = role,
            petId = pet,
            isHuman = true,
            isHost = isHost,
            level = profile.level,
            maxHp = maxHp,
            hp = maxHp,
            attack = atq,
            defense = def,
            critChance = crit,
            attackSpeed = (w.fireRate * velMult).coerceIn(0.6f, 4.5f),
            weaponName = w.name,
            weaponLevel = wLvl,
            isShotgun = w.isShotgun,
            skillCooldownMax = (role.skillCooldownSec / (1f + profile.statVel * 0.04f)).coerceAtLeast(5f),
            lastQuote = role.nightLine,
            xPos = 0.27f
        )
    }
}
