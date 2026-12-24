package com.example.data

import kotlin.random.Random

internal enum class EventTheme {
    POSITIVA,
    NEGATIVA
}

internal enum class MonopolyBucket(
    val theme: EventTheme,
    val scope: EventScope,
    val badge: String,
    val scopeLabel: String
) {
    SOLO_BUENA(EventTheme.POSITIVA, EventScope.SOLO, "Buena Individual", "Individual · Solo tú"),
    SOLO_MALA(EventTheme.NEGATIVA, EventScope.SOLO, "Mala Individual", "Individual · Solo tú"),
    GRUPO_BUENA(EventTheme.POSITIVA, EventScope.GRUPO, "Buena Grupal", "Grupal · Todo el equipo"),
    GRUPO_MALA(EventTheme.NEGATIVA, EventScope.GRUPO, "Mala Grupal", "Grupal · Todo el equipo")
}

internal data class MonopolyOutcome(
    val id: String,
    val label: String,
    val text: String,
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
    val wound: MedicalStatus? = null
)

internal data class BucketBlueprint(
    val bucket: MonopolyBucket,
    val titlePrefixes: List<String>,
    val locations: List<String>,
    val situations: List<String>,
    val twists: List<String>,
    val outcomes: List<MonopolyOutcome>,
    val buttonLabel: String
)

internal data class EventCore(
    val key: String,
    val bucket: MonopolyBucket,
    val theme: EventTheme,
    val title: String,
    val speaker: String,
    val body: String,
    val buttonLabel: String,
    val outcome: MonopolyOutcome,
    val scope: EventScope
)

/**
 * Generador combinatorio de cartas diarias estilo Monopoly (1986).
 * 4 mazos claros: Buena Individual, Mala Individual, Buena Grupal, Mala Grupal.
 * 6 lugares × 5 situaciones × 4 giros × 5 resultados = 600 por mazo → 2,400 cartas únicas.
 */
internal object LocalEventCores {

    val SOLO_BUENA = BucketBlueprint(
        bucket = MonopolyBucket.SOLO_BUENA,
        titlePrefixes = listOf("Golpe de Suerte", "Hallazgo Personal", "Suerte de Guardia", "Caja Escondida", "Turno Afortunado", "Premio del Búnker"),
        locations = listOf(
            "Conducto Norte", "Taller Viejo", "Literas Altas",
            "Armario Sellado", "Rincón del Generador", "Escalera de Servicio"
        ),
        situations = listOf(
            "Mientras limpiabas tu sector encontraste una bolsa envuelta en hule",
            "Al revisar detrás de un panel flojo descubriste un alijo olvidado de 1986",
            "En tu ronda personal notaste una caja metálica marcada con tiza blanca",
            "Durante un descanso te topaste con un paquete oculto bajo el colchón",
            "Al mover unos tablones sueltos cayó un estuche intacto directo a tus pies"
        ),
        twists = listOf(
            "con la etiqueta todavía legible.",
            "sellado contra el polvo radiactivo.",
            "que nadie había tocado desde el apagón.",
            "y hoy te tocó quedarte con la buena noticia."
        ),
        outcomes = listOf(
            MonopolyOutcome("sb1", "Recoger botín", "Solo tú recuperas energía y ganas un botiquín extra.", med = 1, hp = 12, xp = 14),
            MonopolyOutcome("sb2", "Guardar pastillas", "Tomas un respiro y sumas pastillas de yodo.", iodine = 2, radSv = -12, xp = 12),
            MonopolyOutcome("sb3", "Asegurar munición", "Encuentras cartuchos secos y chatarra útil.", ammo = 7, scrap = 10, xp = 14),
            MonopolyOutcome("sb4", "Cobrar hallazgo", "Encuentras alimento de mascota y una ración limpia.", petFood = 2, food = 2, hp = 8, xp = 12),
            MonopolyOutcome("sb5", "Tomar medicina", "Te curas rasguños y guardas antibióticos.", antibiotic = 1, hp = 18, xp = 15)
        ),
        buttonLabel = "Cobrar recompensa personal"
    )

