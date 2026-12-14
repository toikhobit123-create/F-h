package com.example.engine

import com.example.model.CardCatalog
import com.example.model.CardType
import com.example.model.Keyword
import com.example.model.UnitOnBoard
import com.example.model.isBaronNashorCardId
import com.example.model.isLurker
import com.example.model.isXersai
import kotlin.random.Random

internal object CombatResolutionEngine {

    fun getConstellationTargets(
        state: CombatState,
        polarity: CombatEngine.ConstellationEffectPolarity,
        restrictToIds: Set<String>? = null
    ): List<UnitOnBoard> {
        val pool = when (polarity) {
            CombatEngine.ConstellationEffectPolarity.DEBUFF -> state.enemyBoard
            CombatEngine.ConstellationEffectPolarity.BUFF -> state.playerBoard
        }
        return pool.filter { unit ->
            unit.template.type != CardType.LANDMARK &&
                (restrictToIds == null || restrictToIds.contains(unit.instanceId))
        }
    }

    fun applyEnemyAttackConstellationPowers(
        state: CombatState,
        enemyAttackerIds: List<String>,
        logs: MutableList<String>
    ): CombatState {
        var s = state

        // Anivia 6★: Khi kẻ địch tấn công, Đóng Băng kẻ địch mạnh nhất (chỉ tác động lên phe địch)
        if (s.championId == "champ_anivia" && s.starLevel >= 6) {
            val attackerSet = enemyAttackerIds.toSet()
            val attackingEnemies = getConstellationTargets(s, CombatEngine.ConstellationEffectPolarity.DEBUFF, attackerSet)
            val enemyCandidates = attackingEnemies.ifEmpty {
                getConstellationTargets(s, CombatEngine.ConstellationEffectPolarity.DEBUFF)
            }
            val strongestEnemy = enemyCandidates
                .filter { !it.isFrostbitten }
                .maxWithOrNull(compareBy<UnitOnBoard> { it.effectivePower }.thenBy { it.health })
                ?: enemyCandidates.maxWithOrNull(compareBy<UnitOnBoard> { it.effectivePower }.thenBy { it.health })

            if (strongestEnemy != null) {
                s = frostbiteUnit(
                    state = s,
                    unitId = strongestEnemy.instanceId,
                    isEnemy = true,
                    isSpell = false,
                    fromAllyEffect = false,
                    logs = logs
                )
                logs.add("Tường Băng (Anivia 6★): Đóng Băng kẻ địch mạnh nhất (${strongestEnemy.template.name})!")
            }
        }

        return s
    }

    // --- ATTACK & BLOCK DECLARATION ---

    fun enterAttackDeclaration(state: CombatState): CombatState {
        if (state.priorityHolder != PriorityHolder.PLAYER ||
            state.phase != CombatPhase.MAIN_ACTION_PHASE ||
            !state.playerHasAttackToken ||
            state.spellStack.isNotEmpty() ||
            state.attackingUnitIds.isNotEmpty() ||
            state.playerBoard.none { it.canAttack }
        ) return state
        return state.copy(
            phase = CombatPhase.COMBAT_DECLARE_ATTACK_PHASE,
            playerInitiatedCombat = true,
            blockCommitted = false,
            playerCastSpellInBlock = false,
            enemyCastBurstInBlock = false,
            playerFastSpellUsedInCombat = false,
            enemyFastSpellUsedInCombat = false,
            attackingUnitIds = emptyList(),
            blockPairings = emptyMap(),
            confirmedBlockedAttackerIds = emptySet(),
            challengedPairings = emptyMap(),
            lockedBlockAttackerIds = emptySet(),
            selectedAttackerForChallenger = null
        )
    }

    fun cancelAttackDeclaration(state: CombatState): CombatState {
        if (state.priorityHolder != PriorityHolder.PLAYER ||
            state.phase != CombatPhase.COMBAT_DECLARE_ATTACK_PHASE ||
            state.spellStack.isNotEmpty()
        ) return state
        return state.copy(
            phase = CombatPhase.MAIN_ACTION_PHASE,
            attackingUnitIds = emptyList(),
            blockPairings = emptyMap(),
            confirmedBlockedAttackerIds = emptySet(),
            challengedPairings = emptyMap(),
            lockedBlockAttackerIds = emptySet(),
            selectedAttackerForChallenger = null,
            playerFastSpellUsedInCombat = false,
            enemyFastSpellUsedInCombat = false
        )
    }

    fun toggleUnitAttack(state: CombatState, unitId: String): CombatState {
        if (state.priorityHolder != PriorityHolder.PLAYER ||
            state.phase != CombatPhase.COMBAT_DECLARE_ATTACK_PHASE ||
            !state.playerHasAttackToken ||
            !state.playerInitiatedCombat ||
            state.spellStack.isNotEmpty()
        ) return state
        val unit = state.playerBoard.find { it.instanceId == unitId } ?: return state
        if (!unit.canAttack) return state

        val current = state.attackingUnitIds.toMutableList()
        val updatedChallenges = state.challengedPairings.toMutableMap()
        var nextSelected = state.selectedAttackerForChallenger
        if (current.contains(unitId)) {
            current.remove(unitId)
            updatedChallenges.remove(unitId)
            if (nextSelected == unitId) nextSelected = null
        } else {
            current.add(unitId)
        }
        return state.copy(
            attackingUnitIds = current,
            challengedPairings = updatedChallenges,
            selectedAttackerForChallenger = nextSelected
        )
    }

    fun selectChallengerAttacker(state: CombatState, attackerId: String?): CombatState {
        if (state.priorityHolder != PriorityHolder.PLAYER ||
            state.phase != CombatPhase.COMBAT_DECLARE_ATTACK_PHASE ||
            !state.playerHasAttackToken ||
            !state.playerInitiatedCombat ||
            state.spellStack.isNotEmpty()
        ) return state
        if (attackerId == null) return state.copy(selectedAttackerForChallenger = null)
        val unit = state.playerBoard.find { it.instanceId == attackerId } ?: return state
        val hasVulnerableTarget = state.enemyBoard.any {
            (it.keywords.contains(Keyword.VULNERABLE) || it.keywords.contains(Keyword.AGITATED)) && it.canBeChallenged
        }
        if ((!unit.keywords.contains(Keyword.CHALLENGER) && !hasVulnerableTarget) ||
            !state.attackingUnitIds.contains(attackerId)
        ) return state
        val toggled = if (state.selectedAttackerForChallenger == attackerId) null else attackerId
        return state.copy(selectedAttackerForChallenger = toggled)
    }

    fun assignChallengerTarget(state: CombatState, attackerId: String, enemyId: String): CombatState {
        if (state.priorityHolder != PriorityHolder.PLAYER ||
            state.phase != CombatPhase.COMBAT_DECLARE_ATTACK_PHASE ||
            !state.playerHasAttackToken ||
            !state.playerInitiatedCombat ||
            state.spellStack.isNotEmpty()
        ) return state
        val atk = state.playerBoard.find { it.instanceId == attackerId } ?: return state
        val enemy = state.enemyBoard.find { it.instanceId == enemyId } ?: return state
        if (!state.attackingUnitIds.contains(attackerId)) return state
        if (!atk.keywords.contains(Keyword.CHALLENGER) &&
            !enemy.keywords.contains(Keyword.VULNERABLE) &&
            !enemy.keywords.contains(Keyword.AGITATED)
        ) return state
        if (!enemy.canBeChallenged) return state

        val updated = state.challengedPairings.toMutableMap()
        updated.entries.find { it.value == enemyId }?.let { updated.remove(it.key) }
        updated[attackerId] = enemyId
        return state.copy(
            challengedPairings = updated,
            selectedAttackerForChallenger = null
        )
    }

    fun clearChallengerTarget(state: CombatState, attackerId: String): CombatState {
        if (state.priorityHolder != PriorityHolder.PLAYER ||
            state.phase != CombatPhase.COMBAT_DECLARE_ATTACK_PHASE
        ) return state
        val updated = state.challengedPairings.toMutableMap()
        updated.remove(attackerId)
        return state.copy(challengedPairings = updated)
    }

