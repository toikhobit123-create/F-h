package com.example.engine

import com.example.model.CardCatalog
import com.example.model.CardType
import com.example.model.HandCardInstance
import com.example.model.Keyword
import com.example.model.KeywordCategory
import com.example.model.UnitOnBoard
import com.example.model.effectiveStats
import com.example.model.isBaronNashorCardId
import com.example.model.isXersai
import kotlin.random.Random

internal fun cleanCombatUnitReferences(
    state: CombatState,
    unitId: String,
    removeFromBlocksEvenIfCommitted: Boolean = false
): CombatState {
    val cleanAttackers = state.attackingUnitIds.filterNot { it == unitId }
    val cleanChallenges = state.challengedPairings.filter { (k, v) -> k != unitId && v != unitId }
    val nextSelectedChallenger = if (state.selectedAttackerForChallenger == unitId) null else state.selectedAttackerForChallenger
    val nextSelectedBlockEnemy = if (state.selectedEnemyAttackerForBlock == unitId) null else state.selectedEnemyAttackerForBlock
    val cleanPairings = state.blockPairings.filter { (k, v) -> k != unitId && v != unitId }
    val cleanRedirects = state.roundDamageRedirectToUnitId.filter { (k, v) -> k != unitId && v != unitId }
    return if (!state.blockCommitted || removeFromBlocksEvenIfCommitted) {
        val removedAttackers = state.blockPairings.filter { (k, v) -> k == unitId || v == unitId }.keys
        val cleanLocked = state.lockedBlockAttackerIds - unitId - removedAttackers
        state.copy(
            attackingUnitIds = cleanAttackers,
            challengedPairings = cleanChallenges,
            blockPairings = cleanPairings,
            lockedBlockAttackerIds = cleanLocked,
            roundDamageRedirectToUnitId = cleanRedirects,
            selectedAttackerForChallenger = nextSelectedChallenger,
            selectedEnemyAttackerForBlock = nextSelectedBlockEnemy
        )
    } else {
        state.copy(
            attackingUnitIds = cleanAttackers,
            challengedPairings = cleanChallenges,
            blockPairings = cleanPairings,
            roundDamageRedirectToUnitId = cleanRedirects,
            selectedAttackerForChallenger = nextSelectedChallenger,
            selectedEnemyAttackerForBlock = nextSelectedBlockEnemy
        )
    }
}

internal fun restoreCapturedUnit(
    state: CombatState,
    cap: UnitOnBoard,
    logs: MutableList<String>
): Pair<CombatState, UnitOnBoard?> {
    val origTemplate = cap.ambushOriginalTemplate ?: cap.template
    return if (cap.ownerIsPlayer) {
        if (state.playerBoard.size >= 6) return state to null
        val handCard = RoundEngine.createHandInstance(
            origTemplate,
            isFleeting = origTemplate.keywords.contains(Keyword.FLEETING),
            isCreated = false
        ).let { base ->
            if (cap.attachedItems.isNotEmpty()) {
                val eff = origTemplate.effectiveStats(cap.attachedItems)
                base.copy(
                    attachedItems = cap.attachedItems,
                    effectiveCost = eff.effectiveCost,
                    bonusPower = eff.bonusPower,
                    bonusHealth = eff.bonusHealth,
                    extraKeywords = cap.attachedItems.flatMap { it.allGrantedKeywords }.toSet()
                )
            } else base
        }
        val (afterSummon, summonedId) = summonPlayerUnit(
            state = state,
            card = handCard,
            logs = logs,
            overrideUnitId = cap.instanceId
        )
        val restored = afterSummon.playerBoard.find { it.instanceId == summonedId }
        if (restored != null) {
            logs.add("${restored.template.name} được giải thoát trở lại Hàng Chờ!")
        }
        afterSummon to restored
    } else {
        if (state.enemyBoard.size >= 6) return state to null
        val afterSummon = summonEnemyUnitFromPool(
            state = state,
            chosen = origTemplate,
            spendMana = 0,
            logs = logs,
            overrideUnitId = cap.instanceId
        )
        val restored = afterSummon.enemyBoard.find { it.instanceId == cap.instanceId }
        if (restored != null) {
            logs.add("${restored.template.name} của địch được giải thoát trở lại Hàng Chờ!")
        }
        afterSummon to restored
    }
}

internal fun releaseCapturedUnits(
    state: CombatState,
    captor: UnitOnBoard,
    logs: MutableList<String>
): CombatState {
    if (captor.capturedUnits.isEmpty()) return state
    var s = state
    for (cap in captor.capturedUnits) {
        s = restoreCapturedUnit(s, cap, logs).first
    }
    return s
}

private fun applyMordekaiserDeathAndSlayEffects(
    state: CombatState,
    target: UnitOnBoard,
    isEnemy: Boolean,
    countsAsSlay: Boolean,
    slainByPlayer: Boolean,
    logs: MutableList<String>,
    activeRng: Random
): CombatState {
    var s = state
    if (countsAsSlay && slainByPlayer && s.mordekaiserAttackDrainActive) {
        val beforeHp = s.enemyNexusHp
        s = dealDamageToEnemyNexus(s, 1, logs)
        val drained = maxOf(0, beforeHp - s.enemyNexusHp)
        if (drained > 0) {
            s = applyLifesteal(s, forPlayer = true, dmg = drained)
        }
        logs.add("Mordekaiser (Hào Quang Tấn Công): Hấp Thụ 1 Máu từ Nhà Chính địch!")
    }
    if (!isEnemy) {
        val points = if (target.effectivePower >= 5) 2 else 1
        val nextProgress = s.mordekaiserAllyDeathsProgress + points
        s = s.copy(
            mordekaiserAllyDeathsProgress = nextProgress,
            playerBoard = s.playerBoard.map { u ->
                if (u.template.id == "card_mordekaiser" && !u.isLeveledUp && !u.isSilenced) {
                    u.copy(levelProgress = nextProgress)
                } else u
            }
        )
        if (nextProgress >= 15 && !s.leveledUpPlayerChampionIds.contains("card_mordekaiser")) {
            s = ChampionLevelUpEngine.checkChampionLevelUps(s, logs)
        }
    }
    if (!isEnemy &&
        countsAsSlay &&
        slainByPlayer &&
        s.playerBoard.any { it.template.id == "card_mordekaiser" && !it.isSilenced && it.instanceId != target.instanceId } &&
        s.playerBoard.size < 6
    ) {
        val origTmpl = target.ambushOriginalTemplate ?: target.template
        val itemKws = target.attachedItems.flatMap { it.allGrantedKeywords }.toSet()
        val effStats = origTmpl.effectiveStats(target.attachedItems)
        val reviveCard = HandCardInstance(
            instanceId = "rev_${CombatEngine.generateId()}",
            template = origTmpl,
            attachedItems = target.attachedItems,
            effectiveCost = effStats.effectiveCost,
            bonusPower = effStats.bonusPower,
            bonusHealth = effStats.bonusHealth,
            extraKeywords = itemKws
        )
        val (revivedState, revivedId) = summonPlayerUnit(
            state = s,
            card = reviveCard,
            logs = logs,
            forceEphemeral = false,
            rng = activeRng
        )
        s = revivedState
        if (revivedId != null) {
            logs.add("Mordekaiser hồi sinh đồng minh vừa bị thủ tiêu: ${origTmpl.name}!")
            s = PowerResolver.onPlayerAllyRevived(s, revivedId, logs)
        }
    }
    return s
}