    val SOLO_MALA = BucketBlueprint(
        bucket = MonopolyBucket.SOLO_MALA,
        titlePrefixes = listOf("Mala Pata", "Accidente Personal", "Susto en Solitario", "Fallo de Guardia", "Golpe Inesperado", "Cobro del Búnker"),
        locations = listOf(
            "Tubería Oxidada", "Sótano Oscuro", "Rejilla Lateral",
            "Pasillo Húmedo", "Puerta Trasera", "Caja Eléctrica"
        ),
        situations = listOf(
            "En tu turno personal se rompió una pieza justo delante de ti",
            "Al caminar sin linterna pisaste metal flojo y perdiste el equilibrio",
            "Mientras vigilabas solo la escotilla te alcanzó una ráfaga de ceniza",
            "Intentando ajustar una válvula vieja recibiste un golpe seco en el brazo",
            "Al revisar un rincón cerrado saltó una alimaña asustada desde las cajas"
        ),
        twists = listOf(
            "El resto del equipo ni se entera, pero a ti te pasa factura.",
            "Te llevas todo el impacto en solitario.",
            "Por suerte no despertó a nadie más en el refugio.",
            "Tendrás que cuidarte antes de la próxima salida."
        ),
        outcomes = listOf(
            MonopolyOutcome("sm1", "Aguantar el corte", "Solo tú sufres un corte y pierdes salud.", hp = -14, wound = MedicalStatus.SANGRADO, xp = 6),
            MonopolyOutcome("sm2", "Limpiar la ceniza", "Solo tú absorbes radiación en la guardia.", hp = -6, radSv = 18, xp = 6),
            MonopolyOutcome("sm3", "Vendar el golpe", "Solo tú recibes un golpe fuerte en la pierna.", hp = -12, wound = MedicalStatus.FRACTURA, xp = 6),
            MonopolyOutcome("sm4", "Revisar mordida", "Solo tú quedas expuesto a infección leve.", hp = -10, radSv = 8, wound = MedicalStatus.INFECCION, xp = 6),
            MonopolyOutcome("sm5", "Recuperar el aliento", "Solo tú quedas mareado por un instante.", hp = -11, radSv = 10, wound = MedicalStatus.TRAUMA, xp = 6)
        ),
        buttonLabel = "Asumir el golpe"
    )

    val GRUPO_BUENA = BucketBlueprint(
        bucket = MonopolyBucket.GRUPO_BUENA,
        titlePrefixes = listOf("Buena para Todos", "Regalo del Canal 86", "Día de Abundancia", "Alianza Sólida", "Envío Comunitario", "Suerte Colectiva"),
        locations = listOf(
            "Despensa Central", "Portón Principal", "Mesa Común",
            "Canal FM-86", "Cisterna Interna", "Patio del Búnker"
        ),
        situations = listOf(
            "Entre todos descubrieron una reserva intacta que habían pasado por alto",
            "Un dron viejo cayó cerca de la escotilla con una caja para todo el refugio",
            "El turno conjunto rindió mejor de lo previsto y ahorraron materiales",
            "Una señal amiga en la radio indicó un alijo compartido junto al acceso",
            "El buen ambiente del grupo convirtió una tarde difícil en una victoria"
        ),
        twists = listOf(
            "Todo el equipo recibe el beneficio por igual.",
            "La moral sube y nadie se queda atrás.",
            "El reparto mejora el ánimo de todo el refugio.",
            "Gran jugada colectiva en plena cuarentena."
        ),
        outcomes = listOf(
            MonopolyOutcome("gb1", "Repartir víveres", "Todos recuperan salud y suman comida y agua.", food = 3, water = 3, hp = 12, affinity = 6, xp = 12),
            MonopolyOutcome("gb2", "Reforzar el portón", "Todo el grupo asegura acero para la barricada.", barricade = 28, scrap = 16, hp = 8, affinity = 5, xp = 12),
            MonopolyOutcome("gb3", "Distribuir medicina", "Todos bajan radiación y guardan yodo.", iodine = 2, radSv = -12, hp = 10, affinity = 6, xp = 14),
            MonopolyOutcome("gb4", "Compartir equipo", "Cada sobreviviente recibe +4 Munición, +14 Chatarra al taller y +1 Botiquín.", ammo = 4, scrap = 14, med = 1, affinity = 6, xp = 14),
            MonopolyOutcome("gb5", "Descanso grupal", "Noche serena: todos curan rasguños y ganan afinidad.", hp = 18, radSv = -8, petFood = 1, affinity = 10, xp = 12)
        ),
        buttonLabel = "Compartir con el grupo"
    )

