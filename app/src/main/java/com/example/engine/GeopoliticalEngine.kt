package com.example.engine

import com.example.data.WorldCatalog2026
import com.example.model.ActiveConflict
import com.example.model.ArcType
import com.example.model.CountryState
import com.example.model.EffectType
import com.example.model.GlobalStatus
import com.example.model.GodPower
import com.example.model.GovernmentType
import com.example.model.MapArc
import com.example.model.MapEffect
import com.example.model.NewsCategory
import com.example.model.NewsItem
import com.example.model.PathogenState
import com.example.model.PresidentBudget
import com.example.model.SimDate
import com.example.model.StrategicResource
import com.example.model.Treaty
import com.example.model.TreatyType
import com.example.model.WorldState
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Realistic God-Sim & Epidemiological Engine for 195 sovereign countries.
 * Strict daily tick pipeline:
 *  1) Climate & Agriculture (5°C..30°C habitable band, ash, solar storms)
 *  2) Demographics & Health (4-segment pop, Plague Inc. spread via open routes)
 *  3) Real Economy (GDP = workers * stability * tech * energy)
 *  4) Stability & Social Panic
 *  5) Strict Extinction Rule (Zero Ghost Countries)
 */
object GeopoliticalEngine {

    private const val EXTINCTION_THRESHOLD_M = 0.00001f // < 10 inhabitants => extinct
    private const val MIN_POP_FOR_COUP_M = 0.01f        // > 10,000 inhabitants required for coups

    private var seq = 1000
    private fun nextId(prefix: String): String = "${prefix}_${++seq}"

    private val baselineById: Map<String, CountryState> by lazy {
        WorldCatalog2026.initialCountries().associateBy { it.id }
    }

    fun advanceDays(state: WorldState, days: Int, random: Random = Random.Default): WorldState {
        if (days <= 0) return state
        val nowMs = System.currentTimeMillis()
        var current = state.copy(
            activeEffects = state.activeEffects.filter { nowMs - it.createdAtMs < it.durationMs }
        )
        var remaining = days
        while (remaining > 0) {
            val nextDate = current.currentDate.plusDays(1)
            val crossedMonth = nextDate.month != current.currentDate.month
            current = current.copy(currentDate = nextDate)
            current = runDailyPipeline(current, random)
            if (crossedMonth) {
                current = current.copy(monthsElapsed = current.monthsElapsed + 1)
                current = simulateAutonomousPresidentAi(current, random)
            }
            if (crossedMonth || remaining == 1) {
                current = refreshArcsAndGlobalMetrics(current)
            }
            remaining--
        }
        return current
    }

    // ==================== STRICT 5-STEP DAILY TICK PIPELINE ====================

