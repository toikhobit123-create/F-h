package com.example.engine

import com.example.model.CardCatalog
import com.example.model.CardEffectType
import com.example.model.CardModifierEntry
import com.example.model.CardTemplate
import com.example.model.CardType
import com.example.model.HandCardInstance
import com.example.model.ItemTemplate
import com.example.model.Keyword
import com.example.model.PowerTemplate
import com.example.model.Rarity
import com.example.model.UnitOnBoard
import com.example.model.isBaronNashorCardId
import com.example.model.isXersai
import kotlin.random.Random

/**
 * Resolves all PoC Power triggers and auras across core combat lifecycle hooks:
 * GAME_START, ROUND_START, ROUND_END, ON_SUMMON_ALLY, ON_PLAY_CARD, ON_ALLY_DEATH,
 * plus combat damage / trap / attack-token / level-up power triggers.
 */
internal object PowerResolver {

    data class SummonStatModification(
        val power: Int,
        val health: Int,
        val keywords: Set<Keyword>,
        val grandPlazaBonusPow: Int,
        val grandPlazaBonusHp: Int,
        val grandPlazaAddedKeywords: Set<Keyword>
    )

    fun startingSpellMana(powers: List<PowerTemplate>): Int =
        if (powers.any { it.id == "pow_sorcery" }) 3 else 0

    fun isItemCompatibleWithCard(item: ItemTemplate, card: CardTemplate): Boolean {
        if (card.type == CardType.SPELL || card.type == CardType.LANDMARK) {
            return item.costReduction > 0 ||
                item.farsightGameStartDraw ||
                item.forSpellsOnly ||
                item.onPlayDrawOne ||
                item.refillManaOnPlay > 0 ||
                item.onPlayHealNexusEqualToCurrentMana ||
                item.onPlayHealNexusEqualToCardCost
        }
        if (item.forSpellsOnly) return false
        if (item.minBaseCost > 0 && card.cost < item.minBaseCost) return false
        return true
    }

    // --- 1. GAME_START & ROUND_START ---

    fun onGameStart(state: CombatState, logs: MutableList<String>, rng: Random = Random.Default): CombatState {
        var s = state

        // pow_manaflow: Dòng Chảy Năng Lượng Hoàn Mỹ (+2 ngọc năng lượng)
        repeat(s.activePowers.count { it.id == "pow_manaflow" } * 2) {
            s = CombatEngine.gainPlayerManaGem(s, empty = false, logs, "Dòng Chảy Năng Lượng Hoàn Mỹ")
        }

        // P0067: Dòng Chảy Năng Lượng (+1 ngọc năng lượng)
        repeat(s.activePowers.count { it.id == "P0067" }) {
            s = CombatEngine.gainPlayerManaGem(s, empty = false, logs, "Dòng Chảy Năng Lượng")
        }

        // P0101: Xuất Cổng Thần Tốc - Triệu hồi 1 bài quân 2 tiêu hao từ bộ bài
        repeat(s.activePowers.count { it.id == "P0101" }) {
            val twoCostIdx = s.playerDrawPile.indexOfFirst {
                (it.template.type == CardType.UNIT || it.template.type == CardType.CHAMPION) &&
                    it.template.cost == 2
            }
            if (twoCostIdx >= 0 && s.playerBoard.size < 6) {
                val drawn = s.playerDrawPile[twoCostIdx]
                val nextPile = s.playerDrawPile.toMutableList().apply { removeAt(twoCostIdx) }
                s = s.copy(playerDrawPile = nextPile)
                s = CombatEngine.summonPlayerUnit(s, drawn, logs, rng = rng).first
                logs.add("Xuất Cổng Thần Tốc triệu hồi ${drawn.template.name} từ bộ bài!")
            }
        }

        // P0057: Nguồn Năng Lượng Dự Phòng - Triệu hồi 1 Đài Quan Sát Hextech
        repeat(s.activePowers.count { it.id == "P0057" }) {
            if (s.playerBoard.size < 6) {
                s = CombatEngine.summonPlayerUnit(
                    s,
                    CombatEngine.createHandInstance(CardCatalog.getCard("card_hextech_observatory")),
                    logs,
                    rng = rng
                ).first
            }
        }

        // P0226: Sa Mạc Trường Tồn - Triệu hồi Đĩa Mặt Trời Chôn Vùi & tạo Renekton, Azir hoặc Nasus lên tay
        repeat(s.activePowers.count { it.id == "P0226" }) {
            if (s.playerBoard.size < 6) {
                s = CombatEngine.summonPlayerUnit(
                    s,
                    CombatEngine.createHandInstance(CardCatalog.getCard("card_buried_sun_disc")),
                    logs,
                    rng = rng
                ).first
            }
            if (s.playerHand.size < 10) {
                val ascendantId = listOf("card_renekton", "card_azir", "card_nasus").random(rng)
                val champCard = CombatEngine.createHandInstance(CardCatalog.getCard(ascendantId), isCreated = true)
                s = s.copy(playerHand = s.playerHand + champCard)
                logs.add("Sa Mạc Trường Tồn tạo ${champCard.template.name} lên tay!")
            }
        }

        // P1115: Ảnh Hưởng Của Taarosh - Tạo Kích Darkin + 1 trang bị ngẫu nhiên
        repeat(s.activePowers.count { it.id == "P1115" }) {
            if (s.playerHand.size < 10) {
                val darkinEquip = CombatEngine.attachItemToHandCard(
                    CombatEngine.createHandInstance(CardCatalog.getCard("card_forged_blade"), isCreated = true),
                    CardCatalog.items.random(rng)
                )
                s = s.copy(playerHand = s.playerHand + darkinEquip)
                logs.add("Ảnh Hưởng Của Taarosh tạo Kích Darkin kèm trang bị lên tay!")
            }
        }

        // P1122: Vượt Ngục! - Tạo 1 lá Vượt Ngục! lên tay
        repeat(s.activePowers.count { it.id == "P1122" }) {
            if (s.playerHand.size < 10) {
                s = s.copy(
                    playerHand = s.playerHand + CombatEngine.createHandInstance(
                        CardCatalog.getCard("card_breakout"),
                        isCreated = true
                    )
                )
                logs.add("Vượt Ngục! được tạo lên tay.")
            }
        }

        // pow_bn_nexus_30: Sinh Mệnh Hư Không (+30 Máu tối đa & Máu hiện tại Nhà Chính)
        val bnNexusCount = s.activePowers.count { it.id == "pow_bn_nexus_30" }
        if (bnNexusCount > 0) {
            val bonusHp = 30 * bnNexusCount
            s = s.copy(
                playerMaxHp = s.playerMaxHp + bonusHp,
                playerNexusHp = s.playerNexusHp + bonusHp
            )
            logs.add("Sinh Mệnh Hư Không: Tăng +$bonusHp Máu Nhà Chính (${s.playerNexusHp}/${s.playerMaxHp})!")
        }

        // pow_bn_replicator_spell: Nhận 1 phép Chậm Máy Sao Chép (1 lá duy nhất)
        if (s.activePowers.any { it.id == "pow_bn_replicator_spell" }) {
            val alreadyHas = s.playerHand.any { it.template.id == "card_may_sao_chep" } ||
                s.playerDrawPile.any { it.template.id == "card_may_sao_chep" }
            if (!alreadyHas && s.playerHand.size < 10) {
                s = s.copy(
                    playerHand = s.playerHand + CombatEngine.createHandInstance(
                        CardCatalog.getCard("card_may_sao_chep"),
                        isFleeting = false,
                        isCreated = true
                    )
                )
                logs.add("Máy Sao Chép: Nhận 1 lá phép Chậm Máy Sao Chép lên tay!")
            }
        }

        return s
    }

