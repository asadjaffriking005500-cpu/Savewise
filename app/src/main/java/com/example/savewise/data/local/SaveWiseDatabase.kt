package com.example.savewise.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        TransactionEntity::class,
        SalaryRecordEntity::class,
        CustomCategoryEntity::class,
        SavingsGoalEntity::class,
        SavingsChallengeEntity::class,
        CategoryBudgetEntity::class,
        DebtRecordEntity::class,
        DebtPaymentEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SaveWiseDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun transactionDao(): TransactionDao
    abstract fun salaryRecordDao(): SalaryRecordDao
    abstract fun customCategoryDao(): CustomCategoryDao
    abstract fun savingsGoalDao(): SavingsGoalDao
    abstract fun savingsChallengeDao(): SavingsChallengeDao
    abstract fun categoryBudgetDao(): CategoryBudgetDao
    abstract fun debtRecordDao(): DebtRecordDao
    abstract fun debtPaymentDao(): DebtPaymentDao

    companion object {
        @Volatile
        private var INSTANCE: SaveWiseDatabase? = null

        fun getInstance(context: Context): SaveWiseDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SaveWiseDatabase::class.java,
                    "savewise_local_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
