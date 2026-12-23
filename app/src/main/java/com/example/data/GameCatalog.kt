package com.example.data

import kotlin.random.Random

data class NightChronicleEvent(
    val title: String,
    val chronicle: String,
    val foodDelta: Int = 0,
    val waterDelta: Int = 0,
    val scrapDelta: Int = 0,
    val ammoDelta: Int = 0,
    val energyDelta: Int = 0,
    val medDelta: Int = 0,
    val calmDelta: Int = 0,
    val barricadeDelta: Int = 0,
    val stressDeltaAll: Int = 0,
    val hpDeltaAll: Int = 0
)

object GameCatalog {

    const val TOTAL_SURVIVORS = 4

    val prologueSections: List<Pair<String, String>> = listOf(
        "TRANSMISIÓN FM-86 · EL DÍA DEL DESTELLO" to
            "El brote nació en el Hospital Santa Bruma en octubre de 1986. En 48 horas la infección tomó tres ciudades. Como último recurso, el alto mando lanzó bombas nucleares tácticas para contener el contagio.",
        "AFUERA · CENIZA, MUTANTES Y SAQUEADORES" to
            "Ahora el cielo escupe ceniza radiactiva y allá afuera no solo caminan infectados: también vagan mutantes irradiados y saqueadores desesperados buscando comida, armas y refugio.",
        "4 SOBREVIVIENTES · 50 NOCHES" to
            "Cuatro sobrevivientes alcanzaron este búnker antes del cierre hidráulico. Tu meta: sobrevivir 50 noches administrando suministros, curando heridas y defendiendo el portón juntos."
    )

    val weapons: List<WeaponDef> = listOf(
        // Starters & Nivel 1 (11)
        WeaponDef("pistol_9mm", "Pistola 9mm", "Ligera", 19, 12, hitsCount = 1, ammoPerShot = 3, minZoneDanger = 1, theme = LootTheme.POLICIAL),
        WeaponDef("revolver_38", "Revólver .38", "Ligera", 22, 14, hitsCount = 1, ammoPerShot = 3, minZoneDanger = 1, theme = LootTheme.CIVIL),
        WeaponDef("cuchillo_viejo", "Cuchillo Oxidado", "Cuerpo a Cuerpo", 18, 2, hitsCount = 1, ammoPerShot = 0, isMelee = true, minZoneDanger = 1, theme = LootTheme.CIVIL),
        WeaponDef("bate_madera", "Bate de Madera", "Cuerpo a Cuerpo", 22, 4, hitsCount = 1, ammoPerShot = 0, isMelee = true, minZoneDanger = 1, theme = LootTheme.CIVIL),
        WeaponDef("hacha_vieja", "Hacha de Mano", "Cuerpo a Cuerpo", 27, 5, hitsCount = 1, ammoPerShot = 0, isMelee = true, minZoneDanger = 1, theme = LootTheme.INDUSTRIAL),
        WeaponDef("llave_inglesa", "Llave Inglesa Pesada", "Cuerpo a Cuerpo", 24, 4, hitsCount = 1, ammoPerShot = 0, isMelee = true, minZoneDanger = 1, theme = LootTheme.INDUSTRIAL),
        WeaponDef("palanca_acero", "Palanca de Acero", "Cuerpo a Cuerpo", 26, 4, hitsCount = 1, ammoPerShot = 0, isMelee = true, minZoneDanger = 1, theme = LootTheme.INDUSTRIAL),
        WeaponDef("escopeta_recortada", "Escopeta Recortada", "Escopeta", 30, 22, hitsCount = 2, ammoPerShot = 4, minZoneDanger = 1, theme = LootTheme.POLICIAL),
        WeaponDef("escopeta_vieja", "Escopeta Dos Caños", "Escopeta", 31, 23, hitsCount = 2, ammoPerShot = 4, minZoneDanger = 1, theme = LootTheme.CIVIL),
        WeaponDef("rifle_viejo", "Rifle de Caza", "Precisión", 35, 20, hitsCount = 1, ammoPerShot = 3, minZoneDanger = 1, theme = LootTheme.SUPERVIVENCIA),
        WeaponDef("pistola_sil", "Pistola Silenciada", "Sigilo", 22, 4, hitsCount = 1, ammoPerShot = 3, minZoneDanger = 1, theme = LootTheme.POLICIAL),
        // Nivel 2..3 (7)
        WeaponDef("bate_clavos", "Bate con Clavos", "Cuerpo a Cuerpo", 36, 5, hitsCount = 1, ammoPerShot = 0, isMelee = true, minZoneDanger = 2, theme = LootTheme.INDUSTRIAL),
        WeaponDef("machete_industrial", "Machete Táctico", "Cuerpo a Cuerpo", 39, 4, hitsCount = 1, ammoPerShot = 0, isMelee = true, minZoneDanger = 2, theme = LootTheme.MILITAR),
        WeaponDef("ballesta_sil", "Ballesta de Caza", "Sigilo", 41, 3, hitsCount = 1, ammoPerShot = 1, minZoneDanger = 2, theme = LootTheme.SUPERVIVENCIA),
        WeaponDef("carabina_22", "Carabina .22 Silenciada", "Sigilo", 38, 7, hitsCount = 2, ammoPerShot = 3, minZoneDanger = 2, theme = LootTheme.POLICIAL),
        WeaponDef("pistola_bengalas", "Pistola de Bengalas", "Incendiaria", 43, 19, hitsCount = 2, ammoPerShot = 2, minZoneDanger = 3, theme = LootTheme.MEDICO),
        WeaponDef("subfusil_mp84", "Subfusil MP-84", "Automática", 26, 18, hitsCount = 3, ammoPerShot = 5, minZoneDanger = 3, theme = LootTheme.POLICIAL),
        WeaponDef("escopeta_tactica", "Escopeta Táctica 86", "Escopeta", 47, 24, hitsCount = 2, ammoPerShot = 4, minZoneDanger = 3, theme = LootTheme.MILITAR),
        // Nivel 4..5 (6)
        WeaponDef("subfusil_uzi84", "Subfusil Micro-84", "Automática", 32, 20, hitsCount = 3, ammoPerShot = 5, minZoneDanger = 4, theme = LootTheme.MILITAR),
        WeaponDef("rifle_asalto", "Carabina Militar R-8", "Asalto", 46, 18, hitsCount = 2, ammoPerShot = 4, minZoneDanger = 4, theme = LootTheme.MILITAR),
        WeaponDef("escopeta_combate", "Escopeta Automática S-12", "Escopeta", 54, 26, hitsCount = 3, ammoPerShot = 5, minZoneDanger = 4, theme = LootTheme.MILITAR),
        WeaponDef("rifle_m86", "Rifle Antimaterial M-86", "Precisión", 68, 25, hitsCount = 1, ammoPerShot = 4, minZoneDanger = 5, theme = LootTheme.MILITAR),
        WeaponDef("lanzallamas_impro", "Soplete Presurizado", "Pesada", 58, 22, hitsCount = 3, ammoPerShot = 5, minZoneDanger = 5, theme = LootTheme.INDUSTRIAL),
        WeaponDef("lanzagranadas", "Mortero de Chatarra", "Pesada", 66, 30, hitsCount = 3, ammoPerShot = 6, minZoneDanger = 5, theme = LootTheme.MILITAR)
    )

