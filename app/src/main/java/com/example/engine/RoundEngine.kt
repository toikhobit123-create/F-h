package com.example.engine

import com.example.model.AdventureConfig
import com.example.model.CardCatalog
import com.example.model.CardModifierEntry
import com.example.model.CardTemplate
import com.example.model.CardType
import com.example.model.ChampionLoadout
import com.example.model.HandCardInstance
import com.example.model.ItemTemplate
import com.example.model.Keyword
import com.example.model.MapNode
import com.example.model.NodeType
import com.example.model.RunState
import com.example.model.UnitOnBoard
import com.example.model.effectiveStats
import com.example.model.isBaronNashorCardId
import kotlin.random.Random

internal object RoundEngine {

    internal const val EMPTY_DECK_FATIGUE_DAMAGE = 2

    fun computeTurnRegularMana(
        turn: Int,
        hasPower2: Boolean,
        hasPower5: Boolean,
        bonusManaGems: Int = 0
    ): Int {
        val baseMana = turn.coerceIn(1, 10)
        val milestoneMana = (if (hasPower2) 1 else 0) + (if (hasPower5) 1 else 0)
        return (baseMana + milestoneMana + maxOf(0, bonusManaGems)).coerceIn(1, 10)
    }

    fun canonicalEnemyPowerKey(title: String): String = when (title) {
        "Ready Ranks", "Sẵn Sàng Đội Hình" -> "READY_RANKS"
        "Stone Ward", "Phòng Hộ Đá" -> "STONE_WARD"
        "Prismatic Shield", "Khiên Lăng Kính" -> "PRISMATIC_SHIELD"
        "For Demacia!", "Vì Demacia!" -> "FOR_DEMACIA"
        "Unseen Path", "Lối Đi Vô Hình" -> "UNSEEN_PATH"
        "Tempest Training", "Huấn Luyện Cuồng Phong" -> "TEMPEST_TRAINING"
        "Living Shadow", "Phân Thân Bóng Tối" -> "LIVING_SHADOW"
        "Enlightened Harmony", "Hòa Hợp Khai Sáng" -> "ENLIGHTENED_HARMONY"
        "Volatile Munitions", "Đạn Dược Bất Ổn" -> "VOLATILE_MUNITIONS"
        "Hextech Upgrade", "Nâng Cấp Hextech" -> "HEXTECH_UPGRADE"
        "Rocket Barrage", "Mưa Tên Lửa" -> "ROCKET_BARRAGE"
        "Glorious Evolution", "Tiến Hóa Huy Hoàng" -> "GLORIOUS_EVOLUTION"
        "Blazing Dawn", "Bình Minh Rực Cháy" -> "BLAZING_DAWN"
        "Undying Terror", "Nỗi Kinh Hoàng Bất Tử" -> "UNDYING_TERROR"
        "Endless Winter", "Mùa Đông Vô Tận" -> "ENDLESS_WINTER"
        "Star Forger", "Đấng Sáng Tạo Sao" -> "STAR_FORGER"
        "Thời Khắc Đối Đầu", "Bậc Thầy Kiếm Thuật" -> "FIORA_SHOWDOWN"
        "Hoàng Đế Thống Trị" -> "VIEGO_DOMINION"
        "Sức Mạnh Hoàng Gia" -> "ROYAL_STRENGTH"
        "Lưới Nhện Rình Rập" -> "CREEPING_WEB"
        "Lời Nguyền Thống Khổ" -> "CURSE_OF_TORMENT"
        "Lá Chắn Thép Demacia" -> "DEMACIA_FORTITUDE"
        "Đoàn Quân Bất Tử" -> "UNDYING_LEGION"
        "Vực Thẳm" -> "BARON_ABYSS"
        else -> when {
            title.contains("Bậc Thầy Kiếm Thuật", ignoreCase = true) ||
                title.contains("Thời Khắc Đối Đầu", ignoreCase = true) -> "FIORA_SHOWDOWN"
            title.contains("Hoàng Đế Thống Trị", ignoreCase = true) -> "VIEGO_DOMINION"
            title.contains("Sức Mạnh Hoàng Gia", ignoreCase = true) -> "ROYAL_STRENGTH"
            title.contains("Lưới Nhện Rình Rập", ignoreCase = true) -> "CREEPING_WEB"
            title.contains("Lời Nguyền Thống Khổ", ignoreCase = true) -> "CURSE_OF_TORMENT"
            title.contains("Lá Chắn Thép Demacia", ignoreCase = true) -> "DEMACIA_FORTITUDE"
            title.contains("Đoàn Quân Bất Tử", ignoreCase = true) -> "UNDYING_LEGION"
            title.contains("Vực Thẳm", ignoreCase = true) -> "BARON_ABYSS"
            else -> title.trim()
        }
    }

    fun createEncounter(
        runState: RunState,
        loadout: ChampionLoadout,
        adventure: AdventureConfig,
        node: MapNode,
        rng: Random = Random.Default,
        rngSeed: Long? = null
    ): CombatState {
        val activeRng = if (rng !== Random.Default) rng else rngSeed?.let { Random(it) } ?: Random.Default
        val powers = runState.activePowerIds.mapNotNull { id ->
            CardCatalog.findPowerOrNull(id) ?: run { CardCatalog.getPower(id); null }
        }
        val relics = loadout.equippedRelics.mapNotNull { id ->
            id?.let { CardCatalog.findRelicOrNull(it) ?: run { CardCatalog.getRelic(it); null } }
        }

        val expandedDeck = mutableListOf<HandCardInstance>()
        runState.runDeck.forEach { entry ->
            val tmpl = CardCatalog.findCardOrNull(entry.cardId) ?: run {
                CardCatalog.getCard(entry.cardId)
                return@forEach
            }
            val items = entry.attachedItemIds.mapNotNull { itemId ->
                CardCatalog.findItemOrNull(itemId) ?: run { CardCatalog.getItem(itemId); null }
            }
            val baseCost = if (items.any { it.overrideCostToOne }) 1 else tmpl.cost
            val costRed = items.sumOf { it.costReduction }
            val bonusPow = items.sumOf { it.bonusPower }
            val bonusHp = items.sumOf { it.bonusHealth }
            val itemKeywords = items.flatMap { it.allGrantedKeywords }.toSet()

            repeat(entry.copies) {
                expandedDeck.add(
                    HandCardInstance(
                        instanceId = "hc_${CombatEngine.generateId()}",
                        template = tmpl,
                        attachedItems = items,
                        effectiveCost = maxOf(0, baseCost - costRed),
                        bonusPower = bonusPow,
                        bonusHealth = bonusHp,
                        extraKeywords = itemKeywords,
                        isFleeting = tmpl.keywords.contains(Keyword.FLEETING),
                        voidlingRoundKeyword = if (tmpl.id == "card_bo_hu_khong") Keyword.sharablePool.random(activeRng) else null
                    )
                )
            }
        }
        val copyRelicsCount = relics.sumOf {
            when (it.id) {
                "R0028" -> 2
                "R0061" -> 7
                else -> 0
            }
        }
        if (copyRelicsCount > 0) {
            val champTmpl = CardCatalog.findCardOrNull(
                CardCatalog.findChampionOrNull(loadout.championId)?.cardId ?: ""
            )
            if (champTmpl != null) {
                repeat(copyRelicsCount) {
                    expandedDeck.add(createHandInstance(champTmpl, isCreated = true))
                }
            }
        }
        expandedDeck.shuffle(activeRng)

        val orderedDeck = if (adventure.isSandbox) {
            val seenItemCardIds = mutableSetOf<String>()
            val priorityItemCards = mutableListOf<HandCardInstance>()
            val rest = mutableListOf<HandCardInstance>()
            for (c in expandedDeck) {
                if (c.attachedItems.isNotEmpty() && seenItemCardIds.add(c.template.id)) {
                    priorityItemCards.add(c)
                } else {
                    rest.add(c)
                }
            }
            val restFarsights = rest.filter { c -> c.attachedItems.any { it.farsightGameStartDraw } }
            val restOthers = rest.filterNot { c -> c.attachedItems.any { it.farsightGameStartDraw } }
            priorityItemCards + restFarsights + restOthers
        } else {
            val farsights = expandedDeck.filter { c -> c.attachedItems.any { it.farsightGameStartDraw } }
            val others = expandedDeck.filterNot { c -> c.attachedItems.any { it.farsightGameStartDraw } }
            farsights + others
        }

        val openingHand = orderedDeck.take(6).toMutableList()
        val remainingDeck = orderedDeck.drop(6).toMutableList()
        if (openingHand.none { it.template.isChampion }) {
            val primaryChampCardId = CardCatalog.findChampionOrNull(loadout.championId)?.cardId
            val champIdx = remainingDeck.indexOfFirst { primaryChampCardId != null && it.template.id == primaryChampCardId }
                .takeIf { it >= 0 }
                ?: remainingDeck.indexOfFirst { it.template.isChampion }
            val swapOutIdx = openingHand.indexOfLast { c ->
                c.attachedItems.isEmpty()
            }.takeIf { it >= 0 }
                ?: openingHand.indexOfLast { c -> c.attachedItems.none { it.farsightGameStartDraw } }
                    .takeIf { it >= 0 }
                ?: (openingHand.size - 1)

            if (champIdx >= 0 && openingHand.isNotEmpty()) {
                val champCard = remainingDeck.removeAt(champIdx)
                val swappedOut = openingHand.removeAt(swapOutIdx)
                openingHand.add(champCard)
                remainingDeck.add(swappedOut)
                remainingDeck.shuffle(activeRng)
            } else if (primaryChampCardId != null) {
                val champTmpl = CardCatalog.findCardOrNull(primaryChampCardId)
                if (champTmpl != null) {
                    val champCard = createHandInstance(champTmpl, isCreated = false)
                    if (openingHand.size >= 6) {
                        val swappedOut = openingHand.removeAt(swapOutIdx)
                        remainingDeck.add(swappedOut)
                        remainingDeck.shuffle(activeRng)
                    }
                    openingHand.add(champCard)
                }
            }
        }

        val champSpecificManaBonus = relics.sumOf { relic ->
            when (relic.id) {
                "R0098" -> if (loadout.championId == "champ_lux") 1 else 0
                "R0103" -> if (loadout.championId == "champ_yasuo") 1 else 0
                else -> 0
            }
        }
        val startingMana = if (adventure.isSandbox) {
            10
        } else if (loadout.starLevel >= 5) {
            3
        } else {
            (1 +
                loadout.startingManaBonus +
                relics.sumOf { it.startingManaBonus } +
                champSpecificManaBonus).coerceIn(1, 3)
        }

        val startingSpellMana = if (adventure.isSandbox) 3 else PowerResolver.startingSpellMana(powers)
        val celestialStartMana = if (adventure.mutators.any { it.id == "mut_celestial_might" }) 4 else 1
        val enemyStartMana = maxOf(1, node.enemyStartingMana, celestialStartMana).coerceIn(1, 10)

        val copiesPerCard = node.enemyDeckCopiesPerCard.coerceAtLeast(1)
        val enemyDeckList = node.enemyDeckCardIds
            .flatMap { id -> CardCatalog.findCardOrNull(id)?.let { tmpl -> List(copiesPerCard) { tmpl } }.orEmpty() }
            .shuffled(activeRng)
        val hasFiniteDeck = enemyDeckList.isNotEmpty()
        val enemyPool = node.enemyDeckCardIds.mapNotNull { id ->
            CardCatalog.findCardOrNull(id) ?: run { CardCatalog.getCard(id); null }
        }.ifEmpty { listOf(CardCatalog.getCard("card_cithria")) }
        val openingEnemyHand = if (hasFiniteDeck) {
            enemyDeckList.take(4)
        } else {
            List(4) { enemyPool.random(activeRng) }
        }
        val remainingEnemyDeck = if (hasFiniteDeck) enemyDeckList.drop(4) else emptyList()

        val initialLog = mutableListOf(
            "Chạm trán: ${node.title} vs ${node.enemyName}",
            "Năng Lượng Khởi Điểm: Bạn $startingMana | Địch $enemyStartMana"
        )
        if (adventure.mutators.any { it.id == "mut_celestial_might" }) {
            initialLog.add("Hiệu Ứng [Hiểm Họa Vũ Trụ]: Địch khởi đầu với $enemyStartMana Năng Lượng!")
        }
        if (node.enemyPowerTitle.isNotBlank()) {
            initialLog.add("Sức Mạnh Địch [${node.enemyPowerTitle}]: ${node.enemyPowerDescription}")
        }

        val enemyPowerKey = canonicalEnemyPowerKey(node.enemyPowerTitle)
        val effectiveEnemyMaxHp = node.enemyMaxHp + (if (enemyPowerKey == "STONE_WARD") 5 else 0)

        val deckRegions = orderedDeck.flatMap { it.template.allRegions }.toSet()
        var state = CombatState(
            encounterNode = node,
            adventure = adventure,
            championId = loadout.championId,
            starLevel = loadout.starLevel,
            equippedRelics = relics,
            activePowers = powers,
            mutators = adventure.mutators,
            unlockedConstellationNodes = loadout.unlockedConstellationNodes.toSet(),
            round = 1,
            playerNexusHp = runState.currentNexusHp,
            playerMaxHp = runState.maxNexusHp,
            enemyNexusHp = effectiveEnemyMaxHp,
            enemyMaxHp = effectiveEnemyMaxHp,
            playerMana = startingMana,
            playerMaxMana = startingMana,
            playerSpellMana = startingSpellMana,
            enemyMana = enemyStartMana,
            enemyMaxMana = enemyStartMana,
            enemySpellMana = 0,
            playerHasAttackToken = true,
            enemyHasAttackToken = false,
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.PLAYER,
            consecutivePasses = 0,
            playerHand = openingHand,
            playerDrawPile = remainingDeck,
            enemyHand = openingEnemyHand,
            enemyDrawPool = enemyPool,
            enemyDrawPile = remainingEnemyDeck,
            hasFiniteEnemyDeck = hasFiniteDeck,
            startingDeckSize = orderedDeck.size,
            deckRegions = deckRegions,
            combatLog = initialLog,
            rngSeed = rngSeed,
            rngCounter = if (rngSeed != null) 1 else 0
        )

        when (enemyPowerKey) {
            "FIORA_SHOWDOWN" -> {
                val startLogs = state.combatLog.toMutableList()
                state = SpellResolver.summonEnemyUnitFromPool(state, CardCatalog.getCard("card_fiora"), spendMana = 0, logs = startLogs, rng = activeRng)
                state = state.copy(combatLog = startLogs.takeLast(16))
            }
            "UNDYING_LEGION" -> {
                val startLogs = state.combatLog.toMutableList()
                state = SpellResolver.summonEnemyUnitFromPool(state, CardCatalog.getCard("card_soul_shepherd"), spendMana = 0, logs = startLogs, rng = activeRng)
                state = state.copy(combatLog = startLogs.takeLast(16))
            }
            "VIEGO_DOMINION" -> {
                val startLogs = state.combatLog.toMutableList()
                state = SpellResolver.summonEnemyUnitFromPool(state, CardCatalog.getCard("card_viego"), spendMana = 0, logs = startLogs, rng = activeRng)
                state = state.copy(combatLog = startLogs.takeLast(16))
            }
            "BARON_ABYSS" -> {
                val startLogs = state.combatLog.toMutableList()
                state = SpellResolver.summonEnemyUnitFromPool(state, CardCatalog.getCard("card_baron_nashor"), spendMana = 0, logs = startLogs, rng = activeRng)
                state = state.copy(combatLog = startLogs.takeLast(16))
            }
        }

        state = applyRoundStartHooks(state, isGameStart = true, rng = activeRng)
        state = refreshStarGemBoardAura(state)
        return syncChampionSpellsInHand(state)
    }

