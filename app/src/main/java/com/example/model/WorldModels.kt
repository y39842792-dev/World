package com.example.model

import androidx.compose.runtime.Immutable

@Immutable
data class SimDate(
    val year: Int = 2026,
    val month: Int = 1,
    val day: Int = 1
) {
    fun plusDays(days: Int): SimDate {
        var y = year
        var m = month
        var d = day + days
        while (d > daysInMonth(y, m)) {
            d -= daysInMonth(y, m)
            m += 1
            if (m > 12) {
                m = 1
                y += 1
            }
        }
        return SimDate(y, m, d)
    }

    fun formatShort(): String {
        val monthName = MONTH_NAMES_ES.getOrElse(month - 1) { "Ene" }
        return "$day $monthName $year"
    }

    fun toComparableInt(): Int = year * 10000 + month * 100 + day

    companion object {
        private val MONTH_NAMES_ES = listOf(
            "Ene", "Feb", "Mar", "Abr", "May", "Jun",
            "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"
        )

        fun isLeapYear(year: Int): Boolean =
            (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

        fun daysInMonth(year: Int, month: Int): Int = when (month) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> if (isLeapYear(year)) 29 else 28
            else -> 30
        }
    }
}

enum class GameSpeed(val label: String, val tickMs: Long, val daysPerTick: Int) {
    PAUSE("||", 0L, 0),
    NORMAL("1x", 500L, 1),
    FAST("2x", 260L, 1),
    ULTRA_5X("5x", 180L, 2),
    HYPER_10X("10x", 120L, 4)
}

enum class GlobalStatus(val label: String, val shortLabel: String) {
    PAZ("PAZ", "PAZ"),
    TENSION("TENSIÓN", "TENSIÓN"),
    GUERRA_MUNDIAL("GUERRA MUNDIAL", "GUERRA"),
    EXTINCION("EXTINCIÓN", "EXTINCIÓN")
}

enum class MapLens(val label: String, val shortLabel: String) {
    POLITICAL("Política", "Política"),
    DIPLOMATIC("Diplomática", "Diplom."),
    ECONOMIC("Económica (PIB)", "PIB"),
    STABILITY("Estabilidad / Pánico", "Estab."),
    ENVIRONMENTAL("Clima / Radiación", "Clima"),
    TECH("Era Tecnológica", "Tech")
}

enum class GovernmentType(val label: String) {
    DEMOCRACY("Democracia"),
    FEDERATION("Federación"),
    TECHNOCRACY("Tecnocracia"),
    AUTHORITARIAN("Régimen Autoritario"),
    SOCIALISM("República Socialista"),
    MONARCHY("Monarquía"),
    ANARCHY("Anarquía / Caos")
}

enum class Continent(val label: String) {
    NORTH_AMERICA("América del Norte"),
    LATIN_AMERICA("Latinoamérica"),
    EUROPE("Europa"),
    MIDDLE_EAST("Medio Oriente"),
    AFRICA("África"),
    ASIA_PACIFIC("Asia-Pacífico"),
    OCEANIA("Oceanía")
}

enum class StrategicResource(val label: String) {
    LITHIUM("Litio"),
    OIL("Petróleo"),
    GAS("Gas"),
    SEMICONDUCTORS("Semiconductores"),
    WATER("Agua"),
    AGRICULTURE("Agroindustria"),
    RARE_EARTHS("Tierras raras"),
    TECH("IA / Tech")
}

// ---- Plague Inc.-style Pathogen System ----

enum class PathogenType(val label: String) {
    VIRUS("Virus"),
    BACTERIA("Bacteria"),
    FUNGI("Hongo"),
    BIOWEAPON("Arma Biológica")
}

enum class PathogenSymptom(
    val label: String,
    val infBonus: Float,
    val lethBonus: Float,
    val panicBonus: Float
) {
    COUGHING("Tos y aerosoles", 14f, 2f, 5f),
    FEVER("Fiebre hemorrágica", 6f, 16f, 12f),
    NECROSIS("Necrosis celular", 8f, 24f, 18f),
    INSOMNIA("Psicosis e insomnio", 5f, 8f, 22f),
    ORGAN_FAILURE("Fallo multiorgánico", 2f, 34f, 26f),
    NEURO_HAZE("Niebla neuronal", 12f, 12f, 16f)
}

