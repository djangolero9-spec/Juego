package com.example.data

internal enum class EventTheme {
    POSITIVA,
    NEGATIVA,
    DECISION
}

internal data class ChoiceTemplate(
    val label: String,
    val result: String,
    val food: Int = 0,
    val water: Int = 0,
    val scrap: Int = 0,
    val ammo: Int = 0,
    val med: Int = 0,
    val antibiotic: Int = 0,
    val iodine: Int = 0,
    val petFood: Int = 0,
    val barricade: Int = 0,
    val hp: Int = 0,
    val radSv: Int = 0,
    val xp: Int = 0,
    val affinity: Int = 0,
    val woundOnPick: MedicalStatus? = null,
    val riskFailPct: Int = 0,
    val failResult: String = "",
    val failHp: Int = 0,
    val failRadSv: Int = 0,
    val requestItem: String = "",
    val favoredStat: StatKey? = null,
    val favoredRole: RoleId? = null
)

internal data class EventCore(
    val key: String,
    val theme: EventTheme,
    val title: String,
    val speaker: String,
    val body: String,
    val choices: List<ChoiceTemplate>,
    val scope: EventScope = EventScope.SOLO
)

/**
 * Mazo de cartas diarias estilo Monopoly (36 cartas cortas, directas y sin ruido narrativo):
 * - 12 Positivas (recursos, botiquines, yodo, alimento mascota, XP)
 * - 12 Negativas (daño, radiación Sv, heridas, pérdida de suministros)
 * - 12 Decisiones rápidas (riesgo/recompensa claro)
 */