    fun applyRoundStartHooks(
        state: CombatState,
        isGameStart: Boolean,
        rng: Random = Random.Default
    ): CombatState {
        var s = state
        val activeRng = CombatEngine.resolveRng(s, rng)
        val logs = s.combatLog.toMutableList()

        if (s.mutators.any { it.id == "mut_spirit_breeze" }) {
            s = s.copy(
                playerSpellMana = minOf(3, s.playerSpellMana + 1),
                enemySpellMana = minOf(3, s.enemySpellMana + 1)
            )
        }

        if (s.encounterNode.type == NodeType.FINAL_BOSS &&
            s.mutators.any { it.id == "mut_nightmare_curse" } &&
            s.playerHand.size < 10 &&
            (isGameStart || (s.round % 2 == 0 && canonicalEnemyPowerKey(s.encounterNode.enemyPowerTitle) != "STAR_FORGER"))
        ) {
            s = s.copy(
                playerHand = s.playerHand + createHandInstance(
                    CardCatalog.getCard("card_curse_suppression"),
                    isCreated = false
                )
            )
            logs.add("Dư Âm Ác Mộng yểm Lời Nguyền Áp Chế lên tay bạn!")
        }

        s = PowerResolver.onRoundStart(s, isGameStart = isGameStart, logs = logs, rng = activeRng)

        val observatoryCount = s.playerBoard.count { it.template.id == "card_hextech_observatory" && !it.isSilenced }
        if (observatoryCount > 0 && s.playerHasAttackToken) {
            repeat(observatoryCount) { s = drawPlayerCard(s, activeRng) }
            logs.add("Đài Quan Sát Hextech rút $observatoryCount lá bài!")
        }

        s = s.copy(isEnlightened = s.playerMana >= 10)

        when (s.championId) {
            "champ_jinx" -> {
                if (isGameStart && s.starLevel >= 2 && s.playerHand.size < 10) {
                    val rocket = createHandInstance(CardCatalog.getCard("card_mystic_shot"), isFleeting = true)
                    s = s.copy(playerHand = s.playerHand + rocket)
                    logs.add("Jinx 2★ tạo Phát Bắn Thần Bí Chóng Tàn.")
                }
            }
            "champ_yasuo" -> {
                val debuffEnemies = CombatResolutionEngine.getConstellationTargets(
                    s,
                    CombatEngine.ConstellationEffectPolarity.DEBUFF
                )
                if (s.starLevel >= 1 && debuffEnemies.isNotEmpty()) {
                    val target = if (s.starLevel >= 3) {
                        debuffEnemies.maxByOrNull { it.effectivePower }
                    } else {
                        debuffEnemies.minByOrNull { it.effectivePower }
                    }
                    if (target != null) {
                        s = CombatResolutionEngine.stunEnemyUnit(s, target.instanceId, logs)
                    }
                }
                if (s.starLevel >= 3 && s.playerHand.size < 10) {
                    val tempest = createHandInstance(CardCatalog.getCard("card_steel_tempest"), isFleeting = true)
                    s = s.copy(playerHand = s.playerHand + tempest)
                }
            }
            "champ_garen" -> {
                if (s.starLevel >= 6 || s.playerBoard.any { it.template.id == "card_garen" && it.isLeveledUp && !it.isSilenced }) {
                    s = s.copy(playerHasAttackToken = true)
                    if (!isGameStart && s.playerBoard.any { it.template.id == "card_garen" && it.isLeveledUp && !it.isSilenced }) {
                        logs.add("Garen Thăng Cấp kích hoạt Tập Hợp!")
                    }
                }
            }
            "champ_ashe" -> {
                val debuffEnemies = CombatResolutionEngine.getConstellationTargets(
                    s,
                    CombatEngine.ConstellationEffectPolarity.DEBUFF
                )
                if (s.starLevel >= 1 && debuffEnemies.isNotEmpty()) {
                    if (s.starLevel >= 6) {
                        debuffEnemies.forEach { enemy ->
                            s = CombatResolutionEngine.frostbiteUnit(
                                state = s,
                                unitId = enemy.instanceId,
                                isEnemy = true,
                                isSpell = false,
                                fromAllyEffect = false,
                                logs = logs
                            )
                        }
                        logs.add("Ashe 6★ Đóng Băng TẤT CẢ kẻ địch!")
                    } else {
                        val strongest = debuffEnemies.filter { !it.isFrostbitten }.maxByOrNull { it.effectivePower }
                            ?: debuffEnemies.maxByOrNull { it.effectivePower }
                        if (strongest != null) {
                            s = CombatResolutionEngine.frostbiteUnit(
                                state = s,
                                unitId = strongest.instanceId,
                                isEnemy = true,
                                isSpell = false,
                                fromAllyEffect = false,
                                logs = logs
                            )
                            logs.add("Sức Mạnh Sao Ashe Đóng Băng ${strongest.template.name}.")
                        }
                    }
                }
                if (s.starLevel >= 3) {
                    s.playerBoard.filter { it.template.type != CardType.LANDMARK }.maxByOrNull { it.effectivePower }?.let { topAlly ->
                        s = s.copy(playerBoard = s.playerBoard.map {
                            if (it.instanceId == topAlly.instanceId) {
                                it.copy(power = it.power + 2, health = it.health + 2, maxHealth = it.maxHealth + 2)
                            } else it
                        })
                        logs.add("Ashe 3★ ban +2|+2 cho ${topAlly.template.name}!")
                    }
                }
            }
            "champ_anivia" -> {
                if (isGameStart && s.starLevel >= 2) {
                    val bonusTotal = s.championMilestoneManaBonus
                    logs.add("Anivia ${s.starLevel}★ kích hoạt +$bonusTotal Mana Thường khởi đầu mỗi lượt.")
                }
            }
            "champ_tryndamere" -> {
                if (isGameStart && s.starLevel >= 2) {
                    val bonusTotal = s.championMilestoneManaBonus
                    logs.add("Tryndamere ${s.starLevel}★ kích hoạt +$bonusTotal Mana Thường khởi đầu mỗi lượt.")
                }
                if (s.starLevel >= 3 || (s.starLevel >= 1 && s.playerHasAttackToken)) {
                    val existingIdx = s.playerHand.indexOfFirst { it.template.id == "card_call_to_arms" }
                    if (existingIdx >= 0) {
                        s = s.copy(playerHand = s.playerHand.mapIndexed { idx, c ->
                            if (idx == existingIdx) {
                                val nextCost = maxOf(0, c.effectiveCost - 2)
                                val delta = nextCost - c.effectiveCost
                                c.copy(
                                    effectiveCost = nextCost,
                                    modifierNotes = if (delta != 0) c.modifierNotes + com.example.model.CardModifierEntry(
                                        source = "Pow Tryndamere (Lời Thề Chiến Tướng)",
                                        costDelta = delta
                                    ) else c.modifierNotes
                                )
                            } else c
                        })
                        logs.add("Lời Thề Chiến Tướng: Giảm 2 tiêu hao cho Lệnh Nhập Ngũ trên tay!")
                    } else if (s.playerHand.size < 10) {
                        s = s.copy(playerHand = s.playerHand + createHandInstance(CardCatalog.getCard("card_call_to_arms"), isCreated = true))
                        logs.add("Lời Thề Chiến Tướng: Tạo 1 lá Lệnh Nhập Ngũ trên tay!")
                    }
                }
            }
            "champ_tahm_kench" -> {
                if (isGameStart && s.starLevel >= 2) {
                    val bonusTotal = s.championMilestoneManaBonus
                    logs.add("Tahm Kench ${s.starLevel}★ kích hoạt +$bonusTotal Mana Thường khởi đầu mỗi lượt.")
                }
                if (s.starLevel >= 4) {
                    s = s.copy(playerSpellMana = 3)
                    logs.add("Phép Thuật (4★): Hồi đầy Năng Lượng Phép!")
                }
            }
            "champ_lissandra" -> {
                if (isGameStart && s.starLevel >= 2) {
                    val bonusTotal = s.championMilestoneManaBonus
                    logs.add("Lissandra ${s.starLevel}★ kích hoạt +$bonusTotal Mana Thường khởi đầu mỗi lượt.")
                }
                if (isGameStart && s.starLevel >= 1) {
                    val thrallCount = if (s.starLevel >= 3) 2 else 1
                    val thrallTmpl = CardCatalog.findCardOrNull("card_tuy_tung_dong_bang")
                    if (thrallTmpl != null) {
                        var summonedCount = 0
                        repeat(thrallCount) {
                            if (s.playerBoard.size < 6) {
                                s = SpellResolver.summonPlayerUnit(
                                    s,
                                    createHandInstance(thrallTmpl, isCreated = true),
                                    logs,
                                    rng = activeRng
                                ).first
                                summonedCount++
                            }
                        }
                        if (summonedCount > 0) {
                            logs.add(
                                if (thrallCount >= 2) {
                                    "Băng Hồn Thức Tỉnh II (3★): Triệu hồi $summonedCount lá Tùy Tùng Đóng Băng!"
                                } else {
                                    "Băng Hồn Thức Tỉnh I (1★): Triệu hồi $summonedCount lá Tùy Tùng Đóng Băng!"
                                }
                            )
                        }
                    }
                }
                if (!isGameStart && s.round == 5 && s.starLevel >= 6 && s.playerHand.size < 10) {
                    val watcher = createHandInstance(
                        CardCatalog.getCard("card_than_ve_diet_vong"),
                        isCreated = true
                    )
                    s = s.copy(playerHand = s.playerHand + watcher)
                    logs.add("Quyền Năng Băng Tộc (6★ - Vòng 5): Tạo 1 lá Thần Vệ Diệt Vong lên tay!")
                }
                if (!isGameStart && s.round >= 5 && s.starLevel >= 6) {
                    val completedLandmarks = mutableListOf<UnitOnBoard>()
                    val advancedBoard = mutableListOf<UnitOnBoard>()
                    var advancedAny = false
                    s.playerBoard.forEach { u ->
                        if (u.template.type == CardType.LANDMARK && u.countdownRemaining > 0) {
                            advancedAny = true
                            val rem = u.countdownRemaining - 2
                            if (rem <= 0) {
                                completedLandmarks.add(u)
                            } else {
                                advancedBoard.add(u.copy(countdownRemaining = rem))
                            }
                        } else {
                            advancedBoard.add(u)
                        }
                    }
                    if (advancedAny) {
                        s = s.copy(playerBoard = advancedBoard)
                        completedLandmarks.forEach { lm ->
                            s = SpellResolver.completeCountdownLandmark(s, lm, logs)
                        }
                        logs.add("Quyền Năng Băng Tộc (6★ - Vòng ${s.round}): Đẩy nhanh các Địa Danh đồng minh trên sân 2 vòng!")
                    }
                }
                if (s.starLevel >= 2) {
                    val existingIdx = s.playerHand.indexOfFirst {
                        it.template.id == "card_manh_bang" && s.effectivePlayCost(it) > 0
                    }.takeIf { it >= 0 } ?: s.playerHand.indexOfFirst { it.template.id == "card_manh_bang" }
                    if (existingIdx >= 0) {
                        s = s.copy(playerHand = s.playerHand.mapIndexed { idx, c ->
                            if (idx == existingIdx) {
                                val nextCost = maxOf(0, c.effectiveCost - 1)
                                val delta = nextCost - c.effectiveCost
                                c.copy(
                                    effectiveCost = nextCost,
                                    modifierNotes = if (delta != 0) c.modifierNotes + com.example.model.CardModifierEntry(
                                        source = "Pow 2★ Lissandra (Lãnh Chúa Băng Giá)",
                                        costDelta = delta
                                    ) else c.modifierNotes
                                )
                            } else c
                        })
                        logs.add("Lãnh Chúa Băng Giá (2★): Giảm 1 tiêu hao cho Mảnh Băng trên tay!")
                    } else if (s.playerHand.size < 10) {
                        s = s.copy(
                            playerHand = s.playerHand + createHandInstance(
                                CardCatalog.getCard("card_manh_bang"),
                                isCreated = true
                            )
                        )
                        logs.add("Lãnh Chúa Băng Giá (2★): Tạo 1 lá Mảnh Băng lên tay!")
                    }
                }
            }
            "champ_vladimir" -> {
                if (isGameStart && s.starLevel >= 2) {
                    val bonusTotal = s.championMilestoneManaBonus
                    logs.add("Vladimir ${s.starLevel}★ kích hoạt +$bonusTotal Mana Thường khởi đầu mỗi lượt.")
                }
                if (s.unlockedConstellationNodes.contains("vlad_bonus_star_3")) {
                    val healedHp = minOf(s.playerMaxHp, s.playerNexusHp + 2)
                    val actualHeal = healedHp - s.playerNexusHp
                    if (actualHeal > 0) {
                        s = s.copy(playerNexusHp = healedHp)
                        logs.add("Huyết Mạch Tái Sinh (Sao Bổ Trợ): Hồi +$actualHeal Máu cho Nhà Chính!")
                    }
                }
                if (s.starLevel >= 2 &&
                    s.playerHand.none { it.template.id == "card_huyet_thuat" } &&
                    s.playerHand.size < 10
                ) {
                    s = s.copy(
                        playerHand = s.playerHand + createHandInstance(
                            CardCatalog.getCard("card_huyet_thuat"),
                            isCreated = true
                        )
                    )
                    logs.add("Huyết Thuật (2★): Tạo 1 lá Huyết Thuật trên tay!")
                }
            }
            "champ_zed" -> {
                if (isGameStart && s.starLevel >= 2) {
                    val bonusTotal = s.championMilestoneManaBonus
                    logs.add("Zed ${s.starLevel}★ kích hoạt +$bonusTotal Mana Thường khởi đầu mỗi lượt.")
                }
                if (s.starLevel >= 4) {
                    val existingIdx = s.playerHand.indexOfFirst {
                        it.template.id == "card_qua_khu_den_toi" && s.effectivePlayCost(it) > 0
                    }.takeIf { it >= 0 } ?: s.playerHand.indexOfFirst { it.template.id == "card_qua_khu_den_toi" }
                    if (existingIdx >= 0) {
                        s = s.copy(playerHand = s.playerHand.mapIndexed { idx, c ->
                            if (idx == existingIdx) {
                                val nextCost = maxOf(0, c.effectiveCost - 1)
                                val delta = nextCost - c.effectiveCost
                                c.copy(
                                    effectiveCost = nextCost,
                                    modifierNotes = if (delta != 0) c.modifierNotes + com.example.model.CardModifierEntry(
                                        source = "Pow 4★ Zed (Quá Khứ Đen Tối)",
                                        costDelta = delta
                                    ) else c.modifierNotes
                                )
                            } else c
                        })
                        logs.add("Quá Khứ Đen Tối (4★): Giảm 1 tiêu hao cho Quá Khứ Đen Tối trên tay!")
                    } else if (s.playerHand.size < 10) {
                        s = s.copy(
                            playerHand = s.playerHand + createHandInstance(
                                CardCatalog.getCard("card_qua_khu_den_toi"),
                                isCreated = true
                            )
                        )
                        logs.add("Quá Khứ Đen Tối (4★): Tạo 1 lá Quá Khứ Đen Tối lên tay!")
                    }
                }
            }
            "champ_xin_zhao" -> {
                if (isGameStart && s.starLevel >= 2) {
                    val bonusTotal = s.championMilestoneManaBonus
                    logs.add("Xin Zhao ${s.starLevel}★ kích hoạt +$bonusTotal Mana Thường khởi đầu mỗi lượt.")
                }
                if (isGameStart && s.starLevel >= 3 && !s.xinZhaoSpearCreated) {
                    if (s.playerHand.size < 10) {
                        s = s.copy(
                            playerHand = s.playerHand + createHandInstance(
                                CardCatalog.getCard("card_truong_thuong_dung_cam"),
                                isCreated = true
                            ),
                            xinZhaoSpearCreated = true
                        )
                        logs.add("Mũi Giáo Tiên Phong II (3★): Tạo 1 lá Trường Thương Dũng Cảm trên tay!")
                    }
                }
            }
            "champ_reksai" -> {
                if (isGameStart && s.starLevel >= 2) {
                    val bonusTotal = s.championMilestoneManaBonus
                    logs.add("Rek'Sai ${s.starLevel}★ kích hoạt +$bonusTotal Mana Thường khởi đầu mỗi lượt.")
                }
                if (!isGameStart && s.reksai3StarPendingUnitIds.isNotEmpty()) {
                    val pendingIds = s.reksai3StarPendingUnitIds
                    val evolvedNames = mutableListOf<String>()
                    s = s.copy(
                        playerBoard = s.playerBoard.map { u ->
                            if (u.instanceId in pendingIds && !u.isSilenced) {
                                evolvedNames += u.template.name
                                u.copy(
                                    keywords = u.keywords + setOf(
                                        Keyword.EVOLVE,
                                        Keyword.BRASH,
                                        Keyword.QUICK_ATTACK
                                    )
                                )
                            } else u
                        },
                        reksai3StarPendingUnitIds = emptySet()
                    )
                    if (evolvedNames.isNotEmpty()) {
                        s = refreshEvolveAndSeenKeywords(s, logs)
                        logs.add("Bầy Đàn Tiến Hóa (3★): ${evolvedNames.joinToString(", ")} sống sót sang vòng mới, nhận Tiến Hóa, Ngạo Mạn và Đột Kích!")
                    }
                }
                if (s.starLevel >= 4 && s.playerHand.size < 10) {
                    s = s.copy(
                        playerHand = s.playerHand + createHandInstance(
                            CardCatalog.getCard("card_ban_nang_tien_doan"),
                            isFleeting = true,
                            isCreated = true
                        )
                    )
                    logs.add("Bản Năng Tiên Đoán (4★): Tạo 1 lá Bản Năng Tiên Đoán Phù Du trên tay!")
                }
                if (s.starLevel >= 6 && s.playerHand.size < 10) {
                    s = s.copy(
                        playerHand = s.playerHand + createHandInstance(
                            CardCatalog.getCard("card_toc_hanh_hu_khong"),
                            isFleeting = true,
                            isCreated = true
                        )
                    )
                    logs.add("Nữ Hoàng Hư Không (6★): Tạo 1 lá Tốc Hành Hư Không Phù Du trên tay!")
                }
            }
            "champ_mordekaiser" -> {
                if (isGameStart && s.starLevel >= 2) {
                    val bonusTotal = s.championMilestoneManaBonus
                    logs.add("Mordekaiser ${s.starLevel}★ kích hoạt +$bonusTotal Mana Thường khởi đầu mỗi lượt.")
                }
                if (s.starLevel >= 3 || (s.starLevel >= 1 && s.playerHasAttackToken)) {
                    val starTitle = if (s.starLevel >= 3) "Hai Lần Bị Hạ Gục II (3★)" else "Hai Lần Bị Hạ Gục (1★)"
                    val powerSource = if (s.starLevel >= 3) {
                        "Pow 3★ Mordekaiser (Hai Lần Bị Hạ Gục II)"
                    } else {
                        "Pow 1★ Mordekaiser (Hai Lần Bị Hạ Gục)"
                    }
                    val existingIdx = s.playerHand.indexOfFirst {
                        it.template.id == "card_giap_bat_diet" && s.effectivePlayCost(it) > 0
                    }.takeIf { it >= 0 }
                        ?: s.playerHand.indexOfFirst { it.template.id == "card_giap_bat_diet" }
                    if (existingIdx >= 0) {
                        val existing = s.playerHand[existingIdx]
                        val nextCost = maxOf(0, existing.effectiveCost - 1)
                        val delta = nextCost - existing.effectiveCost
                        val updatedCard = existing.copy(
                            effectiveCost = nextCost,
                            modifierNotes = if (delta != 0) {
                                existing.modifierNotes + com.example.model.CardModifierEntry(
                                    source = powerSource,
                                    costDelta = delta
                                )
                            } else existing.modifierNotes
                        )
                        s = s.copy(
                            playerHand = s.playerHand.toMutableList().apply { this[existingIdx] = updatedCard }
                        )
                        logs.add("$starTitle: Đã có Giáp Bất Diệt trên tay — giảm tiêu hao đi 1!")
                    } else if (s.playerHand.size < 10) {
                        val baseGiap = createHandInstance(
                            CardCatalog.getCard("card_giap_bat_diet"),
                            isCreated = true
                        )
                        val discountedGiap = baseGiap.copy(
                            effectiveCost = maxOf(0, baseGiap.effectiveCost - 1),
                            modifierNotes = baseGiap.modifierNotes + com.example.model.CardModifierEntry(
                                source = powerSource,
                                costDelta = -1
                            )
                        )
                        s = s.copy(
                            playerHand = s.playerHand + discountedGiap
                        )
                        logs.add("$starTitle: Tạo 1 lá Giáp Bất Diệt (2 NL) trên tay!")
                    }
                }
                if (s.starLevel >= 4 && s.playerHand.size < 10) {
                    s = s.copy(
                        playerHand = s.playerHand + createHandInstance(
                            CardCatalog.getCard("card_vuong_quoc_tu_vong"),
                            isFleeting = true,
                            isCreated = true
                        )
                    )
                    logs.add("Vương Quốc Tử Vong (4★): Tạo 1 lá Vương Quốc Tử Vong (Tập Trung, Phù Du) trên tay!")
                }
            }
        }

        if (s.championId != "champ_garen" && s.playerBoard.any { it.template.id == "card_garen" && it.isLeveledUp && !it.isSilenced }) {
            s = s.copy(playerHasAttackToken = true)
            logs.add("Garen Thăng Cấp kích hoạt Tập Hợp!")
        }

        if (!isGameStart && s.playerBoard.any { it.template.id == "card_ballistic_bot" && !it.isSilenced } && s.playerHand.size < 10) {
            val ignition = createHandInstance(CardCatalog.getCard("card_ignition"), isFleeting = true)
            s = s.copy(playerHand = s.playerHand + ignition)
            logs.add("Người Máy Đạn Đạo tạo Tia Lửa Chóng Tàn.")
        }

        if (!isGameStart && s.playerBoard.any { it.template.id == "card_tahm_kench" && !it.isSilenced } && s.playerHand.size < 10) {
            val taste = createHandInstance(CardCatalog.getCard("card_acquired_taste"), isFleeting = true, isCreated = true)
            s = s.copy(playerHand = s.playerHand + taste)
            logs.add("Tahm Kench tạo 1 lá Khẩu Vị Lạ Kỳ Phù Du trên tay!")
        }

        if (!isGameStart) {
            val lv2LissCount = s.playerBoard.count { it.template.id == "card_lissandra" && it.isLeveledUp && !it.isSilenced }
            if (lv2LissCount > 0) {
                var createdShards = 0
                repeat(lv2LissCount) {
                    if (s.playerHand.size < 10) {
                        val shard = createHandInstance(
                            CardCatalog.getCard("card_manh_bang"),
                            isFleeting = true,
                            isCreated = true
                        ).copy(effectiveCost = 0)
                        s = s.copy(playerHand = s.playerHand + shard)
                        createdShards++
                    }
                }
                if (createdShards > 0) {
                    logs.add("Lissandra (Lv2) tạo $createdShards lá Mảnh Băng Phù Du 0 tiêu hao trên tay!")
                }
            }
        }

        if (!isGameStart) {
            s.playerBoard.filter { it.template.id == "card_lounging_lizard" && !it.isSilenced }.forEach { lizard ->
                logs.add("Thằn Lằn Lịch Lãm (Đầu Vòng): Tự gây 2 sát thương lên bản thân!")
                s = CombatResolutionEngine.damageUnit(s, lizard.instanceId, isEnemy = false, damage = 2, isSpell = false, fromAllyEffect = true, logs = logs, rng = activeRng)
                if (s.playerBoard.any { it.instanceId == lizard.instanceId }) {
                    s = s.copy(playerMana = minOf(10, s.playerMana + 1))
                    logs.add("Thằn Lằn Lịch Lãm còn sống: Nhận +1 Năng Lượng!")
                }
            }
            s.enemyBoard.filter { it.template.id == "card_lounging_lizard" && !it.isSilenced }.forEach { lizard ->
                s = CombatResolutionEngine.damageUnit(s, lizard.instanceId, isEnemy = true, damage = 2, isSpell = false, fromAllyEffect = true, logs = logs, rng = activeRng)
                if (s.enemyBoard.any { it.instanceId == lizard.instanceId }) {
                    s = s.copy(enemyMana = minOf(10, s.enemyMana + 1))
                }
            }
            val playerCoDienCount = s.playerBoard.count { it.template.id == "card_co_dien" && !it.isSilenced }
            if (playerCoDienCount > 0 && s.playerBeholdsCostAtLeast(8)) {
                val nextMana = minOf(10, s.playerMana + playerCoDienCount)
                val gained = nextMana - s.playerMana
                if (gained > 0) {
                    s = s.copy(playerMana = nextMana)
                    logs.add("Cổ Diện (Chứng Kiến 8+): Nhận thêm +$gained ngọc năng lượng trong vòng này!")
                }
            }
            val enemyCoDienCount = s.enemyBoard.count { it.template.id == "card_co_dien" && !it.isSilenced }
            if (enemyCoDienCount > 0 && s.enemyBeholdsCostAtLeast(8)) {
                val nextMana = minOf(10, s.enemyMana + enemyCoDienCount)
                if (nextMana > s.enemyMana) {
                    s = s.copy(enemyMana = nextMana)
                }
            }
        }

        val crystalCarrierMana = s.playerBoard
            .filter { !it.isSilenced }
            .sumOf { u -> u.attachedItems.sumOf { it.roundStartManaOnBoard } }
        if (crystalCarrierMana > 0) {
            val nextMana = minOf(10, s.playerMana + crystalCarrierMana)
            val gained = nextMana - s.playerMana
            if (gained > 0) {
                s = s.copy(playerMana = nextMana)
                logs.add("Người Mang Pha Lê: Nhận thêm +$gained viên năng lượng trong vòng này!")
            }
        }

        if (isGameStart) {
            val drainCount = s.equippedRelics.count { it.id == "R0104" }
            if (drainCount > 0) {
                val drainAmt = 5 * drainCount
                s = CombatResolutionEngine.dealDamageToEnemyNexus(s, drainAmt, logs)
                val healed = minOf(s.playerMaxHp, s.playerNexusHp + drainAmt)
                s = s.copy(playerNexusHp = healed)
                logs.add("Swain's Raven Army hút $drainAmt Máu từ Nhà Chính địch!")
            }
        }

        val equippedChampCardIdForRound = CardCatalog.findChampionOrNull(s.championId)?.cardId
        val hasEquippedChampOnBoard = if (equippedChampCardIdForRound != null) {
            s.playerBoard.any { it.template.id == equippedChampCardIdForRound && !it.isSilenced }
        } else {
            s.playerBoard.any { it.template.isChampion && !it.isSilenced }
        }
        if (hasEquippedChampOnBoard && s.equippedRelics.any { it.refillSpellManaRoundStart }) {
            val prevSpellMana = s.playerSpellMana
            s = s.copy(playerSpellMana = 3)
            if (prevSpellMana < 3) {
                logs.add("Quyền Trượng Thiên Thần hồi đầy năng lượng bài phép!")
            }
        }

        if (!isGameStart && s.equippedRelics.any { it.id == "R0014" } && s.playerHand.size < 10) {
            val beforeSize = s.playerHand.size
            s = drawPlayerCard(s, activeRng)
            if (s.playerHand.size > beforeSize) {
                val drawn = s.playerHand.last().copy(isFleeting = true)
                s = s.copy(playerHand = s.playerHand.dropLast(1) + drawn)
                logs.add("The Gravedigger's Spade rút 1 lá Phù Du.")
            }
        }

        if (s.playerHasAttackToken && s.equippedRelics.any { it.id == "R0164" } && s.playerBoard.isNotEmpty()) {
            val candidate = s.playerBoard.filter { it.template.type != CardType.LANDMARK && !it.keywords.contains(Keyword.SCOUT) }.randomOrNull(activeRng)
            if (candidate != null) {
                s = s.copy(playerBoard = s.playerBoard.map { u ->
                    if (u.instanceId == candidate.instanceId) u.copy(keywords = u.keywords + Keyword.SCOUT) else u
                })
                logs.add("Ranger's Command ban Trinh Sát cho ${candidate.template.name}.")
            }
        }

        if (!isGameStart &&
            s.playerBoard.any { it.template.isChampion } &&
            s.equippedRelics.any { it.id == "R0138" } &&
            s.enemyBoard.any { it.template.type != CardType.LANDMARK && it.health > 1 }
        ) {
            val victim = s.enemyBoard.filter { it.template.type != CardType.LANDMARK && it.health > 1 }.random(activeRng)
            val stolen = minOf(3, victim.health - 1)
            val champ = s.playerBoard.firstOrNull { it.template.isChampion }
            if (stolen > 0 && champ != null) {
                s = s.copy(
                    enemyBoard = s.enemyBoard.map { if (it.instanceId == victim.instanceId) it.copy(health = it.health - stolen) else it },
                    playerBoard = s.playerBoard.map {
                        if (it.instanceId == champ.instanceId) it.copy(health = it.health + stolen, maxHealth = it.maxHealth + stolen) else it
                    }
                )
                logs.add("Siphoned Sorrow hút $stolen Máu từ ${victim.template.name}!")
            }
        }

        val counterplanCount = s.equippedRelics.count { it.createChampionSpellRoundStart }
        if (!isGameStart && counterplanCount > 0) {
            val equippedChampCardId = CardCatalog.findChampionOrNull(s.championId)?.cardId
            val champUnitOnBoard = if (equippedChampCardId != null) {
                s.playerBoard.find { it.template.id == equippedChampCardId }
            } else {
                s.playerBoard.firstOrNull { it.template.isChampion }
            }
            if (champUnitOnBoard != null) {
                val champTmpl = CardCatalog.findCardOrNull(champUnitOnBoard.template.id) ?: champUnitOnBoard.template
                var createdCount = 0
                repeat(counterplanCount) {
                    if (s.playerHand.size < 10) {
                        s = s.copy(
                            playerHand = s.playerHand + createHandInstance(
                                template = champTmpl,
                                isFleeting = true,
                                isCreated = true
                            )
                        )
                        createdCount++
                    }
                }
                if (createdCount > 0) {
                    logs.add("Kế Đối Phó Của Đại Tướng tạo $createdCount bản sao Phù Du của ${champTmpl.name} trên tay!")
                }
            }
        }
        val arcaneCometCount = s.equippedRelics.count { it.id == "R0004" }
        if (!isGameStart && arcaneCometCount > 0 && hasEquippedChampOnBoard) {
            CardCatalog.findCardOrNull("card_falling_comet")?.let { cometTmpl ->
                var createdCount = 0
                repeat(arcaneCometCount) {
                    if (s.playerHand.size < 10) {
                        s = s.copy(
                            playerHand = s.playerHand + createHandInstance(
                                template = cometTmpl,
                                isFleeting = true,
                                isCreated = true
                            )
                        )
                        createdCount++
                    }
                }
                if (createdCount > 0) {
                    logs.add("Thiên Thạch Bí Ẩn tạo $createdCount lá ${cometTmpl.name} Phù Du trên tay!")
                }
            }
        }

        if (!isGameStart) {
            when (canonicalEnemyPowerKey(s.encounterNode.enemyPowerTitle)) {
                "FOR_DEMACIA" -> {
                    if (s.round % 2 == 0 && s.enemyBoard.any { it.template.type != CardType.LANDMARK }) {
                        s = s.copy(enemyBoard = s.enemyBoard.map {
                            if (it.template.type != CardType.LANDMARK) {
                                it.copy(power = it.power + 1, health = it.health + 1, maxHealth = it.maxHealth + 1)
                            } else it
                        })
                        logs.add("Vì Demacia! Quân địch nhận +1|+1.")
                    }
                }
                "TEMPEST_TRAINING" -> {
                    if (s.round % 2 == 0) {
                        s.playerBoard.filter { it.template.type != CardType.LANDMARK }.minByOrNull { it.effectivePower }?.let { weakest ->
                            s = s.copy(playerBoard = s.playerBoard.map {
                                if (it.instanceId == weakest.instanceId) {
                                    it.copy(isStunned = true, keywords = it.keywords + Keyword.STUN)
                                } else it
                            })
                            logs.add("Huấn Luyện Cuồng Phong làm Choáng ${weakest.template.name} của bạn!")
                        }
                    }
                }
                "PRISMATIC_SHIELD" -> {
                    val topEnemy = s.enemyBoard.filter { it.template.type != CardType.LANDMARK }.maxByOrNull { it.effectivePower }
                    if (topEnemy != null) {
                        s = s.copy(enemyBoard = s.enemyBoard.map {
                            if (it.instanceId == topEnemy.instanceId) it.copy(hasBarrier = true) else it
                        })
                        logs.add("Lux Trùm Phụ ban Lá Chắn cho ${topEnemy.template.name}.")
                    }
                }
                "ROCKET_BARRAGE" -> {
                    s = CombatResolutionEngine.dealDamageToPlayerNexus(s, 1, logs)
                }
                "ENDLESS_WINTER" -> {
                    val topAlly = s.playerBoard.filter { it.template.type != CardType.LANDMARK }.maxByOrNull { it.effectivePower }
                    if (topAlly != null) {
                        s = CombatResolutionEngine.frostbiteUnit(
                            state = s,
                            unitId = topAlly.instanceId,
                            isEnemy = false,
                            isSpell = false,
                            fromAllyEffect = false,
                            logs = logs
                        )
                        logs.add("Ashe Trùm Phụ Đóng Băng ${topAlly.template.name}!")
                    }
                }
                "STAR_FORGER" -> {
                    s = s.copy(enemyBoard = s.enemyBoard.map {
                        if (it.template.type != CardType.LANDMARK) {
                            it.copy(power = it.power + 1, health = it.health + 1, maxHealth = it.maxHealth + 1)
                        } else it
                    })
                    if (s.round % 2 == 0 && s.playerHand.size < 10) {
                        s = s.copy(
                            playerHand = s.playerHand + createHandInstance(
                                CardCatalog.getCard("card_curse_suppression"),
                                isCreated = false
                            )
                        )
                        logs.add("Aurelion Sol yểm Lời Nguyền Áp Chế lên tay bạn!")
                    }
                }
                "VIEGO_DOMINION" -> {
                    s.playerStrongestFollowerDiedLastRound?.let { deadFollower ->
                        if (s.enemyBoard.size < 6) {
                            s = SpellResolver.summonEnemyUnitFromPool(
                                state = s,
                                chosen = deadFollower.template,
                                spendMana = 0,
                                logs = logs,
                                forceEphemeral = true
                            )
                            logs.add("Hoàng Đế Thống Trị triệu hồi bản sao Cảm Tử của ${deadFollower.template.name}!")
                        }
                    }
                    s = s.copy(playerStrongestFollowerDiedLastRound = null)
                }
                "CREEPING_WEB" -> {
                    val hasSpider = s.enemyBoard.any { it.template.id in spiderCardIds }
                    if (!hasSpider && s.enemyBoard.size < 6) {
                        s = SpellResolver.summonEnemyUnitFromPool(
                            state = s,
                            chosen = CardCatalog.getCard("card_spiderling"),
                            spendMana = 0,
                            logs = logs,
                            rng = activeRng
                        )
                        logs.add("Lưới Nhện Rình Rập triệu hồi 1 Nhện (1|1)!")
                    }
                }
            }

            if (s.mutators.any { it.id == "mut_shadow_mist" } && s.enemyHasAttackToken) {
                s = s.copy(
                    enemyMistStatBonus = s.enemyMistStatBonus + 1,
                    enemyBoard = s.enemyBoard.map { u ->
                        if (u.template.id == "card_encroaching_mist") {
                            u.copy(power = u.power + 1, health = u.health + 1, maxHealth = u.maxHealth + 1)
                        } else u
                    }
                )
                logs.add("Sương Biến Ảo ban +1|+1 cho mọi Màn Sương Xâm Chiếm ở mọi nơi!")
                if (s.enemyBoard.size < 6) {
                    s = SpellResolver.summonEnemyUnitFromPool(
                        state = s,
                        chosen = CardCatalog.getCard("card_encroaching_mist"),
                        spendMana = 0,
                        logs = logs
                    )
                }
            }

            if (s.enemyBoard.any { it.template.id == "card_viego" && it.isLeveledUp && !it.isSilenced }) {
                val strongestTarget = s.playerBoard
                    .filter { it.template.type != CardType.LANDMARK && !isBaronNashorCardId(it.template.id) }
                    .maxWithOrNull(compareBy<UnitOnBoard> { it.effectivePower }.thenBy { it.health }.thenBy { it.template.cost })
                if (strongestTarget != null) {
                    if (strongestTarget.template.isChampion) {
                        s = CombatResolutionEngine.removeUnit(s, strongestTarget.instanceId, isEnemy = false, logs = logs, slainByPlayer = false)
                        logs.add("Viego (Lv2) tiêu diệt Anh Hùng ${strongestTarget.template.name}!")
                    } else if (s.enemyBoard.size < 6) {
                        val stolen = strongestTarget.copy(ownerIsPlayer = false)
                        s = s.copy(
                            playerBoard = s.playerBoard.filterNot { it.instanceId == strongestTarget.instanceId },
                            enemyBoard = s.enemyBoard + stolen,
                            tempPossessedReturns = s.tempPossessedReturns - strongestTarget.instanceId
                        )
                        s = CombatResolutionEngine.cleanCombatUnitReferences(s, strongestTarget.instanceId)
                        logs.add("Viego (Lv2) biến ${strongestTarget.template.name} thành quân của bản thân vĩnh viễn!")
                    }
                }
            }
            if (s.playerBoard.any { it.template.id == "card_viego" && it.isLeveledUp && !it.isSilenced }) {
                val strongestTarget = s.enemyBoard
                    .filter { it.template.type != CardType.LANDMARK && !isBaronNashorCardId(it.template.id) }
                    .maxWithOrNull(compareBy<UnitOnBoard> { it.effectivePower }.thenBy { it.health }.thenBy { it.template.cost })
                if (strongestTarget != null) {
                    if (strongestTarget.template.isChampion) {
                        s = CombatResolutionEngine.removeUnit(s, strongestTarget.instanceId, isEnemy = true, logs = logs)
                        logs.add("Viego (Lv2) của bạn tiêu diệt Anh Hùng ${strongestTarget.template.name}!")
                    } else if (s.playerBoard.size < 6) {
                        val stolen = strongestTarget.copy(ownerIsPlayer = true)
                        s = s.copy(
                            enemyBoard = s.enemyBoard.filterNot { it.instanceId == strongestTarget.instanceId },
                            playerBoard = s.playerBoard + stolen,
                            tempPossessedReturns = s.tempPossessedReturns - strongestTarget.instanceId
                        )
                        s = CombatResolutionEngine.cleanCombatUnitReferences(s, strongestTarget.instanceId)
                        logs.add("Viego (Lv2) của bạn chiếm vĩnh viễn ${strongestTarget.template.name}!")
                    }
                }
            }

            if (s.enemyBoard.any { it.template.id == "card_viktor" && !it.isSilenced }) {
                s = addEnemyCreatedCardToHand(s, CardCatalog.getCard("card_hex_core_upgrade"), logs)
            }

            val enemyHydraCount = s.enemyBoard.count { it.template.id == "card_invasive_hydravine" && !it.isSilenced }
            repeat(enemyHydraCount) {
                if (s.enemyBoard.size < 6) {
                    s = SpellResolver.summonEnemyUnitFromPool(s, CardCatalog.getCard("card_encroaching_mist"), spendMana = 0, logs = logs)
                }
            }
            val playerHydraCount = s.playerBoard.count { it.template.id == "card_invasive_hydravine" && !it.isSilenced }
            repeat(playerHydraCount) {
                if (s.playerBoard.size < 6) {
                    s = SpellResolver.summonPlayerUnit(s, createHandInstance(CardCatalog.getCard("card_encroaching_mist")), logs).first
                }
            }
        }

        if (!isGameStart) {
            val completedLandmarks = mutableListOf<UnitOnBoard>()
            val tickedBoard = mutableListOf<UnitOnBoard>()
            s.playerBoard.forEach { u ->
                if (u.template.type == CardType.LANDMARK && u.countdownRemaining > 0) {
                    val rem = u.countdownRemaining - 1
                    if (rem <= 0) {
                        completedLandmarks.add(u)
                    } else {
                        tickedBoard.add(u.copy(countdownRemaining = rem))
                    }
                } else {
                    tickedBoard.add(u)
                }
            }
            s = s.copy(playerBoard = tickedBoard)
            completedLandmarks.forEach { lm ->
                s = SpellResolver.completeCountdownLandmark(s, lm, logs)
            }
            val completedEnemyLandmarks = mutableListOf<UnitOnBoard>()
            val tickedEnemyBoard = mutableListOf<UnitOnBoard>()
            s.enemyBoard.forEach { u ->
                if (u.template.type == CardType.LANDMARK && u.countdownRemaining > 0) {
                    val rem = u.countdownRemaining - 1
                    if (rem <= 0) {
                        completedEnemyLandmarks.add(u)
                    } else {
                        tickedEnemyBoard.add(u.copy(countdownRemaining = rem))
                    }
                } else {
                    tickedEnemyBoard.add(u)
                }
            }
            s = s.copy(enemyBoard = tickedEnemyBoard)
            completedEnemyLandmarks.forEach { lm ->
                s = SpellResolver.completeCountdownLandmark(s, lm, logs)
            }
        }
        if (!isGameStart) {
            if (s.pendingPlayerMinionsNextRound > 0) {
                val minionTmpl = CardCatalog.getCard("card_linh_xu")
                var createdMinions = 0
                repeat(s.pendingPlayerMinionsNextRound) {
                    if (s.playerHand.size < 10) {
                        s = s.copy(playerHand = s.playerHand + createHandInstance(minionTmpl, isCreated = true, rng = activeRng))
                        createdMinions++
                    }
                }
                if (createdMinions > 0) {
                    logs.add("Trăng Trối Lính Xu: Tạo $createdMinions bản sao Lính Xu trên tay!")
                }
                s = s.copy(pendingPlayerMinionsNextRound = 0)
            }
            if (s.pendingEnemyMinionsNextRound > 0) {
                val minionTmpl = CardCatalog.getCard("card_linh_xu")
                var createdEnemyMinions = 0
                repeat(s.pendingEnemyMinionsNextRound) {
                    val before = s.enemyHand.size
                    s = addEnemyCreatedCardToHand(s, minionTmpl, logs)
                    if (s.enemyHand.size > before) createdEnemyMinions++
                }
                if (createdEnemyMinions > 0) {
                    logs.add("Trăng Trối Lính Xu của địch: Tạo $createdEnemyMinions bản sao Lính Xu trên tay địch!")
                }
                s = s.copy(pendingEnemyMinionsNextRound = 0)
            }
        }
        s = rerollVoidlingHandKeywords(s, isGameStart = isGameStart, rng = activeRng)
        s = s.copy(combatLog = logs.takeLast(16))
        s = applyDeepBoardBuffs(s, logs)
        s = refreshEvolveAndSeenKeywords(s, logs)
        s = ChampionLevelUpEngine.checkChampionLevelUps(s, logs, isRoundStart = !isGameStart)

        if (!isGameStart && s.isEnlightened && s.playerBoard.any { it.template.id == "card_eggnivia" && !it.isSilenced }) {
            val aniviaTmpl = CardCatalog.getCard("card_anivia")
            val revivedAniviaIds = mutableListOf<String>()
            s = s.copy(
                playerBoard = s.playerBoard.map { u ->
                    if (u.template.id == "card_eggnivia" && !u.isSilenced) {
                        revivedAniviaIds += u.instanceId
                        val diedLvl = u.diedAtLevel ?: 2
                        val leveled = diedLvl >= 2 || s.leveledUpPlayerChampionIds.contains("card_anivia")
                        val newPow = if (leveled) aniviaTmpl.basePower + aniviaTmpl.levelUpPowerBonus else aniviaTmpl.basePower
                        val newHp = if (leveled) aniviaTmpl.baseHealth + aniviaTmpl.levelUpHealthBonus else aniviaTmpl.baseHealth
                        val revivedKeywords = aniviaTmpl.keywords + s.equippedRelics.flatMap { it.allGrantedKeywords }
                        u.copy(
                            template = aniviaTmpl,
                            power = newPow,
                            health = newHp,
                            maxHealth = newHp,
                            keywords = revivedKeywords,
                            isLeveledUp = leveled,
                            diedAtLevel = null,
                            hasBarrier = revivedKeywords.contains(Keyword.BARRIER),
                            hasSpellShield = revivedKeywords.contains(Keyword.SPELLSHIELD),
                            hasDeathless = revivedKeywords.contains(Keyword.DEATHLESS),
                            isFrostbitten = false,
                            frostbiteReduction = null,
                            isStunned = false,
                            gloomStacks = 0,
                            spiritStacks = s.equippedRelics.sumOf { it.spiritStacks },
                            impactStacks = s.equippedRelics.sumOf { it.alliesImpactStacks + it.impactStacks }
                        )
                    } else u
                }
            )
            logs.add("Trứng Anivia hồi sinh thành Anivia!")
            revivedAniviaIds.forEach { aniviaId ->
                s = triggerChampionOnSummonRelics(s, aniviaId, logs, activeRng)
                s = PowerResolver.onPlayerAllyRevived(s, aniviaId, logs)
                s = PowerResolver.applyMordekaiser3StarDeathlessBuff(s, aniviaId, logs)
            }
            s = refreshEvolveAndSeenKeywords(s, logs)
        }

        s = syncChampionSpellsInHand(s)
        return CombatResolutionEngine.checkGameOver(s.copy(combatLog = logs.takeLast(16)))
    }