    fun onRoundStart(
        state: CombatState,
        isGameStart: Boolean,
        logs: MutableList<String>,
        rng: Random = Random.Default
    ): CombatState {
        var s = state

        // pow_sorcery: Khởi đầu vòng với tối đa 3 Năng Lượng Phép
        if (s.activePowers.any { it.id == "pow_sorcery" }) {
            s = s.copy(playerSpellMana = 3)
        }

        // pow_vitality: Sinh Lực Dồi Dào
        if (s.activePowers.any { it.id == "pow_vitality" }) {
            val healed = minOf(s.playerMaxHp, s.playerNexusHp + 2)
            if (healed > s.playerNexusHp) {
                s = s.copy(playerNexusHp = healed)
                logs.add("Sinh Lực Dồi Dào hồi +2 Máu cho Nhà Chính.")
            }
        }

        // P0112: Thống Trị (Epic)
        if (s.activePowers.any { it.id == "P0112" }) {
            s = CombatEngine.grantPlayerAttackToken(s, logs, "Thống Trị")
        }

        if (isGameStart) {
            s = onGameStart(s, logs, rng)
        }

        // P0064: Đứng Yên Đó! - Làm Choáng kẻ địch mạnh nhất
        repeat(s.activePowers.count { it.id == "P0064" }) {
            val strongestEnemy = s.enemyBoard
                .filter { it.template.type != CardType.LANDMARK }
                .filter { !it.isStunned }
                .maxWithOrNull(compareBy<UnitOnBoard> { it.effectivePower }.thenBy { it.health })
                ?: s.enemyBoard
                    .filter { it.template.type != CardType.LANDMARK }
                    .maxWithOrNull(compareBy<UnitOnBoard> { it.effectivePower }.thenBy { it.health })
            if (strongestEnemy != null) {
                s = CombatEngine.stunEnemyUnit(s, strongestEnemy.instanceId, logs)
                logs.add("Đứng Yên Đó! làm Choáng ${strongestEnemy.template.name}.")
            }
        }

        // P0050: Khoan Đã Nào - Làm Choáng đơn vị mạnh nhất và yếu nhất trên bàn
        repeat(s.activePowers.count { it.id == "P0050" }) {
            val allUnits = (s.playerBoard.map { it to false } + s.enemyBoard.map { it to true })
                .filter { it.first.template.type != CardType.LANDMARK }
            val strongest = allUnits.maxWithOrNull(
                compareBy<Pair<UnitOnBoard, Boolean>> { it.first.effectivePower }.thenBy { it.first.health }
            )
            val weakest = allUnits.minWithOrNull(
                compareBy<Pair<UnitOnBoard, Boolean>> { it.first.effectivePower }.thenBy { it.first.health }
            )
            if (strongest != null) {
                s = CombatEngine.stunUnit(s, strongest.first.instanceId, isEnemy = strongest.second, logs = logs)
            }
            if (weakest != null && weakest.first.instanceId != strongest?.first?.instanceId) {
                s = CombatEngine.stunUnit(s, weakest.first.instanceId, isEnemy = weakest.second, logs = logs)
            }
        }

        // P0109: Những Người Bạn Nhỏ - Triệu hồi 1 Poro 1 tiêu hao ngẫu nhiên
        repeat(s.activePowers.count { it.id == "P0109" }) {
            if (s.playerBoard.size < 6) {
                val poroPool = listOf("card_tough_poro", "card_sumpworks_mapper", "card_lonely_poro", "card_nimble_poro")
                val chosenPoro = CardCatalog.getCard(poroPool.random(rng))
                s = CombatEngine.summonPlayerUnit(s, CombatEngine.createHandInstance(chosenPoro), logs, rng = rng).first
            }
        }

        // P0045: Nguồn Cung Ổn Định - Triệu hồi 1 Thùng Thuốc Độc
        repeat(s.activePowers.count { it.id == "P0045" }) {
            if (s.playerBoard.size < 6) {
                s = CombatEngine.summonPlayerUnit(
                    s,
                    CombatEngine.createHandInstance(CardCatalog.getCard("card_caustic_cask")),
                    logs,
                    rng = rng
                ).first
            }
        }

        // P0043: Luật Nhà - Ban 1 trang bị ngẫu nhiên cho 1 lá bài ngẫu nhiên trên tay
        repeat(s.activePowers.count { it.id == "P0043" }) {
            if (s.playerHand.isNotEmpty()) {
                val idx = rng.nextInt(s.playerHand.size)
                val updatedHand = s.playerHand.toMutableList()
                val targetCard = updatedHand[idx]
                val compatibleItems = CardCatalog.items.filter { item ->
                    isItemCompatibleWithCard(item, targetCard.template)
                }.ifEmpty { CardCatalog.items }
                val upgraded = CombatEngine.attachItemToHandCard(targetCard, compatibleItems.random(rng))
                updatedHand[idx] = upgraded
                s = s.copy(playerHand = updatedHand)
                logs.add("Luật Nhà ban trang bị cho ${upgraded.template.name} trên tay!")
            }
        }

        // P1007: Mệnh Lệnh Biệt Kích - Nếu bạn có Lượt Tấn Công, ban Trinh Sát cho 1 đồng minh ngẫu nhiên
        if (s.playerHasAttackToken && s.activePowers.any { it.id == "P1007" }) {
            val nonLandmarks = s.playerBoard.filter { it.template.type != CardType.LANDMARK }
            val candidate = nonLandmarks.filter { !it.keywords.contains(Keyword.SCOUT) }.randomOrNull(rng)
                ?: nonLandmarks.randomOrNull(rng)
            if (candidate != null) {
                s = s.copy(playerBoard = s.playerBoard.map {
                    if (it.instanceId == candidate.instanceId) it.copy(keywords = it.keywords + Keyword.SCOUT) else it
                })
                logs.add("Mệnh Lệnh Biệt Kích ban Trinh Sát cho ${candidate.template.name}.")
            }
        }

        // P0558: Sương Mù Dịch Chuyển - Nếu có Lượt Tấn Công, triệu hồi Màn Sương Xâm Chiếm kèm trang bị
        if (s.playerHasAttackToken) {
            repeat(s.activePowers.count { it.id == "P0558" }) {
                if (s.playerBoard.size < 6) {
                    val mistCard = CombatEngine.attachItemToHandCard(
                        CombatEngine.createHandInstance(CardCatalog.getCard("card_encroaching_mist"), isCreated = true),
                        CardCatalog.items.random(rng)
                    )
                    s = CombatEngine.summonPlayerUnit(s, mistCard, logs, rng = rng).first
                } else {
                    s = CombatEngine.applyEncroachingMistSummonBuff(s, forPlayer = true, logs = logs)
                }
            }
        }

        // P0555: Bản Chất Biến Ảo - Tạo 1 bài phép Phù Du giá gốc <= 6 thuộc khu vực bộ bài với giá 1 tiêu hao
        repeat(s.activePowers.count { it.id == "P0555" }) {
            if (s.playerHand.size < 10) {
                val regionSpells = CardCatalog.cards.values.filter {
                    it.type == CardType.SPELL && it.cost <= 6 &&
                        (s.deckRegions.isEmpty() || it.region in s.deckRegions) &&
                        it.spellSpeed != com.example.model.SpellSpeed.SKILL
                }.ifEmpty {
                    CardCatalog.cards.values.filter {
                        it.type == CardType.SPELL && it.cost <= 6 &&
                            it.spellSpeed != com.example.model.SpellSpeed.SKILL
                    }
                }
                val spellTmpl = regionSpells.random(rng)
                val createdSpell = CombatEngine.createHandInstance(spellTmpl, isFleeting = true, isCreated = true)
                    .copy(effectiveCost = 1)
                s = s.copy(playerHand = s.playerHand + createdSpell)
                logs.add("Bản Chất Biến Ảo tạo ${spellTmpl.name} (1 NL, Phù Du).")
            }
        }

        // P0933: Tinh Tú Hồi Đáp - Tạo Khuếch Tán Tinh Tú lên tay hoặc giảm 2 tiêu hao nếu đã có
        repeat(s.activePowers.count { it.id == "P0933" }) {
            val existingIdx = s.playerHand.indexOfFirst { it.template.id == "card_astral_diffusion" }
            if (existingIdx >= 0) {
                val updatedHand = s.playerHand.toMutableList()
                val targetCard = updatedHand[existingIdx]
                val newCost = maxOf(0, targetCard.effectiveCost - 2)
                val delta = newCost - targetCard.effectiveCost
                updatedHand[existingIdx] = targetCard.copy(
                    effectiveCost = newCost,
                    modifierNotes = if (delta != 0) targetCard.modifierNotes + com.example.model.CardModifierEntry(
                        source = "Tinh Tú Hồi Đáp",
                        costDelta = delta
                    ) else targetCard.modifierNotes
                )
                s = s.copy(playerHand = updatedHand)
                logs.add("Tinh Tú Hồi Đáp giảm 2 tiêu hao cho Khuếch Tán Tinh Tú!")
            } else if (s.playerHand.size < 10) {
                s = s.copy(
                    playerHand = s.playerHand + CombatEngine.createHandInstance(
                        CardCatalog.getCard("card_astral_diffusion"),
                        isCreated = true
                    )
                )
                logs.add("Tinh Tú Hồi Đáp tạo Khuếch Tán Tinh Tú lên tay.")
            }
        }

        // P0232: Cơn Thịnh Nộ Thể Thăng Hoa - Tạo ngẫu nhiên 1 Địa Danh Đếm Ngược Phù Du lên tay
        repeat(s.activePowers.count { it.id == "P0232" }) {
            if (s.playerHand.size < 10) {
                val countdownLandmarks = CardCatalog.cards.values.filter {
                    it.type == CardType.LANDMARK && it.countdownRounds > 0 && it.id != "card_buried_sun_disc"
                }
                if (countdownLandmarks.isNotEmpty()) {
                    val lm = countdownLandmarks.random(rng)
                    s = s.copy(
                        playerHand = s.playerHand + CombatEngine.createHandInstance(lm, isFleeting = true, isCreated = true)
                    )
                    logs.add("Cơn Thịnh Nộ Thể Thăng Hoa tạo ${lm.name} Phù Du lên tay.")
                }
            }
        }

        // P0750: Úm Ba La Biến! - Biến đổi các đơn vị của bạn thành tùy tùng ngẫu nhiên có giá gốc cao hơn 3
        if (s.activePowers.any { it.id == "P0750" }) {
            val unitIdsToTransform = s.playerBoard
                .filter { it.template.type != CardType.LANDMARK && !isBaronNashorCardId(it.template.id) }
                .map { it.instanceId }
            if (unitIdsToTransform.isNotEmpty()) {
                unitIdsToTransform.forEach { uid ->
                    val currentUnit = s.playerBoard.find { it.instanceId == uid }
                    if (currentUnit != null) {
                        val candidateTmpl = CombatEngine.findRandomFollowerWithDelta(currentUnit.template.cost + 3, rng)
                        s = CombatEngine.transformPlayerUnitToTemplate(s, uid, candidateTmpl, logs)
                    }
                }
                logs.add("Úm Ba La Biến! biến đổi toàn bộ đơn vị của bạn!")
            }
        }

        // P0119: Game Start token check
        if (isGameStart && s.playerHasAttackToken && s.activePowers.any { it.id == "P0119" }) {
            repeat(s.activePowers.count { it.id == "P0119" }) {
                if (s.playerBoard.size < 6) {
                    s = CombatEngine.summonPlayerUnit(
                        s,
                        CombatEngine.createHandInstance(CardCatalog.getCard("card_sapling")),
                        logs
                    ).first
                }
            }
        }

        // pow_bn_round_start_discount_4plus: Giảm 1 tiêu hao cho 1 lá từ 4 tiêu hao trở lên
        repeat(s.activePowers.count { it.id == "pow_bn_round_start_discount_4plus" }) {
            val eligibleIndices = s.playerHand.mapIndexedNotNull { idx, hc ->
                if (s.effectivePlayCost(hc) >= 4 && hc.effectiveCost > 0) idx else null
            }
            if (eligibleIndices.isNotEmpty()) {
                val chosenIdx = eligibleIndices.random(rng)
                val updatedHand = s.playerHand.toMutableList()
                val targetCard = updatedHand[chosenIdx]
                val nextCost = maxOf(0, targetCard.effectiveCost - 1)
                val delta = nextCost - targetCard.effectiveCost
                updatedHand[chosenIdx] = targetCard.copy(
                    effectiveCost = nextCost,
                    modifierNotes = if (delta != 0) {
                        targetCard.modifierNotes + CardModifierEntry(
                            source = "Năng Lượng Trụ Cột",
                            costDelta = delta
                        )
                    } else targetCard.modifierNotes
                )
                s = s.copy(playerHand = updatedHand)
                logs.add("Năng Lượng Trụ Cột: Giảm 1 tiêu hao cho ${targetCard.template.name} trên tay!")
            }
        }

        return s
    }