    fun commitPlayerAttack(state: CombatState, rng: Random = Random.Default): CombatState {
        if (state.priorityHolder != PriorityHolder.PLAYER ||
            state.phase != CombatPhase.COMBAT_DECLARE_ATTACK_PHASE ||
            !state.playerHasAttackToken ||
            !state.playerInitiatedCombat ||
            state.attackingUnitIds.isEmpty()
        ) return state

        var s = state
        val activeRng = CombatEngine.resolveRng(s, rng)
        val logs = s.combatLog.toMutableList()
        val attackers = s.attackingUnitIds.mapNotNull { id -> s.playerBoard.find { it.instanceId == id } }

        // Check Scout Rally
        val allScout = attackers.all { it.keywords.contains(Keyword.SCOUT) }
        val scoutRally = allScout && !s.scoutUsedThisRound

        // Reveal Disguise on attacking units
        if (attackers.any { it.disguisedAs != null }) {
            val atkSet = s.attackingUnitIds.toSet()
            s = s.copy(playerBoard = s.playerBoard.map { u ->
                if (u.instanceId in atkSet && u.disguisedAs != null) u.copy(disguisedAs = null) else u
            })
        }

        // 1. Lurk: check top of deck when a Lurker attacks (once per round)
        s = triggerPlayerLurkIfEligible(s, attackers, logs)

        // 2. Hallowed: grant +X|+0 this round to the leftmost attacking ally
        s = applyHallowedAttackBuff(s, s.attackingUnitIds, playerIsAttacking = true, logs = logs)

        // 3. Support: each attacker with Support buffs the ally immediately to its right (left-to-right)
        s = applyAttackSupportBuffs(s, s.attackingUnitIds, playerIsAttacking = true, logs = logs)

        // Guinsoo's Rageblade, Whirling Blade, Twin Drakehounds, Shock & Awe & Ashe Attack triggers
        attackers.forEach { atk ->
            if (atk.template.isChampion && s.equippedRelics.any { it.attackGainPlusOnePlusOne }) {
                s = s.copy(playerBoard = s.playerBoard.map {
                    if (it.instanceId == atk.instanceId) it.copy(power = it.power + 1, health = it.health + 1, maxHealth = it.maxHealth + 1) else it
                })
            }
            if (atk.template.isChampion && s.equippedRelics.any { it.id == "R0160" }) {
                s = dealDamageToEnemyNexus(s, 1, logs)
                s.enemyBoard.toList().forEach { e ->
                    s = damageUnit(s, e.instanceId, isEnemy = true, damage = 1, isSpell = false, logs = logs, rng = activeRng)
                }
            }
            if (atk.template.isChampion && s.equippedRelics.any { it.id == "R0120" }) {
                s = dealDamageToEnemyNexus(s, 2, logs)
            }
            if (atk.template.cost <= 1 && s.equippedRelics.any { it.id == "R0100" }) {
                s = dealDamageToEnemyNexus(s, 1, logs)
            }
            if (atk.template.id == "card_ashe" && !atk.isSilenced) {
                val eligible = s.enemyBoard.filter { it.template.type != CardType.LANDMARK }
                val target = eligible.filter { !it.isFrostbitten }.maxByOrNull { it.effectivePower }
                    ?: eligible.maxByOrNull { it.effectivePower }
                if (target != null) {
                    s = frostbiteUnit(s, target.instanceId, isEnemy = true, isSpell = false, fromAllyEffect = false, logs = logs)
                }
            }
            if (atk.template.id == "card_yadulsk_snowdog" && !atk.isSilenced) {
                s = RoundEngine.grantStatsToDeckUnits(
                    state = s,
                    count = 2,
                    powerGain = 1,
                    healthGain = 1,
                    logs = logs,
                    sourceLabel = atk.template.name
                )
            }
            if (atk.template.id == "card_tahm_kench" && atk.isLeveledUp && !atk.isSilenced) {
                s = resolveTahmKenchObliterateAndRelease(s, atk.instanceId, releaseAllies = true, logs = logs)
            }
            if (atk.template.id == "card_reksai" && !atk.isSilenced) {
                s = grantLurkEverywhereBuff(s, forPlayer = true, amount = 1)
                logs.add("${atk.template.name} Tấn Công: Ban +1|+0 cho tất cả đồng minh Kẻ Rình Rập ở mọi nơi!")
            }
            if (atk.template.id == "card_xerxareth" && !atk.isSilenced) {
                s = applyXerxarethAttackTrigger(s, atk.instanceId, isPlayer = true, logs = logs)
            }
            if (atk.template.id == "card_than_ve_diet_vong" && !atk.isSilenced) {
                s = triggerWatcherObliterateDeck(s, attackerIsPlayer = true, logs = logs)
            }
            if (!atk.isSilenced) {
                if (atk.equippedGear?.id == "card_imp_fishing_rod") {
                    s = s.copy(playerSpellMana = minOf(3, s.playerSpellMana + 1))
                    logs.add("${atk.equippedGear.name} (${atk.template.name}): Nhận 1 năng lượng bài phép!")
                }
                val attackPuffcaps = atk.attachedItems.sumOf { it.onAttackPlantPuffcaps }
                if (attackPuffcaps > 0) {
                    s = s.copy(enemyDeckTrapsCount = s.enemyDeckTrapsCount + attackPuffcaps)
                    logs.add("Chuyển Phát Đặc Biệt (${atk.template.name}): Gài $attackPuffcaps Nấm Độc vào bộ bài đối thủ!")
                }
            }
        }
        if (!s.mordekaiserAttackDrainActive &&
            attackers.any { it.template.id == "card_mordekaiser" && !it.isSilenced && (it.isLeveledUp || it.isLevel3) }
        ) {
            s = s.copy(mordekaiserAttackDrainActive = true)
            logs.add("Mordekaiser (Tấn Công): Cho tới hết trận đấu, Hấp Thụ 1 Máu từ Nhà Chính địch mỗi khi ngươi thủ tiêu 1 bài quân!")
        }
        // Xin Zhao challenge progress, target tracking (4★), and Lv2 temporary +1|+1
        val xinAttackersWithChallenge = attackers.mapNotNull { atk ->
            if (atk.template.id == "card_xin_zhao" && !atk.isSilenced) {
                val challengedId = s.challengedPairings[atk.instanceId]
                val validTarget = challengedId != null && s.enemyBoard.any { it.instanceId == challengedId && it.canBeChallenged }
                if (validTarget && challengedId != null) Triple(atk.instanceId, challengedId, atk.isLeveledUp) else null
            } else null
        }
        if (xinAttackersWithChallenge.isNotEmpty()) {
            val challengedXinIds = xinAttackersWithChallenge.map { it.first }.toSet()
            val wasAlreadyLv2ById = xinAttackersWithChallenge.associate { it.first to it.third }
            val nextTargets = s.xinZhaoChallengedTargets + xinAttackersWithChallenge.associate { it.first to it.second }
            s = s.copy(
                xinZhaoChallengedTargets = nextTargets,
                playerBoard = s.playerBoard.map { u ->
                    if (u.instanceId in challengedXinIds && !u.isLeveledUp && !u.isSilenced) {
                        u.copy(levelProgress = u.levelProgress + 1)
                    } else u
                }
            )
            s = ChampionLevelUpEngine.checkChampionLevelUps(s, logs)
            val lv2XinToBuff = challengedXinIds.filter { id -> wasAlreadyLv2ById[id] == true }.toSet()
            if (lv2XinToBuff.isNotEmpty()) {
                val nextTempPow = s.roundTempPowerBuffs.toMutableMap()
                val nextTempHp = s.roundTempHealthBuffs.toMutableMap()
                s = s.copy(
                    playerBoard = s.playerBoard.map { u ->
                        if (u.instanceId in lv2XinToBuff && u.isLeveledUp && !u.isSilenced) {
                            nextTempPow[u.instanceId] = (nextTempPow[u.instanceId] ?: 0) + 1
                            nextTempHp[u.instanceId] = (nextTempHp[u.instanceId] ?: 0) + 1
                            u.copy(power = u.power + 1, health = u.health + 1, maxHealth = u.maxHealth + 1)
                        } else u
                    },
                    roundTempPowerBuffs = nextTempPow,
                    roundTempHealthBuffs = nextTempHp
                )
                logs.add("Xin Zhao (Lv2 Thách Đấu): Nhận +1|+1 trong vòng này!")
            }
        }
        val lanhChuaChallengeIds = attackers.mapNotNull { atk ->
            if (atk.template.id == "card_lanh_chua_dang_kinh" && !atk.isSilenced && !atk.firstChallengeUsed) {
                val challengedId = s.challengedPairings[atk.instanceId]
                val validTarget = challengedId != null && s.enemyBoard.any { it.instanceId == challengedId && it.canBeChallenged }
                if (validTarget) atk.instanceId else null
            } else null
        }.toSet()
        if (lanhChuaChallengeIds.isNotEmpty()) {
            s = s.copy(
                playerBoard = s.playerBoard.map { u ->
                    if (u.instanceId in lanhChuaChallengeIds) {
                        u.copy(firstChallengeUsed = true, hasBarrier = true)
                    } else u
                }
            )
            s = RoundEngine.refreshEvolveAndSeenKeywords(s, logs)
            logs.add("Lãnh Chúa Đáng Kính lần đầu Thách Đấu kẻ địch: Nhận Lá Chắn trong vòng này!")
        }
        if (attackers.isNotEmpty() && s.championId == "champ_tryndamere" && s.starLevel >= 2) {
            val allyIndices = s.playerDrawPile.mapIndexedNotNull { idx, c ->
                if (c.template.type == CardType.UNIT || c.template.type == CardType.CHAMPION) idx else null
            }
            if (allyIndices.isNotEmpty()) {
                val chosenIdx = allyIndices.random(activeRng)
                val chosen = s.playerDrawPile[chosenIdx]
                val newPile = s.playerDrawPile.toMutableList().apply {
                    this[chosenIdx] = chosen.copy(
                        bonusPower = chosen.bonusPower + 1,
                        bonusHealth = chosen.bonusHealth + 1,
                        modifierNotes = chosen.modifierNotes + com.example.model.CardModifierEntry(
                            source = "Pow 2★ Tryndamere (Say Máu)",
                            powerDelta = 1,
                            healthDelta = 1
                        )
                    )
                }
                s = s.copy(playerDrawPile = newPile)
                logs.add("Say Máu (Tryndamere 2★): Ban +1|+1 cho ${chosen.template.name} trong bộ bài!")
            }
        }
        if (attackers.isNotEmpty() && s.championId == "champ_lux" && s.starLevel >= 6) {
            if (s.playerHand.size < 10) {
                s = s.copy(playerHand = s.playerHand + RoundEngine.createLuxFinalSparkHandCard(s))
                logs.add("Tinh Vân Vĩnh Hằng (Lux 6★): Tạo 1 lá Cầu Vồng Tối Thượng (0 tiêu hao) lên tay!")
            }
        }
        if (attackers.isNotEmpty() && s.championId == "champ_vladimir" && s.starLevel >= 6) {
            val drainAmt = attackers.size
            val enemyHpBefore = s.enemyNexusHp
            s = dealDamageToEnemyNexus(s, drainAmt, logs)
            val actualDrained = maxOf(0, enemyHpBefore - s.enemyNexusHp)
            if (actualDrained > 0) {
                s = applyLifesteal(s, forPlayer = true, dmg = actualDrained)
            }
            logs.add("Máu Độc (Vladimir 6★): Hút $actualDrained Máu từ Nhà Chính địch ($drainAmt đồng minh tấn công)!")
            if (s.playerWon != null) return CombatEngine.advanceRngStep(s, rng)
        }

        // Resolve any queued Fast spells before transitioning to defender's block phase
        if (s.spellStack.isNotEmpty()) {
            s = SpellResolver.resolveSpellStack(s, activeRng)
            if (s.playerWon != null) return CombatEngine.advanceRngStep(s, rng)
        }

        // Pipeline 3.1: Đẩy Kỹ năng tấn công của Anivia và Vladimir Lv2 lên Skill Stack
        val attackSkills = mutableListOf<SpellStackEntry>()
        val committedAttackIds = attackers.map { it.instanceId }
        attackers.forEachIndexed { idx, atk ->
            val liveAtk = s.playerBoard.find { it.instanceId == atk.instanceId }
            if (liveAtk != null && liveAtk.template.id == "card_anivia" && !liveAtk.isSilenced && !liveAtk.isStunned) {
                val baseStormDmg = if (liveAtk.isLeveledUp) 2 else 1
                val skillCard = CardCatalog.getCard("skill_glacial_storm").copy(effectValue = baseStormDmg)
                s = ChampionLevelUpEngine.onPlayerSkillOrElementalPlayed(s, logs, skillCard.name)
                attackSkills.add(
                    SpellStackEntry(
                        id = "st_${CombatEngine.generateId()}",
                        sourceIsPlayer = true,
                        card = skillCard,
                        targetUnitId = null,
                        damageBonus = 0
                    )
                )
                logs.add("Kỹ năng ${skillCard.name} của Anivia (Lv${if (liveAtk.isLeveledUp) 2 else 1}) vào hàng chờ!")
            } else if (liveAtk != null && liveAtk.template.id == "card_vladimir" && liveAtk.isLeveledUp && !liveAtk.isSilenced && !liveAtk.isStunned) {
                val rightAttackerIds = committedAttackIds.drop(idx + 1).filter { rId ->
                    s.playerBoard.any { it.instanceId == rId && it.template.type != CardType.LANDMARK }
                }
                if (rightAttackerIds.isNotEmpty()) {
                    val skillCard = CardCatalog.getCard("skill_vladimir_attack")
                    s = ChampionLevelUpEngine.onPlayerSkillOrElementalPlayed(s, logs, skillCard.name)
                    attackSkills.add(
                        SpellStackEntry(
                            id = "st_${CombatEngine.generateId()}",
                            sourceIsPlayer = true,
                            card = skillCard,
                            targetUnitId = rightAttackerIds.joinToString(","),
                            damageBonus = 0
                        )
                    )
                    logs.add("Kỹ năng ${skillCard.name} của Vladimir (Lv2) vào hàng chờ (${rightAttackerIds.size} đồng minh bên phải)!")
                }
            }
        }

        // Azir / Zed / Cythria / Sand Soldier attack triggers
        val orderedAttackerIds = s.attackingUnitIds.toMutableList()
        attackers.forEach { atk ->
            if (atk.template.id == "card_zed") {
                val (afterShadow, nextOrder) = summonZedLivingShadowOnAttack(
                    state = s,
                    zedId = atk.instanceId,
                    currentAttackerIds = orderedAttackerIds,
                    playerIsAttacking = true,
                    logs = logs,
                    rng = activeRng
                )
                s = afterShadow
                orderedAttackerIds.clear()
                orderedAttackerIds.addAll(nextOrder)
            }
        }
        var extraAttackerIds = emptyList<String>()
        if (s.playerBoard.any { it.template.id == "card_azir" && !it.isSilenced } && s.playerBoard.size < 6) {
            val (afterSoldierState, soldierId) = SpellResolver.summonPlayerUnit(
                s,
                RoundEngine.createHandInstance(CardCatalog.getCard("card_sand_soldier")),
                logs,
                rng = activeRng
            )
            s = afterSoldierState
            if (soldierId != null) {
                extraAttackerIds = extraAttackerIds + soldierId
            }
        }
        val sandSoldierAtkCount = attackers.count { it.template.id == "card_sand_soldier" && !it.isSilenced } + extraAttackerIds.size
        if (sandSoldierAtkCount > 0) {
            s = dealDamageToEnemyNexus(s, sandSoldierAtkCount, logs)
            logs.add("Lính Cát gây $sandSoldierAtkCount sát thương lên Nhà Chính địch!")
        }
        if (attackers.any { it.template.id == "card_cythria_the_bold" && !it.isSilenced }) {
            val cythriaId = attackers.first { it.template.id == "card_cythria_the_bold" }.instanceId
            val nextPow = s.roundTempPowerBuffs.toMutableMap()
            val nextHp = s.roundTempHealthBuffs.toMutableMap()
            val nextKws = s.roundTempKeywords.toMutableMap()
            s = s.copy(
                playerBoard = s.playerBoard.map { u ->
                    if (u.instanceId != cythriaId && u.template.type != CardType.LANDMARK) {
                        nextPow[u.instanceId] = (nextPow[u.instanceId] ?: 0) + 1
                        nextHp[u.instanceId] = (nextHp[u.instanceId] ?: 0) + 1
                        if (!u.keywords.contains(Keyword.FEARSOME)) {
                            nextKws[u.instanceId] = (nextKws[u.instanceId] ?: emptySet()) + Keyword.FEARSOME
                        }
                        u.copy(power = u.power + 1, health = u.health + 1, maxHealth = u.maxHealth + 1, keywords = u.keywords + Keyword.FEARSOME)
                    } else u
                },
                roundTempPowerBuffs = nextPow,
                roundTempHealthBuffs = nextHp,
                roundTempKeywords = nextKws
            )
            s = RoundEngine.refreshEvolveAndSeenKeywords(s, logs)
            logs.add("Cithria Hùng Mạnh ban +1|+1 và Đáng Sợ cho đồng minh!")
        }
        val attackingCithriaIds = attackers
            .filter { it.template.id == "card_cithria_can_truong" && !it.isSilenced }
            .map { it.instanceId }
        if (attackingCithriaIds.isNotEmpty()) {
            val attackingSet = s.attackingUnitIds.toSet()
            val nextPow = s.roundTempPowerBuffs.toMutableMap()
            val nextHp = s.roundTempHealthBuffs.toMutableMap()
            val nextKws = s.roundTempKeywords.toMutableMap()
            var anyAllyBuffed = false
            attackingCithriaIds.forEach { cithriaId ->
                s = s.copy(
                    playerBoard = s.playerBoard.map { u ->
                        if (u.instanceId != cithriaId &&
                            u.instanceId in attackingSet &&
                            u.template.type != CardType.LANDMARK
                        ) {
                            anyAllyBuffed = true
                            nextPow[u.instanceId] = (nextPow[u.instanceId] ?: 0) + 1
                            nextHp[u.instanceId] = (nextHp[u.instanceId] ?: 0) + 1
                            if (!u.keywords.contains(Keyword.FEARSOME)) {
                                nextKws[u.instanceId] = (nextKws[u.instanceId] ?: emptySet()) + Keyword.FEARSOME
                            }
                            u.copy(
                                power = u.power + 1,
                                health = u.health + 1,
                                maxHealth = u.maxHealth + 1,
                                keywords = u.keywords + Keyword.FEARSOME
                            )
                        } else u
                    },
                    roundTempPowerBuffs = nextPow,
                    roundTempHealthBuffs = nextHp,
                    roundTempKeywords = nextKws
                )
            }
            if (anyAllyBuffed) {
                s = RoundEngine.refreshEvolveAndSeenKeywords(s, logs)
                s = RoundEngine.refreshPluckyPoroEmpowerment(s)
                logs.add("Cithria Can Trường trao +1|+1 và Đáng Sợ cho các đồng minh đang tấn công khác trong vòng này!")
            }
        }

        if (s.playerDeadSharkChariots > 0 &&
            attackers.any { !it.isSilenced && it.keywords.contains(Keyword.EPHEMERAL) } &&
            s.playerBoard.size < 6
        ) {
            val reviveCount = minOf(s.playerDeadSharkChariots, 6 - s.playerBoard.size)
            val sharkTmpl = CardCatalog.getCard("card_shark_chariot")
            var revived = 0
            repeat(reviveCount) {
                val (afterShark, sharkId) = SpellResolver.summonPlayerUnit(
                    s,
                    RoundEngine.createHandInstance(sharkTmpl, isCreated = true),
                    logs,
                    rng = activeRng
                )
                s = afterShark
                if (sharkId != null) {
                    s = PowerResolver.onPlayerAllyRevived(s, sharkId, logs)
                    extraAttackerIds = extraAttackerIds + sharkId
                    revived++
                }
            }
            if (revived > 0) {
                s = s.copy(playerDeadSharkChariots = maxOf(0, s.playerDeadSharkChariots - revived))
                logs.add("Cá Mập Chiến Xa ($revived) hồi sinh từ nghĩa địa tham gia tấn công!")
            }
        }

        val (afterMord5Star, mordExtraAttackers) = applyMordekaiser5StarAttackSummon(
            state = s,
            currentAttackerIds = orderedAttackerIds + extraAttackerIds,
            logs = logs,
            rng = activeRng
        )
        s = afterMord5Star
        extraAttackerIds = mordExtraAttackers

        s = applyXinZhao6StarAttackSweep(s, attackers, logs)
        s = applyRekSai6StarAttackBuff(s, orderedAttackerIds + extraAttackerIds, logs)
        s = checkRekSaiAttackLevelUp(s, orderedAttackerIds + extraAttackerIds, playerIsAttacking = true, logs = logs)

        val survivingAttackerIds = (orderedAttackerIds + extraAttackerIds).distinct().filter { id ->
            s.playerBoard.any { it.instanceId == id && !it.isStunned }
        }.take(6)
        val lockedBlocks = s.challengedPairings.filter { (atkId, enemyId) ->
            survivingAttackerIds.contains(atkId) &&
                s.enemyBoard.any { it.instanceId == enemyId && it.canBeChallenged }
        }

        logs.add("Tuyên bố tấn công với ${survivingAttackerIds.size} quân! Địch đang chọn quân chặn...")
        return CombatEngine.advanceRngStep(
            s.copy(
                playerHasAttackToken = false,
                scoutUsedThisRound = s.scoutUsedThisRound || allScout,
                pendingScoutRally = scoutRally,
                playerInitiatedCombat = true,
                blockCommitted = false,
                playerCastSpellInBlock = false,
                enemyCastBurstInBlock = false,
                phase = CombatPhase.COMBAT_DECLARE_BLOCK_PHASE,
                priorityHolder = PriorityHolder.ENEMY,
                consecutivePasses = 0,
                lastStackCaster = if (attackSkills.isNotEmpty()) PriorityHolder.PLAYER else s.lastStackCaster,
                spellStack = s.spellStack + attackSkills,
                attackingUnitIds = survivingAttackerIds,
                blockPairings = lockedBlocks,
                confirmedBlockedAttackerIds = emptySet(),
                challengedPairings = emptyMap(),
                lockedBlockAttackerIds = lockedBlocks.keys.toSet(),
                selectedAttackerForChallenger = null,
                selectedEnemyAttackerForBlock = null,
                combatLog = logs.takeLast(16)
            ),
            rng
        )
    }