    fun syncChampionSpellsInHand(state: CombatState): CombatState {
        val activeChampionIds = state.playerBoard
            .filter { it.template.isChampion }
            .map { it.template.id }
            .toSet()
        var changed = false
        val updatedHand = state.playerHand.map { hc ->
            val champId = hc.template.id
            if (hc.template.isChampion && !hc.keepAsUnitInHand && activeChampionIds.contains(champId)) {
                val spellId = CardCatalog.championSpellIdFor(champId)
                val spellTmpl = spellId?.let { CardCatalog.findCardOrNull(it) }
                if (spellTmpl != null) {
                    changed = true
                    HandCardInstance(
                        instanceId = hc.instanceId,
                        template = spellTmpl,
                        attachedItems = hc.attachedItems,
                        effectiveCost = maxOf(0, spellTmpl.cost - hc.attachedItems.sumOf { it.costReduction }),
                        bonusPower = 0,
                        bonusHealth = 0,
                        extraKeywords = emptySet(),
                        isFleeting = hc.isFleeting || spellTmpl.keywords.contains(Keyword.FLEETING),
                        isCreated = hc.isCreated,
                        hasChimeBoon = hc.hasChimeBoon,
                        hasPortalBoon = hc.hasPortalBoon,
                        hasPuffcapTrap = hc.hasPuffcapTrap,
                        linkedShackledUnitId = hc.linkedShackledUnitId,
                        transformedFromCard = hc,
                        roundTempCostReduction = hc.roundTempCostReduction,
                        zed1StarDiscountedThisRound = hc.zed1StarDiscountedThisRound
                    )
                } else hc
            } else if (hc.transformedFromCard != null) {
                val origChampId = hc.transformedFromCard.template.id
                if (!activeChampionIds.contains(origChampId)) {
                    changed = true
                    hc.transformedFromCard.copy(
                        instanceId = hc.instanceId,
                        isFleeting = hc.isFleeting
                    )
                } else hc
            } else {
                hc
            }
        }
        return if (changed) state.copy(playerHand = updatedHand) else state
    }