    // --- 2. ROUND_END ---

    fun onRoundEndDamageAndKills(state: CombatState, logs: MutableList<String>): CombatState {
        var s = state

        // P0035: Giao Tranh Điên Cuồng - Cuối Vòng Đấu: Gây 2 sát thương lên toàn bộ đồng minh
        val p0035Count = s.activePowers.count { it.id == "P0035" }
        if (p0035Count > 0) {
            val dmg = 2 * p0035Count
            s.playerBoard.filter { it.template.type != CardType.LANDMARK }.map { it.instanceId }.forEach { uid ->
                s = CombatEngine.damageUnit(s, uid, isEnemy = false, damage = dmg, isSpell = false, fromAllyEffect = true, logs = logs)
            }
            logs.add("Giao Tranh Điên Cuồng gây $dmg sát thương lên toàn bộ đồng minh.")
        }

        // P0044: An Tử - Cuối Vòng Đấu: Tiêu diệt TẤT CẢ bài quân đang bị thương
        if (s.activePowers.any { it.id == "P0044" }) {
            val injuredPlayers = s.playerBoard.filter { it.template.type != CardType.LANDMARK && it.health < it.maxHealth }.map { it.instanceId }
            val injuredEnemies = s.enemyBoard.filter { it.template.type != CardType.LANDMARK && it.health < it.maxHealth }.map { it.instanceId }
            injuredPlayers.forEach { id -> s = CombatEngine.removeUnit(s, id, isEnemy = false, logs = logs, slainByPlayer = true) }
            injuredEnemies.forEach { id -> s = CombatEngine.removeUnit(s, id, isEnemy = true, logs = logs, slainByPlayer = true) }
            if (injuredPlayers.isNotEmpty() || injuredEnemies.isNotEmpty()) {
                logs.add("An Tử tiêu diệt toàn bộ bài quân đang bị thương!")
            }
        }

        return s
    }

    fun shouldKeepRoundBuffs(state: CombatState): Boolean =
        state.activePowers.any { it.id == "P0093" }

    fun onRoundEndPostAdvance(
        state: CombatState,
        logs: MutableList<String>,
        rng: Random = Random.Default
    ): CombatState {
        var s = state

        // P0938: Bàn Cờ Pandora - Cuối Vòng Đấu: Biến đổi mỗi đồng minh thành 1 bài quân ngẫu nhiên có giá gốc cao hơn 2
        if (s.activePowers.any { it.id == "P0938" }) {
            val unitIdsToTransform = s.playerBoard
                .filter { it.template.type != CardType.LANDMARK && !isBaronNashorCardId(it.template.id) }
                .map { it.instanceId }
            if (unitIdsToTransform.isNotEmpty()) {
                unitIdsToTransform.forEach { uid ->
                    val u = s.playerBoard.find { it.instanceId == uid }
                    if (u != null) {
                        val targetTmpl = CombatEngine.findRandomFollowerWithDelta(u.template.cost + 2, rng)
                        s = CombatEngine.transformPlayerUnitToTemplate(s, uid, targetTmpl, logs)
                    }
                }
                logs.add("Bàn Cờ Pandora biến đổi các đồng minh (+2 tiêu hao)!")
            }
        }

        // P0102: Giảm Giá Chợ Đen - Cuối Vòng Đấu: Giảm 1 tiêu hao của lá bài đắt nhất trên tay bạn
        repeat(s.activePowers.count { it.id == "P0102" }) {
            if (s.playerHand.isNotEmpty()) {
                val maxEntry = s.playerHand.withIndex().maxByOrNull { s.effectivePlayCost(it.value) }
                if (maxEntry != null) {
                    val updatedHand = s.playerHand.toMutableList()
                    val card = maxEntry.value
                    val newCost = maxOf(0, card.effectiveCost - 1)
                    val delta = newCost - card.effectiveCost
                    updatedHand[maxEntry.index] = card.copy(
                        effectiveCost = newCost,
                        modifierNotes = if (delta != 0) card.modifierNotes + com.example.model.CardModifierEntry(
                            source = "Giảm Giá Chợ Đen",
                            costDelta = delta
                        ) else card.modifierNotes
                    )
                    s = s.copy(playerHand = updatedHand)
                    logs.add("Giảm Giá Chợ Đen giảm 1 tiêu hao cho ${card.template.name}.")
                }
            }
        }

        // P0916: Chiếc Hộp Trang Bị Pandora - Cuối Vòng Đấu: Gắn 1 trang bị Thường ngẫu nhiên cho 1 lá trên tay (tối đa 3)
        repeat(s.activePowers.count { it.id == "P0916" }) {
            val commonItems = CardCatalog.items.filter { it.rarity == Rarity.COMMON }
            val eligibleIndices = s.playerHand.mapIndexedNotNull { idx, hc -> if (hc.attachedItems.size < 3) idx else null }
            if (commonItems.isNotEmpty() && eligibleIndices.isNotEmpty()) {
                val chosenIdx = eligibleIndices.random(rng)
                val updatedHand = s.playerHand.toMutableList()
                val targetCard = updatedHand[chosenIdx]
                val compatibleCommon = commonItems.filter { item ->
                    isItemCompatibleWithCard(item, targetCard.template)
                }.ifEmpty { commonItems }
                val upgraded = CombatEngine.attachItemToHandCard(targetCard, compatibleCommon.random(rng))
                updatedHand[chosenIdx] = upgraded
                s = s.copy(playerHand = updatedHand)
                logs.add("Chiếc Hộp Trang Bị Pandora gắn trang bị Thường cho ${upgraded.template.name}!")
            }
        }

        return s
    }

    // --- 3. ON_SUMMON_ALLY & BOARD AURAS ---

    fun applySummonStatModifiers(
        state: CombatState,
        card: HandCardInstance,
        isAllyUnit: Boolean,
        initialPower: Int,
        initialHealth: Int,
        initialKeywords: Set<Keyword>,
        rng: Random = Random.Default
    ): SummonStatModification {
        var power = initialPower
        var health = initialHealth
        var keywords = initialKeywords
        val tmpl = card.template

        if (isAllyUnit) {
            // P0068: Thiên Tài Của Yipp (1-cost -> +2|+2)
            if (tmpl.cost == 1) {
                val p0068Count = state.activePowers.count { it.id == "P0068" }
                if (p0068Count > 0) {
                    power += 2 * p0068Count
                    health += 2 * p0068Count
                }
            }
            if (card.isCreated) {
                // P0375: Kho Bụi Phép (created ally -> +2|+2)
                val p0375Count = state.activePowers.count { it.id == "P0375" }
                if (p0375Count > 0) {
                    power += 2 * p0375Count
                    health += 2 * p0375Count
                }
                // P0350: Sáu Muỗng Đường (created ally -> +3|+1)
                val p0350Count = state.activePowers.count { it.id == "P0350" }
                if (p0350Count > 0) {
                    power += 3 * p0350Count
                    health += 1 * p0350Count
                }
            }
            // P0914: Cấy Ghép Điều Khiển Học (+1|+1 per attached item, max 3)
            val p0914Count = state.activePowers.count { it.id == "P0914" }
            if (p0914Count > 0) {
                val itemBonus = minOf(3, card.attachedItems.size) * p0914Count
                power += itemBonus
                health += itemBonus
            }
            // pow_bn_five_cost_scaling: Quân 5+ tiêu hao nhận +1|+1 cho mỗi quân 1-2 tiêu hao đã triệu hồi
            if (tmpl.cost >= 5 && state.playerOneTwoCostSummonedCount > 0) {
                val p5ScalingCount = state.activePowers.count { it.id == "pow_bn_five_cost_scaling" }
                if (p5ScalingCount > 0) {
                    val scalingBonus = state.playerOneTwoCostSummonedCount * p5ScalingCount
                    power += scalingBonus
                    health += scalingBonus
                }
            }
        }

        // P0451: Quảng Trường Vĩ Đại Hơn (+2|+2, Thách Đấu, 1 từ khóa ngẫu nhiên trong vòng này)
        var grandPlazaBonusPow = 0
        var grandPlazaBonusHp = 0
        val grandPlazaAddedKws = mutableSetOf<Keyword>()
        if (isAllyUnit && state.activePowers.any { it.id == "P0451" }) {
            val count = state.activePowers.count { it.id == "P0451" }
            grandPlazaBonusPow = 2 * count
            grandPlazaBonusHp = 2 * count
            power += grandPlazaBonusPow
            health += grandPlazaBonusHp
            if (!keywords.contains(Keyword.CHALLENGER)) {
                keywords = keywords + Keyword.CHALLENGER
                grandPlazaAddedKws.add(Keyword.CHALLENGER)
            }
            val availableKws = Keyword.sharablePool.filterNot { it in keywords }
            val extraKw = (availableKws.ifEmpty { Keyword.sharablePool }).random(rng)
            if (!keywords.contains(extraKw)) {
                keywords = keywords + extraKw
                grandPlazaAddedKws.add(extraKw)
            }
        }

        return SummonStatModification(
            power = power,
            health = health,
            keywords = keywords,
            grandPlazaBonusPow = grandPlazaBonusPow,
            grandPlazaBonusHp = grandPlazaBonusHp,
            grandPlazaAddedKeywords = grandPlazaAddedKws
        )
    }

