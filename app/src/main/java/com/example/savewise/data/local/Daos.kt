package com.example.savewise.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profiles WHERE userId = :ownerScope LIMIT 1")
    fun observeProfile(ownerScope: String): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profiles WHERE userId = :ownerScope LIMIT 1")
    suspend fun getProfile(ownerScope: String): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: UserProfileEntity)

    @Query("DELETE FROM user_profiles WHERE userId = :ownerScope")
    suspend fun deleteForOwner(ownerScope: String)
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions WHERE ownerScope = :ownerScope AND deleted = 0 ORDER BY occurredAtMillis DESC")
    fun observeAll(ownerScope: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE ownerScope = :ownerScope AND deleted = 0 ORDER BY occurredAtMillis DESC")
    suspend fun getAllActive(ownerScope: String): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE ownerScope = :ownerScope AND syncStatus != 'SYNCED'")
    suspend fun getPendingSync(ownerScope: String): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<TransactionEntity>)

    @Query("UPDATE transactions SET deleted = 1, syncStatus = 'PENDING', localUpdatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: String, updatedAt: Long)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun hardDelete(id: String)

    @Query("SELECT * FROM transactions WHERE ownerScope = :ownerScope AND monthKey = :monthKey AND deleted = 0")
    suspend fun getForMonth(ownerScope: String, monthKey: String): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE linkedGoalId = :goalId AND deleted = 0")
    suspend fun getByGoalId(goalId: String): List<TransactionEntity>

    @Query("UPDATE transactions SET deleted = 1, syncStatus = 'PENDING', localUpdatedAtMillis = :updatedAt WHERE linkedGoalId = :goalId AND deleted = 0")
    suspend fun softDeleteForGoal(goalId: String, updatedAt: Long)

    @Query("UPDATE transactions SET deleted = 1, syncStatus = 'PENDING', localUpdatedAtMillis = :updatedAt WHERE linkedDebtId = :debtId AND deleted = 0")
    suspend fun softDeleteForDebt(debtId: String, updatedAt: Long)

    @Query("DELETE FROM transactions WHERE ownerScope = :ownerScope")
    suspend fun deleteAllForOwner(ownerScope: String)
}

@Dao
interface SalaryRecordDao {
    @Query("SELECT * FROM salary_records WHERE ownerScope = :ownerScope ORDER BY monthKey DESC")
    fun observeAll(ownerScope: String): Flow<List<SalaryRecordEntity>>

    @Query("SELECT * FROM salary_records WHERE ownerScope = :ownerScope AND monthKey = :monthKey LIMIT 1")
    suspend fun getForMonth(ownerScope: String, monthKey: String): SalaryRecordEntity?

    @Query("SELECT * FROM salary_records WHERE ownerScope = :ownerScope AND syncStatus != 'SYNCED'")
    suspend fun getPendingSync(ownerScope: String): List<SalaryRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SalaryRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<SalaryRecordEntity>)

    @Query("SELECT * FROM salary_records WHERE ownerScope = :ownerScope ORDER BY monthKey DESC")
    suspend fun getAll(ownerScope: String): List<SalaryRecordEntity>

    @Query("DELETE FROM salary_records WHERE ownerScope = :ownerScope")
    suspend fun deleteAllForOwner(ownerScope: String)
}

@Dao
interface CustomCategoryDao {
    @Query("SELECT * FROM custom_categories WHERE ownerScope = :ownerScope AND deleted = 0 ORDER BY name ASC")
    fun observeAll(ownerScope: String): Flow<List<CustomCategoryEntity>>

    @Query("SELECT * FROM custom_categories WHERE ownerScope = :ownerScope AND deleted = 0 ORDER BY name ASC")
    suspend fun getAllActive(ownerScope: String): List<CustomCategoryEntity>

    @Query("SELECT * FROM custom_categories WHERE ownerScope = :ownerScope AND syncStatus != 'SYNCED'")
    suspend fun getPendingSync(ownerScope: String): List<CustomCategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CustomCategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<CustomCategoryEntity>)

    @Query("UPDATE custom_categories SET deleted = 1, syncStatus = 'PENDING', localUpdatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: String, updatedAt: Long)

    @Query("DELETE FROM custom_categories WHERE id = :id")
    suspend fun hardDelete(id: String)

    @Query("DELETE FROM custom_categories WHERE ownerScope = :ownerScope")
    suspend fun deleteAllForOwner(ownerScope: String)
}

@Dao
interface SavingsGoalDao {
    @Query("SELECT * FROM savings_goals WHERE ownerScope = :ownerScope AND deleted = 0 ORDER BY localUpdatedAtMillis DESC")
    fun observeAll(ownerScope: String): Flow<List<SavingsGoalEntity>>

    @Query("SELECT * FROM savings_goals WHERE ownerScope = :ownerScope AND deleted = 0")
    suspend fun getAllActive(ownerScope: String): List<SavingsGoalEntity>

    @Query("SELECT * FROM savings_goals WHERE ownerScope = :ownerScope AND syncStatus != 'SYNCED'")
    suspend fun getPendingSync(ownerScope: String): List<SavingsGoalEntity>