@Immutable
data class PathogenState(
    val name: String = "CX-26 Omega",
    val type: PathogenType = PathogenType.VIRUS,
    val infectivity: Float = 52f,      // 0..100
    val lethality: Float = 28f,        // 0..100
    val coldResistance: Float = 35f,   // 0..100
    val drugResistance: Float = 25f,   // 0..100
    val symptoms: Set<String> = setOf(PathogenSymptom.COUGHING.name),
    val isActive: Boolean = false
) {
    fun effectiveInfectivity(): Float {
        val sym = symptoms.mapNotNull { n -> PathogenSymptom.entries.firstOrNull { it.name == n } }
        return (infectivity + sym.sumOf { it.infBonus.toDouble() }.toFloat()).coerceIn(5f, 100f)
    }

    fun effectiveLethality(): Float {
        val sym = symptoms.mapNotNull { n -> PathogenSymptom.entries.firstOrNull { it.name == n } }
        return (lethality + sym.sumOf { it.lethBonus.toDouble() }.toFloat()).coerceIn(1f, 100f)
    }

    fun effectivePanic(): Float {
        val sym = symptoms.mapNotNull { n -> PathogenSymptom.entries.firstOrNull { it.name == n } }
        return (sym.sumOf { it.panicBonus.toDouble() }.toFloat() + lethality * 0.25f).coerceIn(0f, 100f)
    }
}

@Immutable
data class PresidentBudget(
    val health: Int = 25,
    val military: Int = 25,
    val research: Int = 25,
    val welfare: Int = 25
)

@Immutable
data class MapLayerSettings(
    val showNightLights: Boolean = true,
    val showClimateLayer: Boolean = true,
    val showCratersRadiation: Boolean = true,
    val showRoutes: Boolean = true
)

// ---- Expanded God Powers (exact 5 tabs + Ver) ----

enum class PowerCategory(val label: String, val shortLabel: String) {
    INSPECT("Inspeccionar", "Ver"),
    NATURE("Clima y Planeta", "Clima"),
    LIFE("Vida y Patógenos", "Vida"),
    SOCIETY("Política y Guerra", "Política"),
    ECONOMY("Economía y Tech", "Eco/Tech"),
    DIVINE("Intervención Divina", "Divino")
}