    fun applyPlayerBoardAuras(unit: UnitOnBoard, state: CombatState): UnitOnBoard {
        if (unit.template.type == CardType.LANDMARK) return unit
        var power = unit.power
        var health = unit.health
        var maxHealth = unit.maxHealth
        var keywords = unit.keywords

        // P0038: Đồng minh có +3|+3, Áp Đảo và Không Thể Chặn Đòn
        val p0038Count = state.activePowers.count { it.id == "P0038" }
        if (p0038Count > 0) {
            power += 3 * p0038Count
            health += 3 * p0038Count
            maxHealth += 3 * p0038Count
            keywords = keywords + Keyword.OVERWHELM + Keyword.CANT_BLOCK
        }
        // P0035: Đồng minh có +2|+2
        val p0035Count = state.activePowers.count { it.id == "P0035" }
        if (p0035Count > 0) {
            power += 2 * p0035Count
            health += 2 * p0035Count
            maxHealth += 2 * p0035Count
        }
        // P0699: Khiên Ánh Dương (Daybreak allies have Tough)
        if (keywords.contains(Keyword.DAYBREAK) && state.activePowers.any { it.id == "P0699" }) {
            keywords = keywords + Keyword.TOUGH
        }
        // pow_bn_allies_overwhelm: Đồng minh có Áp Đảo
        if (state.activePowers.any { it.id == "pow_bn_allies_overwhelm" }) {
            keywords = keywords + Keyword.OVERWHELM
        }
        // Nasus slay aura (+1|+1 per enemy slain this match)
        if (unit.template.id == "card_nasus" && state.playerSlainCount > 0) {
            power += state.playerSlainCount
            health += state.playerSlainCount
            maxHealth += state.playerSlainCount
        }

        return unit.copy(
            power = power,
            health = health,
            maxHealth = maxHealth,
            keywords = keywords
        )
    }

    fun boardAuraStatBonus(unit: UnitOnBoard, state: CombatState): Int {
        val oldTmpl = unit.template
        val oldP0038Count = if (oldTmpl.type != CardType.LANDMARK) state.activePowers.count { it.id == "P0038" } else 0
        val oldP0035Count = if (oldTmpl.type != CardType.LANDMARK) state.activePowers.count { it.id == "P0035" } else 0
        val oldNasusBonus = if (oldTmpl.id == "card_nasus" && !unit.isSilenced) state.playerSlainCount else 0
        return 3 * oldP0038Count + 2 * oldP0035Count + oldNasusBonus
    }

    fun lostToughOnlyFromP0699(
        existing: UnitOnBoard,
        newTemplate: CardTemplate,
        state: CombatState
    ): Boolean =
        existing.template.keywords.contains(Keyword.DAYBREAK) &&
            !newTemplate.keywords.contains(Keyword.DAYBREAK) &&
            state.activePowers.any { it.id == "P0699" } &&
            !(state.championId == "champ_garen" && state.starLevel >= 4) &&
            existing.attachedItems.none { it.allGrantedKeywords.contains(Keyword.TOUGH) } &&
            (existing.equippedGear?.keywords?.contains(Keyword.TOUGH) != true) &&
            existing.supportKeyword != Keyword.TOUGH

    fun shareKeywordsOnSummon(state: CombatState, summonedUnit: UnitOnBoard): List<UnitOnBoard> {
        if (state.activePowers.none { it.id == "P0115" }) return state.playerBoard
        val sharable = summonedUnit.keywords.filter { it.isSharablePositive }.toSet()
        if (sharable.isEmpty()) return state.playerBoard
        return state.playerBoard.map { existing ->
            if (existing.template.type != CardType.LANDMARK) {
                existing.copy(keywords = existing.keywords + sharable)
            } else existing
        }
    }

    fun onPostAllySummonEffects(
        state: CombatState,
        unitId: String,
        summonedUnit: UnitOnBoard,
        isAllyUnit: Boolean,
        logs: MutableList<String>,
        rng: Random = Random.Default
    ): CombatState {
        var s = state
        val tmpl = summonedUnit.template

        // P0699: Khi 1 đồng minh kích hoạt Hừng Đông, ban +0|+1 cho toàn bộ đồng minh
        if (isAllyUnit && summonedUnit.keywords.contains(Keyword.DAYBREAK) && s.playerCardsPlayedThisRound == 1) {
            val p0699Count = s.activePowers.count { it.id == "P0699" }
            if (p0699Count > 0) {
                s = s.copy(playerBoard = s.playerBoard.map { u ->
                    if (u.template.type != CardType.LANDMARK) {
                        u.copy(health = u.health + p0699Count, maxHealth = u.maxHealth + p0699Count)
                    } else u
                })
                logs.add("Khiên Ánh Dương ban +0|+$p0699Count cho toàn bộ đồng minh!")
            }
        }

        // P0063: Màn Chào Sân Bùng Nổ - Gây 1 sát thương lên Nhà Chính địch khi triệu hồi đồng minh
        if (isAllyUnit && s.activePowers.any { it.id == "P0063" }) {
            val p0063Count = s.activePowers.count { it.id == "P0063" }
            s = CombatEngine.dealDamageToEnemyNexus(s, p0063Count, logs)
            logs.add("Màn Chào Sân Bùng Nổ gây $p0063Count sát thương lên Nhà Chính địch!")
        }

        // Zed Sao Bổ Trợ 2 (Nhát Chém Âm Ảnh): Nếu vòng trước đã gây sát thương Nhà Chính địch,
        // đồng minh đầu tiên triệu hồi trong vòng này gây sát thương bằng Sức Mạnh của nó lên Nhà Chính địch.
        if (isAllyUnit && tmpl.type != CardType.LANDMARK) {
            val prevSummonCount = s.playerAlliesSummonedThisRound
            s = s.copy(playerAlliesSummonedThisRound = prevSummonCount + 1)
            if (prevSummonCount == 0 &&
                s.enemyNexusDamagedLastRound &&
                s.unlockedConstellationNodes.contains("zed_bonus_star_2")
            ) {
                val liveUnit = s.playerBoard.find { it.instanceId == unitId } ?: summonedUnit
                val dmg = maxOf(0, liveUnit.effectivePower)
                if (dmg > 0) {
                    s = CombatEngine.dealDamageToEnemyNexus(s, dmg, logs)
                    logs.add("Nhát Chém Âm Ảnh (Sao Bổ Trợ): ${liveUnit.template.name} gây $dmg sát thương lên Nhà Chính địch!")
                }
            }
        }

        // P0232: Cơn Thịnh Nộ Thể Thăng Hoa - Đẩy nhanh Địa Danh Đếm Ngược 2 vòng khi triệu hồi
        if (tmpl.type == CardType.LANDMARK && tmpl.countdownRounds > 0 && s.activePowers.any { it.id == "P0232" }) {
            val advanceAmt = 2 * s.activePowers.count { it.id == "P0232" }
            val currentLm = s.playerBoard.find { it.instanceId == unitId }
            if (currentLm != null) {
                val rem = currentLm.countdownRemaining - advanceAmt
                if (rem <= 0) {
                    s = s.copy(playerBoard = s.playerBoard.filterNot { it.instanceId == unitId })
                    s = CombatEngine.completeCountdownLandmark(s, currentLm, logs)
                } else {
                    s = s.copy(playerBoard = s.playerBoard.map {
                        if (it.instanceId == unitId) it.copy(countdownRemaining = rem) else it
                    })
                    logs.add("Cơn Thịnh Nộ Thể Thăng Hoa đẩy nhanh ${tmpl.name} ($rem vòng còn lại).")
                }
            }
        }

        // Lissandra 3★: Khi triệu hồi Địa Danh, đẩy nhanh tất cả Địa Danh đồng minh 1 vòng & giảm 1 tiêu hao lá đắt nhất trên tay
        if (tmpl.type == CardType.LANDMARK && s.championId == "champ_lissandra" && s.starLevel >= 3) {
            s = triggerLissandra3StarAdvanceAndDiscount(s, logs, "Triệu hồi ${tmpl.name}", rng)
        }

        // R0191 (Song Trảo Bóng Tối): Nếu người mang là Zed, kích hoạt kể cả khi Zed không trên sân
        if (isAllyUnit && tmpl.id == "card_living_shadow") {
            s = triggerZedRelicOnLivingShadowSummon(s, unitId, logs, rng)
        }

        if (isAllyUnit) {
            s = onOneTwoCostAllySummoned(s, tmpl, logs)
            s = applyMordekaiser3StarDeathlessBuff(s, unitId, logs)
        }

        return s
    }

    fun onOneTwoCostAllySummoned(
        state: CombatState,
        summonedTemplate: CardTemplate,
        logs: MutableList<String>
    ): CombatState {
        if (summonedTemplate.type == CardType.LANDMARK || summonedTemplate.cost !in 1..2) {
            return state
        }
        var s = state.copy(playerOneTwoCostSummonedCount = state.playerOneTwoCostSummonedCount + 1)
        val p5Count = s.activePowers.count { it.id == "pow_bn_five_cost_scaling" }
        if (p5Count <= 0) return s
        var buffedFivePlus = 0
        val updatedBoard = s.playerBoard.map { u ->
            if (u.template.type != CardType.LANDMARK && u.template.cost >= 5) {
                buffedFivePlus++
                RoundEngine.applyPluckyPoroEmpowerment(
                    u.copy(
                        power = u.power + p5Count,
                        health = u.health + p5Count,
                        maxHealth = u.maxHealth + p5Count,
                        modifierNotes = u.modifierNotes + CardModifierEntry(
                            source = "Sức Mạnh Khổng Lồ",
                            powerDelta = p5Count,
                            healthDelta = p5Count
                        )
                    )
                )
            } else u
        }
        if (buffedFivePlus > 0) {
            s = s.copy(playerBoard = updatedBoard)
            logs.add("Sức Mạnh Khổng Lồ: $buffedFivePlus đồng minh 5+ tiêu hao trên sân nhận +$p5Count|+$p5Count vĩnh viễn!")
        }
        return s
    }

