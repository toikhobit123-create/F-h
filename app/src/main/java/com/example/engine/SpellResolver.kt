package com.example.engine

import com.example.model.CardCatalog
import com.example.model.CardEffectType
import com.example.model.CardTemplate
import com.example.model.CardType
import com.example.model.HandCardInstance
import com.example.model.ItemTemplate
import com.example.model.Keyword
import com.example.model.SpellSpeed
import com.example.model.UnitOnBoard
import com.example.model.effectiveStats
import com.example.model.isBaronNashorCardId
import kotlin.random.Random

internal object SpellResolver {

    fun canPlayCard(state: CombatState, card: HandCardInstance): Boolean =
        com.example.engine.canPlayCard(state, card)

    fun canPlayCard(
        state: CombatState,
        card: CardTemplate,
        isPlayer: Boolean,
        effectiveCost: Int = card.cost
    ): Boolean = com.example.engine.canPlayCard(state, card, isPlayer, effectiveCost)

    fun isBurstDirectNexusDamageSpell(card: CardTemplate): Boolean =
        com.example.engine.isBurstDirectNexusDamageSpell(card)

    fun requiresPlayerTarget(card: CardTemplate): Boolean =
        com.example.engine.requiresPlayerTarget(card)

    fun requiredPlayerTargetCount(card: CardTemplate): Int =
        com.example.engine.requiredPlayerTargetCount(card)

    fun getValidSpellTargetIds(state: CombatState, card: HandCardInstance): Pair<Set<String>, Set<String>> =
        com.example.engine.getValidSpellTargetIds(state, card)

    fun getValidSpellTargetIds(state: CombatState, card: CardTemplate): Pair<Set<String>, Set<String>> =
        com.example.engine.getValidSpellTargetIds(state, card)

    fun isAllyOnlySpell(state: CombatState, card: CardTemplate): Boolean =
        com.example.engine.isAllyOnlySpell(state, card)

    fun calculateFinalDamage(
        baseDamage: Int,
        card: CardTemplate? = null,
        state: CombatState,
        sourceIsPlayer: Boolean = true,
        extraBonus: Int = 0
    ): Int = com.example.engine.calculateFinalDamage(baseDamage, card, state, sourceIsPlayer, extraBonus)