    private fun runDailyPipeline(state: WorldState, random: Random): WorldState {
        val date = state.currentDate
        val news = mutableListOf<NewsItem>()

        // ---- STEP 1: CLIMATE & AGRICULTURE ----
        val nextSolarStorm = max(0, state.solarStormDays - 1)
        val solarActive = nextSolarStorm > 0
        val nextAsh = (state.ashIndex - (if (state.ashIndex > 0f) 0.04f else 0f)).coerceIn(0f, 100f)

        // Subtle atmospheric temperature drift (ash cools planet, iceAge pushes toward -18°C)
        val tempDrift = when {
            state.iceAgeActive -> -0.025f
            nextAsh > 10f -> -(nextAsh * 0.0005f)
            else -> ((15.0f - state.globalTempC) * 0.0008f)
        }
        val nextGlobalTemp = (state.globalTempC + tempDrift).coerceIn(-45f, 60f)

        // Daily conflicts update (only living nations)
        val warMap = mutableMapOf<String, Float>() // countryId -> daily casualty factor
        val warIds = mutableSetOf<String>()
        val remainingConflicts = mutableListOf<ActiveConflict>()
        val countryLookup = state.countries.associateBy { it.id }.toMutableMap()

        for (conflict in state.conflicts) {
            val att = countryLookup[conflict.attackerId] ?: continue
            val def = countryLookup[conflict.defenderId] ?: continue
            if (att.isExtinct || def.isExtinct) continue

            warIds.add(att.id)
            warIds.add(def.id)

            val attScore = att.militaryPower * 0.68f + att.techLevel * 0.32f + (att.stability / 100f) * 10f
            val defScore = def.militaryPower * 0.68f + def.techLevel * 0.32f + (def.stability / 100f) * 14f
            val delta = ((attScore - defScore) / 56f) + (random.nextFloat() - 0.48f) * 0.7f
            val nextAdv = (conflict.attackerAdvantage + delta * conflict.intensity).coerceIn(0f, 100f)

            warMap[att.id] = (warMap[att.id] ?: 0f) + 0.00045f * conflict.intensity
            warMap[def.id] = (warMap[def.id] ?: 0f) + 0.00065f * conflict.intensity

            val attCas = conflict.attackerCasualtiesK + 0.16f + defScore / 340f
            val defCas = conflict.defenderCasualtiesK + 0.18f + attScore / 320f

            if (nextAdv >= 94f) {
                countryLookup[def.id] = def.copy(ownerId = att.id, stability = 30f, hasUnrest = true)
                    .withHistory(date, "Anexionado por ${att.name}", true)
                countryLookup[att.id] = att.withHistory(date, "Conquista de ${def.name}")
                news.add(NewsItem(nextId("n"), date, NewsCategory.CONFLICT, "${att.flagEmoji} ${att.name} conquista y anexiona a ${def.name}."))
            } else if (nextAdv <= 6f) {
                countryLookup[def.id] = def.withHistory(date, "Victoria defensiva contra ${att.name}")
                news.add(NewsItem(nextId("n"), date, NewsCategory.DIPLOMACY, "${def.flagEmoji} ${def.name} frena la invasión de ${att.name}."))
            } else {
                remainingConflicts.add(conflict.copy(attackerAdvantage = nextAdv, attackerCasualtiesK = attCas, defenderCasualtiesK = defCas))
            }
        }

        val pathogen = state.activePathogen
        val contagionCandidates = mutableListOf<CountryState>()
        val updatedCountries = ArrayList<CountryState>(state.countries.size)
        var newlyExtinctIds = mutableSetOf<String>()
        var totalEvacDelta = 0f

        for (raw in state.countries) {
            val c = countryLookup[raw.id] ?: raw

            // Strict zero-ghost guard: skip ALL simulation for extinct territories
            if (c.isExtinct) {
                updatedCountries.add(
                    c.copy(
                        radiationLevel = (c.radiationLevel - 0.015f).coerceAtLeast(0f),
                        populationMillions = 0f,
                        gdpTrillions = 0f,
                        energyAvailable = 0f,
                        foodProduction = 0f
                    )
                )
                continue
            }

            // ---- STEP 1b: Local Climate & Food Production ----
            val localTemp = nextGlobalTemp + c.localTempOffset
            val coldProt = c.geneticResistance * 0.14f
            val effectiveMinTemp = 5f - coldProt
            val effectiveMaxTemp = 30f + coldProt * 0.6f
            val habitable = localTemp in effectiveMinTemp..effectiveMaxTemp

            val ashPenalty = nextAsh * 0.65f
            val radPenalty = c.radiationLevel * 0.85f
            var nextFood = if (!habitable) {
                (c.foodProduction - 2.6f).coerceAtLeast(0f) // drops to 0% outside 5°C..30°C
            } else {
                val targetFood = (88f - ashPenalty - radPenalty + (if (c.isBlessed) 30f else 0f) + (if (c.activeDisaster == "Megasequía" || c.activeDisaster == "Plaga Agrícola") -55f else 0f)).coerceIn(0f, 100f)
                c.foodProduction + (targetFood - c.foodProduction) * 0.06f
            }
            if (c.isBlessed) nextFood = 100f
            val hasFamine = nextFood < 22f

            // Energy grid status (solar storm shuts grids down)
            val nextEnergy = when {
                c.isBlessed || c.infiniteResources -> if (solarActive) 45f else 100f
                solarActive -> (c.energyAvailable - 6f).coerceAtLeast(0f)
                else -> {
                    val baseTarget = (60f + c.techLevel * 0.35f - c.craterCount * 8f - (if (c.id in warIds) 12f else 0f)).coerceIn(10f, 100f)
                    (c.energyAvailable + (baseTarget - c.energyAvailable) * 0.08f).coerceIn(0f, 100f)
                }
            }

            // ---- STEP 2: DEMOGRAPHICS & HEALTH (Plague Inc.) ----
            var nextInfPct = c.infectedPct
            var nextPandemic = c.hasPandemic
            var nextPop = c.populationMillions

            if (c.babyBoomMonths > 0 && !hasFamine && !c.hasPandemic) {
                nextPop *= 1.00045f
            } else if (!hasFamine && !c.hasPandemic && c.stability > 55f) {
                nextPop *= 1.00004f
            }

            // Famine deaths
            if (hasFamine && !c.isBlessed) {
                nextPop *= (1f - (0.0022f * (1f - c.geneticResistance / 140f)))
            }
            // Radiation deaths
            if (c.radiationLevel > 15f && !c.isBlessed) {
                nextPop *= (1f - ((c.radiationLevel / 100f) * 0.0032f * (1f - c.geneticResistance / 120f)))
            }
            // Extreme unhabitable temperature deaths
            if (!habitable && !c.isBlessed) {
                val extreme = max(effectiveMinTemp - localTemp, localTemp - effectiveMaxTemp)
                nextPop *= (1f - (extreme * 0.00035f).coerceAtMost(0.015f))
            }
            // War deaths
            warMap[c.id]?.let { nextPop *= (1f - it) }

            // Active Pathogen progression
            if (nextPandemic && !c.isBlessed) {
                val coldFactor = if (localTemp < 5f) (pathogen.coldResistance / 100f).coerceAtLeast(0.15f) else 1f
                val drugFactor = 1f - ((c.techLevel / 180f) * (1f - pathogen.drugResistance / 120f)).coerceIn(0f, 0.7f)
                val infGrowth = (pathogen.effectiveInfectivity() / 100f) * 0.9f * coldFactor * drugFactor
                nextInfPct = (nextInfPct + infGrowth).coerceIn(0f, 100f)

                val dailyMortality = (nextInfPct / 100f) * (pathogen.effectiveLethality() / 100f) * 0.0065f * drugFactor * (1f - c.geneticResistance / 130f)
                nextPop *= (1f - dailyMortality)

                if (nextInfPct > 8f && !c.bordersClosed && !solarActive && random.nextFloat() < 0.055f) {
                    contagionCandidates.add(c)
                }
            } else if (!nextPandemic && nextInfPct > 0f) {
                nextInfPct = max(0f, nextInfPct - 1.2f)
            }

            // Space evacuation if Earth becomes lethal
            var nextEvac = c.spaceEvacuatedMillions
            if (c.hasSpaceProgram && (!habitable || c.radiationLevel > 40f || (nextPandemic && nextInfPct > 45f))) {
                val evacToday = (nextPop * 0.004f).coerceAtMost(nextPop * 0.1f)
                if (evacToday > 0.0005f) {
                    nextPop = max(0f, nextPop - evacToday)
                    nextEvac += evacToday
                    totalEvacDelta += evacToday
                }
            }

            // Adjust 4-segment demographics subtly
            val milBoost = if (c.id in warIds) 0.02f else -0.005f
            val nextMilPct = (c.militaryPct + milBoost).coerceIn(0.4f, 14f)
            val childShift = if (c.babyBoomMonths > 0) 0.02f else if (hasFamine) -0.02f else 0f
            val nextChildPct = (c.childrenPct + childShift).coerceIn(8f, 48f)
            val nextOldPct = (c.elderlyPct + (if (nextPandemic) -0.015f else 0.004f)).coerceIn(3f, 34f)
            val nextWorkPct = (100f - nextChildPct - nextOldPct - nextMilPct).coerceIn(10f, 75f)

            // ---- STEP 3: REAL ECONOMY (PIB = Workers * Stability * Tech * Energy) ----
            val workersAliveRatio = (nextPop / max(0.0001f, c.populationMillions)).coerceIn(0f, 1.5f)
            val stabilityFactor = (c.stability / 70f).coerceIn(0.05f, 1.45f)
            val techFactor = (0.4f + c.techLevel / 100f).coerceIn(0.35f, 1.55f)
            val energyFactor = (nextEnergy / 80f).coerceIn(0f, 1.35f)
            val borderPenalty = if (c.bordersClosed) 0.996f else 1f
            val baseTargetGdp = (baselineById[c.id]?.gdpTrillions ?: c.gdpTrillions) *
                ((nextPop / max(0.001f, baselineById[c.id]?.populationMillions ?: nextPop)).coerceIn(0f, 5f)) *
                stabilityFactor * techFactor * energyFactor *
                (if (c.infiniteResources) 1.5f else 1f) *
                (if (c.hasRecession) 0.68f else 1f)

            val nextGdp = if (nextWorkPct <= 1f || nextEnergy <= 1f || nextPop <= EXTINCTION_THRESHOLD_M) {
                (c.gdpTrillions * 0.85f).coerceAtLeast(0f)
            } else {
                ((c.gdpTrillions * 0.96f + baseTargetGdp * 0.04f) * workersAliveRatio.coerceAtMost(1.02f) * borderPenalty).coerceIn(0f, 999f)
            }
            val nextGrowth = (((nextGdp - c.gdpTrillions) / max(0.001f, c.gdpTrillions)) * 36500f).coerceIn(-45f, 35f)

            // ---- STEP 4: STABILITY & SOCIAL PANIC ----
            var panicDelta = -0.08f
            if (hasFamine) panicDelta += 1.15f
            if (nextEnergy < 25f) panicDelta += 0.9f
            if (nextPandemic) panicDelta += (nextInfPct / 100f) * (pathogen.effectivePanic() / 45f)
            if (c.id in warIds) panicDelta += 0.35f
            if (c.radiationLevel > 25f) panicDelta += 0.8f
            if (c.isBlessed) panicDelta = -4f
            val nextPanic = (c.socialPanic + panicDelta).coerceIn(0f, 100f)

            var stabDelta = if (c.isBlessed) 1.5f else 0.06f
            stabDelta -= nextPanic * 0.0065f
            if (c.hasRecession) stabDelta -= 0.12f
            if (hasFamine) stabDelta -= 0.45f
            if (c.id in warIds) stabDelta -= 0.12f
            val nextStab = (c.stability + stabDelta).coerceIn(0f, 100f)
            val nextHappy = (c.happiness + (if (c.isBlessed) 1.5f else 0.04f) - nextPanic * 0.008f - (if (hasFamine) 0.5f else 0f)).coerceIn(0f, 100f)
            val nextApproval = (c.presidentApproval + (nextStab - c.presidentApproval) * 0.06f - (if (hasFamine) 0.3f else 0f)).coerceIn(0f, 100f)
            val nextEco = (c.ecosystemHealth + (if (c.isBlessed) 0.3f else 0f) - (if (c.radiationLevel > 20f) 0.15f else 0f) - (if (nextAsh > 35f) 0.08f else 0f)).coerceIn(0f, 100f)
            val nextRad = (c.radiationLevel - 0.02f).coerceAtLeast(0f)
            val nextTech = (c.techLevel + (if (c.government == GovernmentType.TECHNOCRACY) 0.01f else 0.004f) * (nextEnergy / 100f)).coerceIn(0f, 100f)
            val nextLife = if (c.isBlessed) 115f else (c.lifeExpectancy + (if (hasFamine || nextPandemic) -0.08f else 0.005f)).coerceIn(22f, 120f)
            val disasterClears = c.activeDisaster != null && random.nextFloat() < 0.012f

            // ---- STEP 5: STRICT EXTINCTION RULE ----
            if (nextPop <= EXTINCTION_THRESHOLD_M) {
                newlyExtinctIds.add(c.id)
                updatedCountries.add(enforceExtinction(c, date))
                news.add(
                    NewsItem(
                        nextId("n"), date, NewsCategory.DIVINE,
                        "EXTINCIÓN: ${c.originalName} ha quedado completamente despoblado (0 habitantes)."
                    )
                )
            } else {
                updatedCountries.add(
                    c.copy(
                        populationMillions = nextPop.coerceAtMost(8000f),
                        gdpTrillions = nextGdp,
                        gdpGrowthPct = nextGrowth,
                        foodProduction = nextFood,
                        energyAvailable = nextEnergy,
                        socialPanic = nextPanic,
                        stability = nextStab,
                        happiness = nextHappy,
                        presidentApproval = nextApproval,
                        ecosystemHealth = nextEco,
                        radiationLevel = nextRad,
                        techLevel = nextTech,
                        lifeExpectancy = nextLife,
                        infectedPct = nextInfPct,
                        hasPandemic = nextPandemic && !c.isBlessed,
                        hasFamine = hasFamine,
                        hasRecession = nextGrowth < -1.0f,
                        hasUnrest = nextStab < 32f || nextPanic > 60f,
                        childrenPct = nextChildPct,
                        workersPct = nextWorkPct,
                        elderlyPct = nextOldPct,
                        militaryPct = nextMilPct,
                        spaceEvacuatedMillions = nextEvac,
                        activeDisaster = if (disasterClears) null else c.activeDisaster,
                        babyBoomMonths = if (date.day == 1 && c.babyBoomMonths > 0) c.babyBoomMonths - 1 else c.babyBoomMonths
                    )
                )
            }
        }

        // Plague Inc. spread strictly over OPEN routes (closed borders & solar storms block air travel)
        var finalCountries: List<CountryState> = updatedCountries
        if (contagionCandidates.isNotEmpty() && !solarActive) {
            val src = contagionCandidates.first()
            val victim = findNearest(src, finalCountries) {
                !it.isExtinct && !it.hasPandemic && !it.isBlessed && !it.bordersClosed && it.id != src.id
            }
            if (victim != null) {
                finalCountries = finalCountries.map {
                    if (it.id == victim.id) {
                        it.copy(hasPandemic = true, infectedPct = 2.5f)
                            .withHistory(date, "Contagio de ${pathogen.name} desde ${src.name}", true)
                    } else it
                }
                news.add(
                    NewsItem(
                        nextId("n"), date, NewsCategory.LIFE,
                        "CONTAGIO: ${pathogen.name} salta por ruta aérea de ${src.name} a ${victim.name}."
                    )
                )
            }
        }

        // Sever all conflicts, treaties & arcs involving newly extinct territories
        val aliveIds = finalCountries.filter { !it.isExtinct }.map { it.id }.toSet()
        val cleanConflicts = remainingConflicts.filter { it.attackerId in aliveIds && it.defenderId in aliveIds }
        val cleanTreaties = state.treaties.filter { it.countryA in aliveIds && it.countryB in aliveIds }
        val cleanArcs = state.activeArcs.filter {
            it.fromId in aliveIds && (it.type == ArcType.COLONIZATION || it.toId in aliveIds)
        }

        if (solarActive && state.solarStormDays == 1) {
            news.add(NewsItem(nextId("n"), date, NewsCategory.NATURE, "CLIMA: La tormenta solar remite; las redes eléctricas comienzan a restaurarse."))
        }

        return state.copy(
            countries = finalCountries,
            conflicts = cleanConflicts,
            treaties = cleanTreaties,
            activeArcs = cleanArcs,
            globalTempC = nextGlobalTemp,
            ashIndex = nextAsh,
            solarStormDays = nextSolarStorm,
            totalEvacuatedMillions = state.totalEvacuatedMillions + totalEvacDelta,
            newsLog = prependNews(state.newsLog, news)
        )
    }