    fun assignPlayerBlocker(state: CombatState, attackerId: String, blockerId: String): CombatState {
        if (state.phase != CombatPhase.COMBAT_DECLARE_BLOCK_PHASE ||
            state.priorityHolder != PriorityHolder.PLAYER ||
            state.playerInitiatedCombat ||
            state.blockCommitted ||
            state.lockedBlockAttackerIds.contains(attackerId)
        ) return state
        val attacker = state.enemyBoard.find { it.instanceId == attackerId } ?: return state
        val blocker = state.playerBoard.find { it.instanceId == blockerId } ?: return state
        if (!blocker.canBlockAttacker(attacker)) return state
        val enemyRageActive = state.enemyBoard.any { it.template.id == "card_con_thinh_no_cua_freljord" && !it.isSilenced }
        if (enemyRageActive && blocker.effectivePower <= 3) return state

        val updated = state.blockPairings.toMutableMap()
        val prevKey = updated.entries.find { it.value == blockerId }?.key
        if (prevKey != null) {
            if (state.lockedBlockAttackerIds.contains(prevKey)) return state
            updated.remove(prevKey)
        }
        updated[attackerId] = blockerId
        return state.copy(blockPairings = updated, selectedEnemyAttackerForBlock = null)
    }

    fun removePlayerBlocker(state: CombatState, attackerId: String): CombatState {
        if (state.phase != CombatPhase.COMBAT_DECLARE_BLOCK_PHASE ||
            state.priorityHolder != PriorityHolder.PLAYER ||
            state.playerInitiatedCombat ||
            state.blockCommitted ||
            state.lockedBlockAttackerIds.contains(attackerId)
        ) return state
        val updated = state.blockPairings.toMutableMap()
        updated.remove(attackerId)
        return state.copy(blockPairings = updated)
    }

    fun commitPlayerBlock(state: CombatState, rng: Random = Random.Default): CombatState {
        if (state.phase != CombatPhase.COMBAT_DECLARE_BLOCK_PHASE || state.priorityHolder != PriorityHolder.PLAYER) return state
        if (state.playerInitiatedCombat) {
            if (state.spellStack.isNotEmpty()) {
                return SpellResolver.resolveSpellStack(state, rng)
            }
            return finishPlayerAttackCombat(state, rng)
        }
        if (!state.blockCommitted && state.spellStack.isEmpty()) {
            val logs = state.combatLog.toMutableList()
            logs.add("Đã chốt đội hình chặn — Địch có thể phản hồi phép.")
            return state.copy(
                blockCommitted = true,
                confirmedBlockedAttackerIds = state.blockPairings.keys.toSet(),
                priorityHolder = PriorityHolder.ENEMY,
                consecutivePasses = 0,
                selectedEnemyAttackerForBlock = null,
                combatLog = logs.takeLast(16)
            )
        }
        return finishEnemyAttackCombat(state, rng)
    }

    fun finishPlayerAttackCombat(state: CombatState, rng: Random = Random.Default): CombatState {
        val activeRng = CombatEngine.resolveRng(state, rng)
        var s = state.copy(blockCommitted = false)
        if (s.spellStack.isNotEmpty()) {
            s = SpellResolver.resolveSpellStack(s, activeRng)
            if (s.playerWon != null) return CombatEngine.advanceRngStep(s, rng)
        }
        val logs = s.combatLog.toMutableList()
        s = resolveCombatResolution(s, playerIsAttacking = true, logs = logs, rng = activeRng)
        val scoutRally = s.pendingScoutRally
        val postCombatPriority = if (scoutRally) PriorityHolder.PLAYER else PriorityHolder.ENEMY
        if (scoutRally) {
            s = RoundEngine.grantPlayerAttackToken(s, logs, "Trinh Sát")
        }
        return checkGameOver(
            CombatEngine.advanceRngStep(
                s.copy(
                    pendingScoutRally = false,
                    isFreeAttack = false,
                    blockCommitted = false,
                    playerCastSpellInBlock = false,
                    enemyCastBurstInBlock = false,
                    playerFastSpellUsedInCombat = false,
                    enemyFastSpellUsedInCombat = false,
                    phase = if (s.playerWon != null) CombatPhase.GAME_OVER else CombatPhase.MAIN_ACTION_PHASE,
                    priorityHolder = postCombatPriority,
                    consecutivePasses = 0,
                    lastStackCaster = null,
                    attackingUnitIds = emptyList(),
                    blockPairings = emptyMap(),
                    confirmedBlockedAttackerIds = emptySet(),
                    challengedPairings = emptyMap(),
                    lockedBlockAttackerIds = emptySet(),
                    xinZhaoChallengedTargets = emptyMap(),
                    selectedAttackerForChallenger = null,
                    selectedEnemyAttackerForBlock = null,
                    combatLog = logs.takeLast(16)
                ),
                rng
            )
        )
    }

    fun finishEnemyAttackCombat(state: CombatState, rng: Random = Random.Default): CombatState {
        val activeRng = CombatEngine.resolveRng(state, rng)
        var s = state.copy(blockCommitted = false)
        if (s.spellStack.isNotEmpty()) {
            s = SpellResolver.resolveSpellStack(s, activeRng)
            if (s.playerWon != null) return CombatEngine.advanceRngStep(s, rng)
        }
        val logs = s.combatLog.toMutableList()
        s = resolveCombatResolution(s, playerIsAttacking = false, logs = logs, rng = activeRng)
        val nextEnemyToken = if (s.isFreeAttack) s.enemyHasAttackToken else false
        return checkGameOver(
            CombatEngine.advanceRngStep(
                s.copy(
                    enemyHasAttackToken = nextEnemyToken,
                    isFreeAttack = false,
                    blockCommitted = false,
                    playerCastSpellInBlock = false,
                    enemyCastBurstInBlock = false,
                    playerFastSpellUsedInCombat = false,
                    enemyFastSpellUsedInCombat = false,
                    phase = if (s.playerWon != null) CombatPhase.GAME_OVER else CombatPhase.MAIN_ACTION_PHASE,
                    priorityHolder = PriorityHolder.PLAYER,
                    consecutivePasses = 0,
                    lastStackCaster = null,
                    attackingUnitIds = emptyList(),
                    blockPairings = emptyMap(),
                    confirmedBlockedAttackerIds = emptySet(),
                    challengedPairings = emptyMap(),
                    lockedBlockAttackerIds = emptySet(),
                    selectedAttackerForChallenger = null,
                    selectedEnemyAttackerForBlock = null,
                    combatLog = logs.takeLast(16)
                ),
                rng
            )
        )
    }