    fun playCardFromHand(
        state: CombatState,
        handCardId: String,
        targetUnitId: String? = null,
        rng: Random = Random.Default,
        replaceUnitId: String? = null
    ): CombatState {
        val card = state.playerHand.find { it.instanceId == handCardId } ?: return state
        if (!state.canPlayCard(card)) return state
        val replacedTarget = if (state.requiresBoardReplacement(card)) {
            replaceUnitId?.let { id -> state.playerBoard.find { it.instanceId == id } } ?: return state
        } else {
            null
        }
        val activeRng = CombatEngine.resolveRng(state, rng)

        val cost = maxOf(0, state.effectivePlayCost(card))
        val isSpellLike = card.template.type == CardType.SPELL || card.template.type == CardType.CURSE
        val wasNightfall = state.playerCardsPlayedThisRound > 0
        val payWithHealth = PowerResolver.shouldPayFirstCardWithHealth(state)

        val maxRegularMana = maxOf(state.playerMaxMana, state.playerMana).coerceIn(1, 10)
        var newMana = state.playerMana.coerceIn(0, maxRegularMana)
        var newSpellMana = state.playerSpellMana.coerceIn(0, 3)
        var nextPlayerNexusHp = state.playerNexusHp

        if (payWithHealth) {
            nextPlayerNexusHp = maxOf(0, nextPlayerNexusHp - cost)
        } else if (isSpellLike) {
            val spellUsed = minOf(newSpellMana, cost)
            newSpellMana = (newSpellMana - spellUsed).coerceIn(0, 3)
            newMana = (newMana - (cost - spellUsed)).coerceIn(0, maxRegularMana)
        } else {
            newMana = (newMana - cost).coerceIn(0, maxRegularMana)
        }

        val logs = state.combatLog.toMutableList()
        if (payWithHealth && cost > 0) {
            logs.add("Lời Nguyền Toàn Tri: Trả $cost Máu Nhà Chính thay Năng Lượng và sao chép ${card.template.name}!")
        }
        val itemManaRefill = card.attachedItems.sumOf { it.refillManaOnPlay }
        if (itemManaRefill > 0) {
            val refillCap = state.playerMaxMana.coerceIn(1, 10)
            newMana = minOf(refillCap, newMana + itemManaRefill).coerceIn(0, refillCap)
            logs.add("${card.template.name} hồi +$itemManaRefill Năng Lượng.")
        }

        val resolvedSpeed = state.effectiveSpellSpeed(card.template)
        val isInCombat = state.phase == CombatPhase.COMBAT_DECLARE_ATTACK_PHASE ||
            state.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE
        val usedFastInCombat = isSpellLike &&
            resolvedSpeed == SpellSpeed.FAST &&
            isInCombat

        var s = state.copy(
            playerNexusHp = nextPlayerNexusHp,
            playerMana = newMana,
            playerSpellMana = newSpellMana,
            playerHand = state.playerHand.filterNot { it.instanceId == handCardId },
            playerCardsPlayedThisRound = state.playerCardsPlayedThisRound + 1,
            playerSpellsAndSkillsThisRound = state.playerSpellsAndSkillsThisRound + if (card.template.type == CardType.SPELL) 1 else 0,
            playedCardIdsThisGame = state.playedCardIdsThisGame + card.template.id,
            playedRegionsThisGame = state.playedRegionsThisGame + card.template.allRegions,
            playerFastSpellUsedInCombat = state.playerFastSpellUsedInCombat || usedFastInCombat,
            combatLog = logs
        )

        val manaHealCount = card.attachedItems.count { it.onPlayHealNexusEqualToCurrentMana }
        if (manaHealCount > 0 && s.playerMana > 0) {
            val healAmt = s.playerMana * manaHealCount
            val healedHp = minOf(s.playerMaxHp, s.playerNexusHp + healAmt)
            val actualHeal = healedHp - s.playerNexusHp
            s = s.copy(playerNexusHp = healedHp)
            if (actualHeal > 0) {
                logs.add("${card.template.name} (Suối Nguồn Sinh Lực): Hồi +$actualHeal Máu Nhà Chính!")
            }
        }

        val costHealCount = card.attachedItems.count { it.onPlayHealNexusEqualToCardCost }
        if (costHealCount > 0 && cost > 0) {
            val healAmt = cost * costHealCount
            val healedHp = minOf(s.playerMaxHp, s.playerNexusHp + healAmt)
            val actualHeal = healedHp - s.playerNexusHp
            s = s.copy(playerNexusHp = healedHp)
            if (actualHeal > 0) {
                logs.add("${card.template.name} (Bình Máu): Hồi +$actualHeal Máu Nhà Chính!")
            }
        }

        s = PowerResolver.onCreatedCardPlayed(s, card, logs)

        if (card.isCreated) {
            var augmentTriggered = false
            s = s.copy(playerBoard = s.playerBoard.map { u ->
                if (u.template.type != CardType.LANDMARK && !u.isSilenced && u.keywords.contains(Keyword.AUGMENT)) {
                    augmentTriggered = true
                    u.copy(power = u.power + 1)
                } else u
            })
            if (augmentTriggered) {
                logs.add("Nâng Cấp kích hoạt (+1|+0) từ lá bài được tạo ${card.template.name}!")
            }
        }

        if (s.championId == "champ_jinx" && s.starLevel >= 1) {
            s = CombatResolutionEngine.dealDamageToEnemyNexus(s, 1, logs)
            val jinxUnitTargets = s.enemyBoard.filter { it.template.type != CardType.LANDMARK }
            if (s.starLevel >= 3 && jinxUnitTargets.isNotEmpty()) {
                val target = jinxUnitTargets.random(activeRng)
                s = CombatResolutionEngine.damageUnit(s, target.instanceId, isEnemy = true, damage = 1, logs = logs, rng = activeRng)
            }
            logs.add("Sức Mạnh Sao Jinx gây 1 sát thương!")
        }

        if (card.attachedItems.any { it.onPlayDrawOne } ||
            card.template.id == "card_zaunite_urchin" ||
            card.template.id == "card_shadow_assassin"
        ) {
            s = RoundEngine.drawPlayerCard(s, activeRng)
        }

        val emptyManaGemCount = card.attachedItems.count { it.onPlayGainEmptyManaGem }
        if (emptyManaGemCount > 0) {
            repeat(emptyManaGemCount) {
                s = RoundEngine.gainPlayerManaGem(s, empty = true, logs = logs, sourceLabel = "Ngọc Mana")
            }
        }

        if (s.mutators.any { it.id == "mut_glorious_assembly" } && isSpellLike) {
            s = s.copy(playerBoard = s.playerBoard.map {
                if (it.template.type != CardType.LANDMARK) it.copy(power = it.power + 1) else it
            })
        }

        val explosiveBuffTargets = s.playerBoard.filter { u ->
            !u.isSilenced && u.attachedItems.any { it.onCardPlayedTempBuff }
        }
        if (explosiveBuffTargets.isNotEmpty()) {
            val nextTempPow = s.roundTempPowerBuffs.toMutableMap()
            val nextTempHp = s.roundTempHealthBuffs.toMutableMap()
            val bonusMap = explosiveBuffTargets.associate { u ->
                val stacks = u.attachedItems.count { it.onCardPlayedTempBuff }
                nextTempPow[u.instanceId] = (nextTempPow[u.instanceId] ?: 0) + stacks
                nextTempHp[u.instanceId] = (nextTempHp[u.instanceId] ?: 0) + stacks
                u.instanceId to stacks
            }
            s = s.copy(
                playerBoard = s.playerBoard.map { u ->
                    val gain = bonusMap[u.instanceId] ?: 0
                    if (gain > 0) {
                        RoundEngine.applyPluckyPoroEmpowerment(
                            u.copy(power = u.power + gain, health = u.health + gain, maxHealth = u.maxHealth + gain)
                        )
                    } else u
                },
                roundTempPowerBuffs = nextTempPow,
                roundTempHealthBuffs = nextTempHp
            )
            logs.add("Thuốc Nổ Khai Quật ban +1|+1 trong vòng này!")
        }

        var nextPriority = PriorityHolder.PLAYER
        var nextPhase = s.phase
        var nextLastCaster = s.lastStackCaster
        val wasChampionAlreadyLeveledBeforePlay = card.template.isChampion &&
            s.leveledUpPlayerChampionIds.contains(card.template.id)
        var playedChampionUnitId: String? = null

        when (card.template.type) {
            CardType.UNIT, CardType.CHAMPION, CardType.LANDMARK -> {
                if (replacedTarget != null) {
                    s = CombatResolutionEngine.obliterateUnit(
                        state = s,
                        unitId = replacedTarget.instanceId,
                        isEnemy = false,
                        isSpell = false,
                        fromAllyEffect = true,
                        logs = logs,
                        allowLandmark = true,
                        deferCapturedRelease = true
                    )
                    logs.add("Đã Hủy Diệt ${replacedTarget.template.name} để nhường chỗ cho ${card.template.name}!")
                }
                if (card.template.requiresAllySacrificeOnPlay) {
                    val sacrificeTarget = targetUnitId?.let { id ->
                        s.playerBoard.find {
                            it.instanceId == id &&
                                it.template.type != CardType.LANDMARK &&
                                !isBaronNashorCardId(it.template.id)
                        }
                    } ?: s.playerBoard
                        .filter { it.template.type != CardType.LANDMARK && !isBaronNashorCardId(it.template.id) }
                        .minByOrNull { it.power + it.health }
                    if (sacrificeTarget != null) {
                        s = CombatResolutionEngine.removeUnit(s, sacrificeTarget.instanceId, isEnemy = false, logs = logs, rng = activeRng, slainByPlayer = true)
                        if (s.playerBoard.none { it.instanceId == sacrificeTarget.instanceId }) {
                            logs.add("Hy sinh ${sacrificeTarget.template.name} để triệu hồi ${card.template.name}!")
                        }
                    }
                }
                if (s.isTitanicInHand(card) && s.playerBoard.any { it.template.id == "card_bieu_tuong_bao_to" && !it.isSilenced }) {
                    s = s.copy(playerBoard = s.playerBoard.filterNot { it.template.id == "card_bieu_tuong_bao_to" && !it.isSilenced })
                    logs.add("Biểu Tượng Bão Tố bị Hủy Diệt khi bạn sử dụng đồng minh Khổng Lồ ${card.template.name}!")
                }
                val isAllyUnitCard = card.template.type == CardType.UNIT || card.template.type == CardType.CHAMPION
                val husksToAbsorb = if (isAllyUnitCard) {
                    s.playerBoard.filter {
                        it.template.resolvedSubtype == "HUSK" &&
                            !it.isSilenced &&
                            it.attachedItems.none { item -> item.cannotTakeDamageOrDie }
                    }
                } else {
                    emptyList()
                }
                var absorbedHuskBaseHp = 0
                var absorbedHuskKeywords = emptySet<Keyword>()
                var absorbedHuskImpact = 0
                var absorbedHuskSpirit = 0
                var absorbedHuskBarrier = false
                var absorbedHuskSpellShield = false
                var absorbedHuskDeathless = false
                if (husksToAbsorb.isNotEmpty()) {
                    husksToAbsorb.forEach { husk ->
                        val shareable = husk.keywords.filter { it.isSharablePositive }.toSet()
                        absorbedHuskKeywords = absorbedHuskKeywords + shareable
                        absorbedHuskImpact += husk.impactStacks
                        absorbedHuskSpirit += husk.spiritStacks
                        absorbedHuskBaseHp += maxOf(0, husk.health - husk.spiritStacks)
                        if (husk.hasBarrier || Keyword.BARRIER in shareable) absorbedHuskBarrier = true
                        if (husk.hasSpellShield || Keyword.SPELLSHIELD in shareable) absorbedHuskSpellShield = true
                        if (husk.hasDeathless || Keyword.DEATHLESS in shareable) absorbedHuskDeathless = true
                        s = com.example.engine.removeUnit(
                            state = s,
                            unitId = husk.instanceId,
                            isEnemy = false,
                            logs = logs,
                            rng = activeRng,
                            countsAsSlay = false,
                            ignoreDeathless = true
                        )
                    }
                }
                val wasCostReduced = isAllyUnitCard && cost < card.template.cost
                val (summonedState, playedUnitId) = summonPlayerUnit(
                    s,
                    card,
                    logs,
                    targetUnitId = targetUnitId,
                    rng = activeRng,
                    playedCostOverride = cost
                )
                s = summonedState
                playedChampionUnitId = playedUnitId
                if (playedUnitId != null && husksToAbsorb.isNotEmpty()) {
                    val totalHpGain = absorbedHuskBaseHp + absorbedHuskSpirit
                    val kwNames = absorbedHuskKeywords.joinToString(", ") { it.displayName }
                    s = s.copy(
                        playerBoard = s.playerBoard.map { u ->
                            if (u.instanceId == playedUnitId) {
                                RoundEngine.applyPluckyPoroEmpowerment(
                                    u.copy(
                                        power = u.power + absorbedHuskSpirit,
                                        health = u.health + totalHpGain,
                                        maxHealth = u.maxHealth + totalHpGain,
                                        keywords = u.keywords + absorbedHuskKeywords,
                                        impactStacks = u.impactStacks + absorbedHuskImpact,
                                        spiritStacks = u.spiritStacks + absorbedHuskSpirit,
                                        hasBarrier = u.hasBarrier || absorbedHuskBarrier,
                                        hasSpellShield = u.hasSpellShield || absorbedHuskSpellShield,
                                        hasDeathless = u.hasDeathless || absorbedHuskDeathless,
                                        modifierNotes = u.modifierNotes + com.example.model.CardModifierEntry(
                                            source = "Hấp thụ Yêu Linh",
                                            powerDelta = absorbedHuskSpirit,
                                            healthDelta = totalHpGain,
                                            detail = kwNames
                                        )
                                    )
                                )
                            } else u
                        }
                    )
                    s = RoundEngine.refreshEvolveAndSeenKeywords(s, logs)
                    logs.add(
                        "${card.template.name} hấp thụ ${husksToAbsorb.size} Yêu Linh (+$absorbedHuskSpirit|+$totalHpGain" +
                            (if (kwNames.isNotEmpty()) ", $kwNames" else "") + ")!"
                    )
                }
                if (replacedTarget != null && replacedTarget.capturedUnits.isNotEmpty()) {
                    if (replacedTarget.template.id == "card_han_bang_mo") {
                        val lostNames = replacedTarget.capturedUnits.joinToString(", ") { it.template.name }
                        logs.add("Hàn Băng Mộ bị phá hủy — $lostNames bị giam bên trong đã mất vĩnh viễn!")
                    } else {
                        s = CombatResolutionEngine.releaseCapturedUnits(s, replacedTarget, logs)
                    }
                }

                s = PowerResolver.onAfterUnitSummonedFromHand(
                    state = s,
                    card = card,
                    playedUnitId = playedUnitId,
                    wasNightfall = wasNightfall,
                    logs = logs,
                    rng = activeRng,
                    wasCostReduced = wasCostReduced
                )

                val bloodBrandCount = s.equippedRelics.count { it.id == "R0169" }
                if (bloodBrandCount > 0 && playedUnitId != null && card.template.type != CardType.LANDMARK) {
                    val bloodBrandHolderIds = s.playerBoard
                        .filter {
                            it.instanceId != playedUnitId &&
                                it.template.isChampion &&
                                !it.isSilenced &&
                                it.template.type != CardType.LANDMARK
                        }
                        .map { it.instanceId }
                    bloodBrandHolderIds.forEach { holderId ->
                        repeat(bloodBrandCount) {
                            if (s.playerBoard.any { it.instanceId == playedUnitId && it.template.type != CardType.LANDMARK }) {
                                s = CombatResolutionEngine.damageUnit(
                                    state = s,
                                    unitId = playedUnitId,
                                    isEnemy = false,
                                    damage = 1,
                                    isSpell = false,
                                    fromAllyEffect = true,
                                    logs = logs,
                                    rng = activeRng
                                )
                            }
                            val liveHolder = s.playerBoard.find { it.instanceId == holderId }
                            if (liveHolder != null && !liveHolder.isSilenced) {
                                s = s.copy(playerBoard = s.playerBoard.map { u ->
                                    if (u.instanceId == holderId) {
                                        RoundEngine.applyPluckyPoroEmpowerment(
                                            u.copy(
                                                power = u.power + 1,
                                                health = u.health + 1,
                                                maxHealth = u.maxHealth + 1
                                            )
                                        )
                                    } else u
                                })
                                logs.add("Dấu Ấn Máu: ${liveHolder.template.name} gây 1 sát thương lên ${card.template.name} và nhận +1|+1!")
                            }
                        }
                    }
                }

                if (s.equippedRelics.any { it.id == "R0122" } && card.template.type != CardType.LANDMARK) {
                    val lastUnit = s.playerBoard.lastOrNull()
                    if (lastUnit != null && lastUnit.health >= 2) {
                        s = s.copy(playerBoard = s.playerBoard.map { u ->
                            if (u.instanceId == lastUnit.instanceId) {
                                u.copy(
                                    keywords = u.keywords + Keyword.OVERWHELM + Keyword.IMPACT,
                                    impactStacks = u.impactStacks + 1
                                )
                            } else u
                        })
                        s = CombatResolutionEngine.damageUnit(
                            s,
                            lastUnit.instanceId,
                            isEnemy = false,
                            damage = 1,
                            isSpell = false,
                            fromAllyEffect = true,
                            logs = logs,
                            rng = activeRng
                        )
                    }
                }
                if (card.template.isChampion) {
                    if (s.equippedRelics.any { it.refillSpellManaOnPlay }) {
                        s = s.copy(playerSpellMana = 3)
                        logs.add("Hồi đầy Năng Lượng Phép!")
                    }
                    if (s.equippedRelics.any { it.id == "R0126" } && card.template.cost >= 6) {
                        s = CombatResolutionEngine.dealDamageToEnemyNexus(s, 2, logs)
                        s.enemyBoard.toList().filter { it.template.type != CardType.LANDMARK }.forEach { e ->
                            s = CombatResolutionEngine.damageUnit(s, e.instanceId, isEnemy = true, damage = 2, isSpell = false, logs = logs, rng = activeRng)
                        }
                        logs.add("Great Talons gây 2 sát thương lên toàn bộ địch!")
                    }
                    if (s.equippedRelics.any { it.id == "R0143" }) {
                        if (card.template.id == "card_anivia") {
                            s.enemyBoard.toList().filter { it.template.type != CardType.LANDMARK }.forEach { e ->
                                s = CombatResolutionEngine.frostbiteUnit(s, e.instanceId, isEnemy = true, isSpell = false, fromAllyEffect = false, logs = logs)
                            }
                            logs.add("Frost Breath Đóng Băng TẤT CẢ kẻ địch!")
                        } else {
                            s.enemyBoard.filter { it.template.type != CardType.LANDMARK }.maxByOrNull { it.effectivePower }?.let { strong ->
                                s = CombatResolutionEngine.frostbiteUnit(s, strong.instanceId, isEnemy = true, isSpell = false, fromAllyEffect = false, logs = logs)
                                logs.add("Frost Breath Đóng Băng ${strong.template.name}!")
                            }
                        }
                    }
                    if (s.equippedRelics.any { it.id == "R0090" }) {
                        val justSummonedId = s.playerBoard.lastOrNull { it.template.id == card.template.id }?.instanceId
                        s.enemyBoard.toList().filter { it.template.type != CardType.LANDMARK }.forEach { e ->
                            s = CombatResolutionEngine.damageUnit(s, e.instanceId, isEnemy = true, damage = 3, isSpell = false, logs = logs, rng = activeRng)
                        }
                        s.playerBoard.toList().filter { it.template.type != CardType.LANDMARK }.forEach { a ->
                            if (a.instanceId != justSummonedId) {
                                s = CombatResolutionEngine.damageUnit(s, a.instanceId, isEnemy = false, damage = 3, isSpell = false, fromAllyEffect = true, logs = logs, rng = activeRng)
                            }
                        }
                        logs.add("Wicked Harvest gây 3 sát thương lên mọi đơn vị khác!")
                    }
                    val discipleCount = s.equippedRelics.count { it.id == "R0060" }
                    if (discipleCount > 0) {
                        val otherAllies = s.playerBoard.toList().filter {
                            it.template.type != CardType.LANDMARK && it.instanceId != playedUnitId
                        }
                        if (otherAllies.isNotEmpty()) {
                            val dmg = 3 * discipleCount
                            otherAllies.forEach { a ->
                                s = CombatResolutionEngine.damageUnit(
                                    s,
                                    a.instanceId,
                                    isEnemy = false,
                                    damage = dmg,
                                    isSpell = false,
                                    fromAllyEffect = true,
                                    logs = logs,
                                    rng = activeRng
                                )
                            }
                            logs.add("Đệ Tử Bóng Đêm gây $dmg sát thương lên tất cả đồng minh khác!")
                        }
                    }
                    if (s.equippedRelics.any { it.id == "R0095" }) {
                        s = s.copy(enemyBoard = s.enemyBoard.map { e ->
                            if (e.template.type != CardType.LANDMARK) {
                                val nextHp = if (isBaronNashorCardId(e.template.id)) maxOf(1, e.health - 1) else e.health - 1
                                e.copy(gloomStacks = e.gloomStacks + 1, power = maxOf(0, e.power - 1), health = nextHp, maxHealth = maxOf(1, e.maxHealth - 1))
                            } else e
                        }.filter { it.template.type == CardType.LANDMARK || it.health > 0 })
                        logs.add("Utmost Despair yểm U Ám lên quân địch!")
                    }
                    val gatebreakerCount = s.equippedRelics.count { it.id == "R0038" }
                    if (gatebreakerCount > 0) {
                        repeat(gatebreakerCount) {
                            val champOnBoard = (playedUnitId?.let { id ->
                                s.playerBoard.find { it.instanceId == id && !it.isSilenced }
                            }) ?: s.playerBoard.lastOrNull { it.template.id == card.template.id && !it.isSilenced }
                            if (champOnBoard != null && champOnBoard.strikePower > 0) {
                                val dmg = champOnBoard.strikePower
                                s = CombatResolutionEngine.dealDamageToEnemyNexus(s, dmg, logs)
                                s = CombatResolutionEngine.onUnitStrike(s, champOnBoard.instanceId, isPlayerStriker = true, hitNexus = true, logs = logs)
                                logs.add("Nhà Thông Thái Phá Thành: ${champOnBoard.template.name} ra đòn lên Nhà Chính địch gây $dmg sát thương!")
                            }
                        }
                    }
                    val dinnerInvitationCount = s.equippedRelics.count { it.id == "R0190" }
                    if (dinnerInvitationCount > 0) {
                        val crimsonPool = listOf(
                            "card_huyet_hau",
                            "card_huyet_do",
                            "card_huyet_minh",
                            "card_huyet_giam"
                        )
                        repeat(dinnerInvitationCount) {
                            if (s.playerBoard.size < 6) {
                                val chosenTemplate = CardCatalog.getCard(crimsonPool.random(activeRng))
                                val createdFollower = RoundEngine.createHandInstance(chosenTemplate, isCreated = true)
                                s = summonPlayerUnit(s, createdFollower, logs, rng = activeRng).first
                                logs.add("Dinner Invitation: Triệu hồi ${chosenTemplate.name}!")
                            }
                            if (s.playerHand.size < 10) {
                                val huyetThuatCard = RoundEngine.createHandInstance(
                                    CardCatalog.getCard("card_huyet_thuat"),
                                    isCreated = true
                                )
                                s = s.copy(playerHand = s.playerHand + huyetThuatCard)
                                logs.add("Dinner Invitation: Tạo 1 lá Huyết Thuật trên tay!")
                            }
                        }
                    }
                    val riptideCount = s.equippedRelics.count { it.id == "R0067" }
                    if (riptideCount > 0 && s.playerPlunderActive && cost > 0) {
                        val cannonTmpl = CardCatalog.getCard("skill_cannon_barrage")
                        val totalBarrages = cost * riptideCount
                        repeat(totalBarrages) {
                            val liveOppUnits = s.enemyBoard.filter { it.template.type != CardType.LANDMARK }
                            val chosenTargetId = liveOppUnits.randomOrNull(activeRng)?.instanceId ?: "ENEMY_NEXUS"
                            s = queueSkillToStack(
                                state = s,
                                skillCard = cannonTmpl,
                                sourceIsPlayer = true,
                                targetUnitId = chosenTargetId,
                                logs = logs
                            )
                        }
                        logs.add("Năng Lượng Thủy Triều (Cưỡng Đoạt): Sử dụng $totalBarrages lần Mưa Đại Bác!")
                    }
                }
                val playAoeOtherDmg = card.attachedItems.sumOf { it.onPlayDamageAllOtherUnits }
                if (playAoeOtherDmg > 0) {
                    val aoeSourceName = card.attachedItems.firstOrNull { it.onPlayDamageAllOtherUnits > 0 }?.name ?: "Thu Thập Cái Ác"
                    s.enemyBoard.toList().filter { it.template.type != CardType.LANDMARK }.forEach { e ->
                        s = CombatResolutionEngine.damageUnit(
                            s, e.instanceId, isEnemy = true, damage = playAoeOtherDmg,
                            isSpell = false, fromAllyEffect = false, logs = logs, rng = activeRng
                        )
                    }
                    s.playerBoard.toList().filter { it.template.type != CardType.LANDMARK }.forEach { a ->
                        if (a.instanceId != playedUnitId) {
                            s = CombatResolutionEngine.damageUnit(
                                s, a.instanceId, isEnemy = false, damage = playAoeOtherDmg,
                                isSpell = false, fromAllyEffect = true, logs = logs, rng = activeRng
                            )
                        }
                    }
                    logs.add("$aoeSourceName: Gây $playAoeOtherDmg sát thương lên tất cả đơn vị khác!")
                }
                if (card.template.effectType == CardEffectType.FROSTBITE_TARGET) {
                    val chosen = targetUnitId?.let { id -> s.enemyBoard.find { it.instanceId == id && it.template.type != CardType.LANDMARK } }
                        ?: s.enemyBoard.filter { it.template.type != CardType.LANDMARK }.maxByOrNull { it.effectivePower }
                    if (chosen != null) {
                        s = CombatResolutionEngine.frostbiteUnit(s, chosen.instanceId, isEnemy = true, isSpell = false, fromAllyEffect = false, logs = logs)
                    }
                }
                if (card.template.id == "card_brightsteel_protector" || card.template.id == "card_lux_brightsteel_protector") {
                    val isLuxVariant = card.template.id == "card_lux_brightsteel_protector"
                    val top = targetUnitId?.let { id ->
                        s.playerBoard.find { it.instanceId == id && it.template.type != CardType.LANDMARK && (!isLuxVariant || it.instanceId != playedUnitId) }
                    } ?: s.playerBoard
                        .filter { it.template.type != CardType.LANDMARK && (!isLuxVariant || it.instanceId != playedUnitId) }
                        .maxByOrNull { it.effectivePower }
                    top?.let { ally ->
                        s = triggerFatedOnTarget(s, ally.instanceId, sourceIsPlayer = true, logs = logs)
                        s = s.copy(playerBoard = s.playerBoard.map {
                            if (it.instanceId == ally.instanceId) it.copy(hasBarrier = true) else it
                        })
                        s = RoundEngine.refreshEvolveAndSeenKeywords(s, logs)
                    }
                }
                when (card.template.id) {
                    "card_crusty_codger" -> if (playedUnitId != null) {
                        logs.add("Bọ Cạp Quyền Anh (Xuất Trận): Tự gây 2 sát thương lên bản thân!")
                        s = CombatResolutionEngine.damageUnit(
                            s, playedUnitId, isEnemy = false, damage = 2,
                            isSpell = false, fromAllyEffect = true, logs = logs, rng = activeRng
                        )
                    }
                    "card_boxtopus" -> if (playedUnitId != null) {
                        logs.add("Bạch Tuộc Đấm Bốc (Xuất Trận): Tự gây 3 sát thương lên bản thân!")
                        s = CombatResolutionEngine.damageUnit(
                            s, playedUnitId, isEnemy = false, damage = 3,
                            isSpell = false, fromAllyEffect = true, logs = logs, rng = activeRng
                        )
                    }
                    "card_razorscale_hunter" -> {
                        val enemyTarget = targetUnitId?.let { id ->
                            s.enemyBoard.find { it.instanceId == id && it.template.type != CardType.LANDMARK }
                        } ?: s.enemyBoard.filter { it.template.type != CardType.LANDMARK }.maxByOrNull { it.effectivePower }
                        if (enemyTarget != null) {
                            s = s.copy(enemyBoard = s.enemyBoard.map { e ->
                                if (e.instanceId == enemyTarget.instanceId) e.copy(keywords = e.keywords + Keyword.AGITATED) else e
                            })
                            logs.add("Thợ Săn Vảy Sắt ban Kích Động cho ${enemyTarget.template.name}!")
                        }
                    }
                    "card_citrus_courier" -> if (s.playerPlunderActive) {
                        s.playerBoard.filter { it.template.type != CardType.LANDMARK }.map { it.instanceId }.forEach { allyId ->
                            s = healAllyUnit(s, allyId, 3, logs)
                        }
                        val beforeHp = s.playerNexusHp
                        val nextHp = minOf(s.playerMaxHp, beforeHp + 3)
                        s = s.copy(playerNexusHp = nextHp)
                        logs.add("Người Giao Cam (Cướp Bóc): Hồi 3 Máu cho đồng minh & Nhà Chính, sau đó Tập Hợp!")
                        s = RoundEngine.grantPlayerAttackToken(s, logs, card.template.name)
                    }
                    "card_yeti_vuc_tham" -> {
                        val enemyTarget = targetUnitId?.let { id ->
                            s.enemyBoard.find { it.instanceId == id && it.template.type != CardType.LANDMARK }
                        } ?: s.enemyBoard.filter { it.template.type != CardType.LANDMARK }.maxByOrNull { it.effectivePower }
                        if (enemyTarget != null) {
                            val blockedBySpellShield = enemyTarget.hasSpellShield
                            s = CombatResolutionEngine.frostbiteUnit(
                                s, enemyTarget.instanceId, isEnemy = true,
                                isSpell = false, fromAllyEffect = false, logs = logs
                            )
                            val liveEnemy = s.enemyBoard.find { it.instanceId == enemyTarget.instanceId }
                            val liveYeti = playedUnitId?.let { id -> s.playerBoard.find { it.instanceId == id } }
                            if (!blockedBySpellShield && liveEnemy != null && liveYeti != null && liveEnemy.health < liveYeti.health) {
                                val existingTemp = s.roundTempKeywords[liveEnemy.instanceId] ?: emptySet()
                                val addTemp = if (liveEnemy.keywords.contains(Keyword.AGITATED)) emptySet() else setOf(Keyword.AGITATED)
                                s = s.copy(
                                    enemyBoard = s.enemyBoard.map { e ->
                                        if (e.instanceId == liveEnemy.instanceId) e.copy(keywords = e.keywords + Keyword.AGITATED) else e
                                    },
                                    roundTempKeywords = s.roundTempKeywords + (liveEnemy.instanceId to (existingTemp + addTemp))
                                )
                                logs.add("Yeti Vực Thẳm ban Kích Động cho ${liveEnemy.template.name} trong vòng này!")
                            }
                        }
                    }
                    "card_huyet_hau" -> {
                        val allyTarget = targetUnitId?.let { id ->
                            s.playerBoard.find {
                                it.instanceId == id &&
                                    it.instanceId != playedUnitId &&
                                    it.template.type != CardType.LANDMARK
                            }
                        }
                        if (allyTarget != null) {
                            s = triggerFatedOnTarget(s, allyTarget.instanceId, sourceIsPlayer = true, logs = logs)
                            s = CombatResolutionEngine.damageUnit(
                                state = s,
                                unitId = allyTarget.instanceId,
                                isEnemy = false,
                                damage = 1,
                                isSpell = false,
                                fromAllyEffect = true,
                                logs = logs,
                                rng = activeRng
                            )
                            val liveAlly = s.playerBoard.find { it.instanceId == allyTarget.instanceId }
                            if (liveAlly != null) {
                                s = s.copy(playerBoard = s.playerBoard.map { u ->
                                    if (u.instanceId == liveAlly.instanceId) {
                                        RoundEngine.applyPluckyPoroEmpowerment(
                                            u.copy(
                                                power = u.power + 1,
                                                keywords = u.keywords + Keyword.OVERWHELM
                                            )
                                        )
                                    } else u
                                })
                                s = RoundEngine.refreshEvolveAndSeenKeywords(s, logs)
                                logs.add("Huyết Hầu gây 1 sát thương và ban +1|+0 cùng Áp Đảo cho ${liveAlly.template.name}!")
                            }
                        }
                    }
                    "card_su_phu_nhiet_huyet" -> {
                        val candidates = s.playerHand.filter {
                            it.template.type == CardType.UNIT || it.template.type == CardType.CHAMPION
                        }
                        if (candidates.isNotEmpty() &&
                            playedUnitId != null &&
                            s.playerBoard.any { it.instanceId == playedUnitId && !it.isSilenced }
                        ) {
                            s = s.copy(
                                pendingHandBuffChoice = PendingHandBuffChoice(
                                    sourceName = card.template.name,
                                    powerGain = 1,
                                    healthGain = 0,
                                    candidateInstanceIds = candidates.map { it.instanceId },
                                    resumePriority = PriorityHolder.ENEMY
                                )
                            )
                            logs.add("${card.template.name}: Chọn 1 đồng minh trên tay để ban +1|+0.")
                        } else if (candidates.isEmpty()) {
                            logs.add("${card.template.name}: Không có đồng minh nào trên tay để tăng chỉ số.")
                        }
                    }
                    "card_xersai_bao_hieu" -> {
                        if (playedUnitId != null &&
                            s.playerBoard.any { it.instanceId == playedUnitId && !it.isSilenced }
                        ) {
                            s = openPlayerPredictChoice(s, card.template.name, logs, activeRng)
                        }
                    }
                    "card_bay_dan_quai_sung" -> {
                        if (playedUnitId != null &&
                            s.playerBoard.any { it.instanceId == playedUnitId && !it.isSilenced }
                        ) {
                            val eligibleEnemies = s.enemyBoard.filter { it.template.type != CardType.LANDMARK }
                            if (eligibleEnemies.isNotEmpty()) {
                                val requestedIds = targetUnitId
                                    ?.split("|")
                                    ?.map { it.trim() }
                                    ?.filter { it.isNotBlank() }
                                    ?.distinct()
                                    .orEmpty()
                                val targets = if (requestedIds.isNotEmpty()) {
                                    requestedIds.mapNotNull { id -> eligibleEnemies.find { it.instanceId == id } }.take(2)
                                } else {
                                    eligibleEnemies.sortedByDescending { it.effectivePower }.take(2)
                                }
                                if (requestedIds.isNotEmpty() && targets.isEmpty()) {
                                    logs.add("${card.template.name} bị mất mục tiêu nên hiệu ứng Xuất Trận vô hiệu!")
                                } else {
                                    val debuff = maxOf(1, card.template.effectValue)
                                    targets.forEach { t ->
                                        s = applyRoundPowerDebuffAndDisablePositiveTraits(
                                            state = s,
                                            unitId = t.instanceId,
                                            targetIsEnemy = true,
                                            powerReduction = debuff,
                                            isSpell = false,
                                            fromAllyEffect = false,
                                            sourceName = card.template.name,
                                            logs = logs
                                        )
                                    }
                                }
                            }
                        }
                    }
                    "card_mordekaiser" -> {
                        if (playedUnitId != null &&
                            s.playerBoard.any { it.instanceId == playedUnitId && !it.isSilenced }
                        ) {
                            val sacrificeIds = targetUnitId
                                ?.split("|")
                                ?.map { it.trim() }
                                ?.filter { it.isNotBlank() && it != playedUnitId }
                                ?.distinct()
                                .orEmpty()
                                .take(2)
                            sacrificeIds.forEach { sid ->
                                val victim = s.playerBoard.find {
                                    it.instanceId == sid && it.template.type != CardType.LANDMARK
                                }
                                if (victim != null) {
                                    logs.add("Mordekaiser (Xuất Trận): Hy sinh ${victim.template.name}!")
                                    s = CombatResolutionEngine.removeUnit(
                                        state = s,
                                        unitId = victim.instanceId,
                                        isEnemy = false,
                                        logs = logs,
                                        rng = activeRng,
                                        countsAsSlay = true,
                                        slainByPlayer = true
                                    )
                                }
                            }
                        }
                    }
                    "card_bong_ma_co_ngu" -> {
                        if (playedUnitId != null &&
                            s.playerBoard.any { it.instanceId == playedUnitId && !it.isSilenced }
                        ) {
                            val sid = targetUnitId?.trim()?.takeIf { it.isNotBlank() && it != playedUnitId }
                            val victim = sid?.let { id ->
                                s.playerBoard.find {
                                    it.instanceId == id && it.template.type != CardType.LANDMARK
                                }
                            }
                            if (victim != null) {
                                val origTmpl = victim.ambushOriginalTemplate ?: victim.template
                                val itemKws = victim.attachedItems.flatMap { it.allGrantedKeywords }.toSet()
                                val effStats = origTmpl.effectiveStats(victim.attachedItems)
                                logs.add("Bóng Ma Cổ Ngữ (Xuất Trận): Hy sinh ${origTmpl.name}!")
                                s = CombatResolutionEngine.removeUnit(
                                    state = s,
                                    unitId = victim.instanceId,
                                    isEnemy = false,
                                    logs = logs,
                                    rng = activeRng,
                                    countsAsSlay = true,
                                    slainByPlayer = true
                                )
                                val actuallyDied = s.playerBoard.none { it.instanceId == victim.instanceId }
                                if (actuallyDied && s.playerBoard.size < 6) {
                                    val reviveCard = HandCardInstance(
                                        instanceId = "rev_${CombatEngine.generateId()}",
                                        template = origTmpl,
                                        attachedItems = victim.attachedItems,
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
                                        logs.add("Bóng Ma Cổ Ngữ hồi sinh ngay ${origTmpl.name}!")
                                        s = PowerResolver.onPlayerAllyRevived(s, revivedId, logs)
                                    }
                                }
                            }
                        }
                    }
                }
                val (postPowerState, triggeredTimelineTransform) = PowerResolver.onPostUnitPlayPowerEffects(
                    state = s,
                    card = card,
                    playedUnitId = playedUnitId,
                    payWithHealth = payWithHealth,
                    logs = logs,
                    rng = activeRng
                )
                s = postPowerState

                val dragonBoonCount = card.attachedItems.sumOf { it.onPlayDragonBoons }
                if (dragonBoonCount > 0 && playedUnitId != null && s.playerBoard.any { it.instanceId == playedUnitId }) {
                    s = applyRandomDragonBoonsToUnit(s, playedUnitId, dragonBoonCount, logs, activeRng)
                }

                val dragonEggCount = card.attachedItems.count { it.onPlaySummonRandomDragon }
                if (dragonEggCount > 0) {
                    val dragonPool = CardCatalog.cards.values.filter {
                        it.type == CardType.UNIT && it.isDragon && it.cost <= card.template.cost
                    }
                    if (dragonPool.isNotEmpty()) {
                        repeat(dragonEggCount) {
                            if (s.playerBoard.size < 6) {
                                val chosenDragon = dragonPool.random(activeRng)
                                s = summonPlayerUnit(
                                    s,
                                    RoundEngine.createHandInstance(chosenDragon, isCreated = true),
                                    logs,
                                    rng = activeRng
                                ).first
                                logs.add("Trứng Rồng triệu hồi ${chosenDragon.name}!")
                            }
                        }
                    }
                }

                val reckonersCount = card.attachedItems.count { it.onPlayStrikeStrongestEnemyMutual }
                if (reckonersCount > 0 && playedUnitId != null) {
                    repeat(reckonersCount) {
                        val selfUnit = s.playerBoard.find { it.instanceId == playedUnitId && it.template.type != CardType.LANDMARK }
                        val strongestEnemy = s.enemyBoard
                            .filter { it.template.type != CardType.LANDMARK }
                            .maxWithOrNull(compareBy<UnitOnBoard> { it.effectivePower }.thenBy { it.health })
                        if (selfUnit != null && strongestEnemy != null) {
                            val selfDmg = selfUnit.strikePower
                            val enemyDmg = strongestEnemy.strikePower
                            s = CombatResolutionEngine.performNonCombatStrike(
                                state = s,
                                strikerId = selfUnit.instanceId,
                                strikerIsPlayer = true,
                                targetId = strongestEnemy.instanceId,
                                targetIsEnemy = true,
                                overrideDamage = selfDmg,
                                strikerSnapshot = selfUnit,
                                deferStrikeHook = true,
                                logs = logs,
                                rng = activeRng
                            )
                            s = CombatResolutionEngine.performNonCombatStrike(
                                state = s,
                                strikerId = strongestEnemy.instanceId,
                                strikerIsPlayer = false,
                                targetId = selfUnit.instanceId,
                                targetIsEnemy = false,
                                overrideDamage = enemyDmg,
                                strikerSnapshot = strongestEnemy,
                                deferStrikeHook = true,
                                logs = logs,
                                rng = activeRng
                            )
                            if (selfDmg > 0) {
                                s = CombatResolutionEngine.onUnitStrike(s, selfUnit.instanceId, isPlayerStriker = true, hitNexus = false, logs = logs)
                            }
                            if (enemyDmg > 0) {
                                s = CombatResolutionEngine.onUnitStrike(s, strongestEnemy.instanceId, isPlayerStriker = false, hitNexus = false, logs = logs)
                            }
                            logs.add("Dấu Ấn Kẻ Trừng Phạt: ${selfUnit.template.name} và ${strongestEnemy.template.name} tấn công lẫn nhau!")
                        }
                    }
                }

                val exactCopyCount = card.attachedItems.count { it.onPlayExactCopy }
                repeat(exactCopyCount) {
                    if (s.playerBoard.size < 6) {
                        s = summonPlayerUnit(
                            s,
                            card,
                            logs,
                            forceEphemeral = false,
                            rng = activeRng,
                            playedCostOverride = cost
                        ).first
                        val exactCopyItemName = card.attachedItems.firstOrNull { it.onPlayExactCopy }?.name ?: "Phản Chiếu Đích Thực"
                        logs.add("$exactCopyItemName triệu hồi 1 bản sao hoàn chỉnh của ${card.template.name}!")
                    }
                }

                val ephemeralCopyCount = card.attachedItems.count { it.onPlayEphemeralCopy }
                repeat(ephemeralCopyCount) {
                    if (s.playerBoard.size < 6) {
                        s = summonPlayerUnit(
                            s,
                            card,
                            logs,
                            forceEphemeral = true,
                            rng = activeRng,
                            playedCostOverride = cost
                        ).first
                        logs.add("Vật Tổ Bóng Đêm triệu hồi 1 bản sao Tạm Bợ của ${card.template.name}!")
                    }
                }

                if (card.template.id == "card_vladimir" &&
                    playedUnitId != null &&
                    s.playerBoard.any { it.instanceId == playedUnitId && !it.isSilenced } &&
                    targetUnitId != null
                ) {
                    val parts = targetUnitId.split("|")
                    val enemyId = if (parts.size >= 2) parts[1].trim() else parts.firstOrNull()?.trim().orEmpty()
                    val allyList = if (parts.size >= 2) {
                        parts[0].split(",").map { it.trim() }.filter { id ->
                            id.isNotBlank() &&
                                id != playedUnitId &&
                                s.playerBoard.any { it.instanceId == id && it.template.type != CardType.LANDMARK }
                        }.distinct()
                    } else emptyList()
                    if (allyList.isNotEmpty() &&
                        enemyId.isNotBlank() &&
                        s.enemyBoard.any { it.instanceId == enemyId && it.template.type != CardType.LANDMARK }
                    ) {
                        val normalizedTarget = "${allyList.joinToString(",")}|$enemyId"
                        s = queueSkillToStack(
                            state = s,
                            skillCard = CardCatalog.getCard("skill_vladimir_play"),
                            sourceIsPlayer = true,
                            targetUnitId = normalizedTarget,
                            logs = logs
                        )
                    }
                } else if (card.template.id == "card_quan_doan_thiet_giap" &&
                    playedUnitId != null &&
                    s.playerBoard.any { it.instanceId == playedUnitId && !it.isSilenced } &&
                    targetUnitId != null
                ) {
                    val parts = targetUnitId.split("|")
                    val allyId = parts.getOrNull(0)?.trim().orEmpty()
                    val enemyId = parts.getOrNull(1)?.trim().orEmpty()
                    if (allyId.isNotBlank() &&
                        enemyId.isNotBlank() &&
                        s.playerBoard.any { it.instanceId == allyId && it.template.type != CardType.LANDMARK } &&
                        s.enemyBoard.any { it.instanceId == enemyId && it.template.type != CardType.LANDMARK }
                    ) {
                        s = triggerFatedOnTarget(s, allyId, sourceIsPlayer = true, logs = logs)
                        s = queueSkillToStack(
                            state = s,
                            skillCard = CardCatalog.getCard("skill_quan_doan_thiet_giap"),
                            sourceIsPlayer = true,
                            targetUnitId = "$allyId|$enemyId",
                            logs = logs
                        )
                    }
                } else if (card.template.id == "card_hau_dai_vien" &&
                    playedUnitId != null &&
                    s.playerBoard.any { it.instanceId == playedUnitId && !it.isSilenced } &&
                    targetUnitId != null
                ) {
                    val enemyTarget = s.enemyBoard.find {
                        it.instanceId == targetUnitId && it.template.type != CardType.LANDMARK
                    }
                    if (enemyTarget != null) {
                        s = queueSkillToStack(
                            state = s,
                            skillCard = CardCatalog.getCard("skill_hau_dai_vien"),
                            sourceIsPlayer = true,
                            targetUnitId = enemyTarget.instanceId,
                            logs = logs
                        )
                    }
                } else if (card.template.id == "card_su_gia_bay_dan" &&
                    playedUnitId != null &&
                    s.playerBoard.any { it.instanceId == playedUnitId && !it.isSilenced } &&
                    targetUnitId != null
                ) {
                    val allyTarget = s.playerBoard.find {
                        it.instanceId == targetUnitId &&
                            it.instanceId != playedUnitId &&
                            it.template.type != CardType.LANDMARK
                    }
                    if (allyTarget != null) {
                        s = triggerFatedOnTarget(s, allyTarget.instanceId, sourceIsPlayer = true, logs = logs)
                        s = sharePositiveTraitsMutually(
                            state = s,
                            unitAId = playedUnitId,
                            unitBId = allyTarget.instanceId,
                            isEnemy = false,
                            logs = logs
                        )
                    }
                } else if (card.template.id == "card_noi_kinh_hoang_an_minh" &&
                    playedUnitId != null &&
                    s.playerBoard.any { it.instanceId == playedUnitId && !it.isSilenced } &&
                    targetUnitId != null
                ) {
                    val enemyTarget = s.enemyBoard.find {
                        it.instanceId == targetUnitId && it.template.type != CardType.LANDMARK
                    }
                    if (enemyTarget != null) {
                        s = queueSkillToStack(
                            state = s,
                            skillCard = CardCatalog.getCard("skill_noi_kinh_hoang_an_minh"),
                            sourceIsPlayer = true,
                            targetUnitId = "$playedUnitId|${enemyTarget.instanceId}",
                            logs = logs
                        )
                    }
                }

                if (playedUnitId != null &&
                    card.attachedItems.any { it.onPlayFreeAttack } &&
                    s.phase == CombatPhase.MAIN_ACTION_PHASE &&
                    s.playerBoard.any { it.instanceId == playedUnitId && it.canFreeAttack }
                ) {
                    s = CombatResolutionEngine.startFreeAttack(
                        s,
                        listOf(playedUnitId),
                        playerIsAttacking = true,
                        logs = logs,
                        rng = activeRng
                    )
                    nextPhase = s.phase
                    nextPriority = s.priorityHolder
                } else if (s.spellStack.isNotEmpty()) {
                    nextPhase = s.phase
                    nextPriority = s.priorityHolder
                    nextLastCaster = s.lastStackCaster
                } else {
                    nextPriority = if (triggeredTimelineTransform || card.attachedItems.any { it.playAtBurstSpeed }) {
                        PriorityHolder.PLAYER
                    } else {
                        PriorityHolder.ENEMY
                    }
                }
                s.pendingHandBuffChoice?.let { pending ->
                    s = s.copy(pendingHandBuffChoice = pending.copy(resumePriority = nextPriority))
                    nextPriority = PriorityHolder.PLAYER
                }
                s.pendingPredictChoice?.let { pending ->
                    s = s.copy(pendingPredictChoice = pending.copy(resumePriority = nextPriority))
                    nextPriority = PriorityHolder.PLAYER
                }
            }
            CardType.EQUIPMENT -> {
                val host = targetUnitId?.let { id -> s.playerBoard.find { it.instanceId == id && it.template.type != CardType.LANDMARK } }
                    ?: s.playerBoard.filter { it.template.type != CardType.LANDMARK }.maxByOrNull { it.effectivePower }
                if (host != null) {
                    val prevForgeBonus = host.equippedGearForgeBonus
                    val prevPlayedThisRound = host.equipmentPlayedThisRound
                    val prevAttachBond = host.isAttachBond
                    val (_, previousGear) = detachEquipmentFromUnit(host)
                    if (previousGear != null) {
                        s = returnEquipmentToHand(
                            s,
                            previousGear,
                            toPlayer = true,
                            logs = logs,
                            forgeBonus = prevForgeBonus,
                            markUsedThisRound = prevPlayedThisRound && !prevAttachBond && previousGear.type == CardType.EQUIPMENT
                        )
                    }
                    s = triggerFatedOnTarget(s, host.instanceId, sourceIsPlayer = true, logs = logs)
                    val extraGearBuff = PowerResolver.computeEquipmentP0914Bonus(
                        state = s,
                        host = host,
                        hadPreviousGear = previousGear != null
                    )
                    val cardForgePower = maxOf(0, card.bonusPower)
                    val cardForgeHealth = maxOf(0, card.bonusHealth)
                    val carriedForgeBonus = minOf(cardForgePower, cardForgeHealth)
                    s = s.copy(playerBoard = s.playerBoard.map { unit ->
                        if (unit.instanceId == host.instanceId) {
                            val (baseUnit, _) = detachEquipmentFromUnit(unit)
                            baseUnit.copy(
                                power = baseUnit.power + card.template.basePower + cardForgePower + extraGearBuff,
                                health = baseUnit.health + card.template.baseHealth + cardForgeHealth + extraGearBuff,
                                maxHealth = baseUnit.maxHealth + card.template.baseHealth + cardForgeHealth + extraGearBuff,
                                keywords = baseUnit.keywords + card.template.keywords,
                                impactStacks = baseUnit.impactStacks + card.template.impactStacks,
                                hasBarrier = baseUnit.hasBarrier || card.template.keywords.contains(Keyword.BARRIER),
                                hasSpellShield = baseUnit.hasSpellShield || card.template.keywords.contains(Keyword.SPELLSHIELD),
                                hasDeathless = baseUnit.hasDeathless || card.template.keywords.contains(Keyword.DEATHLESS),
                                equippedGear = card.template,
                                equippedGearName = card.template.name,
                                equippedGearForgeBonus = carriedForgeBonus,
                                isAttachBond = false,
                                equipmentPlayedThisRound = true
                            )
                        } else unit
                    })
                    s = RoundEngine.refreshEvolveAndSeenKeywords(s, logs)
                    logs.add("Trang bị ${card.template.name} cho ${host.template.name}!")
                    s = PowerResolver.onEquipmentPlayed(s, card, host.instanceId, logs)
                }
                nextPriority = PriorityHolder.ENEMY
            }
            CardType.SPELL, CardType.CURSE -> {
                if (card.template.effectType == CardEffectType.PURGE_SHACKLES_CURSE) {
                    val shackledTargetId = card.linkedShackledUnitId
                        ?: s.playerBoard.firstOrNull { it.isShackled }?.instanceId
                    if (shackledTargetId != null) {
                        s = s.copy(playerBoard = s.playerBoard.map {
                            if (it.instanceId == shackledTargetId) it.copy(isShackled = false, keywords = it.keywords - Keyword.SHACKLED) else it
                        })
                    }
                }
                val actualSpellManaPaid = if (card.template.type == CardType.SPELL && !payWithHealth) cost else 0
                s = s.copy(
                    playerSpellsManaSpent = s.playerSpellsManaSpent + cost,
                    playerSpellsPlayedThisRound = s.playerSpellsPlayedThisRound + 1
                )

                if (s.championId == "champ_lux" && card.template.type == CardType.SPELL) {
                    var refilledFirst = s.firstSpellRefilledThisRound
                    var totalManaSpent = s.totalSpellManaSpent
                    var counter2Star = s.spellCounter2Star
                    val createdAegises = mutableListOf<HandCardInstance>()

                    if (s.starLevel >= 3 && !refilledFirst && actualSpellManaPaid > 0) {
                        refilledFirst = true
                        val restoredMana = minOf(maxRegularMana, s.playerMana + actualSpellManaPaid)
                        val gained = restoredMana - s.playerMana
                        s = s.copy(playerMana = restoredMana)
                        logs.add("Ánh Sáng Dẫn Lối II (Lux 3★): Hồi lại $gained Năng Lượng thường!")
                    }
                    if (actualSpellManaPaid > 0) {
                        totalManaSpent += actualSpellManaPaid
                        if (s.starLevel >= 2) {
                            counter2Star += actualSpellManaPaid
                            while (counter2Star >= 6) {
                                counter2Star -= 6
                                createdAegises.add(RoundEngine.createZeroCostGoldenAegisHandCard())
                            }
                        }
                    }
                    s = s.copy(
                        firstSpellRefilledThisRound = refilledFirst,
                        totalSpellManaSpent = totalManaSpent,
                        spellCounter2Star = counter2Star
                    )
                    createdAegises.forEach { aegis ->
                        if (s.playerHand.size < 10) {
                            s = s.copy(playerHand = s.playerHand + aegis)
                            logs.add("Cố Gắng Hết Mình (Lux 2★): Tạo 1 lá ${aegis.template.name} (0 tiêu hao) lên tay!")
                        }
                    }
                    if (s.starLevel >= 4) {
                        s = CombatResolutionEngine.dealDamageToEnemyNexus(s, 1, logs)
                        logs.add("Hỏa Thuật (Lux 4★): Gây 1 sát thương trực tiếp lên Nhà Chính địch!")
                    }
                }

                if (s.championId == "champ_lissandra" && s.starLevel >= 4 && card.template.type == CardType.SPELL) {
                    val nextSpellMana = minOf(3, s.playerSpellMana + 1)
                    val gainedSpellMana = nextSpellMana - s.playerSpellMana
                    var nextNexusHp = s.playerNexusHp
                    if (card.template.id == "card_manh_bang") {
                        nextNexusHp = minOf(s.playerMaxHp, s.playerNexusHp + 1)
                    }
                    s = s.copy(
                        playerSpellMana = nextSpellMana,
                        playerNexusHp = nextNexusHp
                    )
                    if (card.template.id == "card_manh_bang") {
                        logs.add("Tuyết Lở Vĩnh Cửu (4★): Hồi +1 Máu Nhà Chính và +$gainedSpellMana Năng Lượng Phép!")
                    } else if (gainedSpellMana > 0) {
                        logs.add("Tuyết Lở Vĩnh Cửu (4★): Hồi +$gainedSpellMana Năng Lượng Phép!")
                    }
                }

                s = PowerResolver.onSpellPlayed(s, card, cost, logs)

                if (card.template.type == CardType.SPELL) {
                    var reducedAny = false
                    val nextHand = s.playerHand.map { hc ->
                        val red = hc.attachedItems.sumOf { it.reduceCostPerSpellThisRound }
                        if (red > 0) {
                            reducedAny = true
                            hc.copy(
                                roundTempCostReduction = hc.roundTempCostReduction + red,
                                modifierNotes = hc.modifierNotes + com.example.model.CardModifierEntry(
                                    source = "Bí Kíp Pháp Sư",
                                    costDelta = -red,
                                    isRoundTemporary = true
                                )
                            )
                        } else hc
                    }
                    if (reducedAny) {
                        s = s.copy(playerHand = nextHand)
                        logs.add("Bí Kíp Pháp Sư giảm tiêu hao trong vòng này!")
                    }
                }

                if (card.template.keywords.contains(Keyword.ELEMENTAL)) {
                    s = ChampionLevelUpEngine.onPlayerSkillOrElementalPlayed(s, logs, card.template.name)
                }

                if (card.template.type == CardType.SPELL && cost > 0 &&
                    s.playerBoard.any { it.template.id == "card_lux" && !it.isSilenced }
                ) {
                    s = s.copy(playerBoard = s.playerBoard.map { u ->
                        if (u.template.id == "card_lux" && !u.isSilenced) {
                            u.copy(levelProgress = u.levelProgress + cost)
                        } else u
                    })
                }
                if (card.template.type == CardType.SPELL && (card.template.cost >= 6 || cost >= 6)) {
                    var buffedMageseeker = false
                    val updatedMageseekers = s.playerBoard.map { u ->
                        if (!u.isSilenced && !u.hasMageseekerBuffApplied) {
                            when (u.template.id) {
                                "card_mageseeker_persuader" -> {
                                    buffedMageseeker = true
                                    logs.add("Tầm Pháp Thuyết Giả nhận +1|+1 và Thách Đấu!")
                                    u.copy(
                                        power = u.power + 1,
                                        health = u.health + 1,
                                        maxHealth = u.maxHealth + 1,
                                        keywords = u.keywords + Keyword.CHALLENGER,
                                        hasMageseekerBuffApplied = true
                                    )
                                }
                                "card_mageseeker_investigator" -> {
                                    buffedMageseeker = true
                                    logs.add("Tầm Pháp Tưởng Khách nhận +2|+2!")
                                    u.copy(
                                        power = u.power + 2,
                                        health = u.health + 2,
                                        maxHealth = u.maxHealth + 2,
                                        hasMageseekerBuffApplied = true
                                    )
                                }
                                else -> u
                            }
                        } else u
                    }
                    s = s.copy(
                        playerCast6PlusCostSpell = true,
                        playerBoard = updatedMageseekers
                    )
                    if (buffedMageseeker) {
                        s = RoundEngine.refreshEvolveAndSeenKeywords(s, logs)
                    }
                }

                val (effectiveTemplate, effectiveTargetUnitId) = if (card.template.effectType == CardEffectType.HUYET_THUAT_CHOICE) {
                    val raw = targetUnitId?.trim().orEmpty()
                    val sepIdx = raw.indexOf('|')
                    val chosenId = (if (sepIdx >= 0) raw.substring(0, sepIdx) else raw).trim()
                    val subTarget = if (sepIdx >= 0) raw.substring(sepIdx + 1).trim().takeIf { it.isNotBlank() } else null
                    when (chosenId) {
                        "card_thuong_vu_huyet_sac" -> CardCatalog.getCard("card_thuong_vu_huyet_sac") to null
                        "card_ho_mau" -> CardCatalog.getCard("card_ho_mau") to subTarget
                        "card_thuy_trieu_mau" -> CardCatalog.getCard("card_thuy_trieu_mau") to (subTarget ?: "ENEMY_NEXUS")
                        else -> CardCatalog.getCard("card_thuong_vu_huyet_sac") to null
                    }
                } else {
                    card.template to targetUnitId
                }
                val shareCard = if (effectiveTemplate.id != card.template.id) {
                    card.copy(template = effectiveTemplate)
                } else {
                    card
                }
                val shareTargetId = PowerResolver.resolveSingleTargetSpellShareId(s, shareCard, effectiveTargetUnitId)
                val mainChampCardId = CardCatalog.championCardIdFor(s.championId)
                val chemtechCopies = if (card.template.type == CardType.SPELL && s.playerMaxMana >= 6) {
                    s.equippedRelics.count { it.id == "R0066" } *
                        s.playerBoard.count { it.template.id == mainChampCardId && !it.isSilenced }
                } else 0
                if (chemtechCopies > 0) {
                    logs.add("Máy Sao Chép Hóa Kỹ sao chép ${effectiveTemplate.name} ($chemtechCopies lần)!")
                }
                val spellCastCount = 1 + (if (payWithHealth) 1 else 0) + chemtechCopies

                if (resolvedSpeed == SpellSpeed.BURST || resolvedSpeed == SpellSpeed.FOCUS) {
                    repeat(spellCastCount) {
                        s = resolveSingleSpellEffect(
                            state = s,
                            card = effectiveTemplate,
                            sourceIsPlayer = true,
                            bonusDmg = 0,
                            logs = logs,
                            targetUnitId = effectiveTargetUnitId,
                            rng = activeRng
                        )
                        if (shareTargetId != null) {
                            s = resolveSingleSpellEffect(
                                state = s,
                                card = effectiveTemplate,
                                sourceIsPlayer = true,
                                bonusDmg = 0,
                                logs = logs,
                                targetUnitId = shareTargetId,
                                rng = activeRng
                            )
                        }
                        s = applySpellResolutionItems(
                            state = s,
                            sourceIsPlayer = true,
                            attachedItems = card.attachedItems,
                            logs = logs,
                            rng = activeRng
                        )
                    }
                    if (s.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE && nextPhase != CombatPhase.COMBAT_DECLARE_BLOCK_PHASE) {
                        nextPhase = s.phase
                        nextPriority = s.priorityHolder
                    } else {
                        nextPriority = PriorityHolder.PLAYER
                    }
                } else {
                    val fatedTargetIds = when (effectiveTemplate.effectType) {
                        CardEffectType.SINGLE_COMBAT_STRIKE,
                        CardEffectType.MORDEKAISER_DEATH_REALM,
                        CardEffectType.BAYOU_BRUNCH_CAPTURE,
                        CardEffectType.DEATH_MARK_TRANSFER -> listOfNotNull(effectiveTargetUnitId?.split("|")?.firstOrNull())
                        CardEffectType.VLADIMIR_CRIMSON_PACT,
                        CardEffectType.THUY_TRIEU_MAU -> {
                            val parts = effectiveTargetUnitId?.split("|") ?: emptyList()
                            if (parts.size >= 2) {
                                val allies = parts[0].split(",").map { it.trim() }.filter { it.isNotBlank() }
                                val finalTarget = parts[1].trim().takeIf {
                                    it.isNotBlank() && it != "ENEMY_NEXUS" && it != "PLAYER_NEXUS" && it != "NEXUS"
                                }
                                (allies + listOfNotNull(finalTarget)).distinct()
                            } else {
                                listOfNotNull(
                                    effectiveTargetUnitId?.takeIf {
                                        it != "ENEMY_NEXUS" && it != "PLAYER_NEXUS" && it != "NEXUS"
                                    }
                                )
                            }
                        }
                        else -> listOfNotNull(effectiveTargetUnitId)
                    }
                    fatedTargetIds.forEach { tid ->
                        s = triggerFatedOnTarget(s, tid, sourceIsPlayer = true, logs = logs)
                    }
                    val stackCard = if (resolvedSpeed != effectiveTemplate.spellSpeed) {
                        effectiveTemplate.copy(spellSpeed = resolvedSpeed)
                    } else {
                        effectiveTemplate
                    }
                    val entries = mutableListOf<SpellStackEntry>()
                    repeat(spellCastCount) {
                        entries.add(
                            SpellStackEntry(
                                id = "st_${CombatEngine.generateId()}",
                                sourceIsPlayer = true,
                                card = stackCard,
                                targetUnitId = effectiveTargetUnitId,
                                damageBonus = 0,
                                attachedItems = card.attachedItems
                            )
                        )
                        if (shareTargetId != null) {
                            entries.add(
                                SpellStackEntry(
                                    id = "st_${CombatEngine.generateId()}",
                                    sourceIsPlayer = true,
                                    card = stackCard,
                                    targetUnitId = shareTargetId,
                                    damageBonus = 0
                                )
                            )
                        }
                    }
                    s = s.copy(spellStack = s.spellStack + entries)
                    nextLastCaster = PriorityHolder.PLAYER
                    if (nextPhase == CombatPhase.MAIN_ACTION_PHASE) {
                        nextPhase = CombatPhase.SPELL_STACK_PHASE
                    }
                    nextPriority = PriorityHolder.ENEMY
                    if (effectiveTemplate.id != card.template.id) {
                        logs.add("${card.template.name}: Xuất Trận ${effectiveTemplate.name} (${resolvedSpeed.displayName}) lên hàng chờ phép.")
                    } else {
                        logs.add("Đặt ${effectiveTemplate.name} (${resolvedSpeed.displayName}) lên hàng chờ phép.")
                    }
                }
            }
        }

        val castDuringBlock = isSpellLike && s.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE
        s = ChampionLevelUpEngine.checkChampionLevelUps(s, logs)
        if (card.template.isChampion &&
            !wasChampionAlreadyLeveledBeforePlay &&
            (s.leveledUpPlayerChampionIds.contains(card.template.id) ||
                (playedChampionUnitId != null && s.playerBoard.any { it.instanceId == playedChampionUnitId && it.isLeveledUp }))
        ) {
            val riptideCount = s.equippedRelics.count { it.id == "R0067" }
            if (riptideCount > 0 && s.playerPlunderActive && cost > 0) {
                val cannonTmpl = CardCatalog.getCard("skill_cannon_barrage")
                val extraBarrages = cost * riptideCount
                repeat(extraBarrages) {
                    val liveOppUnits = s.enemyBoard.filter { it.template.type != CardType.LANDMARK }
                    val chosenTargetId = liveOppUnits.randomOrNull(activeRng)?.instanceId ?: "ENEMY_NEXUS"
                    s = queueSkillToStack(
                        state = s,
                        skillCard = cannonTmpl,
                        sourceIsPlayer = true,
                        targetUnitId = chosenTargetId,
                        logs = logs
                    )
                }
                logs.add("Năng Lượng Thủy Triều (${card.template.name} thăng cấp): Kích hoạt thêm $extraBarrages lần Mưa Đại Bác!")
                nextPhase = s.phase
                nextPriority = s.priorityHolder
                nextLastCaster = s.lastStackCaster
            }
        }
        s = RoundEngine.syncChampionSpellsInHand(s)
        s = s.copy(
            phase = nextPhase,
            priorityHolder = nextPriority,
            consecutivePasses = 0,
            lastStackCaster = nextLastCaster,
            playerCastSpellInBlock = s.playerCastSpellInBlock || castDuringBlock,
            combatLog = logs.takeLast(16)
        )
        return CombatResolutionEngine.checkGameOver(CombatEngine.advanceRngStep(s, rng))
    }

