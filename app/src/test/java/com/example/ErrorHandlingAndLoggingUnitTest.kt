package com.example

import com.example.data.local.entity.SavedRunEntity
import com.example.data.repository.GameRepository
import com.example.engine.CombatPhase
import com.example.engine.EnemyAIController
import com.example.engine.PriorityHolder
import com.example.model.LocalizationRepository
import com.example.util.AppLogger
import com.example.viewmodel.AppScreen
import com.example.viewmodel.GameViewModel
import com.example.viewmodel.passTurn
import com.example.viewmodel.quickStartBattle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ErrorHandlingAndLoggingUnitTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `appLogger falls back safely on JVM for d w and e`() {
        AppLogger.d("TestTag", "debug message")
        AppLogger.w("TestTag", "warn message")
        AppLogger.w("TestTag", "warn with throwable", IllegalStateException("boom"))
        AppLogger.e("TestTag", "error message")
        AppLogger.e("TestTag", "error with throwable", IllegalArgumentException("bad arg"))
    }

    @Test
    fun `localizationRepository returns false safely on malformed json`() {
        assertFalse(LocalizationRepository.loadFromJson("{not valid json"))
        assertFalse(LocalizationRepository.loadFromJson("{\"keywords\": \"wrong-type\"}"))
    }

    @Test
    fun `gameRepository deserializes malformed saved run json to null without crashing`() = runTest {
        val dao = FakeGameDao()
        dao.upsertSavedRun(SavedRunEntity(id = 1, runJson = "{corrupted json"))
        val repo = GameRepository(dao, ioDispatcher = testDispatcher)

        assertNull(repo.activeSavedRun.first())
    }

    @Test
    fun `enemyAiController executes failsafe pass at action cap without triggering onAiError`() {
        var errorReported = false
        val state = testBaseState(
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.ENEMY
        ).copy(consecutiveAiActionsInRound = 24)

        val next = EnemyAIController.executeTurn(state) {
            errorReported = true
        }

        assertFalse(errorReported)
        assertTrue(
            next.priorityHolder == PriorityHolder.PLAYER || next.round > state.round
        )
        assertEquals(0, next.consecutiveAiActionsInRound)
    }

    @Test
    fun `gameViewModel cancels pending AI turn cleanly on abandonSavedRun`() = runTest {
        val dao = FakeGameDao()
        val repo = GameRepository(dao, ioDispatcher = testDispatcher)
        val vm = GameViewModel(repo, aiStepDelayMs = 500L)
        runCurrent()

        vm.quickStartBattle()
        runCurrent()
        assertNotNull(vm.uiState.value.combatState)

        // Pass player turn so AI coroutine is scheduled if enemy holds priority next
        vm.passTurn()
        advanceTimeBy(100)

        vm.abandonSavedRun()
        runCurrent()

        assertNull(vm.uiState.value.combatState)
        assertEquals(AppScreen.HomeHub, vm.uiState.value.screen)
    }
}