    fun triggerZedRelicOnLivingShadowSummon(
        state: CombatState,
        unitId: String,
        logs: MutableList<String>,
        rng: Random = Random.Default
    ): CombatState {
        if (state.championId != "champ_zed") return state
        val shadowRelicCount = state.equippedRelics.count { it.id == "R0191" }
        if (shadowRelicCount <= 0) return state

        var s = state.copy(
            playerLivingShadowStatBonus = state.playerLivingShadowStatBonus + shadowRelicCount,
            playerBoard = state.playerBoard.map { u ->
                if (u.template.id == "card_living_shadow") {
                    RoundEngine.applyPluckyPoroEmpowerment(
                        u.copy(
                            power = u.power + shadowRelicCount,
                            health = u.health + shadowRelicCount,
                            maxHealth = u.maxHealth + shadowRelicCount,
                            modifierNotes = u.modifierNotes + com.example.model.CardModifierEntry(
                                source = "Song Trảo Bóng Tối",
                                powerDelta = shadowRelicCount,
                                healthDelta = shadowRelicCount
                            )
                        )
                    )
                } else u
            }
        )
        logs.add("Song Trảo Bóng Tối ban +$shadowRelicCount|+$shadowRelicCount cho đồng minh Phân Thân Bóng Tối ở mọi nơi!")

        if (!s.livingShadowRandomKeywordGrantedThisRound) {
            val liveUnit = s.playerBoard.find { it.instanceId == unitId }
            if (liveUnit != null) {
                val pool = Keyword.sharablePool.filterNot { it in liveUnit.keywords }.ifEmpty { Keyword.sharablePool }
                val rolledKw = pool.random(rng)
                var spiritDelta = 0
                val nextImpactStacks = if (rolledKw == Keyword.IMPACT) liveUnit.impactStacks + 1 else liveUnit.impactStacks
                val nextSpiritStacks = if (rolledKw == Keyword.SPIRIT) {
                    spiritDelta = 1
                    liveUnit.spiritStacks + 1
                } else liveUnit.spiritStacks
                val updatedUnit = RoundEngine.applyPluckyPoroEmpowerment(
                    liveUnit.copy(
                        power = liveUnit.power + spiritDelta,
                        health = liveUnit.health + spiritDelta,
                        maxHealth = liveUnit.maxHealth + spiritDelta,
                        keywords = liveUnit.keywords + rolledKw,
                        impactStacks = nextImpactStacks,
                        spiritStacks = nextSpiritStacks,
                        hasBarrier = liveUnit.hasBarrier || rolledKw == Keyword.BARRIER,
                        hasSpellShield = liveUnit.hasSpellShield || rolledKw == Keyword.SPELLSHIELD,
                        hasDeathless = liveUnit.hasDeathless || rolledKw == Keyword.DEATHLESS,
                        modifierNotes = liveUnit.modifierNotes + com.example.model.CardModifierEntry(
                            source = "Song Trảo Bóng Tối",
                            powerDelta = spiritDelta,
                            healthDelta = spiritDelta,
                            detail = rolledKw.displayName
                        )
                    )
                )
                s = s.copy(
                    playerBoard = s.playerBoard.map { if (it.instanceId == unitId) updatedUnit else it },
                    livingShadowRandomKeywordGrantedThisRound = true,
                    playerUniqueKeywordsSeen = if (rolledKw.isSharablePositive) {
                        s.playerUniqueKeywordsSeen + rolledKw
                    } else s.playerUniqueKeywordsSeen
                )
                logs.add("Song Trảo Bóng Tối ban đặc điểm ${rolledKw.displayName} cho ${liveUnit.template.name} đầu tiên trong vòng!")
            }
        }
        return s
    }

    // --- 4. ON_PLAY_CARD ---

    fun shouldPayFirstCardWithHealth(state: CombatState): Boolean =
        state.playerCardsPlayedThisRound == 0 && state.activePowers.any { it.id == "P0752" }

    fun onCreatedCardPlayed(
        state: CombatState,
        card: HandCardInstance,
        logs: MutableList<String>
    ): CombatState {
        if (!card.isCreated) return state
        val p0329Count = state.activePowers.count { it.id == "P0329" }
        if (p0329Count <= 0) return state
        logs.add("Ánh Hào Quang Tinh Tú giảm $p0329Count tiêu hao Tướng ở mọi nơi!")
        return state.copy(playerChampionCostReductionEverywhere = state.playerChampionCostReductionEverywhere + p0329Count)
    }

    fun onAfterUnitSummonedFromHand(
        state: CombatState,
        card: HandCardInstance,
        playedUnitId: String?,
        wasNightfall: Boolean,
        logs: MutableList<String>,
        rng: Random = Random.Default,
        wasCostReduced: Boolean = false
    ): CombatState {
        var s = state

        // P1010: Nhịp Điệu Tuyệt Vọng (Màn Đêm: Yểm 2 U Ám lên kẻ địch yếu nhất)
        if (wasNightfall &&
            (card.template.type == CardType.UNIT || card.template.type == CardType.CHAMPION) &&
            s.activePowers.any { it.id == "P1010" }
        ) {
            repeat(s.activePowers.count { it.id == "P1010" }) {
                val weakestEnemy = s.enemyBoard
                    .filter { it.template.type != CardType.LANDMARK }
                    .minWithOrNull(compareBy<UnitOnBoard> { it.effectivePower }.thenBy { it.health })
                if (weakestEnemy != null) {
                    s = CombatEngine.applyGloom(s, weakestEnemy.instanceId, isEnemy = true, stacks = 2, isSpell = false, logs = logs)
                }
            }
        }

        // P0897: Thanh Kiếm Darkin khi đánh ra Darkin
        if (playedUnitId != null && card.template.isDarkin && s.activePowers.any { it.id == "P0897" }) {
            s = triggerDarkinStrikePower(s, playedUnitId, logs)
        }

        // P0329: Ánh Hào Quang Tinh Tú - Khi đánh ra 1 Tướng, Thăng Cấp cho Tướng đó
        if (card.template.isChampion && playedUnitId != null && s.activePowers.any { it.id == "P0329" }) {
            s = CombatEngine.levelUpSpecificChampion(s, playedUnitId, logs)
        }

        // Vladimir 3★ – Xung Kích Đỏ Thẫm II: Khi bạn đánh ra một đồng minh, hút 1 máu từ bài đó
        if (playedUnitId != null &&
            (card.template.type == CardType.UNIT || card.template.type == CardType.CHAMPION) &&
            s.championId == "champ_vladimir" &&
            s.starLevel >= 3
        ) {
            val playedAlly = s.playerBoard.find { it.instanceId == playedUnitId && it.template.type != CardType.LANDMARK }
            if (playedAlly != null) {
                val (afterDrain, actualDrained) = CombatResolutionEngine.damageUnitWithResult(
                    state = s,
                    unitId = playedAlly.instanceId,
                    isEnemy = false,
                    damage = 1,
                    isSpell = false,
                    fromAllyEffect = true,
                    logs = logs,
                    rng = rng
                )
                s = if (actualDrained > 0) {
                    CombatResolutionEngine.applyLifesteal(afterDrain, forPlayer = true, dmg = actualDrained)
                } else {
                    afterDrain
                }
                if (actualDrained > 0) {
                    logs.add("Xung Kích Đỏ Thẫm II (Vladimir 3★): Hút $actualDrained Máu từ ${playedAlly.template.name} hồi cho Nhà Chính!")
                }
            }
        }

        // Zed 3★ – Bóng Ma Phục Kích: Khi triệu hồi đồng minh đã được giảm tiêu hao từ tay, lập tức Đánh kẻ địch yếu nhất (ưu tiên Tử Ấn)
        if (wasCostReduced &&
            playedUnitId != null &&
            (card.template.type == CardType.UNIT || card.template.type == CardType.CHAMPION) &&
            s.championId == "champ_zed" &&
            s.starLevel >= 3
        ) {
            val playedAlly = s.playerBoard.find { it.instanceId == playedUnitId && it.template.type != CardType.LANDMARK }
            val targetEnemy = s.enemyBoard
                .filter { it.template.type != CardType.LANDMARK }
                .minWithOrNull(
                    compareByDescending<UnitOnBoard> { it.hasDeathMark }
                        .thenBy { it.effectivePower }
                        .thenBy { it.health }
                )
            if (playedAlly != null && targetEnemy != null && playedAlly.strikePower > 0) {
                logs.add("Bóng Ma Phục Kích (3★): ${playedAlly.template.name} lập tức Đánh ${targetEnemy.template.name}!")
                s = CombatResolutionEngine.performNonCombatStrike(
                    state = s,
                    strikerId = playedAlly.instanceId,
                    strikerIsPlayer = true,
                    targetId = targetEnemy.instanceId,
                    targetIsEnemy = true,
                    logs = logs,
                    rng = rng
                )
            }
        }

        return s
    }

    fun onPostUnitPlayPowerEffects(
        state: CombatState,
        card: HandCardInstance,
        playedUnitId: String?,
        payWithHealth: Boolean,
        logs: MutableList<String>,
        rng: Random = Random.Default
    ): Pair<CombatState, Boolean> {
        var s = state

        // P0752: Lời Nguyền Toàn Tri - Sao chép lá bài đầu tiên dùng mỗi vòng
        if (payWithHealth && s.playerBoard.size < 6) {
            val (copyState, copyUnitId) = CombatEngine.summonPlayerUnit(s, card.copy(isCreated = true), logs, rng = rng)
            s = copyState
            if (card.template.isChampion && copyUnitId != null && s.activePowers.any { it.id == "P0329" }) {
                s = CombatEngine.levelUpSpecificChampion(s, copyUnitId, logs)
            }
        }

        // P0385: Dòng Thời Gian Hội Tụ - Lần đầu dùng 1 tùy tùng mỗi vòng, chọn 1 trong 3 tùy tùng có tiêu hao +3
        val timelineTargetId = playedUnitId?.takeIf { uid ->
            card.template.type == CardType.UNIT &&
                !isBaronNashorCardId(card.template.id) &&
                s.followersPlayedThisRound == 0 &&
                s.activePowers.any { it.id == "P0385" } &&
                s.playerBoard.any { it.instanceId == uid && !isBaronNashorCardId(it.template.id) }
        }

        if (card.template.type == CardType.UNIT) {
            s = s.copy(followersPlayedThisRound = s.followersPlayedThisRound + 1)
        }

        if (timelineTargetId != null) {
            val optionIds = CombatEngine.pickThreeFollowerTransformOptions(card.template.cost + 3, rng)
            s = s.copy(pendingTransformChoice = PendingFollowerTransform(timelineTargetId, optionIds))
            logs.add("Dòng Thời Gian Hội Tụ: Chọn 1 trong 3 tùy tùng để biến đổi ${card.template.name}!")
            return s to true
        }

        return s to false
    }

    fun computeEquipmentP0914Bonus(
        state: CombatState,
        host: UnitOnBoard,
        hadPreviousGear: Boolean
    ): Int {
        val p0914Count = state.activePowers.count { it.id == "P0914" }
        if (p0914Count <= 0) return 0
        val prevP0914Items = minOf(3, host.attachedItems.size + if (hadPreviousGear) 1 else 0)
        val newP0914Items = minOf(3, host.attachedItems.size + 1)
        return (newP0914Items - prevP0914Items) * p0914Count
    }