    val armors: List<ArmorDef> = listOf(
        // CABEZA (6)
        ArmorDef("gorra_gastada", "Gorra Gastada", EquipSlot.CABEZA, "Solo te cubre del sol.", baseVid = 4, baseDef = 1, minZoneDanger = 1, theme = LootTheme.CIVIL),
        ArmorDef("casco_obra", "Casco de Obra", EquipSlot.CABEZA, "Protección básica contra golpes.", baseVid = 12, baseDef = 4, minZoneDanger = 1, theme = LootTheme.INDUSTRIAL),
        ArmorDef("casco_antigas", "Casco Antigas", EquipSlot.CABEZA, "Filtro básico contra radiación y polvo tóxico.", baseVid = 20, baseDef = 6, baseAntiStress = 6, minZoneDanger = 2, theme = LootTheme.MEDICO),
        ArmorDef("mascara_nbq", "Máscara NBQ 1986", EquipSlot.CABEZA, "Filtro sellado contra radiación y esporas.", baseVid = 26, baseDef = 8, baseAntiStress = 10, minZoneDanger = 3, theme = LootTheme.MEDICO),
        ArmorDef("visor_nocturno", "Casco con Visor Nocturno", EquipSlot.CABEZA, "Óptica verde militar para apuntar en apagones.", baseVid = 28, baseDef = 9, basePre = 7, minZoneDanger = 4, theme = LootTheme.MILITAR),
        ArmorDef("casco_tactico", "Casco Táctico 86", EquipSlot.CABEZA, "Blindaje policial y militar reforzado.", baseVid = 36, baseDef = 12, basePre = 6, minZoneDanger = 3, theme = LootTheme.MILITAR),
        // TORSO (8)
        ArmorDef("camisa_rota", "Camisa Rota", EquipSlot.TORSO, "Casi no protege nada.", baseVid = 4, baseDef = 1, minZoneDanger = 1, theme = LootTheme.CIVIL),
        ArmorDef("chaqueta_80s", "Chaqueta Cuero 80s", EquipSlot.TORSO, "Estilo retro y aguante contra arañazos.", baseVid = 16, baseDef = 5, baseAntiStress = 4, minZoneDanger = 1, theme = LootTheme.CIVIL),
        ArmorDef("bata_quimica", "Bata Sellada de Laboratorio", EquipSlot.TORSO, "Capa tratada contra fluidos y radiación.", baseVid = 22, baseDef = 6, baseAntiStress = 7, minZoneDanger = 2, theme = LootTheme.MEDICO),
        ArmorDef("chaleco_ref", "Chaleco Reflectante", EquipSlot.TORSO, "Bolsillos amplios y buen movimiento.", baseVid = 24, baseDef = 7, baseNoiseReduce = 3, minZoneDanger = 2, theme = LootTheme.INDUSTRIAL),
        ArmorDef("abrigo_bombero", "Chaquetón de Bombero", EquipSlot.TORSO, "Lona gruesa que amortigua mordidas.", baseVid = 38, baseDef = 11, minZoneDanger = 3, theme = LootTheme.INDUSTRIAL),
        ArmorDef("chaleco_kevlar", "Chaleco Kevlar", EquipSlot.TORSO, "Frena balas de asaltantes y garras.", baseVid = 46, baseDef = 14, minZoneDanger = 3, theme = LootTheme.POLICIAL),
        ArmorDef("arnes_antidisturbios", "Peto Antidisturbios", EquipSlot.TORSO, "Placas rígidas para primera línea.", baseVid = 58, baseDef = 17, baseAtq = 4, minZoneDanger = 4, theme = LootTheme.POLICIAL),
        ArmorDef("coraza_mil", "Coraza Directorio", EquipSlot.TORSO, "Blindaje militar pesado.", baseVid = 76, baseDef = 22, baseAtq = 7, minZoneDanger = 4, theme = LootTheme.MILITAR),
        // PANTALON (6)
        ArmorDef("jeans_gastados", "Jeans Gastados", EquipSlot.PANTALON, "Cómodos pero frágiles.", baseVid = 4, baseDef = 1, minZoneDanger = 1, theme = LootTheme.CIVIL),
        ArmorDef("pantalon_cargo", "Pantalón Cargo", EquipSlot.PANTALON, "Bolsillos amplios y tela gruesa.", baseVid = 15, baseDef = 4, baseNoiseReduce = 2, minZoneDanger = 1, theme = LootTheme.CIVIL),
        ArmorDef("rodilleras_acero", "Pantalón con Rodilleras", EquipSlot.PANTALON, "Evita fracturas al caer corriendo.", baseVid = 21, baseDef = 7, baseVel = 2, minZoneDanger = 2, theme = LootTheme.INDUSTRIAL),
        ArmorDef("pantalon_acol", "Pantalón Acolchado", EquipSlot.PANTALON, "Amortigua caídas y mordidas bajas.", baseVid = 28, baseDef = 9, minZoneDanger = 2, theme = LootTheme.INDUSTRIAL),
        ArmorDef("pantalon_antifuego", "Pantalón Ignífugo", EquipSlot.PANTALON, "Aísla del ácido y brasas nocturnas.", baseVid = 35, baseDef = 12, baseAntiStress = 4, minZoneDanger = 3, theme = LootTheme.MEDICO),
        ArmorDef("pantalon_blind", "Pantalón Blindado", EquipSlot.PANTALON, "Placas ligeras para zonas letales.", baseVid = 46, baseDef = 15, minZoneDanger = 3, theme = LootTheme.MILITAR),
        // CALZADO (6)
        ArmorDef("tenis_viejos", "Tenis Viejos", EquipSlot.CALZADO, "Huelen raro pero sirven.", baseDef = 1, baseVel = 1, minZoneDanger = 1, theme = LootTheme.CIVIL),
        ArmorDef("botas_asfalto", "Botas de Asfalto", EquipSlot.CALZADO, "Suela gruesa contra vidrios rotos.", baseVid = 9, baseDef = 3, baseVel = 2, minZoneDanger = 1, theme = LootTheme.CIVIL),
        ArmorDef("zapatos_tacticos", "Zapatos Tácticos", EquipSlot.CALZADO, "Sigilo y pisada firme.", baseVid = 12, baseDef = 4, baseVel = 3, baseNoiseReduce = 5, minZoneDanger = 2, theme = LootTheme.POLICIAL),
        ArmorDef("botas_obra", "Botas de Obra", EquipSlot.CALZADO, "Puntera de acero resistente.", baseVid = 20, baseDef = 7, baseAtq = 3, minZoneDanger = 2, theme = LootTheme.INDUSTRIAL),
        ArmorDef("botas_quimicas", "Botas Químicas Altas", EquipSlot.CALZADO, "No se disuelven en charcos contaminados.", baseVid = 24, baseDef = 9, baseAntiStress = 5, minZoneDanger = 3, theme = LootTheme.MEDICO),
        ArmorDef("botas_mil", "Botas Militares", EquipSlot.CALZADO, "Agarre total en barro y asalto.", baseVid = 32, baseDef = 11, baseVel = 5, baseNoiseReduce = 4, minZoneDanger = 3, theme = LootTheme.MILITAR),
        // GUANTES (6)
        ArmorDef("guantes_tela", "Guantes de Tela", EquipSlot.GUANTES, "Mínimo abrigo.", baseAtq = 1, minZoneDanger = 1, theme = LootTheme.CIVIL),
        ArmorDef("guantes_nitrilo", "Guantes Quirúrgicos Dobles", EquipSlot.GUANTES, "Manipulación limpia de heridas.", baseAtq = 2, baseDef = 2, basePre = 2, minZoneDanger = 1, theme = LootTheme.MEDICO),
        ArmorDef("guantes_cuero", "Guantes de Cuero", EquipSlot.GUANTES, "Mejor agarre en cuerpo a cuerpo.", baseAtq = 5, baseDef = 3, basePre = 2, minZoneDanger = 1, theme = LootTheme.CIVIL),
        ArmorDef("coderas_tacticas", "Guanteletes de Soldador", EquipSlot.GUANTES, "Frena dentelladas en los antebrazos.", baseAtq = 6, baseDef = 6, minZoneDanger = 2, theme = LootTheme.INDUSTRIAL),
        ArmorDef("guantes_kevlar", "Guantes Kevlar", EquipSlot.GUANTES, "Malla anticorte de alta resistencia.", baseAtq = 7, baseDef = 7, basePre = 4, minZoneDanger = 3, theme = LootTheme.POLICIAL),
        ArmorDef("guantes_tacticos", "Guantes Tácticos 86", EquipSlot.GUANTES, "Precisión superior y disparo firme.", baseAtq = 9, baseDef = 6, basePre = 7, minZoneDanger = 3, theme = LootTheme.MILITAR)
    )