    fun resolveCombatResolution(
        state: CombatState,
        playerIsAttacking: Boolean,
        logs: MutableList<String>,
        rng: Random = Random.Default
    ): CombatState {
        var s = state
        val activeRng = CombatEngine.resolveRng(s, rng)
        val attackers = s.attackingUnitIds.toList()

        // Compute strike power dynamically against current state so earlier left-to-right pair results take effect immediately
        fun strikePowerOf(currState: CombatState, unit: UnitOnBoard, isPlayersUnit: Boolean): Int {
            val aura = if (isPlayersUnit && !unit.isFrostbitten && !unit.keywords.contains(Keyword.FORMIDABLE) &&
                currState.championId == "champ_ashe" && currState.starLevel >= 2
            ) {
                currState.enemyBoard.count { it.isFrostbitten }
            } else 0
            return unit.strikePower + aura
        }

        val recordedStrikes = mutableListOf<CombatStrikeEntry>()
        val targetNexusId = if (playerIsAttacking) "ENEMY_NEXUS" else "PLAYER_NEXUS"
        val targetNexusName = if (playerIsAttacking) s.encounterNode.enemyName else "Nhà Chính"

        data class StrikePairOutcome(
            val state: CombatState,
            val hitNexus: Boolean,
            val dealtToBlocker: Int,
            val nexusOverflow: Int,
            val impactDmg: Int
        )

        fun applyOverwhelmOrStandardStrike(
            currState: CombatState,
            attacker: UnitOnBoard,
            defender: UnitOnBoard,
            strikeDmg: Int
        ): StrikePairOutcome {
            var st = currState
            if (strikeDmg <= 0) return StrikePairOutcome(st, false, 0, 0, 0)

            val defHadBarrier = defender.hasBarrier
            val defHasTough = defender.keywords.contains(Keyword.TOUGH)
            val defHasAgitated = defender.keywords.contains(Keyword.AGITATED)
            val hasOverwhelm = attacker.keywords.contains(Keyword.OVERWHELM)

            val defHasDeathMark = playerIsAttacking && defender.hasDeathMark
            val isZed6StarDeathMark = defHasDeathMark && st.championId == "champ_zed" && st.starLevel >= 6

            var nexusOverflow = 0
            val damageAssignedToBlocker = if (isZed6StarDeathMark && !defHadBarrier) {
                // Zed 6★ doubles total strike damage and overflows all excess directly in damageUnitWithResult
                strikeDmg
            } else if (hasOverwhelm) {
                // Barrier absorbs damage before Tough/Agitated/DeathMark apply
                val toughOffset = if (!defHadBarrier && defHasTough) 1 else 0
                val agitatedOffset = if (!defHadBarrier && defHasAgitated) 1 else 0
                val deathMarkOffset = if (!defHadBarrier && defHasDeathMark) 1 else 0
                val lethalNeeded = maxOf(1, defender.health + toughOffset - agitatedOffset - deathMarkOffset)
                nexusOverflow = maxOf(0, strikeDmg - lethalNeeded)
                minOf(strikeDmg, lethalNeeded)
            } else {
                strikeDmg
            }

            val nexusHpBefore = if (playerIsAttacking) st.enemyNexusHp else st.playerNexusHp
            val (afterHit, actualDealtToBlocker) = damageUnitWithResult(
                state = st,
                unitId = defender.instanceId,
                isEnemy = playerIsAttacking,
                damage = damageAssignedToBlocker,
                isSpell = false,
                fromAllyEffect = false,
                logs = logs,
                rng = activeRng,
                fromPlayerAttack = playerIsAttacking
            )
            st = afterHit
            val directOverflowFromHelper = maxOf(
                0,
                nexusHpBefore - (if (playerIsAttacking) st.enemyNexusHp else st.playerNexusHp)
            )

            if (nexusOverflow > 0) {
                st = if (playerIsAttacking) {
                    dealDamageToEnemyNexus(st, nexusOverflow, logs)
                } else {
                    dealDamageToPlayerNexus(st, nexusOverflow, logs)
                }
            }

            val totalDealt = actualDealtToBlocker + nexusOverflow
            if (attacker.keywords.contains(Keyword.LIFESTEAL) && totalDealt > 0) {
                st = applyLifesteal(st, forPlayer = playerIsAttacking, dmg = totalDealt)
            }

            val defStillOnBoard = (if (playerIsAttacking) st.enemyBoard else st.playerBoard)
                .any { it.instanceId == defender.instanceId }
            if (!defStillOnBoard) {
                st = applyKillBonuses(st, attacker.instanceId, isPlayerKiller = playerIsAttacking, logs = logs, rng = activeRng, killerSnapshot = attacker)
            }
            if (playerIsAttacking && attacker.template.id == "card_xin_zhao" && !attacker.isSilenced && totalDealt > 0) {
                st = triggerXinZhao4StarIfEligible(st, attacker.instanceId, totalDealt, logs, activeRng)
            }

            fun applyImpactHits(
                state: CombatState,
                unitName: String,
                stacks: Int,
                isPlayerAttacker: Boolean,
                emitLog: Boolean = true
            ): Pair<CombatState, Int> {
                if (stacks <= 0) return state to 0
                var cur = state
                var dealt = 0
                repeat(stacks) {
                    val before = if (isPlayerAttacker) cur.enemyNexusHp else cur.playerNexusHp
                    cur = if (isPlayerAttacker) {
                        dealDamageToEnemyNexus(cur, 1, logs)
                    } else {
                        dealDamageToPlayerNexus(cur, 1, logs)
                    }
                    val after = if (isPlayerAttacker) cur.enemyNexusHp else cur.playerNexusHp
                    dealt += maxOf(0, before - after)
                }
                if (emitLog && dealt > 0) {
                    val suffix = if (stacks > 1) "$stacks lần 1 sát thương" else "1 sát thương"
                    logs.add("$unitName Khí Lực gây $suffix Nhà Chính!")
                }
                return cur to dealt
            }

            val (afterImpactState, impactDealt) = if (!attacker.isSilenced && attacker.impactStacks > 0) {
                applyImpactHits(st, attacker.template.name, attacker.impactStacks, playerIsAttacking, emitLog = true)
            } else {
                st to 0
            }
            st = afterImpactState

            val combinedOverflow = nexusOverflow + directOverflowFromHelper
            return StrikePairOutcome(
                state = st,
                hitNexus = combinedOverflow > 0,
                dealtToBlocker = actualDealtToBlocker,
                nexusOverflow = combinedOverflow,
                impactDmg = impactDealt
            )
        }

        for ((laneIdx, atkId) in attackers.withIndex()) {
            val atk = (if (playerIsAttacking) s.playerBoard else s.enemyBoard).find { it.instanceId == atkId } ?: continue
            if (atk.isStunned && !s.isFreeAttack) continue
            val blkId = s.blockPairings[atkId]
            val blk = blkId?.let { id -> (if (playerIsAttacking) s.enemyBoard else s.playerBoard).find { it.instanceId == id } }
            val activeBlk = blk
            val wasBlocked = s.confirmedBlockedAttackerIds.contains(atkId) || blkId != null

            val initialAtkDmg = strikePowerOf(s, atk, playerIsAttacking)
            var attackerStruck = false
            var blockerStruck = false
            val preLaneStrikeSeq = s.combatStrikeSeq

            if (!wasBlocked && activeBlk == null) {
                // Unblocked strike directly to Nexus
                if (initialAtkDmg > 0) {
                    attackerStruck = true
                    val strikes = if (atk.keywords.contains(Keyword.DOUBLE_ATTACK)) 2 else 1
                    var totalNexusDmg = 0
                    var totalImpactDmg = 0
                    repeat(strikes) {
                        val liveAtk = (if (playerIsAttacking) s.playerBoard else s.enemyBoard).find { it.instanceId == atkId }
                            ?: return@repeat
                        val dmg = strikePowerOf(s, liveAtk, playerIsAttacking)
                        if (dmg > 0) {
                            totalNexusDmg += dmg
                            if (playerIsAttacking) {
                                s = dealDamageToEnemyNexus(s, dmg, logs)
                            } else {
                                s = dealDamageToPlayerNexus(s, dmg, logs)
                            }
                            if (liveAtk.keywords.contains(Keyword.LIFESTEAL)) {
                                s = applyLifesteal(s, forPlayer = playerIsAttacking, dmg = dmg)
                            }
                            if (!liveAtk.isSilenced && liveAtk.impactStacks > 0) {
                                var dealtImpact = 0
                                repeat(liveAtk.impactStacks) {
                                    val before = if (playerIsAttacking) s.enemyNexusHp else s.playerNexusHp
                                    s = if (playerIsAttacking) {
                                        dealDamageToEnemyNexus(s, 1, logs)
                                    } else {
                                        dealDamageToPlayerNexus(s, 1, logs)
                                    }
                                    val after = if (playerIsAttacking) s.enemyNexusHp else s.playerNexusHp
                                    dealtImpact += maxOf(0, before - after)
                                }
                                totalImpactDmg += dealtImpact
                                if (dealtImpact > 0) {
                                    val suffix = if (liveAtk.impactStacks > 1) "${liveAtk.impactStacks} lần 1 sát thương" else "1 sát thương"
                                    logs.add("${liveAtk.template.name} Khí Lực gây $suffix Nhà Chính!")
                                }
                            }
                            if (playerIsAttacking && liveAtk.template.id == "card_xin_zhao" && !liveAtk.isSilenced) {
                                s = triggerXinZhao4StarIfEligible(s, atkId, dmg, logs, activeRng)
                            }
                            s = onUnitStrike(s, atkId, isPlayerStriker = playerIsAttacking, hitNexus = true, logs = logs)
                        }
                    }
                    logs.add("${atk.template.name} đánh thẳng Nhà Chính gây $totalNexusDmg sát thương!")
                    if (totalNexusDmg > 0 || totalImpactDmg > 0) {
                        recordedStrikes += CombatStrikeEntry(
                            strikeId = "lane_${laneIdx}_${atk.instanceId}_nexus",
                            laneIndex = laneIdx,
                            strikeType = CombatStrikeType.UNBLOCKED_NEXUS,
                            attackerId = atk.instanceId,
                            attackerName = atk.template.name,
                            attackerIsPlayer = playerIsAttacking,
                            targetId = targetNexusId,
                            targetName = targetNexusName,
                            attackerDamage = totalNexusDmg,
                            impactDamage = totalImpactDmg,
                            isDoubleAttack = strikes == 2,
                            isOverwhelm = atk.keywords.contains(Keyword.OVERWHELM),
                            isLifesteal = atk.keywords.contains(Keyword.LIFESTEAL)
                        )
                    }
                }
            } else if (activeBlk == null) {
                // Phantom / Ghost block: blocker died, recalled, obliterated, captured, or stunned after block confirmation
                if (atk.keywords.contains(Keyword.OVERWHELM)) {
                    if (initialAtkDmg > 0) {
                        attackerStruck = true
                        val strikes = if (atk.keywords.contains(Keyword.DOUBLE_ATTACK)) 2 else 1
                        var totalNexusDmg = 0
                        var totalImpactDmg = 0
                        repeat(strikes) {
                            val liveAtk = (if (playerIsAttacking) s.playerBoard else s.enemyBoard).find { it.instanceId == atkId }
                                ?: return@repeat
                            val dmg = strikePowerOf(s, liveAtk, playerIsAttacking)
                            if (dmg > 0) {
                                totalNexusDmg += dmg
                                if (playerIsAttacking) {
                                    s = dealDamageToEnemyNexus(s, dmg, logs)
                                } else {
                                    s = dealDamageToPlayerNexus(s, dmg, logs)
                                }
                                if (liveAtk.keywords.contains(Keyword.LIFESTEAL)) {
                                    s = applyLifesteal(s, forPlayer = playerIsAttacking, dmg = dmg)
                                }
                                if (!liveAtk.isSilenced && liveAtk.impactStacks > 0) {
                                    var dealtImpact = 0
                                    repeat(liveAtk.impactStacks) {
                                        val before = if (playerIsAttacking) s.enemyNexusHp else s.playerNexusHp
                                        s = if (playerIsAttacking) {
                                            dealDamageToEnemyNexus(s, 1, logs)
                                        } else {
                                            dealDamageToPlayerNexus(s, 1, logs)
                                        }
                                        val after = if (playerIsAttacking) s.enemyNexusHp else s.playerNexusHp
                                        dealtImpact += maxOf(0, before - after)
                                    }
                                    totalImpactDmg += dealtImpact
                                    if (dealtImpact > 0) {
                                        val suffix = if (liveAtk.impactStacks > 1) "${liveAtk.impactStacks} lần 1 sát thương" else "1 sát thương"
                                        logs.add("${liveAtk.template.name} Khí Lực gây $suffix Nhà Chính!")
                                    }
                                }
                                if (playerIsAttacking && liveAtk.template.id == "card_xin_zhao" && !liveAtk.isSilenced) {
                                    s = triggerXinZhao4StarIfEligible(s, atkId, dmg, logs, activeRng)
                                }
                                s = onUnitStrike(s, atkId, isPlayerStriker = playerIsAttacking, hitNexus = true, logs = logs)
                            }
                        }
                        logs.add("${atk.template.name} (Áp Đảo) xuyên thẳng Nhà Chính gây $totalNexusDmg sát thương!")
                        if (totalNexusDmg > 0 || totalImpactDmg > 0) {
                            recordedStrikes += CombatStrikeEntry(
                                strikeId = "lane_${laneIdx}_${atk.instanceId}_overwhelm_nexus",
                                laneIndex = laneIdx,
                                strikeType = CombatStrikeType.OVERWHELM_NEXUS,
                                attackerId = atk.instanceId,
                                attackerName = atk.template.name,
                                attackerIsPlayer = playerIsAttacking,
                                targetId = targetNexusId,
                                targetName = targetNexusName,
                                attackerDamage = totalNexusDmg,
                                impactDamage = totalImpactDmg,
                                isDoubleAttack = strikes == 2,
                                isOverwhelm = true,
                                isLifesteal = atk.keywords.contains(Keyword.LIFESTEAL)
                            )
                        }
                    }
                } else {
                    logs.add("${atk.template.name} đã bị chặn trước đó nên không đánh Nhà Chính.")
                }
            } else {
                // Combat between Attacker and active Blocker
                val hasFirstStrike = atk.keywords.contains(Keyword.QUICK_ATTACK) || atk.keywords.contains(Keyword.DOUBLE_ATTACK)
                val strikesCount = if (atk.keywords.contains(Keyword.DOUBLE_ATTACK)) 2 else 1
                var laneAtkDealt = 0
                var laneBlkDealt = 0
                var laneNexusOverflow = 0
                var laneImpactDmg = 0
                val blkHadBarrier = activeBlk.hasBarrier
                val atkHadBarrier = atk.hasBarrier

                if (hasFirstStrike) {
                    if (initialAtkDmg > 0) {
                        attackerStruck = true
                        val outcome1 = applyOverwhelmOrStandardStrike(s, atk, activeBlk, initialAtkDmg)
                        s = outcome1.state
                        laneAtkDealt += outcome1.dealtToBlocker
                        laneNexusOverflow += outcome1.nexusOverflow
                        laneImpactDmg += outcome1.impactDmg
                        s = onUnitStrike(s, atk.instanceId, isPlayerStriker = playerIsAttacking, hitNexus = outcome1.hitNexus, logs = logs)
                    }

                    val survivingBlk = (if (playerIsAttacking) s.enemyBoard else s.playerBoard)
                        .find { it.instanceId == activeBlk.instanceId && s.blockPairings[atkId] == activeBlk.instanceId }
                    val survivingAtkAfter1 = (if (playerIsAttacking) s.playerBoard else s.enemyBoard)
                        .find { it.instanceId == atk.instanceId && (!it.isStunned || s.isFreeAttack) }

                    if (survivingBlk != null) {
                        // Capture blocker's simultaneous strike power BEFORE Strike 2 hits
                        val blkDmg = strikePowerOf(s, survivingBlk, !playerIsAttacking)
                        var strike2Executed = false
                        var hitNexus2 = false

                        if (strikesCount == 2 && survivingAtkAfter1 != null) {
                            val secondAtkDmg = strikePowerOf(s, survivingAtkAfter1, playerIsAttacking)
                            if (secondAtkDmg > 0) {
                                attackerStruck = true
                                strike2Executed = true
                                val outcome2 = applyOverwhelmOrStandardStrike(s, survivingAtkAfter1, survivingBlk, secondAtkDmg)
                                s = outcome2.state
                                laneAtkDealt += outcome2.dealtToBlocker
                                laneNexusOverflow += outcome2.nexusOverflow
                                laneImpactDmg += outcome2.impactDmg
                                hitNexus2 = outcome2.hitNexus
                            }
                        }

                        if (blkDmg > 0 && survivingAtkAfter1 != null) {
                            blockerStruck = true
                            val (afterBlkHit, actualBlkDealt) = damageUnitWithResult(
                                state = s,
                                unitId = survivingAtkAfter1.instanceId,
                                isEnemy = !playerIsAttacking,
                                damage = blkDmg,
                                isSpell = false,
                                fromAllyEffect = false,
                                logs = logs,
                                rng = activeRng
                            )
                            s = afterBlkHit
                            laneBlkDealt += actualBlkDealt
                            if (survivingBlk.keywords.contains(Keyword.LIFESTEAL) && actualBlkDealt > 0) {
                                s = applyLifesteal(s, forPlayer = !playerIsAttacking, dmg = actualBlkDealt)
                            }
                            val atkAfterReturn = (if (playerIsAttacking) s.playerBoard else s.enemyBoard)
                                .find { it.instanceId == survivingAtkAfter1.instanceId }
                            if (atkAfterReturn == null) {
                                s = applyKillBonuses(s, survivingBlk.instanceId, isPlayerKiller = !playerIsAttacking, logs = logs, rng = activeRng, killerSnapshot = survivingBlk)
                            }
                            if (!playerIsAttacking && survivingBlk.template.id == "card_xin_zhao" && !survivingBlk.isSilenced && actualBlkDealt > 0) {
                                s = triggerXinZhao4StarIfEligible(s, survivingBlk.instanceId, actualBlkDealt, logs, activeRng)
                            }
                        }

                        if (strike2Executed && survivingAtkAfter1 != null) {
                            s = onUnitStrike(s, survivingAtkAfter1.instanceId, isPlayerStriker = playerIsAttacking, hitNexus = hitNexus2, logs = logs)
                        }
                        if (blockerStruck) {
                            s = onUnitStrike(s, survivingBlk.instanceId, isPlayerStriker = !playerIsAttacking, hitNexus = false, logs = logs)
                        }
                    } else if (strikesCount == 2 && survivingAtkAfter1 != null) {
                        // Blocker died on Strike 1 -> Strike 2 only hits Nexus if Attacker has Overwhelm
                        val secondAtkDmg = strikePowerOf(s, survivingAtkAfter1, playerIsAttacking)
                        if (secondAtkDmg > 0 && survivingAtkAfter1.keywords.contains(Keyword.OVERWHELM)) {
                            laneNexusOverflow += secondAtkDmg
                            if (playerIsAttacking) {
                                s = dealDamageToEnemyNexus(s, secondAtkDmg, logs)
                            } else {
                                s = dealDamageToPlayerNexus(s, secondAtkDmg, logs)
                            }
                            if (survivingAtkAfter1.keywords.contains(Keyword.LIFESTEAL)) {
                                s = applyLifesteal(s, forPlayer = playerIsAttacking, dmg = secondAtkDmg)
                            }
                            if (!survivingAtkAfter1.isSilenced && survivingAtkAfter1.impactStacks > 0) {
                                var dealtImpact = 0
                                repeat(survivingAtkAfter1.impactStacks) {
                                    val before = if (playerIsAttacking) s.enemyNexusHp else s.playerNexusHp
                                    s = if (playerIsAttacking) {
                                        dealDamageToEnemyNexus(s, 1, logs)
                                    } else {
                                        dealDamageToPlayerNexus(s, 1, logs)
                                    }
                                    val after = if (playerIsAttacking) s.enemyNexusHp else s.playerNexusHp
                                    dealtImpact += maxOf(0, before - after)
                                }
                                laneImpactDmg += dealtImpact
                                if (dealtImpact > 0) {
                                    val suffix = if (survivingAtkAfter1.impactStacks > 1) "${survivingAtkAfter1.impactStacks} lần 1 sát thương" else "1 sát thương"
                                    logs.add("${survivingAtkAfter1.template.name} Khí Lực gây $suffix Nhà Chính!")
                                }
                            }
                            s = onUnitStrike(s, survivingAtkAfter1.instanceId, isPlayerStriker = playerIsAttacking, hitNexus = true, logs = logs)
                        }
                    }
                } else {
                    // Simultaneous normal combat: snapshot both strike powers first
                    val atkDmg = initialAtkDmg
                    val blkDmg = strikePowerOf(s, activeBlk, !playerIsAttacking)
                    var atkHitNexus = false

                    if (atkDmg > 0) {
                        attackerStruck = true
                        val outcome = applyOverwhelmOrStandardStrike(s, atk, activeBlk, atkDmg)
                        s = outcome.state
                        laneAtkDealt += outcome.dealtToBlocker
                        laneNexusOverflow += outcome.nexusOverflow
                        laneImpactDmg += outcome.impactDmg
                        atkHitNexus = outcome.hitNexus
                    }
                    if (blkDmg > 0) {
                        blockerStruck = true
                        val (afterBlkHit, actualBlkDealt) = damageUnitWithResult(
                            state = s,
                            unitId = atk.instanceId,
                            isEnemy = !playerIsAttacking,
                            damage = blkDmg,
                            isSpell = false,
                            fromAllyEffect = false,
                            logs = logs,
                            rng = activeRng
                        )
                        s = afterBlkHit
                        laneBlkDealt += actualBlkDealt
                        if (activeBlk.keywords.contains(Keyword.LIFESTEAL) && actualBlkDealt > 0) {
                            s = applyLifesteal(s, forPlayer = !playerIsAttacking, dmg = actualBlkDealt)
                        }
                        val atkSurvived = (if (playerIsAttacking) s.playerBoard else s.enemyBoard)
                            .find { it.instanceId == atk.instanceId }
                        if (atkSurvived == null) {
                            s = applyKillBonuses(s, activeBlk.instanceId, isPlayerKiller = !playerIsAttacking, logs = logs, rng = activeRng, killerSnapshot = activeBlk)
                        }
                        if (!playerIsAttacking && activeBlk.template.id == "card_xin_zhao" && !activeBlk.isSilenced && actualBlkDealt > 0) {
                            s = triggerXinZhao4StarIfEligible(s, activeBlk.instanceId, actualBlkDealt, logs, activeRng)
                        }
                    }
                    if (attackerStruck) {
                        s = onUnitStrike(s, atk.instanceId, isPlayerStriker = playerIsAttacking, hitNexus = atkHitNexus, logs = logs)
                    }
                    if (blockerStruck) {
                        s = onUnitStrike(s, activeBlk.instanceId, isPlayerStriker = !playerIsAttacking, hitNexus = false, logs = logs)
                    }
                }

                val blockerStillAlive = (if (playerIsAttacking) s.enemyBoard else s.playerBoard)
                    .any { it.instanceId == activeBlk.instanceId }
                val attackerStillAlive = (if (playerIsAttacking) s.playerBoard else s.enemyBoard)
                    .any { it.instanceId == atk.instanceId }
                if (attackerStruck || blockerStruck) {
                    recordedStrikes += CombatStrikeEntry(
                        strikeId = "lane_${laneIdx}_${atk.instanceId}_${activeBlk.instanceId}",
                        laneIndex = laneIdx,
                        strikeType = CombatStrikeType.CLASH_EXCHANGE,
                        attackerId = atk.instanceId,
                        attackerName = atk.template.name,
                        attackerIsPlayer = playerIsAttacking,
                        targetId = activeBlk.instanceId,
                        targetName = activeBlk.template.name,
                        attackerDamage = laneAtkDealt,
                        blockerDamage = laneBlkDealt,
                        nexusOverflowDamage = laneNexusOverflow,
                        impactDamage = laneImpactDmg,
                        isFirstStrike = hasFirstStrike,
                        isDoubleAttack = strikesCount == 2,
                        isOverwhelm = atk.keywords.contains(Keyword.OVERWHELM),
                        isLifesteal = atk.keywords.contains(Keyword.LIFESTEAL),
                        attackerKilledTarget = attackerStruck && !blockerStillAlive,
                        blockerKilledAttacker = blockerStruck && !attackerStillAlive,
                        blockerHitBarrier = blkHadBarrier && attackerStruck,
                        attackerHitBarrier = atkHadBarrier && blockerStruck
                    )
                }
            }

            if (s.combatStrikeSeq > preLaneStrikeSeq) {
                recordedStrikes += s.lastCombatStrikeBatch?.strikes.orEmpty()
            }

            // Sức Mạnh Địch: Phân Thân Bóng Tối (Zed Trùm Phụ)
            if (!playerIsAttacking && RoundEngine.canonicalEnemyPowerKey(s.encounterNode.enemyPowerTitle) == "LIVING_SHADOW") {
                val survivingAtk = s.enemyBoard.find { it.instanceId == atkId }
                if (survivingAtk != null && !survivingAtk.keywords.contains(Keyword.EPHEMERAL)) {
                    s = s.copy(enemyBoard = s.enemyBoard.map { u ->
                        if (u.instanceId == atkId) {
                            u.copy(power = u.power + 1, health = u.health + 1, maxHealth = u.maxHealth + 1)
                        } else u
                    })
                    logs.add("Phân Thân Bóng Tối cường hóa ${survivingAtk.template.name} (+1|+1)!")
                }
            }

            // Ephemeral attacker or blocker dies ONLY after actually striking
            val postAtkBoard = if (playerIsAttacking) s.playerBoard else s.enemyBoard
            val postAtk = postAtkBoard.find { it.instanceId == atkId }
            if (attackerStruck && postAtk != null && postAtk.keywords.contains(Keyword.EPHEMERAL)) {
                s = removeUnit(s, postAtk.instanceId, isEnemy = !playerIsAttacking, logs = logs, rng = activeRng, countsAsSlay = false)
            }
            if (activeBlk != null) {
                val postBlkBoard = if (playerIsAttacking) s.enemyBoard else s.playerBoard
                val postBlk = postBlkBoard.find { it.instanceId == activeBlk.instanceId }
                if (blockerStruck && postBlk != null && postBlk.keywords.contains(Keyword.EPHEMERAL)) {
                    s = removeUnit(s, postBlk.instanceId, isEnemy = playerIsAttacking, logs = logs, rng = activeRng, countsAsSlay = false)
                }
            }
            if (s.phase == CombatPhase.GAME_OVER) break
        }

        if (recordedStrikes.isNotEmpty()) {
            val nextSeq = s.combatStrikeSeq + 1
            s = s.copy(
                combatStrikeSeq = nextSeq,
                lastCombatStrikeBatch = CombatStrikeBatchRecord(
                    batchId = "strike_batch_$nextSeq",
                    strikes = recordedStrikes
                )
            )
        }

        // Garen 1★/3★ strike scaling
        if (s.championId == "champ_garen" && s.starLevel >= 1 && playerIsAttacking) {
            val bonus = if (s.starLevel >= 3) 2 else 1
            s = s.copy(playerBoard = s.playerBoard.map { u ->
                if (attackers.contains(u.instanceId)) {
                    u.copy(power = u.power + bonus, health = u.health + bonus, maxHealth = u.maxHealth + bonus)
                } else u
            })
            if (s.starLevel >= 3 && attackers.isNotEmpty() && s.playerHand.size < 10) {
                s = s.copy(playerHand = s.playerHand + RoundEngine.createHandInstance(CardCatalog.getCard("card_single_combat"), isFleeting = true))
                logs.add("Garen 3★ tạo Đấu Tay Đôi Chóng Tàn!")
            }
        }

        return checkGameOver(s)
    }

