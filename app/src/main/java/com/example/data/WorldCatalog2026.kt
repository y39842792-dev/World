package com.example.data

import com.example.model.ActiveConflict
import com.example.model.ArcType
import com.example.model.Continent
import com.example.model.CountryState
import com.example.model.GlobalStatus
import com.example.model.GovernmentType
import com.example.model.MapArc
import com.example.model.NewsCategory
import com.example.model.NewsItem
import com.example.model.PresidentBudget
import com.example.model.SimDate
import com.example.model.StrategicResource
import com.example.model.Treaty
import com.example.model.TreatyType
import com.example.model.WorldState
import kotlin.math.abs

/**
 * Complete 2026 sandbox database of all 195 sovereign countries
 * (193 UN member states + Holy See + State of Palestine).
 * Zero locks, zero costs, omnipotent sandbox ready from second 1.
 */
object WorldCatalog2026 {

    private val REAL_LEADERS = mapOf(
        "USA" to "Gobierno Federal EE. UU.",
        "CHN" to "Consejo de Estado Central",
        "RUS" to "Presidencia de la Federación",
        "MEX" to "Presidencia Constitucional",
        "BRA" to "Presidencia Federal",
        "ARG" to "Casa Rosada",
        "FRA" to "Palacio del Elíseo",
        "DEU" to "Cancillería Federal",
        "GBR" to "Gobierno de Su Majestad",
        "JPN" to "Dieta Imperial",
        "IND" to "Gobierno de la Unión",
        "ESP" to "Palacio de la Moncloa",
        "ITA" to "Palacio Chigi",
        "CAN" to "Parlamento Federal",
        "AUS" to "Parlamento de Canberra",
        "KOR" to "Casa Azul",
        "UKR" to "Rada Suprema",
        "IRN" to "Consejo Supremo",
        "SAU" to "Casa Real Saudita",
        "EGY" to "Presidencia del Nilo",
        "ZAF" to "Edificios de la Unión",
        "NGA" to "Presidencia de Abuya",
        "TUR" to "Presidencia de Ankara",
        "IDN" to "Palacio Merdeka",
        "VAT" to "Santa Sede"
    )

    private val SURNAMES_BY_CONT = mapOf(
        Continent.NORTH_AMERICA to listOf("Carter", "Miller", "Tremblay", "Vargas", "Brooks", "Gómez"),
        Continent.LATIN_AMERICA to listOf("Mendoza", "Silva", "Rojas", "Salazar", "Morales", "Castillo", "Ríos"),
        Continent.EUROPE to listOf("Lindqvist", "Bauer", "Rossi", "Moreau", "Kowalski", "Novak", "Hansen"),
        Continent.MIDDLE_EAST to listOf("Al-Mansoor", "Haddad", "Farouk", "Rahimi", "Karimi", "Al-Rashid"),
        Continent.AFRICA to listOf("Mensah", "Diallo", "Okafor", "Mwangi", "Ndiaye", "Toure", "Banda"),
        Continent.ASIA_PACIFIC to listOf("Sato", "Tanaka", "Nguyen", "Singh", "Park", "Rahman", "Lee"),
        Continent.OCEANIA to listOf("Tui", "Wati", "Clarke", "Tevita", "Koro", "Williams")
    )

    private fun leaderFor(id: String, cont: Continent, gov: GovernmentType): String {
        REAL_LEADERS[id]?.let { return it }
        val pool = SURNAMES_BY_CONT[cont] ?: listOf("Arias")
        val surname = pool[abs(id.hashCode()) % pool.size]
        val title = when (gov) {
            GovernmentType.MONARCHY -> "Monarca"
            GovernmentType.AUTHORITARIAN -> "Líder"
            GovernmentType.TECHNOCRACY -> "Director"
            GovernmentType.SOCIALISM -> "Sec. Gral."
            GovernmentType.ANARCHY -> "Facciones"
            else -> "Pres."
        }
        return if (gov == GovernmentType.ANARCHY) "Consejo de Facciones" else "$title $surname"
    }

    private fun n(
        id: String,
        name: String,
        flag: String,
        capital: String,
        cont: Continent,
        gov: GovernmentType,
        lon: Float,
        lat: Float,
        popM: Float,
        gdpT: Float,
        lifeExp: Float = 73f,
        tech: Float = 52f,
        mil: Float = 38f,
        eco: Float = 58f,
        stab: Float = 64f,
        happy: Float = 60f,
        growth: Float = 2.4f,
        bloc: String = "NEUTRAL",
        color: Long? = null,
        res: List<StrategicResource> = listOf(StrategicResource.AGRICULTURE)
    ): CountryState {
        val polyGeo = WorldMapPolygons.countriesGeo[id]
        val defaultColor = color ?: when (cont) {
            Continent.NORTH_AMERICA -> 0xFF2E6DA8
            Continent.LATIN_AMERICA -> 0xFF248C68
            Continent.EUROPE -> 0xFF3E6599
            Continent.MIDDLE_EAST -> 0xFF94653E
            Continent.AFRICA -> 0xFF457D58
            Continent.ASIA_PACIFIC -> 0xFF8E4D52
            Continent.OCEANIA -> 0xFF2E858C
        }
        val useLon = polyGeo?.center?.lon ?: lon
        val useLat = polyGeo?.center?.lat ?: lat
        // Deterministic latitude-based thermal offset relative to 15.0°C global baseline
        val localOffset = (12.5f - (abs(useLat) * 0.36f)).coerceIn(-16f, 13f)
        // Demographics calibrated by life expectancy & continent
        val youngBase = ((86f - lifeExp) * 0.85f).coerceIn(14f, 44f)
        val oldBase = ((lifeExp - 55f) * 0.62f).coerceIn(4f, 29f)
        val milBase = (mil / 25f).coerceIn(0.6f, 4.5f)
        val workBase = (100f - youngBase - oldBase - milBase).coerceIn(38f, 70f)
        val budget = when (gov) {
            GovernmentType.AUTHORITARIAN -> PresidentBudget(health = 18, military = 42, research = 18, welfare = 22)
            GovernmentType.TECHNOCRACY -> PresidentBudget(health = 24, military = 18, research = 38, welfare = 20)
            GovernmentType.DEMOCRACY, GovernmentType.FEDERATION -> PresidentBudget(health = 28, military = 20, research = 24, welfare = 28)
            GovernmentType.SOCIALISM -> PresidentBudget(health = 30, military = 24, research = 18, welfare = 28)
            GovernmentType.ANARCHY -> PresidentBudget(health = 10, military = 60, research = 5, welfare = 25)
            GovernmentType.MONARCHY -> PresidentBudget(health = 24, military = 28, research = 22, welfare = 26)
        }
        val foodInit = (65f + (if (StrategicResource.AGRICULTURE in res) 25f else 0f) + eco * 0.2f).coerceIn(45f, 100f)
        val energyInit = (58f + tech * 0.35f + (if (StrategicResource.OIL in res || StrategicResource.GAS in res) 18f else 0f)).coerceIn(35f, 100f)

        return CountryState(
            id = id,
            name = name,
            originalName = name,
            flagEmoji = flag,
            capital = capital,
            continent = cont,
            government = gov,
            colorHex = defaultColor,
            ownerId = id,
            populationMillions = popM,
            gdpTrillions = gdpT,
            gdpGrowthPct = growth,
            publicDebtPct = if (gdpT > 1f) 78f else 54f,
            happiness = happy,
            stability = stab,
            socialPanic = (100f - stab).coerceIn(0f, 65f) * 0.32f,
            lifeExpectancy = lifeExp,
            militaryPower = mil,
            techLevel = tech,
            ecosystemHealth = eco,
            carbonEmissionsMt = (gdpT * 145f + popM * 0.9f).coerceAtLeast(1.5f),
            resources = res,
            childrenPct = youngBase,
            workersPct = workBase,
            elderlyPct = oldBase,
            militaryPct = milBase,
            foodProduction = foodInit,
            energyAvailable = energyInit,
            localTempOffset = localOffset,
            leaderName = leaderFor(id, cont, gov),
            presidentApproval = stab.coerceIn(22f, 88f),
            presidentBudget = budget,
            centerLon = useLon,
            centerLat = useLat,
            blocTag = bloc,
            hasDetailedPolygon = polyGeo != null
        )
    }