    fun summonPlayerUnit(
        state: CombatState,
        card: HandCardInstance,
        logs: MutableList<String>,
        forceEphemeral: Boolean = false,
        targetUnitId: String? = null,
        suppressSkill: Boolean = false,
        rng: Random = Random.Default,
        playedCostOverride: Int? = null
    ): Pair<CombatState, String?> =
        com.example.engine.summonPlayerUnit(state, card, logs, forceEphemeral, targetUnitId, suppressSkill, rng, playedCostOverride)

    private fun applyRandomDragonBoonsToUnit(
        state: CombatState,
        unitId: String,
        count: Int,
        logs: MutableList<String>,
        rng: Random
    ): CombatState {
        var s = state
        val boonTypes = listOf("INFERNAL", "OCEAN", "MOUNTAIN", "CLOUD", "SHADOW", "HEXTECH")
        val pickedBoons = boonTypes.shuffled(rng).take(minOf(count, boonTypes.size))
        pickedBoons.forEach { boon ->
            val current = s.playerBoard.find { it.instanceId == unitId } ?: return s
            when (boon) {
                "INFERNAL" -> {
                    s = s.copy(playerBoard = s.playerBoard.map { u ->
                        if (u.instanceId == unitId) {
                            RoundEngine.applyPluckyPoroEmpowerment(
                                u.copy(
                                    power = u.power + 1,
                                    health = u.health + 1,
                                    maxHealth = u.maxHealth + 1,
                                    keywords = u.keywords + Keyword.IMPACT,
                                    impactStacks = u.impactStacks + 2
                                )
                            )
                        } else u
                    })
                    logs.add("Phúc Lành Lửa: ${current.template.name} nhận +1|+1 và Khí Lực 2!")
                }
                "OCEAN" -> {
                    val nextNexus = minOf(s.playerMaxHp, s.playerNexusHp + 2)
                    s = s.copy(
                        playerNexusHp = nextNexus,
                        playerBoard = s.playerBoard.map { u ->
                            if (u.instanceId == unitId) {
                                RoundEngine.applyPluckyPoroEmpowerment(
                                    u.copy(power = u.power + 1, health = u.health + 1, maxHealth = u.maxHealth + 1)
                                )
                            } else u
                        }
                    )
                    logs.add("Phúc Lành Biển: ${current.template.name} nhận +1|+1 và hồi 2 Máu Nhà Chính!")
                }
                "MOUNTAIN" -> {
                    s = s.copy(playerBoard = s.playerBoard.map { u ->
                        if (u.instanceId == unitId) {
                            RoundEngine.applyPluckyPoroEmpowerment(
                                u.copy(
                                    power = u.power + 1,
                                    health = u.health + 1,
                                    maxHealth = u.maxHealth + 1,
                                    keywords = u.keywords + Keyword.TOUGH
                                )
                            )
                        } else u
                    })
                    logs.add("Phúc Lành Núi: ${current.template.name} nhận +1|+1 và Kiên Cường!")
                }
                "CLOUD" -> {
                    s = s.copy(playerBoard = s.playerBoard.map { u ->
                        if (u.instanceId == unitId) {
                            RoundEngine.applyPluckyPoroEmpowerment(
                                u.copy(
                                    power = u.power + 1,
                                    health = u.health + 1,
                                    maxHealth = u.maxHealth + 1,
                                    keywords = u.keywords + Keyword.CHALLENGER
                                )
                            )
                        } else u
                    })
                    logs.add("Phúc Lành Mây: ${current.template.name} nhận +1|+1 và Thách Đấu!")
                }
                "SHADOW" -> {
                    s = s.copy(playerBoard = s.playerBoard.map { u ->
                        if (u.instanceId == unitId) {
                            RoundEngine.applyPluckyPoroEmpowerment(
                                u.copy(
                                    power = u.power + 1,
                                    health = u.health + 1,
                                    maxHealth = u.maxHealth + 1,
                                    keywords = u.keywords + Keyword.FEARSOME
                                )
                            )
                        } else u
                    })
                    logs.add("Phúc Lành Bóng Tối: ${current.template.name} nhận +1|+1 và Đáng Sợ!")
                }
                "HEXTECH" -> {
                    s = s.copy(playerBoard = s.playerBoard.map { u ->
                        if (u.instanceId == unitId) {
                            RoundEngine.applyPluckyPoroEmpowerment(
                                u.copy(
                                    power = u.power + 1,
                                    health = u.health + 1,
                                    maxHealth = u.maxHealth + 1,
                                    keywords = u.keywords + Keyword.DEATHLESS,
                                    hasDeathless = true
                                )
                            )
                        } else u
                    })
                    logs.add("Phúc Lành Hextech: ${current.template.name} nhận +1|+1 và Bất Tử!")
                }
            }
        }
        return RoundEngine.refreshEvolveAndSeenKeywords(s, logs)
    }

