package com.example.ui.viewmodel

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.LumaDatabase
import com.example.data.model.ExpenseEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Behavioural coverage for the two LumaViewModel correctness seams that were
 * fixed in review:
 *
 * (a) zero-state honesty — an empty database must show a zero balance and
 *     rhythm points with no fabricated spend baseline;
 * (b) overdraft sign — a balance below zero renders negative, never clamped;
 * (c) addExpense validation — zero/negative/NaN amounts never reach the DB.
 *
 * The ViewModel is constructed for real under Robolectric against an in-memory
 * Room database (the same pattern as ExampleRobolectricTest). Because uiState
 * is a `stateIn(...WhileSubscribed)` stream, a background collector keeps the
 * combine alive while the test thread drives the paused main looper.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LumaViewModelStateTest {

    private lateinit var application: Application
    private lateinit var viewModel: LumaViewModel
    private lateinit var collectorScope: CoroutineScope
    private var collectorJob: Job? = null

    @Before
    fun setUp() {
        application = ApplicationProvider.getApplicationContext()
        // The database singleton may be shared across tests — start from empty.
        val dao = LumaDatabase.getInstance(application).lumaDao()
        runBlocking { dao.clearAllUserData() }

        viewModel = LumaViewModel(application)
        // Keep the uiState combine subscribed for the duration of the test.
        collectorScope = CoroutineScope(Dispatchers.Default)
        collectorJob = collectorScope.launch {
            viewModel.uiState.collect { }
        }
    }

    @After
    fun tearDown() {
        collectorJob?.cancel()
        collectorScope.cancel()
    }

    /**
     * Drives the paused Robolectric main looper until [predicate] holds or the
     * timeout expires, then returns the current state.
     */
    private fun awaitState(
        timeoutMs: Long = 10_000,
        predicate: (LumaUiState) -> Boolean
    ): LumaUiState {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            val state = viewModel.uiState.value
            if (predicate(state)) return state
            Thread.sleep(15)
        }
        return viewModel.uiState.value
    }

    private fun dao() = LumaDatabase.getInstance(application).lumaDao()

    @Test
    fun `empty database shows zero balance and no fabricated rhythm baseline`() {
        val state = awaitState { it.rhythmPoints.isNotEmpty() }

        assertEquals(7, state.rhythmPoints.size)
        state.rhythmPoints.forEach { point ->
            assertEquals("day ${point.dayLabel} should have no spend",
                0.0, point.spendAmount, 0.0)
        }
        assertEquals(0.0, state.currentBalance, 0.0)
        assertEquals(0.0, state.weekExpenses, 0.0)
        assertTrue(state.expenses.isEmpty())
    }

    @Test
    fun `overdraft balance surfaces as negative not clamped to zero`() {
        runBlocking {
            dao().insertExpense(
                ExpenseEntity(
                    amount = 100.0,
                    category = "Food",
                    contextNote = "No income against this",
                    timestamp = System.currentTimeMillis(),
                    isIncome = false,
                    connectedSource = "Manual"
                )
            )
        }

        val state = awaitState { it.currentBalance == -100.0 }
        assertEquals(-100.0, state.currentBalance, 0.0)
        assertEquals(100.0, state.weekExpenses, 0.0)
    }

    @Test
    fun `addExpense rejects zero negative and NaN amounts without inserting`() {
        viewModel.addExpense(0.0, "Food", "zero amount", isIncome = false)
        viewModel.addExpense(-25.0, "Food", "negative amount", isIncome = false)
        viewModel.addExpense(Double.NaN, "Food", "NaN amount", isIncome = false)

        // Validation happens before any coroutine is launched — let anything
        // queued run, then prove nothing reached the database.
        shadowOf(Looper.getMainLooper()).idle()
        val expenses = runBlocking { dao().getAllExpenses().first() }
        assertEquals(0, expenses.size)
    }
}