    fun createHandInstance(
        template: CardTemplate,
        isFleeting: Boolean = false,
        isCreated: Boolean = true,
        rng: Random = Random.Default
    ): HandCardInstance {
        return HandCardInstance(
            instanceId = "hc_${CombatEngine.generateId()}",
            template = template,
            effectiveCost = template.cost,
            isFleeting = isFleeting || template.keywords.contains(Keyword.FLEETING),
            isCreated = isCreated,
            voidlingRoundKeyword = if (template.id == "card_bo_hu_khong") Keyword.sharablePool.random(rng) else null
        )
    }

    fun createLuxFinalSparkHandCard(state: CombatState): HandCardInstance {
        val base = createHandInstance(
            template = CardCatalog.getCard("card_final_spark"),
            isFleeting = true,
            isCreated = true
        ).copy(effectiveCost = 0)
        return if (state.championId == "champ_lux" &&
            state.unlockedConstellationNodes.contains("lux_star_of_blessings")
        ) {
            base.copy(attachedItems = listOf(CardCatalog.getItem("item_stopwatch")))
        } else {
            base
        }
    }

    fun createZeroCostGoldenAegisHandCard(): HandCardInstance =
        createHandInstance(
            template = CardCatalog.getCard("card_golden_aegis"),
            isFleeting = false,
            isCreated = true
        ).copy(effectiveCost = 0)