enum class GodPower(
    val category: PowerCategory,
    val label: String,
    val shortLabel: String,
    val description: String,
    val supportsGlobal: Boolean = true,
    val isBrushInstant: Boolean = true
) {
    // Inspect mode
    INSPECT_COUNTRY(PowerCategory.INSPECT, "Seleccionar País", "Explorar", "Toca cualquier país o isla para abrir su ficha.", false, false),

    // 1. Clima
    ICE_AGE(PowerCategory.NATURE, "Era Glacial", "Glacial", "Desploma temperatura (-3.5°C) y congela cosechas.", true),
    GLOBAL_WARMING(PowerCategory.NATURE, "Calentamiento Global", "Calentar", "Dispara calor (+2.8°C), sequía y estrés hídrico.", true),
    SOLAR_STORM(PowerCategory.NATURE, "Tormenta Solar", "Solar", "Apaga redes eléctricas y rutas aéreas/comerciales.", true),
    MEGA_DROUGHT(PowerCategory.NATURE, "Megasequía", "Sequía", "Colapsa agricultura e inicia hambruna severa.", true),
    SUPERVOLCANO(PowerCategory.NATURE, "Supervolcán", "Volcán", "Ceniza global, enfriamiento y cráter volcánico.", true),
    FLOOD(PowerCategory.NATURE, "Diluvio", "Diluvio", "Inunda ciudades costeras y paraliza el PIB.", true),
    RESTORE_ECOSYSTEM(PowerCategory.NATURE, "Restaurar Clima", "Clima OK", "Limpia ceniza, radiación y estabiliza temperatura.", true),

    // 2. Vida
    PATHOGEN_EDITOR(PowerCategory.LIFE, "Editor de Patógenos", "Patógeno", "Diseña tipo, letalidad y síntomas estilo Plague Inc.", false, false),
    BABY_BOOM(PowerCategory.LIFE, "Baby Boom", "Boom", "Acelera natalidad y rejuvenece la población.", true),
    CROP_BLIGHT(PowerCategory.LIFE, "Plaga Agrícola", "Plaga", "Destruye reservas alimentarias y provoca hambruna.", true),
    GENETIC_MUTATION(PowerCategory.LIFE, "Mutación Genética", "Mutación", "Otorga resistencia al frío, radiación y plagas.", true),
    CURE_DISEASE(PowerCategory.LIFE, "Curar / Vacuna", "Curar", "Erradica infecciones en la región o planeta.", true),
    PERFECT_HEALTH(PowerCategory.LIFE, "Salud Perfecta", "Inmune", "Inmunidad total y longevidad máxima.", true),

    // 3. Política
    COUP_DETAT(PowerCategory.SOCIETY, "Golpe de Estado", "Golpe", "Derroca al líder y dispara pánico político.", true),
    IDEOLOGICAL_REVOLUTION(PowerCategory.SOCIETY, "Revolución Ideológica", "Revoluc.", "Cambia ideología de gobierno al instante.", false),
    DIPLOMATIC_PARANOIA(PowerCategory.SOCIETY, "Paranoia Diplomática", "Paranoia", "Fuerza guerras incluso entre aliados históricos.", true),
    DIVINE_FANATICISM(PowerCategory.SOCIETY, "Fanatismo Divino", "Fanat.", "Estabilidad 100% mediante culto absoluto.", true),
    WORLD_PEACE(PowerCategory.SOCIETY, "Paz Mundial", "Paz", "Alto el fuego total y reapertura diplomática.", true),
    UNITE_ANNEX(PowerCategory.SOCIETY, "Anexionar / Unir", "Unir", "Anexiona un vecino o coloniza tierra despoblada.", false),

    // 4. Eco/Tech
    STOCK_CRASH(PowerCategory.ECONOMY, "Crisis Bursátil", "Crash", "Desploma el PIB (-50%) y dispara pánico social.", true),
    HYPERINFLATION(PowerCategory.ECONOMY, "Hiperinflación", "Inflac.", "Destruye bienestar, deuda y poder adquisitivo.", true),
    COLD_FUSION(PowerCategory.ECONOMY, "Fusión Fría", "Fusión", "Energía infinita (100%) y cero emisiones.", true),
    AI_SINGULARITY(PowerCategory.ECONOMY, "Singularidad de IA", "IA Max", "Tech 100% con riesgo de rebelión autónoma.", true),
    SPACE_PROGRAM(PowerCategory.ECONOMY, "Programa Espacial", "Espacio", "Construye arcas para evacuar si colapsa la Tierra.", true),
    ECONOMIC_BOOM(PowerCategory.ECONOMY, "Auge Económico", "Auge", "Impulsa crecimiento y estabilidad productiva.", true),

    // 5. Divino
    METEOR_STRIKE(PowerCategory.DIVINE, "Meteoro", "Meteoro", "Cráter permanente, radiación, ceniza y frío global.", true),
    MEGA_EARTHQUAKE(PowerCategory.DIVINE, "Terremoto Esc. 10", "Sismo 10", "Destruye redes, mata población y hunde el PIB.", true),
    GOLDEN_UTOPIA(PowerCategory.DIVINE, "Utopía Dorada", "Utopía", "100% comida, energía, salud y estabilidad.", true),
    RESTORE_TERRITORY(PowerCategory.DIVINE, "Restaurar Territorio", "Restaur.", "Revive el país a su estado base de 2026.", false),
    DOOMSDAY(PowerCategory.DIVINE, "Juicio Final", "Juicio", "Meteoros, pandemias, radiación y guerras totales.", true),
    DIRECT_EDITOR(PowerCategory.DIVINE, "Editor Divino", "Editar", "Ajusta manualmente estadísticas sin límites.", false, false)
}

@Immutable
data class CountryHistoryEntry(
    val date: SimDate,
    val title: String,
    val isDisaster: Boolean = false
)