    private fun enforceExtinction(c: CountryState, date: SimDate): CountryState = c.copy(
        name = "Zona Despoblada de ${c.originalName}",
        isExtinct = true,
        populationMillions = 0f,
        gdpTrillions = 0f,
        gdpGrowthPct = 0f,
        stability = 0f,
        happiness = 0f,
        socialPanic = 0f,
        foodProduction = 0f,
        energyAvailable = 0f,
        militaryPower = 0f,
        infectedPct = 0f,
        hasPandemic = false,
        hasFamine = false,
        hasUnrest = false,
        hasRecession = false,
        isBlessed = false,
        bordersClosed = true,
        leaderName = "Sin Gobierno",
        presidentApproval = 0f,
        childrenPct = 0f,
        workersPct = 0f,
        elderlyPct = 0f,
        militaryPct = 0f,
        activeDisaster = "Tierra Deshabitada"
    ).withHistory(date, "Extinción total (0 habitantes)", isDisaster = true)

    // ==================== AUTONOMOUS PRESIDENT AI ====================

    private fun simulateAutonomousPresidentAi(state: WorldState, random: Random): WorldState {
        var current = state
        val date = current.currentDate
        val living = current.countries.filter { !it.isExtinct }
        if (living.isEmpty()) return current

        // 1. Autonomous border closure during deadly pandemics or panic
        val borderUpdates = mutableMapOf<String, Boolean>()
        val news = mutableListOf<NewsItem>()
        val activePandemicCount = living.count { it.hasPandemic }
        for (c in living) {
            val shouldClose = (activePandemicCount >= 3 && current.activePathogen.effectiveLethality() >= 25f && c.infectedPct < 15f) ||
                c.socialPanic > 68f || (c.hasPandemic && c.infectedPct > 35f)
            if (shouldClose && !c.bordersClosed && random.nextFloat() < 0.14f) {
                borderUpdates[c.id] = true
                if (news.size < 2) {
                    news.add(NewsItem(nextId("n"), date, NewsCategory.DIPLOMACY, "FRONTERAS: ${c.name} cierra puertos y aeropuertos para frenar el caos."))
                }
            } else if (!shouldClose && c.bordersClosed && activePandemicCount == 0 && c.socialPanic < 35f && random.nextFloat() < 0.2f) {
                borderUpdates[c.id] = false
            }
        }
        if (borderUpdates.isNotEmpty()) {
            current = current.copy(
                countries = current.countries.map {
                    val b = borderUpdates[it.id]
                    if (b != null && !it.isExtinct) it.copy(bordersClosed = b).withHistory(date, if (b) "Fronteras cerradas por IA" else "Fronteras reabiertas")
                    else it
                },
                newsLog = prependNews(current.newsLog, news)
            )
        }

        // 2. Colonization expeditions to extinct territories
        val extinctList = current.countries.filter { it.isExtinct && it.radiationLevel < 28f }
        if (extinctList.isNotEmpty() && living.isNotEmpty()) {
            val targetLand = extinctList[random.nextInt(extinctList.size)]
            val colonizer = findNearest(targetLand, living) {
                !it.isExtinct && it.populationMillions > 2.5f && it.foodProduction > 45f && it.stability > 50f
            }
            if (colonizer != null && random.nextFloat() < 0.35f) {
                val settlers = (colonizer.populationMillions * 0.015f).coerceIn(0.05f, 1.2f)
                current = current.copy(
                    countries = current.countries.map {
                        when (it.id) {
                            colonizer.id -> it.copy(populationMillions = max(0.1f, it.populationMillions - settlers))
                            targetLand.id -> it.copy(
                                name = "Colonia de ${colonizer.name} (${it.originalName})",
                                isExtinct = false,
                                ownerId = colonizer.id,
                                colorHex = colonizer.colorHex,
                                populationMillions = settlers,
                                gdpTrillions = 0.005f,
                                foodProduction = 55f,
                                energyAvailable = 48f,
                                stability = 55f,
                                happiness = 55f,
                                techLevel = colonizer.techLevel * 0.7f,
                                childrenPct = 22f,
                                workersPct = 64f,
                                elderlyPct = 10f,
                                militaryPct = 4f,
                                bordersClosed = false,
                                leaderName = "Gobernador de ${colonizer.name}",
                                presidentApproval = 60f,
                                activeDisaster = null
                            ).withHistory(date, "Colonizado por expedición de ${colonizer.name}")
                            else -> it
                        }
                    },
                    activeArcs = (listOf(MapArc(colonizer.id, targetLand.id, ArcType.COLONIZATION)) + current.activeArcs).take(38),
                    newsLog = prependNews(
                        current.newsLog,
                        listOf(NewsItem(nextId("n"), date, NewsCategory.DIPLOMACY, "COLONIZACIÓN: ${colonizer.name} envía expedición y repuebla ${targetLand.originalName}."))
                    )
                )
            }
        }

        // 3. Autonomous diplomacy, refugees, resource wars & REAL gated revolutions
        if (living.size < 2) return current
        repeat(3) {
            val freshLiving = current.countries.filter { !it.isExtinct }
            if (freshLiving.size < 2) return@repeat
            val actor = freshLiving[random.nextInt(freshLiving.size)]
            val partner = freshLiving[random.nextInt(freshLiving.size)]
            if (actor.id == partner.id || actor.isExtinct || partner.isExtinct) return@repeat

            val roll = random.nextFloat()
            val rel = current.relationBetween(actor.id, partner.id)

            when {
                // REAL REVOLUTION GATE: strictly requires pop > 10,000 AND stability < 25% AND !isExtinct
                !actor.isExtinct && actor.populationMillions > MIN_POP_FOR_COUP_M && actor.stability < 25f && roll > 0.72f -> {
                    val newGov = GovernmentType.entries[random.nextInt(GovernmentType.entries.size)]
                    current = current.copy(
                        countries = current.countries.map {
                            if (it.id == actor.id && !it.isExtinct) it.copy(
                                government = newGov,
                                stability = 42f,
                                socialPanic = (it.socialPanic - 18f).coerceAtLeast(10f),
                                leaderName = "Junta de ${newGov.label}"
                            ).withHistory(date, "Revolución real → ${newGov.label}", true)
                            else it
                        },
                        newsLog = prependNews(current.newsLog, listOf(NewsItem(nextId("n"), date, NewsCategory.DIPLOMACY, "REVOLUCIÓN: ${actor.name} cambia a ${newGov.label}.")))
                    )
                }
                // Refugee migration from famine/cold/panic to warmer stable neighbors
                (actor.hasFamine || actor.socialPanic > 50f) && !actor.bordersClosed && roll < 0.28f -> {
                    val dest = findNearest(actor, freshLiving) {
                        !it.isExtinct && !it.bordersClosed && it.id != actor.id && it.stability > 52f && it.foodProduction > 45f
                    }
                    if (dest != null && actor.populationMillions > 0.2f) {
                        val moved = (actor.populationMillions * 0.03f).coerceAtLeast(0.05f)
                        current = current.copy(
                            countries = current.countries.map {
                                when (it.id) {
                                    actor.id -> it.copy(populationMillions = max(0.01f, it.populationMillions - moved))
                                    dest.id -> it.copy(populationMillions = it.populationMillions + moved, socialPanic = (it.socialPanic + 3f).coerceAtMost(100f))
                                    else -> it
                                }
                            },
                            activeArcs = (listOf(MapArc(actor.id, dest.id, ArcType.MIGRATION)) + current.activeArcs).take(38)
                        )
                    }
                }
                // Resource war when hungry or hostile
                ((rel < -48f && actor.militaryPower > partner.militaryPower + 5f) ||
                    (actor.hasFamine && partner.foodProduction > 70f && rel < 10f)) &&
                    !current.isAtWar(actor.id, partner.id) && current.conflicts.size < 8 && roll < 0.14f -> {
                    current = startConflictBetween(current, actor.id, partner.id, if (actor.hasFamine) "Guerra por alimentos y agua" else "Disputa geopolítica")
                }
                // Trade treaty between friendly open nations
                rel > 38f && !actor.bordersClosed && !partner.bordersClosed &&
                    !current.hasTreaty(actor.id, partner.id, TreatyType.FREE_TRADE) && roll < 0.52f -> {
                    current = current.copy(
                        treaties = (current.treaties + Treaty(nextId("ft"), actor.id, partner.id, TreatyType.FREE_TRADE, date)).takeLast(45),
                        relations = current.relations + (WorldState.pairKey(actor.id, partner.id) to (rel + 10f).coerceAtMost(100f))
                    )
                }
            }
        }
        return current
    }