    fun initialCountries(): List<CountryState> = listOf(
        // ==================== AMÉRICA DEL NORTE (3) ====================
        n("USA", "Estados Unidos", "🇺🇸", "Washington D. C.", Continent.NORTH_AMERICA, GovernmentType.FEDERATION, -98f, 39f, 338f, 29.8f, 79f, 96f, 98f, 52f, 70f, 64f, 2.2f, "WEST", 0xFF2863A8, listOf(StrategicResource.TECH, StrategicResource.OIL, StrategicResource.GAS, StrategicResource.AGRICULTURE)),
        n("CAN", "Canadá", "🇨🇦", "Ottawa", Continent.NORTH_AMERICA, GovernmentType.FEDERATION, -106f, 56f, 41f, 2.3f, 83f, 82f, 52f, 76f, 84f, 76f, 1.9f, "WEST", 0xFF3976B5, listOf(StrategicResource.WATER, StrategicResource.OIL, StrategicResource.RARE_EARTHS)),
        n("MEX", "México", "🇲🇽", "Ciudad de México", Continent.NORTH_AMERICA, GovernmentType.FEDERATION, -102f, 23f, 131f, 1.9f, 75f, 58f, 40f, 55f, 58f, 62f, 2.4f, "NEUTRAL", 0xFF24856B, listOf(StrategicResource.OIL, StrategicResource.LITHIUM, StrategicResource.AGRICULTURE)),

        // ==================== LATINOAMÉRICA Y CARIBE (32) ====================
        // Sudamérica (12)
        n("ARG", "Argentina", "🇦🇷", "Buenos Aires", Continent.LATIN_AMERICA, GovernmentType.FEDERATION, -64f, -35f, 47f, 0.72f, 77f, 60f, 35f, 64f, 54f, 56f, 2.8f, "NEUTRAL", 0xFF2D8AB8, listOf(StrategicResource.LITHIUM, StrategicResource.AGRICULTURE, StrategicResource.GAS)),
        n("BOL", "Bolivia", "🇧🇴", "Sucre / La Paz", Continent.LATIN_AMERICA, GovernmentType.SOCIALISM, -64.5f, -16.5f, 12.5f, 0.05f, 69f, 42f, 24f, 68f, 50f, 54f, 2.3f, "NEUTRAL", res = listOf(StrategicResource.LITHIUM, StrategicResource.GAS)),
        n("BRA", "Brasil", "🇧🇷", "Brasilia", Continent.LATIN_AMERICA, GovernmentType.FEDERATION, -52f, -12f, 217f, 2.4f, 76f, 64f, 56f, 78f, 64f, 64f, 2.5f, "NEUTRAL", 0xFF1F9A66, listOf(StrategicResource.WATER, StrategicResource.AGRICULTURE, StrategicResource.OIL, StrategicResource.RARE_EARTHS)),
        n("CHL", "Chile", "🇨🇱", "Santiago", Continent.LATIN_AMERICA, GovernmentType.DEMOCRACY, -71f, -36f, 20f, 0.37f, 81f, 68f, 38f, 71f, 72f, 66f, 2.5f, "WEST", 0xFF3E6BA3, listOf(StrategicResource.LITHIUM, StrategicResource.RARE_EARTHS)),
        n("COL", "Colombia", "🇨🇴", "Bogotá", Continent.LATIN_AMERICA, GovernmentType.DEMOCRACY, -73.5f, 4f, 53f, 0.42f, 77f, 52f, 42f, 72f, 56f, 60f, 2.6f, "WEST", 0xFF2E7D87, listOf(StrategicResource.OIL, StrategicResource.WATER, StrategicResource.AGRICULTURE)),
        n("ECU", "Ecuador", "🇪🇨", "Quito", Continent.LATIN_AMERICA, GovernmentType.DEMOCRACY, -78.2f, -1.5f, 18.5f, 0.12f, 77f, 48f, 28f, 68f, 48f, 56f, 2.1f, "NEUTRAL", res = listOf(StrategicResource.OIL, StrategicResource.AGRICULTURE)),
        n("GUY", "Guyana", "🇬🇾", "Georgetown", Continent.LATIN_AMERICA, GovernmentType.DEMOCRACY, -59f, 5f, 0.8f, 0.02f, 70f, 44f, 16f, 82f, 68f, 62f, 8.5f, "WEST", res = listOf(StrategicResource.OIL, StrategicResource.WATER)),
        n("PRY", "Paraguay", "🇵🇾", "Asunción", Continent.LATIN_AMERICA, GovernmentType.DEMOCRACY, -58.4f, -23.4f, 7.0f, 0.05f, 74f, 46f, 22f, 74f, 62f, 60f, 3.6f, "NEUTRAL", res = listOf(StrategicResource.WATER, StrategicResource.AGRICULTURE)),
        n("PER", "Perú", "🇵🇪", "Lima", Continent.LATIN_AMERICA, GovernmentType.DEMOCRACY, -75f, -10f, 34.5f, 0.29f, 77f, 50f, 32f, 66f, 52f, 56f, 2.9f, "NEUTRAL", 0xFF9C4B52, listOf(StrategicResource.RARE_EARTHS, StrategicResource.LITHIUM, StrategicResource.WATER)),
        n("SUR", "Surinam", "🇸🇷", "Paramaribo", Continent.LATIN_AMERICA, GovernmentType.DEMOCRACY, -56f, 4f, 0.6f, 0.005f, 72f, 40f, 12f, 88f, 64f, 58f, 3.0f, "NEUTRAL", res = listOf(StrategicResource.OIL, StrategicResource.WATER)),
        n("URY", "Uruguay", "🇺🇾", "Montevideo", Continent.LATIN_AMERICA, GovernmentType.DEMOCRACY, -56f, -32.8f, 3.5f, 0.08f, 78f, 66f, 24f, 86f, 82f, 74f, 2.6f, "WEST", res = listOf(StrategicResource.AGRICULTURE, StrategicResource.WATER)),
        n("VEN", "Venezuela", "🇻🇪", "Caracas", Continent.LATIN_AMERICA, GovernmentType.AUTHORITARIAN, -66f, 7f, 29f, 0.12f, 71f, 36f, 36f, 54f, 36f, 34f, 0.4f, "EURASIA", 0xFF8C3B4B, listOf(StrategicResource.OIL, StrategicResource.GAS)),
        // Centroamérica (7)
        n("BLZ", "Belice", "🇧🇿", "Belmopán", Continent.LATIN_AMERICA, GovernmentType.DEMOCRACY, -88.7f, 17.2f, 0.42f, 0.004f, 74f, 42f, 12f, 76f, 66f, 62f, 2.8f, "NEUTRAL"),
        n("CRI", "Costa Rica", "🇨🇷", "San José", Continent.LATIN_AMERICA, GovernmentType.DEMOCRACY, -84.1f, 9.9f, 5.3f, 0.09f, 81f, 64f, 10f, 92f, 80f, 75f, 3.5f, "WEST", res = listOf(StrategicResource.WATER, StrategicResource.AGRICULTURE)),
        n("SLV", "El Salvador", "🇸🇻", "San Salvador", Continent.LATIN_AMERICA, GovernmentType.AUTHORITARIAN, -88.9f, 13.7f, 6.4f, 0.04f, 73f, 50f, 24f, 60f, 68f, 64f, 2.9f, "NEUTRAL"),
        n("GTM", "Guatemala", "🇬🇹", "Ciudad de Guatemala", Continent.LATIN_AMERICA, GovernmentType.DEMOCRACY, -90.5f, 15.5f, 18.4f, 0.11f, 72f, 42f, 20f, 62f, 54f, 58f, 3.3f, "WEST"),
        n("HND", "Honduras", "🇭🇳", "Tegucigalpa", Continent.LATIN_AMERICA, GovernmentType.DEMOCRACY, -86.6f, 14.8f, 10.8f, 0.04f, 73f, 39f, 18f, 61f, 48f, 54f, 3.1f, "NEUTRAL"),
        n("NIC", "Nicaragua", "🇳🇮", "Managua", Continent.LATIN_AMERICA, GovernmentType.AUTHORITARIAN, -85.2f, 12.8f, 7.1f, 0.02f, 74f, 36f, 22f, 64f, 48f, 50f, 2.7f, "EURASIA"),
        n("PAN", "Panamá", "🇵🇦", "Ciudad de Panamá", Continent.LATIN_AMERICA, GovernmentType.DEMOCRACY, -80.1f, 8.6f, 4.5f, 0.09f, 78f, 60f, 12f, 70f, 70f, 68f, 3.6f, "WEST"),
        // Caribe (13)
        n("ATG", "Antigua y Barbuda", "🇦🇬", "Saint John", Continent.LATIN_AMERICA, GovernmentType.DEMOCRACY, -61.8f, 17.1f, 0.1f, 0.002f, 79f, 54f, 8f, 72f, 78f, 70f, 3.2f, "NEUTRAL"),
        n("BHS", "Bahamas", "🇧🇸", "Nasáu", Continent.LATIN_AMERICA, GovernmentType.DEMOCRACY, -77.3f, 25f, 0.42f, 0.015f, 75f, 58f, 10f, 70f, 76f, 69f, 2.8f, "WEST"),
        n("BRB", "Barbados", "🇧🇧", "Bridgetown", Continent.LATIN_AMERICA, GovernmentType.DEMOCRACY, -59.5f, 13.2f, 0.28f, 0.007f, 77f, 58f, 8f, 72f, 80f, 71f, 2.6f, "WEST"),
        n("CUB", "Cuba", "🇨🇺", "La Habana", Continent.LATIN_AMERICA, GovernmentType.SOCIALISM, -79f, 21.8f, 11f, 0.11f, 78f, 42f, 26f, 52f, 46f, 40f, -0.5f, "EURASIA", 0xFF7D455A),
        n("DMA", "Dominica", "🇩🇲", "Roseau", Continent.LATIN_AMERICA, GovernmentType.DEMOCRACY, -61.4f, 15.4f, 0.07f, 0.001f, 77f, 46f, 6f, 86f, 74f, 68f, 2.5f, "NEUTRAL"),
        n("DOM", "República Dominicana", "🇩🇴", "Santo Domingo", Continent.LATIN_AMERICA, GovernmentType.DEMOCRACY, -70.2f, 18.8f, 11.4f, 0.13f, 75f, 52f, 22f, 62f, 68f, 66f, 4.6f, "WEST"),
        n("GRD", "Granada", "🇬🇩", "Saint George", Continent.LATIN_AMERICA, GovernmentType.DEMOCRACY, -61.7f, 12.1f, 0.13f, 0.002f, 75f, 48f, 6f, 78f, 75f, 68f, 3.1f, "NEUTRAL"),
        n("HTI", "Haití", "🇭🇹", "Puerto Príncipe", Continent.LATIN_AMERICA, GovernmentType.ANARCHY, -72.3f, 19f, 11.9f, 0.02f, 64f, 22f, 12f, 38f, 20f, 26f, -1.8f, "NEUTRAL"),
        n("JAM", "Jamaica", "🇯🇲", "Kingston", Continent.LATIN_AMERICA, GovernmentType.DEMOCRACY, -77.3f, 18.1f, 2.8f, 0.02f, 74f, 50f, 14f, 66f, 64f, 62f, 2.1f, "WEST"),
        n("KNA", "San Cristóbal y Nieves", "🇰🇳", "Basseterre", Continent.LATIN_AMERICA, GovernmentType.DEMOCRACY, -62.7f, 17.3f, 0.05f, 0.001f, 76f, 52f, 6f, 72f, 79f, 70f, 2.8f, "NEUTRAL"),
        n("LCA", "Santa Lucía", "🇱🇨", "Castries", Continent.LATIN_AMERICA, GovernmentType.DEMOCRACY, -61f, 13.9f, 0.18f, 0.003f, 76f, 48f, 6f, 74f, 76f, 68f, 2.7f, "NEUTRAL"),
        n("VCT", "San Vicente y Granadinas", "🇻🇨", "Kingstown", Continent.LATIN_AMERICA, GovernmentType.DEMOCRACY, -61.2f, 13.2f, 0.1f, 0.001f, 75f, 46f, 6f, 76f, 74f, 67f, 2.5f, "NEUTRAL"),
        n("TTO", "Trinidad y Tobago", "🇹🇹", "Puerto España", Continent.LATIN_AMERICA, GovernmentType.DEMOCRACY, -61.2f, 10.6f, 1.5f, 0.03f, 75f, 54f, 16f, 58f, 66f, 63f, 2.1f, "NEUTRAL", res = listOf(StrategicResource.GAS, StrategicResource.OIL)),

        // ==================== EUROPA (45) ====================
        n("ALB", "Albania", "🇦🇱", "Tirana", Continent.EUROPE, GovernmentType.DEMOCRACY, 20f, 41.2f, 2.7f, 0.026f, 78f, 56f, 22f, 68f, 66f, 60f, 3.4f, "WEST"),
        n("AND", "Andorra", "🇦🇩", "Andorra la Vieja", Continent.EUROPE, GovernmentType.MONARCHY, 1.5f, 42.5f, 0.08f, 0.004f, 84f, 74f, 5f, 86f, 92f, 82f, 2.2f, "WEST"),
        n("AUT", "Austria", "🇦🇹", "Viena", Continent.EUROPE, GovernmentType.FEDERATION, 14.5f, 47.6f, 9.2f, 0.54f, 82f, 80f, 36f, 78f, 86f, 78f, 1.4f, "WEST"),
        n("BLR", "Bielorrusia", "🇧🇾", "Minsk", Continent.EUROPE, GovernmentType.AUTHORITARIAN, 27.9f, 53.7f, 9.1f, 0.07f, 73f, 58f, 48f, 54f, 58f, 46f, 1.2f, "EURASIA"),
        n("BEL", "Bélgica", "🇧🇪", "Bruselas", Continent.EUROPE, GovernmentType.FEDERATION, 4.5f, 50.6f, 11.8f, 0.67f, 82f, 82f, 42f, 68f, 78f, 74f, 1.5f, "WEST"),
        n("BIH", "Bosnia y Herzegovina", "🇧🇦", "Sarajevo", Continent.EUROPE, GovernmentType.FEDERATION, 17.7f, 43.9f, 3.2f, 0.03f, 77f, 52f, 24f, 60f, 52f, 54f, 2.6f, "NEUTRAL"),
        n("BGR", "Bulgaria", "🇧🇬", "Sofía", Continent.EUROPE, GovernmentType.DEMOCRACY, 25.5f, 42.7f, 6.4f, 0.11f, 75f, 62f, 36f, 58f, 68f, 60f, 2.5f, "WEST"),
        n("HRV", "Croacia", "🇭🇷", "Zagreb", Continent.EUROPE, GovernmentType.DEMOCRACY, 15.6f, 45.1f, 3.9f, 0.09f, 79f, 68f, 34f, 72f, 76f, 68f, 3.1f, "WEST"),
        n("CYP", "Chipre", "🇨🇾", "Nicosia", Continent.EUROPE, GovernmentType.DEMOCRACY, 33.4f, 35.1f, 1.3f, 0.035f, 82f, 70f, 28f, 68f, 76f, 70f, 2.9f, "WEST"),
        n("CZE", "Chequia", "🇨🇿", "Praga", Continent.EUROPE, GovernmentType.DEMOCRACY, 15.5f, 49.8f, 10.9f, 0.35f, 80f, 78f, 42f, 66f, 82f, 74f, 2.1f, "WEST"),
        n("DNK", "Dinamarca", "🇩🇰", "Copenhague", Continent.EUROPE, GovernmentType.MONARCHY, 9.5f, 56.2f, 6.0f, 0.43f, 82f, 88f, 44f, 88f, 92f, 85f, 2.0f, "WEST", res = listOf(StrategicResource.TECH, StrategicResource.AGRICULTURE)),
        n("EST", "Estonia", "🇪🇪", "Tallin", Continent.EUROPE, GovernmentType.TECHNOCRACY, 25f, 58.6f, 1.4f, 0.045f, 79f, 90f, 38f, 74f, 84f, 75f, 2.3f, "WEST", res = listOf(StrategicResource.TECH)),
        n("FIN", "Finlandia", "🇫🇮", "Helsinki", Continent.EUROPE, GovernmentType.DEMOCRACY, 25.7f, 62.9f, 5.6f, 0.32f, 82f, 89f, 48f, 89f, 91f, 86f, 1.5f, "WEST", res = listOf(StrategicResource.TECH, StrategicResource.WATER)),
        n("FRA", "Francia", "🇫🇷", "París", Continent.EUROPE, GovernmentType.DEMOCRACY, 2.5f, 46.5f, 66f, 3.2f, 83f, 86f, 76f, 82f, 71f, 66f, 1.3f, "WEST", 0xFF305C9E, listOf(StrategicResource.TECH, StrategicResource.AGRICULTURE)),
        n("DEU", "Alemania", "🇩🇪", "Berlín", Continent.EUROPE, GovernmentType.FEDERATION, 10.5f, 51f, 84f, 4.7f, 81f, 88f, 64f, 72f, 79f, 71f, 0.9f, "WEST", 0xFF476985, listOf(StrategicResource.TECH, StrategicResource.SEMICONDUCTORS)),
        n("GRC", "Grecia", "🇬🇷", "Atenas", Continent.EUROPE, GovernmentType.DEMOCRACY, 22f, 39f, 10.4f, 0.26f, 81f, 64f, 44f, 62f, 69f, 60f, 2.2f, "WEST", 0xFF3E7A9C),
        n("HUN", "Hungría", "🇭🇺", "Budapest", Continent.EUROPE, GovernmentType.AUTHORITARIAN, 19.5f, 47.2f, 9.6f, 0.23f, 77f, 68f, 36f, 62f, 66f, 58f, 2.2f, "NEUTRAL"),
        n("ISL", "Islandia", "🇮🇸", "Reikiavik", Continent.EUROPE, GovernmentType.DEMOCRACY, -19f, 64.9f, 0.4f, 0.034f, 83f, 84f, 10f, 96f, 95f, 86f, 2.1f, "WEST", res = listOf(StrategicResource.WATER)),
        n("IRL", "Irlanda", "🇮🇪", "Dublín", Continent.EUROPE, GovernmentType.DEMOCRACY, -8f, 53.3f, 5.4f, 0.57f, 83f, 86f, 26f, 74f, 88f, 80f, 3.2f, "WEST", res = listOf(StrategicResource.TECH)),
        n("ITA", "Italia", "🇮🇹", "Roma", Continent.EUROPE, GovernmentType.DEMOCRACY, 12.5f, 42.5f, 59f, 2.4f, 84f, 76f, 58f, 64f, 69f, 64f, 1.0f, "WEST", 0xFF3E7D5E, listOf(StrategicResource.AGRICULTURE, StrategicResource.TECH)),
        n("LVA", "Letonia", "🇱🇻", "Riga", Continent.EUROPE, GovernmentType.DEMOCRACY, 24.6f, 56.9f, 1.9f, 0.047f, 76f, 72f, 32f, 74f, 78f, 68f, 2.0f, "WEST"),
        n("LIE", "Liechtenstein", "🇱🇮", "Vaduz", Continent.EUROPE, GovernmentType.MONARCHY, 9.5f, 47.2f, 0.04f, 0.008f, 84f, 82f, 4f, 84f, 94f, 83f, 1.8f, "WEST"),
        n("LTU", "Lituania", "🇱🇹", "Vilna", Continent.EUROPE, GovernmentType.DEMOCRACY, 23.9f, 55.2f, 2.9f, 0.085f, 77f, 75f, 36f, 72f, 80f, 70f, 2.4f, "WEST"),
        n("LUX", "Luxemburgo", "🇱🇺", "Luxemburgo", Continent.EUROPE, GovernmentType.MONARCHY, 6.1f, 49.8f, 0.67f, 0.09f, 83f, 84f, 18f, 74f, 92f, 82f, 2.2f, "WEST", res = listOf(StrategicResource.TECH)),
        n("MLT", "Malta", "🇲🇹", "La Valeta", Continent.EUROPE, GovernmentType.DEMOCRACY, 14.4f, 35.9f, 0.55f, 0.023f, 83f, 72f, 14f, 64f, 80f, 72f, 3.6f, "WEST"),
        n("MDA", "Moldavia", "🇲🇩", "Chisináu", Continent.EUROPE, GovernmentType.DEMOCRACY, 28.8f, 47f, 2.5f, 0.018f, 72f, 48f, 18f, 58f, 52f, 52f, 2.1f, "WEST"),
        n("MCO", "Mónaco", "🇲🇨", "Mónaco", Continent.EUROPE, GovernmentType.MONARCHY, 7.4f, 43.7f, 0.04f, 0.009f, 86f, 84f, 6f, 72f, 95f, 84f, 2.0f, "WEST"),
        n("MNE", "Montenegro", "🇲🇪", "Podgorica", Continent.EUROPE, GovernmentType.DEMOCRACY, 19.3f, 42.7f, 0.62f, 0.008f, 77f, 54f, 18f, 74f, 68f, 62f, 3.0f, "WEST"),
        n("NLD", "Países Bajos", "🇳🇱", "Ámsterdam", Continent.EUROPE, GovernmentType.MONARCHY, 5.3f, 52.1f, 18f, 1.2f, 82f, 90f, 48f, 72f, 86f, 82f, 1.6f, "WEST", res = listOf(StrategicResource.SEMICONDUCTORS, StrategicResource.TECH, StrategicResource.AGRICULTURE)),
        n("MKD", "Macedonia del Norte", "🇲🇰", "Skopie", Continent.EUROPE, GovernmentType.DEMOCRACY, 21.7f, 41.6f, 1.8f, 0.016f, 76f, 52f, 20f, 62f, 62f, 58f, 2.4f, "WEST"),
        n("NOR", "Noruega", "🇳🇴", "Oslo", Continent.EUROPE, GovernmentType.MONARCHY, 8.5f, 61.5f, 5.6f, 0.52f, 83f, 87f, 46f, 94f, 93f, 85f, 1.6f, "WEST", res = listOf(StrategicResource.OIL, StrategicResource.GAS, StrategicResource.WATER)),
        n("POL", "Polonia", "🇵🇱", "Varsovia", Continent.EUROPE, GovernmentType.DEMOCRACY, 19.2f, 52f, 38f, 0.91f, 78f, 72f, 62f, 56f, 74f, 66f, 3.1f, "WEST", 0xFF8C4C68),
        n("PRT", "Portugal", "🇵🇹", "Lisboa", Continent.EUROPE, GovernmentType.DEMOCRACY, -8.2f, 39.4f, 10.6f, 0.30f, 82f, 72f, 34f, 76f, 82f, 72f, 2.1f, "WEST"),
        n("ROU", "Rumanía", "🇷🇴", "Bucarest", Continent.EUROPE, GovernmentType.DEMOCRACY, 25f, 45.9f, 19f, 0.39f, 76f, 68f, 44f, 62f, 70f, 62f, 2.8f, "WEST"),
        n("RUS", "Rusia", "🇷🇺", "Moscú", Continent.EUROPE, GovernmentType.AUTHORITARIAN, 88f, 62f, 143f, 2.1f, 73f, 78f, 88f, 44f, 61f, 49f, 1.1f, "EURASIA", 0xFF7D3A45, listOf(StrategicResource.OIL, StrategicResource.GAS, StrategicResource.RARE_EARTHS, StrategicResource.AGRICULTURE)),
        n("SMR", "San Marino", "🇸🇲", "San Marino", Continent.EUROPE, GovernmentType.DEMOCRACY, 12.5f, 43.9f, 0.03f, 0.002f, 84f, 72f, 4f, 78f, 92f, 80f, 1.6f, "WEST"),
        n("SRB", "Serbia", "🇷🇸", "Belgrado", Continent.EUROPE, GovernmentType.DEMOCRACY, 20.9f, 44.1f, 6.6f, 0.085f, 76f, 62f, 38f, 56f, 60f, 56f, 3.2f, "EURASIA"),
        n("SVK", "Eslovaquia", "🇸🇰", "Bratislava", Continent.EUROPE, GovernmentType.DEMOCRACY, 19.7f, 48.7f, 5.4f, 0.14f, 78f, 68f, 32f, 64f, 72f, 64f, 2.2f, "WEST"),
        n("SVN", "Eslovenia", "🇸🇮", "Liubliana", Continent.EUROPE, GovernmentType.DEMOCRACY, 14.8f, 46.1f, 2.1f, 0.075f, 82f, 76f, 28f, 78f, 82f, 74f, 2.2f, "WEST"),
        n("ESP", "España", "🇪🇸", "Madrid", Continent.EUROPE, GovernmentType.MONARCHY, -3.5f, 40f, 49f, 1.8f, 84f, 75f, 50f, 72f, 76f, 70f, 2.3f, "WEST", 0xFFA66B33, listOf(StrategicResource.AGRICULTURE, StrategicResource.WATER)),
        n("SWE", "Suecia", "🇸🇪", "Estocolmo", Continent.EUROPE, GovernmentType.MONARCHY, 16.5f, 62.5f, 10.6f, 0.65f, 83f, 90f, 46f, 92f, 89f, 82f, 2.0f, "WEST", 0xFF2D769E, listOf(StrategicResource.RARE_EARTHS, StrategicResource.TECH, StrategicResource.WATER)),
        n("CHE", "Suiza", "🇨🇭", "Berna", Continent.EUROPE, GovernmentType.FEDERATION, 8.2f, 46.8f, 8.9f, 0.94f, 84f, 94f, 42f, 90f, 95f, 87f, 1.6f, "NEUTRAL", res = listOf(StrategicResource.TECH, StrategicResource.WATER)),
        n("UKR", "Ucrania", "🇺🇦", "Kiev", Continent.EUROPE, GovernmentType.DEMOCRACY, 31.5f, 49f, 36f, 0.20f, 72f, 68f, 68f, 46f, 48f, 44f, -1.2f, "WEST", 0xFF3D739C, listOf(StrategicResource.AGRICULTURE, StrategicResource.LITHIUM)),
        n("GBR", "Reino Unido", "🇬🇧", "Londres", Continent.EUROPE, GovernmentType.MONARCHY, -2.5f, 54f, 69f, 3.6f, 81f, 86f, 72f, 70f, 75f, 67f, 1.5f, "WEST", 0xFF3A5F9E, listOf(StrategicResource.TECH, StrategicResource.GAS)),
        n("VAT", "Ciudad del Vaticano", "🇻🇦", "Ciudad del Vaticano", Continent.EUROPE, GovernmentType.MONARCHY, 12.45f, 41.9f, 0.001f, 0.001f, 85f, 60f, 5f, 80f, 96f, 84f, 0.5f, "NEUTRAL"),

        // ==================== ÁFRICA (54) ====================
        n("DZA", "Argelia", "🇩🇿", "Argel", Continent.AFRICA, GovernmentType.AUTHORITARIAN, 2.6f, 28f, 47f, 0.26f, 77f, 48f, 58f, 48f, 58f, 52f, 2.8f, "NEUTRAL", res = listOf(StrategicResource.GAS, StrategicResource.OIL)),
        n("AGO", "Angola", "🇦🇴", "Luanda", Continent.AFRICA, GovernmentType.AUTHORITARIAN, 17.5f, -12.3f, 38f, 0.11f, 64f, 36f, 42f, 58f, 48f, 46f, 2.9f, "NEUTRAL", res = listOf(StrategicResource.OIL)),
        n("BEN", "Benín", "🇧🇯", "Porto-Novo", Continent.AFRICA, GovernmentType.DEMOCRACY, 2.3f, 9.5f, 14.5f, 0.022f, 61f, 32f, 20f, 62f, 60f, 52f, 5.2f, "NEUTRAL"),
        n("BWA", "Botsuana", "🇧🇼", "Gaborone", Continent.AFRICA, GovernmentType.DEMOCRACY, 24.7f, -22.3f, 2.5f, 0.021f, 69f, 48f, 24f, 68f, 78f, 64f, 3.8f, "NEUTRAL", res = listOf(StrategicResource.RARE_EARTHS)),
        n("BFA", "Burkina Faso", "🇧🇫", "Uagadugú", Continent.AFRICA, GovernmentType.AUTHORITARIAN, -1.6f, 12.2f, 24f, 0.022f, 61f, 24f, 34f, 50f, 32f, 38f, 3.6f, "EURASIA"),
        n("BDI", "Burundi", "🇧🇮", "Gitega", Continent.AFRICA, GovernmentType.AUTHORITARIAN, 29.9f, -3.4f, 14f, 0.004f, 62f, 22f, 22f, 56f, 38f, 36f, 3.2f, "NEUTRAL"),
        n("CPV", "Cabo Verde", "🇨🇻", "Praia", Continent.AFRICA, GovernmentType.DEMOCRACY, -24f, 16f, 0.6f, 0.003f, 76f, 46f, 10f, 72f, 80f, 68f, 4.1f, "WEST"),
        n("CMR", "Camerún", "🇨🇲", "Yaundé", Continent.AFRICA, GovernmentType.AUTHORITARIAN, 12.4f, 5.8f, 29.5f, 0.052f, 62f, 34f, 32f, 64f, 44f, 46f, 3.7f, "NEUTRAL", res = listOf(StrategicResource.OIL)),
        n("CAF", "Rep. Centroafricana", "🇨🇫", "Bangui", Continent.AFRICA, GovernmentType.ANARCHY, 20.9f, 6.6f, 5.9f, 0.003f, 56f, 18f, 16f, 62f, 22f, 30f, 1.4f, "EURASIA"),
        n("TCD", "Chad", "🇹🇩", "Yamena", Continent.AFRICA, GovernmentType.AUTHORITARIAN, 18.7f, 15.5f, 20f, 0.014f, 55f, 20f, 34f, 46f, 34f, 35f, 3.2f, "NEUTRAL", res = listOf(StrategicResource.OIL)),
        n("COM", "Comoras", "🇰🇲", "Moroni", Continent.AFRICA, GovernmentType.AUTHORITARIAN, 43.3f, -11.6f, 0.87f, 0.002f, 66f, 28f, 10f, 68f, 54f, 48f, 3.1f, "NEUTRAL"),
        n("COG", "Rep. del Congo", "🇨🇬", "Brazzaville", Continent.AFRICA, GovernmentType.AUTHORITARIAN, 15.8f, -0.7f, 6.3f, 0.016f, 65f, 30f, 24f, 70f, 48f, 46f, 3.3f, "NEUTRAL", res = listOf(StrategicResource.OIL)),
        n("COD", "R. D. Congo", "🇨🇩", "Kinsasa", Continent.AFRICA, GovernmentType.AUTHORITARIAN, 23.5f, -3f, 108f, 0.08f, 61f, 30f, 28f, 76f, 35f, 36f, 4.8f, "NEUTRAL", 0xFF396F61, listOf(StrategicResource.RARE_EARTHS, StrategicResource.LITHIUM, StrategicResource.WATER)),
        n("CIV", "Costa de Marfil", "🇨🇮", "Yamusukro", Continent.AFRICA, GovernmentType.DEMOCRACY, -5.5f, 7.5f, 31.5f, 0.088f, 62f, 38f, 28f, 66f, 60f, 56f, 6.1f, "WEST", res = listOf(StrategicResource.AGRICULTURE)),
        n("DJI", "Yibuti", "🇩🇯", "Yibuti", Continent.AFRICA, GovernmentType.AUTHORITARIAN, 42.6f, 11.8f, 1.16f, 0.004f, 64f, 34f, 22f, 48f, 60f, 50f, 5.4f, "NEUTRAL"),
        n("EGY", "Egipto", "🇪🇬", "El Cairo", Continent.MIDDLE_EAST, GovernmentType.AUTHORITARIAN, 30f, 27f, 114f, 0.39f, 72f, 52f, 58f, 42f, 50f, 46f, 3.1f, "NEUTRAL", 0xFF8C7343, listOf(StrategicResource.GAS, StrategicResource.OIL)),
        n("GNQ", "Guinea Ecuatorial", "🇬🇶", "Malabo", Continent.AFRICA, GovernmentType.AUTHORITARIAN, 10.3f, 1.6f, 1.8f, 0.012f, 63f, 30f, 18f, 62f, 48f, 44f, 0.8f, "NEUTRAL", res = listOf(StrategicResource.OIL)),
        n("ERI", "Eritrea", "🇪🇷", "Asmara", Continent.AFRICA, GovernmentType.AUTHORITARIAN, 39.8f, 15.2f, 3.8f, 0.003f, 68f, 24f, 36f, 44f, 42f, 32f, 2.5f, "EURASIA"),
        n("SWZ", "Esuatini", "🇸🇿", "Mbabane", Continent.AFRICA, GovernmentType.MONARCHY, 31.5f, -26.5f, 1.24f, 0.005f, 61f, 36f, 16f, 64f, 54f, 48f, 2.8f, "NEUTRAL"),
        n("ETH", "Etiopía", "🇪🇹", "Adís Abeba", Continent.AFRICA, GovernmentType.FEDERATION, 40.5f, 9.1f, 132f, 0.17f, 67f, 38f, 48f, 62f, 42f, 46f, 6.2f, "NEUTRAL", res = listOf(StrategicResource.WATER, StrategicResource.AGRICULTURE)),
        n("GAB", "Gabón", "🇬🇦", "Libreville", Continent.AFRICA, GovernmentType.AUTHORITARIAN, 11.6f, -0.8f, 2.5f, 0.021f, 67f, 40f, 20f, 80f, 58f, 52f, 2.6f, "NEUTRAL", res = listOf(StrategicResource.OIL)),
        n("GMB", "Gambia", "🇬🇲", "Banjul", Continent.AFRICA, GovernmentType.DEMOCRACY, -15.3f, 13.4f, 2.8f, 0.003f, 65f, 30f, 14f, 62f, 60f, 54f, 4.9f, "NEUTRAL"),
        n("GHA", "Ghana", "🇬🇭", "Acra", Continent.AFRICA, GovernmentType.DEMOCRACY, -1f, 7.9f, 35f, 0.078f, 66f, 44f, 28f, 64f, 66f, 58f, 4.4f, "WEST", res = listOf(StrategicResource.OIL, StrategicResource.RARE_EARTHS)),
        n("GIN", "Guinea", "🇬🇳", "Conakri", Continent.AFRICA, GovernmentType.AUTHORITARIAN, -10.9f, 10.4f, 14.5f, 0.025f, 60f, 28f, 24f, 62f, 44f, 44f, 5.1f, "NEUTRAL", res = listOf(StrategicResource.RARE_EARTHS)),
        n("GNB", "Guinea-Bisáu", "🇬🇼", "Bisáu", Continent.AFRICA, GovernmentType.DEMOCRACY, -15.2f, 11.8f, 2.2f, 0.002f, 61f, 24f, 14f, 64f, 44f, 44f, 4.2f, "NEUTRAL"),
        n("KEN", "Kenia", "🇰🇪", "Nairobi", Continent.AFRICA, GovernmentType.DEMOCRACY, 38f, 0.5f, 56f, 0.13f, 64f, 55f, 32f, 82f, 58f, 54f, 4.6f, "NEUTRAL", 0xFF47784C, listOf(StrategicResource.AGRICULTURE, StrategicResource.WATER)),
        n("LSO", "Lesoto", "🇱🇸", "Maseru", Continent.AFRICA, GovernmentType.MONARCHY, 28.2f, -29.6f, 2.3f, 0.002f, 58f, 32f, 12f, 66f, 56f, 48f, 2.1f, "NEUTRAL"),
        n("LBR", "Liberia", "🇱🇷", "Monrovia", Continent.AFRICA, GovernmentType.DEMOCRACY, -9.4f, 6.4f, 5.6f, 0.005f, 62f, 28f, 14f, 70f, 56f, 50f, 4.5f, "WEST"),
        n("LBY", "Libia", "🇱🇾", "Trípoli", Continent.AFRICA, GovernmentType.ANARCHY, 17.2f, 26.3f, 7.3f, 0.046f, 73f, 38f, 34f, 36f, 32f, 40f, 3.8f, "NEUTRAL", res = listOf(StrategicResource.OIL, StrategicResource.GAS)),
        n("MDG", "Madagascar", "🇲🇬", "Antananarivo", Continent.AFRICA, GovernmentType.DEMOCRACY, 46.9f, -18.8f, 31.5f, 0.017f, 66f, 28f, 18f, 74f, 50f, 46f, 4.0f, "NEUTRAL"),
        n("MWI", "Malaui", "🇲🇼", "Lilongüe", Continent.AFRICA, GovernmentType.DEMOCRACY, 34.3f, -13.2f, 21.5f, 0.014f, 66f, 26f, 14f, 66f, 56f, 48f, 3.4f, "NEUTRAL"),
        n("MLI", "Malí", "🇲🇱", "Bamako", Continent.AFRICA, GovernmentType.AUTHORITARIAN, -4f, 17.6f, 24.5f, 0.022f, 60f, 24f, 32f, 46f, 30f, 36f, 3.7f, "EURASIA", res = listOf(StrategicResource.RARE_EARTHS)),
        n("MRT", "Mauritania", "🇲🇷", "Nuakchot", Continent.AFRICA, GovernmentType.AUTHORITARIAN, -10.9f, 20.3f, 5.1f, 0.011f, 66f, 30f, 22f, 42f, 52f, 48f, 4.4f, "NEUTRAL"),
        n("MUS", "Mauricio", "🇲🇺", "Port Louis", Continent.AFRICA, GovernmentType.DEMOCRACY, 57.6f, -20.2f, 1.3f, 0.016f, 76f, 62f, 12f, 72f, 82f, 72f, 3.8f, "NEUTRAL"),
        n("MAR", "Marruecos", "🇲🇦", "Rabat", Continent.AFRICA, GovernmentType.MONARCHY, -6.5f, 31.8f, 38f, 0.16f, 76f, 56f, 45f, 56f, 69f, 58f, 3.4f, "WEST", 0xFF945848, listOf(StrategicResource.AGRICULTURE, StrategicResource.RARE_EARTHS)),
        n("MOZ", "Mozambique", "🇲🇿", "Maputo", Continent.AFRICA, GovernmentType.AUTHORITARIAN, 35.5f, -18.7f, 34.5f, 0.023f, 62f, 28f, 22f, 66f, 46f, 44f, 4.7f, "NEUTRAL", res = listOf(StrategicResource.GAS)),
        n("NAM", "Namibia", "🇳🇦", "Windhoek", Continent.AFRICA, GovernmentType.DEMOCRACY, 18.5f, -22.9f, 2.7f, 0.013f, 67f, 42f, 18f, 66f, 74f, 62f, 3.4f, "NEUTRAL", res = listOf(StrategicResource.RARE_EARTHS)),
        n("NER", "Níger", "🇳🇪", "Niamey", Continent.AFRICA, GovernmentType.AUTHORITARIAN, 8.1f, 17.6f, 28f, 0.019f, 62f, 22f, 26f, 42f, 34f, 36f, 5.2f, "EURASIA"),
        n("NGA", "Nigeria", "🇳🇬", "Abuya", Continent.AFRICA, GovernmentType.FEDERATION, 8f, 9f, 229f, 0.31f, 56f, 46f, 42f, 46f, 44f, 45f, 3.3f, "NEUTRAL", 0xFF287D55, listOf(StrategicResource.OIL, StrategicResource.GAS)),
        n("RWA", "Ruanda", "🇷🇼", "Kigali", Continent.AFRICA, GovernmentType.TECHNOCRACY, 29.9f, -1.9f, 14.5f, 0.016f, 69f, 52f, 30f, 72f, 72f, 62f, 6.8f, "NEUTRAL", res = listOf(StrategicResource.TECH)),
        n("STP", "Santo Tomé y Príncipe", "🇸🇹", "Santo Tomé", Continent.AFRICA, GovernmentType.DEMOCRACY, 6.6f, 0.2f, 0.24f, 0.001f, 69f, 32f, 6f, 76f, 68f, 58f, 2.9f, "NEUTRAL"),
        n("SEN", "Senegal", "🇸🇳", "Dakar", Continent.AFRICA, GovernmentType.DEMOCRACY, -14.5f, 14.5f, 18.6f, 0.035f, 69f, 44f, 26f, 56f, 64f, 58f, 6.4f, "WEST", res = listOf(StrategicResource.OIL, StrategicResource.GAS)),
        n("SYC", "Seychelles", "🇸🇨", "Victoria", Continent.AFRICA, GovernmentType.DEMOCRACY, 55.5f, -4.6f, 0.12f, 0.002f, 75f, 58f, 8f, 80f, 82f, 72f, 3.2f, "NEUTRAL"),
        n("SLE", "Sierra Leona", "🇸🇱", "Freetown", Continent.AFRICA, GovernmentType.DEMOCRACY, -11.8f, 8.5f, 9f, 0.005f, 61f, 26f, 14f, 64f, 52f, 46f, 4.3f, "NEUTRAL"),
        n("SOM", "Somalia", "🇸🇴", "Mogadiscio", Continent.AFRICA, GovernmentType.ANARCHY, 46.2f, 5.2f, 19f, 0.013f, 58f, 20f, 18f, 40f, 20f, 30f, 3.5f, "NEUTRAL"),
        n("ZAF", "Sudáfrica", "🇿🇦", "Pretoria", Continent.AFRICA, GovernmentType.FEDERATION, 24f, -29f, 62f, 0.42f, 66f, 62f, 44f, 44f, 54f, 52f, 1.8f, "NEUTRAL", 0xFF3D7D73, listOf(StrategicResource.RARE_EARTHS, StrategicResource.AGRICULTURE)),
        n("SSD", "Sudán del Sur", "🇸🇸", "Yuba", Continent.AFRICA, GovernmentType.ANARCHY, 31.3f, 6.9f, 12f, 0.006f, 58f, 18f, 20f, 58f, 22f, 28f, 1.2f, "NEUTRAL", res = listOf(StrategicResource.OIL)),
        n("SDN", "Sudán", "🇸🇩", "Jartum", Continent.AFRICA, GovernmentType.ANARCHY, 30.2f, 15.5f, 49f, 0.032f, 65f, 24f, 30f, 38f, 18f, 26f, -2.5f, "NEUTRAL"),
        n("TZA", "Tanzania", "🇹🇿", "Dodoma", Continent.AFRICA, GovernmentType.DEMOCRACY, 34.9f, -6.4f, 69f, 0.088f, 67f, 36f, 28f, 70f, 66f, 58f, 5.5f, "NEUTRAL", res = listOf(StrategicResource.AGRICULTURE, StrategicResource.GAS)),
        n("TGO", "Togo", "🇹🇬", "Lomé", Continent.AFRICA, GovernmentType.AUTHORITARIAN, 0.8f, 8.6f, 9.3f, 0.01f, 62f, 30f, 18f, 60f, 54f, 48f, 5.0f, "NEUTRAL"),
        n("TUN", "Túnez", "🇹🇳", "Túnez", Continent.AFRICA, GovernmentType.AUTHORITARIAN, 9.5f, 34f, 12.6f, 0.055f, 76f, 52f, 30f, 52f, 54f, 50f, 2.0f, "NEUTRAL"),
        n("UGA", "Uganda", "🇺🇬", "Kampala", Continent.AFRICA, GovernmentType.AUTHORITARIAN, 32.3f, 1.4f, 50f, 0.058f, 65f, 34f, 32f, 68f, 54f, 50f, 5.6f, "NEUTRAL", res = listOf(StrategicResource.OIL, StrategicResource.WATER)),
        n("ZMB", "Zambia", "🇿🇲", "Lusaka", Continent.AFRICA, GovernmentType.DEMOCRACY, 27.8f, -13.1f, 21f, 0.032f, 64f, 36f, 20f, 72f, 64f, 56f, 4.7f, "NEUTRAL", res = listOf(StrategicResource.RARE_EARTHS, StrategicResource.WATER)),
        n("ZWE", "Zimbabue", "🇿🇼", "Harare", Continent.AFRICA, GovernmentType.AUTHORITARIAN, 29.2f, -19f, 16.9f, 0.036f, 62f, 34f, 24f, 62f, 44f, 40f, 2.8f, "NEUTRAL", res = listOf(StrategicResource.LITHIUM)),

        // ==================== ASIA Y MEDIO ORIENTE (47) ====================
        n("AFG", "Afganistán", "🇦🇫", "Kabul", Continent.ASIA_PACIFIC, GovernmentType.AUTHORITARIAN, 67.7f, 33.9f, 43f, 0.017f, 64f, 18f, 30f, 44f, 24f, 26f, 1.5f, "NEUTRAL", res = listOf(StrategicResource.LITHIUM, StrategicResource.RARE_EARTHS)),
        n("ARM", "Armenia", "🇦🇲", "Ereván", Continent.ASIA_PACIFIC, GovernmentType.DEMOCRACY, 45f, 40.1f, 2.8f, 0.028f, 76f, 60f, 32f, 60f, 60f, 56f, 4.8f, "NEUTRAL"),
        n("AZE", "Azerbaiyán", "🇦🇿", "Bakú", Continent.ASIA_PACIFIC, GovernmentType.AUTHORITARIAN, 47.6f, 40.1f, 10.2f, 0.08f, 74f, 54f, 46f, 50f, 66f, 56f, 3.2f, "NEUTRAL", res = listOf(StrategicResource.OIL, StrategicResource.GAS)),
        n("BHR", "Baréin", "🇧🇭", "Manama", Continent.MIDDLE_EAST, GovernmentType.MONARCHY, 50.6f, 26.1f, 1.6f, 0.048f, 79f, 68f, 34f, 38f, 72f, 66f, 2.8f, "WEST", res = listOf(StrategicResource.OIL, StrategicResource.GAS)),
        n("BGD", "Bangladés", "🇧🇩", "Daca", Continent.ASIA_PACIFIC, GovernmentType.DEMOCRACY, 90.4f, 23.7f, 174f, 0.48f, 74f, 46f, 38f, 46f, 52f, 50f, 5.4f, "NEUTRAL"),
        n("BTN", "Bután", "🇧🇹", "Timbu", Continent.ASIA_PACIFIC, GovernmentType.MONARCHY, 90.4f, 27.5f, 0.8f, 0.003f, 73f, 44f, 14f, 95f, 84f, 78f, 4.2f, "NEUTRAL", res = listOf(StrategicResource.WATER)),
        n("BRN", "Brunéi", "🇧🇳", "Bandar Seri Begawan", Continent.ASIA_PACIFIC, GovernmentType.MONARCHY, 114.7f, 4.5f, 0.46f, 0.017f, 77f, 60f, 22f, 58f, 84f, 72f, 2.0f, "NEUTRAL", res = listOf(StrategicResource.OIL, StrategicResource.GAS)),
        n("KHM", "Camboya", "🇰🇭", "Nom Pen", Continent.ASIA_PACIFIC, GovernmentType.AUTHORITARIAN, 105f, 12.6f, 17.5f, 0.045f, 71f, 38f, 24f, 62f, 58f, 54f, 5.6f, "EURASIA"),
        n("CHN", "China", "🇨🇳", "Pekín", Continent.ASIA_PACIFIC, GovernmentType.TECHNOCRACY, 104f, 35f, 1406f, 19.6f, 79f, 93f, 92f, 46f, 74f, 59f, 4.5f, "EURASIA", 0xFF9C373F, listOf(StrategicResource.RARE_EARTHS, StrategicResource.TECH, StrategicResource.LITHIUM, StrategicResource.SEMICONDUCTORS)),
        n("GEO", "Georgia", "🇬🇪", "Tiflis", Continent.ASIA_PACIFIC, GovernmentType.DEMOCRACY, 43.4f, 42.3f, 3.7f, 0.034f, 74f, 56f, 28f, 66f, 58f, 56f, 5.2f, "WEST"),
        n("IND", "India", "🇮🇳", "Nueva Delhi", Continent.ASIA_PACIFIC, GovernmentType.FEDERATION, 78.5f, 22f, 1448f, 4.3f, 72f, 80f, 82f, 44f, 68f, 62f, 6.4f, "NEUTRAL", 0xFFA66637, listOf(StrategicResource.TECH, StrategicResource.AGRICULTURE, StrategicResource.RARE_EARTHS)),
        n("IDN", "Indonesia", "🇮🇩", "Yakarta", Continent.ASIA_PACIFIC, GovernmentType.DEMOCRACY, 114f, -2f, 281f, 1.54f, 71f, 62f, 52f, 56f, 70f, 63f, 5.1f, "NEUTRAL", 0xFF8F584A, listOf(StrategicResource.RARE_EARTHS, StrategicResource.OIL, StrategicResource.GAS)),
        n("IRN", "Irán", "🇮🇷", "Teherán", Continent.MIDDLE_EAST, GovernmentType.AUTHORITARIAN, 53f, 32.5f, 89f, 0.43f, 76f, 62f, 68f, 36f, 47f, 38f, 1.3f, "EURASIA", 0xFF874D3C, listOf(StrategicResource.OIL, StrategicResource.GAS)),
        n("IRQ", "Irak", "🇮🇶", "Bagdad", Continent.MIDDLE_EAST, GovernmentType.FEDERATION, 43.7f, 33.2f, 46f, 0.27f, 72f, 38f, 46f, 36f, 42f, 42f, 3.2f, "NEUTRAL", res = listOf(StrategicResource.OIL, StrategicResource.GAS)),
        n("ISR", "Israel", "🇮🇱", "Jerusalén", Continent.MIDDLE_EAST, GovernmentType.DEMOCRACY, 35f, 31.5f, 10f, 0.56f, 83f, 92f, 78f, 52f, 62f, 62f, 2.3f, "WEST", 0xFF3E77AD, listOf(StrategicResource.TECH, StrategicResource.SEMICONDUCTORS, StrategicResource.GAS)),
        n("JPN", "Japón", "🇯🇵", "Tokio", Continent.ASIA_PACIFIC, GovernmentType.MONARCHY, 138.5f, 36.5f, 123f, 4.4f, 85f, 93f, 68f, 68f, 86f, 71f, 1.2f, "WEST", 0xFF8C4A60, listOf(StrategicResource.TECH, StrategicResource.SEMICONDUCTORS)),
        n("JOR", "Jordania", "🇯🇴", "Amán", Continent.MIDDLE_EAST, GovernmentType.MONARCHY, 36.2f, 31.2f, 11.6f, 0.055f, 76f, 54f, 40f, 46f, 66f, 54f, 2.6f, "WEST"),
        n("KAZ", "Kazajistán", "🇰🇿", "Astaná", Continent.ASIA_PACIFIC, GovernmentType.AUTHORITARIAN, 67f, 48f, 20.5f, 0.29f, 74f, 58f, 46f, 44f, 66f, 58f, 4.4f, "EURASIA", res = listOf(StrategicResource.OIL, StrategicResource.GAS, StrategicResource.RARE_EARTHS)),
        n("KWT", "Kuwait", "🇰🇼", "Kuwait", Continent.MIDDLE_EAST, GovernmentType.MONARCHY, 47.5f, 29.3f, 4.4f, 0.16f, 79f, 64f, 38f, 34f, 76f, 68f, 2.4f, "WEST", res = listOf(StrategicResource.OIL)),
        n("KGZ", "Kirguistán", "🇰🇬", "Biskek", Continent.ASIA_PACIFIC, GovernmentType.AUTHORITARIAN, 74.8f, 41.2f, 7.2f, 0.015f, 72f, 40f, 24f, 62f, 54f, 52f, 4.8f, "EURASIA"),
        n("LAO", "Laos", "🇱🇦", "Vientián", Continent.ASIA_PACIFIC, GovernmentType.SOCIALISM, 102.5f, 19.9f, 7.8f, 0.016f, 69f, 34f, 20f, 66f, 58f, 52f, 4.0f, "EURASIA", res = listOf(StrategicResource.WATER)),
        n("LBN", "Líbano", "🇱🇧", "Beirut", Continent.MIDDLE_EAST, GovernmentType.DEMOCRACY, 35.9f, 33.9f, 5.4f, 0.022f, 76f, 46f, 28f, 48f, 28f, 34f, 0.6f, "NEUTRAL"),
        n("MYS", "Malasia", "🇲🇾", "Kuala Lumpur", Continent.ASIA_PACIFIC, GovernmentType.MONARCHY, 102f, 4.2f, 35f, 0.45f, 76f, 72f, 46f, 64f, 74f, 66f, 4.6f, "NEUTRAL", res = listOf(StrategicResource.SEMICONDUCTORS, StrategicResource.OIL)),
        n("MDV", "Maldivas", "🇲🇻", "Malé", Continent.ASIA_PACIFIC, GovernmentType.DEMOCRACY, 73.5f, 3.2f, 0.53f, 0.007f, 80f, 52f, 10f, 72f, 70f, 66f, 4.5f, "NEUTRAL"),
        n("MNG", "Mongolia", "🇲🇳", "Ulán Bator", Continent.ASIA_PACIFIC, GovernmentType.DEMOCRACY, 103.8f, 46.9f, 3.5f, 0.023f, 72f, 48f, 24f, 58f, 66f, 58f, 5.2f, "NEUTRAL", res = listOf(StrategicResource.RARE_EARTHS)),
        n("MMR", "Birmania (Myanmar)", "🇲🇲", "Naipyidó", Continent.ASIA_PACIFIC, GovernmentType.AUTHORITARIAN, 96f, 21.9f, 55f, 0.068f, 68f, 30f, 44f, 62f, 24f, 30f, 0.8f, "EURASIA"),
        n("NPL", "Nepal", "🇳🇵", "Katmandú", Continent.ASIA_PACIFIC, GovernmentType.FEDERATION, 84.1f, 28.4f, 31f, 0.045f, 72f, 38f, 24f, 74f, 58f, 56f, 4.6f, "NEUTRAL", res = listOf(StrategicResource.WATER)),
        n("PRK", "Corea del Norte", "🇰🇵", "Pionyang", Continent.ASIA_PACIFIC, GovernmentType.AUTHORITARIAN, 127.5f, 40.3f, 26.5f, 0.03f, 73f, 44f, 70f, 42f, 62f, 24f, 0.6f, "EURASIA"),
        n("OMN", "Omán", "🇴🇲", "Mascate", Continent.MIDDLE_EAST, GovernmentType.MONARCHY, 55.9f, 21.5f, 5.2f, 0.11f, 78f, 60f, 38f, 44f, 80f, 68f, 2.7f, "NEUTRAL", res = listOf(StrategicResource.OIL, StrategicResource.GAS)),
        n("PAK", "Pakistán", "🇵🇰", "Islamabad", Continent.ASIA_PACIFIC, GovernmentType.FEDERATION, 69f, 30f, 245f, 0.39f, 68f, 52f, 66f, 40f, 46f, 44f, 2.7f, "EURASIA", 0xFF2B6F50, listOf(StrategicResource.AGRICULTURE, StrategicResource.WATER)),
        n("PSE", "Palestina", "🇵🇸", "Ramala / Jerusalén Este", Continent.MIDDLE_EAST, GovernmentType.AUTHORITARIAN, 35.2f, 31.9f, 5.5f, 0.018f, 74f, 36f, 18f, 44f, 22f, 28f, -1.5f, "NEUTRAL"),
        n("PHL", "Filipinas", "🇵🇭", "Manila", Continent.ASIA_PACIFIC, GovernmentType.DEMOCRACY, 122f, 12.9f, 118f, 0.49f, 72f, 54f, 42f, 58f, 60f, 60f, 5.8f, "WEST", res = listOf(StrategicResource.RARE_EARTHS)),
        n("QAT", "Catar", "🇶🇦", "Doha", Continent.MIDDLE_EAST, GovernmentType.MONARCHY, 51.2f, 25.3f, 3.0f, 0.24f, 81f, 74f, 42f, 36f, 84f, 76f, 2.9f, "NEUTRAL", res = listOf(StrategicResource.GAS, StrategicResource.OIL)),
        n("SAU", "Arabia Saudita", "🇸🇦", "Riad", Continent.MIDDLE_EAST, GovernmentType.MONARCHY, 45f, 24f, 37f, 1.18f, 78f, 70f, 66f, 38f, 75f, 65f, 3.3f, "NEUTRAL", 0xFF287A5C, listOf(StrategicResource.OIL, StrategicResource.GAS)),
        n("SGP", "Singapur", "🇸🇬", "Singapur", Continent.ASIA_PACIFIC, GovernmentType.TECHNOCRACY, 103.8f, 1.35f, 6.0f, 0.54f, 84f, 96f, 54f, 70f, 94f, 80f, 2.9f, "WEST", res = listOf(StrategicResource.SEMICONDUCTORS, StrategicResource.TECH)),
        n("KOR", "Corea del Sur", "🇰🇷", "Seúl", Continent.ASIA_PACIFIC, GovernmentType.DEMOCRACY, 127.8f, 36.2f, 51f, 1.9f, 84f, 94f, 70f, 56f, 80f, 68f, 2.3f, "WEST", 0xFF3969A8, listOf(StrategicResource.SEMICONDUCTORS, StrategicResource.TECH)),
        n("LKA", "Sri Lanka", "🇱🇰", "Sri Jayawardenepura", Continent.ASIA_PACIFIC, GovernmentType.DEMOCRACY, 80.7f, 7.9f, 22f, 0.088f, 77f, 50f, 30f, 64f, 56f, 54f, 3.8f, "NEUTRAL"),
        n("SYR", "Siria", "🇸🇾", "Damasco", Continent.MIDDLE_EAST, GovernmentType.ANARCHY, 38.9f, 34.8f, 24f, 0.02f, 72f, 26f, 34f, 38f, 22f, 28f, 1.0f, "EURASIA"),
        n("TJK", "Tayikistán", "🇹🇯", "Dusambé", Continent.ASIA_PACIFIC, GovernmentType.AUTHORITARIAN, 71.3f, 38.9f, 10.4f, 0.013f, 72f, 34f, 24f, 72f, 54f, 48f, 6.2f, "EURASIA", res = listOf(StrategicResource.WATER)),
        n("THA", "Tailandia", "🇹🇭", "Bangkok", Continent.ASIA_PACIFIC, GovernmentType.MONARCHY, 101f, 15.8f, 72f, 0.54f, 78f, 64f, 48f, 56f, 66f, 64f, 3.1f, "NEUTRAL", res = listOf(StrategicResource.AGRICULTURE)),
        n("TLS", "Timor Oriental", "🇹🇱", "Dili", Continent.ASIA_PACIFIC, GovernmentType.DEMOCRACY, 125.7f, -8.8f, 1.4f, 0.002f, 70f, 30f, 12f, 68f, 62f, 56f, 3.5f, "NEUTRAL", res = listOf(StrategicResource.OIL)),
        n("TUR", "Turquía", "🇹🇷", "Ankara", Continent.MIDDLE_EAST, GovernmentType.AUTHORITARIAN, 35f, 39f, 87f, 1.35f, 78f, 68f, 69f, 52f, 56f, 51f, 2.9f, "NEUTRAL", 0xFF94484B, listOf(StrategicResource.WATER, StrategicResource.AGRICULTURE)),
        n("TKM", "Turkmenistán", "🇹🇲", "Asjabad", Continent.ASIA_PACIFIC, GovernmentType.AUTHORITARIAN, 59.6f, 38.9f, 7.2f, 0.064f, 70f, 36f, 28f, 38f, 62f, 42f, 5.1f, "EURASIA", res = listOf(StrategicResource.GAS)),
        n("ARE", "Emiratos Árabes", "🇦🇪", "Abu Dabi", Continent.MIDDLE_EAST, GovernmentType.TECHNOCRACY, 54.3f, 24.1f, 10.5f, 0.56f, 80f, 84f, 54f, 46f, 87f, 77f, 4.0f, "NEUTRAL", 0xFF278778, listOf(StrategicResource.OIL, StrategicResource.TECH)),
        n("UZB", "Uzbekistán", "🇺🇿", "Taskent", Continent.ASIA_PACIFIC, GovernmentType.AUTHORITARIAN, 64.6f, 41.4f, 37f, 0.11f, 73f, 46f, 36f, 46f, 66f, 58f, 5.8f, "EURASIA", res = listOf(StrategicResource.GAS, StrategicResource.RARE_EARTHS)),
        n("VNM", "Vietnam", "🇻🇳", "Hanói", Continent.ASIA_PACIFIC, GovernmentType.SOCIALISM, 108.3f, 14.1f, 101f, 0.48f, 75f, 64f, 54f, 58f, 72f, 64f, 6.1f, "NEUTRAL", res = listOf(StrategicResource.RARE_EARTHS, StrategicResource.AGRICULTURE)),
        n("YEM", "Yemen", "🇾🇪", "Saná", Continent.MIDDLE_EAST, GovernmentType.ANARCHY, 48.5f, 15.6f, 40f, 0.02f, 64f, 20f, 28f, 42f, 16f, 24f, -1.2f, "NEUTRAL"),

        // ==================== OCEANÍA (14) ====================
        n("AUS", "Australia", "🇦🇺", "Canberra", Continent.OCEANIA, GovernmentType.FEDERATION, 134f, -25f, 27f, 1.85f, 84f, 82f, 58f, 66f, 86f, 77f, 2.3f, "WEST", 0xFF2B7A8C, listOf(StrategicResource.LITHIUM, StrategicResource.RARE_EARTHS, StrategicResource.GAS, StrategicResource.AGRICULTURE)),
        n("FJI", "Fiyi", "🇫🇯", "Suva", Continent.OCEANIA, GovernmentType.DEMOCRACY, 178f, -17.7f, 0.94f, 0.006f, 69f, 46f, 16f, 74f, 70f, 64f, 3.4f, "WEST"),
        n("KIR", "Kiribati", "🇰🇮", "Tarawa", Continent.OCEANIA, GovernmentType.DEMOCRACY, 173f, 1.3f, 0.13f, 0.001f, 69f, 28f, 6f, 64f, 72f, 60f, 2.5f, "NEUTRAL"),
        n("MHL", "Islas Marshall", "🇲🇭", "Majuro", Continent.OCEANIA, GovernmentType.DEMOCRACY, 171.2f, 7.1f, 0.04f, 0.001f, 74f, 34f, 6f, 66f, 74f, 62f, 2.2f, "WEST"),
        n("FSM", "Micronesia", "🇫🇲", "Palikir", Continent.OCEANIA, GovernmentType.FEDERATION, 158.2f, 6.9f, 0.11f, 0.001f, 72f, 32f, 6f, 70f, 74f, 62f, 2.1f, "WEST"),
        n("NRU", "Nauru", "🇳🇷", "Yaren", Continent.OCEANIA, GovernmentType.DEMOCRACY, 166.9f, -0.5f, 0.01f, 0.001f, 65f, 30f, 4f, 54f, 72f, 58f, 1.8f, "WEST"),
        n("NZL", "Nueva Zelanda", "🇳🇿", "Wellington", Continent.OCEANIA, GovernmentType.DEMOCRACY, 172.5f, -41.5f, 5.3f, 0.27f, 83f, 78f, 26f, 88f, 90f, 81f, 2.2f, "WEST", 0xFF2B8C74, listOf(StrategicResource.AGRICULTURE, StrategicResource.WATER)),
        n("PLW", "Palaos", "🇵🇼", "Ngerulmud", Continent.OCEANIA, GovernmentType.DEMOCRACY, 134.5f, 7.5f, 0.02f, 0.001f, 74f, 42f, 6f, 82f, 84f, 72f, 2.6f, "WEST"),
        n("PNG", "Papúa Nueva Guinea", "🇵🇬", "Port Moresby", Continent.OCEANIA, GovernmentType.DEMOCRACY, 144f, -6.3f, 10.6f, 0.032f, 66f, 26f, 18f, 84f, 48f, 50f, 3.8f, "NEUTRAL", res = listOf(StrategicResource.GAS, StrategicResource.RARE_EARTHS)),
        n("WSM", "Samoa", "🇼🇸", "Apia", Continent.OCEANIA, GovernmentType.DEMOCRACY, -172.1f, -13.8f, 0.22f, 0.001f, 74f, 38f, 6f, 78f, 78f, 68f, 3.1f, "NEUTRAL"),
        n("SLB", "Islas Salomón", "🇸🇧", "Honiara", Continent.OCEANIA, GovernmentType.DEMOCRACY, 160.2f, -9.6f, 0.76f, 0.002f, 72f, 28f, 8f, 80f, 62f, 58f, 2.9f, "EURASIA"),
        n("TON", "Tonga", "🇹🇴", "Nukualofa", Continent.OCEANIA, GovernmentType.MONARCHY, -175.2f, -21.2f, 0.11f, 0.001f, 72f, 36f, 6f, 74f, 76f, 66f, 2.4f, "NEUTRAL"),
        n("TUV", "Tuvalu", "🇹🇻", "Funafuti", Continent.OCEANIA, GovernmentType.DEMOCRACY, 179.2f, -7.1f, 0.01f, 0.001f, 69f, 30f, 4f, 64f, 78f, 64f, 2.0f, "WEST"),
        n("VUT", "Vanuatu", "🇻🇺", "Port Vila", Continent.OCEANIA, GovernmentType.DEMOCRACY, 167f, -15.4f, 0.34f, 0.001f, 72f, 32f, 6f, 78f, 72f, 64f, 2.7f, "NEUTRAL")
    )