    val expeditionZones: List<ExpeditionZoneState> = listOf(
        ExpeditionZoneState(
            "residencial", "Barrio Residencial", "Equilibrada · Ropa civil",
            "Casas abandonadas con víveres dispersos, abrigos útiles y mascotas perdidas.",
            danger = 1, kidnapChancePct = 6, weaponDropPct = 42, armorDropPct = 58,
            foodWaterWeight = 3, medWeight = 1, stressItemWeight = 2, energyScrapWeight = 2, ammoWeight = 2,
            lootTheme = LootTheme.CIVIL
        ),
        ExpeditionZoneState(
            "tienda_ropa", "Tienda de Ropa Galería 86", "ALTA Ropa Civil (5 espacios)",
            "Percheros volcados con chaquetas, gorras, pantalones cargo, botas y guantes de cuero.",
            danger = 1, kidnapChancePct = 7, weaponDropPct = 28, armorDropPct = 82,
            foodWaterWeight = 1, medWeight = 1, stressItemWeight = 1, energyScrapWeight = 2, ammoWeight = 1,
            lootTheme = LootTheme.CIVIL
        ),
        ExpeditionZoneState(
            "supermercado", "Supermercado Sol-84", "MUCHA Comida y Agua",
            "Pasillos oscuros disputados por carroñeros hambrientos; raciones escondidas en cámaras frías.",
            danger = 1, kidnapChancePct = 8, weaponDropPct = 28, armorDropPct = 42,
            foodWaterWeight = 8, medWeight = 1, stressItemWeight = 2, energyScrapWeight = 1, ammoWeight = 1,
            lootTheme = LootTheme.CIVIL
        ),
        ExpeditionZoneState(
            "clinica_dental", "Clínica Dental Sonrisa", "Pastillas de Yodo y Botiquines",
            "Consultorios pequeños con gasas estériles, frascos de yodo y algún errante encerrado.",
            danger = 1, kidnapChancePct = 7, weaponDropPct = 26, armorDropPct = 48,
            foodWaterWeight = 1, medWeight = 4, stressItemWeight = 5, energyScrapWeight = 1, ammoWeight = 1,
            lootTheme = LootTheme.MEDICO
        ),
        ExpeditionZoneState(
            "tienda_mascotas", "Tienda de Mascotas Patitas-86", "Alimento de Mascota y Víveres",
            "Jaulas abiertas, sacos de croquetas sellados, correas tácticas y mascotas asustadas entre estantes.",
            danger = 1, kidnapChancePct = 7, weaponDropPct = 26, armorDropPct = 46,
            foodWaterWeight = 3, medWeight = 2, stressItemWeight = 1, energyScrapWeight = 2, ammoWeight = 1,
            lootTheme = LootTheme.CIVIL
        ),
        ExpeditionZoneState(
            "farmacia", "Farmacia El Faro", "Botiquines, Yodo y Equipo NBQ",
            "Estanterías rotas con fármacos valiosos bajo cristales y charcos infectados.",
            danger = 2, kidnapChancePct = 10, weaponDropPct = 30, armorDropPct = 52,
            foodWaterWeight = 1, medWeight = 7, stressItemWeight = 2, energyScrapWeight = 1, ammoWeight = 1,
            lootTheme = LootTheme.MEDICO
        ),
        ExpeditionZoneState(
            "potabilizadora", "Planta Potabilizadora", "Agua Limpia y Chatarra",
            "Depósitos de cloro y bombas sumergidas donde el eco atrae a caminantes húmedos.",
            danger = 2, kidnapChancePct = 10, weaponDropPct = 34, armorDropPct = 50,
            foodWaterWeight = 6, medWeight = 1, stressItemWeight = 1, energyScrapWeight = 5, ammoWeight = 1,
            lootTheme = LootTheme.INDUSTRIAL
        ),
        ExpeditionZoneState(
            "ferreteria", "Bodega de Ferretería", "Chatarra y Armas Cuerpo a Cuerpo",
            "Estantes metálicos llenos de palancas, clavos, cascos de obra y láminas para reforzar puertas.",
            danger = 2, kidnapChancePct = 11, weaponDropPct = 62, armorDropPct = 56,
            foodWaterWeight = 1, medWeight = 1, stressItemWeight = 1, energyScrapWeight = 7, ammoWeight = 2,
            lootTheme = LootTheme.INDUSTRIAL
        ),
        ExpeditionZoneState(
            "musica_cine", "Tienda de Casetes y Cine", "Pastillas de Yodo y Reliquias",
            "Casetes de los 80, proyectores, walkmans y botiquines antirradiación olvidados en la cabina.",
            danger = 2, kidnapChancePct = 10, weaponDropPct = 32, armorDropPct = 52,
            foodWaterWeight = 2, medWeight = 1, stressItemWeight = 8, energyScrapWeight = 2, ammoWeight = 1,
            lootTheme = LootTheme.CIVIL
        ),
        ExpeditionZoneState(
            "metro", "Túnel del Metro 86", "Chatarra, Ropa y Armas",
            "Vagones descarrilados sin luz donde acechan corredores en absoluta penumbra.",
            danger = 3, kidnapChancePct = 14, weaponDropPct = 58, armorDropPct = 64,
            foodWaterWeight = 2, medWeight = 2, stressItemWeight = 1, energyScrapWeight = 5, ammoWeight = 3,
            lootTheme = LootTheme.SUPERVIVENCIA
        ),
        ExpeditionZoneState(
            "subestacion", "Subestación y Taller", "Chatarra Pesada y Blindaje de Obra",
            "Piezas metálicas, condensadores y herramientas vigiladas por errantes irradiados.",
            danger = 3, kidnapChancePct = 14, weaponDropPct = 52, armorDropPct = 64,
            foodWaterWeight = 1, medWeight = 1, stressItemWeight = 1, energyScrapWeight = 8, ammoWeight = 2,
            lootTheme = LootTheme.INDUSTRIAL
        ),
        ExpeditionZoneState(
            "tienda_militar", "Tienda Militar Excedentes Bravo", "ALTO Equipo Militar y Armas",
            "Vitrinas forzadas con cascos tácticos, chalecos Kevlar, pantalones blindados, botas y rifles.",
            danger = 3, kidnapChancePct = 15, weaponDropPct = 68, armorDropPct = 78,
            foodWaterWeight = 1, medWeight = 2, stressItemWeight = 1, energyScrapWeight = 3, ammoWeight = 6,
            lootTheme = LootTheme.MILITAR
        ),
        ExpeditionZoneState(
            "ambulancias", "Depósito de Ambulancias", "Cirugía de Urgencia y Equipo NBQ",
            "Vehículos volcados con maletines médicos sellados y camillas manchadas de sangre fresca.",
            danger = 3, kidnapChancePct = 16, weaponDropPct = 38, armorDropPct = 56,
            foodWaterWeight = 1, medWeight = 8, stressItemWeight = 2, energyScrapWeight = 2, ammoWeight = 2,
            lootTheme = LootTheme.MEDICO
        ),
        ExpeditionZoneState(
            "hospital", "Hospital Santa Bruma (UCI)", "Antibióticos y Máscaras NBQ",
            "El origen del brote: pasillos infestados de ácidos donde toda incursión deja cicatrices.",
            danger = 3, kidnapChancePct = 17, weaponDropPct = 42, armorDropPct = 58,
            foodWaterWeight = 1, medWeight = 9, stressItemWeight = 2, energyScrapWeight = 1, ammoWeight = 2,
            lootTheme = LootTheme.MEDICO
        ),
        ExpeditionZoneState(
            "bomberos", "Cuartel de Bomberos N.º 4", "Equipos Ignífugos, Hachas y Chatarra",
            "Parque de camiones abandonado; las sirenas atascadas atraen rondas constantes.",
            danger = 4, kidnapChancePct = 18, weaponDropPct = 64, armorDropPct = 72,
            foodWaterWeight = 1, medWeight = 3, stressItemWeight = 1, energyScrapWeight = 6, ammoWeight = 3,
            lootTheme = LootTheme.INDUSTRIAL
        ),
        ExpeditionZoneState(
            "torre_radio", "Torre de Radio FM-86", "Chatarra, Pistas y Equipo Táctico",
            "Azotea batida por estática y bandidos irradiados que controlan los repetidores de onda.",
            danger = 4, kidnapChancePct = 18, weaponDropPct = 60, armorDropPct = 68,
            foodWaterWeight = 1, medWeight = 1, stressItemWeight = 3, energyScrapWeight = 6, ammoWeight = 4,
            lootTheme = LootTheme.POLICIAL
        ),
        ExpeditionZoneState(
            "armeria", "Armería El Calibre", "ALTA Munición Pesada y Rifles",
            "Cajas fuertes medio forzadas entre trampas caseras de saqueadores.",
            danger = 4, kidnapChancePct = 20, weaponDropPct = 78, armorDropPct = 64,
            foodWaterWeight = 0, medWeight = 1, stressItemWeight = 1, energyScrapWeight = 3, ammoWeight = 9,
            lootTheme = LootTheme.POLICIAL
        ),
        ExpeditionZoneState(
            "comisaria", "Comisaría Distrito 7", "Armas, Munición y Chalecos Policiales",
            "Asaltantes armados custodian la bóveda de armas y las taquillas tácticas.",
            danger = 4, kidnapChancePct = 21, weaponDropPct = 76, armorDropPct = 74,
            foodWaterWeight = 1, medWeight = 2, stressItemWeight = 1, energyScrapWeight = 2, ammoWeight = 7,
            lootTheme = LootTheme.POLICIAL
        ),
        ExpeditionZoneState(
            "base_militar", "Base Militar Cero", "Armas Épicas y Blindaje Militar",
            "Matadero letal con patrullas y minas; contiene la mayor reserva de corazas y rifles militares.",
            danger = 5, kidnapChancePct = 28, weaponDropPct = 86, armorDropPct = 84,
            foodWaterWeight = 2, medWeight = 3, stressItemWeight = 1, energyScrapWeight = 4, ammoWeight = 8,
            lootTheme = LootTheme.MILITAR
        )
    )