    // ==================== PATHOGEN EDITOR & DIRECT CONTROLS ====================

    fun launchPathogen(state: WorldState, pathogen: PathogenState, targetId: String?, globalScope: Boolean): WorldState {
        val date = state.currentDate
        val living = state.countries.filter { !it.isExtinct && !it.isBlessed }
        if (living.isEmpty()) return state
        val activePat = pathogen.copy(isActive = true)
        val targets = if (globalScope || targetId == null) {
            living.shuffled().take(12).map { it.id }.toSet()
        } else {
            val t = state.countryById(targetId)
            if (t == null || t.isExtinct || t.isBlessed) return state
            setOf(t.id)
        }
        val fxList = targets.take(3).mapNotNull { id ->
            state.countryById(id)?.let { MapEffect(nextId("fx"), EffectType.PANDEMIC, it.centerLon, it.centerLat, globalScope) }
        }
        val label = if (globalScope) "múltiples continentes" else (state.countryById(targetId)?.name ?: "el mundo")
        return state.copy(
            activePathogen = activePat,
            countries = state.countries.map {
                if (it.id in targets) it.copy(hasPandemic = true, infectedPct = max(it.infectedPct, 6f), socialPanic = (it.socialPanic + 15f).coerceAtMost(100f))
                    .withHistory(date, "Brote de ${activePat.name} (${activePat.type.label})", true)
                else it
            },
            activeEffects = (state.activeEffects + fxList).takeLast(24),
            newsLog = prependNews(
                state.newsLog,
                listOf(NewsItem(nextId("n"), date, NewsCategory.LIFE, "PATÓGENO: '${activePat.name}' liberado en $label. Letalidad ${activePat.effectiveLethality().toInt()}%."))
            )
        )
    }

    fun toggleBorders(state: WorldState, countryId: String): WorldState {
        val c = state.countryById(countryId) ?: return state
        if (c.isExtinct) return state
        val nextClosed = !c.bordersClosed
        return state.copy(
            countries = state.countries.map {
                if (it.id == countryId) it.copy(bordersClosed = nextClosed)
                    .withHistory(state.currentDate, if (nextClosed) "Fronteras cerradas por decreto" else "Fronteras reabiertas")
                else it
            },
            newsLog = prependNews(
                state.newsLog,
                listOf(NewsItem(nextId("n"), state.currentDate, NewsCategory.DIPLOMACY, "FRONTERAS: ${c.name} ${if (nextClosed) "cierra" else "abre"} puertos y vuelos."))
            )
        )
    }

    // ==================== EXPANDED OMNIPOTENT GOD POWERS ====================

