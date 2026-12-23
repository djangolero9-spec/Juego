package com.example.data

object GameCatalog {

    const val TOTAL_SURVIVORS = 4

    val prologueSections: List<Pair<String, String>> = listOf(
        "OCTUBRE 1986 · EL SILENCIO EN FM-86" to
            "A las 03:40 de la madrugada la señal de emergencia estatal se cortó entre chirridos metálicos. En menos de seis horas las sirenas dejaron paso a incendios y estampidas en cada avenida.",
        "EL CIERRE DEL BÚNKER FIJO" to
            "Cuatro desconocidos alcanzaron este sótano blindado antes de que cayera el portón hidráulico. Nadie confía del todo en nadie todavía, y las raciones apenas alcanzan para empezar.",
        "CINCUENTA NOCHES POR DELANTE" to
            "Cada jornada exige sangre fría: enfrentar dilemas crudos, racionar agua y munición, decidir si arriesgas la piel en incursiones de Nivel 1 a 5 y sobrevivir al asedio nocturno. Lo que rompas con tus compañeros hoy puede costarte una puñalada mañana."
    )

    val weapons: List<WeaponDef> = listOf(
        // Starters (common basics — players must explore to find stronger weapons!)
        WeaponDef("pistol_9mm", "Pistola 9mm", "Ligera", 18, 12, hitsCount = 1, ammoPerShot = 3, minZoneDanger = 1),
        WeaponDef("cuchillo_viejo", "Cuchillo Oxidado", "Cuerpo a Cuerpo", 17, 2, hitsCount = 1, ammoPerShot = 0, isMelee = true, minZoneDanger = 1),
        WeaponDef("bate_madera", "Bate de Madera", "Cuerpo a Cuerpo", 21, 4, hitsCount = 1, ammoPerShot = 0, isMelee = true, minZoneDanger = 1),
        WeaponDef("hacha_vieja", "Hacha Desgastada", "Cuerpo a Cuerpo", 26, 5, hitsCount = 1, ammoPerShot = 0, isMelee = true, minZoneDanger = 1),
        WeaponDef("llave_inglesa", "Llave Inglesa Pesada", "Cuerpo a Cuerpo", 23, 4, hitsCount = 1, ammoPerShot = 0, isMelee = true, minZoneDanger = 1),
        WeaponDef("escopeta_vieja", "Escopeta Recortada", "Escopeta", 28, 22, hitsCount = 2, ammoPerShot = 4, minZoneDanger = 1),
        WeaponDef("rifle_viejo", "Rifle de Caza", "Precisión", 34, 20, hitsCount = 1, ammoPerShot = 3, minZoneDanger = 1),
        WeaponDef("pistola_sil", "Pistola Silenciada", "Sigilo", 21, 4, hitsCount = 1, ammoPerShot = 3, minZoneDanger = 1),
        // Lootable upgrades found in expeditions/events!
        WeaponDef("bate_clavos", "Bate con Clavos", "Cuerpo a Cuerpo", 34, 5, hitsCount = 1, ammoPerShot = 0, isMelee = true, minZoneDanger = 2),
        WeaponDef("ballesta_sil", "Ballesta de Caza", "Sigilo", 38, 3, hitsCount = 1, ammoPerShot = 1, minZoneDanger = 2),
        WeaponDef("subfusil_mp84", "Subfusil MP-84", "Automática", 24, 18, hitsCount = 3, ammoPerShot = 5, minZoneDanger = 3),
        WeaponDef("escopeta_tactica", "Escopeta Táctica 86", "Escopeta", 44, 24, hitsCount = 2, ammoPerShot = 4, minZoneDanger = 3),
        WeaponDef("rifle_asalto", "Carabina Militar R-8", "Asalto", 42, 18, hitsCount = 2, ammoPerShot = 4, minZoneDanger = 4),
        WeaponDef("lanzagranadas", "Mortero de Chatarra", "Pesada", 62, 30, hitsCount = 3, ammoPerShot = 6, minZoneDanger = 5)
    )