    fun initialRooms(): List<ShelterRoomState> = listOf(
        ShelterRoomState("barricadas", "Barricadas Fijas", "+80 HP máx de defensa del búnker por nivel.", 1, 5),
        ShelterRoomState("taller_armas", "Taller de Armas", "+8% daño del grupo y menos costo al mejorar armas.", 1, 5),
        ShelterRoomState("enfermeria", "Enfermería", "Cura HP y reduce riesgo de infección cada amanecer.", 1, 5),
        ShelterRoomState("huerto", "Huerto Interior", "Produce comida y agua extra al amanecer.", 1, 5),
        ShelterRoomState("generador", "Generador Eléctrico", "Alimentación estable y luces perimetrales contra la horda.", 1, 5),
        ShelterRoomState("sala_descanso", "Sala de Descanso", "Descontaminación leve: reduce radiación cada amanecer.", 1, 5)
    )

    fun weaponById(id: String): WeaponDef = weapons.firstOrNull { it.id == id } ?: weapons.first()
    fun armorById(id: String): ArmorDef = armors.firstOrNull { it.id == id } ?: armors.first()
    fun zoneById(id: String): ExpeditionZoneState = expeditionZones.firstOrNull { it.id == id } ?: expeditionZones.first()

    /**
     * Picks a weapon respecting the zone's thematic pool 80% of the time (or 100% when guaranteedTheme = true).
     */
    fun pickThematicWeapon(
        zoneTheme: LootTheme,
        maxDanger: Int,
        random: Random = Random.Default,
        allowCrossThemePct: Int = 20
    ): WeaponDef {
        val dangerCap = maxDanger.coerceIn(1, 5)
        val eligible = weapons.filter { it.minZoneDanger <= dangerCap }.ifEmpty { weapons }
        val themed = eligible.filter { it.theme == zoneTheme }
        val pool = if (themed.isNotEmpty() && random.nextInt(100) >= allowCrossThemePct) {
            themed
        } else {
            eligible
        }
        return pool.random(random)
    }

