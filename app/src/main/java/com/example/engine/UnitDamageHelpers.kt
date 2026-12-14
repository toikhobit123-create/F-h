package com.example.engine

import com.example.model.CardCatalog
import com.example.model.Keyword
import com.example.model.UnitOnBoard
import kotlin.random.Random

internal fun performNonCombatStrike(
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
): CombatState {
    val activeRng = CombatEngine.resolveRng(state, rng)
    val strikerBoard = if (strikerIsPlayer) state.playerBoard else state.enemyBoard
    val striker = strikerBoard.find { it.instanceId == strikerId } ?: strikerSnapshot ?: return state
    val dmg = overrideDamage ?: striker.strikePower
    if (dmg <= 0) return state

    val targetBefore = (if (targetIsEnemy) state.enemyBoard else state.playerBoard)
        .find { it.instanceId == targetId }
    val targetName = targetBefore?.template?.name ?: ""
    val targetHadBarrier = targetBefore?.hasBarrier == true

    val (afterHit, actualDealt) = damageUnitWithResult(
        state = state,
        unitId = targetId,
        isEnemy = targetIsEnemy,
        damage = dmg,
        isSpell = false,
        fromAllyEffect = (strikerIsPlayer && !targetIsEnemy) || (!strikerIsPlayer && targetIsEnemy),
        logs = logs,
        rng = activeRng
    )
    var s = afterHit
    if (striker.keywords.contains(Keyword.LIFESTEAL) && actualDealt > 0) {
        s = applyLifesteal(s, forPlayer = strikerIsPlayer, dmg = actualDealt)
    }
    val targetSurvived = (if (targetIsEnemy) s.enemyBoard else s.playerBoard).any { it.instanceId == targetId }
    if (!targetSurvived) {
        s = applyKillBonuses(
            state = s,
            killerId = strikerId,
            isPlayerKiller = strikerIsPlayer,
            logs = logs,
            rng = activeRng,
            killerSnapshot = striker
        )
    }
    if (strikerIsPlayer && striker.template.id == "card_xin_zhao" && !striker.isSilenced && actualDealt > 0) {
        s = triggerXinZhao4StarIfEligible(s, strikerId, actualDealt, logs, activeRng)
    }
    if (!deferStrikeHook) {
        s = CombatResolutionEngine.onUnitStrike(s, strikerId, isPlayerStriker = strikerIsPlayer, hitNexus = false, logs = logs)
    }
    if (targetBefore != null) {
        val nextSeq = s.combatStrikeSeq + 1
        val entry = CombatStrikeEntry(
            strikeId = "noncombat_${nextSeq}_${strikerId}_$targetId",
            laneIndex = 0,
            strikeType = CombatStrikeType.NON_COMBAT_STRIKE,
            attackerId = strikerId,
            attackerName = striker.template.name,
            attackerIsPlayer = strikerIsPlayer,
            targetId = targetId,
            targetName = targetName,
            attackerDamage = actualDealt,
            isLifesteal = striker.keywords.contains(Keyword.LIFESTEAL),
            attackerKilledTarget = !targetSurvived,
            blockerHitBarrier = targetHadBarrier
        )
        s = s.copy(
            combatStrikeSeq = nextSeq,
            lastCombatStrikeBatch = CombatStrikeBatchRecord(
                batchId = "strike_batch_$nextSeq",
                strikes = listOf(entry)
            )
        )
    }
    return s
}

internal fun triggerXinZhao4StarIfEligible(
    state: CombatState,
    xinInstanceId: String,
    damageDealt: Int,
    logs: MutableList<String>,
    rng: Random = Random.Default
): CombatState {
    if (damageDealt <= 0 || state.championId != "champ_xin_zhao" || state.starLevel < 4) return state
    val challengedEnemyId = state.xinZhaoChallengedTargets[xinInstanceId]
    val skillCard = CardCatalog.getCard("skill_xin_zhao_4star")
    return resolveSingleSpellEffect(
        state = state,
        card = skillCard,
        sourceIsPlayer = true,
        logs = logs,
        targetUnitId = challengedEnemyId,
        bonusDmg = 0,
        rng = rng
    ) ?: state
}