    fun performNonCombatStrike(
        state: CombatState,
        strikerId: String,
        strikerIsPlayer: Boolean,
        targetId: String,
        targetIsEnemy: Boolean,
        overrideDamage: Int? = null,
        strikerSnapshot: UnitOnBoard? = null,
        deferStrikeHook: Boolean = false,
        logs: MutableList<String>,
        rng: Random = Random.Default
    ): CombatState = com.example.engine.performNonCombatStrike(
        state, strikerId, strikerIsPlayer, targetId, targetIsEnemy,
        overrideDamage, strikerSnapshot, deferStrikeHook, logs, rng
    )

    fun applyLifesteal(state: CombatState, forPlayer: Boolean, dmg: Int): CombatState =
        com.example.engine.applyLifesteal(state, forPlayer, dmg)

    fun damageUnit(
        state: CombatState,
        unitId: String,
        isEnemy: Boolean,
        damage: Int,
        isSpell: Boolean = false,
        fromAllyEffect: Boolean = false,
        logs: MutableList<String>,
        rng: Random = Random.Default
    ): CombatState = com.example.engine.damageUnit(state, unitId, isEnemy, damage, isSpell, fromAllyEffect, logs, rng)

    fun damageUnitWithResult(
        state: CombatState,
        unitId: String,
        isEnemy: Boolean,
        damage: Int,
        isSpell: Boolean = false,
        fromAllyEffect: Boolean = false,
        logs: MutableList<String>,
        rng: Random = Random.Default,
        fromPlayerAttack: Boolean = false
    ): Pair<CombatState, Int> =
        com.example.engine.damageUnitWithResult(state, unitId, isEnemy, damage, isSpell, fromAllyEffect, logs, rng, fromPlayerAttack)

    fun cleanCombatUnitReferences(
        state: CombatState,
        unitId: String,
        removeFromBlocksEvenIfCommitted: Boolean = false
    ): CombatState = com.example.engine.cleanCombatUnitReferences(state, unitId, removeFromBlocksEvenIfCommitted)

    fun releaseCapturedUnits(
        state: CombatState,
        captor: UnitOnBoard,
        logs: MutableList<String>
    ): CombatState = com.example.engine.releaseCapturedUnits(state, captor, logs)

    fun removeUnit(
        state: CombatState,
        unitId: String,
        isEnemy: Boolean,
        logs: MutableList<String>,
        rng: Random = Random.Default,
        countsAsSlay: Boolean = true,
        slainByPlayer: Boolean = (isEnemy && countsAsSlay),
        fromDamage: Boolean = false
    ): CombatState = com.example.engine.removeUnit(state, unitId, isEnemy, logs, rng, countsAsSlay, slainByPlayer = slainByPlayer, fromDamage = fromDamage)

    fun recallUnit(
        state: CombatState,
        unitId: String,
        isEnemy: Boolean,
        isSpell: Boolean = true,
        fromAllyEffect: Boolean = false,
        logs: MutableList<String> = mutableListOf(),
        causedByPlayer: Boolean = !isEnemy
    ): CombatState = com.example.engine.recallUnit(state, unitId, isEnemy, isSpell, fromAllyEffect, logs, causedByPlayer)

    fun obliterateUnit(
        state: CombatState,
        unitId: String,
        isEnemy: Boolean,
        isSpell: Boolean = true,
        fromAllyEffect: Boolean = false,
        logs: MutableList<String> = mutableListOf(),
        allowLandmark: Boolean = false,
        deferCapturedRelease: Boolean = false
    ): CombatState = com.example.engine.obliterateUnit(
        state, unitId, isEnemy, isSpell, fromAllyEffect, logs, allowLandmark, deferCapturedRelease
    )

    fun captureUnit(
        state: CombatState,
        captorId: String,
        captorIsPlayer: Boolean,
        targetId: String,
        targetIsEnemy: Boolean,
        isSpell: Boolean = true,
        fromAllyEffect: Boolean = false,
        logs: MutableList<String> = mutableListOf()
    ): CombatState = com.example.engine.captureUnit(
        state, captorId, captorIsPlayer, targetId, targetIsEnemy, isSpell, fromAllyEffect, logs
    )

    fun silenceUnit(
        state: CombatState,
        unitId: String,
        isEnemy: Boolean,
        isSpell: Boolean = true,
        fromAllyEffect: Boolean = false,
        logs: MutableList<String> = mutableListOf()
    ): CombatState = com.example.engine.silenceUnit(state, unitId, isEnemy, isSpell, fromAllyEffect, logs)

    fun applySpirit(
        state: CombatState,
        unitId: String,
        isEnemy: Boolean,
        stacks: Int = 1,
        logs: MutableList<String> = mutableListOf()
    ): CombatState = com.example.engine.applySpirit(state, unitId, isEnemy, stacks, logs)

    fun applyGloom(
        state: CombatState,
        unitId: String,
        isEnemy: Boolean,
        stacks: Int = 1,
        isSpell: Boolean = false,
        fromAllyEffect: Boolean = false,
        logs: MutableList<String> = mutableListOf()
    ): CombatState = com.example.engine.applyGloom(state, unitId, isEnemy, stacks, isSpell, fromAllyEffect, logs)

    fun frostbiteUnit(
        state: CombatState,
        unitId: String,
        isEnemy: Boolean,
        isSpell: Boolean = true,
        fromAllyEffect: Boolean = false,
        logs: MutableList<String> = mutableListOf()
    ): CombatState = com.example.engine.frostbiteUnit(state, unitId, isEnemy, isSpell, fromAllyEffect, logs)

    fun stunUnit(
        state: CombatState,
        unitId: String,
        isEnemy: Boolean,
        isSpell: Boolean = false,
        fromAllyEffect: Boolean = false,
        logs: MutableList<String> = mutableListOf()
    ): CombatState = com.example.engine.stunUnit(state, unitId, isEnemy, isSpell, fromAllyEffect, logs)

    fun stunEnemyUnit(state: CombatState, unitId: String, logs: MutableList<String>): CombatState =
        com.example.engine.stunEnemyUnit(state, unitId, logs)

    fun dealDamageToEnemyNexus(state: CombatState, dmg: Int, logs: MutableList<String>): CombatState =
        com.example.engine.dealDamageToEnemyNexus(state, dmg, logs)

    fun dealDamageToPlayerNexus(
        state: CombatState,
        dmg: Int,
        logs: MutableList<String>,
        fromPlayerSource: Boolean = false,
        capAtOneIfAtOne: Boolean = false
    ): CombatState = com.example.engine.dealDamageToPlayerNexus(state, dmg, logs, fromPlayerSource, capAtOneIfAtOne)

    fun recordUnitDeathSideEffects(
        state: CombatState,
        deadUnit: UnitOnBoard,
        isEnemy: Boolean,
        logs: MutableList<String>,
        excludedViegoIds: Set<String> = emptySet(),
        rng: Random = Random.Default
    ): CombatState = com.example.engine.recordUnitDeathSideEffects(state, deadUnit, isEnemy, logs, excludedViegoIds, rng)

    fun grantEnemyChallengerShowdownBuff(
        state: CombatState,
        attackerId: String,
        logs: MutableList<String>
    ): CombatState {
        if (RoundEngine.canonicalEnemyPowerKey(state.encounterNode.enemyPowerTitle) != "FIORA_SHOWDOWN") return state
        val atk = state.enemyBoard.find { it.instanceId == attackerId } ?: return state
        val addedTough = if (atk.keywords.contains(Keyword.TOUGH)) emptySet() else setOf(Keyword.TOUGH)
        val newTempPow = state.roundTempPowerBuffs + (attackerId to ((state.roundTempPowerBuffs[attackerId] ?: 0) + 2))
        val newTempHp = state.roundTempHealthBuffs + (attackerId to ((state.roundTempHealthBuffs[attackerId] ?: 0) + 2))
        val existingTempKw = state.roundTempKeywords[attackerId] ?: emptySet()
        val newTempKw = state.roundTempKeywords + (attackerId to (existingTempKw + addedTough))
        logs.add("Thời Khắc Đối Đầu: ${atk.template.name} nhận +2|+2 và Kiên Cường trong vòng này!")
        return state.copy(
            enemyBoard = state.enemyBoard.map { u ->
                if (u.instanceId == attackerId) {
                    u.copy(
                        power = u.power + 2,
                        health = u.health + 2,
                        maxHealth = u.maxHealth + 2,
                        keywords = u.keywords + Keyword.TOUGH
                    )
                } else u
            },
            roundTempPowerBuffs = newTempPow,
            roundTempHealthBuffs = newTempHp,
            roundTempKeywords = newTempKw
        )
    }

    internal fun grantLurkEverywhereBuff(
        state: CombatState,
        forPlayer: Boolean,
        amount: Int
    ): CombatState {
        if (amount <= 0) return state
        return if (forPlayer) {
            state.copy(
                playerLurkBonus = state.playerLurkBonus + amount,
                playerBoard = state.playerBoard.map { u ->
                    if (u.isLurker()) {
                        RoundEngine.applyPluckyPoroEmpowerment(u.copy(power = u.power + amount))
                    } else u
                }
            )
        } else {
            state.copy(
                enemyLurkBonus = state.enemyLurkBonus + amount,
                enemyBoard = state.enemyBoard.map { u ->
                    if (u.isLurker()) u.copy(power = u.power + amount) else u
                }
            )
        }
    }

    internal fun applyXerxarethAttackTrigger(
        state: CombatState,
        unitId: String,
        isPlayer: Boolean,
        logs: MutableList<String>
    ): CombatState {
        val board = if (isPlayer) state.playerBoard else state.enemyBoard
        val live = board.find { it.instanceId == unitId } ?: return state
        if (live.isSilenced || live.template.id != "card_xerxareth" || live.effectivePower < 8) {
            return state
        }
        val grantedKws = setOf(Keyword.FEARSOME, Keyword.OVERWHELM, Keyword.SPELLSHIELD)
        val newlyAddedKws = grantedKws.filterTo(mutableSetOf()) { !live.keywords.contains(it) }
        val existingTemp = state.roundTempKeywords[unitId] ?: emptySet()
        val nextTemp = if (newlyAddedKws.isEmpty()) {
            state.roundTempKeywords
        } else {
            state.roundTempKeywords + (unitId to (existingTemp + newlyAddedKws))
        }
        val updatedBoard = board.map { u ->
            if (u.instanceId == unitId) {
                u.copy(
                    keywords = u.keywords + grantedKws,
                    hasSpellShield = true
                )
            } else u
        }
        var nextState = if (isPlayer) {
            state.copy(playerBoard = updatedBoard, roundTempKeywords = nextTemp)
        } else {
            state.copy(enemyBoard = updatedBoard, roundTempKeywords = nextTemp)
        }
        if (isPlayer) {
            nextState = RoundEngine.refreshEvolveAndSeenKeywords(nextState, logs)
        }
        logs.add("${live.template.name} (Tấn Công 8+ Sức Mạnh): Nhận Đe Dọa, Áp Đảo và Khiên Phép trong vòng này!")
        return nextState
    }