    fun summonEnemyUnitFromPool(
        state: CombatState,
        chosen: CardTemplate,
        spendMana: Int,
        logs: MutableList<String>,
        forceEphemeral: Boolean = false,
        sacrificeTargetId: String? = null,
        suppressSkill: Boolean = false,
        removeFromHand: Boolean = false,
        rng: Random = Random.Default,
        overrideUnitId: String? = null
    ): CombatState =
        com.example.engine.summonEnemyUnitFromPool(state, chosen, spendMana, logs, forceEphemeral, sacrificeTargetId, suppressSkill, removeFromHand, rng, overrideUnitId)

    fun applyEncroachingMistSummonBuff(
        state: CombatState,
        forPlayer: Boolean,
        logs: MutableList<String>
    ): CombatState = com.example.engine.applyEncroachingMistSummonBuff(state, forPlayer, logs)

    fun removeFirstTemplate(hand: List<CardTemplate>, cardId: String): List<CardTemplate> =
        com.example.engine.removeFirstTemplate(hand, cardId)

    fun resolveSpellStack(state: CombatState, rng: Random = Random.Default): CombatState {
        if (state.spellStack.isEmpty()) return state
        var s = state
        val activeRng = CombatEngine.resolveRng(s, rng)
        val logs = s.combatLog.toMutableList()
        val cancelledIds = mutableSetOf<String>()
        for (entry in state.spellStack.reversed()) {
            if (entry.id in cancelledIds) {
                logs.add("${entry.card.name} đã bị Từ Chối ngăn chặn!")
                continue
            }
            if (entry.card.effectType == CardEffectType.DENY_SPELL_OR_SKILL) {
                val targetEntry = entry.targetUnitId?.trim()?.let { tid ->
                    state.spellStack.find { it.id == tid }
                } ?: state.spellStack
                    .filter { it.id != entry.id && it.id !in cancelledIds && isDeniableStackEntry(s, it) }
                    .lastOrNull()
                if (targetEntry != null &&
                    targetEntry.id != entry.id &&
                    targetEntry.id !in cancelledIds &&
                    isDeniableStackEntry(s, targetEntry)
                ) {
                    cancelledIds.add(targetEntry.id)
                    logs.add("${entry.card.name} ngăn chặn ${targetEntry.card.name}!")
                } else {
                    logs.add("${entry.card.name} không còn mục tiêu hợp lệ trên hàng chờ.")
                }
            }
            s = resolveSingleSpellEffect(
                state = s,
                card = entry.card,
                sourceIsPlayer = entry.sourceIsPlayer,
                bonusDmg = entry.damageBonus,
                logs = logs,
                targetUnitId = entry.targetUnitId,
                rng = activeRng
            )
            s = applySpellResolutionItems(
                state = s,
                sourceIsPlayer = entry.sourceIsPlayer,
                attachedItems = entry.attachedItems,
                logs = logs,
                rng = activeRng
            )
        }
        val returnPhase = if (s.phase == CombatPhase.SPELL_STACK_PHASE) {
            CombatPhase.MAIN_ACTION_PHASE
        } else {
            s.phase
        }
        val nextPriority = when (returnPhase) {
            CombatPhase.COMBAT_DECLARE_ATTACK_PHASE -> PriorityHolder.PLAYER
            CombatPhase.COMBAT_DECLARE_BLOCK_PHASE ->
                if (s.playerInitiatedCombat) PriorityHolder.ENEMY else PriorityHolder.PLAYER
            else -> s.lastStackCaster?.opponent() ?: s.priorityHolder
        }
        val activePredict = s.pendingPredictChoice?.copy(resumePriority = nextPriority)
        s = s.copy(
            spellStack = emptyList(),
            phase = returnPhase,
            priorityHolder = if (activePredict != null) PriorityHolder.PLAYER else nextPriority,
            consecutivePasses = 0,
            lastStackCaster = null,
            pendingPredictChoice = activePredict,
            combatLog = logs.takeLast(16)
        )
        s = ChampionLevelUpEngine.checkChampionLevelUps(s, logs)
        s = RoundEngine.syncChampionSpellsInHand(s)
        s = CombatResolutionEngine.checkGameOver(s)
        val resolved = if (s.pendingPredictChoice == null &&
            s.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE &&
            s.blockCommitted &&
            s.playerWon == null
        ) {
            if (s.playerInitiatedCombat) {
                CombatResolutionEngine.finishPlayerAttackCombat(s, activeRng)
            } else {
                CombatResolutionEngine.finishEnemyAttackCombat(s, activeRng)
            }
        } else {
            s
        }
        return CombatEngine.advanceRngStep(resolved, rng)
    }

