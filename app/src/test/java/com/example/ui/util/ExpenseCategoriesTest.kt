package com.example.ui.util

import com.example.data.model.ExpenseCategories
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The unified category list must stay in sync across capture chips, Money
 * lens filters, and the item inspector so nothing becomes un-filterable.
 */
class ExpenseCategoriesTest {

    @Test
    fun standard_containsTheEightExpectedCategories() {
        assertEquals(
            listOf(
                "Food", "Travel", "Shopping", "Work",
                "Health", "Entertainment", "Utilities", "Learning"
            ),
            ExpenseCategories.standard
        )
    }

    @Test
    fun standard_hasNoDuplicates() {
        assertEquals(ExpenseCategories.standard.size, ExpenseCategories.standard.distinct().size)
    }

    @Test
    fun standard_excludesIncomeSentinel() {
        assertFalse(ExpenseCategories.standard.contains(ExpenseCategories.income))
    }

    @Test
    fun income_isTheIncomeSentinel() {
        assertEquals("Income", ExpenseCategories.income)
    }

    @Test
    fun standard_entriesAreNotBlank() {
        assertTrue(ExpenseCategories.standard.all { it.isNotBlank() })
    }
}