    internal fun checkRekSaiAttackLevelUp(
        state: CombatState,
        attackerIds: Collection<String>,
        playerIsAttacking: Boolean,
        logs: MutableList<String>
    ): CombatState {
        val atkSet = attackerIds.toSet()
        if (atkSet.isEmpty()) return state
        return if (playerIsAttacking) {
            val readyIds = state.playerBoard
                .filter {
                    it.instanceId in atkSet &&
                        it.template.id == "card_reksai" &&
                        !it.isLeveledUp &&
                        !it.isSilenced &&
                        it.effectivePower >= 10
                }
                .map { it.instanceId }
                .toSet()
            if (readyIds.isEmpty()) return state
            val marked = state.copy(
                playerBoard = state.playerBoard.map { u ->
                    if (u.instanceId in readyIds) u.copy(levelProgress = maxOf(u.levelProgress, 1)) else u
                }
            )
            val afterLevelUp = ChampionLevelUpEngine.checkChampionLevelUps(marked, logs)
            val nextTempKws = afterLevelUp.roundTempKeywords.toMutableMap()
            var tempKwsChanged = false
            afterLevelUp.playerBoard.forEach { u ->
                if (u.template.id == "card_reksai" && u.isLeveledUp) {
                    val tempSet = nextTempKws[u.instanceId]
                    if (tempSet != null && Keyword.OVERWHELM in tempSet) {
                        val stripped = tempSet - Keyword.OVERWHELM
                        if (stripped.isEmpty()) nextTempKws.remove(u.instanceId) else nextTempKws[u.instanceId] = stripped
                        tempKwsChanged = true
                    }
                }
            }
            if (tempKwsChanged) afterLevelUp.copy(roundTempKeywords = nextTempKws) else afterLevelUp
        } else {
            val hasEnemyReady = state.enemyBoard.any {
                it.instanceId in atkSet &&
                    it.template.id == "card_reksai" &&
                    !it.isLeveledUp &&
                    !it.isSilenced &&
                    it.effectivePower >= 10
            }
            if (!hasEnemyReady) return state
            logs.add("★ Rek'Sai của địch đã tấn công với 10+ Sức Mạnh và Thăng Cấp!")
            ChampionLevelUpEngine.registerLeveledUpChampionsAndSyncBoard(
                state,
                listOf("card_reksai"),
                isPlayer = false
            )
        }
    }

    private fun triggerPlayerLurkIfEligible(
        state: CombatState,
        attackers: List<UnitOnBoard>,
        logs: MutableList<String>
    ): CombatState {
        if (state.playerLurkTriggeredThisRound || attackers.isEmpty()) return state
        val topCard = state.playerDrawPile.firstOrNull() ?: return state
        val topHasLurk = topCard.template.keywords.contains(Keyword.LURK) ||
            topCard.extraKeywords.contains(Keyword.LURK) ||
            topCard.attachedItems.any { Keyword.LURK in it.allGrantedKeywords }
        if (!topHasLurk) return state

        val rekSaiBonus = if (topCard.template.id == "card_reksai") 1 else 0
        val totalGain = 1 + rekSaiBonus
        logs.add("Rình Rập kích hoạt! Toàn bộ đồng minh Kẻ Rình Rập ở mọi nơi nhận +1|+0.")
        if (rekSaiBonus > 0) {
            logs.add("Rek'Sai Rình Rập từ đỉnh bộ bài: Ban thêm +1|+0 cho tất cả đồng minh Kẻ Rình Rập ở mọi nơi!")
        }
        var nextState = grantLurkEverywhereBuff(
            state.copy(playerLurkTriggeredThisRound = true),
            forPlayer = true,
            amount = totalGain
        )
        if (nextState.championId == "champ_reksai" &&
            nextState.unlockedConstellationNodes.contains("reksai_bonus_star_3")
        ) {
            val healedHp = minOf(nextState.playerMaxHp, nextState.playerNexusHp + 2)
            val actualHeal = healedHp - nextState.playerNexusHp
            var lurkersBuffed = 0
            val updatedBoard = nextState.playerBoard.map { u ->
                if (u.isLurker()) {
                    lurkersBuffed++
                    RoundEngine.applyPluckyPoroEmpowerment(
                        u.copy(
                            health = u.health + 1,
                            maxHealth = u.maxHealth + 1
                        )
                    )
                } else u
            }
            nextState = nextState.copy(
                playerNexusHp = healedHp,
                playerBoard = updatedBoard
            )
            if (actualHeal > 0 || lurkersBuffed > 0) {
                logs.add("Mạch Ngầm Hư Không (Sao Bổ Trợ): Hồi +$actualHeal Máu cho Nhà Chính và ban +0|+1 cho các đồng minh Kẻ Rình Rập trên sân!")
            }
        }
        return nextState
    }

    internal fun applyHallowedAttackBuff(
        state: CombatState,
        orderedAttackerIds: List<String>,
        playerIsAttacking: Boolean,
        logs: MutableList<String>
    ): CombatState {
        val hallowedCount = if (playerIsAttacking) state.playerHallowedDeadCount else state.enemyHallowedDeadCount
        if (hallowedCount <= 0 || orderedAttackerIds.isEmpty()) return state
        val board = if (playerIsAttacking) state.playerBoard else state.enemyBoard
        val firstAttacker = orderedAttackerIds.firstNotNullOfOrNull { id ->
            board.find { it.instanceId == id && it.template.type != CardType.LANDMARK }
        } ?: return state
        val nextTempPow = state.roundTempPowerBuffs +
            (firstAttacker.instanceId to ((state.roundTempPowerBuffs[firstAttacker.instanceId] ?: 0) + hallowedCount))
        val updatedBoard = board.map { u ->
            if (u.instanceId == firstAttacker.instanceId) {
                val buffed = u.copy(power = u.power + hallowedCount)
                if (playerIsAttacking) RoundEngine.applyPluckyPoroEmpowerment(buffed) else buffed
            } else u
        }
        logs.add("Ước Nguyện: ${firstAttacker.template.name} nhận +$hallowedCount|+0 trong vòng này!")
        return if (playerIsAttacking) {
            state.copy(playerBoard = updatedBoard, roundTempPowerBuffs = nextTempPow)
        } else {
            state.copy(enemyBoard = updatedBoard, roundTempPowerBuffs = nextTempPow)
        }
    }

    fun applyAttackSupportBuffs(
        state: CombatState,
        orderedAttackerIds: List<String>,
        playerIsAttacking: Boolean,
        logs: MutableList<String>
    ): CombatState {
        if (orderedAttackerIds.size < 2) return state
        var s = state
        val roundPow = s.roundSupportPowerBuffs.toMutableMap()
        val roundHp = s.roundSupportHealthBuffs.toMutableMap()
        val roundKw = s.roundSupportKeywords.toMutableMap()

        for (i in 0 until orderedAttackerIds.size - 1) {
            val board = if (playerIsAttacking) s.playerBoard else s.enemyBoard
            val supporter = board.find { it.instanceId == orderedAttackerIds[i] } ?: continue
            if (supporter.isSilenced || !supporter.keywords.contains(Keyword.SUPPORT)) continue
            val rightId = orderedAttackerIds[i + 1]
            val supported = board.find { it.instanceId == rightId } ?: continue

            val hasShadeleaf = playerIsAttacking && supporter.template.isChampion && s.equippedRelics.any { it.id == "R0041" }
            val hasCorruptedStar = playerIsAttacking && supporter.template.isChampion && s.equippedRelics.any { it.id == "R0045" }

            val grantPow = supporter.supportPowerBonus
            val grantHp = supporter.supportHealthBonus
            val grantKws = buildSet {
                supporter.supportKeyword?.let { add(it) }
                if (hasShadeleaf) add(Keyword.ELUSIVE)
            }
            if (grantPow != 0 || grantHp != 0 || grantKws.isNotEmpty()) {
                val updatedBoard = board.map { u ->
                    if (u.instanceId == rightId) {
                        val addedKws = grantKws.filter { !u.keywords.contains(it) }.toSet()
                        if (addedKws.isNotEmpty()) {
                            roundKw[rightId] = (roundKw[rightId] ?: emptySet()) + addedKws
                        }
                        if (grantPow != 0) roundPow[rightId] = (roundPow[rightId] ?: 0) + grantPow
                        if (grantHp != 0) roundHp[rightId] = (roundHp[rightId] ?: 0) + grantHp
                        u.copy(
                            power = u.power + grantPow,
                            health = u.health + grantHp,
                            maxHealth = u.maxHealth + grantHp,
                            keywords = u.keywords + grantKws,
                            hasBarrier = u.hasBarrier || grantKws.contains(Keyword.BARRIER),
                            hasSpellShield = u.hasSpellShield || grantKws.contains(Keyword.SPELLSHIELD),
                            hasDeathless = u.hasDeathless || grantKws.contains(Keyword.DEATHLESS)
                        )
                    } else u
                }
                s = if (playerIsAttacking) s.copy(playerBoard = updatedBoard) else s.copy(enemyBoard = updatedBoard)
                val kwText = if (grantKws.isNotEmpty()) ", ${grantKws.joinToString(", ") { it.displayName }}" else ""
                logs.add("${supporter.template.name} Hỗ Trợ ${supported.template.name} (+$grantPow|+$grantHp$kwText)!")
                if (playerIsAttacking && Keyword.DEATHLESS in grantKws) {
                    s = PowerResolver.applyMordekaiser3StarDeathlessBuff(s, rightId, logs)
                }
                if (!playerIsAttacking && (grantPow > 0 || grantHp > 0)) {
                    s = grantEnemyRoyalStrengthIfEligible(s, rightId, logs)
                }
            }
            if (supporter.template.id == "card_huou_khang_ma_thach" && supported.template.type != CardType.LANDMARK) {
                s = s.copy(roundDamageRedirectToUnitId = s.roundDamageRedirectToUnitId + (rightId to supporter.instanceId))
                logs.add("${supporter.template.name} Hỗ Trợ ${supported.template.name}: Gánh toàn bộ sát thương thay đồng minh trong vòng này!")
            }

            if (hasCorruptedStar) {
                val liveSup = s.playerBoard.find { it.instanceId == supporter.instanceId }
                val liveTarget = s.playerBoard.find { it.instanceId == rightId }
                if (liveSup != null && liveTarget != null && !isBaronNashorCardId(liveTarget.template.id)) {
                    val absorbedKws = buildSet {
                        liveTarget.keywords.filter { it.isSharablePositive }.forEach { add(it) }
                        if (liveTarget.hasBarrier) add(Keyword.BARRIER)
                        if (liveTarget.hasSpellShield) add(Keyword.SPELLSHIELD)
                        if (liveTarget.hasDeathless) add(Keyword.DEATHLESS)
                    }
                    val absorbedImpact = if (Keyword.IMPACT in absorbedKws) maxOf(1, liveTarget.impactStacks) else 0
                    val absorbedSpirit = if (Keyword.SPIRIT in absorbedKws) maxOf(1, liveTarget.spiritStacks) else 0
                    s = s.copy(playerBoard = s.playerBoard.map { u ->
                        if (u.instanceId == liveSup.instanceId) {
                            u.copy(
                                power = u.power + liveTarget.effectivePower,
                                health = u.health + liveTarget.health,
                                maxHealth = u.maxHealth + liveTarget.maxHealth,
                                keywords = u.keywords + absorbedKws,
                                impactStacks = u.impactStacks + absorbedImpact,
                                spiritStacks = u.spiritStacks + absorbedSpirit,
                                hasBarrier = u.hasBarrier || Keyword.BARRIER in absorbedKws,
                                hasSpellShield = u.hasSpellShield || Keyword.SPELLSHIELD in absorbedKws,
                                hasDeathless = u.hasDeathless || Keyword.DEATHLESS in absorbedKws
                            )
                        } else u
                    })
                    s = removeUnit(s, liveTarget.instanceId, isEnemy = false, logs = logs, slainByPlayer = true)
                    if (Keyword.DEATHLESS in absorbedKws) {
                        s = PowerResolver.applyMordekaiser3StarDeathlessBuff(s, liveSup.instanceId, logs)
                    }
                    logs.add("Mảnh Sao Biến Đổi hấp thụ ${liveTarget.template.name} (+${liveTarget.effectivePower}|+${liveTarget.health})!")
                }
            }
        }
        s = s.copy(
            roundSupportPowerBuffs = roundPow,
            roundSupportHealthBuffs = roundHp,
            roundSupportKeywords = roundKw
        )
        if (playerIsAttacking) {
            s = RoundEngine.refreshEvolveAndSeenKeywords(s, logs)
        }
        return RoundEngine.refreshPluckyPoroEmpowerment(s)
    }

    fun onUnitStrike(
        state: CombatState,
        strikerId: String,
        isPlayerStriker: Boolean,
        hitNexus: Boolean,
        logs: MutableList<String>
    ): CombatState {
        var s = state
        val board = if (isPlayerStriker) s.playerBoard else s.enemyBoard
        val striker = board.find { it.instanceId == strikerId }
        val zedWatchedNexusStrike = isPlayerStriker && hitNexus &&
            (striker?.template?.id == "card_zed" || striker?.template?.id == "card_living_shadow")
        val updatedBoard = board.map { u ->
            val selfProgress = if (u.instanceId == strikerId) {
                val shouldProgress = u.template.id != "card_lux" &&
                    u.template.id != "card_viego" &&
                    u.template.id != "card_tahm_kench" &&
                    u.template.id != "card_zed" &&
                    u.template.id != "card_xin_zhao" &&
                    u.template.id != "card_reksai"
                if (shouldProgress) 1 else 0
            } else 0
            val zedProgress = if (zedWatchedNexusStrike && u.template.id == "card_zed" && !u.isLeveledUp && !u.isSilenced) 1 else 0
            if (u.instanceId == strikerId || zedProgress > 0) {
                u.copy(
                    levelProgress = u.levelProgress + selfProgress + zedProgress,
                    disguisedAs = if (u.instanceId == strikerId) null else u.disguisedAs
                )
            } else u
        }
        val isReputation = isPlayerStriker && (striker?.effectivePower ?: 0) >= 5
        s = if (isPlayerStriker) {
            s.copy(
                playerBoard = updatedBoard,
                playerTotalStrikes = s.playerTotalStrikes + 1,
                playerReputationStrikes = s.playerReputationStrikes + if (isReputation) 1 else 0,
                playerNexusStrikesCount = s.playerNexusStrikesCount + if (hitNexus) 1 else 0
            )
        } else {
            s.copy(
                enemyBoard = updatedBoard,
                enemyTotalStrikes = s.enemyTotalStrikes + 1,
                enemyNexusStrikesCount = s.enemyNexusStrikesCount + if (hitNexus) 1 else 0
            )
        }
        if (striker != null && !striker.isSilenced) {
            when (striker.template.id) {
                "card_ren_hac_dao" -> {
                    if (isPlayerStriker) {
                        if (s.playerHand.size < 10) {
                            val fiend = RoundEngine.createHandInstance(
                                CardCatalog.getCard("card_quy_du_bong_toi"),
                                isCreated = true
                            )
                            s = s.copy(playerHand = s.playerHand + fiend)
                            logs.add("Ren Hắc Đao (Ra Đòn): Tạo 1 lá Quỷ Dữ Bóng Tối trên tay!")
                        } else {
                            logs.add("Ren Hắc Đao (Ra Đòn): Tay đã đầy, không thể tạo Quỷ Dữ Bóng Tối.")
                        }
                    } else if (s.enemyHand.size < 10) {
                        s = s.copy(enemyHand = s.enemyHand + CardCatalog.getCard("card_quy_du_bong_toi"))
                        logs.add("Ren Hắc Đao của địch (Ra Đòn): Tạo 1 lá Quỷ Dữ Bóng Tối trên tay!")
                    }
                }
                "card_linh_canh_greenglade" -> {
                    if (isPlayerStriker) {
                        val targetIdx = s.playerHand
                            .withIndex()
                            .filter { (_, c) ->
                                (c.template.type == CardType.UNIT || c.template.type == CardType.CHAMPION) &&
                                    s.effectivePlayCost(c) > 0
                            }
                            .maxByOrNull { (_, c) -> s.effectivePlayCost(c) }
                            ?.index
                        if (targetIdx != null) {
                            val chosenCard = s.playerHand[targetIdx]
                            val oldCost = s.effectivePlayCost(chosenCard)
                            val newCost = maxOf(0, oldCost - 1)
                            s = s.copy(
                                playerHand = s.playerHand.mapIndexed { idx, c ->
                                    if (idx == targetIdx) {
                                        val nextCost = maxOf(0, c.effectiveCost - 1)
                                        val delta = nextCost - c.effectiveCost
                                        c.copy(
                                            effectiveCost = nextCost,
                                            modifierNotes = if (delta != 0) c.modifierNotes + com.example.model.CardModifierEntry(
                                                source = "Lính Canh Greenglade",
                                                costDelta = delta
                                            ) else c.modifierNotes
                                        )
                                    } else c
                                }
                            )
                            logs.add("Lính Canh Greenglade (Ra Đòn): Giảm 1 tiêu hao cho ${chosenCard.template.name} ($oldCost -> $newCost)!")
                        }
                    }
                }
            }
        }
        if (isPlayerStriker) {
            s = ChampionLevelUpEngine.checkChampionLevelUps(s, logs)
        }
        return s
    }