    /**
     * Picks an armor piece across all 5 slots respecting the zone's thematic pool 80% of the time.
     */
    fun pickThematicArmor(
        zoneTheme: LootTheme,
        maxDanger: Int,
        random: Random = Random.Default,
        allowCrossThemePct: Int = 20
    ): ArmorDef {
        val dangerCap = maxDanger.coerceIn(1, 5)
        val eligible = armors.filter { it.minZoneDanger <= dangerCap }.ifEmpty { armors }
        val themed = eligible.filter { it.theme == zoneTheme }
        val usePool = if (themed.isNotEmpty() && random.nextInt(100) >= allowCrossThemePct) {
            themed
        } else {
            eligible
        }
        // Balance slot variety so Cabeza, Torso, Pantalón, Calzado y Guantes all appear evenly
        val slots = usePool.map { it.slot }.distinct()
        val chosenSlot = slots.random(random)
        return usePool.filter { it.slot == chosenSlot }.random(random)
    }

    fun chapterTitle(night: Int): String = when {
        night <= 10 -> "CAP. I · Búnker Bajo Sitio (N.1–10)"
        night <= 20 -> "CAP. II · Cuarentena del Directorio (N.11–20)"
        night <= 30 -> "CAP. III · La Frecuencia Infectada (N.21–30)"
        night <= 40 -> "CAP. IV · Guerra de los Refugios (N.31–40)"
        night <= 50 -> "CAP. V · Paciente Cero (N.41–50)"
        else -> "MODO INFINITO · Hasta la Última Bala"
    }