internal fun removeUnit(
    state: CombatState,
    unitId: String,
    isEnemy: Boolean,
    logs: MutableList<String>,
    rng: Random = Random.Default,
    countsAsSlay: Boolean = true,
    ignoreDeathless: Boolean = false,
    slainByPlayer: Boolean = (isEnemy && countsAsSlay),
    fromDamage: Boolean = false
): CombatState {
    var s = state
    val activeRng = CombatEngine.resolveRng(s, rng)
    val board = if (isEnemy) s.enemyBoard else s.playerBoard
    val idx = board.indexOfFirst { it.instanceId == unitId }
    if (idx < 0) return s
    val target = board[idx]
    if (target.template.type == CardType.LANDMARK) return s

    if (isBaronNashorCardId(target.template.id) && !fromDamage) {
        logs.add("${target.template.name}: Không thể bị tiêu diệt trừ khi bị sát thương!")
        return s
    }

    if (!target.isSilenced && target.attachedItems.any { it.cannotTakeDamageOrDie }) {
        logs.add("Phước Lành Zhonya: ${target.template.name} không thể bị tiêu diệt!")
        return s
    }

    if (!isEnemy &&
        !target.isSilenced &&
        target.template.id == "card_mordekaiser" &&
        countsAsSlay &&
        (target.isLevel3 || (s.mordekaiserLv3Unlocked && s.championId == "champ_mordekaiser" && s.starLevel >= 6))
    ) {
        logs.add("Vương Quốc Linh Hồn (Lv3): ${target.template.name} không thể bị tiêu diệt!")
        return s
    }

    val lastBreathRally = !target.isSilenced && target.attachedItems.any { it.onLastBreathRally }

    // Tryndamere Lv1: Xuống <= 0 HP -> Lập tức lên Lv2 (9|9, Áp Đảo, Kiên Cường, Đáng Sợ) thay vì hy sinh!
    if (!isEnemy && target.template.id == "card_tryndamere" && !target.isLeveledUp && !target.isSilenced) {
        val leveledTrynd = ChampionLevelUpEngine.upgradeChampionUnitToLv2(target)
        s = s.copy(playerBoard = s.playerBoard.map { if (it.instanceId == unitId) leveledTrynd else it })
        s = ChampionLevelUpEngine.registerLeveledUpChampionsAndSyncBoard(s, listOf("card_tryndamere"), isPlayer = true)
        s = ChampionLevelUpEngine.applyPlayerLevelUpRelicsAndPowers(s, listOf("card_tryndamere"), logs)
        logs.add("★ Tryndamere xuống 0 Máu — Lập tức Thăng Cấp (${leveledTrynd.power}|${leveledTrynd.health}: Áp Đảo, Kiên Cường, Đáng Sợ)!")
        s = RoundEngine.syncChampionSpellsInHand(s)
        return cleanCombatUnitReferences(s, unitId)
    }

    // Deathless revival: counts as death & revive (new instanceId, Hallowed/Last Breath/Graveyard triggered, Stunned, 1 HP)
    if (target.hasDeathless && !ignoreDeathless) {
        val withoutOld = board.filterNot { it.instanceId == unitId }
        val hallowedDelta = if (!target.isSilenced && target.keywords.contains(Keyword.HALLOWED)) 1 else 0
        s = if (isEnemy) {
            s.copy(
                enemyBoard = withoutOld,
                enemyGraveyard = s.enemyGraveyard + target.template,
                enemyHallowedDeadCount = s.enemyHallowedDeadCount + hallowedDelta,
                playerSlainCount = s.playerSlainCount + if (countsAsSlay) 1 else 0,
                playerBoard = if (countsAsSlay) {
                    s.playerBoard.map { u ->
                        if (u.template.id == "card_nasus" && !u.isSilenced) {
                            u.copy(power = u.power + 1, health = u.health + 1, maxHealth = u.maxHealth + 1)
                        } else u
                    }
                } else s.playerBoard
            )
        } else {
            s.copy(
                playerBoard = withoutOld,
                playerGraveyard = s.playerGraveyard + target.template,
                playerHallowedDeadCount = s.playerHallowedDeadCount + hallowedDelta
            )
        }
        if (target.equippedGear != null) {
            s = returnEquipmentToHand(
                s,
                target.equippedGear,
                toPlayer = !isEnemy,
                logs = logs,
                forgeBonus = target.equippedGearForgeBonus,
                markUsedThisRound = target.equipmentPlayedThisRound && !target.isAttachBond && target.equippedGear.type == CardType.EQUIPMENT
            )
        }
        if (lastBreathRally) {
            s = if (!isEnemy) RoundEngine.grantPlayerAttackToken(s, logs, "Trăn Trối Tập Hợp") else s.copy(enemyHasAttackToken = true)
            logs.add("Trăn Trối Tập Hợp: Nhận Biểu Tượng Tấn Công!")
        }
        s = releaseCapturedUnits(s, target, logs)

        val (unequippedTarget, _) = detachEquipmentFromUnit(target)
        val hadEphemeral = target.keywords.contains(Keyword.EPHEMERAL) || unequippedTarget.keywords.contains(Keyword.EPHEMERAL)
        val revivedKeywords = (unequippedTarget.keywords - Keyword.DEATHLESS - Keyword.EPHEMERAL) + Keyword.STUN
        val revived = unequippedTarget.copy(
            instanceId = if (isEnemy) "eu_${CombatEngine.generateId()}" else "u_${CombatEngine.generateId()}",
            health = 1,
            hasDeathless = false,
            hasMordekaiserDeathlessBuffApplied = false,
            hasBarrier = revivedKeywords.contains(Keyword.BARRIER),
            hasSpellShield = revivedKeywords.contains(Keyword.SPELLSHIELD),
            isStunned = true,
            isFrostbitten = false,
            frostbiteReduction = null,
            isSilenced = false,
            gloomStacks = 0,
            fatedUsedThisRound = false,
            keywords = revivedKeywords,
            equippedGear = null,
            equippedGearName = null,
            capturedUnits = emptyList()
        )
        val currentBoardAfterRelease = (if (isEnemy) s.enemyBoard else s.playerBoard).toMutableList()
        val insertIdx = minOf(idx, currentBoardAfterRelease.size)
        currentBoardAfterRelease.add(insertIdx, revived)
        s = if (isEnemy) s.copy(enemyBoard = currentBoardAfterRelease) else s.copy(playerBoard = currentBoardAfterRelease)
        logs.add(
            if (hadEphemeral) {
                "${target.template.name} hồi sinh nhờ Bất Tử (1 Máu, Choáng, mất Phù Du)!"
            } else {
                "${target.template.name} hồi sinh nhờ Bất Tử (1 Máu, Choáng)!"
            }
        )
        if (!isEnemy) {
            s = PowerResolver.onPlayerAllyRevived(s, revived.instanceId, logs)
        }
        if (!isEnemy && revived.template.isChampion) {
            s = triggerChampionOnSummonRelics(s, revived.instanceId, logs, activeRng)
        }
        if (!isEnemy && revived.template.id == "card_living_shadow") {
            s = PowerResolver.triggerZedRelicOnLivingShadowSummon(s, revived.instanceId, logs, activeRng)
        }
        s = recordUnitDeathSideEffects(
            state = s,
            deadUnit = target,
            isEnemy = isEnemy,
            logs = logs,
            excludedViegoIds = setOf(target.instanceId, revived.instanceId),
            rng = activeRng
        )
        if (!isEnemy && target.keywords.contains(Keyword.EPHEMERAL)) {
            s = PowerResolver.triggerZedEphemeralAllyDeath(s, target, logs, activeRng)
        }
        if (!isEnemy && target.template.isXersai()) {
            s = PowerResolver.triggerRekSaiXersaiAllyDeath(s, target, logs)
        }
        if (!isEnemy) {
            s = RoundEngine.refreshStarGemBoardAura(s)
        }
        s = applyMordekaiserDeathAndSlayEffects(
            state = s,
            target = target,
            isEnemy = isEnemy,
            countsAsSlay = countsAsSlay,
            slainByPlayer = slainByPlayer,
            logs = logs,
            activeRng = activeRng
        )
        return cleanCombatUnitReferences(s, unitId)
    }

    // Anivia Last Breath: Transform into Eggnivia (0|2), storing diedAtLevel (1 or 2)
    if (!isEnemy && target.template.id == "card_anivia" && !target.isSilenced) {
        if (target.equippedGear != null) {
            s = returnEquipmentToHand(
                s,
                target.equippedGear,
                toPlayer = true,
                logs = logs,
                forgeBonus = target.equippedGearForgeBonus,
                markUsedThisRound = target.equipmentPlayedThisRound && !target.isAttachBond && target.equippedGear.type == CardType.EQUIPMENT
            )
        }
        val eggTmpl = CardCatalog.getCard("card_eggnivia")
        val diedLvl = if (target.isLeveledUp) 2 else 1
        val egg = UnitOnBoard(
            instanceId = target.instanceId,
            template = eggTmpl,
            ownerIsPlayer = true,
            power = eggTmpl.basePower,
            health = eggTmpl.baseHealth,
            maxHealth = eggTmpl.baseHealth,
            keywords = eggTmpl.keywords,
            attachedItems = target.attachedItems,
            equippedGear = null,
            equippedGearName = null,
            diedAtLevel = diedLvl
        )
        logs.add("Trăng Trối Anivia (Lv$diedLvl): Biến đổi thành Trứng Anivia (0|2)!")
        s = s.copy(playerBoard = s.playerBoard.map { if (it.instanceId == unitId) egg else it })
        if (lastBreathRally) {
            s = RoundEngine.grantPlayerAttackToken(s, logs, "Trăn Trối Tập Hợp")
            logs.add("Trăn Trối Tập Hợp: Nhận Biểu Tượng Tấn Công!")
        }
        s = releaseCapturedUnits(s, target, logs)
        s = RoundEngine.syncChampionSpellsInHand(s)
        return cleanCombatUnitReferences(s, unitId)
    }

    val updated = board.filterNot { it.instanceId == unitId }
    val hallowedDelta = if (!target.isSilenced && target.keywords.contains(Keyword.HALLOWED)) 1 else 0
    s = if (isEnemy) {
        s.copy(
            enemyBoard = updated,
            enemyGraveyard = s.enemyGraveyard + target.template,
            enemyHallowedDeadCount = s.enemyHallowedDeadCount + hallowedDelta,
            playerSlainCount = s.playerSlainCount + if (countsAsSlay) 1 else 0,
            playerBoard = if (countsAsSlay) {
                s.playerBoard.map { u ->
                    if (u.template.id == "card_nasus" && !u.isSilenced) {
                        u.copy(power = u.power + 1, health = u.health + 1, maxHealth = u.maxHealth + 1)
                    } else u
                }
            } else s.playerBoard
        )
    } else {
        s.copy(
            playerBoard = updated,
            playerGraveyard = s.playerGraveyard + target.template,
            playerHallowedDeadCount = s.playerHallowedDeadCount + hallowedDelta
        )
    }
    if (target.equippedGear != null) {
        s = returnEquipmentToHand(
            s,
            target.equippedGear,
            toPlayer = !isEnemy,
            logs = logs,
            forgeBonus = target.equippedGearForgeBonus,
            markUsedThisRound = target.equipmentPlayedThisRound && !target.isAttachBond && target.equippedGear.type == CardType.EQUIPMENT
        )
    }
    s = releaseCapturedUnits(s, target, logs)
    logs.add("${target.template.name} đã bị hạ gục.")

    // Thùng Thuốc Độc (Caustic Cask) Last Breath -> gây 1 sát thương lên cả 2 Nhà Chính
    if (!target.isSilenced && target.template.id == "card_caustic_cask") {
        s = dealDamageToEnemyNexus(s, 1, logs)
        s = dealDamageToPlayerNexus(s, 1, logs)
        logs.add("Thùng Thuốc Độc phát nổ gây 1 sát thương lên cả 2 Nhà Chính!")
    }

    // Lợn Rừng Sát Thủ Last Breath -> Nhận 1 ngọc năng lượng rỗng
    if (!target.isSilenced && target.template.id == "card_ruthless_boar" && !isEnemy) {
        s = RoundEngine.gainPlayerManaGem(s, empty = true, logs, "Trăng Trối: ${target.template.name}")
    }

    // Pipeline 4.2: Linh Hồn Lạc Lối Last Breath -> Tạo 1 Song Kiếm Ác Quỷ lên tay
    if (!target.isSilenced && target.template.id == "card_lost_soul") {
        val revenantTmpl = CardCatalog.getCard("card_twinblade_revenant")
        if (!isEnemy && s.playerHand.size < 10) {
            s = s.copy(playerHand = s.playerHand + RoundEngine.createHandInstance(revenantTmpl, isCreated = true))
            logs.add("Trăn Trối Linh Hồn Lạc Lối: Tạo Song Kiếm Ác Quỷ lên tay!")
        } else if (isEnemy) {
            s = RoundEngine.addEnemyCreatedCardToHand(s, revenantTmpl, logs)
        }
    }

    if (!target.isSilenced && target.template.id == "card_mageseeker_conservator" && !isEnemy && s.playerHand.size < 10) {
        val spellPool = CardCatalog.cards.values.filter {
            it.type == CardType.SPELL &&
                it.cost >= 6 &&
                it.region != com.example.model.Region.DEMACIA &&
                it.spellSpeed != com.example.model.SpellSpeed.SKILL &&
                it.isCollectibleReward
        }.ifEmpty {
            CardCatalog.cards.values.filter {
                it.type == CardType.SPELL &&
                    it.cost >= 6 &&
                    it.region != com.example.model.Region.DEMACIA &&
                    it.spellSpeed != com.example.model.SpellSpeed.SKILL
            }
        }
        val randomSpell = spellPool.randomOrNull(activeRng)
        if (randomSpell != null) {
            s = s.copy(playerHand = s.playerHand + RoundEngine.createHandInstance(randomSpell, isCreated = true))
            logs.add("Trăn Trối ${target.template.name}: Tạo trên tay ${randomSpell.name}!")
        }
    }

    if (lastBreathRally) {
        s = if (!isEnemy) RoundEngine.grantPlayerAttackToken(s, logs, "Trăn Trối Tập Hợp") else s.copy(enemyHasAttackToken = true)
        logs.add("Trăn Trối Tập Hợp: Nhận Biểu Tượng Tấn Công!")
    }

    // Ghi nhận đồng minh hy sinh trong vòng (Speaker, Hoàng Đế Thống Trị, Viego)
    s = recordUnitDeathSideEffects(s, target, isEnemy = isEnemy, logs = logs, rng = activeRng)

    // Relic & Epic Power on Ally Death
    if (!isEnemy) {
        s = PowerResolver.onAllyDeath(s, target, logs, activeRng)
        if (s.equippedRelics.any { it.id == "R0166" }) {
            s = dealDamageToEnemyNexus(s, 1, logs)
        }
    }
    // Relic: Mai Giáp Hóa Hư Không (R0049) — Tiến Hóa & khi bài quân bất kỳ hy sinh, ban đặc điểm của bài quân đó cho Anh Hùng
    val voidborneCount = s.equippedRelics.count { it.id == "R0049" }
    if (voidborneCount > 0 && target.template.type != CardType.LANDMARK && !target.isSilenced) {
        val sharable = buildSet {
            target.keywords.filter { it.isSharablePositive }.forEach { add(it) }
            if (target.hasBarrier) add(Keyword.BARRIER)
            if (target.hasSpellShield) add(Keyword.SPELLSHIELD)
            if (target.hasDeathless) add(Keyword.DEATHLESS)
        }
        if (sharable.isNotEmpty() && s.playerBoard.any { it.template.isChampion && !it.isSilenced }) {
            val impactGain = if (Keyword.IMPACT in sharable) maxOf(1, target.impactStacks) * voidborneCount else 0
            val spiritGain = if (Keyword.SPIRIT in sharable) maxOf(1, target.spiritStacks) * voidborneCount else 0
            s = s.copy(playerBoard = s.playerBoard.map { u ->
                if (u.template.isChampion && !u.isSilenced) {
                    u.copy(
                        power = u.power + spiritGain,
                        health = u.health + spiritGain,
                        maxHealth = u.maxHealth + spiritGain,
                        keywords = u.keywords + sharable,
                        impactStacks = u.impactStacks + impactGain,
                        spiritStacks = u.spiritStacks + spiritGain,
                        hasBarrier = u.hasBarrier || Keyword.BARRIER in sharable,
                        hasSpellShield = u.hasSpellShield || Keyword.SPELLSHIELD in sharable,
                        hasDeathless = u.hasDeathless || Keyword.DEATHLESS in sharable
                    )
                } else u
            })
            val kwNames = sharable.joinToString(", ") { it.displayName }
            logs.add("Mai Giáp Hóa Hư Không hấp thụ đặc điểm [$kwNames] từ ${target.template.name}!")
            s = RoundEngine.refreshEvolveAndSeenKeywords(s, logs)
        }
    }

    s = RoundEngine.syncChampionSpellsInHand(s)
    if (!isEnemy) {
        s = RoundEngine.refreshStarGemBoardAura(s)
    }
    s = applyMordekaiserDeathAndSlayEffects(
        state = s,
        target = target,
        isEnemy = isEnemy,
        countsAsSlay = countsAsSlay,
        slainByPlayer = slainByPlayer,
        logs = logs,
        activeRng = activeRng
    )
    if (isEnemy &&
        target.template.id == "card_baron_nashor" &&
        RoundEngine.canonicalEnemyPowerKey(s.encounterNode.enemyPowerTitle) == "BARON_ABYSS"
    ) {
        logs.add("Vực Thẳm: Baron Nashor đã bị tiêu diệt — Ngươi thắng!")
        s = s.copy(phase = CombatPhase.GAME_OVER, playerWon = true)
    }
    return CombatEngine.advanceRngStep(cleanCombatUnitReferences(s, unitId), rng)
}