    val armors: List<ArmorDef> = listOf(
        // CABEZA
        ArmorDef("gorra_gastada", "Gorra Gastada", EquipSlot.CABEZA, "Solo te cubre del sol.", baseVid = 4, baseDef = 1, minZoneDanger = 1),
        ArmorDef("casco_obra", "Casco de Obra", EquipSlot.CABEZA, "Protección básica contra golpes.", baseVid = 12, baseDef = 4, minZoneDanger = 1),
        ArmorDef("casco_antigas", "Casco Antigas", EquipSlot.CABEZA, "Reduce estrés en tormentas ácidas.", baseVid = 18, baseDef = 6, baseAntiStress = 6, minZoneDanger = 2),
        ArmorDef("casco_tactico", "Casco Táctico 86", EquipSlot.CABEZA, "Blindaje policial y visor nocturno.", baseVid = 30, baseDef = 10, basePre = 5, minZoneDanger = 4),
        // TORSO
        ArmorDef("camisa_rota", "Camisa Rota", EquipSlot.TORSO, "Casi no protege nada.", baseVid = 4, baseDef = 1, minZoneDanger = 1),
        ArmorDef("chaqueta_80s", "Chaqueta Cuero 80s", EquipSlot.TORSO, "Estilo retro y algo de aguante.", baseVid = 16, baseDef = 4, baseAntiStress = 4, minZoneDanger = 1),
        ArmorDef("chaleco_ref", "Chaleco Reflectante", EquipSlot.TORSO, "Bolsillos útiles para el refugio.", baseVid = 22, baseDef = 6, baseNoiseReduce = 3, minZoneDanger = 2),
        ArmorDef("chaleco_kevlar", "Chaleco Kevlar", EquipSlot.TORSO, "Frena mordidas y disparos.", baseVid = 42, baseDef = 13, minZoneDanger = 3),
        ArmorDef("coraza_mil", "Coraza Directorio", EquipSlot.TORSO, "Blindaje militar pesado.", baseVid = 70, baseDef = 20, baseAtq = 6, minZoneDanger = 5),
        // PANTALON
        ArmorDef("jeans_gastados", "Jeans Gastados", EquipSlot.PANTALON, "Cómodos pero frágiles.", baseVid = 4, baseDef = 1, minZoneDanger = 1),
        ArmorDef("pantalon_cargo", "Pantalón Cargo", EquipSlot.PANTALON, "Bolsillos amplios y tela gruesa.", baseVid = 14, baseDef = 4, baseNoiseReduce = 2, minZoneDanger = 2),
        ArmorDef("pantalon_acol", "Pantalón Acolchado", EquipSlot.PANTALON, "Amortigua caídas y mordidas bajas.", baseVid = 24, baseDef = 8, minZoneDanger = 3),
        ArmorDef("pantalon_blind", "Pantalón Blindado", EquipSlot.PANTALON, "Placas ligeras para zonas letales.", baseVid = 42, baseDef = 14, minZoneDanger = 4),
        // CALZADO
        ArmorDef("tenis_viejos", "Tenis Viejos", EquipSlot.CALZADO, "Huelen raro pero sirven.", baseDef = 1, baseVel = 1, minZoneDanger = 1),
        ArmorDef("zapatos_tacticos", "Zapatos Tácticos", EquipSlot.CALZADO, "Sigilo y pisada firme.", baseVid = 10, baseDef = 4, baseVel = 3, baseNoiseReduce = 5, minZoneDanger = 2),
        ArmorDef("botas_obra", "Botas de Obra", EquipSlot.CALZADO, "Puntera de acero resistente.", baseVid = 18, baseDef = 7, baseAtq = 3, minZoneDanger = 2),
        ArmorDef("botas_mil", "Botas Militares", EquipSlot.CALZADO, "Agarre total en barro y asalto.", baseVid = 28, baseDef = 10, baseVel = 4, baseNoiseReduce = 4, minZoneDanger = 4),
        // GUANTES
        ArmorDef("guantes_tela", "Guantes de Tela", EquipSlot.GUANTES, "Mínimo abrigo.", baseAtq = 1, minZoneDanger = 1),
        ArmorDef("guantes_cuero", "Guantes de Cuero", EquipSlot.GUANTES, "Mejor agarre en cuerpo a cuerpo.", baseAtq = 4, baseDef = 3, basePre = 2, minZoneDanger = 2),
        ArmorDef("guantes_tacticos", "Guantes Tácticos", EquipSlot.GUANTES, "Precisión superior y anti-cortes.", baseAtq = 7, baseDef = 6, basePre = 6, minZoneDanger = 4)
    )