    val GRUPO_MALA = BucketBlueprint(
        bucket = MonopolyBucket.GRUPO_MALA,
        titlePrefixes = listOf("Revés del Refugio", "Crisis Colectiva", "Tensión Grupal", "Fallo en Cadena", "Mala Racha", "Alerta en el Búnker"),
        locations = listOf(
            "Filtro de Aire", "Depósito de Agua", "Entrada Blindada",
            "Comedor Común", "Almacén Central", "Ventilación Alta"
        ),
        situations = listOf(
            "Una avería rápida puso en aprietos a todos los sobrevivientes al mismo tiempo",
            "Una ráfaga de polvo gris se coló por las rejillas antes de sellarlas",
            "Un descuido en el conteo dejó pérdidas en la reserva del equipo",
            "El cansancio acumulado desencadenó un contratiempo que golpea al grupo",
            "Un temblor lejano aflojó estantes y sacudió todo el sótano"
        ),
        twists = listOf(
            "El efecto golpea a todo el equipo vivo.",
            "Toca apretarse el cinturón entre todos.",
            "Nadie se libra del susto esta vez.",
            "Habrá que recuperarlo en la próxima expedición."
        ),
        outcomes = listOf(
            MonopolyOutcome("gm1", "Sellar las rejillas", "Todos absorben algo de radiación y daño leve.", hp = -6, radSv = 14, affinity = -3, xp = 6),
            MonopolyOutcome("gm2", "Descartar latas malas", "Se pierden víveres comunes y baja la afinidad.", food = -2, water = -2, affinity = -5, xp = 6),
            MonopolyOutcome("gm3", "Revisar el portón", "La barricada pierde resistencia y todos sienten el golpe.", barricade = -22, hp = -6, affinity = -2, xp = 6),
            MonopolyOutcome("gm4", "Limpiar munición", "Cada sobreviviente pierde 2 balas por humedad y se pierde chatarra.", ammo = -2, scrap = -10, affinity = -3, xp = 6),
            MonopolyOutcome("gm5", "Bajar la tensión", "El agotamiento afecta a todos y enfría al grupo.", hp = -8, radSv = 6, affinity = -8, xp = 6)
        ),
        buttonLabel = "Resistir juntos"
    )

    val BLUEPRINTS: List<BucketBlueprint> = listOf(SOLO_BUENA, SOLO_MALA, GRUPO_BUENA, GRUPO_MALA)

    fun totalPossibleCombinations(): Int = BLUEPRINTS.sumOf { bp ->
        bp.locations.size * bp.situations.size * bp.twists.size * bp.outcomes.size
    }

    fun generateCore(bucket: MonopolyBucket, recentKeys: Set<String>, random: Random): EventCore {
        val bp = BLUEPRINTS.first { it.bucket == bucket }
        // Try up to 40 random draws to avoid repeating any recent key
        repeat(40) {
            val l = random.nextInt(bp.locations.size)
            val s = random.nextInt(bp.situations.size)
            val t = random.nextInt(bp.twists.size)
            val o = random.nextInt(bp.outcomes.size)
            val key = "${bucket.name.lowercase()}_${l}_${s}_${t}_${o}"
            if (key !in recentKeys) {
                return buildFromIndices(bp, l, s, t, o, key)
            }
        }
        val l = random.nextInt(bp.locations.size)
        val s = random.nextInt(bp.situations.size)
        val t = random.nextInt(bp.twists.size)
        val o = random.nextInt(bp.outcomes.size)
        return buildFromIndices(bp, l, s, t, o, "${bucket.name.lowercase()}_${l}_${s}_${t}_${o}")
    }

    private fun buildFromIndices(
        bp: BucketBlueprint,
        l: Int,
        s: Int,
        t: Int,
        o: Int,
        key: String
    ): EventCore {
        val titlePrefix = bp.titlePrefixes[(l + s + t) % bp.titlePrefixes.size]
        val location = bp.locations[l]
        val situation = bp.situations[s]
        val twist = bp.twists[t]
        val outcome = bp.outcomes[o]
        return EventCore(
            key = key,
            bucket = bp.bucket,
            theme = bp.bucket.theme,
            title = "$titlePrefix · $location",
            speaker = location,
            body = "$situation $twist",
            buttonLabel = bp.buttonLabel,
            outcome = outcome,
            scope = bp.bucket.scope
        )
    }

    /** Backwards-compatible sample list (first 40 deterministic combinations across all 4 buckets). */
    val ALL: List<EventCore> by lazy {
        BLUEPRINTS.flatMap { bp ->
            (0 until 10).map { i ->
                val l = i % bp.locations.size
                val s = (i / 2) % bp.situations.size
                val t = i % bp.twists.size
                val o = i % bp.outcomes.size
                buildFromIndices(bp, l, s, t, o, "${bp.bucket.name.lowercase()}_${l}_${s}_${t}_${o}")
            }
        }
    }
}