internal fun recallUnit(
    state: CombatState,
    unitId: String,
    isEnemy: Boolean,
    isSpell: Boolean = true,
    fromAllyEffect: Boolean = false,
    logs: MutableList<String> = mutableListOf(),
    causedByPlayer: Boolean = !isEnemy
): CombatState {
    var s = state
    val board = if (isEnemy) s.enemyBoard else s.playerBoard
    val target = board.find { it.instanceId == unitId } ?: return s
    if (target.template.type == CardType.LANDMARK) return s
    if (isBaronNashorCardId(target.template.id)) {
        logs.add("${target.template.name}: Không thể bị Thu Về!")
        return s
    }

    if (isSpell && !fromAllyEffect && isAttackingXinZhao6StarSpellImmune(s, target)) {
        logs.add("Bán Nguyệt Quét Ngang (Xin Zhao 6★): ${target.template.name} đang tấn công nên miễn nhiễm bài phép!")
        return s
    }

    if (isSpell && !fromAllyEffect && target.hasSpellShield) {
        val updated = board.map {
            if (it.instanceId == unitId) it.copy(hasSpellShield = false, keywords = it.keywords - Keyword.SPELLSHIELD) else it
        }
        logs.add("Khiên Phép của ${target.template.name} đã hóa giải bài phép!")
        return if (isEnemy) s.copy(enemyBoard = updated) else s.copy(playerBoard = updated)
    }

    val origTemplate = target.ambushOriginalTemplate ?: target.template
    val updated = (if (isEnemy) s.enemyBoard else s.playerBoard).filterNot { it.instanceId == unitId }
    s = if (isEnemy) {
        val nextHand = if (s.enemyHand.size < 10) s.enemyHand + origTemplate else s.enemyHand
        s.copy(
            enemyBoard = updated,
            enemyHand = nextHand
        )
    } else {
        val items = target.attachedItems
        val effStats = origTemplate.effectiveStats(items)
        val itemKws = items.flatMap { it.allGrantedKeywords }.toSet()
        val recalledCard = HandCardInstance(
            instanceId = "hc_${CombatEngine.generateId()}",
            template = origTemplate,
            attachedItems = items,
            effectiveCost = effStats.effectiveCost,
            bonusPower = effStats.bonusPower,
            bonusHealth = effStats.bonusHealth,
            extraKeywords = itemKws,
            isFleeting = origTemplate.keywords.contains(Keyword.FLEETING),
            isCreated = false
        )
        val nextHand = if (s.playerHand.size < 10) s.playerHand + recalledCard else s.playerHand
        if (s.playerHand.size >= 10) {
            logs.add("Đầy tay! ${origTemplate.name} bị Hủy Diệt khi Triệu Hồi về tay.")
        }
        s.copy(
            playerBoard = updated,
            playerHand = nextHand
        )
    }
    if (target.equippedGear != null) {
        s = returnEquipmentToHand(
            s,
            target.equippedGear,
            toPlayer = !isEnemy,
            logs = logs,
            forgeBonus = target.equippedGearForgeBonus,
            markUsedThisRound = target.equipmentPlayedThisRound && !target.isAttachBond && target.equippedGear.type == CardType.EQUIPMENT
        )
    }
    s = releaseCapturedUnits(s, target, logs)
    logs.add("${origTemplate.name} bị Triệu Hồi về tay.")
    s = RoundEngine.syncChampionSpellsInHand(s)
    s = cleanCombatUnitReferences(s, unitId)

    // Zed 2★ – Ám Khí Hắc Ám: Khi bạn Thu Về đồng minh, gây 2 sát thương lên kẻ địch yếu nhất
    // và gắn Tử Ấn lên kẻ địch có Sức Mạnh cao nhất (nếu mục tiêu chết trước khi gắn thì chuyển sang mục tiêu khác)
    if (!isEnemy && causedByPlayer && s.championId == "champ_zed" && s.starLevel >= 2) {
        val weakestEnemy = s.enemyBoard
            .filter { it.template.type != CardType.LANDMARK }
            .minWithOrNull(compareBy<UnitOnBoard> { it.effectivePower }.thenBy { it.health })
        if (weakestEnemy != null) {
            s = damageUnit(
                state = s,
                unitId = weakestEnemy.instanceId,
                isEnemy = true,
                damage = 2,
                isSpell = false,
                fromAllyEffect = false,
                logs = logs
            )
            val weakestSurvived = s.enemyBoard.any { it.instanceId == weakestEnemy.instanceId }
            val deathMarkTarget = s.enemyBoard
                .filter { it.template.type != CardType.LANDMARK }
                .maxWithOrNull(
                    compareBy<UnitOnBoard> { it.effectivePower }
                        .thenBy { !it.hasDeathMark }
                        .thenBy { it.health }
                )
            if (deathMarkTarget != null) {
                s = s.copy(
                    enemyBoard = s.enemyBoard.map { u ->
                        if (u.instanceId == deathMarkTarget.instanceId) u.copy(hasDeathMark = true) else u
                    }
                )
                if (deathMarkTarget.instanceId == weakestEnemy.instanceId) {
                    logs.add("Ám Khí Hắc Ám (2★): Gây 2 sát thương lên ${weakestEnemy.template.name} và gắn Tử Ấn lên nó!")
                } else if (weakestSurvived) {
                    logs.add("Ám Khí Hắc Ám (2★): Gây 2 sát thương lên ${weakestEnemy.template.name} và gắn Tử Ấn lên ${deathMarkTarget.template.name}!")
                } else {
                    logs.add("Ám Khí Hắc Ám (2★): Gây 2 sát thương hạ gục ${weakestEnemy.template.name} và gắn Tử Ấn lên ${deathMarkTarget.template.name}!")
                }
            } else {
                logs.add("Ám Khí Hắc Ám (2★): Gây 2 sát thương hạ gục ${weakestEnemy.template.name}!")
            }
        }
    }

    if (!isEnemy) {
        s = RoundEngine.refreshStarGemBoardAura(s)
    }
    return s
}