internal fun applyKillBonuses(
    state: CombatState,
    killerId: String,
    isPlayerKiller: Boolean,
    logs: MutableList<String>,
    rng: Random = Random.Default,
    killerSnapshot: UnitOnBoard? = null
): CombatState {
    val board = if (isPlayerKiller) state.playerBoard else state.enemyBoard
    var fioraKillsReached = 0
    var fioraJustLeveled = false
    var fioraInstantWin = false
    val updated = board.map { u ->
        if (u.instanceId != killerId) {
            u
        } else {
            var nextUnit = u
            if (!nextUnit.isSilenced) {
                if (nextUnit.keywords.contains(Keyword.FURY)) {
                    if (nextUnit.template.id == "card_rong_dat") {
                        logs.add("${nextUnit.template.name} kích hoạt Cuồng Nộ (+0|+2)!")
                        nextUnit = nextUnit.copy(
                            health = nextUnit.health + 2,
                            maxHealth = nextUnit.maxHealth + 2
                        )
                    } else {
                        logs.add("${nextUnit.template.name} kích hoạt Cuồng Nộ (+1|+1)!")
                        nextUnit = nextUnit.copy(
                            power = nextUnit.power + 1,
                            health = nextUnit.health + 1,
                            maxHealth = nextUnit.maxHealth + 1
                        )
                    }
                }
                if (nextUnit.template.id == "card_fiora") {
                    val nextKills = nextUnit.killCount + 1
                    fioraKillsReached = nextKills
                    nextUnit = nextUnit.copy(killCount = nextKills)
                    logs.add("Fiora hạ gục kẻ địch ($nextKills/4)!")
                    if (!nextUnit.isLeveledUp && nextKills >= 2) {
                        fioraJustLeveled = true
                        nextUnit = ChampionLevelUpEngine.upgradeChampionUnitToLv2(nextUnit)
                        logs.add("★ Fiora ĐÃ THĂNG CẤP! (+${nextUnit.template.levelUpPowerBonus}|+${nextUnit.template.levelUpHealthBonus})")
                    }
                    if (nextKills >= 4) {
                        fioraInstantWin = true
                    }
                }
                if (nextUnit.template.id == "card_xin_zhao" && nextUnit.isLeveledUp) {
                    logs.add("Xin Zhao (Lv2) hạ gục kẻ địch và nhận +1|+1 vĩnh viễn!")
                    nextUnit = nextUnit.copy(
                        power = nextUnit.power + 1,
                        health = nextUnit.health + 1,
                        maxHealth = nextUnit.maxHealth + 1
                    )
                }
                if (nextUnit.equippedGear?.id == "card_truong_thuong_dung_cam") {
                    logs.add("Trường Thương Dũng Cảm: ${nextUnit.template.name} hạ gục địch, nhận +2 Máu tối đa!")
                    nextUnit = nextUnit.copy(
                        health = nextUnit.health + 2,
                        maxHealth = nextUnit.maxHealth + 2
                    )
                }
            }
            if (isPlayerKiller &&
                nextUnit.template.type != com.example.model.CardType.LANDMARK &&
                state.championId == "champ_xin_zhao" &&
                state.starLevel >= 2
            ) {
                val fullHp = nextUnit.maxHealth
                logs.add("Bản Lĩnh Đấu Sĩ (2★): ${nextUnit.template.name} tiêu diệt địch, nhận +1|+0 và hồi đầy Máu ($fullHp)!")
                nextUnit = nextUnit.copy(
                    power = nextUnit.power + 1,
                    health = fullHp
                )
            }
            if (isPlayerKiller &&
                nextUnit.template.id == "card_mordekaiser" &&
                !nextUnit.isSilenced &&
                state.championId == "champ_mordekaiser" &&
                state.starLevel >= 6
            ) {
                logs.add("Vương Quốc Linh Hồn (6★): ${nextUnit.template.name} tiêu diệt kẻ địch, nhận +1|+0!")
                nextUnit = RoundEngine.applyPluckyPoroEmpowerment(
                    nextUnit.copy(
                        power = nextUnit.power + 1,
                        modifierNotes = nextUnit.modifierNotes + com.example.model.CardModifierEntry(
                            source = "Pow 6★ Mordekaiser (Vương Quốc Linh Hồn)",
                            powerDelta = 1
                        )
                    )
                )
            }
            nextUnit
        }
    }
    var s = if (isPlayerKiller) state.copy(playerBoard = updated) else state.copy(enemyBoard = updated)
    if (fioraJustLeveled) {
        s = ChampionLevelUpEngine.registerLeveledUpChampionsAndSyncBoard(s, listOf("card_fiora"), isPlayer = isPlayerKiller)
        if (isPlayerKiller) {
            s = ChampionLevelUpEngine.applyPlayerLevelUpRelicsAndPowers(s, listOf("card_fiora"), logs)
        }
    }
    val killer = (if (isPlayerKiller) s.playerBoard else s.enemyBoard).find { it.instanceId == killerId }
    if (killer != null && !killer.isSilenced && killer.template.id == "card_camavoran_dragon") {
        s = if (isPlayerKiller) {
            dealDamageToEnemyNexus(s, 1, logs)
        } else {
            dealDamageToPlayerNexus(s, 1, logs)
        }
        s = applyLifesteal(s, forPlayer = isPlayerKiller, dmg = 1)
        logs.add("${killer.template.name} tiêu diệt kẻ địch, hút 1 Máu từ Nhà Chính đối phương!")
    }
    if (fioraInstantWin && fioraKillsReached >= 4) {
        s = if (isPlayerKiller) {
            logs.add("★ Fiora đạt 4/4 hạ gục — lập tức trừ hết máu Nhà Chính địch!")
            s.copy(enemyNexusHp = 0)
        } else if (s.playerNexusImmuneRounds > 0) {
            logs.add("Vương Quốc Linh Hồn (6★): Nhà Chính đang miễn nhiễm, không thể bị phá hủy bởi Fiora trong vòng này!")
            s
        } else {
            logs.add("★ Fiora đạt 4/4 hạ gục — lập tức trừ hết máu Nhà Chính của bạn!")
            s.copy(playerNexusHp = 0)
        }
        s = checkGameOver(s)
    }
    if (s.phase == CombatPhase.GAME_OVER) return s

    val resolvedKiller = killer ?: killerSnapshot?.takeIf { !it.isSilenced }
    if (isPlayerKiller && resolvedKiller != null && resolvedKiller.template.isChampion && !resolvedKiller.isSilenced) {
        val succubusCount = s.equippedRelics.count { it.id == "R0053" }
        if (succubusCount > 0 && CardCatalog.huskTemplates.isNotEmpty()) {
            val activeRng = CombatEngine.resolveRng(s, rng)
            repeat(succubusCount) {
                if (s.playerBoard.size < 6) {
                    val huskTmpl = CardCatalog.huskTemplates.random(activeRng)
                    s = summonPlayerUnit(
                        state = s,
                        card = RoundEngine.createHandInstance(huskTmpl, isCreated = true),
                        logs = logs,
                        rng = activeRng
                    ).first
                    logs.add("Dấu Ấn Yêu Nữ (${resolvedKiller.template.name}): Triệu hồi ${huskTmpl.name} (1|1)!")
                }
            }
            s = CombatEngine.advanceRngStep(s, rng)
        }
    }
    return s
}