    fun initialWorldState(): WorldState {
        val countries = initialCountries()
        val relations = mutableMapOf(
            WorldState.pairKey("USA", "CHN") to -48f,
            WorldState.pairKey("USA", "RUS") to -85f,
            WorldState.pairKey("USA", "IRN") to -88f,
            WorldState.pairKey("USA", "PRK") to -92f,
            WorldState.pairKey("RUS", "UKR") to -98f,
            WorldState.pairKey("ISR", "IRN") to -90f,
            WorldState.pairKey("IND", "PAK") to -58f,
            WorldState.pairKey("USA", "CAN") to 90f,
            WorldState.pairKey("USA", "GBR") to 92f,
            WorldState.pairKey("USA", "JPN") to 86f,
            WorldState.pairKey("USA", "KOR") to 84f,
            WorldState.pairKey("DEU", "FRA") to 86f,
            WorldState.pairKey("BRA", "ARG") to 64f,
            WorldState.pairKey("CHN", "RUS") to 70f,
            WorldState.pairKey("AUS", "NZL") to 94f
        )

        val startDate = SimDate(2026, 1, 1)
        val conflicts = listOf(
            ActiveConflict("war_rus_ukr", "RUS", "UKR", SimDate(2022, 2, 24), 0.72f, 52f, 195f, 118f),
            ActiveConflict("war_sdn_ssd", "SDN", "SSD", SimDate(2025, 4, 15), 0.50f, 55f, 14f, 11f)
        )

        val treaties = listOf(
            Treaty("t_usa_mex", "USA", "MEX", TreatyType.FREE_TRADE, startDate),
            Treaty("t_usa_can", "USA", "CAN", TreatyType.FREE_TRADE, startDate),
            Treaty("t_deu_fra", "DEU", "FRA", TreatyType.FREE_TRADE, startDate),
            Treaty("t_bra_chn", "BRA", "CHN", TreatyType.FREE_TRADE, startDate),
            Treaty("t_jpn_kor", "JPN", "KOR", TreatyType.FREE_TRADE, startDate),
            Treaty("t_aus_nzl", "AUS", "NZL", TreatyType.MILITARY_ALLIANCE, startDate),
            Treaty("t_usa_jpn", "USA", "JPN", TreatyType.MILITARY_ALLIANCE, startDate),
            Treaty("t_chn_rus", "CHN", "RUS", TreatyType.FREE_TRADE, startDate)
        )

        val arcs = listOf(
            MapArc("USA", "DEU", ArcType.TRADE),
            MapArc("USA", "JPN", ArcType.TRADE),
            MapArc("CHN", "BRA", ArcType.TRADE),
            MapArc("AUS", "CHN", ArcType.TRADE),
            MapArc("SAU", "IND", ArcType.TRADE),
            MapArc("RUS", "UKR", ArcType.MISSILE),
            MapArc("SDN", "SSD", ArcType.MISSILE),
            MapArc("VEN", "USA", ArcType.MIGRATION)
        )

        val worldGdp = countries.sumOf { it.gdpTrillions.toDouble() }.toFloat()
        val worldPopB = countries.sumOf { it.populationMillions.toDouble() }.toFloat() / 1000f

        return WorldState(
            currentDate = startDate,
            gameSpeed = com.example.model.GameSpeed.NORMAL,
            selectedCountryId = "USA",
            countries = countries,
            relations = relations,
            conflicts = conflicts,
            treaties = treaties,
            activeArcs = arcs,
            newsLog = listOf(
                NewsItem(
                    "init_1", startDate, NewsCategory.DIVINE,
                    "SANDBOX GLOBAL: 195 países soberanos activos. Poder omnipotente desbloqueado sin límites."
                ),
                NewsItem(
                    "init_2", startDate, NewsCategory.ECONOMY,
                    "Población mundial inicial: ${String.format("%.2f", worldPopB)}B · PIB: $${String.format("%.1f", worldGdp)}T."
                ),
                NewsItem(
                    "init_3", startDate, NewsCategory.CONFLICT,
                    "La IA geopolítica evalúa comercio, migraciones, bloques y guerras en tiempo real."
                )
            ),
            globalTempC = 15.0f,
            ashIndex = 0f,
            solarStormDays = 0,
            globalStatus = GlobalStatus.TENSION,
            defconLevel = 3,
            worldGdpTrillions = worldGdp,
            worldPopulationBillions = worldPopB
        )
    }
}