    fun applyGodPower(
        state: WorldState,
        power: GodPower,
        targetId: String?,
        globalScope: Boolean,
        random: Random = Random.Default
    ): WorldState {
        if (power == GodPower.INSPECT_COUNTRY || power == GodPower.DIRECT_EDITOR || power == GodPower.PATHOGEN_EDITOR) return state

        val date = state.currentDate
        val target = state.countryById(targetId)
        val applyGlobal = globalScope && power.supportsGlobal
        if (!applyGlobal && target == null) return state

        var next = state
        val effectsToAdd = mutableListOf<MapEffect>()
        val newsToAdd = mutableListOf<NewsItem>()

        fun fx(type: EffectType, lon: Float, lat: Float, isGlobal: Boolean = false, duration: Long = 2600L) {
            effectsToAdd.add(MapEffect(nextId("fx"), type, lon, lat, isGlobal, System.currentTimeMillis(), duration))
        }

        fun mutateLiving(transform: (CountryState) -> CountryState): WorldState = next.copy(
            countries = next.countries.map { c ->
                if (!c.isExtinct && (applyGlobal || c.id == target?.id)) transform(c) else c
            }
        )

        fun mutateAny(transform: (CountryState) -> CountryState): WorldState = next.copy(
            countries = next.countries.map { c ->
                if (applyGlobal || c.id == target?.id) transform(c) else c
            }
        )

        val scopeLabel = if (applyGlobal) "todo el planeta" else (target!!.displayName)

        when (power) {
            // ---------- 1. CLIMA ----------
            GodPower.ICE_AGE -> {
                next = next.copy(
                    globalTempC = (next.globalTempC - (if (applyGlobal) 4.2f else 1.2f)).coerceAtLeast(-45f),
                    iceAgeActive = true,
                    ashIndex = (next.ashIndex + 10f).coerceAtMost(100f)
                )
                next = mutateLiving { it.copy(foodProduction = (it.foodProduction - 25f).coerceAtLeast(0f), activeDisaster = "Era Glacial").withHistory(date, "Era Glacial iniciada", true) }
                fx(EffectType.ICE_AGE, target?.centerLon ?: 0f, target?.centerLat ?: 40f, isGlobal = true, duration = 3200L)
                newsToAdd.add(NewsItem(nextId("n"), date, NewsCategory.NATURE, "GLACIAL: Temperatura global cae a ${String.format("%.1f", next.globalTempC)}°C."))
            }
            GodPower.GLOBAL_WARMING -> {
                next = next.copy(
                    globalTempC = (next.globalTempC + (if (applyGlobal) 3.4f else 0.9f)).coerceAtMost(58f),
                    iceAgeActive = false
                )
                next = mutateLiving { it.copy(ecosystemHealth = (it.ecosystemHealth - 15f).coerceAtLeast(0f), foodProduction = (it.foodProduction - 18f).coerceAtLeast(0f), activeDisaster = "Calor Extremo").withHistory(date, "Calentamiento extremo", true) }
                fx(EffectType.HEATWAVE, target?.centerLon ?: 0f, target?.centerLat ?: 15f, isGlobal = applyGlobal)
                newsToAdd.add(NewsItem(nextId("n"), date, NewsCategory.NATURE, "CALENTAMIENTO: El planeta alcanza ${String.format("%.1f", next.globalTempC)}°C."))
            }
            GodPower.SOLAR_STORM -> {
                next = next.copy(solarStormDays = max(next.solarStormDays, if (applyGlobal) 45 else 20))
                next = mutateLiving { it.copy(energyAvailable = 0f, socialPanic = (it.socialPanic + 35f).coerceAtMost(100f), activeDisaster = "Apagón Solar").withHistory(date, "Tormenta Solar: apagón total", true) }
                fx(EffectType.SOLAR_STORM, 0f, 20f, isGlobal = true, duration = 3200L)
                newsToAdd.add(NewsItem(nextId("n"), date, NewsCategory.NATURE, "TORMENTA SOLAR: Colapso eléctrico y bloqueo de rutas aéreas en $scopeLabel."))
            }
            GodPower.MEGA_DROUGHT -> {
                next = mutateLiving { it.copy(foodProduction = 4f, hasFamine = true, ecosystemHealth = (it.ecosystemHealth - 28f).coerceAtLeast(0f), activeDisaster = "Megasequía").withHistory(date, "Megasequía y hambruna", true) }
                fx(EffectType.DROUGHT, target?.centerLon ?: 0f, target?.centerLat ?: 15f, isGlobal = applyGlobal)
                newsToAdd.add(NewsItem(nextId("n"), date, NewsCategory.NATURE, "MEGASEQUÍA: Cosechas arrasadas y hambruna en $scopeLabel."))
            }
            GodPower.SUPERVOLCANO -> {
                next = next.copy(
                    ashIndex = (next.ashIndex + (if (applyGlobal) 55f else 22f)).coerceAtMost(100f),
                    globalTempC = (next.globalTempC - (if (applyGlobal) 3.0f else 0.8f)).coerceAtLeast(-40f)
                )
                next = mutateAny {
                    val dead = it.isExtinct
                    it.copy(
                        craterCount = it.craterCount + 1,
                        populationMillions = if (dead) 0f else max(0f, it.populationMillions * 0.72f),
                        foodProduction = if (dead) 0f else (it.foodProduction - 35f).coerceAtLeast(0f),
                        activeDisaster = if (dead) "Tierra Deshabitada" else "Supervolcán"
                    ).withHistory(date, "Erupción de Supervolcán", true)
                }
                fx(EffectType.VOLCANO, target?.centerLon ?: 0f, target?.centerLat ?: 20f, isGlobal = applyGlobal, duration = 3000L)
                newsToAdd.add(NewsItem(nextId("n"), date, NewsCategory.NATURE, "SUPERVOLCÁN: Ceniza bloquea la luz solar en $scopeLabel."))
            }
            GodPower.FLOOD -> {
                next = mutateLiving { it.copy(gdpTrillions = max(0f, it.gdpTrillions * 0.82f), energyAvailable = (it.energyAvailable - 25f).coerceAtLeast(0f), populationMillions = max(0f, it.populationMillions * 0.94f), activeDisaster = "Diluvio").withHistory(date, "Diluvio catastrófico", true) }
                fx(EffectType.FLOOD, target?.centerLon ?: 0f, target?.centerLat ?: 10f, isGlobal = applyGlobal)
                newsToAdd.add(NewsItem(nextId("n"), date, NewsCategory.NATURE, "DILUVIO: Inundaciones históricas paralizan $scopeLabel."))
            }
            GodPower.RESTORE_ECOSYSTEM -> {
                if (applyGlobal) {
                    next = next.copy(globalTempC = 15.0f, ashIndex = 0f, iceAgeActive = false, solarStormDays = 0)
                }
                next = mutateAny {
                    it.copy(
                        ecosystemHealth = 100f,
                        radiationLevel = 0f,
                        craterCount = 0,
                        foodProduction = if (it.isExtinct) 0f else 95f,
                        energyAvailable = if (it.isExtinct) 0f else max(it.energyAvailable, 90f),
                        activeDisaster = if (it.isExtinct) "Tierra Deshabitada" else null
                    ).withHistory(date, "Clima y ecosistema restaurados")
                }
                fx(EffectType.BLESSING, target?.centerLon ?: 0f, target?.centerLat ?: 15f, isGlobal = applyGlobal)
                newsToAdd.add(NewsItem(nextId("n"), date, NewsCategory.NATURE, "CLIMA: Atmósfera limpia y temperatura estabilizada en $scopeLabel."))
            }

            // ---------- 2. VIDA ----------
            GodPower.BABY_BOOM -> {
                next = mutateLiving { it.copy(babyBoomMonths = 24, populationMillions = it.populationMillions * 1.18f, childrenPct = (it.childrenPct + 5f).coerceAtMost(48f), happiness = (it.happiness + 10f).coerceAtMost(100f)).withHistory(date, "Baby Boom masivo") }
                fx(EffectType.BOOM, target?.centerLon ?: 0f, target?.centerLat ?: 10f, isGlobal = applyGlobal)
                newsToAdd.add(NewsItem(nextId("n"), date, NewsCategory.LIFE, "BABY BOOM: Natalidad disparada en $scopeLabel."))
            }
            GodPower.CROP_BLIGHT -> {
                next = mutateLiving { it.copy(foodProduction = 0f, hasFamine = true, socialPanic = (it.socialPanic + 28f).coerceAtMost(100f), activeDisaster = "Plaga Agrícola").withHistory(date, "Plaga Agrícola: comida 0%", true) }
                fx(EffectType.DROUGHT, target?.centerLon ?: 0f, target?.centerLat ?: 15f, isGlobal = applyGlobal)
                newsToAdd.add(NewsItem(nextId("n"), date, NewsCategory.LIFE, "HAMBRUNA: Plaga agrícola destruye cosechas en $scopeLabel."))
            }
            GodPower.GENETIC_MUTATION -> {
                next = mutateLiving { it.copy(geneticResistance = (it.geneticResistance + 45f).coerceAtMost(100f), lifeExpectancy = (it.lifeExpectancy + 8f).coerceAtMost(120f)).withHistory(date, "Mutación genética de resistencia") }
                fx(EffectType.BLESSING, target?.centerLon ?: 0f, target?.centerLat ?: 15f, isGlobal = applyGlobal)
                newsToAdd.add(NewsItem(nextId("n"), date, NewsCategory.LIFE, "MUTACIÓN: Población de $scopeLabel adquiere resistencia al frío y radiación."))
            }
            GodPower.CURE_DISEASE -> {
                if (applyGlobal) next = next.copy(activePathogen = next.activePathogen.copy(isActive = false))
                next = mutateLiving { it.copy(hasPandemic = false, infectedPct = 0f, socialPanic = (it.socialPanic - 22f).coerceAtLeast(0f), happiness = (it.happiness + 12f).coerceAtMost(100f)).withHistory(date, "Vacuna universal aplicada") }
                fx(EffectType.BLESSING, target?.centerLon ?: 0f, target?.centerLat ?: 15f, isGlobal = applyGlobal)
                newsToAdd.add(NewsItem(nextId("n"), date, NewsCategory.LIFE, "CURA: Pandemias erradicadas en $scopeLabel."))
            }
            GodPower.PERFECT_HEALTH -> {
                next = mutateLiving { it.copy(isBlessed = true, hasPandemic = false, infectedPct = 0f, geneticResistance = 100f, lifeExpectancy = 120f, foodProduction = 100f).withHistory(date, "Bendición de Salud Perfecta") }
                fx(EffectType.BLESSING, target?.centerLon ?: 0f, target?.centerLat ?: 15f, isGlobal = applyGlobal)
                newsToAdd.add(NewsItem(nextId("n"), date, NewsCategory.DIVINE, "INMUNIDAD: $scopeLabel alcanza salud perfecta y longevidad máxima."))
            }

            // ---------- 3. POLÍTICA ----------
            GodPower.COUP_DETAT -> {
                next = mutateLiving {
                    if (it.populationMillions <= MIN_POP_FOR_COUP_M) it
                    else {
                        val revGov = GovernmentType.entries[random.nextInt(GovernmentType.entries.size)]
                        it.copy(government = revGov, stability = 22f, socialPanic = (it.socialPanic + 35f).coerceAtMost(100f), leaderName = "Junta de ${revGov.label}", hasUnrest = true)
                            .withHistory(date, "Golpe de Estado → ${revGov.label}", true)
                    }
                }
                fx(EffectType.WAR_FLASH, target?.centerLon ?: 0f, target?.centerLat ?: 15f, isGlobal = applyGlobal)
                newsToAdd.add(NewsItem(nextId("n"), date, NewsCategory.CONFLICT, "GOLPE DE ESTADO: Fuerzas internas derrocan el gobierno en $scopeLabel."))
            }
            GodPower.IDEOLOGICAL_REVOLUTION -> {
                val src = target ?: return state
                if (src.isExtinct) return state
                val entries = GovernmentType.entries
                val nextGov = entries[(entries.indexOf(src.government) + 1) % entries.size]
                next = mutateLiving { it.copy(government = nextGov, leaderName = "Régimen ${nextGov.label}").withHistory(date, "Ideología → ${nextGov.label}") }
                newsToAdd.add(NewsItem(nextId("n"), date, NewsCategory.DIPLOMACY, "POLÍTICA: ${src.name} adopta ${nextGov.label}."))
            }
            GodPower.DIPLOMATIC_PARANOIA -> {
                val living = next.countries.filter { !it.isExtinct }
                if (living.size >= 2) {
                    val picks = living.shuffled(random).take(if (applyGlobal) 8 else 2)
                    val anchor = if (!applyGlobal && target != null && !target.isExtinct) target else picks.first()
                    val rivals = picks.filter { it.id != anchor.id }
                    for (r in rivals.take(if (applyGlobal) 4 else 1)) {
                        next = startConflictBetween(next, anchor.id, r.id, "Paranoia Diplomática")
                    }
                    fx(EffectType.WAR_FLASH, anchor.centerLon, anchor.centerLat, isGlobal = applyGlobal)
                    newsToAdd.add(NewsItem(nextId("n"), date, NewsCategory.CONFLICT, "PARANOIA: Desconfianza total desata guerras entre aliados en $scopeLabel."))
                }
            }
            GodPower.DIVINE_FANATICISM -> {
                next = mutateLiving { it.copy(stability = 100f, socialPanic = 0f, happiness = 95f, presidentApproval = 100f, hasUnrest = false).withHistory(date, "Fanatismo Divino: estabilidad 100%") }
                fx(EffectType.BLESSING, target?.centerLon ?: 0f, target?.centerLat ?: 15f, isGlobal = applyGlobal)
                newsToAdd.add(NewsItem(nextId("n"), date, NewsCategory.DIVINE, "CULTO: Estabilidad absoluta en $scopeLabel por devoción divina."))
            }
            GodPower.WORLD_PEACE -> {
                next = next.copy(
                    conflicts = if (applyGlobal) emptyList() else next.conflicts.filterNot { it.attackerId == target?.id || it.defenderId == target?.id },
                    defconLevel = 5,
                    relations = if (applyGlobal) next.relations.mapValues { (_, v) -> max(v, 35f) } else next.relations
                )
                next = mutateLiving { it.copy(hasUnrest = false, socialPanic = (it.socialPanic - 25f).coerceAtLeast(0f), bordersClosed = false) }
                fx(EffectType.BLESSING, target?.centerLon ?: 0f, target?.centerLat ?: 15f, isGlobal = applyGlobal)
                newsToAdd.add(NewsItem(nextId("n"), date, NewsCategory.DIPLOMACY, "PAZ: Alto el fuego y apertura de fronteras en $scopeLabel."))
            }
            GodPower.UNITE_ANNEX -> {
                val src = target ?: return state
                if (src.isExtinct) return state
                val neighbor = findNearest(src, next.countries) { it.id != src.id && it.ownerId != src.id }
                if (neighbor != null) {
                    next = next.copy(
                        countries = next.countries.map {
                            when (it.id) {
                                neighbor.id -> it.copy(ownerId = src.id, colorHex = src.colorHex, isExtinct = false, name = if (it.isExtinct) "Provincia de ${src.name}" else it.name, populationMillions = if (it.isExtinct) max(0.5f, src.populationMillions * 0.05f) else it.populationMillions)
                                    .withHistory(date, "Integrado por ${src.name}")
                                src.id -> it.copy(gdpTrillions = it.gdpTrillions + neighbor.gdpTrillions * 0.45f).withHistory(date, "Anexión de ${neighbor.originalName}")
                                else -> it
                            }
                        },
                        activeArcs = (listOf(MapArc(src.id, neighbor.id, ArcType.COLONIZATION)) + next.activeArcs).take(38)
                    )
                    fx(EffectType.MEGASTRUCTURE, neighbor.centerLon, neighbor.centerLat)
                    newsToAdd.add(NewsItem(nextId("n"), date, NewsCategory.DIPLOMACY, "ANEXIÓN: ${src.name} absorbe el territorio de ${neighbor.originalName}."))
                }
            }

            // ---------- 4. ECO/TECH ----------
            GodPower.STOCK_CRASH -> {
                next = mutateLiving { it.copy(gdpTrillions = max(0f, it.gdpTrillions * 0.5f), gdpGrowthPct = -14f, hasRecession = true, socialPanic = (it.socialPanic + 30f).coerceAtMost(100f)).withHistory(date, "Crisis Bursátil (-50% PIB)", true) }
                fx(EffectType.CRASH, target?.centerLon ?: 0f, target?.centerLat ?: 15f, isGlobal = applyGlobal)
                newsToAdd.add(NewsItem(nextId("n"), date, NewsCategory.ECONOMY, "CRASH: Desplome bursátil hunde la economía en $scopeLabel."))
            }
            GodPower.HYPERINFLATION -> {
                next = mutateLiving { it.copy(publicDebtPct = (it.publicDebtPct + 180f).coerceAtMost(999f), happiness = (it.happiness - 30f).coerceAtLeast(0f), stability = (it.stability - 24f).coerceAtLeast(0f), hasRecession = true, socialPanic = (it.socialPanic + 34f).coerceAtMost(100f)).withHistory(date, "Hiperinflación descontrolada", true) }
                fx(EffectType.CRASH, target?.centerLon ?: 0f, target?.centerLat ?: 15f, isGlobal = applyGlobal)
                newsToAdd.add(NewsItem(nextId("n"), date, NewsCategory.ECONOMY, "INFLACIÓN: Moneda colapsa por hiperinflación en $scopeLabel."))
            }
            GodPower.COLD_FUSION -> {
                next = mutateLiving { it.copy(energyAvailable = 100f, infiniteResources = true, carbonEmissionsMt = 0f, ecosystemHealth = (it.ecosystemHealth + 20f).coerceAtMost(100f), techLevel = max(it.techLevel, 80f)).withHistory(date, "Fusión Fría: energía infinita") }
                fx(EffectType.MEGASTRUCTURE, target?.centerLon ?: 0f, target?.centerLat ?: 15f, isGlobal = applyGlobal)
                newsToAdd.add(NewsItem(nextId("n"), date, NewsCategory.TECH, "FUSIÓN FRÍA: Energía limpia e infinita activada en $scopeLabel."))
            }
            GodPower.AI_SINGULARITY -> {
                next = mutateLiving {
                    val rebelRisk = random.nextFloat() < 0.25f
                    it.copy(
                        techLevel = 100f,
                        militaryPower = max(it.militaryPower, 92f),
                        government = if (rebelRisk) GovernmentType.TECHNOCRACY else it.government,
                        socialPanic = if (rebelRisk) (it.socialPanic + 28f).coerceAtMost(100f) else it.socialPanic
                    ).withHistory(date, if (rebelRisk) "Singularidad de IA (rebelión parcial)" else "Singularidad de IA alcanzada")
                }
                fx(EffectType.MEGASTRUCTURE, target?.centerLon ?: 0f, target?.centerLat ?: 15f, isGlobal = applyGlobal)
                newsToAdd.add(NewsItem(nextId("n"), date, NewsCategory.TECH, "SINGULARIDAD: IA supera inteligencia humana en $scopeLabel."))
            }
            GodPower.SPACE_PROGRAM -> {
                next = mutateLiving { it.copy(hasSpaceProgram = true, megastructures = (it.megastructures + "Arca Espacial").distinct(), techLevel = max(it.techLevel, 75f)).withHistory(date, "Programa Espacial de evacuación iniciado") }
                fx(EffectType.MEGASTRUCTURE, target?.centerLon ?: 0f, target?.centerLat ?: 15f, isGlobal = applyGlobal)
                newsToAdd.add(NewsItem(nextId("n"), date, NewsCategory.TECH, "ESPACIO: Arcas de evacuación construidas en $scopeLabel."))
            }
            GodPower.ECONOMIC_BOOM -> {
                next = mutateLiving { it.copy(gdpTrillions = (it.gdpTrillions * 1.6f).coerceAtMost(999f), gdpGrowthPct = 9.5f, hasRecession = false, energyAvailable = max(it.energyAvailable, 88f), happiness = (it.happiness + 12f).coerceAtMost(100f)).withHistory(date, "Auge económico histórico") }
                fx(EffectType.BOOM, target?.centerLon ?: 0f, target?.centerLat ?: 15f, isGlobal = applyGlobal)
                newsToAdd.add(NewsItem(nextId("n"), date, NewsCategory.ECONOMY, "AUGE: Expansión productiva récord en $scopeLabel."))
            }

            // ---------- 5. DIVINO ----------
            GodPower.METEOR_STRIKE -> {
                next = next.copy(
                    ashIndex = (next.ashIndex + (if (applyGlobal) 45f else 14f)).coerceAtMost(100f),
                    globalTempC = (next.globalTempC - (if (applyGlobal) 4.0f else 0.7f)).coerceAtLeast(-45f)
                )
                next = mutateAny { c ->
                    val nextPop = if (applyGlobal) max(0f, c.populationMillions * 0.45f) else 0f // direct strike obliterates single nation
                    val base = c.copy(
                        craterCount = c.craterCount + 1,
                        radiationLevel = (c.radiationLevel + 55f).coerceAtMost(100f),
                        ecosystemHealth = (c.ecosystemHealth - 50f).coerceAtLeast(0f)
                    )
                    if (nextPop <= EXTINCTION_THRESHOLD_M) enforceExtinction(base, date)
                    else base.copy(populationMillions = nextPop, energyAvailable = (c.energyAvailable - 50f).coerceAtLeast(0f), activeDisaster = "Cráter de Meteorito").withHistory(date, "Impacto de meteorito", true)
                }
                fx(EffectType.METEOR, target?.centerLon ?: 0f, target?.centerLat ?: 20f, isGlobal = applyGlobal, duration = 3000L)
                newsToAdd.add(NewsItem(nextId("n"), date, NewsCategory.DIVINE, "IMPACTO CÓSMICO: Meteorito golpea $scopeLabel dejando cráter y radiación."))
            }
            GodPower.MEGA_EARTHQUAKE -> {
                next = mutateLiving { it.copy(populationMillions = max(0f, it.populationMillions * 0.72f), gdpTrillions = max(0f, it.gdpTrillions * 0.5f), energyAvailable = (it.energyAvailable - 65f).coerceAtLeast(0f), stability = (it.stability - 35f).coerceAtLeast(0f), activeDisaster = "Sismo Escala 10").withHistory(date, "Terremoto Escala 10", true) }
                fx(EffectType.EARTHQUAKE, target?.centerLon ?: 0f, target?.centerLat ?: 15f, isGlobal = applyGlobal)
                newsToAdd.add(NewsItem(nextId("n"), date, NewsCategory.DIVINE, "SISMO 10: Terremoto apocalíptico devasta $scopeLabel."))
            }
            GodPower.GOLDEN_UTOPIA -> {
                if (applyGlobal) {
                    next = next.copy(globalTempC = 15.0f, ashIndex = 0f, iceAgeActive = false, solarStormDays = 0, conflicts = emptyList(), defconLevel = 5)
                }
                next = mutateLiving {
                    it.copy(
                        isBlessed = true, hasPandemic = false, hasFamine = false, hasRecession = false, hasUnrest = false,
                        infectedPct = 0f, activeDisaster = null, radiationLevel = 0f, socialPanic = 0f,
                        foodProduction = 100f, energyAvailable = 100f, happiness = 100f, stability = 100f,
                        ecosystemHealth = 100f, lifeExpectancy = 115f, techLevel = max(it.techLevel, 95f), bordersClosed = false
                    ).withHistory(date, "Utopía Dorada")
                }
                fx(EffectType.BLESSING, target?.centerLon ?: 0f, target?.centerLat ?: 15f, isGlobal = applyGlobal, duration = 3000L)
                newsToAdd.add(NewsItem(nextId("n"), date, NewsCategory.DIVINE, "UTOPÍA: 100% comida, energía, salud y paz en $scopeLabel."))
            }
            GodPower.RESTORE_TERRITORY -> {
                val src = target ?: return state
                val base = baselineById[src.id] ?: src
                next = next.copy(
                    countries = next.countries.map { if (it.id == src.id) base.withHistory(date, "Restaurado a línea base 2026") else it },
                    conflicts = next.conflicts.filterNot { it.attackerId == src.id || it.defenderId == src.id }
                )
                fx(EffectType.BLESSING, src.centerLon, src.centerLat)
                newsToAdd.add(NewsItem(nextId("n"), date, NewsCategory.DIVINE, "RESTAURACIÓN: ${base.originalName} regresa a su estado original de 2026."))
            }
            GodPower.DOOMSDAY -> {
                next = next.copy(
                    globalTempC = -12.0f,
                    ashIndex = 92f,
                    solarStormDays = 60,
                    iceAgeActive = true,
                    activePathogen = next.activePathogen.copy(isActive = true, lethality = 75f, infectivity = 88f)
                )
                next = mutateLiving {
                    it.copy(
                        isBlessed = false,
                        craterCount = it.craterCount + 1,
                        radiationLevel = (it.radiationLevel + 70f).coerceAtMost(100f),
                        populationMillions = max(0f, it.populationMillions * 0.25f),
                        foodProduction = 0f,
                        energyAvailable = 0f,
                        hasPandemic = true,
                        infectedPct = 65f,
                        hasFamine = true,
                        socialPanic = 98f,
                        stability = 12f,
                        activeDisaster = "Juicio Final"
                    ).withHistory(date, "Juicio Final desatado", true)
                }
                fx(EffectType.METEOR, target?.centerLon ?: 0f, target?.centerLat ?: 20f, isGlobal = true, duration = 3500L)
                newsToAdd.add(NewsItem(nextId("n"), date, NewsCategory.DIVINE, "JUICIO FINAL: Invierno nuclear, radiación y pandemia global sobre $scopeLabel."))
            }
            else -> {}
        }

        return refreshArcsAndGlobalMetrics(
            next.copy(
                activeEffects = (next.activeEffects + effectsToAdd).takeLast(28),
                newsLog = prependNews(next.newsLog, newsToAdd)
            )
        )
    }