    fun resolveSingleSpellEffect(
        state: CombatState,
        card: CardTemplate,
        sourceIsPlayer: Boolean,
        bonusDmg: Int = 0,
        logs: MutableList<String>,
        targetUnitId: String? = null,
        rng: Random = Random.Default
    ): CombatState =
        com.example.engine.resolveSingleSpellEffect(state, card, sourceIsPlayer, bonusDmg, logs, targetUnitId, rng)

    private fun applySpellResolutionItems(
        state: CombatState,
        sourceIsPlayer: Boolean,
        attachedItems: List<ItemTemplate>,
        logs: MutableList<String>,
        rng: Random
    ): CombatState {
        if (!sourceIsPlayer || attachedItems.isEmpty()) return state
        var s = state
        val poroCount = attachedItems.count { it.onPlaySummonOneOnePoro }
        if (poroCount > 0) {
            val poroTmpl = CardCatalog.getCard("card_lonely_poro")
            repeat(poroCount) {
                if (s.playerBoard.size < 6) {
                    s = summonPlayerUnit(
                        s,
                        RoundEngine.createHandInstance(poroTmpl, isCreated = true),
                        logs,
                        rng = rng
                    ).first
                    logs.add("Bánh Quy Poro triệu hồi 1 Poro 1|1!")
                }
            }
        }
        val hextechCount = attachedItems.count { it.onPlayGrantStrongestAllyRandomCommonItem }
        repeat(hextechCount) {
            s = grantRandomCommonItemToStrongestAlly(s, logs, rng)
        }
        val roundBuffPow = attachedItems.sumOf { it.onPlayBuffAlliesRoundPower }
        val roundBuffHp = attachedItems.sumOf { it.onPlayBuffAlliesRoundHealth }
        if (roundBuffPow != 0 || roundBuffHp != 0) {
            val nextTempPow = s.roundTempPowerBuffs.toMutableMap()
            val nextTempHp = s.roundTempHealthBuffs.toMutableMap()
            var anyAllyBuffed = false
            val updatedBoard = s.playerBoard.map { u ->
                if (u.template.type != CardType.LANDMARK) {
                    anyAllyBuffed = true
                    if (roundBuffPow != 0) {
                        nextTempPow[u.instanceId] = (nextTempPow[u.instanceId] ?: 0) + roundBuffPow
                    }
                    if (roundBuffHp != 0) {
                        nextTempHp[u.instanceId] = (nextTempHp[u.instanceId] ?: 0) + roundBuffHp
                    }
                    RoundEngine.applyPluckyPoroEmpowerment(
                        u.copy(
                            power = maxOf(0, u.power + roundBuffPow),
                            health = maxOf(1, u.health + roundBuffHp),
                            maxHealth = maxOf(1, u.maxHealth + roundBuffHp)
                        )
                    )
                } else u
            }
            if (anyAllyBuffed) {
                val buffName = attachedItems.firstOrNull {
                    it.onPlayBuffAlliesRoundPower != 0 || it.onPlayBuffAlliesRoundHealth != 0
                }?.name ?: "Cờ Hiệu Giao Tranh"
                s = s.copy(
                    playerBoard = updatedBoard,
                    roundTempPowerBuffs = nextTempPow,
                    roundTempHealthBuffs = nextTempHp
                )
                logs.add("$buffName: Trao +$roundBuffPow|+$roundBuffHp cho tất cả đồng minh trong vòng này!")
            }
        }
        attachedItems.mapNotNull { it.onPlaySummonCardId }.forEach { summonCardId ->
            val summonTmpl = CardCatalog.findCardOrNull(summonCardId)
            if (summonTmpl != null && s.playerBoard.size < 6) {
                s = summonPlayerUnit(
                    s,
                    RoundEngine.createHandInstance(summonTmpl, isCreated = true),
                    logs,
                    rng = rng
                ).first
                val summonName = attachedItems.firstOrNull { it.onPlaySummonCardId == summonCardId }?.name
                    ?: "Triệu Hồi"
                logs.add("$summonName: Triệu hồi 1 ${summonTmpl.name}!")
            }
        }
        if (attachedItems.any { it.onPlayPredict } && s.playerWon == null) {
            val predictName = attachedItems.firstOrNull { it.onPlayPredict }?.name ?: "Máy Quét Oracle"
            s = openPlayerPredictChoice(s, predictName, logs, rng)
        }
        return s
    }