internal fun obliterateUnit(
    state: CombatState,
    unitId: String,
    isEnemy: Boolean,
    isSpell: Boolean = true,
    fromAllyEffect: Boolean = false,
    logs: MutableList<String> = mutableListOf(),
    allowLandmark: Boolean = false,
    deferCapturedRelease: Boolean = false
): CombatState {
    var s = state
    val board = if (isEnemy) s.enemyBoard else s.playerBoard
    val target = board.find { it.instanceId == unitId } ?: return s
    if (target.template.type == CardType.LANDMARK && !allowLandmark) return s
    if (isBaronNashorCardId(target.template.id)) {
        logs.add("${target.template.name}: Không thể bị Hủy Diệt trừ khi bị sát thương!")
        return s
    }

    if (isSpell && !fromAllyEffect && isAttackingXinZhao6StarSpellImmune(s, target)) {
        logs.add("Bán Nguyệt Quét Ngang (Xin Zhao 6★): ${target.template.name} đang tấn công nên miễn nhiễm bài phép!")
        return s
    }

    if (isSpell && !fromAllyEffect && target.hasSpellShield) {
        val updated = board.map {
            if (it.instanceId == unitId) it.copy(hasSpellShield = false, keywords = it.keywords - Keyword.SPELLSHIELD) else it
        }
        logs.add("Khiên Phép của ${target.template.name} đã hóa giải bài phép!")
        return if (isEnemy) s.copy(enemyBoard = updated) else s.copy(playerBoard = updated)
    }

    val updated = (if (isEnemy) s.enemyBoard else s.playerBoard).filterNot { it.instanceId == unitId }
    s = if (isEnemy) {
        s.copy(enemyBoard = updated)
    } else {
        s.copy(playerBoard = updated)
    }
    if (target.equippedGear != null) {
        s = returnEquipmentToHand(
            s,
            target.equippedGear,
            toPlayer = !isEnemy,
            logs = logs,
            forgeBonus = target.equippedGearForgeBonus,
            markUsedThisRound = target.equipmentPlayedThisRound && !target.isAttachBond && target.equippedGear.type == CardType.EQUIPMENT
        )
    }
    if (!deferCapturedRelease) {
        if (target.template.id == "card_han_bang_mo") {
            if (target.capturedUnits.isNotEmpty()) {
                val lostNames = target.capturedUnits.joinToString(", ") { it.template.name }
                logs.add("Hàn Băng Mộ bị phá hủy — $lostNames bị giam bên trong đã mất vĩnh viễn!")
            }
        } else {
            s = releaseCapturedUnits(s, target, logs)
        }
    }
    logs.add("${target.template.name} bị Hủy Diệt!")
    s = RoundEngine.syncChampionSpellsInHand(s)
    if (!isEnemy) {
        s = RoundEngine.refreshStarGemBoardAura(s)
    }
    return cleanCombatUnitReferences(s, unitId)
}

