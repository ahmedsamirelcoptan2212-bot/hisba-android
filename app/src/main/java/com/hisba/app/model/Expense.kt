package com.hisba.app.model

data class Expense(
    val id: Long = 0L,
    val amount: Double,
    val category: String,
    val dateEpochDay: Long,
    val note: String
)

object ExpenseCategories {
    const val BILLS = "فواتير"
    val ALL = listOf(
        "أكل",
        "مواصلات",
        BILLS,
        "بيت",
        "صحة",
        "ترفيه",
        "أخرى"
    )
}