    val expeditionZones: List<ExpeditionZoneState> = listOf(
        ExpeditionZoneState(
            "residencial", "Barrio Residencial", "Equilibrada (un poco de todo)",
            "Casas saqueadas con víveres escasos, ropa útil y mascotas perdidas entre escombros.",
            danger = 1, kidnapChancePct = 6, weaponDropPct = 14, armorDropPct = 20,
            foodWaterWeight = 3, medWeight = 1, stressItemWeight = 2, energyScrapWeight = 2, ammoWeight = 2
        ),
        ExpeditionZoneState(
            "supermercado", "Supermercado Sol-84", "MUCHA Comida y Agua",
            "Pasillos oscuros disputados por carroñeros hambrientos; raciones escondidas en cámaras frías.",
            danger = 1, kidnapChancePct = 8, weaponDropPct = 8, armorDropPct = 12,
            foodWaterWeight = 7, medWeight = 1, stressItemWeight = 2, energyScrapWeight = 1, ammoWeight = 1
        ),
        ExpeditionZoneState(
            "farmacia", "Farmacia El Faro", "Botiquines y Antibióticos",
            "Estanterías rotas con fármacos valiosos bajo cristales y charcos infectados.",
            danger = 2, kidnapChancePct = 10, weaponDropPct = 8, armorDropPct = 14,
            foodWaterWeight = 1, medWeight = 6, stressItemWeight = 2, energyScrapWeight = 1, ammoWeight = 1
        ),
        ExpeditionZoneState(
            "musica_cine", "Tienda de Casetes y Cine", "Anti-Estrés / Cordura",
            "Casetes de los 80, proyectores, alcohol y calmantes para contener la locura.",
            danger = 2, kidnapChancePct = 10, weaponDropPct = 10, armorDropPct = 18,
            foodWaterWeight = 2, medWeight = 1, stressItemWeight = 8, energyScrapWeight = 2, ammoWeight = 1
        ),
        ExpeditionZoneState(
            "metro", "Túnel del Metro 86", "Chatarra, Mochilas y Armas",
            "Vagones descarrilados sin luz donde acechan corredores en absoluta penumbra.",
            danger = 3, kidnapChancePct = 14, weaponDropPct = 20, armorDropPct = 24,
            foodWaterWeight = 2, medWeight = 2, stressItemWeight = 1, energyScrapWeight = 5, ammoWeight = 3
        ),
        ExpeditionZoneState(
            "subestacion", "Subestación y Taller", "Energía y Chatarra",
            "Baterías industriales, piezas metálicas y herramientas vigiladas por errantes.",
            danger = 3, kidnapChancePct = 14, weaponDropPct = 16, armorDropPct = 22,
            foodWaterWeight = 1, medWeight = 1, stressItemWeight = 1, energyScrapWeight = 8, ammoWeight = 2
        ),
        ExpeditionZoneState(
            "hospital", "Hospital Santa Bruma", "Antibióticos y Cirugía Crítica",
            "Pabellones infestados de infectados ácidos; sangre garantizada por cada frasco rescatado.",
            danger = 3, kidnapChancePct = 16, weaponDropPct = 12, armorDropPct = 20,
            foodWaterWeight = 1, medWeight = 8, stressItemWeight = 2, energyScrapWeight = 1, ammoWeight = 2
        ),
        ExpeditionZoneState(
            "torre_radio", "Torre de Radio FM-86", "Energía, Pistas y Equipo",
            "Azotea batida por estática y bandidos que controlan los repetidores de onda.",
            danger = 4, kidnapChancePct = 18, weaponDropPct = 24, armorDropPct = 28,
            foodWaterWeight = 1, medWeight = 1, stressItemWeight = 3, energyScrapWeight = 6, ammoWeight = 4
        ),
        ExpeditionZoneState(
            "comisaria", "Comisaría Distrito 7", "Armas, Munición y Chalecos",
            "Asaltantes armados custodian la bóveda de armas y las taquillas tácticas.",
            danger = 4, kidnapChancePct = 20, weaponDropPct = 36, armorDropPct = 32,
            foodWaterWeight = 1, medWeight = 2, stressItemWeight = 1, energyScrapWeight = 2, ammoWeight = 7
        ),
        ExpeditionZoneState(
            "base_militar", "Base Militar Cero", "Armas Épicas y Blindaje Pesado",
            "Matadero letal con patrullas y minas; entrar en niveles altos deja heridas seguras.",
            danger = 5, kidnapChancePct = 28, weaponDropPct = 48, armorDropPct = 44,
            foodWaterWeight = 2, medWeight = 3, stressItemWeight = 1, energyScrapWeight = 4, ammoWeight = 8
        )
    )

