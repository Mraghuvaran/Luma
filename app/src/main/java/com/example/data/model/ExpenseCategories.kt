package com.example.data.model

/**
 * Canonical expense/income categories shared by every surface that records or
 * filters money entries: the signature expense sheet, the Money lens filter
 * chips, and the item inspector's category dropdown.
 *
 * Keeping one list means a category that can be selected at capture time can
 * always be filtered and re-edited afterwards.
 */
object ExpenseCategories {
    /** Standard outflow categories (used for capture chips and filters). */
    val standard: List<String> = listOf(
        "Food",
        "Travel",
        "Shopping",
        "Work",
        "Health",
        "Entertainment",
        "Utilities",
        "Learning"
    )

    /** Category label used for inflow records. */
    const val income: String = "Income"
}