    fun applyDirectEdit(
        state: WorldState,
        countryId: String,
        populationMillions: Float,
        gdpTrillions: Float,
        happiness: Float,
        militaryPower: Float,
        stability: Float,
        techLevel: Float
    ): WorldState {
        val date = state.currentDate
        val updated = state.countries.map { c ->
            if (c.id != countryId) c
            else if (populationMillions <= EXTINCTION_THRESHOLD_M) {
                enforceExtinction(c, date)
            } else {
                c.copy(
                    isExtinct = false,
                    name = if (c.isExtinct) c.originalName else c.name,
                    populationMillions = populationMillions.coerceIn(0f, 8000f),
                    gdpTrillions = gdpTrillions.coerceIn(0f, 999f),
                    happiness = happiness.coerceIn(0f, 100f),
                    militaryPower = militaryPower.coerceIn(0f, 100f),
                    stability = stability.coerceIn(0f, 100f),
                    techLevel = techLevel.coerceIn(0f, 100f),
                    foodProduction = if (c.isExtinct) 80f else c.foodProduction,
                    energyAvailable = if (c.isExtinct) 80f else c.energyAvailable
                ).withHistory(date, "Edición divina manual")
            }
        }
        return refreshArcsAndGlobalMetrics(state.copy(countries = updated))
    }