    fun initialRooms(): List<ShelterRoomState> = listOf(
        ShelterRoomState("barricadas", "Barricadas Fijas", "+80 HP máx de defensa del búnker por nivel.", 1, 5),
        ShelterRoomState("taller_armas", "Taller de Armas", "+8% daño del grupo y menos costo al mejorar armas.", 1, 5),
        ShelterRoomState("enfermeria", "Enfermería", "Cura HP y reduce riesgo de infección cada amanecer.", 1, 5),
        ShelterRoomState("huerto", "Huerto Interior", "Produce comida y agua extra al amanecer.", 1, 5),
        ShelterRoomState("generador", "Generador Eléctrico", "Ahorra energía y reduce penalizaciones de apagón.", 1, 5),
        ShelterRoomState("sala_descanso", "Sala de Descanso", "Mejora descanso y alivia estrés diario de los 4 sobrevivientes.", 1, 5)
    )

    fun weaponById(id: String): WeaponDef = weapons.firstOrNull { it.id == id } ?: weapons.first()
    fun armorById(id: String): ArmorDef = armors.firstOrNull { it.id == id } ?: armors.first()
    fun zoneById(id: String): ExpeditionZoneState = expeditionZones.firstOrNull { it.id == id } ?: expeditionZones.first()

    fun chapterTitle(night: Int): String = when {
        night <= 10 -> "CAP. I · Búnker Bajo Sitio (N.1–10)"
        night <= 20 -> "CAP. II · Cuarentena del Directorio (N.11–20)"
        night <= 30 -> "CAP. III · La Frecuencia Infectada (N.21–30)"
        night <= 40 -> "CAP. IV · Guerra de los Refugios (N.31–40)"
        night <= 50 -> "CAP. V · Paciente Cero (N.41–50)"
        else -> "MODO INFINITO · Hasta la Última Bala"
    }

    fun storySnippetForNight(night: Int): String = when (night) {
        1 -> "Selláis el portón de acero del búnker fijo. La radio FM-86 chisporrotea: «No salgan solos. Los saqueadores ya no buscan comida: buscan gente»."
        5 -> "Los corredores aprenden a rascar las rendijas de ventilación. El estrés en el comedor ya provoca discusiones."
        10 -> "¡JEFE EN LA CALLE! El Coloso de Asfalto golpea la barricada con cadenas oxidadas."
        20 -> "¡JEFE EN LA CALLE! El Sargento Bio-Cero rodea el búnker con bengalas rojas y mercenarios infectados."
        30 -> "¡JEFE EN LA CALLE! La Locutora Infectada transmite desde un altavoz en la azotea vecina, volviendo locas a las hordas."
        40 -> "¡JEFE EN LA CALLE! El Titán del Búnker hace temblar las paredes subterráneas."
        50 -> "¡NOCHE FINAL 50! PACIENTE CERO emerge de la niebla verde. Si cae esta noche, sobrevivieron al silencio de 1986."
        else -> listOf(
            "Noche $night: el zumbido del generador es el único ruido que os recuerda que seguís vivos.",
            "Noche $night: afuera, un walkie-talkie abandonado repite un pedido de rescate de hace días.",
            "Noche $night: alguien marca con tiza otra raya en el muro de cemento del búnker."
        )[night % 3]
    }