internal fun captureUnit(
    state: CombatState,
    captorId: String,
    captorIsPlayer: Boolean,
    targetId: String,
    targetIsEnemy: Boolean,
    isSpell: Boolean = true,
    fromAllyEffect: Boolean = false,
    logs: MutableList<String> = mutableListOf()
): CombatState {
    var s = state
    val captorBoard = if (captorIsPlayer) s.playerBoard else s.enemyBoard
    val captor = captorBoard.find { it.instanceId == captorId } ?: return s
    val targetBoard = if (targetIsEnemy) s.enemyBoard else s.playerBoard
    val target = targetBoard.find { it.instanceId == targetId } ?: return s
    if (target.template.type == CardType.LANDMARK) return s
    if (captorId == targetId) return s
    if (isBaronNashorCardId(target.template.id)) {
        logs.add("${target.template.name}: Không thể bị Bắt Giữ trừ khi bị sát thương!")
        return s
    }

    if (isSpell && !fromAllyEffect && isAttackingXinZhao6StarSpellImmune(s, target)) {
        logs.add("Bán Nguyệt Quét Ngang (Xin Zhao 6★): ${target.template.name} đang tấn công nên miễn nhiễm bài phép!")
        return s
    }

    if (isSpell && !fromAllyEffect && target.hasSpellShield) {
        val updated = targetBoard.map {
            if (it.instanceId == targetId) it.copy(hasSpellShield = false, keywords = it.keywords - Keyword.SPELLSHIELD) else it
        }
        logs.add("Khiên Phép của ${target.template.name} đã hóa giải bài phép!")
        return if (targetIsEnemy) s.copy(enemyBoard = updated) else s.copy(playerBoard = updated)
    }

    val (unequippedTarget, gear) = detachEquipmentFromUnit(target)
    val storedCopy = unequippedTarget.copy(
        isStunned = false,
        isFrostbitten = false,
        frostbiteReduction = null,
        hasBarrier = unequippedTarget.keywords.contains(Keyword.BARRIER),
        equippedGear = null,
        equippedGearName = null,
        capturedUnits = emptyList()
    )
    val trigger6StarTahm = captorIsPlayer &&
        s.championId == "champ_tahm_kench" &&
        s.starLevel >= 6 &&
        targetIsEnemy &&
        captor.template.id == "card_tahm_kench" &&
        captor.isLeveledUp &&
        !captor.isSilenced

    val positiveKws = if (trigger6StarTahm) {
        buildSet {
            addAll(storedCopy.keywords.filter { it.isSharablePositive })
            if (storedCopy.hasBarrier) add(Keyword.BARRIER)
            if (storedCopy.hasSpellShield) add(Keyword.SPELLSHIELD)
            if (storedCopy.hasDeathless) add(Keyword.DEATHLESS)
        }
    } else emptySet()
    val tempPow = if (trigger6StarTahm) maxOf(0, storedCopy.effectivePower) else 0
    val tempHp = if (trigger6StarTahm) maxOf(0, storedCopy.health) else 0
    val grantedImpact = if (trigger6StarTahm && positiveKws.contains(Keyword.IMPACT)) {
        maxOf(1, storedCopy.impactStacks)
    } else 0
    val grantedSpirit = if (trigger6StarTahm && positiveKws.contains(Keyword.SPIRIT)) {
        maxOf(1, storedCopy.spiritStacks)
    } else 0

    val updatedCaptorBoard = (if (captorIsPlayer) s.playerBoard else s.enemyBoard).map {
        if (it.instanceId == captorId) {
            it.copy(
                power = it.power + tempPow,
                health = it.health + tempHp,
                maxHealth = it.maxHealth + tempHp,
                keywords = it.keywords + positiveKws,
                impactStacks = it.impactStacks + grantedImpact,
                spiritStacks = it.spiritStacks + grantedSpirit,
                hasBarrier = it.hasBarrier || positiveKws.contains(Keyword.BARRIER),
                hasSpellShield = it.hasSpellShield || positiveKws.contains(Keyword.SPELLSHIELD),
                hasDeathless = it.hasDeathless || positiveKws.contains(Keyword.DEATHLESS),
                levelProgress = it.levelProgress + 1,
                capturedUnits = it.capturedUnits + storedCopy
            )
        } else it
    }
    s = if (captorIsPlayer) {
        s.copy(
            playerBoard = updatedCaptorBoard,
            roundTempPowerBuffs = if (tempPow > 0) {
                s.roundTempPowerBuffs + (captorId to ((s.roundTempPowerBuffs[captorId] ?: 0) + tempPow))
            } else s.roundTempPowerBuffs,
            roundTempHealthBuffs = if (tempHp > 0) {
                s.roundTempHealthBuffs + (captorId to ((s.roundTempHealthBuffs[captorId] ?: 0) + tempHp))
            } else s.roundTempHealthBuffs
        )
    } else {
        s.copy(enemyBoard = updatedCaptorBoard)
    }

    val updatedTargetBoard = (if (targetIsEnemy) s.enemyBoard else s.playerBoard).filterNot { it.instanceId == targetId }
    s = if (targetIsEnemy) s.copy(enemyBoard = updatedTargetBoard) else s.copy(playerBoard = updatedTargetBoard)
    if (gear != null) {
        s = returnEquipmentToHand(
            s,
            gear,
            toPlayer = !targetIsEnemy,
            logs = logs,
            forgeBonus = target.equippedGearForgeBonus,
            markUsedThisRound = target.equipmentPlayedThisRound && !target.isAttachBond && gear.type == CardType.EQUIPMENT
        )
    }
    s = releaseCapturedUnits(s, target, logs)
    logs.add("${captor.template.name} đã Giam Cầm ${target.template.name}!")
    if (trigger6StarTahm) {
        if (positiveKws.isNotEmpty()) {
            s = RoundEngine.refreshEvolveAndSeenKeywords(s, logs)
        }
        val kwText = if (positiveKws.isNotEmpty()) {
            " và nhận vĩnh viễn từ khóa (${positiveKws.joinToString(", ") { it.displayName }})"
        } else ""
        logs.add("Yến Tiệc Vua Sông (6★): ${captor.template.name} nhận +$tempPow|+$tempHp trong vòng này$kwText!")
    }
    if (captorIsPlayer && s.championId == "champ_tahm_kench" && s.starLevel >= 2 && s.playerHand.size < 10) {
        val baseCopy = RoundEngine.createHandInstance(storedCopy.template, isFleeting = false, isCreated = true)
        val nextCost = maxOf(0, baseCopy.effectiveCost - 1)
        val delta = nextCost - baseCopy.effectiveCost
        val discountedCopy = baseCopy.copy(
            effectiveCost = nextCost,
            modifierNotes = if (delta != 0) baseCopy.modifierNotes + com.example.model.CardModifierEntry(
                source = "Pow 2★ Tahm Kench (Giao Kèo Dài Hạn)",
                costDelta = delta
            ) else baseCopy.modifierNotes
        )
        s = s.copy(playerHand = s.playerHand + discountedCopy)
        logs.add("Giao Kèo Dài Hạn (2★): Tạo trên tay 1 bản sao ${storedCopy.template.name} giảm 1 tiêu hao!")
    }
    s = RoundEngine.syncChampionSpellsInHand(s)
    if (!targetIsEnemy) {
        s = RoundEngine.refreshStarGemBoardAura(s)
    }
    return cleanCombatUnitReferences(s, targetId)
}

internal fun silenceUnit(
    state: CombatState,
    unitId: String,
    isEnemy: Boolean,
    isSpell: Boolean = true,
    fromAllyEffect: Boolean = false,
    logs: MutableList<String> = mutableListOf()
): CombatState {
    var s = state
    val board = if (isEnemy) s.enemyBoard else s.playerBoard
    val target = board.find { it.instanceId == unitId } ?: return s
    if (target.template.type == CardType.LANDMARK) return s
    if (isBaronNashorCardId(target.template.id)) {
        logs.add("${target.template.name}: Không thể bị Câm Lặng!")
        return s
    }

    if (isSpell && !fromAllyEffect && isAttackingXinZhao6StarSpellImmune(s, target)) {
        logs.add("Bán Nguyệt Quét Ngang (Xin Zhao 6★): ${target.template.name} đang tấn công nên miễn nhiễm bài phép!")
        return s
    }

    if (isSpell && !fromAllyEffect && target.hasSpellShield) {
        val updated = board.map {
            if (it.instanceId == unitId) it.copy(hasSpellShield = false, keywords = it.keywords - Keyword.SPELLSHIELD) else it
        }
        logs.add("Khiên Phép của ${target.template.name} đã hóa giải Câm Lặng!")
        return if (isEnemy) s.copy(enemyBoard = updated) else s.copy(playerBoard = updated)
    }

    val origTemplate = target.ambushOriginalTemplate ?: target.template
    val basePow = origTemplate.basePower + if (origTemplate.isChampion && target.isLeveledUp) origTemplate.levelUpPowerBonus else 0
    val baseMaxHp = origTemplate.baseHealth + if (origTemplate.isChampion && target.isLeveledUp) origTemplate.levelUpHealthBonus else 0
    val keptHp = maxOf(1, minOf(target.health, baseMaxHp))
    val silenced = target.copy(
        template = origTemplate,
        power = basePow,
        health = keptHp,
        maxHealth = baseMaxHp,
        keywords = setOf(Keyword.SILENCE),
        impactStacks = 0,
        spiritStacks = 0,
        gloomStacks = 0,
        hasBarrier = false,
        hasSpellShield = false,
        isStunned = false,
        isFrostbitten = false,
        frostbiteReduction = null,
        roundPowerDebuff = 0,
        isSilenced = true,
        isShackled = false,
        hasDeathless = false,
        hasEnlightenedBonusApplied = false,
        hasDeepBonusApplied = false,
        hasEvolveBonusApplied = false,
        supportPowerBonus = 0,
        supportHealthBonus = 0,
        supportKeyword = null,
        equippedGear = null,
        equippedGearName = null,
        equippedGearForgeBonus = 0,
        isAttachBond = false,
        isHiddenAmbush = false,
        disguisedAs = null,
        ambushOriginalTemplate = null,
        capturedUnits = emptyList(),
        killCount = 0,
        hasDeathMark = false,
        starGemAuraStacks = 0
    )
    val updatedBoard = board.map { if (it.instanceId == unitId) silenced else it }
    s = if (isEnemy) {
        s.copy(
            enemyBoard = updatedBoard,
            roundDisabledPositiveTraits = s.roundDisabledPositiveTraits - unitId
        )
    } else {
        s.copy(
            playerBoard = updatedBoard,
            roundSupportPowerBuffs = s.roundSupportPowerBuffs - unitId,
            roundSupportHealthBuffs = s.roundSupportHealthBuffs - unitId,
            roundSupportKeywords = s.roundSupportKeywords - unitId,
            roundDisabledPositiveTraits = s.roundDisabledPositiveTraits - unitId,
            roundDamageRedirectToUnitId = s.roundDamageRedirectToUnitId.filter { (k, v) -> k != unitId && v != unitId }
        )
    }
    s = releaseCapturedUnits(s, target, logs)
    if (!isEnemy) {
        s = RoundEngine.refreshStarGemBoardAura(s)
    }
    logs.add("${target.template.name} bị Câm Lặng!")
    return s
}