    fun drawPlayerCard(state: CombatState, rng: Random = Random.Default): CombatState {
        if (state.playerDrawPile.isEmpty()) {
            val logs = state.combatLog.toMutableList()
            logs.add("Bộ bài của bạn đã hết! Kiệt sức gây $EMPTY_DECK_FATIGUE_DAMAGE sát thương lên Nhà Chính.")
            val afterFatigue = CombatResolutionEngine.dealDamageToPlayerNexus(state, EMPTY_DECK_FATIGUE_DAMAGE, logs)
            return afterFatigue.copy(combatLog = logs.takeLast(16))
        }
        val activeRng = CombatEngine.resolveRng(state, rng)
        val rawTopCard = state.playerDrawPile.first()
        val topCard = if (rawTopCard.template.id == "card_bo_hu_khong" && rawTopCard.voidlingRoundKeyword == null) {
            rawTopCard.copy(voidlingRoundKeyword = Keyword.sharablePool.random(activeRng))
        } else rawTopCard
        val remainingPile = state.playerDrawPile.drop(1)
        val logs = state.combatLog.toMutableList()
        var s = state.copy(
            playerDrawPile = remainingPile,
            playerTopDeckPinnedInstanceId = if (topCard.instanceId == state.playerTopDeckPinnedInstanceId) null else state.playerTopDeckPinnedInstanceId
        )

        if (topCard.hasPuffcapTrap > 0) {
            s = CombatResolutionEngine.dealDamageToPlayerNexus(s, topCard.hasPuffcapTrap, logs)
            logs.add("Bẫy Nấm Độc gây ${topCard.hasPuffcapTrap} sát thương!")
        }

        if (topCard.hasChimeBoon && s.playerHand.isNotEmpty()) {
            val idx = activeRng.nextInt(s.playerHand.size)
            val updatedHand = s.playerHand.toMutableList()
            val chosen = updatedHand[idx]
            updatedHand[idx] = chosen.copy(
                bonusPower = chosen.bonusPower + 1,
                bonusHealth = chosen.bonusHealth + 1,
                modifierNotes = chosen.modifierNotes + com.example.model.CardModifierEntry(
                    source = "Chuông Vũ Trụ",
                    powerDelta = 1,
                    healthDelta = 1
                )
            )
            s = s.copy(playerHand = updatedHand)
            logs.add("Chuông Vũ Trụ ban +1|+1 cho ${chosen.template.name}!")
        }

        if (s.playerHand.size < 10) {
            s = s.copy(playerHand = s.playerHand + topCard, combatLog = logs.takeLast(16))
        } else {
            logs.add("Đầy tay! Tiêu hủy ${topCard.template.name}.")
            s = s.copy(combatLog = logs.takeLast(16))
        }
        s = applyDeepBoardBuffs(s, logs)
        s = syncChampionSpellsInHand(s)
        return CombatEngine.advanceRngStep(s.copy(combatLog = logs.takeLast(16)), rng)
    }

    fun grantStatsToDeckUnits(
        state: CombatState,
        count: Int?,
        powerGain: Int,
        healthGain: Int,
        logs: MutableList<String>,
        sourceLabel: String
    ): CombatState {
        if (state.playerDrawPile.isEmpty() || (powerGain <= 0 && healthGain <= 0)) return state
        val warlordMult = if (state.championId == "champ_tryndamere" && state.equippedRelics.any { it.id == "R0131" }) 2 else 1
        val finalPow = powerGain * warlordMult
        val finalHp = healthGain * warlordMult

        var remaining = count ?: Int.MAX_VALUE
        var buffedCount = 0
        val updatedPile = state.playerDrawPile.map { hc ->
            val isUnitLike = hc.template.type == CardType.UNIT || hc.template.type == CardType.CHAMPION
            if (remaining > 0 && isUnitLike) {
                remaining--
                buffedCount++
                hc.copy(
                    bonusPower = hc.bonusPower + finalPow,
                    bonusHealth = hc.bonusHealth + finalHp,
                    modifierNotes = hc.modifierNotes + com.example.model.CardModifierEntry(
                        source = sourceLabel,
                        powerDelta = finalPow,
                        healthDelta = finalHp
                    )
                )
            } else {
                hc
            }
        }
        if (buffedCount == 0) return state
        logs.add("$sourceLabel: Ban +$finalPow|+$finalHp cho $buffedCount đồng minh trong bộ bài.")
        return state.copy(playerDrawPile = updatedPile)
    }

    fun applyPluckyPoroEmpowerment(unit: UnitOnBoard): UnitOnBoard {
        if (unit.template.id != "card_plucky_poro" || unit.isSilenced) return unit
        val hasStatBuff = unit.power > unit.template.basePower || unit.maxHealth > unit.template.baseHealth
        if (!hasStatBuff) return unit
        return unit.copy(
            keywords = unit.keywords + Keyword.REGENERATION + Keyword.OVERWHELM + Keyword.TOUGH
        )
    }

    fun refreshPluckyPoroEmpowerment(state: CombatState): CombatState {
        val nextPlayer = state.playerBoard.map { applyPluckyPoroEmpowerment(it) }
        val nextEnemy = state.enemyBoard.map { applyPluckyPoroEmpowerment(it) }
        return if (nextPlayer == state.playerBoard && nextEnemy == state.enemyBoard) {
            state
        } else {
            state.copy(playerBoard = nextPlayer, enemyBoard = nextEnemy)
        }
    }

    fun refreshStarGemBoardAura(state: CombatState): CombatState {
        val targetStacks = state.activeStarGemStacks()
        if (state.playerBoard.none { it.template.isChampion || it.starGemAuraStacks != 0 }) return state
        var changed = false
        val nextBoard = state.playerBoard.map { u ->
            val desired = if (u.template.isChampion) targetStacks else 0
            val delta = desired - u.starGemAuraStacks
            if (delta == 0) {
                u
            } else {
                changed = true
                val nextMaxHp = maxOf(1, u.maxHealth + delta)
                val nextHp = if (delta > 0) u.health + delta else minOf(nextMaxHp, u.health)
                applyPluckyPoroEmpowerment(
                    u.copy(
                        power = maxOf(0, u.power + delta),
                        health = maxOf(1, nextHp),
                        maxHealth = nextMaxHp,
                        starGemAuraStacks = desired
                    )
                )
            }
        }
        return if (changed) state.copy(playerBoard = nextBoard) else state
    }

    fun drawSpecificUnitFromDeck(
        state: CombatState,
        logs: MutableList<String>,
        predicate: (HandCardInstance) -> Boolean,
        rng: Random = Random.Default
    ): Pair<CombatState, HandCardInstance?> {
        val idx = state.playerDrawPile.indexOfFirst(predicate)
        if (idx < 0) return state to null
        val activeRng = CombatEngine.resolveRng(state, rng)
        val chosen = state.playerDrawPile[idx]
        val remainingPile = state.playerDrawPile.toMutableList().apply { removeAt(idx) }
        var s = state.copy(playerDrawPile = remainingPile)

        if (chosen.hasPuffcapTrap > 0) {
            s = CombatResolutionEngine.dealDamageToPlayerNexus(s, chosen.hasPuffcapTrap, logs)
            logs.add("Bẫy Nấm Độc gây ${chosen.hasPuffcapTrap} sát thương!")
        }
        if (chosen.hasChimeBoon && s.playerHand.isNotEmpty()) {
            val handIdx = activeRng.nextInt(s.playerHand.size)
            val updatedHand = s.playerHand.toMutableList()
            val target = updatedHand[handIdx]
            updatedHand[handIdx] = target.copy(
                bonusPower = target.bonusPower + 1,
                bonusHealth = target.bonusHealth + 1,
                modifierNotes = target.modifierNotes + com.example.model.CardModifierEntry(
                    source = "Chuông Vũ Trụ",
                    powerDelta = 1,
                    healthDelta = 1
                )
            )
            s = s.copy(playerHand = updatedHand)
            logs.add("Chuông Vũ Trụ ban +1|+1 cho ${target.template.name}!")
        }
        val drawnChosen = if (chosen.template.id == "card_bo_hu_khong" && chosen.voidlingRoundKeyword == null) {
            chosen.copy(voidlingRoundKeyword = Keyword.sharablePool.random(activeRng))
        } else chosen
        if (s.playerHand.size < 10) {
            s = s.copy(playerHand = s.playerHand + drawnChosen)
        } else {
            logs.add("Đầy tay! Tiêu hủy ${drawnChosen.template.name}.")
        }
        s = applyDeepBoardBuffs(s, logs)
        s = syncChampionSpellsInHand(s)
        return CombatEngine.advanceRngStep(s, rng) to chosen
    }

    fun passPriority(state: CombatState, rng: Random = Random.Default): CombatState {
        if (state.phase == CombatPhase.GAME_OVER ||
            state.priorityHolder != PriorityHolder.PLAYER ||
            state.pendingTransformChoice != null ||
            state.pendingHandShuffleChoice != null ||
            state.pendingPredictChoice != null ||
            state.pendingHandBuffChoice != null
        ) return state
        val logs = state.combatLog.toMutableList()

        if (state.phase == CombatPhase.COMBAT_DECLARE_BLOCK_PHASE) {
            return CombatResolutionEngine.commitPlayerBlock(state, rng)
        }

        if (state.spellStack.isNotEmpty()) {
            logs.add("Bạn đã bỏ qua — đang thực thi hàng chờ phép.")
            return SpellResolver.resolveSpellStack(state.copy(combatLog = logs.takeLast(16)), rng)
        }

        val newPasses = state.consecutivePasses + 1
        if (newPasses >= 2) {
            logs.add("Cả hai bên đều bỏ qua. Kết thúc Vòng ${state.round}.")
            return advanceToNextRound(state, logs, rng)
        }

        logs.add("Bạn đã chuyển lượt.")
        return state.copy(
            consecutivePasses = newPasses,
            priorityHolder = PriorityHolder.ENEMY,
            combatLog = logs.takeLast(16)
        )
    }