internal fun applyLifesteal(state: CombatState, forPlayer: Boolean, dmg: Int): CombatState {
    if (dmg <= 0) return state
    return if (forPlayer) {
        state.copy(playerNexusHp = minOf(state.playerMaxHp, state.playerNexusHp + dmg))
    } else {
        state.copy(enemyNexusHp = minOf(state.enemyMaxHp, state.enemyNexusHp + dmg))
    }
}

internal fun damageUnit(
    state: CombatState,
    unitId: String,
    isEnemy: Boolean,
    damage: Int,
    isSpell: Boolean = false,
    fromAllyEffect: Boolean = false,
    logs: MutableList<String>,
    rng: Random = Random.Default
): CombatState = damageUnitWithResult(state, unitId, isEnemy, damage, isSpell, fromAllyEffect, logs, rng).first

internal fun isAttackingXinZhao6StarSpellImmune(
    state: CombatState,
    unit: UnitOnBoard
): Boolean =
    state.championId == "champ_xin_zhao" &&
        state.starLevel >= 6 &&
        unit.ownerIsPlayer &&
        unit.template.id == "card_xin_zhao" &&
        !unit.isSilenced &&
        state.playerInitiatedCombat &&
        (state.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE ||
            state.phase == CombatPhase.COMBAT_RESOLUTION_PHASE) &&
        state.attackingUnitIds.contains(unit.instanceId)