    @Query("SELECT * FROM savings_goals WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SavingsGoalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SavingsGoalEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<SavingsGoalEntity>)

    @Query("UPDATE savings_goals SET deleted = 1, syncStatus = 'PENDING', localUpdatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: String, updatedAt: Long)

    @Query("DELETE FROM savings_goals WHERE id = :id")
    suspend fun hardDelete(id: String)

    @Query("DELETE FROM savings_goals WHERE ownerScope = :ownerScope")
    suspend fun deleteAllForOwner(ownerScope: String)
}

@Dao
interface SavingsChallengeDao {
    @Query("SELECT * FROM savings_challenges WHERE ownerScope = :ownerScope AND deleted = 0 ORDER BY localUpdatedAtMillis ASC")
    fun observeAll(ownerScope: String): Flow<List<SavingsChallengeEntity>>

    @Query("SELECT * FROM savings_challenges WHERE ownerScope = :ownerScope AND deleted = 0")
    suspend fun getAllActive(ownerScope: String): List<SavingsChallengeEntity>

    @Query("SELECT * FROM savings_challenges WHERE ownerScope = :ownerScope AND syncStatus != 'SYNCED'")
    suspend fun getPendingSync(ownerScope: String): List<SavingsChallengeEntity>

    @Query("SELECT * FROM savings_challenges WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SavingsChallengeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SavingsChallengeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<SavingsChallengeEntity>)

    @Query("UPDATE savings_challenges SET deleted = 1, syncStatus = 'PENDING', localUpdatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: String, updatedAt: Long)

    @Query("DELETE FROM savings_challenges WHERE id = :id")
    suspend fun hardDelete(id: String)

    @Query("DELETE FROM savings_challenges WHERE ownerScope = :ownerScope")
    suspend fun deleteAllForOwner(ownerScope: String)
}

@Dao
interface CategoryBudgetDao {
    @Query("SELECT * FROM category_budgets WHERE ownerScope = :ownerScope AND deleted = 0 ORDER BY category ASC")
    fun observeAll(ownerScope: String): Flow<List<CategoryBudgetEntity>>

    @Query("SELECT * FROM category_budgets WHERE ownerScope = :ownerScope AND monthKey = :monthKey AND deleted = 0")
    suspend fun getForMonth(ownerScope: String, monthKey: String): List<CategoryBudgetEntity>

    @Query("SELECT * FROM category_budgets WHERE ownerScope = :ownerScope AND deleted = 0")
    suspend fun getAllActive(ownerScope: String): List<CategoryBudgetEntity>

    @Query("SELECT * FROM category_budgets WHERE ownerScope = :ownerScope AND syncStatus != 'SYNCED'")
    suspend fun getPendingSync(ownerScope: String): List<CategoryBudgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CategoryBudgetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<CategoryBudgetEntity>)

    @Query("UPDATE category_budgets SET deleted = 1, syncStatus = 'PENDING', localUpdatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: String, updatedAt: Long)

    @Query("DELETE FROM category_budgets WHERE id = :id")
    suspend fun hardDelete(id: String)

    @Query("DELETE FROM category_budgets WHERE ownerScope = :ownerScope")
    suspend fun deleteAllForOwner(ownerScope: String)
}

@Dao
interface DebtRecordDao {
    @Query("SELECT * FROM debt_records WHERE ownerScope = :ownerScope AND deleted = 0 ORDER BY dueDateMillis ASC")
    fun observeAll(ownerScope: String): Flow<List<DebtRecordEntity>>

    @Query("SELECT * FROM debt_records WHERE ownerScope = :ownerScope AND deleted = 0")
    suspend fun getAllActive(ownerScope: String): List<DebtRecordEntity>

    @Query("SELECT * FROM debt_records WHERE ownerScope = :ownerScope AND syncStatus != 'SYNCED'")
    suspend fun getPendingSync(ownerScope: String): List<DebtRecordEntity>

    @Query("SELECT * FROM debt_records WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DebtRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DebtRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<DebtRecordEntity>)

    @Query("UPDATE debt_records SET deleted = 1, syncStatus = 'PENDING', localUpdatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: String, updatedAt: Long)

    @Query("DELETE FROM debt_records WHERE id = :id")
    suspend fun hardDelete(id: String)

    @Query("DELETE FROM debt_records WHERE ownerScope = :ownerScope")
    suspend fun deleteAllForOwner(ownerScope: String)
}

@Dao
interface DebtPaymentDao {
    @Query("SELECT * FROM debt_payments WHERE ownerScope = :ownerScope ORDER BY paidAtMillis DESC")
    fun observeAll(ownerScope: String): Flow<List<DebtPaymentEntity>>

    @Query("SELECT * FROM debt_payments WHERE debtId = :debtId ORDER BY paidAtMillis DESC")
    fun observeForDebt(debtId: String): Flow<List<DebtPaymentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(payment: DebtPaymentEntity)

    @Query("DELETE FROM debt_payments WHERE debtId = :debtId")
    suspend fun deleteForDebt(debtId: String)

    @Query("SELECT * FROM debt_payments WHERE ownerScope = :ownerScope ORDER BY paidAtMillis DESC")
    suspend fun getAllForOwner(ownerScope: String): List<DebtPaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(payments: List<DebtPaymentEntity>)

    @Query("DELETE FROM debt_payments WHERE ownerScope = :ownerScope")
    suspend fun deleteAllForOwner(ownerScope: String)
}