    fun onEquipmentPlayed(
        state: CombatState,
        card: HandCardInstance,
        hostId: String,
        logs: MutableList<String>
    ): CombatState {
        return if (card.template.isDarkin && state.activePowers.any { it.id == "P0897" }) {
            triggerDarkinStrikePower(state, hostId, logs)
        } else {
            state
        }
    }

    fun onSpellPlayed(
        state: CombatState,
        card: HandCardInstance,
        cost: Int,
        logs: MutableList<String>
    ): CombatState {
        var s = state

        if (card.template.type == CardType.SPELL) {
            var crystalBuffed = 0
            val updatedBoard = s.playerBoard.map { u ->
                val crystalGain = if (!u.isSilenced && u.template.type != CardType.LANDMARK) {
                    u.attachedItems.sumOf { it.onSpellPlayedSelfBuff }
                } else 0
                if (crystalGain > 0) {
                    crystalBuffed += 1
                    RoundEngine.applyPluckyPoroEmpowerment(
                        u.copy(
                            power = u.power + crystalGain,
                            health = u.health + crystalGain,
                            maxHealth = u.maxHealth + crystalGain
                        )
                    )
                } else u
            }
            if (crystalBuffed > 0) {
                s = s.copy(playerBoard = updatedBoard)
                logs.add("Pha Lê Tụ Điểm ban +1|+1 cho $crystalBuffed đơn vị khi bạn dùng phép!")
            }
        }

        // P1006: Năng Lượng Tái Tạo - Lần đầu dùng bài phép >= 6 tiêu hao mỗi vòng, hồi lại Năng Lượng
        if (card.template.type == CardType.SPELL &&
            cost >= 6 &&
            !s.renewingPowerUsedThisRound &&
            s.activePowers.any { it.id == "P1006" }
        ) {
            val cap = maxOf(s.playerMaxMana, s.playerMana).coerceIn(1, 10)
            s = s.copy(
                playerMana = minOf(cap, s.playerMana + cost),
                renewingPowerUsedThisRound = true
            )
            logs.add("Năng Lượng Tái Tạo hồi lại $cost Năng Lượng!")
        }

        // P0047: Giấy Phép Hội Pháp Sư - Tạo 1 Cầu Vồng Tối Thượng Phù Du khi dùng bài phép khác
        if (card.template.type == CardType.SPELL &&
            card.template.id != "card_final_spark" &&
            s.activePowers.any { it.id == "P0047" } &&
            s.playerHand.size < 10
        ) {
            val sparkCard = if (s.championId == "champ_lux") {
                RoundEngine.createLuxFinalSparkHandCard(s)
            } else {
                CombatEngine.createHandInstance(
                    CardCatalog.getCard("card_final_spark"),
                    isFleeting = true,
                    isCreated = true
                )
            }
            s = s.copy(
                playerHand = s.playerHand + sparkCard
            )
            logs.add("Giấy Phép Hội Pháp Sư tạo 1 Cầu Vồng Tối Thượng lên tay!")
        }

        // P0997: Mề Đay Hồi Sinh - Khi dùng Đổi Thế Võ, hồi 2 Máu Nhà Chính và 1 Năng Lượng Phép
        if ((card.template.id == "card_stance_swap" || card.template.effectType == CardEffectType.STANCE_SWAP_EFFECT) &&
            s.activePowers.any { it.id == "P0997" }
        ) {
            s = s.copy(
                playerNexusHp = minOf(s.playerMaxHp, s.playerNexusHp + 2),
                playerSpellMana = minOf(3, s.playerSpellMana + 1)
            )
            logs.add("Mề Đay Hồi Sinh hồi 2 Máu Nhà Chính và 1 Năng Lượng Phép!")
        }

        // P0888: Bài Học Thứ Hai - Hoạt hóa bài phép chỉ nhắm vào đồng minh
        if (card.template.type == CardType.SPELL &&
            s.activePowers.any { it.id == "P0888" } &&
            CombatEngine.isAllyOnlySpell(s, card.template) &&
            s.playerBoard.size < 6
        ) {
            val stat = maxOf(1, card.template.cost)
            val animatedTmpl = CardCatalog.getCard("card_animated_spell")
            val animatedCard = CombatEngine.createHandInstance(animatedTmpl, isCreated = true).copy(
                bonusPower = maxOf(0, stat - animatedTmpl.basePower),
                bonusHealth = maxOf(0, stat - animatedTmpl.baseHealth)
            )
            s = CombatEngine.summonPlayerUnit(s, animatedCard, logs).first
            logs.add("Bài Học Thứ Hai hoạt hóa ${card.template.name} thành quân $stat|$stat!")
        }

        return s
    }

    fun resolveSingleTargetSpellShareId(
        state: CombatState,
        card: HandCardInstance,
        targetUnitId: String?
    ): String? {
        if (card.template.type != CardType.SPELL ||
            CombatEngine.requiredPlayerTargetCount(card.template) != 1 ||
            targetUnitId == null ||
            state.playerBoard.none { it.instanceId == targetUnitId && it.template.type != CardType.LANDMARK } ||
            state.activePowers.none { it.id == "P0118" }
        ) {
            return null
        }
        return state.playerBoard
            .filter { it.instanceId != targetUnitId && it.template.type != CardType.LANDMARK }
            .minWithOrNull(compareBy<UnitOnBoard> { it.effectivePower }.thenBy { it.health })
            ?.instanceId
    }

    // --- 5. ON_ALLY_DEATH ---

    fun onAllyDeath(
        state: CombatState,
        deadUnit: UnitOnBoard,
        logs: MutableList<String>,
        rng: Random = Random.Default
    ): CombatState {
        var s = state

        // P0378: Kế Thừa - Ban Sức Mạnh của đồng minh hy sinh cho 1 bài quân trên tay
        repeat(s.activePowers.count { it.id == "P0378" }) {
            val allyPow = maxOf(0, deadUnit.effectivePower)
            if (allyPow > 0) {
                val unitIndices = s.playerHand.mapIndexedNotNull { i, hc ->
                    if (hc.template.type == CardType.UNIT || hc.template.type == CardType.CHAMPION) i else null
                }
                if (unitIndices.isNotEmpty()) {
                    val chosenIdx = unitIndices.random(rng)
                    val updatedHand = s.playerHand.toMutableList()
                    val chosenCard = updatedHand[chosenIdx]
                    updatedHand[chosenIdx] = chosenCard.copy(bonusPower = chosenCard.bonusPower + allyPow)
                    s = s.copy(playerHand = updatedHand)
                    logs.add("Kế Thừa ban +$allyPow|+0 cho ${chosenCard.template.name} trên tay!")
                }
            }
        }

        // P1011: Cái Giá Của Sự Trả Thù - Gây 1 sát thương lên Nhà Chính địch
        val p1011Count = s.activePowers.count { it.id == "P1011" }
        if (p1011Count > 0) {
            s = CombatEngine.dealDamageToEnemyNexus(s, p1011Count, logs)
            logs.add("Cái Giá Của Sự Trả Thù gây $p1011Count sát thương lên Nhà Chính địch!")
        }

        s = triggerZedEphemeralAllyDeath(s, deadUnit, logs, rng)
        s = triggerRekSaiXersaiAllyDeath(s, deadUnit, logs)

        return s
    }

    fun triggerRekSaiXersaiAllyDeath(
        state: CombatState,
        deadUnit: UnitOnBoard,
        logs: MutableList<String>
    ): CombatState {
        if (state.championId != "champ_reksai" ||
            state.starLevel < 2 ||
            deadUnit.template.type == CardType.LANDMARK ||
            !deadUnit.template.isXersai()
        ) {
            return state
        }
        val deadTemplateId = deadUnit.template.id
        val nextBonuses = state.playerXersaiDeathHealthBonuses +
            (deadTemplateId to ((state.playerXersaiDeathHealthBonuses[deadTemplateId] ?: 0) + 1))
        val updatedBoard = state.playerBoard.map { u ->
            if (u.template.id == deadTemplateId) {
                RoundEngine.applyPluckyPoroEmpowerment(
                    u.copy(
                        health = u.health + 1,
                        maxHealth = u.maxHealth + 1
                    )
                )
            } else {
                u
            }
        }
        var discountedCount = 0
        val updatedHand = state.playerHand.map { hc ->
            if (hc.template.id == deadTemplateId) {
                val nextCost = maxOf(0, hc.effectiveCost - 1)
                val costDelta = nextCost - hc.effectiveCost
                if (costDelta != 0) discountedCount++
                hc.copy(
                    effectiveCost = nextCost,
                    modifierNotes = if (costDelta != 0) {
                        hc.modifierNotes + CardModifierEntry(
                            source = "Pow 2★ Rek'Sai (Di Truyền Hư Không)",
                            costDelta = costDelta
                        )
                    } else {
                        hc.modifierNotes
                    }
                )
            } else {
                hc
            }
        }
        logs.add(
            buildString {
                append("Di Truyền Hư Không (2★): ${deadUnit.template.name} hy sinh — ban +0|+1 Ở Mọi Nơi cho bản sao của nó")
                if (discountedCount > 0) {
                    append(" và giảm 1 tiêu hao cho $discountedCount bản sao trên tay")
                }
                append("!")
            }
        )
        return state.copy(
            playerXersaiDeathHealthBonuses = nextBonuses,
            playerBoard = updatedBoard,
            playerHand = updatedHand
        )
    }