internal fun damageUnitWithResult(
    state: CombatState,
    unitId: String,
    isEnemy: Boolean,
    damage: Int,
    isSpell: Boolean = false,
    fromAllyEffect: Boolean = false,
    logs: MutableList<String>,
    rng: Random = Random.Default,
    fromPlayerAttack: Boolean = false
): Pair<CombatState, Int> {
    if (damage <= 0) return state to 0
    val activeRng = CombatEngine.resolveRng(state, rng)
    val board = if (isEnemy) state.enemyBoard else state.playerBoard
    val originalTarget = board.find { it.instanceId == unitId } ?: return state to 0
    if (originalTarget.template.type == com.example.model.CardType.LANDMARK) return state to 0

    if (!isEnemy && originalTarget.template.id == "card_guardian_follower" && !originalTarget.isSilenced && fromAllyEffect) {
        logs.add("${originalTarget.template.name} miễn nhiễm sát thương từ bài phép/Kỹ Năng đồng minh.")
        return state to 0
    }

    if (isSpell && !fromAllyEffect && isAttackingXinZhao6StarSpellImmune(state, originalTarget)) {
        logs.add("Bán Nguyệt Quét Ngang (Xin Zhao 6★): ${originalTarget.template.name} đang tấn công nên miễn nhiễm bài phép!")
        return state to 0
    }

    if (isSpell && !fromAllyEffect && originalTarget.hasSpellShield) {
        val updated = board.map {
            if (it.instanceId == unitId) it.copy(hasSpellShield = false, keywords = it.keywords - Keyword.SPELLSHIELD) else it
        }
        logs.add("Khiên Phép của ${originalTarget.template.name} đã hóa giải bài phép!")
        val next = if (isEnemy) state.copy(enemyBoard = updated) else state.copy(playerBoard = updated)
        return next to 0
    }

    var effectiveTargetId = unitId
    var effectiveTarget = originalTarget
    val visitedRedirectIds = mutableSetOf(unitId)
    while (true) {
        val redirectId = state.roundDamageRedirectToUnitId[effectiveTargetId] ?: break
        if (!visitedRedirectIds.add(redirectId)) break
        val protector = board.find {
            it.instanceId == redirectId &&
                !it.isSilenced &&
                it.template.type != com.example.model.CardType.LANDMARK
        } ?: break
        effectiveTargetId = protector.instanceId
        effectiveTarget = protector
    }
    if (effectiveTargetId != unitId) {
        logs.add("${effectiveTarget.template.name} gánh $damage sát thương thay cho ${originalTarget.template.name}!")
    }

    if (!effectiveTarget.isSilenced && effectiveTarget.attachedItems.any { it.cannotTakeDamageOrDie }) {
        logs.add("Phước Lành Zhonya: ${effectiveTarget.template.name} không thể nhận sát thương!")
        return state to 0
    }

    if (!isEnemy &&
        !effectiveTarget.isSilenced &&
        effectiveTarget.template.id == "card_mordekaiser" &&
        (effectiveTarget.isLevel3 || state.mordekaiserLv3Unlocked) &&
        state.championId == "champ_mordekaiser" &&
        state.starLevel >= 6
    ) {
        logs.add("Vương Quốc Linh Hồn (Lv3): ${effectiveTarget.template.name} miễn nhiễm mọi loại sát thương!")
        return state to 0
    }

    if (effectiveTarget.hasBarrier) {
        val updated = board.map {
            if (it.instanceId == effectiveTargetId) {
                it.copy(hasBarrier = false)
            } else it
        }
        logs.add("Lá Chắn của ${effectiveTarget.template.name} đã đỡ sát thương!")
        val next = if (isEnemy) state.copy(enemyBoard = updated) else state.copy(playerBoard = updated)
        return next to 0
    }

    val agitatedBonus = if (effectiveTarget.keywords.contains(Keyword.AGITATED)) 1 else 0
    val deathMarkBonus = if (isEnemy && effectiveTarget.hasDeathMark) 1 else 0
    val rawDamage = damage + agitatedBonus + deathMarkBonus
    val afterTough = if (effectiveTarget.keywords.contains(Keyword.TOUGH)) maxOf(0, rawDamage - 1) else rawDamage
    val crystallizeMult = if (isEnemy && effectiveTarget.effectivePower == 0 && state.championId == "champ_anivia" && state.starLevel >= 6) 2 else 1
    val deathMarkDoubleMult = if (isEnemy && effectiveTarget.hasDeathMark && state.championId == "champ_zed" && state.starLevel >= 6) 2 else 1
    val actualDmg = afterTough * crystallizeMult * deathMarkDoubleMult
    if (actualDmg <= 0) return state to 0
    val isVladimir4StarAllyProtected = !isEnemy &&
        fromAllyEffect &&
        state.championId == "champ_vladimir" &&
        state.starLevel >= 4
    val rawNewHp = effectiveTarget.health - actualDmg
    val finalClampedHp = if (isVladimir4StarAllyProtected && rawNewHp < 1) 1 else rawNewHp
    val effectiveDealt = if (finalClampedHp <= 0) actualDmg else maxOf(0, effectiveTarget.health - finalClampedHp)
    val vlad4StarPreventedLethal = isVladimir4StarAllyProtected && rawNewHp < 1
    val survivedRealDamage = effectiveDealt > 0 || vlad4StarPreventedLethal

    if (finalClampedHp <= 0) {
        val slainByPlayer = (isEnemy && !fromAllyEffect) || (!isEnemy && fromAllyEffect)
        val afterRemoval = removeUnit(state, effectiveTargetId, isEnemy, logs, activeRng, countsAsSlay = true, slainByPlayer = slainByPlayer, fromDamage = true)
        val afterOverflow = if (isEnemy && effectiveTarget.hasDeathMark && state.championId == "champ_zed" && state.starLevel >= 6) {
            val excess = maxOf(0, actualDmg - effectiveTarget.health)
            if (excess > 0) {
                logs.add("Tuyệt Kỹ Cấm Thuật (6★): $excess sát thương dư xuyên thẳng vào Nhà Chính địch!")
                dealDamageToEnemyNexus(afterRemoval, excess, logs)
            } else {
                afterRemoval
            }
        } else {
            afterRemoval
        }
        return afterOverflow to actualDmg
    } else if (!survivedRealDamage) {
        return CombatEngine.advanceRngStep(state, rng) to 0
    } else {
        if (vlad4StarPreventedLethal) {
            logs.add("Nỗi Đau Bất Tận (4★): ${effectiveTarget.template.name} giữ lại tối thiểu 1 Máu!")
        }
        var newPow = effectiveTarget.power
        var updatedMaxHp = effectiveTarget.maxHealth
        var finalHp = finalClampedHp

        if (isEnemy) {
            newPow = PowerResolver.onEnemyDamagedPowerReduction(
                state = state,
                currentPower = newPow,
                actualDamage = effectiveDealt,
                fromPlayerAttack = fromPlayerAttack,
                logs = logs,
                targetName = effectiveTarget.template.name
            )
            if (effectiveDealt > 0 && RoundEngine.canonicalEnemyPowerKey(state.encounterNode.enemyPowerTitle) == "DEMACIA_FORTITUDE") {
                newPow += 1
                finalHp += 1
                updatedMaxHp += 1
                logs.add("Lá Chắn Thép Demacia: ${effectiveTarget.template.name} sống sót và nhận +1|+1!")
            }
        }
        if (!isEnemy && survivedRealDamage && state.championId == "champ_anivia" && state.starLevel >= 4) {
            newPow += 1
            finalHp += 1
            updatedMaxHp += 1
            logs.add("Bền Bỉ (4★): ${effectiveTarget.template.name} sống sót qua sát thương và nhận +1|+1!")
        }
        if (!isEnemy && survivedRealDamage && state.championId == "champ_tahm_kench" && state.starLevel >= 1) {
            val starBuff = if (state.starLevel >= 3) 2 else 1
            newPow += starBuff
            finalHp += starBuff
            updatedMaxHp += starBuff
            val powerName = if (state.starLevel >= 3) "Dã Tâm Trừng Phạt II (3★)" else "Dã Tâm Trừng Phạt (1★)"
            logs.add("$powerName: ${effectiveTarget.template.name} sống sót qua sát thương và nhận +$starBuff|+$starBuff!")
        }
        var nextRoundTempPowerBuffs = state.roundTempPowerBuffs
        if (!isEnemy &&
            fromAllyEffect &&
            survivedRealDamage &&
            effectiveTarget.template.type != com.example.model.CardType.LANDMARK &&
            state.championId == "champ_vladimir" &&
            state.starLevel >= 1
        ) {
            newPow += 2
            nextRoundTempPowerBuffs = nextRoundTempPowerBuffs + (
                effectiveTargetId to ((nextRoundTempPowerBuffs[effectiveTargetId] ?: 0) + 2)
            )
            val powerName = if (state.starLevel >= 3) "Xung Kích Đỏ Thẫm II (3★)" else "Xung Kích Đỏ Thẫm (1★)"
            logs.add("$powerName: ${effectiveTarget.template.name} sống sót sau sát thương và nhận +2|+0 trong vòng này!")
        }
        var extraGrantedKws = effectiveTarget.keywords
        var grantedXin2StarTough = false
        if (!isEnemy &&
            survivedRealDamage &&
            effectiveTarget.template.type != com.example.model.CardType.LANDMARK &&
            state.championId == "champ_xin_zhao" &&
            state.starLevel >= 2
        ) {
            if (!extraGrantedKws.contains(Keyword.TOUGH)) {
                extraGrantedKws = extraGrantedKws + Keyword.TOUGH
                grantedXin2StarTough = true
                logs.add("Bản Lĩnh Đấu Sĩ (2★): ${effectiveTarget.template.name} nhận sát thương và sống sót, nhận Kiên Cường!")
            }
        }
        var nextImpactStacks = effectiveTarget.impactStacks
        var nextSpiritStacks = effectiveTarget.spiritStacks
        var nextHasBarrier = effectiveTarget.hasBarrier
        var nextHasSpellShield = effectiveTarget.hasSpellShield
        var nextHasDeathless = effectiveTarget.hasDeathless
        var nextModifierNotes = effectiveTarget.modifierNotes
        var nextSurviveTriggers = effectiveTarget.surviveDamageTriggersThisRound
        if (!isEnemy &&
            survivedRealDamage &&
            effectiveTarget.template.type != com.example.model.CardType.LANDMARK &&
            state.championId == "champ_lissandra" &&
            state.starLevel >= 6 &&
            nextSurviveTriggers < 1
        ) {
            nextSurviveTriggers += 1
            newPow += 3
            finalHp += 3
            updatedMaxHp += 3
            logs.add("Quyền Năng Băng Tộc (6★): ${effectiveTarget.template.name} sống sót qua sát thương và nhận vĩnh viễn +3|+3!")
        }
        if (!isEnemy && survivedRealDamage && effectiveTarget.template.isChampion && !effectiveTarget.isSilenced) {
            val buckleCount = state.equippedRelics.count { it.id == "R0019" }
            if (buckleCount > 0) {
                val buff = 2 * buckleCount
                newPow += buff
                finalHp += buff
                updatedMaxHp += buff
                repeat(buckleCount) {
                    nextModifierNotes = nextModifierNotes + com.example.model.CardModifierEntry(
                        source = "Thắt Lưng Cuồng Binh",
                        powerDelta = 2,
                        healthDelta = 2
                    )
                }
                logs.add("Thắt Lưng Cuồng Binh: ${effectiveTarget.template.name} nhận +$buff|+$buff!")
            }
            val plateCount = state.equippedRelics.count { it.id == "R0159" }
            if (plateCount > 0) {
                val buff = 3 * plateCount
                newPow += buff
                finalHp += buff
                updatedMaxHp += buff
                val grantedKeywords = mutableListOf<Keyword>()
                repeat(plateCount) {
                    val pool = Keyword.sharablePool.filterNot { it in extraGrantedKws }.ifEmpty { Keyword.sharablePool }
                    val rolledKw = pool.random(activeRng)
                    extraGrantedKws = extraGrantedKws + rolledKw
                    grantedKeywords.add(rolledKw)
                    var spiritDelta = 0
                    when (rolledKw) {
                        Keyword.BARRIER -> nextHasBarrier = true
                        Keyword.SPELLSHIELD -> nextHasSpellShield = true
                        Keyword.DEATHLESS -> nextHasDeathless = true
                        Keyword.IMPACT -> nextImpactStacks += 1
                        Keyword.SPIRIT -> {
                            nextSpiritStacks += 1
                            spiritDelta = 1
                            newPow += 1
                            finalHp += 1
                            updatedMaxHp += 1
                        }
                        else -> Unit
                    }
                    nextModifierNotes = nextModifierNotes + com.example.model.CardModifierEntry(
                        source = "Binh Đoàn Vệ Binh",
                        powerDelta = 3 + spiritDelta,
                        healthDelta = 3 + spiritDelta,
                        detail = rolledKw.displayName
                    )
                }
                val kwNames = grantedKeywords.joinToString(", ") { it.displayName }
                logs.add("Binh Đoàn Vệ Binh: ${effectiveTarget.template.name} nhận +$buff|+$buff và đặc điểm $kwNames!")
            }
        }

        val updated = board.map {
            if (it.instanceId == effectiveTargetId) {
                val nextUnit = it.copy(
                    health = finalHp,
                    maxHealth = updatedMaxHp,
                    power = newPow,
                    keywords = extraGrantedKws,
                    impactStacks = nextImpactStacks,
                    spiritStacks = nextSpiritStacks,
                    hasBarrier = nextHasBarrier,
                    hasSpellShield = nextHasSpellShield,
                    hasDeathless = nextHasDeathless,
                    surviveDamageTriggersThisRound = nextSurviveTriggers,
                    disguisedAs = if (survivedRealDamage) null else it.disguisedAs,
                    modifierNotes = nextModifierNotes
                )
                if (!isEnemy && newPow > it.power) {
                    RoundEngine.applyPluckyPoroEmpowerment(nextUnit)
                } else {
                    nextUnit
                }
            } else it
        }
        val nextSurvivedCount = if (!isEnemy && survivedRealDamage && effectiveTarget.template.type != com.example.model.CardType.LANDMARK) {
            state.playerAlliesSurvivedDamageCount + 1
        } else {
            state.playerAlliesSurvivedDamageCount
        }
        var s = if (isEnemy) {
            state.copy(enemyBoard = updated)
        } else {
            state.copy(
                playerBoard = updated,
                roundTempPowerBuffs = nextRoundTempPowerBuffs,
                playerAlliesSurvivedDamageCount = nextSurvivedCount
            )
        }
        if (grantedXin2StarTough) {
            s = RoundEngine.refreshEvolveAndSeenKeywords(s, logs)
        }
        if (!isEnemy && nextHasDeathless) {
            s = PowerResolver.applyMordekaiser3StarDeathlessBuff(s, effectiveTargetId, logs)
        }

        if (survivedRealDamage && effectiveTarget.template.id == "card_mortal_prophet" && !effectiveTarget.isSilenced) {
            if (!isEnemy) {
                s = dealDamageToEnemyNexus(s, 1, logs)
                logs.add("Tiên Tri Chết Chóc sống sót: Gây 1 sát thương lên Nhà Chính địch!")
            } else {
                s = dealDamageToPlayerNexus(s, 1, logs)
            }
        }
        if (survivedRealDamage && effectiveTarget.template.id == "card_huyet_do" && !effectiveTarget.isSilenced) {
            if (!isEnemy) {
                s = dealDamageToEnemyNexus(s, 1, logs)
                logs.add("Huyết Đồ sống sót: Gây 1 sát thương lên Nhà Chính địch!")
            } else {
                s = dealDamageToPlayerNexus(s, 1, logs)
                logs.add("Huyết Đồ của địch sống sót: Gây 1 sát thương lên Nhà Chính của bạn!")
            }
        }
        if (survivedRealDamage && effectiveTarget.template.id == "card_huyet_giam" && !effectiveTarget.isSilenced) {
            val crimsonPool = listOf("card_huyet_hau", "card_huyet_do", "card_huyet_minh", "card_huyet_giam")
            val chosenCard = com.example.model.CardCatalog.getCard(crimsonPool.random(activeRng))
            if (!isEnemy) {
                if (s.playerHand.size < 10) {
                    s = s.copy(playerHand = s.playerHand + RoundEngine.createHandInstance(chosenCard, isCreated = true))
                    logs.add("Huyết Giám sống sót: Tạo trên tay 1 lá ${chosenCard.name}!")
                }
            } else {
                s = RoundEngine.addEnemyCreatedCardToHand(s, chosenCard, logs)
            }
        }
        return CombatEngine.advanceRngStep(s, rng) to effectiveDealt
    }
}