@Immutable
data class CountryState(
    val id: String,
    val name: String,
    val originalName: String = name,
    val flagEmoji: String,
    val capital: String,
    val continent: Continent,
    val government: GovernmentType,
    val colorHex: Long,
    val ownerId: String = id,
    val populationMillions: Float,
    val gdpTrillions: Float,
    val gdpGrowthPct: Float,
    val publicDebtPct: Float = 60f,
    val happiness: Float = 62f,                // 0..100
    val stability: Float = 65f,                // 0..100
    val socialPanic: Float = 8f,               // 0..100
    val lifeExpectancy: Float = 74f,           // 30..120
    val militaryPower: Float = 45f,            // 0..100
    val techLevel: Float = 55f,                // 0..100
    val ecosystemHealth: Float = 60f,          // 0..100
    val carbonEmissionsMt: Float = 120f,
    val resources: List<StrategicResource> = emptyList(),
    val megastructures: List<String> = emptyList(),
    val history: List<CountryHistoryEntry> = emptyList(),
    // Strict Extinction & Zero Ghost Rules
    val isExtinct: Boolean = false,
    // 4-Segment Demographics (sum ≈ 100%)
    val childrenPct: Float = 24f,
    val workersPct: Float = 58f,
    val elderlyPct: Float = 16f,
    val militaryPct: Float = 2f,
    // Survival & Infrastructure
    val foodProduction: Float = 85f,           // 0..100
    val energyAvailable: Float = 88f,          // 0..100
    val localTempOffset: Float = 0f,           // °C offset from globalTempC
    val radiationLevel: Float = 0f,            // 0..100
    val craterCount: Int = 0,
    val geneticResistance: Float = 0f,         // 0..100 (cold, radiation, pathogen)
    val hasFamine: Boolean = false,
    val hasSpaceProgram: Boolean = false,
    val spaceEvacuatedMillions: Float = 0f,
    val infectedPct: Float = 0f,               // 0..100
    // Autonomous President AI
    val leaderName: String = "Gobierno Provisional",
    val presidentApproval: Float = 58f,        // 0..100
    val presidentBudget: PresidentBudget = PresidentBudget(),
    val bordersClosed: Boolean = false,
    // Flags
    val hasPandemic: Boolean = false,
    val isBlessed: Boolean = false,
    val hasUnrest: Boolean = false,
    val hasRecession: Boolean = false,
    val activeDisaster: String? = null,
    val babyBoomMonths: Int = 0,
    val infiniteResources: Boolean = false,
    val centerLon: Float = 0f,
    val centerLat: Float = 0f,
    val blocTag: String = "NEUTRAL",
    val hasDetailedPolygon: Boolean = false
) {
    val displayName: String
        get() = if (isExtinct) "Zona Despoblada de $originalName" else name

    val effectiveTempC: (Float) -> Float
        get() = { globalC -> globalC + localTempOffset }

    val isAtCrisis: Boolean
        get() = !isExtinct && (hasPandemic || hasFamine || hasUnrest || hasRecession || activeDisaster != null || stability < 35f || socialPanic > 55f)

    val nightLightsIntensity: Float
        get() = if (isExtinct || populationMillions <= 0f) 0f
        else ((energyAvailable / 100f) * (techLevel.coerceAtLeast(10f) / 100f) * 0.85f + 0.15f).coerceIn(0f, 1f)

    val techEraLabel: String
        get() = when {
            isExtinct -> "Deshabitado"
            techLevel < 18f -> "Era Primitiva"
            techLevel < 42f -> "Era Industrial"
            techLevel < 70f -> "Era Digital"
            techLevel < 90f -> "Era de IA"
            else -> "Singularidad"
        }

    fun withHistory(date: SimDate, entry: String, isDisaster: Boolean = false): CountryState =
        copy(history = (listOf(CountryHistoryEntry(date, entry, isDisaster)) + history).take(16))
}

@Immutable
data class ActiveConflict(
    val id: String,
    val attackerId: String,
    val defenderId: String,
    val startDate: SimDate,
    val intensity: Float = 0.75f,
    val attackerAdvantage: Float = 50f,
    val attackerCasualtiesK: Float = 0f,
    val defenderCasualtiesK: Float = 0f
)

enum class TreatyType(val label: String) {
    FREE_TRADE("Libre Comercio"),
    MILITARY_ALLIANCE("Alianza Militar")
}

@Immutable
data class Treaty(
    val id: String,
    val countryA: String,
    val countryB: String,
    val type: TreatyType,
    val signedDate: SimDate
)

enum class ArcType { TRADE, MIGRATION, MISSILE, ALLIANCE, CONTAGION, COLONIZATION }

@Immutable
data class MapArc(
    val fromId: String,
    val toId: String,
    val type: ArcType
)

enum class EffectType {
    EARTHQUAKE,
    TSUNAMI,
    VOLCANO,
    HURRICANE,
    DROUGHT,
    FLOOD,
    HEATWAVE,
    ICE_AGE,
    SOLAR_STORM,
    METEOR,
    BLESSING,
    PANDEMIC,
    WAR_FLASH,
    BOOM,
    CRASH,
    MEGASTRUCTURE
}

