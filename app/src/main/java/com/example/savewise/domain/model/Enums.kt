package com.example.savewise.domain.model

enum class AppLanguage(val code: String, val label: String) {
    EN("EN", "English"),
    UR_ROMAN("UR_ROMAN", "Roman Urdu");

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.name == raw || it.code == raw } ?: EN
    }
}

enum class ThemePreference(val code: String) {
    LIGHT("LIGHT"),
    DARK("DARK"),
    SYSTEM("SYSTEM");

    companion object {
        fun fromCode(raw: String?): ThemePreference =
            entries.firstOrNull { it.name == raw } ?: LIGHT
    }
}

enum class TransactionType {
    EXPENSE,
    INCOME,
    SALARY,
    SAVINGS_ALLOCATION,
    SAVINGS_WITHDRAWAL,
    REFUND,
    DEBT_BORROWED_IN,
    DEBT_LENT_OUT,
    DEBT_REPAYMENT_OUT,
    DEBT_REPAYMENT_IN;

    companion object {
        fun fromName(raw: String?): TransactionType =
            entries.firstOrNull { it.name == raw } ?: EXPENSE
    }
}

enum class PaymentMethod(val displayName: String) {
    CASH("Cash"),
    JAZZCASH("JazzCash"),
    EASYPAISA("Easypaisa"),
    BANK_TRANSFER("Bank Transfer"),
    CARD("Debit/Credit Card"),
    OTHER("Other");

    companion object {
        fun fromName(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw || it.displayName == raw } ?: CASH
    }
}

enum class DebtDirection {
    BORROWED,
    LENT;

    companion object {
        fun fromName(raw: String?): DebtDirection =
            entries.firstOrNull { it.name == raw } ?: BORROWED
    }
}

enum class DebtStatus {
    PENDING,
    PARTIAL,
    SETTLED;

    companion object {
        fun fromName(raw: String?): DebtStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class GoalStatus {
    ACTIVE,
    COMPLETED;

    companion object {
        fun fromName(raw: String?): GoalStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class ChallengeCadence {
    DAILY,
    WEEKLY;

    companion object {
        fun fromName(raw: String?): ChallengeCadence =
            entries.firstOrNull { it.name == raw } ?: DAILY
    }
}

enum class SyncStatus {
    PENDING,
    SYNCED,
    FAILED;

    companion object {
        fun fromName(raw: String?): SyncStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class CategoryType {
    EXPENSE,
    INCOME;

    companion object {
        fun fromName(raw: String?): CategoryType =
            entries.firstOrNull { it.name == raw } ?: EXPENSE
    }
}

object DefaultCategories {
    val expenseCategories = listOf(
        "Food",
        "Groceries",
        "Transport",
        "Petrol",
        "Electricity",
        "Gas",
        "Internet",
        "Mobile",
        "Rent",
        "Shopping",
        "Entertainment",
        "Medical",
        "Family",
        "Education",
        "Other"
    )

    val incomeCategories = listOf(
        "Salary",
        "Bonus",
        "Freelance",
        "Business",
        "Gift",
        "Other Income"
    )

    val goalCategories = listOf(
        "Emergency Fund",
        "New Mobile",
        "Laptop",
        "Bike",
        "Car",
        "House",
        "Family",
        "Travel",
        "Custom Goal"
    )
}