    fun startFreeAttack(
        state: CombatState,
        attackerIds: List<String>,
        playerIsAttacking: Boolean,
        logs: MutableList<String> = mutableListOf(),
        rng: Random = Random.Default
    ): CombatState {
        var s = state
        val activeRng = CombatEngine.resolveRng(s, rng)
        val sourceBoard = if (playerIsAttacking) s.playerBoard else s.enemyBoard
        val validAttackers = attackerIds.mapNotNull { id -> sourceBoard.find { it.instanceId == id && it.canFreeAttack } }
        if (validAttackers.isEmpty()) return s
        val validIds = validAttackers.map { it.instanceId }
        val allScout = validAttackers.all { it.keywords.contains(Keyword.SCOUT) }
        val freeScoutRally = playerIsAttacking && allScout && !s.scoutUsedThisRound

        if (validAttackers.any { it.disguisedAs != null }) {
            val idSet = validIds.toSet()
            s = if (playerIsAttacking) {
                s.copy(playerBoard = s.playerBoard.map { if (it.instanceId in idSet) it.copy(disguisedAs = null) else it })
            } else {
                s.copy(enemyBoard = s.enemyBoard.map { if (it.instanceId in idSet) it.copy(disguisedAs = null) else it })
            }
        }

        if (playerIsAttacking) {
            s = triggerPlayerLurkIfEligible(s, validAttackers, logs)
        } else {
            val topEnemyCard = s.enemyDrawPile.firstOrNull() ?: s.enemyDrawPool.firstOrNull()
            if (!s.enemyLurkTriggeredThisRound && validAttackers.isNotEmpty() && topEnemyCard?.keywords?.contains(Keyword.LURK) == true) {
                val rekSaiBonus = if (topEnemyCard.id == "card_reksai") 1 else 0
                s = grantLurkEverywhereBuff(
                    s.copy(enemyLurkTriggeredThisRound = true),
                    forPlayer = false,
                    amount = 1 + rekSaiBonus
                )
                logs.add("Rình Rập của địch kích hoạt! Kẻ Rình Rập nhận +${1 + rekSaiBonus}|+0.")
            }
        }

        s = applyHallowedAttackBuff(s, validIds, playerIsAttacking = playerIsAttacking, logs = logs)
        s = applyAttackSupportBuffs(s, validIds, playerIsAttacking = playerIsAttacking, logs = logs)

        validAttackers.forEach { atk ->
            if (playerIsAttacking &&
                !s.mordekaiserAttackDrainActive &&
                atk.template.id == "card_mordekaiser" &&
                !atk.isSilenced &&
                (atk.isLeveledUp || atk.isLevel3)
            ) {
                s = s.copy(mordekaiserAttackDrainActive = true)
                logs.add("Mordekaiser (Tấn Công): Cho tới hết trận đấu, Hấp Thụ 1 Máu từ Nhà Chính địch mỗi khi ngươi thủ tiêu 1 bài quân!")
            }
            if (playerIsAttacking && atk.template.isChampion && s.equippedRelics.any { it.attackGainPlusOnePlusOne }) {
                s = s.copy(playerBoard = s.playerBoard.map {
                    if (it.instanceId == atk.instanceId) it.copy(power = it.power + 1, health = it.health + 1, maxHealth = it.maxHealth + 1) else it
                })
            }
            if (playerIsAttacking && atk.template.isChampion && s.equippedRelics.any { it.id == "R0160" }) {
                s = dealDamageToEnemyNexus(s, 1, logs)
                s.enemyBoard.toList().forEach { e ->
                    s = damageUnit(s, e.instanceId, isEnemy = true, damage = 1, isSpell = false, logs = logs, rng = activeRng)
                }
            }
            if (playerIsAttacking && atk.template.isChampion && s.equippedRelics.any { it.id == "R0120" }) {
                s = dealDamageToEnemyNexus(s, 2, logs)
            }
            if (playerIsAttacking && atk.template.id == "card_ashe" && !atk.isSilenced) {
                val eligible = s.enemyBoard.filter { it.template.type != CardType.LANDMARK }
                val target = eligible.filter { !it.isFrostbitten }.maxByOrNull { it.effectivePower }
                    ?: eligible.maxByOrNull { it.effectivePower }
                if (target != null) {
                    s = frostbiteUnit(s, target.instanceId, isEnemy = true, isSpell = false, fromAllyEffect = false, logs = logs)
                }
            }
            if (playerIsAttacking && atk.template.id == "card_yadulsk_snowdog" && !atk.isSilenced) {
                s = RoundEngine.grantStatsToDeckUnits(
                    state = s,
                    count = 2,
                    powerGain = 1,
                    healthGain = 1,
                    logs = logs,
                    sourceLabel = atk.template.name
                )
            }
            if (playerIsAttacking && atk.template.id == "card_tahm_kench" && atk.isLeveledUp && !atk.isSilenced) {
                s = resolveTahmKenchObliterateAndRelease(s, atk.instanceId, releaseAllies = true, logs = logs)
            }
            if (!atk.isSilenced && atk.template.id == "card_reksai") {
                s = grantLurkEverywhereBuff(s, forPlayer = playerIsAttacking, amount = 1)
                logs.add("${atk.template.name} Tấn Công: Ban +1|+0 cho tất cả đồng minh Kẻ Rình Rập ở mọi nơi!")
            }
            if (!atk.isSilenced && atk.template.id == "card_xerxareth") {
                s = applyXerxarethAttackTrigger(s, atk.instanceId, isPlayer = playerIsAttacking, logs = logs)
            }
            if (!atk.isSilenced && atk.template.id == "card_than_ve_diet_vong") {
                s = triggerWatcherObliterateDeck(s, attackerIsPlayer = playerIsAttacking, logs = logs)
            }
            if (!atk.isSilenced && atk.equippedGear?.id == "card_imp_fishing_rod") {
                if (playerIsAttacking) {
                    s = s.copy(playerSpellMana = minOf(3, s.playerSpellMana + 1))
                    logs.add("${atk.equippedGear.name} (${atk.template.name}): Nhận 1 năng lượng bài phép!")
                } else {
                    s = s.copy(enemySpellMana = minOf(3, s.enemySpellMana + 1))
                }
            }
            if (playerIsAttacking && !atk.isSilenced) {
                val attackPuffcaps = atk.attachedItems.sumOf { it.onAttackPlantPuffcaps }
                if (attackPuffcaps > 0) {
                    s = s.copy(enemyDeckTrapsCount = s.enemyDeckTrapsCount + attackPuffcaps)
                    logs.add("Chuyển Phát Đặc Biệt (${atk.template.name}): Gài $attackPuffcaps Nấm Độc vào bộ bài đối thủ!")
                }
            }
        }
        if (playerIsAttacking && validAttackers.isNotEmpty() && s.championId == "champ_tryndamere" && s.starLevel >= 2) {
            val allyIndices = s.playerDrawPile.mapIndexedNotNull { idx, c ->
                if (c.template.type == CardType.UNIT || c.template.type == CardType.CHAMPION) idx else null
            }
            if (allyIndices.isNotEmpty()) {
                val chosenIdx = allyIndices.random(activeRng)
                val chosen = s.playerDrawPile[chosenIdx]
                val newPile = s.playerDrawPile.toMutableList().apply {
                    this[chosenIdx] = chosen.copy(
                        bonusPower = chosen.bonusPower + 1,
                        bonusHealth = chosen.bonusHealth + 1,
                        modifierNotes = chosen.modifierNotes + com.example.model.CardModifierEntry(
                            source = "Pow 2★ Tryndamere (Say Máu)",
                            powerDelta = 1,
                            healthDelta = 1
                        )
                    )
                }
                s = s.copy(playerDrawPile = newPile)
                logs.add("Say Máu (Tryndamere 2★): Ban +1|+1 cho ${chosen.template.name} trong bộ bài!")
            }
        }
        if (playerIsAttacking && validAttackers.isNotEmpty() && s.championId == "champ_lux" && s.starLevel >= 6) {
            if (s.playerHand.size < 10) {
                s = s.copy(playerHand = s.playerHand + RoundEngine.createLuxFinalSparkHandCard(s))
                logs.add("Tinh Vân Vĩnh Hằng (Lux 6★): Tạo 1 lá Cầu Vồng Tối Thượng (0 tiêu hao) lên tay!")
            }
        }
        if (playerIsAttacking && validAttackers.isNotEmpty() && s.championId == "champ_vladimir" && s.starLevel >= 6) {
            val drainAmt = validAttackers.size
            val enemyHpBefore = s.enemyNexusHp
            s = dealDamageToEnemyNexus(s, drainAmt, logs)
            val actualDrained = maxOf(0, enemyHpBefore - s.enemyNexusHp)
            if (actualDrained > 0) {
                s = applyLifesteal(s, forPlayer = true, dmg = actualDrained)
            }
            logs.add("Máu Độc (Vladimir 6★): Hút $actualDrained Máu từ Nhà Chính địch ($drainAmt đồng minh tấn công)!")
            if (s.playerWon != null) return CombatEngine.advanceRngStep(s, rng)
        }

        if (!playerIsAttacking) {
            s = applyEnemyAttackConstellationPowers(s, validIds, logs)
        } else {
            s = applyXinZhao6StarAttackSweep(s, validAttackers, logs)
        }

        val attackSkills = mutableListOf<SpellStackEntry>()
        if (playerIsAttacking) {
            val committedFreeIds = validAttackers.map { it.instanceId }
            validAttackers.forEachIndexed { idx, atk ->
                val liveAtk = s.playerBoard.find { it.instanceId == atk.instanceId }
                if (liveAtk != null && liveAtk.template.id == "card_anivia" && !liveAtk.isSilenced) {
                    val baseStormDmg = if (liveAtk.isLeveledUp) 2 else 1
                    val skillCard = CardCatalog.getCard("skill_glacial_storm").copy(effectValue = baseStormDmg)
                    s = ChampionLevelUpEngine.onPlayerSkillOrElementalPlayed(s, logs, skillCard.name)
                    attackSkills.add(
                        SpellStackEntry(
                            id = "st_${CombatEngine.generateId()}",
                            sourceIsPlayer = true,
                            card = skillCard,
                            targetUnitId = null,
                            damageBonus = 0
                        )
                    )
                    logs.add("Kỹ năng ${skillCard.name} của Anivia vào hàng chờ!")
                } else if (liveAtk != null && liveAtk.template.id == "card_vladimir" && liveAtk.isLeveledUp && !liveAtk.isSilenced) {
                    val rightIds = committedFreeIds.drop(idx + 1).filter { rId ->
                        s.playerBoard.any { it.instanceId == rId && it.template.type != CardType.LANDMARK }
                    }
                    if (rightIds.isNotEmpty()) {
                        val skillCard = CardCatalog.getCard("skill_vladimir_attack")
                        s = ChampionLevelUpEngine.onPlayerSkillOrElementalPlayed(s, logs, skillCard.name)
                        attackSkills.add(
                            SpellStackEntry(
                                id = "st_${CombatEngine.generateId()}",
                                sourceIsPlayer = true,
                                card = skillCard,
                                targetUnitId = rightIds.joinToString(","),
                                damageBonus = 0
                            )
                        )
                        logs.add("Kỹ năng ${skillCard.name} của Vladimir (Lv2) vào hàng chờ!")
                    }
                }
            }
        }

        val sandSoldierAtkCount = validAttackers.count { it.template.id == "card_sand_soldier" && !it.isSilenced }
        if (playerIsAttacking && sandSoldierAtkCount > 0) {
            s = dealDamageToEnemyNexus(s, sandSoldierAtkCount, logs)
        }

        var extraFreeAttackerIds = emptyList<String>()
        val hasEphemeralFreeAttacker = validAttackers.any { !it.isSilenced && it.keywords.contains(Keyword.EPHEMERAL) }
        if (playerIsAttacking && hasEphemeralFreeAttacker && s.playerDeadSharkChariots > 0 && s.playerBoard.size < 6) {
            val reviveCount = minOf(s.playerDeadSharkChariots, 6 - s.playerBoard.size)
            val sharkTmpl = CardCatalog.getCard("card_shark_chariot")
            var revived = 0
            repeat(reviveCount) {
                val (afterShark, sharkId) = SpellResolver.summonPlayerUnit(
                    s,
                    RoundEngine.createHandInstance(sharkTmpl, isCreated = true),
                    logs,
                    rng = activeRng
                )
                s = afterShark
                if (sharkId != null) {
                    s = PowerResolver.onPlayerAllyRevived(s, sharkId, logs)
                    extraFreeAttackerIds = extraFreeAttackerIds + sharkId
                    revived++
                }
            }
            if (revived > 0) {
                s = s.copy(playerDeadSharkChariots = maxOf(0, s.playerDeadSharkChariots - revived))
                logs.add("Cá Mập Chiến Xa ($revived) hồi sinh tham gia Tấn Công Tự Do!")
            }
        } else if (!playerIsAttacking && hasEphemeralFreeAttacker && s.enemyDeadSharkChariots > 0 && s.enemyBoard.size < 6) {
            val reviveCount = minOf(s.enemyDeadSharkChariots, 6 - s.enemyBoard.size)
            val sharkTmpl = CardCatalog.getCard("card_shark_chariot")
            var revived = 0
            repeat(reviveCount) {
                val beforeIds = s.enemyBoard.map { it.instanceId }.toSet()
                s = SpellResolver.summonEnemyUnitFromPool(s, sharkTmpl, spendMana = 0, logs = logs, rng = activeRng)
                val addedId = s.enemyBoard.firstOrNull { it.instanceId !in beforeIds }?.instanceId
                if (addedId != null) {
                    extraFreeAttackerIds = extraFreeAttackerIds + addedId
                    revived++
                }
            }
            if (revived > 0) {
                s = s.copy(enemyDeadSharkChariots = maxOf(0, s.enemyDeadSharkChariots - revived))
                logs.add("Cá Mập Chiến Xa ($revived) của địch hồi sinh tham gia Tấn Công Tự Do!")
            }
        }

        val orderedFreeIds = validIds.toMutableList()
        validAttackers.forEach { atk ->
            if (atk.template.id == "card_zed") {
                val (afterShadow, nextOrder) = summonZedLivingShadowOnAttack(
                    state = s,
                    zedId = atk.instanceId,
                    currentAttackerIds = orderedFreeIds,
                    playerIsAttacking = playerIsAttacking,
                    logs = logs,
                    rng = activeRng
                )
                s = afterShadow
                orderedFreeIds.clear()
                orderedFreeIds.addAll(nextOrder)
            }
        }

        if (playerIsAttacking) {
            val (afterMord5Star, mordAttackers) = applyMordekaiser5StarAttackSummon(
                state = s,
                currentAttackerIds = orderedFreeIds + extraFreeAttackerIds,
                logs = logs,
                rng = activeRng
            )
            s = afterMord5Star
            extraFreeAttackerIds = mordAttackers
            s = applyRekSai6StarAttackBuff(s, orderedFreeIds + extraFreeAttackerIds, logs)
        }
        s = checkRekSaiAttackLevelUp(s, orderedFreeIds + extraFreeAttackerIds, playerIsAttacking = playerIsAttacking, logs = logs)

        val currentBoard = if (playerIsAttacking) s.playerBoard else s.enemyBoard
        val survivingIds = (orderedFreeIds + extraFreeAttackerIds).distinct().filter { id ->
            currentBoard.any { it.instanceId == id && (it.canFreeAttack || it.template.id == "card_living_shadow") }
        }.take(6)
        if (survivingIds.isEmpty()) return s

        logs.add("Tấn Công Tự Do với ${survivingIds.size} quân!")
        return CombatEngine.advanceRngStep(
            s.copy(
                isFreeAttack = true,
                scoutUsedThisRound = s.scoutUsedThisRound || (playerIsAttacking && allScout),
                pendingScoutRally = s.pendingScoutRally || freeScoutRally,
                playerInitiatedCombat = playerIsAttacking,
                blockCommitted = false,
                playerCastSpellInBlock = false,
                enemyCastBurstInBlock = false,
                playerFastSpellUsedInCombat = false,
                enemyFastSpellUsedInCombat = false,
                phase = CombatPhase.COMBAT_DECLARE_BLOCK_PHASE,
                priorityHolder = if (playerIsAttacking) PriorityHolder.ENEMY else PriorityHolder.PLAYER,
                consecutivePasses = 0,
                lastStackCaster = if (attackSkills.isNotEmpty()) PriorityHolder.PLAYER else s.lastStackCaster,
                spellStack = s.spellStack + attackSkills,
                attackingUnitIds = survivingIds,
                blockPairings = emptyMap(),
                confirmedBlockedAttackerIds = emptySet(),
                challengedPairings = emptyMap(),
                lockedBlockAttackerIds = emptySet(),
                selectedAttackerForChallenger = null,
                selectedEnemyAttackerForBlock = null,
                combatLog = logs.takeLast(16)
            ),
            rng
        )
    }