    fun applyDirectEdits(
        state: WorldState,
        countryId: String,
        transform: (CountryState) -> CountryState
    ): WorldState {
        val date = state.currentDate
        val updated = state.countries.map { c ->
            if (c.id != countryId) c
            else {
                val edited = transform(c)
                if (edited.populationMillions <= EXTINCTION_THRESHOLD_M) {
                    enforceExtinction(edited, date)
                } else {
                    edited.copy(
                        isExtinct = false,
                        name = if (c.isExtinct) c.originalName else edited.name,
                        foodProduction = if (c.isExtinct) max(edited.foodProduction, 75f) else edited.foodProduction,
                        energyAvailable = if (c.isExtinct) max(edited.energyAvailable, 75f) else edited.energyAvailable,
                        activeDisaster = if (c.isExtinct) null else edited.activeDisaster
                    )
                }
            }
        }
        return refreshArcsAndGlobalMetrics(state.copy(countries = updated))
    }

    fun negotiatePeace(state: WorldState, conflictId: String): WorldState {
        val conflict = state.conflicts.firstOrNull { it.id == conflictId } ?: return state
        return refreshArcsAndGlobalMetrics(
            state.copy(
                conflicts = state.conflicts.filterNot { it.id == conflictId },
                relations = state.relations + (WorldState.pairKey(conflict.attackerId, conflict.defenderId) to 20f),
                newsLog = prependNews(
                    state.newsLog,
                    listOf(NewsItem(nextId("n"), state.currentDate, NewsCategory.DIPLOMACY, "PAZ: Acuerdo de alto el fuego ${conflict.attackerId}-${conflict.defenderId}."))
                )
            )
        )
    }