internal fun dealDamageToEnemyNexus(state: CombatState, dmg: Int, logs: MutableList<String>): CombatState {
    if (dmg <= 0 || state.phase == CombatPhase.GAME_OVER) return state
    val hasEnemyNexusTough = state.enemyBoard.any {
        it.template.id == "card_lissandra" && it.isLeveledUp && !it.isSilenced
    }
    val effectiveDmg = if (hasEnemyNexusTough) maxOf(0, dmg - 1) else dmg
    if (effectiveDmg <= 0) return state
    var s = state.copy(
        enemyNexusHp = maxOf(0, state.enemyNexusHp - effectiveDmg),
        playerPlunderActive = true
    )
    s = PowerResolver.onEnemyNexusDamaged(s)
    return checkGameOver(s)
}

internal fun dealDamageToPlayerNexus(
    state: CombatState,
    dmg: Int,
    logs: MutableList<String>,
    fromPlayerSource: Boolean = false,
    capAtOneIfAtOne: Boolean = false
): CombatState {
    if (dmg <= 0 || state.phase == CombatPhase.GAME_OVER) return state
    if (state.playerNexusImmuneRounds > 0) {
        logs.add("Vương Quốc Linh Hồn (6★): Nhà Chính miễn nhiễm sát thương trong vòng này!")
        return state
    }
    val hasNexusTough = state.equippedRelics.any { it.nexusTough } ||
        PowerResolver.hasNexusToughPower(state) ||
        state.playerBoard.any { it.template.id == "card_lissandra" && it.isLeveledUp && !it.isSilenced }
    val effectiveDmg = if (hasNexusTough) maxOf(0, dmg - 1) else dmg
    if (effectiveDmg <= 0) return state
    val isVladimir4StarProtected = fromPlayerSource &&
        state.championId == "champ_vladimir" &&
        state.starLevel >= 4
    val isAtOneSelfDamageProtected = fromPlayerSource &&
        state.playerNexusHp <= 1 &&
        (state.championId == "champ_vladimir" || capAtOneIfAtOne)
    val rawNextHp = state.playerNexusHp - effectiveDmg
    val triggersMordekaiserNexusShield = state.championId == "champ_mordekaiser" &&
        state.starLevel >= 6 &&
        state.playerNexusHp > 1 &&
        rawNextHp <= 1
    val nextHp = if (triggersMordekaiserNexusShield || isVladimir4StarProtected || isAtOneSelfDamageProtected) {
        maxOf(1, rawNextHp)
    } else {
        maxOf(0, rawNextHp)
    }
    val actualDealt = maxOf(0, state.playerNexusHp - nextHp)
    if (isVladimir4StarProtected && rawNextHp < 1) {
        logs.add("Nỗi Đau Bất Tận (4★): Nhà Chính của bạn không thể giảm xuống dưới 1 Máu!")
    } else if (isAtOneSelfDamageProtected && rawNextHp < 1) {
        logs.add("Nhà Chính đã ở mức 1 Máu — hiệu ứng vẫn hoạt động và không trừ thêm Máu!")
    }
    var s = state.copy(
        playerNexusHp = nextHp,
        playerNexusImmuneRounds = if (triggersMordekaiserNexusShield) 1 else state.playerNexusImmuneRounds
    )
    if (triggersMordekaiserNexusShield) {
        logs.add("Vương Quốc Linh Hồn (6★): Máu Nhà Chính giảm xuống còn 1 — nhận Miễn nhiễm sát thương và không thể bị phá hủy trong 1 vòng!")
    }
    if (fromPlayerSource && actualDealt > 0 && s.championId == "champ_vladimir" && s.starLevel >= 6) {
        val weakestEnemy = s.enemyBoard
            .filter { it.template.type != com.example.model.CardType.LANDMARK }
            .minWithOrNull(compareBy<UnitOnBoard> { it.effectivePower }.thenBy { it.health })
        if (weakestEnemy != null) {
            logs.add("Máu Độc (6★): Gây $actualDealt sát thương lên kẻ địch yếu nhất (${weakestEnemy.template.name})!")
            s = damageUnit(
                state = s,
                unitId = weakestEnemy.instanceId,
                isEnemy = true,
                damage = actualDealt,
                isSpell = false,
                fromAllyEffect = false,
                logs = logs
            )
        }
    }
    return checkGameOver(s)
}

internal fun checkGameOver(state: CombatState): CombatState {
    if (state.phase == CombatPhase.GAME_OVER) return state
    return when {
        state.enemyNexusHp <= 0 -> state.copy(phase = CombatPhase.GAME_OVER, playerWon = true)
        state.playerNexusHp <= 0 -> state.copy(phase = CombatPhase.GAME_OVER, playerWon = false)
        else -> state
    }
}