    fun onPlayerPredict(
        state: CombatState,
        logs: MutableList<String>,
        rng: Random = Random.Default
    ): CombatState {
        if (state.playerPredictTriggeredThisRound ||
            state.championId != "champ_reksai" ||
            state.starLevel < 1 ||
            state.playerWon != null
        ) {
            return state
        }
        val activeRng = CombatEngine.resolveRng(state, rng)
        var s = state.copy(playerPredictTriggeredThisRound = true)
        if (s.playerBoard.size >= 6) {
            val label = if (s.starLevel >= 3) "Bầy Đàn Tiến Hóa (3★)" else "Tiếng Gọi Bầy Đàn (1★)"
            logs.add("$label: Hàng chờ đã đầy (6/6), không thể triệu hồi Xer'sai Mới Nở!")
            return s
        }
        val hatchling = RoundEngine.createHandInstance(
            CardCatalog.getCard("card_xersai_moi_no"),
            isCreated = true
        )
        val (afterSummon, summonedId) = SpellResolver.summonPlayerUnit(
            state = s,
            card = hatchling,
            logs = logs,
            rng = activeRng
        )
        s = afterSummon
        if (summonedId == null) return s
        if (s.starLevel < 3) {
            logs.add("Tiếng Gọi Bầy Đàn (1★): Triệu hồi 1 Xer'sai Mới Nở!")
            val liveHatchling = s.playerBoard.find { it.instanceId == summonedId }
            return s.copy(
                lastPredictSummonEvent = PredictSummonEventRecord(
                    eventId = "predict_summon_${CombatEngine.generateId()}",
                    unitInstanceId = summonedId,
                    cardId = hatchling.template.id,
                    power = liveHatchling?.effectivePower ?: hatchling.template.basePower,
                    health = liveHatchling?.health ?: hatchling.template.baseHealth,
                    isEvolvedStrike = false
                )
            )
        }

        logs.add("Bầy Đàn Tiến Hóa (3★): Triệu hồi 1 Xer'sai Mới Nở!")
        val weakestEnemy = s.enemyBoard
            .filter { it.template.type != CardType.LANDMARK }
            .minWithOrNull(
                compareBy<UnitOnBoard> { it.effectivePower }
                    .thenBy { it.health }
                    .thenBy { it.template.cost }
            )
        if (weakestEnemy != null && s.playerBoard.any { it.instanceId == summonedId }) {
            s = CombatResolutionEngine.performNonCombatStrike(
                state = s,
                strikerId = summonedId,
                strikerIsPlayer = true,
                targetId = weakestEnemy.instanceId,
                targetIsEnemy = true,
                logs = logs,
                rng = activeRng
            )
            logs.add("Bầy Đàn Tiến Hóa (3★): Xer'sai Mới Nở Ra Đòn vào ${weakestEnemy.template.name}!")
        }
        val liveHatchling = s.playerBoard.find { it.instanceId == summonedId }
        val eventRecord = PredictSummonEventRecord(
            eventId = "predict_summon_${CombatEngine.generateId()}",
            unitInstanceId = summonedId,
            cardId = hatchling.template.id,
            power = liveHatchling?.effectivePower ?: hatchling.template.basePower,
            health = liveHatchling?.health ?: hatchling.template.baseHealth,
            isEvolvedStrike = true
        )
        s = s.copy(
            lastPredictSummonEvent = eventRecord,
            reksai3StarPendingUnitIds = if (liveHatchling != null) {
                s.reksai3StarPendingUnitIds + summonedId
            } else {
                s.reksai3StarPendingUnitIds
            }
        )
        return s
    }

    fun triggerZedEphemeralAllyDeath(
        state: CombatState,
        deadUnit: UnitOnBoard,
        logs: MutableList<String>,
        rng: Random = Random.Default
    ): CombatState {
        var s = state
        if (deadUnit.template.type == CardType.LANDMARK ||
            !deadUnit.keywords.contains(Keyword.EPHEMERAL) ||
            s.championId != "champ_zed"
        ) {
            return s
        }

        if (s.starLevel >= 1 && s.playerHand.isNotEmpty()) {
            if (s.starLevel >= 3) {
                var buffedCount = 0
                var updatedHand = s.playerHand.map { hc ->
                    if (hc.template.type == CardType.UNIT || hc.template.type == CardType.CHAMPION) {
                        buffedCount++
                        hc.copy(
                            bonusPower = hc.bonusPower + 1,
                            bonusHealth = hc.bonusHealth + 1,
                            modifierNotes = hc.modifierNotes + com.example.model.CardModifierEntry(
                                source = "Pow 3★ Zed (Bóng Ma Phục Kích)",
                                powerDelta = 1,
                                healthDelta = 1
                            )
                        )
                    } else {
                        hc
                    }
                }
                val maxEntry = updatedHand.withIndex()
                    .filter { s.effectivePlayCost(it.value) > 0 }
                    .maxByOrNull { s.effectivePlayCost(it.value) }
                val discountedName = maxEntry?.let { (idx, card) ->
                    val newCost = maxOf(0, card.effectiveCost - 1)
                    val costDelta = newCost - card.effectiveCost
                    updatedHand = updatedHand.toMutableList().apply {
                        this[idx] = card.copy(
                            effectiveCost = newCost,
                            modifierNotes = if (costDelta != 0) card.modifierNotes + com.example.model.CardModifierEntry(
                                source = "Pow 3★ Zed (Bóng Ma Phục Kích)",
                                costDelta = costDelta
                            ) else card.modifierNotes
                        )
                    }
                    card.template.name
                }
                s = s.copy(playerHand = updatedHand)
                if (buffedCount > 0 || discountedName != null) {
                    val msg = buildString {
                        append("Bóng Ma Phục Kích (3★): Đồng minh Phù Du ${deadUnit.template.name} hy sinh")
                        if (buffedCount > 0) append(", ban +1|+1 cho $buffedCount đồng minh trên tay")
                        if (discountedName != null) append(" và giảm 1 tiêu hao cho $discountedName")
                        append("!")
                    }
                    logs.add(msg)
                }
            } else {
                val allyIndices = s.playerHand.mapIndexedNotNull { idx, hc ->
                    if (hc.template.type == CardType.UNIT || hc.template.type == CardType.CHAMPION) idx else null
                }
                if (allyIndices.isNotEmpty()) {
                    val chosenIdx = allyIndices.random(rng)
                    val updatedHand = s.playerHand.toMutableList()
                    val chosen = updatedHand[chosenIdx]
                    val canDiscount = !chosen.zed1StarDiscountedThisRound && s.effectivePlayCost(chosen) > 0
                    val nextCost = if (canDiscount) maxOf(0, chosen.effectiveCost - 1) else chosen.effectiveCost
                    val costDelta = nextCost - chosen.effectiveCost
                    updatedHand[chosenIdx] = chosen.copy(
                        bonusPower = chosen.bonusPower + 1,
                        bonusHealth = chosen.bonusHealth + 1,
                        effectiveCost = nextCost,
                        zed1StarDiscountedThisRound = chosen.zed1StarDiscountedThisRound || canDiscount,
                        modifierNotes = chosen.modifierNotes + com.example.model.CardModifierEntry(
                            source = "Pow 1★ Zed (Thu Hoạch Bóng Đêm)",
                            costDelta = costDelta,
                            powerDelta = 1,
                            healthDelta = 1
                        )
                    )
                    s = s.copy(playerHand = updatedHand)
                    logs.add(
                        if (canDiscount) {
                            "Thu Hoạch Bóng Đêm (1★): Ban +1|+1 và giảm 1 tiêu hao cho ${chosen.template.name} trên tay!"
                        } else {
                            "Thu Hoạch Bóng Đêm (1★): Ban +1|+1 cho ${chosen.template.name} trên tay!"
                        }
                    )
                }
            }
        }

        if (s.unlockedConstellationNodes.contains("zed_bonus_star_1")) {
            s = CombatEngine.dealDamageToEnemyNexus(s, 1, logs)
            logs.add("Dư Âm Bóng Tối (Sao Bổ Trợ): ${deadUnit.template.name} (Cảm Tử) chết, gây 1 sát thương lên Nhà Chính địch!")
        }

        return s
    }

    // --- 6. OTHER POWER HOOKS ---

    fun onEnemyDamagedPowerReduction(
        state: CombatState,
        currentPower: Int,
        actualDamage: Int,
        fromPlayerAttack: Boolean = false,
        logs: MutableList<String>? = null,
        targetName: String = ""
    ): Int {
        if (actualDamage <= 0) return currentPower
        var nextPower = currentPower
        if (state.activePowers.any { it.id == "pow_enfeebling_strike" }) {
            nextPower = maxOf(0, nextPower - actualDamage)
        }
        val bnAttackReduceCount = if (fromPlayerAttack) {
            state.activePowers.count { it.id == "pow_bn_attack_reduce_atk" }
        } else 0
        if (bnAttackReduceCount > 0) {
            val drop = actualDamage * bnAttackReduceCount
            val before = nextPower
            nextPower = maxOf(0, nextPower - drop)
            val actualDrop = before - nextPower
            if (actualDrop > 0 && targetName.isNotBlank()) {
                logs?.add("Ám Ảnh Hư Không: $targetName mất $actualDrop Sức Mạnh sau khi giảm Máu!")
            }
        }
        return nextPower
    }

    fun onEnemyNexusDamaged(state: CombatState): CombatState {
        if (state.activePowers.none { it.id == "pow_raiding_party" } || state.playerHand.isEmpty()) return state
        val firstUnitIdx = state.playerHand.indexOfFirst {
            it.template.type == CardType.UNIT || it.template.type == CardType.CHAMPION
        }
        if (firstUnitIdx < 0) return state
        val updatedHand = state.playerHand.toMutableList()
        val card = updatedHand[firstUnitIdx]
        updatedHand[firstUnitIdx] = card.copy(
            bonusPower = card.bonusPower + 1,
            bonusHealth = card.bonusHealth + 1,
            modifierNotes = card.modifierNotes + com.example.model.CardModifierEntry(
                source = "Đảng Cướp Kích Động",
                powerDelta = 1,
                healthDelta = 1
            )
        )
        return state.copy(playerHand = updatedHand)
    }

    fun hasNexusToughPower(state: CombatState): Boolean =
        state.activePowers.any { it.id == "P0549" }

    fun onChampionLevelUp(state: CombatState, logs: MutableList<String>): CombatState {
        var s = state
        if (s.activePowers.any { it.id == "P0671" } && s.playerBoard.size < 6) {
            val summonId = when {
                s.playerBoard.none { it.template.id == "card_lux" } -> "card_lux"
                s.playerBoard.none { it.template.id == "card_garen" } -> "card_garen"
                s.playerBoard.none { it.template.id == "card_galio" } -> "card_galio"
                else -> null
            }
            if (summonId != null) {
                s = CombatEngine.summonPlayerUnit(
                    s,
                    CombatEngine.createHandInstance(CardCatalog.getCard(summonId)),
                    logs
                ).first
                logs.add("Những Người Bảo Hộ Demacia triệu hồi ${CardCatalog.getCard(summonId).name}!")
            }
        }
        return s
    }