    fun weatherForNight(night: Int): WeatherType {
        if (night % 10 == 0) return WeatherType.TORMENTA_RAD
        return when ((night * 3 + 2) % 5) {
            0 -> WeatherType.DESPEJADO
            1 -> WeatherType.LLUVIA_ACIDA
            2 -> WeatherType.NIEBLA_DENSA
            3 -> WeatherType.APAGON
            else -> WeatherType.TORMENTA_RAD
        }
    }

    fun hordeSector(night: Int): String = listOf(
        "Calle Superior", "Patio Trasero", "Bulevar Norte", "Acceso del Metro", "Calzada Principal"
    )[night % 5]

    fun bossNameForNight(night: Int): String = when {
        night >= 50 -> "JEFE FINAL · PACIENTE CERO"
        night >= 40 -> "JEFE · Titán del Búnker"
        night >= 30 -> "JEFE · La Locutora Infectada"
        night >= 20 -> "JEFE · Sargento Bio-Cero"
        else -> "JEFE · Coloso de Asfalto"
    }

    fun buildSurvivorFromProfile(profile: PlayerProfileState, isHost: Boolean): SurvivorState {
        val computed = ProfileProgression.computeStats(profile)
        val wOwned = profile.ownedWeapons.firstOrNull { it.weaponId == profile.equippedWeaponId }
            ?: profile.ownedWeapons.first()
        val wDef = weaponById(wOwned.weaponId)
        val pet = profile.ownedPet
        return SurvivorState(
            id = profile.playerId,
            name = profile.alias.ifBlank { "Superviviente" },
            roleId = profile.roleId,
            isHuman = true,
            isHost = isHost,
            level = profile.level,
            maxHp = computed.maxHp,
            hp = computed.maxHp,
            hunger = 85,
            thirst = 85,
            stress = 10,
            attack = computed.attack,
            defense = computed.defense,
            critChance = computed.critChance,
            antiStress = computed.antiStress,
            noiseReduce = computed.noiseReduce,
            weaponName = wDef.name,
            weaponRarity = wOwned.rarity,
            weaponStars = wOwned.qualityStars,
            weaponUpgrade = wOwned.upgradeLevel,
            isMelee = wDef.isMelee,
            petName = pet?.customName,
            petSpecies = pet?.species,
            petBonusAtq = pet?.bonusAtq ?: 0,
            petBonusDef = pet?.bonusDef ?: 0,
            petBonusAntiStress = pet?.bonusAntiStress ?: 0,
            petBonusLoot = pet?.bonusLoot ?: 0
        )
    }

    fun buildAiSurvivors(excludeIds: Set<String>, neededCount: Int): List<SurvivorState> {
        val roster = listOf(
            "Vela" to RoleId.RADIO,
            "Bramante" to RoleId.MECANICO,
            "Dra. Soria" to RoleId.MEDICO,
            "Rocco" to RoleId.BOMBERO,
            "Nuria" to RoleId.FRANCOTIRADOR,
            "Tadeo" to RoleId.EXPLORADOR,
            "Mina" to RoleId.COCINERO,
            "Kiko" to RoleId.ATLETA,
            "Salva" to RoleId.SAQUEADOR,
            "Olga" to RoleId.POLICIA
        )
        return roster.filterNot { "ai_${it.first.lowercase()}" in excludeIds }.take(neededCount).map { (name, role) ->
            val w = weaponById(role.starterWeaponId)
            val maxHp = 105 + role.baseVid * 16 + if (role == RoleId.BOMBERO) 30 else 0
            SurvivorState(
                id = "ai_${name.lowercase()}",
                name = name,
                roleId = role,
                isHuman = false,
                level = 1,
                maxHp = maxHp,
                hp = maxHp,
                hunger = 80,
                thirst = 80,
                stress = 12,
                attack = w.baseDamage + role.baseAtq * 4,
                defense = 4 + role.baseDef * 3,
                critChance = 8 + role.basePre * 4 + if (role == RoleId.FRANCOTIRADOR) 12 else 0,
                weaponName = w.name,
                weaponRarity = ItemRarity.COMUN,
                weaponStars = 1,
                weaponUpgrade = 0,
                isMelee = w.isMelee
                // AI survivors also start WITHOUT pets!
            )
        }
    }
}