    fun annexCountry(state: WorldState, winnerId: String, loserId: String): WorldState {
        val w = state.countryById(winnerId) ?: return state
        val l = state.countryById(loserId) ?: return state
        if (w.isExtinct || w.id == l.id) return state
        return refreshArcsAndGlobalMetrics(
            state.copy(
                countries = state.countries.map {
                    when (it.id) {
                        l.id -> it.copy(
                            ownerId = w.id,
                            colorHex = w.colorHex,
                            isExtinct = false,
                            name = if (it.isExtinct) "Colonia de ${w.name}" else it.name,
                            populationMillions = if (it.isExtinct) max(0.25f, w.populationMillions * 0.04f) else it.populationMillions
                        ).withHistory(state.currentDate, "Anexionado por ${w.name}")
                        w.id -> it.copy(gdpTrillions = it.gdpTrillions + l.gdpTrillions * 0.35f)
                            .withHistory(state.currentDate, "Anexión de ${l.originalName}")
                        else -> it
                    }
                },
                conflicts = state.conflicts.filterNot {
                    (it.attackerId == winnerId && it.defenderId == loserId) ||
                        (it.attackerId == loserId && it.defenderId == winnerId)
                },
                activeArcs = (listOf(MapArc(w.id, l.id, ArcType.COLONIZATION)) + state.activeArcs).take(36),
                newsLog = prependNews(
                    state.newsLog,
                    listOf(NewsItem(nextId("n"), state.currentDate, NewsCategory.CONFLICT, "ANEXIÓN: ${w.name} toma control total de ${l.originalName}."))
                )
            )
        )
    }

    fun signTradeTreaty(state: WorldState, idA: String, idB: String): WorldState {
        val a = state.countryById(idA) ?: return state
        val b = state.countryById(idB) ?: return state
        if (a.isExtinct || b.isExtinct || state.hasTreaty(idA, idB, TreatyType.FREE_TRADE)) return state
        return refreshArcsAndGlobalMetrics(
            state.copy(
                treaties = (state.treaties + Treaty(nextId("ft"), idA, idB, TreatyType.FREE_TRADE, state.currentDate)).takeLast(45),
                relations = state.relations + (WorldState.pairKey(idA, idB) to (state.relationBetween(idA, idB) + 25f).coerceAtMost(100f)),
                newsLog = prependNews(
                    state.newsLog,
                    listOf(NewsItem(nextId("n"), state.currentDate, NewsCategory.ECONOMY, "COMERCIO: Tratado bilateral entre ${a.name} y ${b.name}."))
                )
            )
        )
    }

    fun triggerMassMigration(state: WorldState, srcId: String): WorldState {
        val src = state.countryById(srcId) ?: return state
        if (src.isExtinct) return state
        val dest = findNearest(src, state.countries) { !it.isExtinct && !it.bordersClosed && it.id != src.id } ?: return state
        val moved = max(0.05f, src.populationMillions * 0.18f)
        return refreshArcsAndGlobalMetrics(
            state.copy(
                countries = state.countries.map {
                    when (it.id) {
                        src.id -> {
                            val rem = max(0f, it.populationMillions - moved)
                            if (rem <= EXTINCTION_THRESHOLD_M) enforceExtinction(it, state.currentDate)
                            else it.copy(populationMillions = rem).withHistory(state.currentDate, "Éxodo hacia ${dest.name}")
                        }
                        dest.id -> it.copy(populationMillions = it.populationMillions + moved)
                            .withHistory(state.currentDate, "Llegada de refugiados desde ${src.name}")
                        else -> it
                    }
                },
                activeArcs = (listOf(MapArc(src.id, dest.id, ArcType.MIGRATION)) + state.activeArcs).take(36),
                newsLog = prependNews(
                    state.newsLog,
                    listOf(NewsItem(nextId("n"), state.currentDate, NewsCategory.LIFE, "MIGRACIÓN: Caravana masiva sale de ${src.name} rumbo a ${dest.name}."))
                )
            )
        )
    }

    fun startConflictBetween(state: WorldState, attackerId: String, defenderId: String, reason: String): WorldState {
        val a = state.countryById(attackerId) ?: return state
        val d = state.countryById(defenderId) ?: return state
        if (a.isExtinct || d.isExtinct || state.isAtWar(attackerId, defenderId)) return state
        val conflict = ActiveConflict(nextId("war"), attackerId, defenderId, state.currentDate, 0.78f, 50f)
        return refreshArcsAndGlobalMetrics(
            state.copy(
                conflicts = state.conflicts + conflict,
                relations = state.relations + (WorldState.pairKey(attackerId, defenderId) to -92f),
                newsLog = prependNews(state.newsLog, listOf(NewsItem(nextId("n"), state.currentDate, NewsCategory.CONFLICT, "GUERRA: ${a.name} vs ${d.name} ($reason).")))
            )
        )
    }

    fun refreshArcsAndGlobalMetrics(state: WorldState): WorldState {
        val solarActive = state.solarStormDays > 0
        val byId = state.countries.associateBy { it.id }
        val arcs = mutableListOf<MapArc>()

        if (!solarActive) {
            for (t in state.treaties.takeLast(14)) {
                val a = byId[t.countryA]
                val b = byId[t.countryB]
                if (a != null && b != null && !a.isExtinct && !b.isExtinct && !a.bordersClosed && !b.bordersClosed) {
                    arcs.add(MapArc(t.countryA, t.countryB, if (t.type == TreatyType.MILITARY_ALLIANCE) ArcType.ALLIANCE else ArcType.TRADE))
                }
            }
        }
        for (c in state.conflicts) {
            val a = byId[c.attackerId]
            val d = byId[c.defenderId]
            if (a != null && d != null && !a.isExtinct && !d.isExtinct) {
                arcs.add(MapArc(c.attackerId, c.defenderId, ArcType.MISSILE))
            }
        }
        // Keep recent migration/colonization arcs between valid entities
        for (old in state.activeArcs.filter { it.type == ArcType.COLONIZATION || it.type == ArcType.MIGRATION }.take(8)) {
            if (byId[old.fromId]?.isExtinct == false) arcs.add(old)
        }
        // Show active contagion arcs
        val infected = state.countries.filter { !it.isExtinct && it.hasPandemic && !it.bordersClosed }.take(4)
        if (!solarActive) {
            for (src in infected) {
                val dst = findNearest(src, state.countries) { !it.isExtinct && !it.bordersClosed && it.id != src.id }
                if (dst != null) arcs.add(MapArc(src.id, dst.id, ArcType.CONTAGION))
            }
        }

        val living = state.countries.filter { !it.isExtinct }
        val extinctCount = state.countries.size - living.size
        val worldGdp = living.sumOf { it.gdpTrillions.toDouble() }.toFloat()
        val worldPopB = living.sumOf { it.populationMillions.toDouble() }.toFloat() / 1000f
        val infectedM = living.sumOf { (it.populationMillions * (it.infectedPct / 100f)).toDouble() }.toFloat()
        val warCount = state.conflicts.size

        val status = when {
            extinctCount >= 40 || worldPopB < 1.5f || state.ashIndex > 70f || state.globalTempC < 2f || state.globalTempC > 34f -> GlobalStatus.EXTINCION
            warCount >= 4 -> GlobalStatus.GUERRA_MUNDIAL
            warCount >= 1 || living.any { it.hasPandemic } || state.solarStormDays > 0 || extinctCount > 0 -> GlobalStatus.TENSION
            else -> GlobalStatus.PAZ
        }
        val defcon = when (status) {
            GlobalStatus.EXTINCION -> 1
            GlobalStatus.GUERRA_MUNDIAL -> 2
            GlobalStatus.TENSION -> 3
            GlobalStatus.PAZ -> 5
        }

        return state.copy(
            activeArcs = arcs.take(36),
            worldGdpTrillions = worldGdp,
            worldPopulationBillions = worldPopB,
            extinctCount = extinctCount,
            totalInfectedMillions = infectedM,
            globalStatus = status,
            defconLevel = defcon
        )
    }

    private fun findNearest(
        src: CountryState,
        list: List<CountryState>,
        predicate: (CountryState) -> Boolean
    ): CountryState? {
        var best: CountryState? = null
        var bestDist = Float.MAX_VALUE
        for (cand in list) {
            if (!predicate(cand)) continue
            val dx = cand.centerLon - src.centerLon
            val dy = cand.centerLat - src.centerLat
            val d = sqrt(dx * dx + dy * dy)
            if (d < bestDist) {
                bestDist = d
                best = cand
            }
        }
        return best
    }

    private fun prependNews(existing: List<NewsItem>, incoming: List<NewsItem>): List<NewsItem> =
        if (incoming.isEmpty()) existing else (incoming + existing).take(48)
}
