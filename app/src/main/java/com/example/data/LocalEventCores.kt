package com.example.data

internal enum class EventTheme {
    MEDICA,
    ESTRES,
    RECURSOS,
    RADIO,
    PERIMETRO,
    ENERGIA,
    COMPANEROS,
    CLIMA,
    RECUERDOS,
    HALLAZGO,
    CRUDO
}

internal data class ChoiceTemplate(
    val label: String,
    val result: String,
    val food: Int = 0,
    val water: Int = 0,
    val energy: Int = 0,
    val scrap: Int = 0,
    val ammo: Int = 0,
    val med: Int = 0,
    val antibiotic: Int = 0,
    val calm: Int = 0,
    val barricade: Int = 0,
    val noise: Int = 0,
    val hp: Int = 0,
    val stress: Int = 0,
    val affinity: Int = 0,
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
 * 60 distinct handcrafted 1986 bunker story cores across 10 thematic families.
 * Combined with condition openings, role insights, dominant stat twists, teammate names,
 * pet details, and weather closings, these produce 500,000+ coherent Spanish scenarios offline.
 */
internal object LocalEventCores {
    val ALL: List<EventCore> = listOf(
        // --- 1. MÉDICA / HERIDA / INFECCIÓN (6) ---
        EventCore(
            "med_vendaje", EventTheme.MEDICA, "Vendaje Empapado", "Enfermería",
            "Sobre la mesa metálica descansan gasas viejas y una lámpara amarilla que parpadea. El olor a alcohol y óxido recuerda que un rasguño mal cerrado aquí se convierte en sentencia.",
            listOf(
                ChoiceTemplate("Desinfectar con calma", "Limpias cada borde con paciencia y frenas la inflamación antes del anochecer.", med = -1, hp = 16, stress = -6, favoredRole = RoleId.MEDICO),
                ChoiceTemplate("Coser y seguir de pie", "Aprietas los dientes; el dolor sube, pero ahorras suministros para el resto del grupo.", hp = 6, stress = 8, favoredStat = StatKey.DEF),
                ChoiceTemplate("Pedir botiquín al grupo", "Avistas a tus compañeros por si alguien guarda una venda limpia.", requestItem = "BOTIQUIN", stress = 3)
            )
        ),
        EventCore(
            "med_fiebre", EventTheme.MEDICA, "Fiebre en el Catre", "Enfermería",
            "Un termómetro de mercurio vibra bajo el pulso acelerado. {MATE} se acerca en silencio con un trapo húmedo y pregunta si la fiebre viene del agotamiento o de algo peor.",
            listOf(
                ChoiceTemplate("Tomar antibiótico preventivo", "La fiebre cede tras unas horas de sudor frío y respiración pesada.", antibiotic = -1, hp = 14, stress = -8, favoredRole = RoleId.MEDICO),
                ChoiceTemplate("Aislarte a descansar", "Duermes envuelto en mantas secas mientras el refugio baja la voz.", water = -1, hp = 10, stress = -4, favoredStat = StatKey.VID),
                ChoiceTemplate("Pedir antibiótico por radio", "Lanzas una petición directa a quien pueda cubrir tu turno de guardia.", requestItem = "ANTIBIOTICO", stress = 4)
            )
        ),
        EventCore(
            "med_suero", EventTheme.MEDICA, "Frascos sin Etiqueta", "Almacén Médico",
            "Tras una caja de metal oxidada aparecen tres frascos de suero de 1983. La tinta de las etiquetas se corrió con la humedad, pero aún brillan bajo la linterna.",
            listOf(
                ChoiceTemplate("Analizar olor y textura", "Identificas los frascos útiles y rescatas material valioso sin correr riesgos.", med = 1, stress = -3, favoredRole = RoleId.MEDICO),
                ChoiceTemplate("Probar una gota en {MATE}", "Tensión máxima: funciona, aunque {MATE} no olvidará el susto.", antibiotic = 1, stress = 9, favoredStat = StatKey.SUE),
                ChoiceTemplate("Desecharlos por seguridad", "Prefieres no arriesgar la salud del búnker; el ambiente se calma.", stress = -5, noise = -2)
            )
        ),
        EventCore(
            "med_mordida", EventTheme.MEDICA, "Sospecha de Rasguño", "Pasillo Norte",
            "Un charco de sangre seca mancha la manga de un abrigo colgado cerca de la puerta. Nadie admite haberse golpeado y las miradas recorren el cuarto buscando una venda oculta.",
            listOf(
                ChoiceTemplate("Inspeccionar a todos", "Encuentras una cortadura leve de chapa y evitas un motín innecesario.", stress = -10, noise = 3, favoredRole = RoleId.POLICIA),
                ChoiceTemplate("Revisar las armas en silencio", "Aumentas la vigilancia; el aire se corta pero nadie se atreve a mentir.", ammo = 2, stress = 6, favoredStat = StatKey.PRE),
                ChoiceTemplate("Repartir calma con té caliente", "Cocinas algo tibio para bajar los nervios antes de hablar de heridas.", food = -1, stress = -12, favoredRole = RoleId.COCINERO)
            )
        ),
        EventCore(
            "med_toser", EventTheme.MEDICA, "Polvo del Ventilador", "Conductos",
            "El filtro de aire escupe una nube gris de hollín y esporas. En cuestión de minutos la garganta arde y cada respiración suena como papel de lija.",
            listOf(
                ChoiceTemplate("Cambiar el filtro improvisado", "Recortas tela limpia y chatarra fina; el aire vuelve a respirarse.", scrap = -4, hp = 8, stress = -6, favoredRole = RoleId.MECANICO),
                ChoiceTemplate("Usar pañuelos húmedos", "Consumen agua, pero evitan que el grupo caiga con tos severa.", water = -1, hp = 5, noise = -3),
                ChoiceTemplate("Forzar el ventilador al máximo", "Despejas la nube rápido, aunque el zumbido resuena fuera.", energy = -4, noise = 8, stress = -4)
            )
        ),
        EventCore(
            "med_pesadilla", EventTheme.MEDICA, "Temblor en el Pulso", "Litera 4",
            "Tus manos no dejan de vibrar al sostener la taza metálica. {MATE} lo nota enseguida y te susurra que nadie rinde bien si el cuerpo pide un respiro.",
            listOf(
                ChoiceTemplate("Consumir un calmante", "Un silencio cálido te envuelve y recuperas firmeza en el pulso.", calm = -1, stress = -24, hp = 6),
                ChoiceTemplate("Respiración controlada", "Aprietas los ojos diez minutos; ahorras recursos y vuelves estable.", stress = -10, favoredStat = StatKey.VEL),
                ChoiceTemplate("Pedir calmante o casete", "Pides apoyo al grupo antes de que el temblor te traicione en guardia.", requestItem = "CALMANTE", stress = 2)
            )
        ),

        // --- 2. ESTRÉS / PÁNICO / ÁNIMO (6) ---
        EventCore(
            "est_casete", EventTheme.ESTRES, "Casete en la Grabadora", "Sala Común",
            "Una cinta magnética sobrevivió en el cajón del escritorio. Al pulsar play, los acordes gastados de un teclado ochentero llenan el concreto y por un minuto nadie mira la puerta.",
            listOf(
                ChoiceTemplate("Escuchar la cara A completa", "La moral sube y las miradas duras se suavizan en el refugio.", energy = -2, stress = -16, noise = 2),
                ChoiceTemplate("Usar audífonos rotos", "Calmas tu cabeza sin arriesgarte a que el sonido salga a la calle.", stress = -12, noise = -4, favoredRole = RoleId.RADIO),
                ChoiceTemplate("Reciclar la batería", "Sacrificas la música pero aseguras energía para el generador.", energy = 5, stress = 6, favoredRole = RoleId.MECANICO)
            )
        ),
        EventCore(
            "est_susurro", EventTheme.ESTRES, "Pasos tras el Concreto", "Muro Oeste",
            "Al apoyar el oído contra la pared fría, jura alguien que se oyen uñas rascando a tres metros bajo tierra. Puede ser el viento, tuberías o algo que aprendió a esperar.",
            listOf(
                ChoiceTemplate("Revisar con linterna y arma", "Solo eran ratas tras el cableado; recuperas el aliento y hallas chatarra.", scrap = 6, stress = -8, favoredStat = StatKey.ATQ),
                ChoiceTemplate("Reforzar la pared interior", "Golpear madera hace ruido, pero te sientes más seguro esta noche.", scrap = -5, barricade = 14, noise = 6, favoredRole = RoleId.BOMBERO),
                ChoiceTemplate("Ignorarlo y concentrarte", "Te tapas los oídos; la duda queda clavada como una espina.", stress = 9, noise = -3)
            )
        ),
        EventCore(
            "est_discusion", EventTheme.ESTRES, "Gritos por la Ración", "Comedor",
            "El cansancio estalla cuando {MATE} golpea la mesa acusando a alguien de tomar doble porción en la madrugada. Todos se ponen de pie con los nudillos blancos.",
            listOf(
                ChoiceTemplate("Mediar con voz firme", "Repartes raciones claras a la vista de todos y apagas el incendio.", stress = -14, noise = -4, favoredRole = RoleId.POLICIA),
                ChoiceTemplate("Cocinar algo improvisado", "Un caldo espeso desarma el enojo mejor que cualquier discurso.", food = -1, water = -1, stress = -18, favoredRole = RoleId.COCINERO),
                ChoiceTemplate("Imponer silencio absoluto", "Detienes los gritos por miedo, pero el rencor queda flotando.", stress = 6, noise = -6, favoredStat = StatKey.DEF)
            )
        ),
        EventCore(
            "est_reloj", EventTheme.ESTRES, "El Reloj que no Avanza", "Pasillo Central",
            "El segundero del reloj analógico se queda atascado en las 3:14. En la penumbra, esa repetición metálica —tic, tic, tic— empieza a taladrar la paciencia de todos.",
            listOf(
                ChoiceTemplate("Desarmarlo por piezas", "Recuperas tornillos y resortes útiles y devuelves el silencio.", scrap = 5, stress = -8, favoredRole = RoleId.MECANICO),
                ChoiceTemplate("Cambiar la pila", "Ver avanzar el tiempo otra vez recuerda que aún queda un mañana.", energy = -2, stress = -12),
                ChoiceTemplate("Dejarlo sonar", "Ahorras esfuerzo, pero la tensión se pega a la piel.", stress = 8, noise = -1)
            )
        ),
        EventCore(
            "est_sombras", EventTheme.ESTRES, "Sombras en la Rejilla", "Escalera Fija",
            "La luz del corredor proyecta siluetas demasiado largas junto a la puerta de acero. Durante un segundo juras que hay un rostro mirándote desde arriba.",
            listOf(
                ChoiceTemplate("Alumbrar directo sin dudar", "El reflejo era solo tu propio abrigo; el pulso regresa a su ritmo.", energy = -1, stress = -10, favoredStat = StatKey.PRE),
                ChoiceTemplate("Mantener guardia silenciosa", "No enciendes nada y vigilas el perímetro con sangre fría.", noise = -4, stress = 4, favoredRole = RoleId.FRANCOTIRADOR),
                ChoiceTemplate("Llamar a {MATE} para compañía", "No estás solo; compartir el turno aligera la noche.", stress = -11, noise = 2)
            )
        ),
        EventCore(
            "est_foto", EventTheme.ESTRES, "Fotografía de 1986", "Rincón del Búnker",
            "Debajo de una colchoneta aparece una foto Polaroid medio descolorida: una plaza llena de gente riendo antes de la alarma roja. El silencio se vuelve pesado.",
            listOf(
                ChoiceTemplate("Pegarla en el tablón", "Le da al grupo una razón concreta para aguantar hasta la noche 50.", stress = -14, hp = 4),
                ChoiceTemplate("Revisar el reverso", "Anotada a bolígrafo hay una coordenada de almacén olvidado.", scrap = 7, ammo = 3, favoredStat = StatKey.SUE),
                ChoiceTemplate("Guardarla sin decir nada", "La emoción se queda adentro; sigues frío y alerta.", stress = 5, noise = -2)
            )
        ),

        // --- 3. HAMBRE / SED / RACIONES (6) ---
        EventCore(
            "rec_latas", EventTheme.RECURSOS, "Despensa de Reserva", "Almacén",
            "Al mover una estantería vencida, el haz de luz choca contra latas abolladas sin etiqueta. Ninguna está hinchada, aunque el metal frío suda humedad.",
            listOf(
                ChoiceTemplate("Clasificar con cuidado", "Separas comida segura y evitas dolores de estómago.", food = 3, stress = -4, favoredRole = RoleId.COCINERO),
                ChoiceTemplate("Abrir una al azar", "Un golpe de suerte: era guiso militar bien sellado.", food = 4, hp = 6, favoredStat = StatKey.SUE),
                ChoiceTemplate("Pedir ración a tus aliados", "Decides asegurar el inventario y consultar al grupo primero.", requestItem = "COMIDA", stress = 1)
            )
        ),
        EventCore(
            "rec_goteo", EventTheme.RECURSOS, "Goteo en la Tubería", "Subsuelo",
            "Una válvula superior deja caer gotas limpias dentro de un cubo metálico. Cada gota suena como una moneda cayendo en una caja vacía.",
            listOf(
                ChoiceTemplate("Montar filtro de grava y tela", "Consigues agua potable extra para varios turnos.", water = 3, scrap = -2, favoredRole = RoleId.MECANICO),
                ChoiceTemplate("Hervirla en la hornilla", "Gasta energía pero el resultado es seguro y reconfortante.", energy = -3, water = 3, stress = -5),
                ChoiceTemplate("Pedir agua al grupo", "El cubo aún tarda; buscas apoyo inmediato de tus compañeros.", requestItem = "AGUA", stress = 2)
            )
        ),
        EventCore(
            "rec_municion", EventTheme.RECURSOS, "Cajón de Cartuchos", "Armería",
            "En el doble fondo de una caja de herramientas aparecen municiones mezcladas y algo de pólvora húmeda. Cada bala limpia equivale a una ronda menos de mordidas.",
            listOf(
                ChoiceTemplate("Limpiar y secar los casquillos", "Recuperas munición confiable para la próxima horda.", ammo = 10, energy = -2, favoredRole = RoleId.POLICIA),
                ChoiceTemplate("Revisar sin gastar luz", "Ahorras batería y aún rescatas un puñado útil.", ammo = 6, noise = -2, favoredStat = StatKey.PRE),
                ChoiceTemplate("Pedir balas a un compañero", "Organizas el reparto antes de que caiga el sol.", requestItem = "MUNICION", ammo = 3)
            )
        ),
        EventCore(
            "rec_moho", EventTheme.RECURSOS, "Ración con Moho", "Cocina",
            "Dos paquetes de pan seco muestran manchas verdosas en las esquinas. Con la despensa justa, tirarlos duele casi tanto como comerlos.",
            listOf(
                ChoiceTemplate("Recortar y tostar el centro", "Tu experiencia salva la mayoría sin enfermar a nadie.", food = 2, energy = -1, favoredRole = RoleId.COCINERO),
                ChoiceTemplate("Usarlo como cebo exterior", "Lo arrojas por la rejilla y desvías a los errantes.", noise = -8, stress = -4, favoredRole = RoleId.EXPLORADOR),
                ChoiceTemplate("Descartar todo por higiene", "Pierdes margen, pero nadie corre riesgo de enfermar.", food = -1, stress = -6, hp = 4)
            )
        ),
        EventCore(
            "rec_trueque", EventTheme.RECURSOS, "Reparto de Chatarra", "Taller",
            "Se acumulan cables, tuercas y placas dobladas junto a la puerta. {MATE} propone fundir parte para el portón mientras otros piden reservar para armas.",
            listOf(
                ChoiceTemplate("Reforzar la barricada fija", "El portón gana aguante justo antes de que caiga la noche.", scrap = -6, barricade = 22, favoredRole = RoleId.BOMBERO),
                ChoiceTemplate("Clasificar piezas valiosas", "Rescatas componentes raros ocultos entre el óxido.", scrap = 10, stress = 3, favoredRole = RoleId.SAQUEADOR),
                ChoiceTemplate("Guardarlo en silencio", "Mantienes el taller quieto y sin levantar ruido afuera.", noise = -4, scrap = 4)
            )
        ),
        EventCore(
            "rec_sed", EventTheme.RECURSOS, "Botellas Olvidadas", "Depósito",
            "Detrás de unos bidones vacíos de combustible brillan dos botellas selladas y un sobre de electrolitos en polvo. Nadie recuerda quién las dejó ahí.",
            listOf(
                ChoiceTemplate("Racionarlas con precisión", "Agua segura para ti y tus compañeros sin desperdiciar gota.", water = 3, stress = -5),
                ChoiceTemplate("Compartirlas con {MATE}", "La confianza del refugio sube y el ánimo mejora.", water = 1, stress = -10, hp = 6),
                ChoiceTemplate("Cambiar el bidón por chatarra", "Cortas el envase y refuerzas la puerta interior.", scrap = 7, barricade = 8, favoredRole = RoleId.MECANICO)
            )
        ),

        // --- 4. RADIO ANALÓGICA / FM-86 (6) ---
        EventCore(
            "rad_voz", EventTheme.RADIO, "Voz en el Canal 86.0", "Estación FM-86",
            "La aguja naranja tiembla y entre la estática surge una voz entrecortada: «Si alguien sigue dentro del refugio fijo... no respondan con sirenas, revisen el desagüe». Luego solo ruido blanco.",
            listOf(
                ChoiceTemplate("Rastrear la señal", "Encuentras una coordenada y munición dejada por sobrevivientes.", ammo = 7, energy = -3, noise = 3, favoredRole = RoleId.RADIO),
                ChoiceTemplate("Responder brevemente", "Consigues consejos útiles pero el transmisor atrae miradas.", energy = -2, stress = -10, noise = 8),
                ChoiceTemplate("Apagar el dial por prudencia", "El búnker queda en calma total; nadie descubre su posición.", noise = -7, stress = -3)
            )
        ),
        EventCore(
            "rad_morse", EventTheme.RADIO, "Pitidos en Código Morse", "Antena Exterior",
            "Tres cortos, tres largos, tres cortos. El patrón se repite cada cuarenta segundos en la banda media. Podría ser un rescate militar o una trampa preparada por saqueadores.",
            listOf(
                ChoiceTemplate("Descifrar la frecuencia", "Resulta ser una baliza meteorológica con aviso exacto.", energy = 4, scrap = 6, favoredRole = RoleId.RADIO),
                ChoiceTemplate("Silenciar el altavoz", "Mantienes discreción y ahorras batería crítica.", energy = 3, noise = -5),
                ChoiceTemplate("Escuchar con {MATE}", "Ambos comparan el patrón; baja el estrés aunque no duerman.", stress = -7, noise = 1, favoredStat = StatKey.SUE)
            )
        ),
        EventCore(
            "rad_alerta", EventTheme.RADIO, "Emisión de Emergencia", "Estación FM-86",
            "Una grabación estatal de 1986 vuelve a repetirse automáticamente: «Permanezcan tras puertas selladas. Racionen agua. No confíen en luces azules». {MATE} aprieta los dientes.",
            listOf(
                ChoiceTemplate("Anotar frecuencias seguras", "Detectas zonas de menos peligro para la próxima salida.", ammo = 4, stress = -8, favoredRole = RoleId.EXPLORADOR),
                ChoiceTemplate("Cortar el audio deprisa", "Evitas que el mensaje hunda la moral del equipo.", stress = -4, noise = -4),
                ChoiceTemplate("Dejarlo grabar en cinta", "Encuentras información táctica escondida al final de la pista.", scrap = 6, energy = -2, favoredStat = StatKey.PRE)
            )
        ),
        EventCore(
            "rad_estatica", EventTheme.RADIO, "Zumbido en el Cable", "Sala Técnica",
            "La antena vibra y desprende chispas azules cerca del techo. Si se corta, el refugio quedará ciego ante tormentas y hordas nocturnas.",
            listOf(
                ChoiceTemplate("Aislar el cableado", "Reparas la línea con cinta vieja y estabilizas la señal.", scrap = -4, energy = 6, stress = -6, favoredRole = RoleId.MECANICO),
                ChoiceTemplate("Usar el fusible de repuesto", "Solución limpia, aunque consumes material de reserva.", scrap = -6, energy = 10, barricade = 6),
                ChoiceTemplate("Desconectar la antena hoy", "Cero chispas, pero la incertidumbre eleva la tensión.", energy = 2, stress = 8, noise = -5)
            )
        ),
        EventCore(
            "rad_musica", EventTheme.RADIO, "Emisora Pirata Nocturna", "Estación FM-86",
            "Alguien en otra ciudad pone un disco de rock ochentero y dice al micrófono: «Si aún respiran, aguanten una noche más». Todo el búnker se queda inmóvil escuchando.",
            listOf(
                ChoiceTemplate("Compartir el momento", "Las risas nerviosas borran parte del peso acumulado.", stress = -18, energy = -2, noise = 2),
                ChoiceTemplate("Triangular la antena", "No hay rescate hoy, pero ganas pistas de botín cercano.", scrap = 8, ammo = 4, favoredRole = RoleId.RADIO),
                ChoiceTemplate("Pedir un calmante extra", "La nostalgia remueve recuerdos; buscas apoyo emocional.", requestItem = "CALMANTE", stress = 3)
            )
        ),
        EventCore(
            "rad_sirena", EventTheme.RADIO, "Sirena Fantasma", "Dial FM",
            "Una alarma grave se cuela por los auriculares y hiela el estómago. Un segundo después notas que está grabada con eco de sótano: alguien juega con las frecuencias.",
            listOf(
                ChoiceTemplate("Bloquear el canal hostil", "Evitas que los demás entren en pánico y ahorras energía.", energy = 3, stress = -9, favoredRole = RoleId.RADIO),
                ChoiceTemplate("Preparar defensa del portón", "Te pones en posición y de paso refuerzas los cerrojos.", barricade = 12, noise = 3, favoredStat = StatKey.DEF),
                ChoiceTemplate("Vigilar las mirillas", "Compruebas que no hay saqueadores cerca; calma general.", stress = -7, noise = -3, favoredRole = RoleId.FRANCOTIRADOR)
            )
        ),

        // --- 5. BARRICADA / PERÍMETRO / RUIDO (6) ---
        EventCore(
            "per_bisagra", EventTheme.PERIMETRO, "Bisagra Vencida", "Portón Fijo",
            "El portón de acero cede un centímetro cuando alguien se apoya. Una de las bisagras inferiores muestra una grieta fina brillando bajo la linterna.",
            listOf(
                ChoiceTemplate("Soldar y reforzar la placa", "La puerta recupera firmeza; el eco alerta un poco afuera.", scrap = -8, barricade = 28, noise = 7, favoredRole = RoleId.MECANICO),
                ChoiceTemplate("Trabar con vigas en silencio", "Menos sólido que soldar, pero sigiloso y barato.", scrap = -3, barricade = 14, noise = -3, favoredRole = RoleId.BOMBERO),
                ChoiceTemplate("Vigilar en turno doble", "No reparas aún, pero detectas movimiento temprano.", stress = 6, noise = -4, favoredStat = StatKey.PRE)
            )
        ),
        EventCore(
            "per_rasguno", EventTheme.PERIMETRO, "Marcas en el Marco", "Entrada Principal",
            "A la altura del pecho aparecen cuatro surcos frescos en la madera del marco exterior. Alguien o algo probó qué tan fuerte es el cierre antes del amanecer.",
            listOf(
                ChoiceTemplate("Colocar trampa de ruido", "Cuelgas latas con alambre para oír si vuelven de noche.", scrap = -4, barricade = 12, ammo = 3, favoredRole = RoleId.EXPLORADOR),
                ChoiceTemplate("Apuntalar el cerrojo", "Priorizas resistencia pura frente a la próxima embestida.", scrap = -6, barricade = 22, stress = -5),
                ChoiceTemplate("Revisar perímetro por mirilla", "No hay nadie ahora; te tranquiliza saberlo.", stress = -8, noise = -2, favoredRole = RoleId.FRANCOTIRADOR)
            )
        ),
        EventCore(
            "per_dron", EventTheme.PERIMETRO, "Latas que Caen Solas", "Corredor Sur",
            "Una pila de latas vacías se derrumba en la entrada interior y retumba como un disparo en el concreto. Todos saltan a buscar sus armas.",
            listOf(
                ChoiceTemplate("Apagar luces y aguardar", "Pasan diez minutos tensos; nadie afuera descubre el refugio.", noise = -9, stress = 5, energy = 2, favoredStat = StatKey.VEL),
                ChoiceTemplate("Asegurar el pasillo", "Ordenas las cajas y recuperas materiales perdidos.", scrap = 6, noise = 4, barricade = 8),
                ChoiceTemplate("Reír para cortar la tensión", "El susto se vuelve anécdota y el ánimo respira.", stress = -10, noise = 2, favoredRole = RoleId.COCINERO)
            )
        ),
        EventCore(
            "per_ventana", EventTheme.PERIMETRO, "Tablón Suelto Arriba", "Tragaluz Norte",
            "El viento golpea un tablón suelto en el tragaluz superior. Si se desprende de noche, la horda tendrá una entrada directa sobre sus cabezas.",
            listOf(
                ChoiceTemplate("Clavar y reforzar el marco", "Queda firme y sella el aire frío del exterior.", scrap = -6, barricade = 20, noise = 6, favoredRole = RoleId.BOMBERO),
                ChoiceTemplate("Cubrir con lona pesada", "Aísla la luz y baja el ruido, aunque cuesta menos.", scrap = -3, barricade = 10, noise = -4),
                ChoiceTemplate("Usar el ángulo de vigilancia", "Improvisas un puesto alto que ayuda a apuntar de noche.", ammo = 4, stress = -3, favoredRole = RoleId.FRANCOTIRADOR)
            )
        ),
        EventCore(
            "per_senuelo", EventTheme.PERIMETRO, "Silbato en la Esquina", "Calle Superior",
            "Alguien silba dos notas claras desde la acera de enfrente y luego guarda silencio. {MATE} se acerca con el dedo fuera del gatillo y te pide decidir.",
            listOf(
                ChoiceTemplate("Mantener perfil fantasma", "No muerden el anzuelo; la calle vuelve a quedar muda.", noise = -8, stress = -4, favoredRole = RoleId.EXPLORADOR),
                ChoiceTemplate("Intimidar desde la rendija", "Golpeas el metal con firmeza; los pasos se alejan rápido.", noise = 6, stress = -7, favoredStat = StatKey.ATQ),
                ChoiceTemplate("Lanzar ración de distracción", "Gastas poca comida pero evitas un asalto directo.", food = -1, noise = -10, stress = -6)
            )
        ),
        EventCore(
            "per_alambre", EventTheme.PERIMETRO, "Rollo de Alambre", "Almacén Exterior",
            "Cerca de la esclusa hay un rollo pesado de alambre de púas oxidado. No alcanza para una muralla, pero basta para frenar corredores desesperados.",
            listOf(
                ChoiceTemplate("Extenderlo en el umbral", "Suma defensa real contra la próxima oleada nocturna.", barricade = 24, hp = -4, noise = 5, favoredRole = RoleId.BOMBERO),
                ChoiceTemplate("Desarmarlo como chatarra", "Más versátil para reparar salas y herramientas.", scrap = 11, stress = -2, favoredRole = RoleId.SAQUEADOR),
                ChoiceTemplate("Dejarlo listo para emergencia", "No arriesgas cortes ni ruido durante el día.", scrap = 5, noise = -3)
            )
        ),

        // --- 6. ENERGÍA / GENERADOR / OSCURIDAD (6) ---
        EventCore(
            "ene_apagon", EventTheme.ENERGIA, "Parpadeo del Generador", "Cuarto de Máquinas",
            "Las bombillas se apagan un segundo y regresan con un tono ámbar enfermizo. El generador tose humo negro y el indicador de carga cae en picada.",
            listOf(
                ChoiceTemplate("Calibrar la correa", "El motor se estabiliza y recuperas valiosa autonomía.", scrap = -5, energy = 14, noise = 4, favoredRole = RoleId.MECANICO),
                ChoiceTemplate("Racionar a luz mínima", "Poca visibilidad, pero ahorras energía sin gastar piezas.", energy = 8, stress = 6, noise = -4),
                ChoiceTemplate("Apagar todo una hora", "Silencio sepulcral; la tensión sube pero el tanque descansa.", energy = 11, stress = 8, noise = -8)
            )
        ),
        EventCore(
            "ene_bateria", EventTheme.ENERGIA, "Baterías de Auto", "Garaje Interno",
            "Debajo de una lona húmeda descansan dos baterías viejas de camioneta. El ácido huele fuerte, pero un buen puente eléctrico puede salvar el apagón.",
            listOf(
                ChoiceTemplate("Hacer puente con cables", "Recuperas una carga excelente para luces y radio.", energy = 12, scrap = -2, favoredRole = RoleId.MECANICO),
                ChoiceTemplate("Revisar con cuidado", "Sacrificas potencia pero evitas chispas peligrosas.", energy = 7, stress = -4, favoredRole = RoleId.RADIO),
                ChoiceTemplate("Desarmar para plomo", "Convierte el hallazgo en chatarra útil para defensa.", scrap = 9, barricade = 6, favoredRole = RoleId.SAQUEADOR)
            )
        ),
        EventCore(
            "ene_bomba", EventTheme.ENERGIA, "Foco Fundido", "Pasillo Central",
            "Un chasquido seco deja el pasillo a oscuras. Sin luz fija, moverse entre las literas se vuelve torpe y los nervios se encienden.",
            listOf(
                ChoiceTemplate("Instalar bombilla de reserva", "El corredor vuelve a brillar; todos respiran mejor.", energy = -3, stress = -10, hp = 4),
                ChoiceTemplate("Usar velas bajas", "Luz cálida sin gastar batería ni hacer ruido.", stress = -7, noise = -3, favoredRole = RoleId.COCINERO),
                ChoiceTemplate("Acostumbrarse a la penumbra", "Conservas recursos y te mueves como sombra.", energy = 4, noise = -5, favoredStat = StatKey.VEL)
            )
        ),
        EventCore(
            "ene_humo", EventTheme.ENERGIA, "Olor a Cable Quemado", "Panel Eléctrico",
            "Un olor acre se extiende desde el cuadro principal. Tocas la tapa metálica y está tibia; un cortocircuito podría dejar el refugio sin energía ni aire.",
            listOf(
                ChoiceTemplate("Aislar el circuito dañado", "Evitas el incendio y salvas el suministro eléctrico.", scrap = -4, energy = 7, stress = -8, favoredRole = RoleId.MECANICO),
                ChoiceTemplate("Usar extintor de mano", "Apagas cualquier chispa al instante, aunque levantas polvo.", energy = 3, barricade = 4, noise = 4, favoredRole = RoleId.BOMBERO),
                ChoiceTemplate("Bajar el interruptor general", "Seguridad absoluta a cambio de un rato en sombras.", stress = 7, noise = -6, energy = 5)
            )
        ),
        EventCore(
            "ene_linterna", EventTheme.ENERGIA, "Linterna de Dinamo", "Estantería 2",
            "Encuentras una linterna mecánica que funciona apretando una palanca. No da tanta luz, pero no depende del generador principal.",
            listOf(
                ChoiceTemplate("Engrasar el mecanismo", "Funciona casi en silencio y alivia la dependencia eléctrica.", energy = 6, noise = -3, favoredRole = RoleId.MECANICO),
                ChoiceTemplate("Dejarla junto a la puerta", "Mejor reacción en guardia nocturna y menos pánico.", stress = -8, barricade = 6),
                ChoiceTemplate("Aprovechar sus piezas", "Sumas chatarra fina al banco de trabajo.", scrap = 8, favoredRole = RoleId.SAQUEADOR)
            )
        ),
        EventCore(
            "ene_calefaccion", EventTheme.ENERGIA, "Frío de Madrugada", "Dormitorios",
            "La escarcha dibuja líneas finas en los marcos de metal. El vapor sale de sus bocas y nadie logra descansar bien con las manos entumecidas.",
            listOf(
                ChoiceTemplate("Encender el calefactor", "Calor reconfortante para todos a costa de energía.", energy = -6, stress = -14, hp = 8),
                ChoiceTemplate("Repartir mantas dobles", "Cero gasto eléctrico y descanso bastante digno.", stress = -7, hp = 4, favoredRole = RoleId.COCINERO),
                ChoiceTemplate("Sellar corrientes de aire", "Tapas rendijas con chatarra y ganas temperatura y defensa.", scrap = -4, barricade = 12, stress = -5)
            )
        ),

        // --- 7. COMPAÑEROS / TENSIÓN / SECRETOS (6) ---
        EventCore(
            "com_confesion", EventTheme.COMPANEROS, "Confesión a Media Voz", "Litera de {MATE}",
            "{MATE} te detiene en el pasillo y confiesa que tuvo una familia al otro lado de la ciudad. No busca lástima, solo saber si de verdad crees que saldrán de aquí.",
            listOf(
                ChoiceTemplate("Darle esperanza firme", "Un apretón sincero levanta la moral de todo el refugio.", stress = -16, hp = 4),
                ChoiceTemplate("Hablar con cruda realidad", "Duro al inicio, pero deja al equipo enfocado en sobrevivir.", stress = -4, ammo = 3, favoredStat = StatKey.DEF),
                ChoiceTemplate("Invitarle una ración extra", "Comparten algo tibio y refuerzan la lealtad del grupo.", food = -1, stress = -18, favoredRole = RoleId.COCINERO)
            )
        ),
        EventCore(
            "com_robo", EventTheme.COMPANEROS, "Falta una Lata", "Despensa",
            "El conteo matinal no cuadra: falta comida de la estantería baja y la cerradura no está forzada. La sospecha envenena el desayuno en segundos.",
            listOf(
                ChoiceTemplate("Organizar inventario abierto", "La transparencia calma los ánimos y evita peleas.", stress = -10, food = 1, favoredRole = RoleId.POLICIA),
                ChoiceTemplate("Vigilar en secreto", "Despiertas más alerta y recuperas parte del orden.", noise = -4, stress = 4, favoredStat = StatKey.PRE),
                ChoiceTemplate("Restarle importancia", "Evitas una ruptura hoy, aunque la duda molesta.", stress = 7, noise = -2)
            )
        ),
        EventCore(
            "com_turno", EventTheme.COMPANEROS, "Relevo Cansado", "Puesto de Guardia",
            "Al llegar al puesto encuentras a {MATE} cabeceando contra el rifle. No es pereza: llevan días sin dormir una noche entera sin escuchar gritos afuera.",
            listOf(
                ChoiceTemplate("Cubrirle media hora", "Agradecido, {MATE} recupera fuerza y confianza en ti.", stress = -8, hp = 4, favoredStat = StatKey.VID),
                ChoiceTemplate("Despertarlo con café", "Ambos siguen alertas aunque el cansancio sigue ahí.", water = -1, noise = -3, stress = -5, favoredRole = RoleId.COCINERO),
                ChoiceTemplate("Llamarle la atención", "Mantiene disciplina militar pero sube la tensión.", noise = 3, stress = 7, favoredRole = RoleId.POLICIA)
            )
        ),
        EventCore(
            "com_plano", EventTheme.COMPANEROS, "Mapa Garabateado", "Mesa Central",
            "{MATE} despliega un plano viejo de la ciudad lleno de círculos rojos y anotaciones a lápiz. Dice haber visto humo lejos, quizá otro grupo o un depósito intacto.",
            listOf(
                ChoiceTemplate("Marcar rutas de escape", "Mejora la coordinación para próximas expediciones.", scrap = 6, ammo = 3, stress = -6, favoredRole = RoleId.EXPLORADOR),
                ChoiceTemplate("Reforzar defensas actuales", "Deciden no distraerse y asegurar el portón primero.", barricade = 16, scrap = -4, favoredRole = RoleId.BOMBERO),
                ChoiceTemplate("Revisar con radio abierta", "Contrastan pistas con la estática y bajan dudas.", energy = -2, stress = -9, favoredRole = RoleId.RADIO)
            )
        ),
        EventCore(
            "com_ayuda", EventTheme.COMPANEROS, "Alguien Necesita Apoyo", "Sala Común",
            "{MATE} sostiene la mochila con el rostro pálido. Dice que no quiere ser una carga, pero sus fuerzas están al límite antes de que caiga la noche.",
            listOf(
                ChoiceTemplate("Darle ánimos y calma", "El gesto devuelve humanidad y baja el estrés general.", stress = -14, hp = 5),
                ChoiceTemplate("Pedir agua para ambos", "Organizas el apoyo del resto de los sobrevivientes.", requestItem = "AGUA", stress = -3),
                ChoiceTemplate("Repartir mejor el equipo", "Ajustan peso y correas; todos se sienten más listos.", scrap = 5, barricade = 6, favoredStat = StatKey.SUE)
            )
        ),
        EventCore(
            "com_pacto", EventTheme.COMPANEROS, "Pacto de Guardia", "Puerta de Acero",
            "Antes de que se ponga el sol, {MATE} te propone hacer un pacto sencillo: nadie abandona a nadie si cae una mordida o un secuestro.",
            listOf(
                ChoiceTemplate("Sellar el pacto", "El ánimo del grupo se fortalece notablemente.", stress = -16, hp = 6),
                ChoiceTemplate("Exigir preparación táctica", "Menos promesa, más entrenamiento con munición contada.", ammo = 4, stress = -6, favoredStat = StatKey.ATQ),
                ChoiceTemplate("Reservar calma para la noche", "El silencio del grupo habla por sí mismo.", stress = -9, noise = -4)
            )
        ),

        // --- 8. CLIMA / EXTERIOR HOSTIL (6) ---
        EventCore(
            "cli_lluvia", EventTheme.CLIMA, "Lluvia en el Desagüe", "Tubería Norte",
            "El aguacero exterior golpea la chapa con furia constante. El agua que baja por los canalones suena tentadora, pero nadie asegura si trae ceniza tóxica.",
            listOf(
                ChoiceTemplate("Recolectar y filtrar", "Consigues agua útil sin exponer al grupo.", water = 3, scrap = -2, favoredRole = RoleId.MECANICO),
                ChoiceTemplate("Aprovechar el ruido", "El aguacero tapa tus reparaciones del portón.", barricade = 18, scrap = -5, noise = -6),
                ChoiceTemplate("Cerrar compuertas", "Te quedas seco y calmo mientras pasa la tormenta.", stress = -8, noise = -4)
            )
        ),
        EventCore(
            "cli_niebla", EventTheme.CLIMA, "Muro Blanco Afuera", "Mirilla Oeste",
            "Una niebla espesa cubre toda la cuadra. No se distingue el otro lado de la calle, solo siluetas lentas que aparecen y desaparecen entre el vapor.",
            listOf(
                ChoiceTemplate("Vigilar desde arriba", "Anotan patrones de movimiento y se preparan mejor.", ammo = 4, stress = -4, favoredRole = RoleId.FRANCOTIRADOR),
                ChoiceTemplate("Reducir luces a cero", "Nadie desde afuera puede ubicar el búnker.", noise = -8, energy = 3),
                ChoiceTemplate("Encender baliza interior", "Más claridad adentro para no tropezar ni discutir.", energy = -3, stress = -10)
            )
        ),
        EventCore(
            "cli_viento", EventTheme.CLIMA, "Ráfagas en la Antena", "Techo Fijo",
            "El viento sacude la antena metálica produciendo un aullido grave que se cuela por las rendijas. Parece una sirena interminable sobre sus cabezas.",
            listOf(
                ChoiceTemplate("Asegurar el mástil", "Estabilizas la antena y mejoras la recepción.", scrap = -3, energy = 5, stress = -6, favoredRole = RoleId.RADIO),
                ChoiceTemplate("Reforzar la escotilla", "Evitas que el vendaval afloje la cubierta.", barricade = 15, scrap = -4, favoredRole = RoleId.BOMBERO),
                ChoiceTemplate("Esperar en silencio", "Sin salir al frío ni gastar materiales.", stress = -3, noise = -4)
            )
        ),
        EventCore(
            "cli_ceniza", EventTheme.CLIMA, "Polvo sobre las Rendijas", "Ventilación",
            "Un polvo fino se cuela bajo el portón cubriendo las botas de gris. El cielo exterior se volvió color cobre y nadie recuerda la última vez que salió el sol limpio.",
            listOf(
                ChoiceTemplate("Sellar bordes con tela", "Mantienes el interior limpio y reduces la tos.", hp = 6, stress = -8, water = -1),
                ChoiceTemplate("Limpiar las armas", "Menos polvo significa mejor precisión esta noche.", ammo = 5, noise = -2, favoredStat = StatKey.PRE),
                ChoiceTemplate("Revisar filtros y chatarra", "Rescatas piezas que aún sirven para el taller.", scrap = 7, favoredRole = RoleId.MECANICO)
            )
        ),
        EventCore(
            "cli_apagon_ext", EventTheme.CLIMA, "Ciudad Sin Luces", "Mirilla Este",
            "Al caer la tarde no queda ni una sola ventana iluminada en todo el horizonte. La oscuridad es tan absoluta que hasta la respiración suena demasiado fuerte.",
            listOf(
                ChoiceTemplate("Ahorrar batería interna", "Se adaptan a la noche y ganan margen de energía.", energy = 8, noise = -6),
                ChoiceTemplate("Organizar cena tranquila", "Un momento cálido en medio de la negrura total.", food = -1, stress = -14, hp = 5, favoredRole = RoleId.COCINERO),
                ChoiceTemplate("Fortificar en alerta", "Prefieren sacrificar sueño a ser sorprendidos.", barricade = 14, stress = 5, favoredStat = StatKey.DEF)
            )
        ),
        EventCore(
            "cli_rayo", EventTheme.CLIMA, "Estallido en el Horizonte", "Perímetro",
            "Un relámpago seco parte el cielo y deja el aire cargado de olor a ozono. Por un instante todo el búnker queda iluminado en blanco fantasmagórico.",
            listOf(
                ChoiceTemplate("Desconectar picos eléctricos", "Proteges el generador y rescatas carga extra.", energy = 6, stress = -4, favoredRole = RoleId.RADIO),
                ChoiceTemplate("Observar la calle iluminada", "Detectas cajas abandonadas cerca del acceso.", scrap = 9, ammo = 3, favoredStat = StatKey.SUE),
                ChoiceTemplate("Refugiarse del estruendo", "Todos se mantienen juntos y calmados.", stress = -9, noise = -3)
            )
        ),

        // --- 9. RECUERDOS 1986 / MORAL (6) ---
        EventCore(
            "reo_cuaderno", EventTheme.RECUERDOS, "Diario Bajo la Litera", "Dormitorio",
            "Un cuaderno espiral de tapas rotas contiene apuntes del antiguo dueño del búnker: recetas, contraseñas de candados y un mensaje simple: «No se rindan».",
            listOf(
                ChoiceTemplate("Leer en voz baja al grupo", "El ánimo mejora como si hubiera salido el sol.", stress = -14, hp = 4),
                ChoiceTemplate("Seguir las pistas de candados", "Encuentras un pequeño alijo escondido en la pared.", scrap = 8, ammo = 5, favoredStat = StatKey.SUE),
                ChoiceTemplate("Usar hojas para notas tácticas", "Organizan mejor las rondas y bajan errores.", noise = -4, stress = -6, favoredRole = RoleId.POLICIA)
            )
        ),
        EventCore(
            "reo_recreativa", EventTheme.RECUERDOS, "Ficha de Maquinita", "Sala Común",
            "Encuentras una moneda brillante de salón recreativo metida entre dos tablas. {MATE} sonríe por primera vez en toda la semana y pregunta qué juego elegías en el 85.",
            listOf(
                ChoiceTemplate("Compartir historias viejas", "Las risas cortan el estrés acumulado en el búnker.", stress = -16, noise = 2),
                ChoiceTemplate("Lanzarla para decidir turnos", "Juego inocente que aligera el ambiente.", stress = -10, energy = 2),
                ChoiceTemplate("Guardarla de amuleto", "Concentración fría y una chispa extra de confianza.", stress = -8, favoredStat = StatKey.SUE)
            )
        ),
        EventCore(
            "reo_cartas", EventTheme.RECUERDOS, "Baraja Incompleta", "Mesa Central",
            "Falta el tres de tréboles y el rey está pegado con cinta, pero alcanza para una partida rápida bajo la luz amarilla antes de la guardia.",
            listOf(
                ChoiceTemplate("Jugar una ronda corta", "Baja el estrés de todos y refuerza la camaradería.", stress = -15, noise = 1),
                ChoiceTemplate("Apostar turnos de vigilancia", "Mantiene a todos despiertos y motivados.", stress = -6, ammo = 2, favoredStat = StatKey.PRE),
                ChoiceTemplate("Ir directo a entrenar", "Prefieres afilar reflejos que perder tiempo.", hp = 4, barricade = 6, favoredStat = StatKey.VEL)
            )
        ),
        EventCore(
            "reo_pintura", EventTheme.RECUERDOS, "Marca en el Muro", "Entrada",
            "Alguien pintó con tiza blanca cada noche superada en la pared del fondo. Mirar esas rayas recuerda que el refugio sigue en pie a pesar de todo.",
            listOf(
                ChoiceTemplate("Añadir tu nombre con orgullo", "Te reafirma como parte viva de la historia.", stress = -12, hp = 4),
                ChoiceTemplate("Revisar grietas cercanas", "Mientras miras la pared detectas un punto débil.", barricade = 14, scrap = -3, favoredRole = RoleId.MECANICO),
                ChoiceTemplate("Guardar tiza para señales", "Útil para marcar puertas en expediciones.", scrap = 5, noise = -3, favoredRole = RoleId.EXPLORADOR)
            )
        ),
        EventCore(
            "reo_cafetera", EventTheme.RECUERDOS, "Sobres de Café Viejo", "Cocina",
            "En lo alto del armario sobreviven tres sobres de café soluble de 1986. El aroma tostado al hervir agua parece un lujo imposible.",
            listOf(
                ChoiceTemplate("Preparar una ronda caliente", "Calma nervios y devuelve fuerzas antes de la noche.", water = -1, energy = -2, stress = -20, hp = 8, favoredRole = RoleId.COCINERO),
                ChoiceTemplate("Reservarlo para la guardia", "Aumenta alerta y precisión en el combate.", ammo = 3, stress = -8),
                ChoiceTemplate("Cambiarlo por descanso", "Lo guardas para cuando la moral esté por el suelo.", calm = 1, stress = -3, favoredStat = StatKey.SUE)
            )
        ),
        EventCore(
            "reo_cumple", EventTheme.RECUERDOS, "Aniversario Olvidado", "Sala Común",
            "Al mirar el calendario de papel notas que hoy es una fecha importante para {MATE}. Con todo el horror afuera, recordar algo humano pesa mucho.",
            listOf(
                ChoiceTemplate("Brindar con agua fría", "El silencio emocionado vale más que una fiesta.", water = -1, stress = -16, hp = 5),
                ChoiceTemplate("Improvisar una cena", "Ración compartida que levanta el ánimo colectivo.", food = -1, stress = -20, favoredRole = RoleId.COCINERO),
                ChoiceTemplate("Seguir enfocado en la defensa", "Prometen celebrar de verdad al llegar al día 50.", barricade = 10, stress = -4)
            )
        ),

        // --- 10. MASCOTA / RASTROS / HALLAZGOS (6) ---
        EventCore(
            "hal_escotilla", EventTheme.HALLAZGO, "Compartimento Sellado", "Sótano",
            "Al mover una caja pesada de herramientas suena un hueco debajo del suelo. Una tapa cuadrada cubierta de pintura vieja guarda algo que nadie tocó en años.",
            listOf(
                ChoiceTemplate("Forzarla con palanca", "Hace ruido, pero el premio vale la pena.", scrap = 12, ammo = 6, noise = 7, favoredStat = StatKey.ATQ),
                ChoiceTemplate("Abrirla con llave improvisada", "Silencio limpio y hallazgo completo.", scrap = 9, med = 1, noise = -2, favoredRole = RoleId.EXPLORADOR),
                ChoiceTemplate("Revisar trampas primero", "Desactivas un resorte oxidado y te llevas calma y botín.", ammo = 4, food = 2, stress = -5, favoredRole = RoleId.SAQUEADOR)
            )
        ),
        EventCore(
            "hal_rastro", EventTheme.HALLAZGO, "Rastro en la Rendija", "Esclusa",
            "Junto a la rejilla de ventilación aparecen huellas pequeñas y un envoltorio rasgado. Algo vivo —no infectado— rondó cerca buscando calor.",
            listOf(
                ChoiceTemplate("Dejar una migaja de comida", "Un gesto humano que trae calma y esperanza.", food = -1, stress = -12, favoredStat = StatKey.SUE),
                ChoiceTemplate("Examinar el envoltorio", "Contiene una nota con pista de botín cercano.", scrap = 8, energy = 3, favoredRole = RoleId.EXPLORADOR),
                ChoiceTemplate("Cerrar la rejilla firme", "Priorizas seguridad y bajas cualquier riesgo.", barricade = 10, noise = -4)
            )
        ),
        EventCore(
            "hal_chaleco", EventTheme.HALLAZGO, "Taquilla Olvidada", "Vestidor",
            "Una taquilla metálica torcida cede ante un empujón. Adentro hay correas de cuero, guantes gruesos y unas cuantas municiones pegadas al fondo.",
            listOf(
                ChoiceTemplate("Reparar y repartir el material", "Sirve para reforzar equipo y bajar tensión.", scrap = 10, ammo = 4, stress = -4, favoredRole = RoleId.SAQUEADOR),
                ChoiceTemplate("Fortificar las puertas", "Usas el acero pesado de la taquilla en la barricada.", barricade = 20, noise = 4, favoredRole = RoleId.BOMBERO),
                ChoiceTemplate("Buscar botiquines ocultos", "Tu ojo clínico encuentra vendas selladas al fondo.", med = 1, stress = -5, favoredRole = RoleId.MEDICO)
            )
        ),
        EventCore(
            "hal_tuberia", EventTheme.HALLAZGO, "Caja de Fusibles", "Cuarto Técnico",
            "Entre dos conductos fríos aparece una caja intacta de repuestos eléctricos de fábrica. En este mundo eso vale casi tanto como la munición.",
            listOf(
                ChoiceTemplate("Integrarla al generador", "Aumenta la reserva eléctrica del búnker.", energy = 12, stress = -5, favoredRole = RoleId.MECANICO),
                ChoiceTemplate("Despiezar para chatarra", "Más útil si necesitas reforzar o mejorar armas.", scrap = 12, favoredRole = RoleId.SAQUEADOR),
                ChoiceTemplate("Usar cables en la antena", "Estabiliza la señal y reduce interferencias.", energy = 6, noise = -4, favoredRole = RoleId.RADIO)
            )
        ),
        EventCore(
            "hal_mochila", EventTheme.HALLAZGO, "Mochila en el Conducto", "Ventilación Alta",
            "Colgada de una viga interior hay una mochila escolar polvorienta de hace meses. Tiene un cierre trabado pero suena llena de pequeños objetos.",
            listOf(
                ChoiceTemplate("Cortar el cierre despacio", "Encuentras raciones secas y un casete calmante.", food = 2, calm = 1, stress = -6, favoredStat = StatKey.VEL),
                ChoiceTemplate("Revisar con {MATE}", "Comparten el hallazgo y elevan el ánimo general.", water = 2, scrap = 6, stress = -10),
                ChoiceTemplate("Guardar el contenido médico", "Rescatas un frasco útil en el fondo.", antibiotic = 1, stress = 2, favoredRole = RoleId.MEDICO)
            )
        ),
        EventCore(
            "hal_alarma", EventTheme.HALLAZGO, "Botón de Emergencia", "Sala de Control",
            "Un panel rojo bajo polvo grueso indica «Respaldo Manual». Alguien escribió al lado con marcador negro: «Solo si el refugio aún vale la pena».",
            listOf(
                ChoiceTemplate("Activarlo con cuidado", "Se abre una reserva con agua, energía y algo de comida.", energy = 8, water = 2, food = 1, noise = 4),
                ChoiceTemplate("Inspeccionar el cableado", "Aseguras energía limpia sin hacer ruido alguno.", energy = 6, scrap = 6, noise = -4, favoredRole = RoleId.RADIO),
                ChoiceTemplate("Dejarlo sellado", "No corres riesgos innecesarios; todos respiran.", stress = -7, barricade = 8)
            )
        ),

        // --- 11. DILEMAS CRUDOS / CHANTAJE / EGOÍSMO / TRAICIÓN (18) ---
        EventCore(
            "cru_mordida_oculta", EventTheme.CRUDO, "Mordida Bajo la Manga", "Baño del Búnker",
            "Sorprendes a {MATE} lavando a escondidas un vendaje empapado en pus oscuro cerca del desagüe. Si dice la verdad lo encerrarán; si calla, podría despertar infectado junto a ti.",
            listOf(
                ChoiceTemplate("Exigir antibiótico y aislarlo", "Lo expones frente al resto; {MATE} te odia por ello pero evitas una tragedia.", antibiotic = -1, stress = 8, affinity = -18, favoredRole = RoleId.MEDICO),
                ChoiceTemplate("Chantajearlo por munición", "Callas su secreto a cambio de que entregue balas y chatarra oculta.", ammo = 6, scrap = 6, stress = 10, affinity = -22, favoredRole = RoleId.SAQUEADOR),
                ChoiceTemplate("Curarlo en secreto", "Gastas un botiquín propio y sellan un pacto silencioso de lealtad.", med = -1, hp = -2, stress = 6, affinity = 18)
            ),
            scope = EventScope.DOS_PERSONAS
        ),
        EventCore(
            "cru_racion_robada", EventTheme.CRUDO, "El Ladrón de Madrugada", "Despensa",
            "Despiertas antes del relevo y ves a {MATE} escondiendo dos latas de carne y un cargador dentro de su bota. Cuando nota tu sombra, te sostiene la mirada sin pestañear.",
            listOf(
                ChoiceTemplate("Quitárselo a la fuerza", "Recuperas todo tras un forcejeo seco que deja la sangre helada.", food = 2, ammo = 4, hp = -6, stress = 9, affinity = -20, favoredStat = StatKey.ATQ),
                ChoiceTemplate("Pedir tu mitad y callar", "Dividen el botín a espaldas del resto; el búnker se pudre por dentro.", food = 1, ammo = 3, stress = 7, affinity = 10, favoredRole = RoleId.SAQUEADOR),
                ChoiceTemplate("Delatarlo ante {MATE2}", "Estalla la desconfianza abierta en todo el grupo.", food = 1, stress = 12, affinity = -16, favoredRole = RoleId.POLICIA)
            ),
            scope = EventScope.DOS_PERSONAS
        ),
        EventCore(
            "cru_agonia_puerta", EventTheme.CRUDO, "Gritos Tras el Acero", "Portón Fijo",
            "Una mujer con la pierna destrozada suplica frente a la mirilla mientras tres corredores la siguen a veinte metros. {MATE} empuja el cerrojo gritando que abrir matará a todos.",
            listOf(
                ChoiceTemplate("Negarle entrada y mirar", "Sus gritos se apagan tras la chapa; ahorran recursos pero la culpa corroe.", stress = 16, noise = -6, affinity = 6, favoredStat = StatKey.DEF),
                ChoiceTemplate("Disparar para cubrir su huida", "Gastas balas de reserva, atraes ruido, pero rescatas suministros de su mochila.", ammo = -6, med = 1, scrap = 7, noise = 10, stress = -4, affinity = 10, favoredRole = RoleId.FRANCOTIRADOR),
                ChoiceTemplate("Exigir rescate rápido", "Sales un segundo y le arrebatas su equipo antes de cerrar.", hp = -10, food = 2, ammo = 4, stress = 11, affinity = -8, favoredStat = StatKey.VEL)
            ),
            scope = EventScope.GRUPO
        ),
        EventCore(
            "cru_agua_sucia", EventTheme.CRUDO, "Agua Turbia en el Bidón", "Cocina",
            "El último bidón abierto tiene sabor metálico y sedimento gris. {MATE} sugiere servirlo igual a {MATE2} y guardar las botellas limpias solo para vosotros.",
            listOf(
                ChoiceTemplate("Aceptar el trato sucio", "Guardas agua pura para ti mientras {MATE2} se debilita en silencio.", water = 2, stress = 9, affinity = -14),
                ChoiceTemplate("Destruir el bidón y racionar", "Todos pasan sed hoy, pero nadie cae enfermo ni traicionado.", water = -1, stress = 6, affinity = 12, favoredRole = RoleId.COCINERO),
                ChoiceTemplate("Hervirlo gastando energía", "Salvas el líquido para todo el búnker sin crear bandos.", energy = -5, water = 2, stress = -5, affinity = 14, favoredRole = RoleId.MEDICO)
            ),
            scope = EventScope.GRUPO
        ),
        EventCore(
            "cru_chantaje_llave", EventTheme.CRUDO, "Llave del Armero", "Armería",
            "{MATE} escondió la llave del candado de munición y exige que le cedas el próximo botiquín o no habrá balas para defender el sector sur esta noche.",
            listOf(
                ChoiceTemplate("Romper el candado a golpes", "Pieres chatarra y haces ruido, pero acabas con su extorsión.", scrap = -5, ammo = 4, noise = 8, affinity = -22, favoredRole = RoleId.MECANICO),
                ChoiceTemplate("Ceder a la extorsión", "Evitas pelea y sacas balas, aunque el rencor te quema por dentro.", med = -1, ammo = 7, stress = 11, affinity = -10),
                ChoiceTemplate("Apuntarle y exigir la llave", "La tensión casi acaba en tiro limpio; recuperas control a la fuerza.", ammo = 5, stress = 13, affinity = -18, favoredRole = RoleId.POLICIA)
            ),
            scope = EventScope.DOS_PERSONAS
        ),
        EventCore(
            "cru_voto_expulsion", EventTheme.CRUDO, "El Peso Muerto", "Comedor",
            "Con las reservas bajas, {MATE} reúne al grupo y propone dejar fuera de la siguiente ronda de comida a quien tenga menos salud porque «solo gasta aire».",
            listOf(
                ChoiceTemplate("Apoyar el recorte frío", "Ganan raciones inmediatas a costa de convertir el refugio en una jauría.", food = 2, stress = 12, affinity = -16),
                ChoiceTemplate("Imponer reparto igualitario", "Asumes el desgaste físico y proteges la cohesión moral.", hp = -5, stress = -4, affinity = 16, favoredRole = RoleId.BOMBERO),
                ChoiceTemplate("Recortar tu propia porción", "Pasas hambre hoy para frenar la carnicería política.", food = 1, hp = -7, stress = 6, affinity = 20)
            ),
            scope = EventScope.GRUPO
        ),
        EventCore(
            "cru_alijo_falso", EventTheme.CRUDO, "Cuentas Falsas", "Almacén",
            "Descubres que alguien alteró la libreta de chatarra para esconder piezas de metal bajo la litera de {MATE}. Podría estar armándose contra el grupo o preparando su huida.",
            listOf(
                ChoiceTemplate("Confiscar el metal", "Devuelves el botín al taller; {MATE} jura venganza entre dientes.", scrap = 12, stress = 7, affinity = -18, favoredRole = RoleId.MECANICO),
                ChoiceTemplate("Vigilarlo y sacar ventaja", "Anotas sus movimientos y tomas parte de sus cartuchos.", ammo = 5, noise = -3, stress = 6, affinity = -12, favoredRole = RoleId.EXPLORADOR),
                ChoiceTemplate("Confrontarlo a solas", "Le obligas a aportar al portón sin humillarlo en público.", barricade = 16, stress = -3, affinity = 8)
            ),
            scope = EventScope.DOS_PERSONAS
        ),
        EventCore(
            "cru_cadaver_calle", EventTheme.CRUDO, "Despojos en la Esclusa", "Esclusa Exterior",
            "A dos metros de la rejilla yace un saqueador muerto con un cinturón lleno de cartuchos y una placa metálica aún intacta. La lluvia ácida quema la piel en segundos.",
            listOf(
                ChoiceTemplate("Salir tú a saquearlo", "Te abrasas los brazos pero vuelves con metal y munición real.", hp = -12, ammo = 8, scrap = 9, stress = 6, favoredStat = StatKey.VEL),
                ChoiceTemplate("Mandar a {MATE} bajo amenaza", "Tú no te manchas; él regresa herido y mirándote con odio puro.", ammo = 7, scrap = 8, stress = 8, affinity = -24),
                ChoiceTemplate("Engancharlo con alambre", "Tarda más y da menos piezas, pero nadie sangra.", ammo = 4, scrap = 5, noise = -2, favoredRole = RoleId.MECANICO)
            ),
            scope = EventScope.DOS_PERSONAS
        ),
        EventCore(
            "cru_sed_extrema", EventTheme.CRUDO, "Último Trago Privado", "Tu Litera",
            "Guardas media cantimplora escondida bajo el colchón mientras {MATE} tiene los labios partidos por la deshidratación y el resto del búnker discute por el agua.",
            listOf(
                ChoiceTemplate("Beberla a escondidas", "Te recuperas en silencio pero la paranoia no te deja dormir.", hp = 8, stress = 11, affinity = -12),
                ChoiceTemplate("Dársela a {MATE}", "Sacrificas tu reserva personal y forjas un aliado leal.", stress = -6, hp = -4, affinity = 22),
                ChoiceTemplate("Venderla por balas", "Negocio frío dentro del sótano; consigues munición y desprecio.", ammo = 5, stress = 8, affinity = -16, favoredRole = RoleId.SAQUEADOR)
            ),
            scope = EventScope.DOS_PERSONAS
        ),
        EventCore(
            "cru_sabotaje_luz", EventTheme.CRUDO, "Cable Cortado a Propósito", "Generador",
            "Un cable clave del generador no está desgastado: fue cortado con cuchillo limpio. Alguien quiso forzar un apagón o culpar al mecánico del grupo.",
            listOf(
                ChoiceTemplate("Reparar y silenciar el caso", "Evitas caza de brujas pero consumes piezas propias.", scrap = -6, energy = 9, stress = 5, affinity = 8, favoredRole = RoleId.MECANICO),
                ChoiceTemplate("Interrogar duramente a todos", "Baja el estrés de vigilancia, pero rompe la paz con {MATE}.", energy = 4, stress = 10, affinity = -15, favoredRole = RoleId.POLICIA),
                ChoiceTemplate("Montar trampa eléctrica", "Si vuelven a tocarlo saltará chispa; aumenta defensa del turno.", scrap = -4, barricade = 14, energy = 5, noise = 4)
            ),
            scope = EventScope.GRUPO
        ),
        EventCore(
            "cru_insomnio_arma", EventTheme.CRUDO, "Dedo en el Gatillo", "Rincón Oscuro",
            "Llevas noches sin dormir bien. Mirando la espalda de {MATE} piensas que, si todo colapsa, disparar primero sería más fácil que morir mordido en la oscuridad.",
            listOf(
                ChoiceTemplate("Descargar el arma y respirar", "Te obligas a soltar el metal frío antes de cometer una locura.", stress = -10, hp = 3, affinity = 6),
                ChoiceTemplate("Tomar un calmante fuerte", "Cortas la espiral paranoica a cambio de reserva médica.", calm = -1, stress = -26),
                ChoiceTemplate("Entrenar hasta agotarte", "Descargas rabia contra un saco de chatarra; ganas aguante.", hp = -4, barricade = 10, stress = -8, favoredStat = StatKey.ATQ)
            ),
            scope = EventScope.SOLO
        ),
        EventCore(
            "cru_botiquin_falso", EventTheme.CRUDO, "Ampolla Vacía", "Enfermería",
            "Abres el botiquín de emergencia y descubres que alguien ya usó la morfina y rellenó el estuche con vendas sucias para que nadie lo notara hasta que fuera tarde.",
            listOf(
                ChoiceTemplate("Reemplazar con lo que queda", "Pierdes margen médico pero evitas gritos en el pasillo.", med = -1, hp = 6, stress = 6, favoredRole = RoleId.MEDICO),
                ChoiceTemplate("Exigir confesión al grupo", "El ambiente se envenena y {MATE} se cierra en banda.", stress = 12, ammo = 3, affinity = -14),
                ChoiceTemplate("Usar alcohol industrial", "Arde como fuego vivo sobre la piel, pero desinfecta.", hp = -5, stress = 8, energy = -2, scrap = 4)
            ),
            scope = EventScope.GRUPO
        ),
        EventCore(
            "cru_trato_radio", EventTheme.CRUDO, "Oferta de Contrabando", "Antena FM",
            "Una banda armada en el canal 86.4 ofrece munición y antibióticos a cambio de las coordenadas exactas de un refugio vecino con civiles indefensos.",
            listOf(
                ChoiceTemplate("Dar coordenadas falsas y robar pista", "Te arriesgas a represalias, pero obtienes ubicación de chatarra.", scrap = 9, noise = 7, stress = 8, favoredRole = RoleId.RADIO),
                ChoiceTemplate("Aceptar el trato sucio", "Vendes a desconocidos por balas y medicina. La consola arde en culpa.", ammo = 10, antibiotic = 1, stress = 18, affinity = -14),
                ChoiceTemplate("Cortar la transmisión en seco", "Conservas la conciencia limpia sin ganar ni una bala.", stress = -6, noise = -6, affinity = 10)
            ),
            scope = EventScope.GRUPO
        ),
        EventCore(
            "cru_cena_miserable", EventTheme.CRUDO, "Carne Sospechosa", "Cocina",
            "{MATE} trae carne salada sin etiqueta tras vigilar los conductos de basura. Dice que es cerdo viejo en conserva, pero el olor dulce y extraño provoca arcadas.",
            listOf(
                ChoiceTemplate("Comer sin hacer preguntas", "Aguantas el estómago; te sientes sucio pero no caes de hambre.", food = 2, stress = 12, hp = -4, affinity = 4),
                ChoiceTemplate("Tirarla al fuego de inmediato", "Pierdes calorías posibles, pero evitas intoxicar al equipo.", stress = -4, energy = -2, affinity = -10, favoredRole = RoleId.COCINERO),
                ChoiceTemplate("Usarla como cebo afuera", "Atrae errantes lejos del portón principal.", noise = -10, scrap = 4, stress = 3, favoredRole = RoleId.EXPLORADOR)
            ),
            scope = EventScope.DOS_PERSONAS
        ),
        EventCore(
            "cru_boda_rota", EventTheme.CRUDO, "Anillo de Oro en el Charco", "Pasillo",
            "{MATE} encuentra un anillo de matrimonio entre ropa saqueada. Mientras otros ven un recuerdo humano, tú ves alguien dispuesto a matarse por nostalgia.",
            listOf(
                ChoiceTemplate("Devolvérselo sin burlas", "Un instante de humanidad rara que suaviza el rencor.", stress = -8, affinity = 15),
                ChoiceTemplate("Fundirlo para contacto eléctrico", "Arrancas utilidad fría del recuerdo y ganas energía.", energy = 7, scrap = 5, stress = 6, affinity = -16, favoredRole = RoleId.MECANICO),
                ChoiceTemplate("Apostarlo en ronda de guardia", "Juego cínico que te da munición y tensiona la sala.", ammo = 4, stress = 7, affinity = -10, favoredStat = StatKey.SUE)
            ),
            scope = EventScope.DOS_PERSONAS
        ),
        EventCore(
            "cru_fuga_gas", EventTheme.CRUDO, "Gas en las Literas", "Dormitorio",
            "Una válvula oxidada suelta vapor irritante mientras todos duermen. Hay tiempo justo para cerrar la llave principal o sacar primero tu mochila de equipo.",
            listOf(
                ChoiceTemplate("Cerrar la válvula sufriendo quemaduras", "Salvas el aire del grupo a costa de tu propia piel.", hp = -12, energy = 5, stress = -5, affinity = 18, favoredRole = RoleId.BOMBERO),
                ChoiceTemplate("Sacar tu equipo y gritar tarde", "Sales ileso, pero {MATE} sufre asfixia y no te lo perdona.", scrap = 6, stress = 11, affinity = -22),
                ChoiceTemplate("Improvisar máscara y sellar", "Años de maña reducen el daño al mínimo.", scrap = -4, hp = -3, barricade = 8, affinity = 8, favoredRole = RoleId.MECANICO)
            ),
            scope = EventScope.GRUPO
        ),
        EventCore(
            "cru_nota_suicida", EventTheme.CRUDO, "Carta en el Colchón", "Litera 2",
            "Encuentras una nota doblada con la letra de {MATE} despidiéndose y escondiendo un frasco de calmantes. Está a un mal día de abrir el portón desde adentro.",
            listOf(
                ChoiceTemplate("Quedarte a hablar toda la guardia", "Sacrificas descanso pero le arrancas el frasco de la mano.", hp = -5, stress = -8, calm = 1, affinity = 20),
                ChoiceTemplate("Quitarle el arma y vigilarlo", "Seguro táctico que salva la puerta pero destruye su orgullo.", ammo = 4, stress = 9, affinity = -14, favoredRole = RoleId.POLICIA),
                ChoiceTemplate("Tomar el calmante y callar", "Egoísmo puro: alivias tus nervios dejando la bomba encendida.", calm = 1, stress = -14, affinity = -24)
            ),
            scope = EventScope.DOS_PERSONAS
        ),
        EventCore(
            "cru_sombra_tuya", EventTheme.CRUDO, "Cuenta Pendiente", "Pasillo Sur",
            "Repasas tus propios bolsillos y notas la marca de una vieja deuda antes del colapso. Nadie afuera vendrá a cobrártela, pero la culpa pesa como plomo en el pecho.",
            listOf(
                ChoiceTemplate("Afilar cuchillos y seguir frío", "Convierte el remordimiento en concentración letal.", stress = -4, ammo = 3, favoredStat = StatKey.ATQ),
                ChoiceTemplate("Donar piezas al banco común", "Pagas tu culpa fortaleciendo la defensa de todos.", scrap = -4, barricade = 18, stress = -9, affinity = 10),
                ChoiceTemplate("Apretarte el cinturón y aguantar", "No gastas nada y endures tu umbral al dolor.", hp = -4, stress = -6, favoredStat = StatKey.DEF)
            ),
            scope = EventScope.SOLO
        )
    )
}