    fun triggerWatcherObliterateDeck(
        state: CombatState,
        attackerIsPlayer: Boolean,
        logs: MutableList<String>
    ): CombatState {
        return if (attackerIsPlayer) {
            val kept = if (state.enemyDrawPile.isNotEmpty()) {
                state.enemyDrawPile.filter { !it.isChampion }.take(3)
            } else if (!state.hasFiniteEnemyDeck && state.enemyDrawPool.isNotEmpty()) {
                val nonChamps = state.enemyDrawPool.filter { !it.isChampion }
                if (nonChamps.isEmpty()) emptyList() else List(3) { idx -> nonChamps[idx % nonChamps.size] }
            } else {
                emptyList()
            }
            logs.add("Thần Vệ Diệt Vong Hủy Diệt bộ bài đối thủ, để lại ${kept.size} lá không phải anh hùng!")
            state.copy(
                enemyDrawPile = kept,
                hasFiniteEnemyDeck = true,
                enemyDrawPool = emptyList()
            )
        } else {
            val kept = state.playerDrawPile.filter { !it.template.isChampion }.take(3)
            logs.add("Thần Vệ Diệt Vong của địch Hủy Diệt bộ bài của bạn, để lại ${kept.size} lá không phải anh hùng!")
            state.copy(playerDrawPile = kept)
        }
    }

    fun summonZedLivingShadowOnAttack(
        state: CombatState,
        zedId: String,
        currentAttackerIds: List<String>,
        playerIsAttacking: Boolean,
        logs: MutableList<String>,
        rng: Random = Random.Default
    ): Pair<CombatState, List<String>> {
        var s = state
        val activeRng = CombatEngine.resolveRng(s, rng)
        val board = if (playerIsAttacking) s.playerBoard else s.enemyBoard
        val liveZed = board.find { it.instanceId == zedId && it.template.id == "card_zed" && !it.isSilenced }
            ?: return s to currentAttackerIds
        if (board.size >= 6) {
            if (playerIsAttacking) {
                logs.add("Hàng chờ đã đầy, ${liveZed.template.name} không thể triệu hồi Phân Thân Bóng Tối!")
            }
            return s to currentAttackerIds
        }

        val shadowTmpl = CardCatalog.getCard("card_living_shadow")
        val zedPow = maxOf(0, liveZed.effectivePower)
        val zedHp = maxOf(1, liveZed.health)
        val shadowExtraKws = if (liveZed.isLeveledUp) {
            buildSet {
                liveZed.keywords.filter { it.isSharablePositive }.forEach { add(it) }
                if (liveZed.hasBarrier) add(Keyword.BARRIER)
                if (liveZed.hasSpellShield) add(Keyword.SPELLSHIELD)
                if (liveZed.hasDeathless) add(Keyword.DEATHLESS)
            }
        } else emptySet()

        val shadowId: String?
        if (playerIsAttacking) {
            val shadowCard = RoundEngine.createHandInstance(shadowTmpl, isCreated = true).copy(
                bonusPower = zedPow - shadowTmpl.basePower,
                bonusHealth = zedHp - shadowTmpl.baseHealth,
                extraKeywords = shadowExtraKws
            )
            val (afterSummon, summonedId) = SpellResolver.summonPlayerUnit(
                state = s,
                card = shadowCard,
                logs = logs,
                forceEphemeral = true,
                rng = activeRng
            )
            s = afterSummon
            shadowId = summonedId
            if (shadowId != null) {
                val updatedBoard = s.playerBoard.map { u ->
                    if (u.instanceId == shadowId) {
                        u.copy(
                            health = maxOf(1, u.health),
                            maxHealth = maxOf(1, u.maxHealth),
                            impactStacks = if (liveZed.isLeveledUp) maxOf(u.impactStacks, liveZed.impactStacks) else u.impactStacks
                        )
                    } else u
                }
                s = s.copy(playerBoard = updatedBoard)
                s = RoundEngine.refreshEvolveAndSeenKeywords(s, logs)
                val finalShadow = s.playerBoard.find { it.instanceId == shadowId }
                if (finalShadow != null) {
                    logs.add("${liveZed.template.name} triệu hồi ${finalShadow.template.name} (${finalShadow.effectivePower}|${finalShadow.health}) tấn công!")
                }
            }
        } else {
            val newShadowId = "eu_${CombatEngine.generateId()}"
            val beforeSize = s.enemyBoard.size
            s = SpellResolver.summonEnemyUnitFromPool(
                state = s,
                chosen = shadowTmpl,
                spendMana = 0,
                logs = logs,
                forceEphemeral = true,
                rng = activeRng,
                overrideUnitId = newShadowId
            )
            val added = s.enemyBoard.size > beforeSize && s.enemyBoard.any { it.instanceId == newShadowId }
            shadowId = if (added) newShadowId else null
            if (shadowId != null) {
                val updatedBoard = s.enemyBoard.map { u ->
                    if (u.instanceId == shadowId) {
                        val nextKws = u.keywords + shadowExtraKws + Keyword.EPHEMERAL
                        u.copy(
                            power = zedPow,
                            health = zedHp,
                            maxHealth = zedHp,
                            keywords = nextKws,
                            impactStacks = if (liveZed.isLeveledUp) maxOf(u.impactStacks, liveZed.impactStacks) else u.impactStacks,
                            hasBarrier = u.hasBarrier || nextKws.contains(Keyword.BARRIER),
                            hasSpellShield = u.hasSpellShield || nextKws.contains(Keyword.SPELLSHIELD),
                            hasDeathless = u.hasDeathless || nextKws.contains(Keyword.DEATHLESS)
                        )
                    } else u
                }
                s = s.copy(enemyBoard = updatedBoard)
                logs.add("${liveZed.template.name} của địch triệu hồi Phân Thân Bóng Tối ($zedPow|$zedHp) tấn công!")
            }
        }

        if (shadowId == null) return s to currentAttackerIds
        return s to (currentAttackerIds + shadowId)
    }

    fun checkGameOver(state: CombatState): CombatState =
        com.example.engine.checkGameOver(state)

    private fun applyXinZhao6StarAttackSweep(
        state: CombatState,
        attackers: List<UnitOnBoard>,
        logs: MutableList<String>
    ): CombatState {
        if (state.championId != "champ_xin_zhao" || state.starLevel < 6) return state
        val attackingXins = attackers.filter { atk ->
            state.playerBoard.any { it.instanceId == atk.instanceId && it.template.id == "card_xin_zhao" && !it.isSilenced && !it.isStunned }
        }
        if (attackingXins.isEmpty()) return state
        val liveEnemies = state.enemyBoard.filter { it.template.type != CardType.LANDMARK }
        if (liveEnemies.size <= 1) return state

        val primaryXin = attackingXins.first()
        val challengedByXinId = attackingXins.firstNotNullOfOrNull { xin ->
            state.challengedPairings[xin.instanceId]?.takeIf { eId -> liveEnemies.any { it.instanceId == eId } }
        }
        val blockingXinId = attackingXins.firstNotNullOfOrNull { xin ->
            state.blockPairings[xin.instanceId]?.takeIf { eId -> liveEnemies.any { it.instanceId == eId } }
        }
        val sparedEnemyId = challengedByXinId
            ?: blockingXinId
            ?: liveEnemies
                .filter { it.canBlockAttacker(primaryXin) }
                .maxWithOrNull(compareBy<UnitOnBoard> { it.effectivePower }.thenBy { it.health })
                ?.instanceId
            ?: liveEnemies
                .maxWithOrNull(compareBy<UnitOnBoard> { it.effectivePower }.thenBy { it.health })
                ?.instanceId

        var s = state
        val sparedName = liveEnemies.find { it.instanceId == sparedEnemyId }?.template?.name
        var sweepAttempts = 0
        liveEnemies.forEach { enemy ->
            if (enemy.instanceId != sparedEnemyId) {
                sweepAttempts++
                s = stunUnit(
                    state = s,
                    unitId = enemy.instanceId,
                    isEnemy = true,
                    isSpell = true,
                    fromAllyEffect = false,
                    logs = logs
                )
            }
        }
        if (sweepAttempts > 0) {
            logs.add("Bán Nguyệt Quét Ngang (Xin Zhao 6★): Quét Choáng toàn bộ kẻ địch, chỉ chừa lại ${sparedName ?: "1 mục tiêu"}!")
        }
        return s
    }

    private fun applyRekSai6StarAttackBuff(
        state: CombatState,
        attackerIds: Collection<String>,
        logs: MutableList<String>
    ): CombatState {
        if (state.championId != "champ_reksai" || state.starLevel < 6) return state
        val atkSet = attackerIds.toSet()
        if (atkSet.isEmpty()) return state
        val attackingLive = state.playerBoard.filter {
            it.instanceId in atkSet &&
                it.template.type != CardType.LANDMARK &&
                !it.isSilenced
        }
        val hasRekSai = attackingLive.any { it.template.id == "card_reksai" }
        val hasXersai = attackingLive.any { it.template.isXersai() }
        if (!hasRekSai || !hasXersai) return state

        val grantedKws = setOf(Keyword.TOUGH, Keyword.OVERWHELM)
        val nextTempPow = state.roundTempPowerBuffs.toMutableMap()
        val nextTempHp = state.roundTempHealthBuffs.toMutableMap()
        val nextTempKws = state.roundTempKeywords.toMutableMap()
        val buffedNames = mutableListOf<String>()

        val updatedBoard = state.playerBoard.map { u ->
            if (u.instanceId in atkSet &&
                u.template.type != CardType.LANDMARK &&
                !u.isSilenced &&
                (u.template.id == "card_reksai" || u.template.isXersai())
            ) {
                buffedNames += u.template.name
                nextTempPow[u.instanceId] = (nextTempPow[u.instanceId] ?: 0) + 2
                nextTempHp[u.instanceId] = (nextTempHp[u.instanceId] ?: 0) + 2
                val newlyAddedKws = grantedKws.filterTo(mutableSetOf()) { !u.keywords.contains(it) }
                if (newlyAddedKws.isNotEmpty()) {
                    nextTempKws[u.instanceId] = (nextTempKws[u.instanceId] ?: emptySet()) + newlyAddedKws
                }
                RoundEngine.applyPluckyPoroEmpowerment(
                    u.copy(
                        power = u.power + 2,
                        health = u.health + 2,
                        maxHealth = u.maxHealth + 2,
                        keywords = u.keywords + grantedKws
                    )
                )
            } else {
                u
            }
        }
        if (buffedNames.isEmpty()) return state
        var nextState = state.copy(
            playerBoard = updatedBoard,
            roundTempPowerBuffs = nextTempPow,
            roundTempHealthBuffs = nextTempHp,
            roundTempKeywords = nextTempKws
        )
        nextState = RoundEngine.refreshEvolveAndSeenKeywords(nextState, logs)
        nextState = RoundEngine.refreshPluckyPoroEmpowerment(nextState)
        logs.add("Nữ Hoàng Hư Không (6★): ${buffedNames.distinct().joinToString(", ")} nhận +2|+2, Kiên Cường và Áp Đảo trong vòng này!")
        return nextState
    }

    private fun applyMordekaiser5StarAttackSummon(
        state: CombatState,
        currentAttackerIds: List<String>,
        logs: MutableList<String>,
        rng: Random = Random.Default
    ): Pair<CombatState, List<String>> {
        if (state.championId != "champ_mordekaiser" ||
            state.starLevel < 5 ||
            state.playerBoard.size >= 6
        ) {
            return state to currentAttackerIds
        }
        val deadEnemy = state.enemyStrongestUnitDiedLastRound ?: return state to currentAttackerIds
        val origTmpl = deadEnemy.ambushOriginalTemplate ?: deadEnemy.template
        if (origTmpl.type == CardType.LANDMARK) return state to currentAttackerIds
        val activeRng = CombatEngine.resolveRng(state, rng)
        val extraKws = (deadEnemy.keywords - Keyword.STUN - Keyword.IMMOBILE - Keyword.CANT_BLOCK) + Keyword.EPHEMERAL
        val copyCard = RoundEngine.createHandInstance(origTmpl, isCreated = true).copy(
            bonusPower = deadEnemy.power - origTmpl.basePower,
            bonusHealth = deadEnemy.maxHealth - origTmpl.baseHealth,
            extraKeywords = extraKws
        )
        val (afterSummon, summonedId) = SpellResolver.summonPlayerUnit(
            state = state,
            card = copyCard,
            logs = logs,
            forceEphemeral = true,
            rng = activeRng
        )
        if (summonedId == null) return afterSummon to currentAttackerIds
        logs.add("Quân Đoàn Cõi Chết (5★): Triệu hồi bản sao Phù Du của ${origTmpl.name} (${deadEnemy.effectivePower}|${deadEnemy.maxHealth}) vào hàng tấn công!")
        return afterSummon to (currentAttackerIds + summonedId)
    }
}