@Immutable
data class MapEffect(
    val id: String,
    val type: EffectType,
    val lon: Float,
    val lat: Float,
    val isGlobal: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
    val durationMs: Long = 2400L
)

enum class NewsCategory(val label: String) {
    NATURE("CLIMA"),
    LIFE("VIDA"),
    CONFLICT("CONFLICTO"),
    ECONOMY("ECONOMÍA"),
    TECH("TECH"),
    DIVINE("DIVINO"),
    DIPLOMACY("MUNDO")
}

@Immutable
data class NewsItem(
    val id: String,
    val date: SimDate,
    val category: NewsCategory,
    val message: String
)

@Immutable
data class WorldState(
    val currentDate: SimDate = SimDate(2026, 1, 1),
    val gameSpeed: GameSpeed = GameSpeed.NORMAL,
    val activeLens: MapLens = MapLens.POLITICAL,
    val activeCategory: PowerCategory = PowerCategory.NATURE,
    val activePower: GodPower = GodPower.INSPECT_COUNTRY,
    val globalScope: Boolean = false,
    val selectedCountryId: String? = "USA",
    val countries: List<CountryState> = emptyList(),
    val relations: Map<String, Float> = emptyMap(),
    val conflicts: List<ActiveConflict> = emptyList(),
    val treaties: List<Treaty> = emptyList(),
    val activeArcs: List<MapArc> = emptyList(),
    val activeEffects: List<MapEffect> = emptyList(),
    val newsLog: List<NewsItem> = emptyList(),
    // Realistic Planetary Atmosphere
    val globalTempC: Float = 15.0f,            // Habitable agricultural band: 5°C..30°C
    val ashIndex: Float = 0f,                  // 0..100 (from meteors & supervolcanoes)
    val solarStormDays: Int = 0,               // Active power-grid collapse days
    val iceAgeActive: Boolean = false,
    val globalStatus: GlobalStatus = GlobalStatus.TENSION,
    val defconLevel: Int = 4,
    val worldGdpTrillions: Float = 115f,
    val worldPopulationBillions: Float = 8.16f,
    val extinctCount: Int = 0,
    val totalEvacuatedMillions: Float = 0f,
    val totalInfectedMillions: Float = 0f,
    val activePathogen: PathogenState = PathogenState(),
    val layerSettings: MapLayerSettings = MapLayerSettings(),
    val monthsElapsed: Int = 0,
    val hasSavedGame: Boolean = false,
    val lastSavedTimestamp: Long = 0L
) {
    val globalTempAnomaly: Float
        get() = globalTempC - 13.52f

    fun relationBetween(idA: String, idB: String): Float {
        if (idA == idB) return 100f
        val a = countryById(idA)
        val b = countryById(idB)
        if (a == null || b == null || a.isExtinct || b.isExtinct) return 0f
        val override = relations[pairKey(idA, idB)]
        if (override != null) return override
        return when {
            a.blocTag == "WEST" && b.blocTag == "WEST" -> 58f
            a.blocTag == "EURASIA" && b.blocTag == "EURASIA" -> 50f
            (a.blocTag == "WEST" && b.blocTag == "EURASIA") ||
                (a.blocTag == "EURASIA" && b.blocTag == "WEST") -> -35f
            a.continent == b.continent -> 22f
            else -> 8f
        }
    }

    fun isAtWar(idA: String, idB: String): Boolean = conflicts.any {
        (it.attackerId == idA && it.defenderId == idB) ||
            (it.attackerId == idB && it.defenderId == idA)
    }

    fun conflictBetween(idA: String, idB: String): ActiveConflict? = conflicts.firstOrNull {
        (it.attackerId == idA && it.defenderId == idB) ||
            (it.attackerId == idB && it.defenderId == idA)
    }

    fun hasTreaty(idA: String, idB: String, type: TreatyType): Boolean = treaties.any {
        it.type == type && ((it.countryA == idA && it.countryB == idB) ||
            (it.countryA == idB && it.countryB == idA))
    }

    fun countryById(id: String?): CountryState? = countries.firstOrNull { it.id == id }

    companion object {
        fun pairKey(a: String, b: String): String = if (a < b) "${a}_$b" else "${b}_$a"
    }
}

@Immutable
data class GeoPoint(val lon: Float, val lat: Float)

@Immutable
data class CountryGeoData(
    val id: String,
    val center: GeoPoint,
    val polygons: List<List<GeoPoint>>,
    val tapRadiusDeg: Float = 3.5f
)