    fun queueSkillToStack(
        state: CombatState,
        skillCard: CardTemplate,
        sourceIsPlayer: Boolean,
        targetUnitId: String? = null,
        bonusDmg: Int = 0,
        logs: MutableList<String> = mutableListOf()
    ): CombatState =
        com.example.engine.queueSkillToStack(state, skillCard, sourceIsPlayer, targetUnitId, bonusDmg, logs)

    fun completeCountdownLandmark(
        state: CombatState,
        landmark: UnitOnBoard,
        logs: MutableList<String>,
        rng: Random = Random.Default
    ): CombatState = com.example.engine.completeCountdownLandmark(state, landmark, logs, rng)

    fun detachEquipmentFromUnit(unit: UnitOnBoard): Pair<UnitOnBoard, CardTemplate?> =
        com.example.engine.detachEquipmentFromUnit(unit)

    fun returnEquipmentToHand(
        state: CombatState,
        gear: CardTemplate?,
        toPlayer: Boolean,
        logs: MutableList<String>,
        forgeBonus: Int = 0,
        markUsedThisRound: Boolean = false
    ): CombatState = com.example.engine.returnEquipmentToHand(
        state = state,
        gear = gear,
        toPlayer = toPlayer,
        logs = logs,
        forgeBonus = forgeBonus,
        markUsedThisRound = markUsedThisRound
    )