    fun drawEnemyCard(state: CombatState, rng: Random = Random.Default): CombatState {
        val activeRng = CombatEngine.resolveRng(state, rng)
        var s = state
        val logs = s.combatLog.toMutableList()
        if (s.enemyDrawPile.isNotEmpty()) {
            val drawn = s.enemyDrawPile.first()
            val nextPile = s.enemyDrawPile.drop(1)
            s = s.copy(enemyDrawPile = nextPile)
            if (s.enemyDeckTrapsCount > 0) {
                s = triggerPlayerTrapOnEnemyDraw(s, drawn, logs, activeRng)
            }
            if (s.enemyTopDeckFlashbombs.isNotEmpty()) {
                s = triggerEnemyTopDeckFlashbombs(s, logs, activeRng)
            }
            val next = if (s.enemyHand.size >= 10) {
                s.copy(combatLog = logs.takeLast(16))
            } else {
                s.copy(enemyHand = s.enemyHand + drawn, combatLog = logs.takeLast(16))
            }
            return CombatEngine.advanceRngStep(next, rng)
        }
        if (s.hasFiniteEnemyDeck) {
            return s
        }
        if (s.enemyDrawPool.isEmpty()) {
            logs.add("Bộ bài địch đã hết! Kiệt sức gây $EMPTY_DECK_FATIGUE_DAMAGE sát thương lên Nhà Chính địch.")
            val afterFatigue = CombatResolutionEngine.dealDamageToEnemyNexus(s, EMPTY_DECK_FATIGUE_DAMAGE, logs)
            return afterFatigue.copy(combatLog = logs.takeLast(16))
        }
        val drawn = s.enemyDrawPool.random(activeRng)
        if (s.enemyDeckTrapsCount > 0) {
            s = triggerPlayerTrapOnEnemyDraw(s, drawn, logs, activeRng)
        }
        if (s.enemyTopDeckFlashbombs.isNotEmpty()) {
            s = triggerEnemyTopDeckFlashbombs(s, logs, activeRng)
        }
        val next = if (s.enemyHand.size >= 10) {
            s.copy(combatLog = logs.takeLast(16))
        } else {
            s.copy(enemyHand = s.enemyHand + drawn, combatLog = logs.takeLast(16))
        }
        return CombatEngine.advanceRngStep(next, rng)
    }

    private data class BoardRoundEndResult(
        val cleanedBoard: List<UnitOnBoard>,
        val expiredUnitIds: List<String>
    )

    private fun cleanupBoardUnitsAtRoundEnd(
        board: List<UnitOnBoard>,
        state: CombatState,
        keepRoundBuffs: Boolean,
        subtractTempHpOnExpire: Boolean
    ): BoardRoundEndResult {
        val expiredUnitIds = mutableListOf<String>()
        val cleanedBoard = board.map { u ->
            val healedHp = if (u.keywords.contains(Keyword.REGENERATION)) u.maxHealth else u.health
            val supPow = if (keepRoundBuffs) 0 else (state.roundSupportPowerBuffs[u.instanceId] ?: 0) + (state.roundTempPowerBuffs[u.instanceId] ?: 0)
            val supHp = if (keepRoundBuffs) 0 else (state.roundSupportHealthBuffs[u.instanceId] ?: 0) + (state.roundTempHealthBuffs[u.instanceId] ?: 0)
            val roundKwsForUnit = (state.roundSupportKeywords[u.instanceId] ?: emptySet()) + (state.roundTempKeywords[u.instanceId] ?: emptySet())
            val supKws = if (keepRoundBuffs) {
                roundKwsForUnit.filterTo(mutableSetOf()) { it == Keyword.BARRIER }
            } else {
                roundKwsForUnit
            }
            val newMaxHp = maxOf(1, u.maxHealth - supHp)
            val newHp = if (subtractTempHpOnExpire && u.template.type != CardType.LANDMARK && !isBaronNashorCardId(u.template.id) && supHp > 0) {
                val rawHp = healedHp - supHp
                if (rawHp <= 0) {
                    expiredUnitIds += u.instanceId
                }
                minOf(newMaxHp, maxOf(0, rawHp))
            } else {
                minOf(newMaxHp, maxOf(1, healedHp))
            }
            val disabledTraits = state.roundDisabledPositiveTraits[u.instanceId]
            val restoredTraitsKeywords = if (disabledTraits != null && !u.isSilenced) {
                disabledTraits.keywords - Keyword.BARRIER
            } else {
                emptySet()
            }
            val restoredImpactStacks = if (disabledTraits != null && !u.isSilenced) {
                u.impactStacks + disabledTraits.impactStacks
            } else {
                u.impactStacks
            }
            val restoredDeathless = u.hasDeathless || (disabledTraits != null && !u.isSilenced && disabledTraits.hasDeathless)
            val cleanedKeywords = ((u.keywords + restoredTraitsKeywords) - Keyword.STUN) - supKws
            val updatedSpellShield = when {
                supKws.contains(Keyword.SPELLSHIELD) -> cleanedKeywords.contains(Keyword.SPELLSHIELD)
                restoredTraitsKeywords.contains(Keyword.SPELLSHIELD) -> true
                else -> u.hasSpellShield
            }
            u.copy(
                power = maxOf(0, u.power - supPow),
                health = newHp,
                maxHealth = newMaxHp,
                impactStacks = restoredImpactStacks,
                hasBarrier = false,
                hasSpellShield = updatedSpellShield,
                hasDeathless = restoredDeathless,
                isStunned = false,
                isFrostbitten = false,
                frostbiteReduction = null,
                roundPowerDebuff = 0,
                fatedUsedThisRound = false,
                surviveDamageTriggersThisRound = 0,
                keywords = cleanedKeywords,
                equipmentPlayedThisRound = false
            )
        }
        return BoardRoundEndResult(cleanedBoard, expiredUnitIds)
    }

    private fun resolveBaronNashorRoundEnd(
        state: CombatState,
        logs: MutableList<String>,
        rng: Random
    ): CombatState {
        var s = state
        val playerBaronIds = s.playerBoard
            .filter { isBaronNashorCardId(it.template.id) && !it.isSilenced }
            .map { it.instanceId }
        val enemyBaronIds = s.enemyBoard
            .filter { isBaronNashorCardId(it.template.id) && !it.isSilenced }
            .map { it.instanceId }
        playerBaronIds.forEach { baronId ->
            s = resolveSingleBaronRoundEnd(s, baronId, baronIsEnemy = false, logs = logs, rng = rng)
        }
        enemyBaronIds.forEach { baronId ->
            s = resolveSingleBaronRoundEnd(s, baronId, baronIsEnemy = true, logs = logs, rng = rng)
        }
        return s
    }

    private fun resolveSingleBaronRoundEnd(
        state: CombatState,
        baronId: String,
        baronIsEnemy: Boolean,
        logs: MutableList<String>,
        rng: Random
    ): CombatState {
        var s = state
        if (s.phase == CombatPhase.GAME_OVER) return s
        val baronBoard = if (baronIsEnemy) s.enemyBoard else s.playerBoard
        val baronBefore = baronBoard.find {
            it.instanceId == baronId && isBaronNashorCardId(it.template.id) && !it.isSilenced
        } ?: return s

        val oppIsEnemy = !baronIsEnemy
        val oppBoardBefore = if (oppIsEnemy) s.enemyBoard else s.playerBoard
        val opposingIds = oppBoardBefore
            .filter { it.template.type != CardType.LANDMARK }
            .map { it.instanceId }

        if (opposingIds.isNotEmpty()) {
            logs.add("Kết Thúc Vòng Đấu — ${baronBefore.template.name}: Tất cả kẻ địch Ra Đòn lên ta!")
        }
        for (oppId in opposingIds) {
            if (s.phase == CombatPhase.GAME_OVER) return s
            val baronStillAlive = (if (baronIsEnemy) s.enemyBoard else s.playerBoard).any { it.instanceId == baronId }
            if (!baronStillAlive) break
            val oppStillAlive = (if (oppIsEnemy) s.enemyBoard else s.playerBoard).any {
                it.instanceId == oppId && it.template.type != CardType.LANDMARK
            }
            if (!oppStillAlive) continue
            s = CombatResolutionEngine.performNonCombatStrike(
                state = s,
                strikerId = oppId,
                strikerIsPlayer = !oppIsEnemy,
                targetId = baronId,
                targetIsEnemy = baronIsEnemy,
                logs = logs,
                rng = rng
            )
            s = CombatResolutionEngine.checkGameOver(s)
        }

        if (s.phase == CombatPhase.GAME_OVER) return s
        val baronSurvived = (if (baronIsEnemy) s.enemyBoard else s.playerBoard).any { it.instanceId == baronId }
        if (!baronSurvived) return s

        val survivingOpponents = opposingIds.filter { oppId ->
            (if (oppIsEnemy) s.enemyBoard else s.playerBoard).any {
                it.instanceId == oppId && it.template.type != CardType.LANDMARK
            }
        }
        if (survivingOpponents.isNotEmpty()) {
            logs.add("${baronBefore.template.name}: Ra Đòn trả lại lên tất cả kẻ địch!")
        }
        for (oppId in survivingOpponents) {
            if (s.phase == CombatPhase.GAME_OVER) return s
            val baronStillAlive = (if (baronIsEnemy) s.enemyBoard else s.playerBoard).any { it.instanceId == baronId }
            if (!baronStillAlive) break
            val oppStillAlive = (if (oppIsEnemy) s.enemyBoard else s.playerBoard).any {
                it.instanceId == oppId && it.template.type != CardType.LANDMARK
            }
            if (!oppStillAlive) continue
            s = CombatResolutionEngine.performNonCombatStrike(
                state = s,
                strikerId = baronId,
                strikerIsPlayer = !baronIsEnemy,
                targetId = oppId,
                targetIsEnemy = oppIsEnemy,
                logs = logs,
                rng = rng
            )
            s = CombatResolutionEngine.checkGameOver(s)
        }

        if (s.phase == CombatPhase.GAME_OVER) return s
        val boardBeforeBuff = if (baronIsEnemy) s.enemyBoard else s.playerBoard
        val baronAfterStrikes = boardBeforeBuff.find { it.instanceId == baronId } ?: return s
        val buffedBoard = boardBeforeBuff.map { u ->
            if (u.instanceId == baronId) {
                val upgraded = u.copy(
                    power = u.power + 2,
                    modifierNotes = u.modifierNotes + CardModifierEntry(
                        source = "Baron Nashor (Kết Thúc Vòng Đấu)",
                        powerDelta = 2
                    )
                )
                if (!baronIsEnemy) applyPluckyPoroEmpowerment(upgraded) else upgraded
            } else u
        }
        s = if (baronIsEnemy) s.copy(enemyBoard = buffedBoard) else s.copy(playerBoard = buffedBoard)
        logs.add("${baronAfterStrikes.template.name}: Nhận +2|+0 (${baronAfterStrikes.power + 2}|${baronAfterStrikes.health})!")
        return s
    }

