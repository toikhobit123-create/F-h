package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.example.engine.CombatPhase
import com.example.engine.CombatState
import com.example.engine.PriorityHolder
import com.example.model.AdventureCatalog
import com.example.model.CardCatalog
import com.example.model.CardModifierEntry
import com.example.model.HandCardInstance
import com.example.model.Keyword
import com.example.model.UnitOnBoard
import com.example.ui.screens.CombatScreen
import com.example.ui.theme.PathOfChampionsTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w850dp-h390dp-land")
class CardInspectOverlayUnitTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `longPressHandCardShowsCleanCardStatsLeftModifiersAndClickableKeywordIcons`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        val zedTmpl = CardCatalog.getCard("card_zed")
        val buaGo = CardCatalog.getItem("item_phage") // Búa Gỗ (+2|+2)
        val handZed = HandCardInstance(
            instanceId = "hc_zed_mod",
            template = zedTmpl,
            attachedItems = listOf(buaGo),
            effectiveCost = maxOf(0, zedTmpl.cost - 1),
            bonusPower = buaGo.bonusPower + 1,
            bonusHealth = buaGo.bonusHealth + 1,
            zed1StarDiscountedThisRound = true,
            modifierNotes = listOf(
                CardModifierEntry(
                    source = "Pow 1★ Zed (Thu Hoạch Bóng Đêm)",
                    costDelta = -1,
                    powerDelta = 1,
                    healthDelta = 1
                )
            )
        )
        val state = CombatState(
            encounterNode = node,
            adventure = adv,
            championId = "champ_zed",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            round = 2,
            playerNexusHp = 30,
            playerMaxHp = 30,
            enemyNexusHp = 20,
            enemyMaxHp = 20,
            playerMana = 4,
            playerMaxMana = 4,
            playerHand = listOf(handZed),
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.PLAYER
        )

        composeTestRule.setContent {
            PathOfChampionsTheme {
                Box(modifier = Modifier.size(width = 850.dp, height = 390.dp)) {
                    CombatScreen(
                        combat = state,
                        revivesRemaining = 1,
                        onPlayCard = {},
                        onPlayTargetedCard = { _, _ -> },
                        onEnterAttack = {},
                        onCancelAttack = {},
                        onToggleAttacker = {},
                        onCommitAttack = {},
                        onSelectEnemyAttackerForBlock = {},
                        onAssignBlocker = { _, _ -> },
                        onRemoveBlocker = {},
                        onCommitBlock = {},
                        onResolveStack = {},
                        onPassTurn = {},
                        onVictoryContinue = {},
                        onUseRevive = {},
                        onAcceptDefeat = {},
                        onAbandonRun = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // Long press directly on collapsed hand card -> opens LoR inspect overlay without play/mana clutter
        composeTestRule.onNodeWithTag("hand_card_card_zed").performTouchInput {
            longClick()
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("card_inspect_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("card_inspect_modifiers_panel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("card_inspect_main_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("card_inspect_gear_panel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("card_inspect_item_item_phage").assertIsDisplayed()

        // Modified Cost (3 -> 2), Power (3 + 2 + 1 = 6), Health (2 + 2 + 1 = 5), and Effect
        composeTestRule.onNodeWithTag("card_inspect_cost_badge", useUnmergedTree = true).assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithText("2").fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeTestRule.onAllNodesWithText("6").fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeTestRule.onAllNodesWithText("5").fetchSemanticsNodes().isNotEmpty())
        composeTestRule.onNodeWithTag("card_inspect_effect_box").assertIsDisplayed()

        // Right panel lists Búa Gỗ (+2|+2); left panel lists Zed 1★ cost/stat source
        composeTestRule.onNode(hasText("Búa Gỗ", substring = true)).assertIsDisplayed()
        composeTestRule.onNode(hasText("+2|+2", substring = true)).assertIsDisplayed()
        composeTestRule.onNode(hasText("Pow 1★ Zed", substring = true)).assertIsDisplayed()
        composeTestRule.onNode(hasText("-1 Tiêu hao", substring = true)).assertIsDisplayed()

        // No quick-play or mana breakdown clutter in long-press inspect
        assertEquals(0, composeTestRule.onAllNodesWithTag("confirm_play_card_button").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithTag("card_mana_breakdown_text").fetchSemanticsNodes().size)
        // No region/rarity subtitle fluff
        assertEquals(0, composeTestRule.onAllNodesWithText("Ionia", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithText("HUYỀN THOẠI", substring = true).fetchSemanticsNodes().size)

        // Keyword icon is clickable and shows tooltip effect ONLY inside inspect overlay
        composeTestRule.onNodeWithTag("keyword_badge_QuickStrike").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("keyword_tooltip_dialog").assertIsDisplayed()
        composeTestRule.onNode(hasText(Keyword.QUICK_ATTACK.displayName)).assertIsDisplayed()
        composeTestRule.onNode(hasText(Keyword.QUICK_ATTACK.description)).assertIsDisplayed()

        composeTestRule.onNodeWithTag("close_keyword_tooltip_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("close_card_inspect_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, composeTestRule.onAllNodesWithTag("card_inspect_overlay").fetchSemanticsNodes().size)
    }

    @Test
    fun `longPressBoardUnitShowsDiffsAndStripsVerboseProse`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        val zedTmpl = CardCatalog.getCard("card_zed")
        val buaGo = CardCatalog.getItem("item_phage")
        val unitOnBoard = UnitOnBoard(
            instanceId = "p_zed_1",
            template = zedTmpl,
            ownerIsPlayer = true,
            power = 7,
            health = 4,
            maxHealth = 4,
            keywords = zedTmpl.keywords + Keyword.ELUSIVE,
            attachedItems = listOf(buaGo),
            hasDeathMark = true
        )
        val state = CombatState(
            encounterNode = node,
            adventure = adv,
            championId = "champ_zed",
            starLevel = 2,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            round = 3,
            playerNexusHp = 30,
            playerMaxHp = 30,
            enemyNexusHp = 20,
            enemyMaxHp = 20,
            playerMana = 3,
            playerMaxMana = 3,
            playerBoard = listOf(unitOnBoard),
            roundTempPowerBuffs = mapOf("p_zed_1" to 2),
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.PLAYER
        )

        composeTestRule.setContent {
            PathOfChampionsTheme {
                Box(modifier = Modifier.size(width = 850.dp, height = 390.dp)) {
                    CombatScreen(
                        combat = state,
                        revivesRemaining = 1,
                        onPlayCard = {},
                        onPlayTargetedCard = { _, _ -> },
                        onEnterAttack = {},
                        onCancelAttack = {},
                        onToggleAttacker = {},
                        onCommitAttack = {},
                        onSelectEnemyAttackerForBlock = {},
                        onAssignBlocker = { _, _ -> },
                        onRemoveBlocker = {},
                        onCommitBlock = {},
                        onResolveStack = {},
                        onPassTurn = {},
                        onVictoryContinue = {},
                        onUseRevive = {},
                        onAcceptDefeat = {},
                        onAbandonRun = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("board_unit_p_zed_1").performTouchInput {
            longClick()
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("card_inspect_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("card_inspect_modifiers_panel").assertIsDisplayed()
        composeTestRule.onNode(hasText("Búa Gỗ", substring = true)).assertIsDisplayed()
        composeTestRule.onNode(hasText("Buff tạm vòng này", substring = true)).assertIsDisplayed()
        composeTestRule.onNode(hasText("Tử Ấn", substring = true)).assertIsDisplayed()

        // Verbose Death Mark paragraph must NOT exist
        assertEquals(
            0,
            composeTestRule.onAllNodesWithText("Nhận thêm 1 sát thương từ mọi nguồn", substring = true)
                .fetchSemanticsNodes().size
        )

        // Extra keyword icon Elusive is tappable and opens tooltip
        composeTestRule.onNodeWithTag("keyword_badge_Elusive").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("keyword_tooltip_dialog").assertIsDisplayed()
    }

    @Test
    fun `longPressDamagedBoardUnitDoesNotDisplayDamageTaken`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        val bearTmpl = CardCatalog.getCard("card_badgerbear")
        val damagedUnit = UnitOnBoard(
            instanceId = "p_bear_1",
            template = bearTmpl,
            ownerIsPlayer = true,
            power = 4,
            health = 2,
            maxHealth = 4,
            keywords = emptySet()
        )
        val state = CombatState(
            encounterNode = node,
            adventure = adv,
            championId = "champ_lux",
            starLevel = 1,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            round = 2,
            playerNexusHp = 30,
            playerMaxHp = 30,
            enemyNexusHp = 20,
            enemyMaxHp = 20,
            playerMana = 3,
            playerMaxMana = 3,
            playerBoard = listOf(damagedUnit),
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.PLAYER
        )

        composeTestRule.setContent {
            PathOfChampionsTheme {
                Box(modifier = Modifier.size(width = 850.dp, height = 390.dp)) {
                    CombatScreen(
                        combat = state,
                        revivesRemaining = 1,
                        onPlayCard = {},
                        onPlayTargetedCard = { _, _ -> },
                        onEnterAttack = {},
                        onCancelAttack = {},
                        onToggleAttacker = {},
                        onCommitAttack = {},
                        onSelectEnemyAttackerForBlock = {},
                        onAssignBlocker = { _, _ -> },
                        onRemoveBlocker = {},
                        onCommitBlock = {},
                        onResolveStack = {},
                        onPassTurn = {},
                        onVictoryContinue = {},
                        onUseRevive = {},
                        onAcceptDefeat = {},
                        onAbandonRun = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("board_unit_p_bear_1").performTouchInput {
            longClick()
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("card_inspect_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("card_inspect_health_badge").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithTag("card_inspect_damage_taken_badge").fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithText("Sát thương đã nhận", substring = true).fetchSemanticsNodes().size)
    }
}