internal fun applyRoundPowerDebuffAndAgitated(
    state: CombatState,
    unitId: String,
    targetIsEnemy: Boolean,
    powerReduction: Int,
    isSpell: Boolean = true,
    fromAllyEffect: Boolean = false,
    sourceName: String = "Kiệt Sức",
    logs: MutableList<String> = mutableListOf()
): CombatState {
    val board = if (targetIsEnemy) state.enemyBoard else state.playerBoard
    val target = board.find { it.instanceId == unitId } ?: return state
    if (target.template.type == CardType.LANDMARK) return state

    if (isSpell && !fromAllyEffect && isAttackingXinZhao6StarSpellImmune(state, target)) {
        logs.add("Bán Nguyệt Quét Ngang (Xin Zhao 6★): ${target.template.name} đang tấn công nên miễn nhiễm $sourceName!")
        return state
    }

    if (isSpell && !fromAllyEffect && target.hasSpellShield) {
        val nextTempKws = state.roundTempKeywords.toMutableMap()
        val existingTemp = nextTempKws[unitId]
        if (existingTemp != null && existingTemp.contains(Keyword.SPELLSHIELD)) {
            val remaining = existingTemp - Keyword.SPELLSHIELD
            if (remaining.isEmpty()) nextTempKws.remove(unitId) else nextTempKws[unitId] = remaining
        }
        val updated = board.map {
            if (it.instanceId == unitId) it.copy(hasSpellShield = false, keywords = it.keywords - Keyword.SPELLSHIELD) else it
        }
        logs.add("Khiên Phép của ${target.template.name} đã hóa giải $sourceName!")
        return if (targetIsEnemy) {
            state.copy(enemyBoard = updated, roundTempKeywords = nextTempKws)
        } else {
            state.copy(playerBoard = updated, roundTempKeywords = nextTempKws)
        }
    }

    val drop = maxOf(0, powerReduction)
    val existingTemp = state.roundTempKeywords[unitId] ?: emptySet()
    val addedAgitated = if (target.keywords.contains(Keyword.AGITATED)) emptySet() else setOf(Keyword.AGITATED)
    val nextTempKws = if (addedAgitated.isEmpty()) {
        state.roundTempKeywords
    } else {
        state.roundTempKeywords + (unitId to (existingTemp + addedAgitated))
    }
    val updated = board.map { u ->
        if (u.instanceId == unitId) {
            u.copy(
                roundPowerDebuff = u.roundPowerDebuff + drop,
                keywords = u.keywords + Keyword.AGITATED
            )
        } else u
    }
    logs.add("$sourceName: Trao -$drop|-0 và Kích Động cho ${target.template.name} trong vòng này!")
    return if (targetIsEnemy) {
        state.copy(enemyBoard = updated, roundTempKeywords = nextTempKws)
    } else {
        state.copy(playerBoard = updated, roundTempKeywords = nextTempKws)
    }
}

internal fun applyRoundPowerDebuffAndDisablePositiveTraits(
    state: CombatState,
    unitId: String,
    targetIsEnemy: Boolean,
    powerReduction: Int,
    isSpell: Boolean,
    fromAllyEffect: Boolean = false,
    sourceName: String,
    logs: MutableList<String> = mutableListOf()
): CombatState {
    val board = if (targetIsEnemy) state.enemyBoard else state.playerBoard
    val target = board.find { it.instanceId == unitId } ?: return state
    if (target.template.type == CardType.LANDMARK) return state

    if (isSpell && !fromAllyEffect && isAttackingXinZhao6StarSpellImmune(state, target)) {
        logs.add("Bán Nguyệt Quét Ngang (Xin Zhao 6★): ${target.template.name} đang tấn công nên miễn nhiễm $sourceName!")
        return state
    }

    if (isSpell && !fromAllyEffect && target.hasSpellShield) {
        val nextTempKws = state.roundTempKeywords.toMutableMap()
        val existingTemp = nextTempKws[unitId]
        if (existingTemp != null && existingTemp.contains(Keyword.SPELLSHIELD)) {
            val remaining = existingTemp - Keyword.SPELLSHIELD
            if (remaining.isEmpty()) nextTempKws.remove(unitId) else nextTempKws[unitId] = remaining
        }
        val updated = board.map {
            if (it.instanceId == unitId) it.copy(hasSpellShield = false, keywords = it.keywords - Keyword.SPELLSHIELD) else it
        }
        logs.add("Khiên Phép của ${target.template.name} đã hóa giải $sourceName!")
        return if (targetIsEnemy) {
            state.copy(enemyBoard = updated, roundTempKeywords = nextTempKws)
        } else {
            state.copy(playerBoard = updated, roundTempKeywords = nextTempKws)
        }
    }

    val removedPositive = target.keywords.filter { it.category == KeywordCategory.COMBAT_POSITIVE }.toMutableSet()
    if (target.hasBarrier) removedPositive.add(Keyword.BARRIER)
    if (target.hasSpellShield) removedPositive.add(Keyword.SPELLSHIELD)
    if (target.hasDeathless) removedPositive.add(Keyword.DEATHLESS)
    if (target.impactStacks > 0) removedPositive.add(Keyword.IMPACT)

    val prevSnap = state.roundDisabledPositiveTraits[unitId]
    val mergedSnap = DisabledPositiveTraitsSnapshot(
        keywords = (prevSnap?.keywords ?: emptySet()) + removedPositive,
        impactStacks = (prevSnap?.impactStacks ?: 0) + target.impactStacks,
        hasDeathless = (prevSnap?.hasDeathless ?: false) || target.hasDeathless
    )
    val nextDisabledMap = if (mergedSnap.keywords.isEmpty() && mergedSnap.impactStacks == 0 && !mergedSnap.hasDeathless) {
        state.roundDisabledPositiveTraits
    } else {
        state.roundDisabledPositiveTraits + (unitId to mergedSnap)
    }

    val drop = maxOf(0, powerReduction)
    val updated = board.map { u ->
        if (u.instanceId == unitId) {
            u.copy(
                roundPowerDebuff = u.roundPowerDebuff + drop,
                keywords = u.keywords.filterNotTo(mutableSetOf()) { it.category == KeywordCategory.COMBAT_POSITIVE },
                impactStacks = 0,
                hasBarrier = false,
                hasSpellShield = false,
                hasDeathless = false
            )
        } else u
    }
    var nextState = if (targetIsEnemy) {
        state.copy(enemyBoard = updated, roundDisabledPositiveTraits = nextDisabledMap)
    } else {
        state.copy(playerBoard = updated, roundDisabledPositiveTraits = nextDisabledMap)
    }
    if (!targetIsEnemy) {
        nextState = RoundEngine.refreshEvolveAndSeenKeywords(nextState, logs)
    }
    logs.add("$sourceName: Trao -$drop|-0 và vô hiệu hóa các đặc điểm có lợi của ${target.template.name} trong vòng này!")
    return nextState
}

internal fun applySpirit(
    state: CombatState,
    unitId: String,
    isEnemy: Boolean,
    stacks: Int = 1,
    logs: MutableList<String> = mutableListOf()
): CombatState {
    if (stacks <= 0) return state
    val board = if (isEnemy) state.enemyBoard else state.playerBoard
    val target = board.find { it.instanceId == unitId } ?: return state
    if (target.template.type == CardType.LANDMARK) return state
    val updated = board.map { u ->
        if (u.instanceId == unitId) {
            u.copy(
                power = u.power + stacks,
                health = u.health + stacks,
                maxHealth = u.maxHealth + stacks,
                spiritStacks = u.spiritStacks + stacks,
                keywords = u.keywords + Keyword.SPIRIT
            )
        } else u
    }
    logs.add("${target.template.name} nhận Tinh Linh +$stacks|+$stacks.")
    val updatedState = if (isEnemy) state.copy(enemyBoard = updated) else state.copy(playerBoard = updated)
    return RoundEngine.refreshEvolveAndSeenKeywords(updatedState, logs)
}

internal fun applyGloom(
    state: CombatState,
    unitId: String,
    isEnemy: Boolean,
    stacks: Int = 1,
    isSpell: Boolean = false,
    fromAllyEffect: Boolean = false,
    logs: MutableList<String> = mutableListOf()
): CombatState {
    if (stacks <= 0) return state
    val board = if (isEnemy) state.enemyBoard else state.playerBoard
    val target = board.find { it.instanceId == unitId } ?: return state
    if (target.template.type == CardType.LANDMARK) return state

    if (isSpell && !fromAllyEffect && isAttackingXinZhao6StarSpellImmune(state, target)) {
        logs.add("Bán Nguyệt Quét Ngang (Xin Zhao 6★): ${target.template.name} đang tấn công nên miễn nhiễm bài phép!")
        return state
    }

    if (isSpell && !fromAllyEffect && target.hasSpellShield) {
        val updated = board.map {
            if (it.instanceId == unitId) it.copy(hasSpellShield = false, keywords = it.keywords - Keyword.SPELLSHIELD) else it
        }
        logs.add("Khiên Phép của ${target.template.name} đã hóa giải U Ám!")
        return if (isEnemy) state.copy(enemyBoard = updated) else state.copy(playerBoard = updated)
    }

    val rawNewHp = target.health - stacks
    val rawNewMaxHp = maxOf(0, target.maxHealth - stacks)
    val isBaron = isBaronNashorCardId(target.template.id)
    val newHp = if (isBaron) maxOf(1, rawNewHp) else rawNewHp
    val newMaxHp = if (isBaron) maxOf(1, rawNewMaxHp) else rawNewMaxHp
    val updated = board.map { u ->
        if (u.instanceId == unitId) {
            u.copy(
                health = newHp,
                maxHealth = newMaxHp,
                gloomStacks = u.gloomStacks + stacks,
                keywords = u.keywords + Keyword.GLOOM
            )
        } else u
    }
    var s = if (isEnemy) state.copy(enemyBoard = updated) else state.copy(playerBoard = updated)
    logs.add("${target.template.name} chịu U Ám -$stacks|-$stacks.")
    if (newHp <= 0) {
        s = removeUnit(s, unitId, isEnemy = isEnemy, logs = logs, fromDamage = false)
    }
    return s
}