internal object LocalEventCores {
    val ALL: List<EventCore> = listOf(
        // === POSITIVAS (12) ===
        EventCore(
            "pos_botin_olvidado", EventTheme.POSITIVA, "Botín Olvidado", "Conducto",
            "Encontraste una caja sellada del anterior dueño escondida en el conducto de ventilación.",
            listOf(
                ChoiceTemplate("Abrir la caja", "Rescatas chatarra y un botiquín intacto.", scrap = 18, med = 1, xp = 12)
            )
        ),
        EventCore(
            "pos_yodo_oculto", EventTheme.POSITIVA, "Lluvia de Suerte", "Panel Falso",
            "Tras un panel falso aparece un frasco intacto de pastillas de yodo antirradiación.",
            listOf(
                ChoiceTemplate("Guardar las pastillas", "Refuerza la reserva médica contra la ceniza nuclear.", iodine = 2, xp = 15)
            )
        ),
        EventCore(
            "pos_despensa", EventTheme.POSITIVA, "Reserva Intacta", "Almacén",
            "Al mover una estantería vencida aparecen latas de conserva y botellas de agua selladas.",
            listOf(
                ChoiceTemplate("Anotar en inventario", "Sumas raciones limpias para todo el refugio.", food = 3, water = 3, xp = 10)
            )
        ),
        EventCore(
            "pos_cargadores", EventTheme.POSITIVA, "Cargadores de 1986", "Armería",
            "En un cajón metálico descubres dos cargadores secos y listos para usar.",
            listOf(
                ChoiceTemplate("Recoger munición", "Más potencia de fuego para las próximas rondas.", ammo = 10, xp = 10)
            )
        ),
        EventCore(
            "pos_croquetas", EventTheme.POSITIVA, "Saco de Croquetas", "Sótano",
            "Encuentras dos bolsas selladas de alimento para mascota bajo una lona seca.",
            listOf(
                ChoiceTemplate("Guardar alimento", "Útil para entrenar a tu mascota sin gastar chatarra.", petFood = 2, scrap = 6, xp = 10)
            )
        ),
        EventCore(
            "pos_antibiotico", EventTheme.POSITIVA, "Caja Médica Sellada", "Enfermería",
            "Detrás de un armario caído aparece un frasco intacto de antibióticos y gasas estériles.",
            listOf(
                ChoiceTemplate("Asegurar medicina", "Listo para frenar infecciones o mordidas.", antibiotic = 1, med = 1, xp = 14)
            )
        ),
        EventCore(
            "pos_tuberia_limpia", EventTheme.POSITIVA, "Condensador Útil", "Subsuelo",
            "Una válvula superior gotea agua limpia filtrada directamente en un bidón.",
            listOf(
                ChoiceTemplate("Llenar botellas", "Agua fresca sin radiación para el equipo.", water = 4, radSv = -6, xp = 10)
            )
        ),
        EventCore(
            "pos_placas", EventTheme.POSITIVA, "Placas de Acero", "Taller",
            "Hallaste planchas de metal listas para soldar en la puerta principal.",
            listOf(
                ChoiceTemplate("Reforzar portón", "Sube la defensa de la barricada sin gasto.", barricade = 24, scrap = 8, xp = 12)
            )
        ),
        EventCore(
            "pos_baliza_amiga", EventTheme.POSITIVA, "Suministros por Ducto", "Radio FM-86",
            "Un mensaje de otro refugio te indica un paquete olvidado cerca de la escotilla.",
            listOf(
                ChoiceTemplate("Recoger el paquete", "Llegan víveres y chatarra de emergencia.", scrap = 14, food = 2, ammo = 4, xp = 14)
            )
        ),
        EventCore(
            "pos_descanso", EventTheme.POSITIVA, "Guardia Tranquila", "Refugio",
            "Una noche sin sirenas permitió dormir mejor y curar rasguños menores.",
            listOf(
                ChoiceTemplate("Aprovechar descanso", "Recuperas salud y bajas algo de radiación.", hp = 16, radSv = -10, xp = 12, affinity = 5)
            ),
            scope = EventScope.GRUPO
        ),
        EventCore(
            "pos_trueque_aliado", EventTheme.POSITIVA, "Buen Reparto", "Comedor",
            "{MATE} comparte unas raciones extra y ordena las herramientas con todo el equipo.",
            listOf(
                ChoiceTemplate("Agradecer el gesto", "Sube la afinidad del grupo y ahorran chatarra.", scrap = 12, hp = 8, affinity = 8, xp = 10)
            ),
            scope = EventScope.DOS_PERSONAS
        ),
        EventCore(
            "pos_taller_expres", EventTheme.POSITIVA, "Pólvora Seca", "Mesa de Trabajo",
            "Reaprovechas casquillos viejos y resortes para armar balas y repuestos.",
            listOf(
                ChoiceTemplate("Empaquetar balas", "Ganas munición y chatarra limpia.", ammo = 7, scrap = 10, xp = 12)
            )
        ),

        // === NEGATIVAS (12) ===
        EventCore(
            "neg_llave_oxidada", EventTheme.NEGATIVA, "Accidente de Mantenimiento", "Tubería",
            "Al apretar una tubería oxidada se resbaló la llave y te abriste el antebrazo.",
            listOf(
                ChoiceTemplate("Aceptar el corte", "Pierdes sangre; necesitarás un Botiquín si empeora.", hp = -14, woundOnPick = MedicalStatus.SANGRADO)
            )
        ),
        EventCore(
            "neg_rafaga_toxica", EventTheme.NEGATIVA, "Ronda Tóxica", "Rejilla",
            "Haciendo guardia junto a la rejilla te alcanzó una ráfaga de ceniza nuclear.",
            listOf(
                ChoiceTemplate("Cerrar la compuerta", "La radiación sube y arde la garganta.", hp = -6, radSv = 18)
            )
        ),
        EventCore(
            "neg_comida_moho", EventTheme.NEGATIVA, "Latas Echadas a Perder", "Despensa",
            "La humedad perforó dos latas de conserva y hubo que desecharlas.",
            listOf(
                ChoiceTemplate("Descartar raciones", "Se pierden víveres para evitar intoxicación.", food = -2, water = -1)
            )
        ),
        EventCore(
            "neg_golpe_escalera", EventTheme.NEGATIVA, "Caída en el Sótano", "Escalera",
            "Un peldaño suelto cedió mientras bajabas cajas y te torciste la pierna.",
            listOf(
                ChoiceTemplate("Inmovilizar el golpe", "Sufres daño físico y riesgo de fractura.", hp = -12, woundOnPick = MedicalStatus.FRACTURA)
            )
        ),
        EventCore(
            "neg_fuga_agua", EventTheme.NEGATIVA, "Fuga en el Bidón", "Depósito",
            "Una grieta en el bidón principal vació parte del agua potable durante la noche.",
            listOf(
                ChoiceTemplate("Sellar la fuga", "Se perdió agua valiosa del refugio.", water = -3, scrap = -4)
            )
        ),
        EventCore(
            "neg_balas_humedas", EventTheme.NEGATIVA, "Munición Dañada", "Armería",
            "El salitre echó a perder varios cartuchos guardados junto a la pared.",
            listOf(
                ChoiceTemplate("Descartar balas malas", "Mejor perderlas ahora que encasquillar el arma.", ammo = -6)
            )
        ),
        EventCore(
            "neg_porton_flojo", EventTheme.NEGATIVA, "Grieta en el Portón", "Entrada",
            "Un empujón exterior dejó doblado el travesaño principal de la barricada.",
            listOf(
                ChoiceTemplate("Anotar daños", "La defensa del búnker baja hasta que se repare.", barricade = -22, hp = -4)
            )
        ),
        EventCore(
            "neg_disputa", EventTheme.NEGATIVA, "Discusión por Raciones", "Comedor",
            "El cansancio encendió una discusión breve con {MATE} por el reparto diario.",
            listOf(
                ChoiceTemplate("Cortar la pelea", "La relación con {MATE} se enfría un poco.", affinity = -8, hp = -3)
            ),
            scope = EventScope.DOS_PERSONAS
        ),
        EventCore(
            "neg_polvo_nuclear", EventTheme.NEGATIVA, "Filtro Saturado", "Ventilación",
            "El filtro de aire falló diez minutos y entró polvo gris contaminado.",
            listOf(
                ChoiceTemplate("Limpiar la rejilla", "Todos absorben algo de radiación.", radSv = 14, hp = -5)
            ),
            scope = EventScope.GRUPO
        ),
        EventCore(
            "neg_mordida_rata", EventTheme.NEGATIVA, "Mordida en el Almacén", "Rincón Oscuro",
            "Una alimaña mutada saltó desde las cajas al revisar la esquina sin luz.",
            listOf(
                ChoiceTemplate("Espantarla de golpe", "Te deja una herida contaminada.", hp = -10, radSv = 8, woundOnPick = MedicalStatus.INFECCION)
            )
        ),
        EventCore(
            "neg_cortocircuito", EventTheme.NEGATIVA, "Chispazo Eléctrico", "Panel",
            "Un cable pelado quemó fusibles y te lanzó chispas al brazo.",
            listOf(
                ChoiceTemplate("Bajar el interruptor", "Se pierde chatarra reparando el daño.", scrap = -10, hp = -8)
            )
        ),
        EventCore(
            "neg_robo_menor", EventTheme.NEGATIVA, "Falta una Lata", "Despensa",
            "El conteo matinal no cuadra: desapareció una lata de comida y algo de chatarra.",
            listOf(
                ChoiceTemplate("Aceptar la pérdida", "La desconfianza baja la afinidad.", food = -1, scrap = -6, affinity = -5)
            ),
            scope = EventScope.GRUPO
        ),

        // === DECISIONES RÁPIDAS (12) ===
        EventCore(
            "dec_latas_pasillo", EventTheme.DECISION, "Latas en el Pasillo", "Corredor Sur",
            "Una pila de latas vacías cayó en la entrada interior y retumbó como un disparo.",
            listOf(
                ChoiceTemplate("Apagar luces y esperar", "Nadie se acerca. Pasas el susto sin heridas.", xp = 8),
                ChoiceTemplate(
                    "Revisar el pasillo armado", "Recoges chatarra suelta entre las cajas.",
                    scrap = 12, xp = 12, riskFailPct = 40,
                    failResult = "Pisaste un clavo oculto y retrocediste sangrando.",
                    failHp = -12, favoredStat = StatKey.VEL
                )
            )
        ),
        EventCore(
            "dec_puerta_cerrada", EventTheme.DECISION, "Caja Fuerte Oxidada", "Sótano",
            "Hallaste una caja fuerte vieja bajo el suelo con la cerradura trabada.",
            listOf(
                ChoiceTemplate("Dejarla cerrada", "Ahorras esfuerzo y te mantienes ileso.", xp = 6),
                ChoiceTemplate(
                    "Forzarla con palanca", "¡Estaba llena de chatarra y munición!",
                    scrap = 20, ammo = 6, xp = 16, riskFailPct = 35,
                    failResult = "Saltó la tapa metálica y te golpeó la mano.",
                    failHp = -11, favoredStat = StatKey.ATQ
                )
            )
        ),
        EventCore(
            "dec_lluvia_exterior", EventTheme.DECISION, "Lluvia en la Rejilla", "Desagüe",
            "Cae un aguacero fuerte por el canalón. Puede llenar bidones o traer ceniza.",
            listOf(
                ChoiceTemplate("No arriesgarse", "El agua del refugio sigue segura.", xp = 6),
                ChoiceTemplate(
                    "Recolectar y filtrar", "Llenas cuatro botellas de agua potable.",
                    water = 4, xp = 14, riskFailPct = 40,
                    failResult = "El agua traía ceniza radiactiva.",
                    failHp = -4, failRadSv = 15, favoredStat = StatKey.DEF
                )
            )
        ),
        EventCore(
            "dec_mochila_puerta", EventTheme.DECISION, "Mochila en el Umbral", "Portón",
            "Alguien dejó una mochila militar tirada a tres metros del portón exterior.",
            listOf(
                ChoiceTemplate("Ignorarla por hoy", "Evitas emboscadas en el exterior.", xp = 8),
                ChoiceTemplate(
                    "Salir rápido a recogerla", "Trae un botiquín, yodo y balas.",
                    med = 1, iodine = 1, ammo = 5, xp = 18, riskFailPct = 45,
                    failResult = "Era cebo de un saqueador: recibiste un rozón.",
                    failHp = -16, failRadSv = 8, favoredRole = RoleId.EXPLORADOR
                )
            )
        ),
        EventCore(
            "dec_senyal_radio", EventTheme.DECISION, "Transmisión FM-86", "Radio",
            "Una voz pide ayuda en el canal 86 diciendo que dejará comida a cambio de balas.",
            listOf(
                ChoiceTemplate("Apagar el dial", "Conservas tu munición para la noche.", xp = 6),
                ChoiceTemplate(
                    "Aceptar el trueque", "Intercambias munición por comida y yodo.",
                    ammo = -4, food = 3, iodine = 1, xp = 14, favoredRole = RoleId.RADIO
                )
            )
        ),
        EventCore(
            "dec_reparacion_rapida", EventTheme.DECISION, "Viga Inclinada", "Barricada",
            "Un travesaño de acero cede lentamente junto a la puerta principal.",
            listOf(
                ChoiceTemplate("Usar 6 chatarra y soldar", "La barricada queda firme (+30 HP).", scrap = -6, barricade = 30, xp = 14, favoredRole = RoleId.MECANICO),
                ChoiceTemplate("Trabar con madera gratis", "Aguanta menos pero no gastas chatarra (+10 HP).", barricade = 10, xp = 6)
            )
        ),
        EventCore(
            "dec_frasco_dudoso", EventTheme.DECISION, "Frascos Sin Etiqueta", "Almacén",
            "Aparecen dos frascos de medicina de 1984 con las etiquetas borradas.",
            listOf(
                ChoiceTemplate("Tirarlos por seguridad", "Cero riesgo para el equipo.", xp = 6),
                ChoiceTemplate(
                    "Revisar y probar uno", "Era un frasco de pastillas de yodo intacto.",
                    iodine = 2, antibiotic = 1, xp = 14, riskFailPct = 35,
                    failResult = "Estaba caducado y te dio mareos.",
                    failHp = -10, failRadSv = 6, favoredRole = RoleId.QUIMICO
                )
            )
        ),
        EventCore(
            "dec_racion_extra", EventTheme.DECISION, "Ración Extra para {MATE}", "Comedor",
            "{MATE} terminó el turno agotado y te mira sosteniendo un plato vacío.",
            listOf(
                ChoiceTemplate("Compartir 1 comida", "{MATE} te lo agradece y mejora la alianza.", food = -1, affinity = 12, hp = 8, xp = 12),
                ChoiceTemplate("Seguir el racionamiento", "Guardas comida pero baja la afinidad.", affinity = -5, xp = 6)
            ),
            scope = EventScope.DOS_PERSONAS
        ),
        EventCore(
            "dec_bateria_coche", EventTheme.DECISION, "Chatarra de Vehículo", "Garaje",
            "Puedes desmontar un motor oxidado para sacar metal o buscar piezas raras.",
            listOf(
                ChoiceTemplate("Desmontar seguro", "Sacas chatarra limpia sin riesgo.", scrap = 10, xp = 8),
                ChoiceTemplate(
                    "Abrir el tanque sellado", "¡Encontraste munición y 18 chatarra!",
                    scrap = 18, ammo = 6, xp = 16, riskFailPct = 40,
                    failResult = "Saltó vapor contaminado a tu cara.",
                    failHp = -8, failRadSv = 14, favoredStat = StatKey.SUE
                )
            )
        ),
        EventCore(
            "dec_mascota_vecina", EventTheme.DECISION, "Ruido en el Ducto", "Entrada",
            "Un animal asustado rasca la puerta dejando caer una bolsa rota.",
            listOf(
                ChoiceTemplate("Dejar 1 comida", "Recoges alimento de mascota y chatarra.", food = -1, petFood = 2, scrap = 6, xp = 12),
                ChoiceTemplate("Ahuyentarlo", "No gastas raciones.", xp = 6)
            )
        ),
        EventCore(
            "dec_perimetro", EventTheme.DECISION, "Guardia de Contención", "Mirilla",
            "Ves a un caminante solitario cargando una mochila junto al callejón.",
            listOf(
                ChoiceTemplate("No disparar", "Ahorras balas y te quedas cubierto.", xp = 6),
                ChoiceTemplate(
                    "Abatirlo desde la mirilla", "Recuperas víveres y chatarra (-2 Mun).",
                    ammo = -2, scrap = 12, food = 2, xp = 15, riskFailPct = 35,
                    failResult = "Fallaste el tiro y un rebote rompió la madera.",
                    failHp = -6, favoredStat = StatKey.PRE
                )
            )
        ),
        EventCore(
            "dec_enfermeria", EventTheme.DECISION, "Revisión Médica", "Enfermería",
            "Notas una irritación rara después de la última exposición nuclear.",
            listOf(
                ChoiceTemplate("Tomar 1 yodo (si hay)", "Limpia radiación y protege tu salud.", iodine = -1, radSv = -28, hp = 8, xp = 10, favoredRole = RoleId.MEDICO),
                ChoiceTemplate("Aguardar al amanecer", "No gastas pastillas hoy.", radSv = 6, xp = 4)
            )
        )
    )
}