    fun storySnippetForNight(night: Int): String = when (night) {
        1 -> "El portón blindado quedó sellado. Primer destello nuclear visible por las mirillas: toca aguantar la primera oleada."
        5 -> "La ceniza radiactiva ya cubre los tejados. Los infectados y saqueadores aprenden dónde hay luz."
        10 -> "¡ALERTA ROJA! El Coloso de Asfalto avanza hacia el portón principal."
        20 -> "¡ALERTA DE CUARENTENA! El Sargento Bio-Cero rodea el perímetro con mutantes irradiados."
        30 -> "¡FRECUENCIA SECUESTRADA! La Locutora Infectada atrae a una horda frenética."
        40 -> "¡TEMBLOR NUCLEAR! El Titán del Búnker golpea el hormigón armado."
        50 -> "¡NOCHE 50 · PACIENTE CERO! La última oleada antes de asegurar la sobrevivencia."
        else -> "Noche $night: la sirena del sótano parpadea y las sombras se reúnen frente a la barricada."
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

    private val nightChroniclesPool: List<NightChronicleEvent> = listOf(
        NightChronicleEvent(
            title = "Goteo en la tubería maestra",
            chronicle = "Al apagarse el tiroteo, alguien filtra agua limpia del condensador.",
            waterDelta = 2
        ),
        NightChronicleEvent(
            title = "Chatarra junto al portón",
            chronicle = "Con las primeras luces el grupo recoge placas y munición usable en la entrada.",
            scrapDelta = 6, ammoDelta = 3
        ),
        NightChronicleEvent(
            title = "Ración caliente al alba",
            chronicle = "Una lata de caldo caliente ayuda a recuperar fuerzas tras la guardia.",
            foodDelta = 1, hpDeltaAll = 6
        ),
        NightChronicleEvent(
            title = "Bisagra cedida",
            chronicle = "Un último golpe dejó suelta la viga superior; la barricada necesita reparación.",
            barricadeDelta = -12, scrapDelta = 3
        ),
        NightChronicleEvent(
            title = "Bolsa médica intacta",
            chronicle = "Tras revisar el conducto aparece un botiquín olvidado de la evacuación.",
            medDelta = 1
        ),
        NightChronicleEvent(
            title = "Viento de ceniza nuclear",
            chronicle = "El cielo amanece color ámbar y la radiación afuera obliga a cerrar compuertas.",
            scrapDelta = 4
        )
    )

    fun pickNightChronicle(night: Int, random: Random): NightChronicleEvent {
        return nightChroniclesPool[(night + random.nextInt(nightChroniclesPool.size)) % nightChroniclesPool.size]
    }

    /**
     * Crónica dinámica del amanecer basada en sobrevivientes vivos, salud y radiación real del grupo.
     */
    fun buildDynamicDawnChronicle(run: RunSnapshot): Pair<String, String> {
        val living = run.livingSurvivors()
        val deadCount = run.survivors.size - living.size
        val avgHpPct = if (living.isEmpty()) 0 else {
            living.sumOf { (it.hp * 100) / it.maxHp.coerceAtLeast(1) } / living.size
        }
        val maxRad = living.maxOfOrNull { it.radiationSv } ?: 0
        val statusLabel = when {
            avgHpPct <= 40 -> "SALUD CRÍTICA"
            avgHpPct <= 70 -> "SALUD BAJA"
            maxRad >= 50 -> "RADIACIÓN ALTA"
            else -> "ESTABLE"
        }
        val title = "AMANECER DÍA ${run.nightNumber} · ${living.size}/${run.survivors.size} VIVOS · $statusLabel"
        val injured = living.minByOrNull { it.hp.toFloat() / it.maxHp.coerceAtLeast(1) }
        val lead = living.firstOrNull()?.name ?: "El grupo"
        val body = buildString {
            append("El portón chirrió toda la madrugada bajo golpes secos. ")
            if (injured != null && avgHpPct <= 65) {
                append("${injured.name} apenas sostiene el vendaje mientras $lead reparte la ración. ")
            } else {
                append("$lead revisa el cerrojo y reparte el turno de agua tibia. ")
            }
            if (maxRad >= 40) {
                append("La radiación subió afuera (${maxRad}Sv máx), ")
            } else {
                append("Las placas del sótano aguantaron otra noche, ")
            }
            if (deadCount > 0) {
                append("quedan ${living.size} en pie y nadie pregunta por quien no regresó.")
            } else {
                append("y los ${living.size} siguen en pie listos para el nuevo día.")
            }
        }
        return title to body
    }

    fun buildSurvivorFromProfile(profile: PlayerProfileState, isHost: Boolean): SurvivorState {
        val computed = ProfileProgression.computeStats(profile)
        val wOwned = profile.ownedWeapons.firstOrNull { it.weaponId == profile.equippedWeaponId }
            ?: profile.ownedWeapons.first()
        val wDef = weaponById(wOwned.weaponId)
        val secOwned = profile.ownedWeapons.firstOrNull { it.weaponId == profile.equippedSecondaryWeaponId }
            ?: profile.ownedWeapons.firstOrNull { it.weaponId != wOwned.weaponId && weaponById(it.weaponId).isMelee }
        val secDef = secOwned?.let { weaponById(it.weaponId) }
        val pet = profile.ownedPet
        return SurvivorState(
            id = profile.playerId,
            name = profile.alias.ifBlank { "Superviviente" },
            gender = profile.gender,
            roleId = profile.roleId,
            isHuman = true,
            isHost = isHost,
            level = profile.level,
            maxHp = computed.maxHp,
            hp = computed.maxHp,
            hunger = 85,
            thirst = 85,
            radiationSv = 0,
            attack = computed.attack,
            defense = computed.defense,
            critChance = computed.critChance,
            radiationResistance = computed.defense,
            noiseReduce = 0,
            weaponName = wDef.name,
            weaponRarity = wOwned.rarity,
            weaponStars = wOwned.qualityStars,
            weaponUpgrade = wOwned.upgradeLevel,
            isMelee = wDef.isMelee,
            secondaryWeaponName = secDef?.name ?: "Cuchillo Oxidado",
            secondaryWeaponRarity = secOwned?.rarity ?: ItemRarity.COMUN,
            secondaryWeaponDamage = secDef?.let { (it.baseDamage + (secOwned?.upgradeLevel ?: 0) * 5) } ?: 18,
            petName = pet?.customName,
            petSpecies = pet?.species,
            petBonusAtq = pet?.bonusAtq ?: 0,
            petBonusDef = pet?.bonusDef ?: 0,
            petBonusAntiStress = pet?.bonusAntiStress ?: 0,
            petBonusLoot = pet?.bonusLoot ?: 0
        )
    }

    private data class NameIdentity(val name: String, val gender: SurvivorGender)

    private val aiNamePool: List<NameIdentity> = listOf(
        NameIdentity("Lucía", SurvivorGender.MUJER),
        NameIdentity("Mateo", SurvivorGender.HOMBRE),
        NameIdentity("Sofía", SurvivorGender.MUJER),
        NameIdentity("Adrián", SurvivorGender.HOMBRE),
        NameIdentity("Carmen", SurvivorGender.MUJER),
        NameIdentity("Hugo", SurvivorGender.HOMBRE),
        NameIdentity("Valentina", SurvivorGender.MUJER),
        NameIdentity("Diego", SurvivorGender.HOMBRE),
        NameIdentity("Elena", SurvivorGender.MUJER),
        NameIdentity("Daniel", SurvivorGender.HOMBRE),
        NameIdentity("Paula", SurvivorGender.MUJER),
        NameIdentity("Javier", SurvivorGender.HOMBRE),
        NameIdentity("Alba", SurvivorGender.MUJER),
        NameIdentity("Marcos", SurvivorGender.HOMBRE),
        NameIdentity("Inés", SurvivorGender.MUJER),
        NameIdentity("Sergio", SurvivorGender.HOMBRE),
        NameIdentity("Clara", SurvivorGender.MUJER),
        NameIdentity("Álvaro", SurvivorGender.HOMBRE),
        NameIdentity("Nuria", SurvivorGender.MUJER),
        NameIdentity("Tomás", SurvivorGender.HOMBRE),
        NameIdentity("Irene", SurvivorGender.MUJER),
        NameIdentity("Raúl", SurvivorGender.HOMBRE),
        NameIdentity("Miriam", SurvivorGender.MUJER),
        NameIdentity("Rocco", SurvivorGender.HOMBRE)
    )

    fun buildAiSurvivors(
        excludeIds: Set<String>,
        neededCount: Int,
        excludedRoles: Set<RoleId> = emptySet(),
        targetLevel: Int = 1,
        targetAttack: Int = 0,
        targetDefense: Int = 0,
        targetMaxHp: Int = 0,
        random: Random = Random.Default
    ): List<SurvivorState> {
        if (neededCount <= 0) return emptyList()
        val scaledLvl = targetLevel.coerceAtLeast(1)
        val dangerCap = when {
            scaledLvl >= 12 -> 5
            scaledLvl >= 8 -> 4
            scaledLvl >= 5 -> 3
            scaledLvl >= 3 -> 2
            else -> 1
        }
        val shuffledNames = aiNamePool
            .filterNot { candidate ->
                val clean = candidate.name.lowercase().replace("í", "i").replace("á", "a").replace("é", "e").replace("ó", "o").replace("ú", "u")
                "ai_$clean" in excludeIds
            }
            .shuffled(random)
            .take(neededCount)

        val preferredRoles = RoleId.entries.filterNot { it in excludedRoles }.shuffled(random)
        val fallbackRoles = RoleId.entries.shuffled(random)
        val roleQueue = (preferredRoles + fallbackRoles).distinct()

        return shuffledNames.mapIndexed { idx, identity ->
            val role = roleQueue[idx % roleQueue.size]
            val eligiblePrimary = weapons.filter { !it.isMelee && it.minZoneDanger <= dangerCap }.ifEmpty { listOf(weaponById(role.starterWeaponId)) }
            val eligibleMelee = weapons.filter { it.isMelee && it.minZoneDanger <= dangerCap }.ifEmpty { listOf(weaponById("bate_madera")) }
            val w = eligiblePrimary.random(random)
            val sec = eligibleMelee.random(random)
            val rarity = when {
                scaledLvl >= 10 -> ItemRarity.EPICA
                scaledLvl >= 6 -> ItemRarity.RARA
                scaledLvl >= 3 -> ItemRarity.POCO_COMUN
                else -> ItemRarity.COMUN
            }
            val upgradeLvl = (scaledLvl / 2).coerceIn(0, 6)
            val genderHp = if (identity.gender == SurvivorGender.HOMBRE) 18 else 0
            val genderAtq = if (identity.gender == SurvivorGender.HOMBRE) 8 else 0
            val genderRes = if (identity.gender == SurvivorGender.MUJER) 6 else 0
            val baseMaxHp = 115 + (role.baseVid + scaledLvl - 1) * 16 + genderHp +
                (if (role == RoleId.BOMBERO) 30 else 0) +
                (if (role == RoleId.VIGILANTE) 18 else 0)
            val finalMaxHp = if (targetMaxHp > 0) ((baseMaxHp + targetMaxHp) / 2).coerceAtLeast(baseMaxHp - 20) else baseMaxHp
            val baseAtk = w.baseDamage + (role.baseAtq + scaledLvl - 1) * 4 + genderAtq + upgradeLvl * 4
            val finalAtk = if (targetAttack > 0) ((baseAtk + targetAttack) / 2).coerceAtLeast(w.baseDamage + 10) else baseAtk
            val baseDef = 5 + (role.baseDef + scaledLvl - 1) * 3 + genderRes +
                (if (role == RoleId.VIGILANTE) 5 else 0) + (if (role == RoleId.QUIMICO) 6 else 0)
            val finalDef = if (targetDefense > 0) ((baseDef + targetDefense) / 2).coerceAtLeast(baseDef - 4) else baseDef
            val slug = identity.name.lowercase()
                .replace("í", "i").replace("á", "a").replace("é", "e").replace("ó", "o").replace("ú", "u")
            SurvivorState(
                id = "ai_${slug}_${idx + 1}",
                name = identity.name,
                gender = identity.gender,
                roleId = role,
                isHuman = false,
                level = scaledLvl,
                maxHp = finalMaxHp,
                hp = finalMaxHp,
                hunger = 84,
                thirst = 84,
                radiationSv = 0,
                attack = finalAtk,
                defense = finalDef,
                critChance = (10 + (role.basePre + scaledLvl / 2) * 3 + if (role == RoleId.FRANCOTIRADOR) 10 else 0).coerceAtMost(65),
                radiationResistance = finalDef,
                noiseReduce = 0,
                weaponName = w.name,
                weaponRarity = rarity,
                weaponStars = 1 + (scaledLvl / 4).coerceAtMost(2),
                weaponUpgrade = upgradeLvl,
                isMelee = w.isMelee,
                secondaryWeaponName = sec.name,
                secondaryWeaponRarity = rarity,
                secondaryWeaponDamage = sec.baseDamage + upgradeLvl * 4
            )
        }
    }
}