internal fun frostbiteUnit(
    state: CombatState,
    unitId: String,
    isEnemy: Boolean,
    isSpell: Boolean = true,
    fromAllyEffect: Boolean = false,
    logs: MutableList<String> = mutableListOf()
): CombatState {
    val board = if (isEnemy) state.enemyBoard else state.playerBoard
    val target = board.find { it.instanceId == unitId } ?: return state
    if (target.template.type == CardType.LANDMARK) return state

    if (isSpell && !fromAllyEffect && isAttackingXinZhao6StarSpellImmune(state, target)) {
        logs.add("Bán Nguyệt Quét Ngang (Xin Zhao 6★): ${target.template.name} đang tấn công nên miễn nhiễm bài phép!")
        return state
    }

    if (isSpell && !fromAllyEffect && target.hasSpellShield) {
        val updated = board.map {
            if (it.instanceId == unitId) it.copy(hasSpellShield = false, keywords = it.keywords - Keyword.SPELLSHIELD) else it
        }
        logs.add("Khiên Phép của ${target.template.name} đã hóa giải Đóng Băng!")
        return if (isEnemy) state.copy(enemyBoard = updated) else state.copy(playerBoard = updated)
    }

    val wasFrostbitten = target.isFrostbitten
    val dropAmount = target.effectivePower
    val nextReduction = (target.frostbiteReduction ?: 0) + dropAmount
    val updated = board.map {
        if (it.instanceId == unitId) {
            it.copy(isFrostbitten = true, frostbiteReduction = nextReduction)
        } else it
    }
    logs.add("Đã Đóng Băng ${target.template.name}.")
    return if (isEnemy) {
        var nextState = state.copy(
            enemyBoard = updated,
            enemiesFrostbittenCount = state.enemiesFrostbittenCount + (if (!wasFrostbitten) 1 else 0)
        )
        if (nextState.championId == "champ_lissandra" && nextState.starLevel >= 3) {
            nextState = triggerLissandra3StarAdvanceAndDiscount(
                state = nextState,
                logs = logs,
                triggerLabel = "Đóng Băng ${target.template.name}"
            )
        }
        nextState
    } else {
        state.copy(playerBoard = updated)
    }
}

internal fun stunUnit(
    state: CombatState,
    unitId: String,
    isEnemy: Boolean,
    isSpell: Boolean = false,
    fromAllyEffect: Boolean = false,
    logs: MutableList<String> = mutableListOf()
): CombatState {
    var s = state
    val board = if (isEnemy) s.enemyBoard else s.playerBoard
    val target = board.find { it.instanceId == unitId } ?: return s
    if (target.template.type == CardType.LANDMARK) return s

    if (isSpell && !fromAllyEffect && isAttackingXinZhao6StarSpellImmune(s, target)) {
        logs.add("Bán Nguyệt Quét Ngang (Xin Zhao 6★): ${target.template.name} đang tấn công nên miễn nhiễm bài phép!")
        return s
    }

    if (isSpell && !fromAllyEffect && target.hasSpellShield) {
        val updated = board.map {
            if (it.instanceId == unitId) it.copy(hasSpellShield = false, keywords = it.keywords - Keyword.SPELLSHIELD) else it
        }
        logs.add("Khiên Phép của ${target.template.name} đã hóa giải bài phép!")
        return if (isEnemy) s.copy(enemyBoard = updated) else s.copy(playerBoard = updated)
    }

    val updatedBoard = board.map {
        if (it.instanceId == unitId) it.copy(isStunned = true, keywords = it.keywords + Keyword.STUN) else it
    }
    s = if (isEnemy) {
        s.copy(
            enemyBoard = updatedBoard,
            enemiesStunnedCount = s.enemiesStunnedCount + 1
        )
    } else {
        s.copy(playerBoard = updatedBoard)
    }
    s = cleanCombatUnitReferences(s, unitId)
    logs.add("Đã làm Choáng ${target.template.name}.")

    if (isEnemy) {
        val yasuos = s.playerBoard.filter { it.template.id == "card_yasuo" && !it.isSilenced }
        yasuos.forEach { yasuo ->
            val baseDmg = if (yasuo.isLeveledUp) yasuo.effectivePower else 2
            val dmg = calculateFinalDamage(baseDmg, yasuo.template, s, sourceIsPlayer = true)
            s = damageUnit(s, unitId, isEnemy = true, damage = dmg, logs = logs)
            logs.add("Yasuo chém ${target.template.name} đang Choáng gây $dmg sát thương!")
        }
        if (s.championId == "champ_yasuo" && s.starLevel >= 6) {
            val star6Dmg = calculateFinalDamage(5, null, s, sourceIsPlayer = true)
            s = damageUnit(s, unitId, isEnemy = true, damage = star6Dmg, logs = logs)
        }
        s = s.copy(playerBoard = s.playerBoard.map {
            if (it.template.id == "card_fae_blader" && !it.isSilenced) it.copy(power = it.power + 2) else it
        })
    }
    return s
}

internal fun stunEnemyUnit(state: CombatState, unitId: String, logs: MutableList<String>): CombatState =
    stunUnit(state, unitId, isEnemy = true, isSpell = false, fromAllyEffect = false, logs = logs)