    fun onAttackTokenGained(state: CombatState, logs: MutableList<String>): CombatState {
        var s = state
        repeat(s.activePowers.count { it.id == "P0119" }) {
            if (s.playerBoard.size < 6) {
                s = CombatEngine.summonPlayerUnit(
                    s,
                    CombatEngine.createHandInstance(CardCatalog.getCard("card_sapling")),
                    logs
                ).first
                logs.add("Sự Báo Thù Của Thiên Nhiên triệu hồi 1 Chồi Non (2|1)!")
            }
        }
        return s
    }

    fun onEnemyCreatedCard(
        state: CombatState,
        card: CardTemplate,
        logs: MutableList<String>
    ): Pair<CombatState, Boolean> {
        if (!state.stoleEnemyCreatedCardThisRound && state.activePowers.any { it.id == "P0756" }) {
            val stolenHand = if (state.playerHand.size < 10) {
                state.playerHand + CombatEngine.createHandInstance(card, isFleeting = true, isCreated = true)
                    .copy(effectiveCost = 0)
            } else {
                state.playerHand
            }
            logs.add("Cấm Gian Lận: Đánh cắp ${card.name} của đối thủ với giá 0 tiêu hao và Phù Du!")
            return state.copy(
                playerHand = stolenHand,
                stoleEnemyCreatedCardThisRound = true
            ) to true
        }
        return state to false
    }

    fun onTrapTriggeredOnEnemyDraw(
        state: CombatState,
        drawnCard: CardTemplate,
        trapsTriggered: Int,
        logs: MutableList<String>
    ): CombatState {
        if (state.activePowers.any { it.id == "P0642" } && state.playerHand.size < 10) {
            val reducedCost = maxOf(0, drawnCard.cost - 2 * trapsTriggered)
            val stolenCopy = CombatEngine.createHandInstance(drawnCard, isFleeting = true, isCreated = true).copy(
                effectiveCost = reducedCost
            )
            logs.add("Ta Lấy Cả Cái Đó: Tạo bản sao ${drawnCard.name} ($reducedCost NL, Phù Du) lên tay!")
            return state.copy(playerHand = state.playerHand + stolenCopy)
        }
        return state
    }

    fun triggerDarkinStrikePower(
        state: CombatState,
        darkinUnitId: String,
        logs: MutableList<String>
    ): CombatState {
        var s = state
        val repeatCount = s.activePowers.count { it.id == "P0897" }
        repeat(repeatCount) {
            val weakest = s.enemyBoard
                .filter { it.template.type != CardType.LANDMARK }
                .minWithOrNull(compareBy<UnitOnBoard> { it.health }.thenBy { it.effectivePower })
            val darkinUnit = s.playerBoard.find { it.instanceId == darkinUnitId }
            if (darkinUnit != null && weakest != null) {
                s = CombatEngine.performNonCombatStrike(
                    state = s,
                    strikerId = darkinUnit.instanceId,
                    strikerIsPlayer = true,
                    targetId = weakest.instanceId,
                    targetIsEnemy = true,
                    logs = logs
                )
                logs.add("Thanh Kiếm Darkin: ${darkinUnit.template.name} ra đòn vào ${weakest.template.name}!")
            }
        }
        return s
    }

    fun onTransformToDarkin(
        state: CombatState,
        newTemplate: CardTemplate,
        unitInstanceId: String,
        logs: MutableList<String>
    ): CombatState {
        return if (newTemplate.isDarkin && state.activePowers.any { it.id == "P0897" }) {
            triggerDarkinStrikePower(state, unitInstanceId, logs)
        } else {
            state
        }
    }

    fun onPlayerAllyRevived(
        state: CombatState,
        revivedUnitId: String,
        logs: MutableList<String>
    ): CombatState {
        var s = state
        val target = s.playerBoard.find {
            it.instanceId == revivedUnitId && it.template.type != CardType.LANDMARK
        } ?: return s
        var keywordsChanged = false

        if (s.championId == "champ_mordekaiser" && s.starLevel >= 2) {
            val updatedBoard = s.playerBoard.map { u ->
                if (u.instanceId == revivedUnitId) {
                    RoundEngine.applyPluckyPoroEmpowerment(
                        u.copy(
                            power = u.power + 2,
                            keywords = u.keywords + Keyword.OVERWHELM,
                            modifierNotes = u.modifierNotes + com.example.model.CardModifierEntry(
                                source = "Pow 2★ Mordekaiser (Ba Lần Tái Sinh)",
                                powerDelta = 2,
                                detail = Keyword.OVERWHELM.displayName
                            )
                        )
                    )
                } else u
            }
            s = s.copy(playerBoard = updatedBoard)
            keywordsChanged = true
            logs.add("Ba Lần Tái Sinh (2★): ${target.template.name} hồi sinh — nhận +2|+0 và Áp Đảo!")
        }

        val hasBladeFiend = s.playerBoard.any {
            it.template.id == "card_ac_quy_dam_kiem" && !it.isSilenced
        }
        if (hasBladeFiend) {
            val updatedBoard = s.playerBoard.map { u ->
                if (u.instanceId == revivedUnitId) {
                    u.copy(
                        keywords = u.keywords + Keyword.CHALLENGER,
                        modifierNotes = u.modifierNotes + com.example.model.CardModifierEntry(
                            source = "Ác Quỷ Đâm Kiếm",
                            detail = Keyword.CHALLENGER.displayName
                        )
                    )
                } else u
            }
            s = s.copy(playerBoard = updatedBoard)
            keywordsChanged = true
            logs.add("Ác Quỷ Đâm Kiếm ban Thách Đấu cho ${target.template.name}!")
        }

        if (s.pendingPlayerShackledGeistReviveCopies > 0) {
            val geistTmpl = CardCatalog.getCard("card_ac_linh_xieng_xich")
            var created = 0
            repeat(s.pendingPlayerShackledGeistReviveCopies) {
                if (s.playerHand.size < 10) {
                    s = s.copy(
                        playerHand = s.playerHand + RoundEngine.createHandInstance(geistTmpl, isCreated = true)
                    )
                    created++
                }
            }
            s = s.copy(pendingPlayerShackledGeistReviveCopies = 0)
            if (created > 0) {
                logs.add("Ác Linh Xiềng Xích tạo $created bản sao trên tay!")
            }
        }

        return if (keywordsChanged) {
            RoundEngine.refreshEvolveAndSeenKeywords(s, logs)
        } else {
            s
        }
    }

    fun applyMordekaiser3StarDeathlessBuff(
        state: CombatState,
        unitId: String,
        logs: MutableList<String>
    ): CombatState {
        if (state.championId != "champ_mordekaiser" || state.starLevel < 3) return state
        val target = state.playerBoard.find {
            it.instanceId == unitId &&
                it.template.type != CardType.LANDMARK &&
                !it.isSilenced &&
                !it.hasMordekaiserDeathlessBuffApplied &&
                (it.hasDeathless || it.keywords.contains(Keyword.DEATHLESS))
        } ?: return state
        val updatedBoard = state.playerBoard.map { u ->
            if (u.instanceId == unitId) {
                RoundEngine.applyPluckyPoroEmpowerment(
                    u.copy(
                        power = u.power + 1,
                        health = u.health + 1,
                        maxHealth = u.maxHealth + 1,
                        hasMordekaiserDeathlessBuffApplied = true,
                        modifierNotes = u.modifierNotes + com.example.model.CardModifierEntry(
                            source = "Pow 3★ Mordekaiser (Hai Lần Bị Hạ Gục II)",
                            powerDelta = 1,
                            healthDelta = 1
                        )
                    )
                )
            } else u
        }
        logs.add("Hai Lần Bị Hạ Gục II (3★): ${target.template.name} có Bất Tử — nhận +1|+1!")
        return state.copy(playerBoard = updatedBoard)
    }

    fun onMordekaiserSoulDeath(
        state: CombatState,
        deadUnit: UnitOnBoard,
        logs: MutableList<String>
    ): CombatState {
        if (state.championId != "champ_mordekaiser" ||
            state.starLevel < 6 ||
            deadUnit.template.type == CardType.LANDMARK
        ) {
            return state
        }
        val isMordekaiserLv2 = state.leveledUpPlayerChampionIds.contains("card_mordekaiser") ||
            state.playerBoard.any { it.template.id == "card_mordekaiser" && it.isLeveledUp && !it.isSilenced }
        if (!isMordekaiserLv2) {
            return state
        }
        val nextSouls = state.mordekaiserSoulsCollected + 1
        var s = state.copy(mordekaiserSoulsCollected = nextSouls)
        if (nextSouls >= 13 && !s.mordekaiserLv3Unlocked) {
            val hadUnleveledMordOnBoard = s.playerBoard.any {
                it.template.id == "card_mordekaiser" && !it.isLeveledUp && !it.isSilenced
            }
            val wasAlreadyLeveled = s.leveledUpPlayerChampionIds.contains("card_mordekaiser")
            s = s.copy(
                mordekaiserLv3Unlocked = true,
                leveledUpPlayerChampionIds = s.leveledUpPlayerChampionIds + "card_mordekaiser",
                playerBoard = s.playerBoard.map { u ->
                    if (u.template.id == "card_mordekaiser" && !u.isSilenced) {
                        val baseLv2 = if (!u.isLeveledUp) ChampionLevelUpEngine.upgradeChampionUnitToLv2(u) else u
                        val lv3Unit = if (!baseLv2.isLevel3) {
                            baseLv2.copy(
                                power = baseLv2.power + 1,
                                health = baseLv2.health + 1,
                                maxHealth = baseLv2.maxHealth + 1,
                                isLeveledUp = true,
                                isLevel3 = true
                            )
                        } else baseLv2
                        RoundEngine.applyPluckyPoroEmpowerment(lv3Unit)
                    } else u
                }
            )
            logs.add("★ Vương Quốc Linh Hồn (6★): Đã tích đủ 13 Linh Hồn! Mordekaiser thăng cấp lên Lv3 — nhận Miễn nhiễm mọi loại sát thương!")
            if (hadUnleveledMordOnBoard && !wasAlreadyLeveled) {
                s = ChampionLevelUpEngine.applyPlayerLevelUpRelicsAndPowers(s, listOf("card_mordekaiser"), logs)
            }
            s = RoundEngine.syncChampionSpellsInHand(s)
        }
        return s
    }
}