    fun triggerFatedOnTarget(
        state: CombatState,
        targetUnitId: String,
        sourceIsPlayer: Boolean,
        logs: MutableList<String>
    ): CombatState = com.example.engine.triggerFatedOnTarget(state, targetUnitId, sourceIsPlayer, logs)

    fun resolveHandShuffleChoice(
        state: CombatState,
        chosenHandInstanceId: String,
        rng: Random = Random.Default
    ): CombatState = com.example.engine.resolveHandShuffleChoice(state, chosenHandInstanceId, rng)

    fun resolveHandBuffChoice(
        state: CombatState,
        chosenHandInstanceId: String,
        rng: Random = Random.Default
    ): CombatState = com.example.engine.resolveHandBuffChoice(state, chosenHandInstanceId, rng)

    fun resolvePredictChoice(
        state: CombatState,
        chosenInstanceId: String,
        rng: Random = Random.Default
    ): CombatState {
        val pending = state.pendingPredictChoice ?: return state
        val chosen = state.playerDrawPile.find { it.instanceId == chosenInstanceId } ?: return state
        val activeRng = CombatEngine.resolveRng(state, rng)
        val logs = state.combatLog.toMutableList()
        val restShuffled = state.playerDrawPile
            .filterNot { it.instanceId == chosenInstanceId }
            .shuffled(activeRng)
        val nextPile = listOf(chosen) + restShuffled
        logs.add("${pending.sourceName}: Tiên Đoán — đặt ${chosen.template.name} lên đầu bộ bài (sẽ rút ở lượt kế tiếp).")
        var s = state.copy(
            playerDrawPile = nextPile,
            playerTopDeckPinnedInstanceId = chosen.instanceId,
            pendingPredictChoice = null,
            priorityHolder = pending.resumePriority,
            combatLog = logs.takeLast(16)
        )
        s = PowerResolver.onPlayerPredict(s, logs, activeRng)
        s = s.copy(combatLog = logs.takeLast(16))
        if (s.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE &&
            s.blockCommitted &&
            s.playerWon == null &&
            s.spellStack.isEmpty()
        ) {
            s = if (s.playerInitiatedCombat) {
                CombatResolutionEngine.finishPlayerAttackCombat(s, activeRng)
            } else {
                CombatResolutionEngine.finishEnemyAttackCombat(s, activeRng)
            }
        }
        return CombatEngine.advanceRngStep(s, rng)
    }
}