    fun advanceToNextRound(
        state: CombatState,
        logs: MutableList<String>,
        rng: Random = Random.Default
    ): CombatState {
        var s = state
        val activeRng = CombatEngine.resolveRng(s, rng)

        val ephemeralPlayerIds = s.playerBoard.filter { it.template.type != CardType.LANDMARK && it.keywords.contains(Keyword.EPHEMERAL) }.map { it.instanceId }
        ephemeralPlayerIds.forEach { id ->
            s = CombatResolutionEngine.removeUnit(s, id, isEnemy = false, logs = logs, countsAsSlay = false)
        }
        val ephemeralEnemyIds = s.enemyBoard.filter { it.template.type != CardType.LANDMARK && it.keywords.contains(Keyword.EPHEMERAL) }.map { it.instanceId }
        ephemeralEnemyIds.forEach { id ->
            s = CombatResolutionEngine.removeUnit(s, id, isEnemy = true, logs = logs, countsAsSlay = false)
        }

        if (canonicalEnemyPowerKey(s.encounterNode.enemyPowerTitle) == "UNDYING_LEGION" &&
            s.enemyUnitsDiedThisRound.isNotEmpty() &&
            s.enemyBoard.size < 6
        ) {
            val reviveTmpl = s.enemyUnitsDiedThisRound.last()
            s = SpellResolver.summonEnemyUnitFromPool(s, reviveTmpl, spendMana = 0, logs = logs, rng = activeRng)
            logs.add("Đoàn Quân Bất Tử hồi sinh ${reviveTmpl.name}!")
        }

        if (s.enemyAllyDiedThisRound && s.enemyBoard.any { it.template.id == "card_dawnspeakers" && !it.isSilenced }) {
            val speakerCount = s.enemyBoard.count { it.template.id == "card_dawnspeakers" && !it.isSilenced }
            s.enemyBoard.filter { it.template.type != CardType.LANDMARK }.maxWithOrNull(compareBy<UnitOnBoard> { it.effectivePower }.thenBy { it.health })?.let { topAlly ->
                s = s.copy(enemyBoard = s.enemyBoard.map { u ->
                    if (u.instanceId == topAlly.instanceId) {
                        u.copy(
                            power = u.power + speakerCount,
                            health = u.health + speakerCount,
                            maxHealth = u.maxHealth + speakerCount
                        )
                    } else u
                })
                logs.add("Speaker ban +$speakerCount|+$speakerCount cho ${topAlly.template.name}!")
                s = grantEnemyRoyalStrengthIfEligible(s, topAlly.instanceId, logs)
            }
        }
        if (s.playerAllyDiedThisRound && s.playerBoard.any { it.template.id == "card_dawnspeakers" && !it.isSilenced }) {
            val speakerCount = s.playerBoard.count { it.template.id == "card_dawnspeakers" && !it.isSilenced }
            s.playerBoard.filter { it.template.type != CardType.LANDMARK }.maxWithOrNull(compareBy<UnitOnBoard> { it.effectivePower }.thenBy { it.health })?.let { topAlly ->
                s = s.copy(playerBoard = s.playerBoard.map { u ->
                    if (u.instanceId == topAlly.instanceId) {
                        u.copy(
                            power = u.power + speakerCount,
                            health = u.health + speakerCount,
                            maxHealth = u.maxHealth + speakerCount
                        )
                    } else u
                })
                logs.add("Speaker của bạn ban +$speakerCount|+$speakerCount cho ${topAlly.template.name}!")
            }
        }

        if (s.tempPossessedReturns.isNotEmpty()) {
            val nextPlayer = s.playerBoard.toMutableList()
            val nextEnemy = s.enemyBoard.toMutableList()
            s.tempPossessedReturns.forEach { (unitId, origIsPlayer) ->
                if (origIsPlayer) {
                    val idx = nextEnemy.indexOfFirst { it.instanceId == unitId }
                    if (idx >= 0 && nextPlayer.size < 6) {
                        val unit = nextEnemy.removeAt(idx).copy(ownerIsPlayer = true)
                        nextPlayer.add(unit)
                        logs.add("${unit.template.name} trở về hàng chờ của bạn sau khi hết Chiếm Hữu.")
                    }
                } else {
                    val idx = nextPlayer.indexOfFirst { it.instanceId == unitId }
                    if (idx >= 0 && nextEnemy.size < 6) {
                        val unit = nextPlayer.removeAt(idx).copy(ownerIsPlayer = false)
                        nextEnemy.add(unit)
                        logs.add("${unit.template.name} trở về hàng chờ của địch sau khi hết Chiếm Hữu.")
                    }
                }
            }
            s = s.copy(playerBoard = nextPlayer, enemyBoard = nextEnemy)
        }

        s = PowerResolver.onRoundEndDamageAndKills(s, logs)

        val roundEndItemUnitIds = s.playerBoard
            .filter {
                !it.isSilenced &&
                    it.template.type != CardType.LANDMARK &&
                    it.attachedItems.any { item -> item.onRoundEndSelfDamage > 0 || item.onRoundEndSelfPowerGain != 0 }
            }
            .map { it.instanceId }
        roundEndItemUnitIds.forEach { uid ->
            val liveBefore = s.playerBoard.find { it.instanceId == uid } ?: return@forEach
            val selfDmg = liveBefore.attachedItems.sumOf { it.onRoundEndSelfDamage }
            val powGain = liveBefore.attachedItems.sumOf { it.onRoundEndSelfPowerGain }
            val itemName = liveBefore.attachedItems.firstOrNull {
                it.onRoundEndSelfDamage > 0 || it.onRoundEndSelfPowerGain != 0
            }?.name ?: "Quyền Trượng Huyết Tự"
            if (selfDmg > 0) {
                s = CombatResolutionEngine.damageUnit(
                    state = s,
                    unitId = uid,
                    isEnemy = false,
                    damage = selfDmg,
                    isSpell = false,
                    fromAllyEffect = true,
                    logs = logs,
                    rng = activeRng
                )
            }
            val liveAfter = s.playerBoard.find { it.instanceId == uid }
            if (liveAfter != null && !liveAfter.isSilenced && powGain != 0) {
                s = s.copy(
                    playerBoard = s.playerBoard.map { u ->
                        if (u.instanceId == uid) {
                            applyPluckyPoroEmpowerment(u.copy(power = maxOf(0, u.power + powGain)))
                        } else u
                    }
                )
                logs.add("$itemName: ${liveAfter.template.name} chịu $selfDmg sát thương và nhận +$powGain|+0!")
            }
        }

        val hasGaleforce = s.equippedRelics.any { it.id == "R0050" }
        val shuffleBackIds = s.playerBoard
            .filter {
                !it.isSilenced &&
                    it.template.type != CardType.LANDMARK &&
                    ((hasGaleforce && it.template.isChampion) || (it.template.id == "card_reksai" && !it.isLeveledUp))
            }
            .map { it.instanceId }
        shuffleBackIds.forEach { uid ->
            val champ = s.playerBoard.find { it.instanceId == uid } ?: return@forEach
            val origTemplate = champ.ambushOriginalTemplate ?: champ.template
            s = s.copy(playerBoard = s.playerBoard.filterNot { it.instanceId == uid })
            if (champ.equippedGear != null) {
                s = returnEquipmentToHand(
                    s,
                    champ.equippedGear,
                    toPlayer = true,
                    logs = logs,
                    forgeBonus = champ.equippedGearForgeBonus,
                    markUsedThisRound = champ.equipmentPlayedThisRound && !champ.isAttachBond && champ.equippedGear.type == CardType.EQUIPMENT
                )
            }
            s = CombatResolutionEngine.releaseCapturedUnits(s, champ, logs)
            s = CombatResolutionEngine.cleanCombatUnitReferences(s, uid)
            val items = champ.attachedItems
            val effStats = origTemplate.effectiveStats(items)
            val itemKws = items.flatMap { it.allGrantedKeywords }.toSet()
            val deckCard = HandCardInstance(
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
            val nextDeck = s.playerDrawPile.toMutableList()
            val keepTopPinned = s.playerTopDeckPinnedInstanceId != null &&
                nextDeck.firstOrNull()?.instanceId == s.playerTopDeckPinnedInstanceId
            val insertAt = if (keepTopPinned && nextDeck.isNotEmpty()) {
                1 + activeRng.nextInt(nextDeck.size)
            } else {
                activeRng.nextInt(nextDeck.size + 1)
            }
            nextDeck.add(insertAt, deckCard)
            s = s.copy(playerDrawPile = nextDeck)
            val sourceName = if (origTemplate.id == "card_reksai" && !champ.isLeveledUp) "Rek'Sai" else "Cung Phong Linh"
            logs.add("$sourceName: Tráo ${origTemplate.name} vào bộ bài của bạn!")
        }
        if (shuffleBackIds.isNotEmpty()) {
            s = syncChampionSpellsInHand(s)
        }

        val enemyRekSaiBackIds = s.enemyBoard
            .filter { !it.isSilenced && it.template.id == "card_reksai" && !it.isLeveledUp }
            .map { it.instanceId }
        enemyRekSaiBackIds.forEach { uid ->
            val champ = s.enemyBoard.find { it.instanceId == uid } ?: return@forEach
            val origTemplate = champ.ambushOriginalTemplate ?: champ.template
            s = s.copy(enemyBoard = s.enemyBoard.filterNot { it.instanceId == uid })
            s = CombatResolutionEngine.releaseCapturedUnits(s, champ, logs)
            s = CombatResolutionEngine.cleanCombatUnitReferences(s, uid)
            val nextEnemyPile = s.enemyDrawPile.toMutableList()
            val insertAt = activeRng.nextInt(nextEnemyPile.size + 1)
            nextEnemyPile.add(insertAt, origTemplate)
            s = s.copy(
                enemyDrawPile = nextEnemyPile,
                enemyDrawPool = s.enemyDrawPool + origTemplate
            )
            logs.add("Rek'Sai của địch quay về bộ bài!")
        }

        if (s.enemyBoard.any { it.template.id == "card_karma" && !it.isSilenced }) {
            val spellChoices = CardCatalog.cards.values.filter { it.type == CardType.SPELL && it.isCollectibleReward }
            if (spellChoices.isNotEmpty()) {
                s = addEnemyCreatedCardToHand(s, spellChoices.random(activeRng), logs)
            }
        }

        s = resolveBaronNashorRoundEnd(s, logs, activeRng)
        if (s.phase == CombatPhase.GAME_OVER) {
            return CombatEngine.advanceRngStep(s.copy(combatLog = logs.takeLast(16)), rng)
        }

        val playerCleanup = cleanupBoardUnitsAtRoundEnd(
            board = s.playerBoard,
            state = s,
            keepRoundBuffs = PowerResolver.shouldKeepRoundBuffs(s),
            subtractTempHpOnExpire = false
        )
        val enemyCleanup = cleanupBoardUnitsAtRoundEnd(
            board = s.enemyBoard,
            state = s,
            keepRoundBuffs = false,
            subtractTempHpOnExpire = s.hasEncounterModifier("mod_lethal_temp_hp_expiry")
        )
        s = s.copy(playerBoard = playerCleanup.cleanedBoard, enemyBoard = enemyCleanup.cleanedBoard)
        playerCleanup.expiredUnitIds.forEach { id ->
            s = CombatResolutionEngine.removeUnit(s, id, isEnemy = false, logs = logs, slainByPlayer = false)
        }
        enemyCleanup.expiredUnitIds.forEach { id ->
            s = CombatResolutionEngine.removeUnit(s, id, isEnemy = true, logs = logs, countsAsSlay = false, slainByPlayer = false)
        }
        if (s.phase == CombatPhase.GAME_OVER) {
            return CombatEngine.advanceRngStep(s.copy(combatLog = logs.takeLast(16)), rng)
        }

        val strongestDeadFollower = s.playerFollowersDiedThisRound.maxWithOrNull(
            compareBy<UnitOnBoard> { it.effectivePower }.thenBy { it.health }.thenBy { it.template.cost }
        )
        val strongestDeadEnemy = s.enemyUnitDeathsThisRound.maxWithOrNull(
            compareBy<UnitOnBoard> { it.effectivePower }.thenBy { it.health }.thenBy { it.template.cost }
        )

        val cleanHand = s.playerHand
            .filterNot { s.effectiveIsFleeting(it) }
            .map {
                it.copy(
                    usedThisRound = false,
                    roundTempCostReduction = 0,
                    zed1StarDiscountedThisRound = false,
                    modifierNotes = it.modifierNotes.filterNot { note -> note.isRoundTemporary }
                )
            }
        val cleanDrawPile = s.playerDrawPile.map {
            it.copy(
                usedThisRound = false,
                roundTempCostReduction = 0,
                zed1StarDiscountedThisRound = false,
                modifierNotes = it.modifierNotes.filterNot { note -> note.isRoundTemporary }
            )
        }

        val nextRound = s.round + 1
        val prevPlayerMax = s.playerMaxMana.coerceIn(1, 10)
        val prevPermanentPlayerMax = (prevPlayerMax - s.playerTempManaFromEmptyGems).coerceIn(1, 10)
        val nextPermanentPlayerMax = (prevPermanentPlayerMax + 1).coerceIn(1, 10)
        val newPlayerMax = minOf(10, nextPermanentPlayerMax + s.pendingEmptyManaGems)
        val nextPlayerTempFromEmpty = (newPlayerMax - nextPermanentPlayerMax).coerceAtLeast(0)

        val prevEnemyMax = s.enemyMaxMana.coerceIn(1, 10)
        val newEnemyMax = (prevEnemyMax + 1).coerceIn(1, 10)
        val unusedPlayerRegular = s.playerMana.coerceIn(0, prevPlayerMax)
        val unusedEnemyRegular = s.enemyMana.coerceIn(0, prevEnemyMax)
        val playerSpellBank = minOf(3, s.playerSpellMana.coerceIn(0, 3) + unusedPlayerRegular)
        val enemySpellBank = minOf(3, s.enemySpellMana.coerceIn(0, 3) + unusedEnemyRegular)

        val playerGetsToken = nextRound % 2 == 1
        val roundInitiator = if (playerGetsToken) PriorityHolder.PLAYER else PriorityHolder.ENEMY
        logs.add("--- Vòng $nextRound (Lượt Tấn Công: ${if (playerGetsToken) "Bạn" else "Địch"}) ---")
        if (nextPlayerTempFromEmpty > 0) {
            logs.add("Mana rỗng ban +$nextPlayerTempFromEmpty Mana tạm thời cho Vòng $nextRound (Tổng: $newPlayerMax).")
        }

        s = s.copy(
            round = nextRound,
            playerMana = newPlayerMax,
            playerMaxMana = newPlayerMax,
            playerTempManaFromEmptyGems = nextPlayerTempFromEmpty,
            pendingEmptyManaGems = 0,
            playerSpellMana = playerSpellBank,
            enemyMana = newEnemyMax,
            enemyMaxMana = newEnemyMax,
            enemySpellMana = enemySpellBank,
            playerHasAttackToken = false,
            enemyHasAttackToken = !playerGetsToken,
            scoutUsedThisRound = false,
            pendingScoutRally = false,
            playerLurkTriggeredThisRound = false,
            enemyLurkTriggeredThisRound = false,
            playerPredictTriggeredThisRound = false,
            livingShadowRandomKeywordGrantedThisRound = false,
            roundSupportPowerBuffs = emptyMap(),
            roundSupportHealthBuffs = emptyMap(),
            roundSupportKeywords = emptyMap(),
            roundTempPowerBuffs = emptyMap(),
            roundTempHealthBuffs = emptyMap(),
            roundTempKeywords = emptyMap(),
            roundDisabledPositiveTraits = emptyMap(),
            roundDamageRedirectToUnitId = emptyMap(),
            tempPossessedReturns = emptyMap(),
            enemyAllyDiedThisRound = false,
            playerAllyDiedThisRound = false,
            playerAlliesDiedCountThisRound = 0,
            enemyOtherAllyDiedForViegoThisRound = false,
            playerOtherAllyDiedForViegoThisRound = false,
            playerFollowersDiedThisRound = emptyList(),
            playerAlliesDiedThisRound = emptyList(),
            enemyAlliesDiedThisRound = emptyList(),
            playerStrongestFollowerDiedLastRound = strongestDeadFollower,
            playerInitiatedCombat = playerGetsToken,
            blockCommitted = false,
            playerCastSpellInBlock = false,
            enemyCastBurstInBlock = false,
            playerFastSpellUsedInCombat = false,
            enemyFastSpellUsedInCombat = false,
            playerHand = cleanHand,
            playerDrawPile = cleanDrawPile,
            enemyUsedEquipmentIdsThisRound = emptySet(),
            playerCardsPlayedThisRound = 0,
            enemyCardsPlayedThisRound = 0,
            enemyUnitsDiedThisRound = emptyList(),
            enemyUnitDeathsThisRound = emptyList(),
            enemyStrongestUnitDiedLastRound = strongestDeadEnemy,
            playerNexusImmuneRounds = 0,
            playerSpellsPlayedThisRound = 0,
            playerSpellsAndSkillsLastRound = s.playerSpellsAndSkillsThisRound,
            playerSpellsAndSkillsThisRound = 0,
            firstSpellRefilledThisRound = false,
            playerPlunderActive = false,
            enemyNexusDamagedLastRound = s.playerPlunderActive,
            playerAlliesSummonedThisRound = 0,
            followersPlayedThisRound = 0,
            renewingPowerUsedThisRound = false,
            stoleEnemyCreatedCardThisRound = false,
            enemySummonedThisRound = false,
            attackingUnitIds = emptyList(),
            blockPairings = emptyMap(),
            confirmedBlockedAttackerIds = emptySet(),
            challengedPairings = emptyMap(),
            lockedBlockAttackerIds = emptySet(),
            selectedAttackerForChallenger = null,
            selectedEnemyAttackerForBlock = null,
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = roundInitiator,
            consecutivePasses = 0,
            consecutiveAiActionsInRound = 0,
            lastStackCaster = null,
            combatLog = logs.takeLast(16)
        )

        s = PowerResolver.onRoundEndPostAdvance(s, logs, activeRng)

        if (playerGetsToken) {
            s = grantPlayerAttackToken(s, logs, "Đầu Vòng Đấu")
        }

        s = drawPlayerCard(s, activeRng)
        s = drawEnemyCard(s, activeRng)
        s = applyRoundStartHooks(s, isGameStart = false, rng = activeRng)
        return CombatEngine.advanceRngStep(s, rng)
    }

    fun gainPlayerManaGem(
        state: CombatState,
        empty: Boolean,
        logs: MutableList<String>,
        sourceLabel: String = "Tăng Ngọc Năng Lượng"
    ): CombatState {
        var s = state
        if (empty) {
            if (s.isEnlightened && s.championId == "champ_anivia" && s.starLevel >= 2) {
                if (s.playerBoard.any { it.template.type != CardType.LANDMARK }) {
                    s = s.copy(
                        playerBoard = s.playerBoard.map {
                            if (it.template.type != CardType.LANDMARK) {
                                it.copy(power = it.power + 1, health = it.health + 1, maxHealth = it.maxHealth + 1)
                            } else it
                        }
                    )
                    logs.add("Băng Giá Tràn Trề (Khai Sáng): Toàn bộ đồng minh nhận +1|+1!")
                }
                return s
            }
            val nextPending = (s.pendingEmptyManaGems + 1).coerceAtMost(10)
            s = s.copy(pendingEmptyManaGems = nextPending)
            logs.add("$sourceLabel: Nhận +1 ngọc năng lượng rỗng (+$nextPending Mana tạm thời cho vòng sau).")
            return s
        }

        val currentPermanentMax = (s.playerMaxMana - s.playerTempManaFromEmptyGems).coerceIn(1, 10)
        if (s.playerMaxMana >= 10 && currentPermanentMax >= 10) {
            if (s.isEnlightened && s.championId == "champ_anivia" && s.starLevel >= 2 && s.playerBoard.any { it.template.type != CardType.LANDMARK }) {
                s = s.copy(
                    playerBoard = s.playerBoard.map {
                        if (it.template.type != CardType.LANDMARK) {
                            it.copy(power = it.power + 1, health = it.health + 1, maxHealth = it.maxHealth + 1)
                        } else it
                    }
                )
                logs.add("Băng Giá Tràn Trề (Khai Sáng): Toàn bộ đồng minh nhận +1|+1!")
            }
            return s
        }
        val newMax = minOf(10, s.playerMaxMana + 1)
        val newCurrent = minOf(newMax, s.playerMana + 1)
        val nextTemp = (s.playerTempManaFromEmptyGems - (if (s.playerMaxMana >= 10) 1 else 0)).coerceAtLeast(0)
        s = s.copy(
            playerMaxMana = newMax,
            playerMana = newCurrent,
            playerTempManaFromEmptyGems = nextTemp
        )
        logs.add("$sourceLabel: Nhận +1 ngọc năng lượng (Tối đa: $newMax).")
        return s
    }

    fun applyDeepBoardBuffs(state: CombatState, logs: MutableList<String>): CombatState {
        var s = state
        if (s.playerDrawPile.size <= 15) {
            var changed = false
            val updated = s.playerBoard.map { u ->
                if (!u.isSilenced && u.keywords.contains(Keyword.DEEP) && !u.hasDeepBonusApplied) {
                    changed = true
                    logs.add("${u.template.name} đạt Thẩm Sâu (+3|+3)!")
                    u.copy(
                        power = u.power + 3,
                        health = u.health + 3,
                        maxHealth = u.maxHealth + 3,
                        hasDeepBonusApplied = true
                    )
                } else u
            }
            if (changed) s = s.copy(playerBoard = updated)
        }
        if (s.hasFiniteEnemyDeck && s.enemyDrawPile.size <= 15) {
            var enemyChanged = false
            val updatedEnemy = s.enemyBoard.map { u ->
                if (!u.isSilenced && u.keywords.contains(Keyword.DEEP) && !u.hasDeepBonusApplied) {
                    enemyChanged = true
                    logs.add("${u.template.name} của địch đạt Thẩm Sâu (+3|+3)!")
                    u.copy(
                        power = u.power + 3,
                        health = u.health + 3,
                        maxHealth = u.maxHealth + 3,
                        hasDeepBonusApplied = true
                    )
                } else u
            }
            if (enemyChanged) s = s.copy(enemyBoard = updatedEnemy)
        }
        return s
    }

    fun tossCards(
        state: CombatState,
        count: Int,
        isPlayer: Boolean,
        logs: MutableList<String>
    ): CombatState {
        if (count <= 0) return state
        var s = state
        if (isPlayer) {
            val pile = s.playerDrawPile.toMutableList()
            val indicesToRemove = mutableListOf<Int>()
            for (idx in pile.indices.reversed()) {
                if (indicesToRemove.size >= count) break
                if (!pile[idx].template.isChampion) {
                    indicesToRemove += idx
                }
            }
            if (indicesToRemove.isNotEmpty()) {
                indicesToRemove.forEach { pile.removeAt(it) }
                s = s.copy(playerDrawPile = pile)
                logs.add("Quăng ${indicesToRemove.size} lá bài không phải Anh Hùng từ đáy bộ bài!")
            }
        } else {
            val pile = s.enemyDrawPile.toMutableList()
            val indicesToRemove = mutableListOf<Int>()
            for (idx in pile.indices.reversed()) {
                if (indicesToRemove.size >= count) break
                if (!pile[idx].isChampion) {
                    indicesToRemove += idx
                }
            }
            if (indicesToRemove.isNotEmpty()) {
                indicesToRemove.forEach { pile.removeAt(it) }
                s = s.copy(enemyDrawPile = pile)
                logs.add("Địch Quăng ${indicesToRemove.size} lá bài không phải Anh Hùng từ đáy bộ bài!")
            }
        }
        return applyDeepBoardBuffs(s, logs)
    }

    fun rerollVoidlingHandKeywords(
        state: CombatState,
        isGameStart: Boolean,
        rng: Random = Random.Default
    ): CombatState {
        var handChanged = false
        val updatedHand = state.playerHand.map { hc ->
            if (hc.template.id == "card_bo_hu_khong") {
                if (isGameStart && hc.voidlingRoundKeyword != null) {
                    hc
                } else {
                    val pool = Keyword.sharablePool.filter { it != hc.voidlingRoundKeyword }.ifEmpty { Keyword.sharablePool }
                    handChanged = true
                    hc.copy(voidlingRoundKeyword = pool.random(rng))
                }
            } else {
                hc
            }
        }
        val nextEnemyKw = if (isGameStart && state.enemyVoidlingRoundKeyword != null) {
            state.enemyVoidlingRoundKeyword
        } else {
            val pool = if (!isGameStart) {
                Keyword.sharablePool.filter { it != state.enemyVoidlingRoundKeyword }.ifEmpty { Keyword.sharablePool }
            } else {
                Keyword.sharablePool
            }
            pool.random(rng)
        }
        return if (handChanged || nextEnemyKw != state.enemyVoidlingRoundKeyword) {
            state.copy(
                playerHand = updatedHand,
                enemyVoidlingRoundKeyword = nextEnemyKw
            )
        } else {
            state
        }
    }

    private fun extractPositiveTraits(unit: UnitOnBoard): Set<Keyword> = buildSet {
        unit.keywords.filter { it.isSharablePositive }.forEach { add(it) }
        if (unit.hasBarrier) add(Keyword.BARRIER)
        if (unit.hasSpellShield) add(Keyword.SPELLSHIELD)
        if (unit.hasDeathless) add(Keyword.DEATHLESS)
    }

    private fun applyMissingPositiveTraitsToVoidAbomination(
        unit: UnitOnBoard,
        allSeen: Set<Keyword>,
        logs: MutableList<String>
    ): Pair<UnitOnBoard, Boolean> {
        if (unit.template.id != "card_quai_vat_hu_khong" || unit.isSilenced) return unit to false
        val currentTraits = extractPositiveTraits(unit)
        val missing = allSeen - currentTraits
        if (missing.isEmpty()) return unit to false
        val gainedSpirit = if (Keyword.SPIRIT in missing && !unit.keywords.contains(Keyword.SPIRIT)) 1 else 0
        val updated = unit.copy(
            power = unit.power + gainedSpirit,
            health = unit.health + gainedSpirit,
            maxHealth = unit.maxHealth + gainedSpirit,
            keywords = unit.keywords + missing,
            hasBarrier = unit.hasBarrier || Keyword.BARRIER in missing,
            hasSpellShield = unit.hasSpellShield || Keyword.SPELLSHIELD in missing,
            hasDeathless = unit.hasDeathless || Keyword.DEATHLESS in missing,
            impactStacks = if (Keyword.IMPACT in missing) maxOf(1, unit.impactStacks) else unit.impactStacks,
            spiritStacks = if (Keyword.SPIRIT in missing) maxOf(1, unit.spiritStacks + gainedSpirit) else unit.spiritStacks
        )
        logs.add("${unit.template.name} nhận thêm ${missing.size} đặc điểm có lợi!")
        return updated to true
    }

    fun refreshEvolveAndSeenKeywords(state: CombatState, logs: MutableList<String>): CombatState {
        val playerBoardKeywords = state.playerBoard
            .filterNot { it.isSilenced }
            .flatMap { extractPositiveTraits(it) }
        val allPlayerSeen = state.playerUniqueKeywordsSeen + playerBoardKeywords
        var playerChanged = allPlayerSeen != state.playerUniqueKeywordsSeen
        var nextPlayerBoard = state.playerBoard.map { u ->
            val (updated, absorbed) = applyMissingPositiveTraitsToVoidAbomination(u, allPlayerSeen, logs)
            if (absorbed) playerChanged = true
            updated
        }
        if (allPlayerSeen.size >= 6) {
            nextPlayerBoard = nextPlayerBoard.map { u ->
                if (!u.isSilenced && u.keywords.contains(Keyword.EVOLVE) && !u.hasEvolveBonusApplied) {
                    playerChanged = true
                    logs.add("${u.template.name} kích hoạt Tiến Hóa (+2|+2)!")
                    u.copy(
                        power = u.power + 2,
                        health = u.health + 2,
                        maxHealth = u.maxHealth + 2,
                        hasEvolveBonusApplied = true
                    )
                } else u
            }
        }

        val enemyBoardKeywords = state.enemyBoard
            .filterNot { it.isSilenced }
            .flatMap { extractPositiveTraits(it) }
        val allEnemySeen = state.enemyUniqueKeywordsSeen + enemyBoardKeywords
        var enemyChanged = allEnemySeen != state.enemyUniqueKeywordsSeen
        var nextEnemyBoard = state.enemyBoard.map { u ->
            val (updated, absorbed) = applyMissingPositiveTraitsToVoidAbomination(u, allEnemySeen, logs)
            if (absorbed) enemyChanged = true
            updated
        }
        if (allEnemySeen.size >= 6) {
            nextEnemyBoard = nextEnemyBoard.map { u ->
                if (!u.isSilenced && u.keywords.contains(Keyword.EVOLVE) && !u.hasEvolveBonusApplied) {
                    enemyChanged = true
                    logs.add("${u.template.name} của địch kích hoạt Tiến Hóa (+2|+2)!")
                    u.copy(
                        power = u.power + 2,
                        health = u.health + 2,
                        maxHealth = u.maxHealth + 2,
                        hasEvolveBonusApplied = true
                    )
                } else u
            }
        }

        return if (playerChanged || enemyChanged) {
            state.copy(
                playerBoard = if (playerChanged) nextPlayerBoard else state.playerBoard,
                playerUniqueKeywordsSeen = if (playerChanged) allPlayerSeen else state.playerUniqueKeywordsSeen,
                enemyBoard = if (enemyChanged) nextEnemyBoard else state.enemyBoard,
                enemyUniqueKeywordsSeen = if (enemyChanged) allEnemySeen else state.enemyUniqueKeywordsSeen
            )
        } else {
            state
        }
    }

    fun attachItemToHandCard(card: HandCardInstance, item: ItemTemplate): HandCardInstance {
        val updatedItems = card.attachedItems + item
        val newKeywords = card.extraKeywords + item.allGrantedKeywords
        val updatedCost = if (item.overrideCostToOne) {
            maxOf(0, 1 - updatedItems.sumOf { it.costReduction })
        } else {
            maxOf(0, card.effectiveCost - item.costReduction)
        }
        return card.copy(
            attachedItems = updatedItems,
            effectiveCost = updatedCost,
            bonusPower = card.bonusPower + item.bonusPower,
            bonusHealth = card.bonusHealth + item.bonusHealth,
            extraKeywords = newKeywords
        )
    }

    fun grantPlayerAttackToken(
        state: CombatState,
        logs: MutableList<String>,
        reason: String? = null
    ): CombatState {
        val gainedNewToken = !state.playerHasAttackToken
        var s = state.copy(playerHasAttackToken = true)
        if (gainedNewToken) {
            s = PowerResolver.onAttackTokenGained(s, logs)
        }
        return s
    }

    fun addEnemyCreatedCardToHand(
        state: CombatState,
        card: CardTemplate,
        logs: MutableList<String>
    ): CombatState {
        val (stolenState, intercepted) = PowerResolver.onEnemyCreatedCard(state, card, logs)
        if (intercepted) return stolenState
        return if (state.enemyHand.size < 10) {
            state.copy(enemyHand = state.enemyHand + card)
        } else state
    }

    fun triggerPlayerTrapOnEnemyDraw(
        state: CombatState,
        drawnCard: CardTemplate,
        logs: MutableList<String>,
        rng: Random = Random.Default
    ): CombatState {
        var s = state
        if (s.enemyDeckTrapsCount <= 0) return s
        val activeRng = CombatEngine.resolveRng(s, rng)
        val trapsTriggered = minOf(s.enemyDeckTrapsCount, activeRng.nextInt(1, 3))
        s = s.copy(enemyDeckTrapsCount = maxOf(0, s.enemyDeckTrapsCount - trapsTriggered))
        s = CombatResolutionEngine.dealDamageToEnemyNexus(s, trapsTriggered, logs)
        logs.add("Bẫy Nấm Độc kích hoạt trên ${drawnCard.name} của địch gây $trapsTriggered sát thương!")
        return PowerResolver.onTrapTriggeredOnEnemyDraw(s, drawnCard, trapsTriggered, logs)
    }

    private fun triggerEnemyTopDeckFlashbombs(
        state: CombatState,
        logs: MutableList<String>,
        rng: Random
    ): CombatState {
        var s = state
        if (s.enemyTopDeckFlashbombs.isEmpty()) return s
        val bombs = s.enemyTopDeckFlashbombs.first()
        s = s.copy(enemyTopDeckFlashbombs = s.enemyTopDeckFlashbombs.drop(1))
        if (bombs <= 0) return s
        repeat(bombs) {
            val validTargets = s.enemyBoard.filter { it.template.type != CardType.LANDMARK && it.health > 0 }
            if (validTargets.isNotEmpty()) {
                val victim = validTargets.random(rng)
                s = CombatResolutionEngine.damageUnit(
                    s,
                    victim.instanceId,
                    isEnemy = true,
                    damage = 1,
                    isSpell = false,
                    fromAllyEffect = false,
                    logs = logs,
                    rng = rng
                )
                logs.add("Bẫy Bom Mù phát nổ gây 1 sát thương lên ${victim.template.name}!")
            }
        }
        return s
    }
}