internal fun recordUnitDeathSideEffects(
    state: CombatState,
    deadUnit: UnitOnBoard,
    isEnemy: Boolean,
    logs: MutableList<String>,
    excludedViegoIds: Set<String> = emptySet(),
    rng: Random = Random.Default
): CombatState {
    var s = state
    val activeRng = CombatEngine.resolveRng(s, rng)
    s = if (isEnemy) {
        val nextEnemyUnitDeaths = if (deadUnit.template.type != CardType.LANDMARK) {
            s.enemyUnitDeathsThisRound + deadUnit
        } else {
            s.enemyUnitDeathsThisRound
        }
        val nextEnemyAlliesDied = if (deadUnit.template.type != CardType.LANDMARK) {
            s.enemyAlliesDiedThisRound + deadUnit
        } else {
            s.enemyAlliesDiedThisRound
        }
        s.copy(
            enemyAllyDiedThisRound = true,
            enemyUnitsDiedThisRound = s.enemyUnitsDiedThisRound + deadUnit.template,
            enemyUnitDeathsThisRound = nextEnemyUnitDeaths,
            enemyAlliesDiedThisRound = nextEnemyAlliesDied,
            tempPossessedReturns = s.tempPossessedReturns - deadUnit.instanceId
        )
    } else {
        val followers = if (!deadUnit.template.isChampion && deadUnit.template.type != CardType.LANDMARK) {
            s.playerFollowersDiedThisRound + deadUnit
        } else {
            s.playerFollowersDiedThisRound
        }
        val nextPlayerAlliesDied = if (deadUnit.template.type != CardType.LANDMARK) {
            s.playerAlliesDiedThisRound + deadUnit
        } else {
            s.playerAlliesDiedThisRound
        }
        val allyDiedDelta = if (deadUnit.template.type != CardType.LANDMARK) 1 else 0
        s.copy(
            playerAllyDiedThisRound = true,
            playerAlliesDiedCountThisRound = s.playerAlliesDiedCountThisRound + allyDiedDelta,
            playerFollowersDiedThisRound = followers,
            playerAlliesDiedThisRound = nextPlayerAlliesDied,
            tempPossessedReturns = s.tempPossessedReturns - deadUnit.instanceId
        )
    }

    if (deadUnit.template.type != CardType.LANDMARK) {
        s = PowerResolver.onMordekaiserSoulDeath(s, deadUnit, logs)
    }

    if (!deadUnit.isSilenced) {
        when (deadUnit.template.id) {
            // Quý Tộc (Last Breath): Triệu hồi 1 Nhện (1/1)
            "card_hapless_aristocrat" -> {
                val spiderTmpl = CardCatalog.getCard("card_spiderling")
                if (isEnemy && s.enemyBoard.size < 6) {
                    s = summonEnemyUnitFromPool(s, spiderTmpl, spendMana = 0, logs = logs, rng = activeRng)
                } else if (!isEnemy && s.playerBoard.size < 6) {
                    s = summonPlayerUnit(s, RoundEngine.createHandInstance(spiderTmpl), logs, rng = activeRng).first
                }
            }
            // Lão Ngư Vô Lo -> triệu hồi 1 Hiểm Họa Biển Sâu (4|4) Cảm Tử
            "card_old_timer" -> {
                val horror = CardCatalog.getCard("card_abyssal_horror")
                if (isEnemy && s.enemyBoard.size < 6) {
                    s = summonEnemyUnitFromPool(s, horror, spendMana = 0, logs = logs, rng = activeRng)
                } else if (!isEnemy && s.playerBoard.size < 6) {
                    s = summonPlayerUnit(s, RoundEngine.createHandInstance(horror), logs, rng = activeRng).first
                }
            }
            // Cá Mập Chiến Xa -> tăng bộ đếm hồi sinh khi đồng minh Cảm Tử tấn công
            "card_shark_chariot" -> {
                s = if (isEnemy) {
                    s.copy(enemyDeadSharkChariots = s.enemyDeadSharkChariots + 1)
                } else {
                    s.copy(playerDeadSharkChariots = s.playerDeadSharkChariots + 1)
                }
            }
            // Ma Phiền Toái -> tráo 2 bản sao vào bộ bài đối thủ
            "card_pesky_specter" -> {
                val pesky = CardCatalog.getCard("card_pesky_specter")
                if (isEnemy) {
                    val nextPile = (s.playerDrawPile + List(2) { RoundEngine.createHandInstance(pesky, isCreated = true) }).shuffled(activeRng)
                    s = s.copy(playerDrawPile = nextPile)
                    logs.add("Ma Phiền Toái tráo 2 bản sao vào bộ bài của bạn!")
                } else {
                    val nextEnemyPile = (s.enemyDrawPile + List(2) { pesky }).shuffled(activeRng)
                    s = s.copy(enemyDrawPile = nextEnemyPile)
                    logs.add("Ma Phiền Toái tráo 2 bản sao vào bộ bài địch!")
                }
            }
            // Quân Đoàn Bộc Phá -> Trăng Trối: Gây 1 sát thương lên Nhà Chính đối thủ
            "card_quan_doan_boc_pha" -> {
                if (!isEnemy) {
                    s = dealDamageToEnemyNexus(s, 1, logs)
                    logs.add("Trăng Trối Quân Đoàn Bộc Phá: Gây 1 sát thương lên Nhà Chính địch!")
                } else {
                    s = dealDamageToPlayerNexus(s, 1, logs, fromPlayerSource = false)
                    logs.add("Trăng Trối Quân Đoàn Bộc Phá: Gây 1 sát thương lên Nhà Chính của bạn!")
                }
            }
            // Ác Linh Xiềng Xích -> Trăng Trối: Lần tới hồi sinh 1 đồng minh, tạo 1 bản sao trên tay
            "card_ac_linh_xieng_xich" -> {
                if (!isEnemy) {
                    s = s.copy(pendingPlayerShackledGeistReviveCopies = s.pendingPlayerShackledGeistReviveCopies + 1)
                    logs.add("Trăng Trối Ác Linh Xiềng Xích: Lần tới hồi sinh đồng minh sẽ tạo 1 bản sao trên tay!")
                }
            }
            // Lính Xu -> Trăng Trối: Tạo trên tay 1 bản sao của ta khi Bắt Đầu Vòng Đấu tiếp theo
            "card_linh_xu" -> {
                if (isEnemy) {
                    s = s.copy(pendingEnemyMinionsNextRound = s.pendingEnemyMinionsNextRound + 1)
                    logs.add("Trăng Trối Lính Xu của địch: Sẽ tạo 1 bản sao trên tay địch ở đầu vòng sau!")
                } else {
                    s = s.copy(pendingPlayerMinionsNextRound = s.pendingPlayerMinionsNextRound + 1)
                    logs.add("Trăng Trối Lính Xu: Sẽ tạo 1 bản sao trên tay ở đầu vòng sau!")
                }
            }
        }
    }

    val powerKey = RoundEngine.canonicalEnemyPowerKey(s.encounterNode.enemyPowerTitle)
    if (isEnemy && powerKey == "CREEPING_WEB" && deadUnit.template.id in spiderCardIds) {
        s = dealDamageToPlayerNexus(s, 1, logs)
        logs.add("Lưới Nhện Rình Rập gây 1 sát thương lên Nhà Chính của bạn!")
    }
    if (powerKey == "CURSE_OF_TORMENT") {
        s = if (isEnemy) {
            s.copy(enemyBoard = s.enemyBoard.map {
                if (it.template.type != CardType.LANDMARK) {
                    it.copy(power = it.power + 1, health = it.health + 1, maxHealth = it.maxHealth + 1)
                } else it
            })
        } else {
            s.copy(playerBoard = s.playerBoard.map {
                if (it.template.type != CardType.LANDMARK) {
                    it.copy(power = it.power + 1, health = it.health + 1, maxHealth = it.maxHealth + 1)
                } else it
            })
        }
        logs.add("Lời Nguyền Thống Khổ ban +1|+1 cho các đơn vị còn lại!")
    }

    // Viego theo dõi đồng minh hy sinh (20+ Sức Mạnh -> Thăng Cấp Lv2; lần đầu mỗi vòng triệu hồi Màn Sương Xâm Chiếm)
    val deadPower = maxOf(0, deadUnit.effectivePower)
    if (isEnemy) {
        val hasActiveViego = s.enemyBoard.any {
            it.template.id == "card_viego" &&
                !it.isSilenced &&
                it.instanceId != deadUnit.instanceId &&
                it.instanceId !in excludedViegoIds
        }
        if (hasActiveViego) {
            val shouldSummonMist = !s.enemyOtherAllyDiedForViegoThisRound && s.enemyBoard.size < 6
            var enemyViegoJustLeveled = false
            val updatedEnemy = s.enemyBoard.map { u ->
                if (u.template.id == "card_viego" && !u.isSilenced && u.instanceId !in excludedViegoIds) {
                    val nextProg = u.levelProgress + deadPower
                    if (!u.isLeveledUp && nextProg >= 20) {
                        enemyViegoJustLeveled = true
                        logs.add("★ Viego ĐÃ THĂNG CẤP Lv2! (+${u.template.levelUpPowerBonus}|+${u.template.levelUpHealthBonus})")
                        ChampionLevelUpEngine.upgradeChampionUnitToLv2(u).copy(levelProgress = nextProg)
                    } else {
                        u.copy(levelProgress = nextProg)
                    }
                } else u
            }
            s = s.copy(
                enemyBoard = updatedEnemy,
                enemyOtherAllyDiedForViegoThisRound = s.enemyOtherAllyDiedForViegoThisRound || shouldSummonMist
            )
            if (enemyViegoJustLeveled) {
                s = ChampionLevelUpEngine.registerLeveledUpChampionsAndSyncBoard(s, listOf("card_viego"), isPlayer = false)
            }
            if (shouldSummonMist) {
                s = summonEnemyUnitFromPool(s, CardCatalog.getCard("card_encroaching_mist"), spendMana = 0, logs = logs, rng = activeRng)
            }
        }
    } else {
        val hasActiveViego = s.playerBoard.any {
            it.template.id == "card_viego" &&
                !it.isSilenced &&
                it.instanceId != deadUnit.instanceId &&
                it.instanceId !in excludedViegoIds
        }
        if (hasActiveViego) {
            val shouldSummonMist = !s.playerOtherAllyDiedForViegoThisRound && s.playerBoard.size < 6
            var playerViegoJustLeveled = false
            val updatedPlayer = s.playerBoard.map { u ->
                if (u.template.id == "card_viego" && !u.isSilenced && u.instanceId !in excludedViegoIds) {
                    val nextProg = u.levelProgress + deadPower
                    if (!u.isLeveledUp && nextProg >= 20) {
                        playerViegoJustLeveled = true
                        logs.add("★ Viego của bạn ĐÃ THĂNG CẤP Lv2! (+${u.template.levelUpPowerBonus}|+${u.template.levelUpHealthBonus})")
                        ChampionLevelUpEngine.upgradeChampionUnitToLv2(u).copy(levelProgress = nextProg)
                    } else {
                        u.copy(levelProgress = nextProg)
                    }
                } else u
            }
            s = s.copy(
                playerBoard = updatedPlayer,
                playerOtherAllyDiedForViegoThisRound = s.playerOtherAllyDiedForViegoThisRound || shouldSummonMist
            )
            if (playerViegoJustLeveled) {
                s = ChampionLevelUpEngine.registerLeveledUpChampionsAndSyncBoard(s, listOf("card_viego"), isPlayer = true)
                s = ChampionLevelUpEngine.applyPlayerLevelUpRelicsAndPowers(s, listOf("card_viego"), logs)
            }
            if (shouldSummonMist) {
                s = summonPlayerUnit(s, RoundEngine.createHandInstance(CardCatalog.getCard("card_encroaching_mist")), logs, rng = activeRng).first
            }
        }
    }
    return CombatEngine.advanceRngStep(s, rng)
}

internal fun healAllyUnit(
    state: CombatState,
    unitId: String,
    amount: Int,
    logs: MutableList<String>
): CombatState {
    if (amount <= 0) return state
    val target = state.playerBoard.find { it.instanceId == unitId && it.template.type != CardType.LANDMARK }
        ?: return state
    val newHp = minOf(target.maxHealth, target.health + amount)
    val healed = maxOf(0, newHp - target.health)
    if (healed <= 0) return state

    val s = state.copy(
        playerBoard = state.playerBoard.map { u ->
            if (u.instanceId == unitId) u.copy(health = newHp) else u
        }
    )
    logs.add("Hồi $healed Máu cho ${target.template.name}.")
    return s
}

internal fun resolveTahmKenchObliterateAndRelease(
    state: CombatState,
    unitId: String,
    releaseAllies: Boolean,
    logs: MutableList<String>,
    isLevelUp: Boolean = false
): CombatState {
    val tahm = state.playerBoard.find { it.instanceId == unitId } ?: return state
    if (tahm.capturedUnits.isEmpty()) return state
    val (allies, enemies) = tahm.capturedUnits.partition { it.ownerIsPlayer }
    if (enemies.isEmpty() && (!releaseAllies || allies.isEmpty())) return state

    var s = state
    val remaining = if (releaseAllies) emptyList() else allies
    s = s.copy(playerBoard = s.playerBoard.map { u ->
        if (u.instanceId == unitId) u.copy(capturedUnits = remaining) else u
    })
    if (enemies.isNotEmpty()) {
        logs.add("Tahm Kench Hủy Diệt ${enemies.size} kẻ địch đang bị Bắt Giữ!")
    }
    val releasedAlliesList = mutableListOf<UnitOnBoard>()
    if (releaseAllies && allies.isNotEmpty()) {
        for (cap in allies) {
            val (nextState, restored) = restoreCapturedUnit(s, cap, logs)
            s = nextState
            if (restored != null) {
                releasedAlliesList.add(restored)
            }
        }
    }
    s = s.copy(
        lastTahmFeastEvent = TahmFeastEventRecord(
            eventId = "feast_${CombatEngine.generateId()}",
            tahmInstanceId = unitId,
            isLevelUp = isLevelUp,
            obliteratedEnemies = enemies,
            releasedAllies = releasedAlliesList
        )
    )
    return s
}
