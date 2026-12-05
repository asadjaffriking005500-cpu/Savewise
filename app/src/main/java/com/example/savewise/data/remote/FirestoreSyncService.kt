package com.example.savewise.data.remote

import android.content.Context
import com.example.R
import com.example.savewise.data.local.CategoryBudgetEntity
import com.example.savewise.data.local.CustomCategoryEntity
import com.example.savewise.data.local.DebtRecordEntity
import com.example.savewise.data.local.SalaryRecordEntity
import com.example.savewise.data.local.SaveWiseDatabase
import com.example.savewise.data.local.SavingsChallengeEntity
import com.example.savewise.data.local.SavingsGoalEntity
import com.example.savewise.data.local.TransactionEntity
import com.example.savewise.data.local.UserProfileEntity
import com.example.savewise.domain.model.SyncStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

class FirestoreSyncService(
    private val db: FirebaseFirestore,
    private val localDb: SaveWiseDatabase,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context, localDb: SaveWiseDatabase) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        localDb = localDb
    )

    private fun requireUid(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Google Sign-In required before accessing Cloud Firestore.")
        }
        return uid
    }

    suspend fun syncAllForCurrentUser(): Result<Int> {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Not signed in with Google."))
        }

        return try {
            var syncedCount = 0
            val userDocRef = db.collection("users").document(uid)

            // 1. Push Profile
            localDb.userProfileDao().getProfile(uid)?.let { profile ->
                if (profile.syncStatus != SyncStatus.SYNCED.name) {
                    pushProfile(uid, profile)
                    localDb.userProfileDao().upsert(profile.copy(syncStatus = SyncStatus.SYNCED.name))
                    syncedCount++
                }
            }

            // 2. Push Transactions (create, update, or delete)
            for (tx in localDb.transactionDao().getPendingSync(uid)) {
                val docRef = userDocRef.collection("transactions").document(tx.id)
                if (tx.deleted) {
                    try {
                        docRef.delete().await()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        handleFirestoreError(e, OperationType.DELETE, docRef.path)
                        throw e
                    }
                    localDb.transactionDao().hardDelete(tx.id)
                } else {
                    val createFields = mapOf(
                        "userId" to uid,
                        "type" to tx.type,
                        "amountPaisa" to tx.amountPaisa,
                        "category" to tx.category.take(60).ifBlank { "Other" },
                        "description" to tx.description.take(200),
                        "paymentMethod" to tx.paymentMethod.take(40).ifBlank { "Cash" },
                        "monthKey" to tx.monthKey,
                        "notes" to tx.notes?.take(400),
                        "linkedGoalId" to tx.linkedGoalId?.take(128),
                        "linkedChallengeId" to tx.linkedChallengeId?.take(128),
                        "linkedDebtId" to tx.linkedDebtId?.take(128),
                        "occurredAtMillis" to tx.occurredAtMillis.coerceAtLeast(1L),
                        "localUpdatedAtMillis" to tx.localUpdatedAtMillis.coerceAtLeast(1L)
                    )
                    val updateFields = mapOf(
                        "type" to tx.type,
                        "amountPaisa" to tx.amountPaisa,
                        "category" to tx.category.take(60).ifBlank { "Other" },
                        "description" to tx.description.take(200),
                        "paymentMethod" to tx.paymentMethod.take(40).ifBlank { "Cash" },
                        "monthKey" to tx.monthKey,
                        "notes" to tx.notes?.take(400),
                        "linkedGoalId" to tx.linkedGoalId?.take(128),
                        "linkedChallengeId" to tx.linkedChallengeId?.take(128),
                        "linkedDebtId" to tx.linkedDebtId?.take(128),
                        "occurredAtMillis" to tx.occurredAtMillis.coerceAtLeast(1L),
                        "localUpdatedAtMillis" to tx.localUpdatedAtMillis.coerceAtLeast(1L)
                    )
                    upsertDocumentPreservingCreatedAt(docRef.path, docRef, createFields, updateFields)
                    localDb.transactionDao().upsert(tx.copy(syncStatus = SyncStatus.SYNCED.name))
                }
                syncedCount++
            }

            // 3. Push Salary Records
            for (sal in localDb.salaryRecordDao().getPendingSync(uid)) {
                val docRef = userDocRef.collection("salary_records").document(sal.monthKey)
                val createFields = mapOf(
                    "userId" to uid,
                    "monthKey" to sal.monthKey,
                    "baseSalaryPaisa" to sal.baseSalaryPaisa.coerceAtLeast(0L),
                    "receivedPaisa" to sal.receivedPaisa.coerceAtLeast(0L),
                    "salaryReceived" to sal.salaryReceived,
                    "paymentDay" to sal.paymentDay.coerceIn(1, 31),
                    "receivedAtMillis" to sal.receivedAtMillis,
                    "notes" to sal.notes?.take(300),
                    "localUpdatedAtMillis" to sal.localUpdatedAtMillis.coerceAtLeast(1L)
                )
                val updateFields = mapOf(
                    "baseSalaryPaisa" to sal.baseSalaryPaisa.coerceAtLeast(0L),
                    "receivedPaisa" to sal.receivedPaisa.coerceAtLeast(0L),
                    "salaryReceived" to sal.salaryReceived,
                    "paymentDay" to sal.paymentDay.coerceIn(1, 31),
                    "receivedAtMillis" to sal.receivedAtMillis,
                    "notes" to sal.notes?.take(300),
                    "localUpdatedAtMillis" to sal.localUpdatedAtMillis.coerceAtLeast(1L)
                )
                upsertDocumentPreservingCreatedAt(docRef.path, docRef, createFields, updateFields)
                localDb.salaryRecordDao().upsert(sal.copy(syncStatus = SyncStatus.SYNCED.name))
                syncedCount++
            }

            // 4. Push Custom Categories
            for (cat in localDb.customCategoryDao().getPendingSync(uid)) {
                val docRef = userDocRef.collection("categories").document(cat.id)
                if (cat.deleted) {
                    docRef.delete().await()
                    localDb.customCategoryDao().hardDelete(cat.id)
                } else {
                    val createFields = mapOf(
                        "userId" to uid,
                        "name" to cat.name.take(50).ifBlank { "Custom" },
                        "type" to cat.type,
                        "iconKey" to cat.iconKey.take(40).ifBlank { "category" },
                        "colorHex" to cat.colorHex,
                        "localUpdatedAtMillis" to cat.localUpdatedAtMillis.coerceAtLeast(1L)
                    )
                    val updateFields = createFields.filterKeys { it != "userId" }
                    upsertDocumentPreservingCreatedAt(docRef.path, docRef, createFields, updateFields)
                    localDb.customCategoryDao().upsert(cat.copy(syncStatus = SyncStatus.SYNCED.name))
                }
                syncedCount++
            }

            // 5. Push Savings Goals
            for (goal in localDb.savingsGoalDao().getPendingSync(uid)) {
                val docRef = userDocRef.collection("savings_goals").document(goal.id)
                if (goal.deleted) {
                    docRef.delete().await()
                    localDb.savingsGoalDao().hardDelete(goal.id)
                } else {
                    val createFields = mapOf(
                        "userId" to uid,
                        "name" to goal.name.take(80).ifBlank { "Goal" },
                        "category" to goal.category.take(40).ifBlank { "Custom Goal" },
                        "targetAmountPaisa" to goal.targetAmountPaisa.coerceAtLeast(1L),
                        "savedAmountPaisa" to goal.savedAmountPaisa.coerceAtLeast(0L),
                        "plannedMonthlyPaisa" to goal.plannedMonthlyPaisa.coerceAtLeast(0L),
                        "targetDateMillis" to goal.targetDateMillis.coerceAtLeast(1L),
                        "status" to goal.status,
                        "localUpdatedAtMillis" to goal.localUpdatedAtMillis.coerceAtLeast(1L)
                    )
                    val updateFields = createFields.filterKeys { it != "userId" }
                    upsertDocumentPreservingCreatedAt(docRef.path, docRef, createFields, updateFields)
                    localDb.savingsGoalDao().upsert(goal.copy(syncStatus = SyncStatus.SYNCED.name))
                }
                syncedCount++
            }

            // 6. Push Savings Challenges
            for (ch in localDb.savingsChallengeDao().getPendingSync(uid)) {
                val docRef = userDocRef.collection("challenges").document(ch.id)
                if (ch.deleted) {
                    docRef.delete().await()
                    localDb.savingsChallengeDao().hardDelete(ch.id)
                } else {
                    val createFields = mapOf(
                        "userId" to uid,
                        "title" to ch.title.take(80).ifBlank { "Challenge" },
                        "cadence" to ch.cadence,
                        "stepAmountPaisa" to ch.stepAmountPaisa.coerceAtLeast(1L),
                        "targetCount" to ch.targetCount.coerceAtLeast(1),
                        "completedCount" to ch.completedCount.coerceAtLeast(0),
                        "totalSavedPaisa" to ch.totalSavedPaisa.coerceAtLeast(0L),
                        "active" to ch.active,
                        "lastConfirmedDate" to ch.lastConfirmedDate?.take(20),
                        "completionDatesCsv" to ch.completionDatesCsv.take(2000),
                        "localUpdatedAtMillis" to ch.localUpdatedAtMillis.coerceAtLeast(1L)
                    )
                    val updateFields = createFields.filterKeys { it != "userId" }
                    upsertDocumentPreservingCreatedAt(docRef.path, docRef, createFields, updateFields)
                    localDb.savingsChallengeDao().upsert(ch.copy(syncStatus = SyncStatus.SYNCED.name))
                }
                syncedCount++
            }

            // 7. Push Budgets
            for (b in localDb.categoryBudgetDao().getPendingSync(uid)) {
                val docRef = userDocRef.collection("budgets").document(b.id)
                if (b.deleted) {
                    docRef.delete().await()
                    localDb.categoryBudgetDao().hardDelete(b.id)
                } else {
                    val createFields = mapOf(
                        "userId" to uid,
                        "monthKey" to b.monthKey,
                        "category" to b.category.take(60).ifBlank { "Other" },
                        "limitPaisa" to b.limitPaisa.coerceAtLeast(1L),
                        "alertAt50" to b.alertAt50,
                        "alertAt75" to b.alertAt75,
                        "alertAt90" to b.alertAt90,
                        "alertAt100" to b.alertAt100,
                        "localUpdatedAtMillis" to b.localUpdatedAtMillis.coerceAtLeast(1L)
                    )
                    val updateFields = createFields.filterKeys { it != "userId" }
                    upsertDocumentPreservingCreatedAt(docRef.path, docRef, createFields, updateFields)
                    localDb.categoryBudgetDao().upsert(b.copy(syncStatus = SyncStatus.SYNCED.name))
                }
                syncedCount++
            }

            // 8. Push Debts (respect SETTLED terminal lock in Firestore rules)
            for (d in localDb.debtRecordDao().getPendingSync(uid)) {
                val docRef = userDocRef.collection("debts").document(d.id)
                if (d.deleted) {
                    docRef.delete().await()
                    localDb.debtRecordDao().hardDelete(d.id)
                } else {
                    val snap = docRef.get().await()
                    val remoteSettled = snap.exists() && snap.getString("status") == "SETTLED"
                    if (!remoteSettled) {
                        val createFields = mapOf(
                            "userId" to uid,
                            "direction" to d.direction,
                            "personName" to d.personName.take(80).ifBlank { "Contact" },
                            "totalAmountPaisa" to d.totalAmountPaisa.coerceAtLeast(1L),
                            "paidAmountPaisa" to d.paidAmountPaisa.coerceIn(0L, d.totalAmountPaisa.coerceAtLeast(1L)),
                            "status" to d.status,
                            "description" to d.description?.take(300),
                            "createdDateMillis" to d.createdDateMillis.coerceAtLeast(1L),
                            "dueDateMillis" to d.dueDateMillis.coerceAtLeast(1L),
                            "localUpdatedAtMillis" to d.localUpdatedAtMillis.coerceAtLeast(1L)
                        )
                        val updateFields = createFields.filterKeys { it != "userId" && it != "createdDateMillis" }
                        upsertDocumentPreservingCreatedAt(docRef.path, docRef, createFields, updateFields)
                    }
                    localDb.debtRecordDao().upsert(d.copy(syncStatus = SyncStatus.SYNCED.name))
                }
                syncedCount++
            }

            // 9. Pull remote records for cross-device restore & conflict resolution (Last-Write-Wins)
            pullRemoteIntoLocal(uid)

            Result.success(syncedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    private suspend fun pushProfile(uid: String, profile: UserProfileEntity) {
        val docRef = db.collection("users").document(uid)
        val createFields = mapOf(
            "userId" to uid,
            "fullName" to profile.fullName.take(80).ifBlank { "SaveWise User" },
            "email" to profile.email.take(160).ifBlank { null },
            "currency" to profile.currency.take(10).ifBlank { "PKR" },
            "language" to profile.language,
            "salaryDay" to profile.salaryDay.coerceIn(1, 31),
            "monthlySalaryPaisa" to profile.monthlySalaryPaisa.coerceAtLeast(0L),
            "monthlySavingsTargetPaisa" to profile.monthlySavingsTargetPaisa.coerceAtLeast(0L),
            "openingBalancePaisa" to profile.openingBalancePaisa,
            "onboardingCompleted" to profile.onboardingCompleted,
            "budgetAlertsEnabled" to profile.budgetAlertsEnabled,
            "dueRemindersEnabled" to profile.dueRemindersEnabled
        )
        val updateFields = createFields.filterKeys { it != "userId" }
        upsertDocumentPreservingCreatedAt(docRef.path, docRef, createFields, updateFields)
    }

    private suspend fun upsertDocumentPreservingCreatedAt(
        path: String,
        docRef: com.google.firebase.firestore.DocumentReference,
        createFields: Map<String, Any?>,
        updateFields: Map<String, Any?>
    ) {
        try {
            val snap = docRef.get().await()
            if (snap.exists()) {
                val payload = updateFields.filterValues { it != null }.toMutableMap()
                payload["updatedAt"] = FieldValue.serverTimestamp()
                docRef.update(payload as Map<String, Any>).await()
            } else {
                val payload = createFields.filterValues { it != null }.toMutableMap()
                payload["createdAt"] = FieldValue.serverTimestamp()
                payload["updatedAt"] = FieldValue.serverTimestamp()
                docRef.set(payload as Map<String, Any>).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            throw e
        }
    }

    suspend fun pullRemoteIntoLocal(uid: String = requireUid()) {
        val userRef = db.collection("users").document(uid)

        // Profile
        val profileSnap = userRef.get().await()
        if (profileSnap.exists()) {
            val remoteUpdated = profileSnap.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time ?: 0L
            val localProfile = localDb.userProfileDao().getProfile(uid)
            if (localProfile == null || remoteUpdated > localProfile.updatedAtMillis) {
                localDb.userProfileDao().upsert(
                    UserProfileEntity(
                        userId = uid,
                        fullName = profileSnap.getString("fullName").orEmpty(),
                        email = profileSnap.getString("email").orEmpty(),
                        currency = profileSnap.getString("currency") ?: "PKR",
                        language = profileSnap.getString("language") ?: "EN",
                        salaryDay = (profileSnap.getLong("salaryDay") ?: 1L).toInt().coerceIn(1, 31),
                        monthlySalaryPaisa = profileSnap.getLong("monthlySalaryPaisa") ?: 0L,
                        monthlySavingsTargetPaisa = profileSnap.getLong("monthlySavingsTargetPaisa") ?: 0L,
                        openingBalancePaisa = profileSnap.getLong("openingBalancePaisa") ?: 0L,
                        onboardingCompleted = profileSnap.getBoolean("onboardingCompleted") ?: true,
                        budgetAlertsEnabled = profileSnap.getBoolean("budgetAlertsEnabled") ?: true,
                        dueRemindersEnabled = profileSnap.getBoolean("dueRemindersEnabled") ?: true,
                        updatedAtMillis = remoteUpdated,
                        syncStatus = SyncStatus.SYNCED.name
                    )
                )
            }
        }

        // Transactions
        val txSnaps = userRef.collection("transactions").get().await()
        val localTxMap = localDb.transactionDao().getAllActive(uid).associateBy { it.id }
        val remoteTxIds = txSnaps.documents.map { it.id }.toSet()
        val txToUpsert = mutableListOf<TransactionEntity>()
        for (doc in txSnaps.documents) {
            val remoteUpdated = doc.getLong("localUpdatedAtMillis") ?: 0L
            val local = localTxMap[doc.id]
            if (local == null || (local.syncStatus == SyncStatus.SYNCED.name && remoteUpdated > local.localUpdatedAtMillis)) {
                txToUpsert.add(
                    TransactionEntity(
                        id = doc.id,
                        ownerScope = uid,
                        type = doc.getString("type") ?: "EXPENSE",
                        amountPaisa = doc.getLong("amountPaisa") ?: 0L,
                        category = doc.getString("category") ?: "Other",
                        description = doc.getString("description").orEmpty(),
                        paymentMethod = doc.getString("paymentMethod") ?: "Cash",
                        monthKey = doc.getString("monthKey").orEmpty(),
                        notes = doc.getString("notes"),
                        linkedGoalId = doc.getString("linkedGoalId"),
                        linkedChallengeId = doc.getString("linkedChallengeId"),
                        linkedDebtId = doc.getString("linkedDebtId"),
                        occurredAtMillis = doc.getLong("occurredAtMillis") ?: System.currentTimeMillis(),
                        localUpdatedAtMillis = remoteUpdated,
                        syncStatus = SyncStatus.SYNCED.name,
                        deleted = false
                    )
                )
            }
        }
        if (txToUpsert.isNotEmpty()) localDb.transactionDao().upsertAll(txToUpsert)
        for ((localId, local) in localTxMap) {
            if (local.syncStatus == SyncStatus.SYNCED.name && localId !in remoteTxIds) {
                localDb.transactionDao().hardDelete(localId)
            }
        }

        // Salary records
        val salSnaps = userRef.collection("salary_records").get().await()
        val salToUpsert = mutableListOf<SalaryRecordEntity>()
        for (doc in salSnaps.documents) {
            val monthKey = doc.getString("monthKey") ?: doc.id
            val remoteUpdated = doc.getLong("localUpdatedAtMillis") ?: 0L
            val local = localDb.salaryRecordDao().getForMonth(uid, monthKey)
            if (local == null || (local.syncStatus == SyncStatus.SYNCED.name && remoteUpdated > local.localUpdatedAtMillis)) {
                salToUpsert.add(
                    SalaryRecordEntity(
                        ownerScope = uid,
                        monthKey = monthKey,
                        baseSalaryPaisa = doc.getLong("baseSalaryPaisa") ?: 0L,
                        receivedPaisa = doc.getLong("receivedPaisa") ?: 0L,
                        salaryReceived = doc.getBoolean("salaryReceived") ?: false,
                        paymentDay = (doc.getLong("paymentDay") ?: 1L).toInt().coerceIn(1, 31),
                        receivedAtMillis = doc.getLong("receivedAtMillis"),
                        notes = doc.getString("notes"),
                        localUpdatedAtMillis = remoteUpdated,
                        syncStatus = SyncStatus.SYNCED.name
                    )
                )
            }
        }
        if (salToUpsert.isNotEmpty()) localDb.salaryRecordDao().upsertAll(salToUpsert)

        // Custom categories
        val catSnaps = userRef.collection("categories").get().await()
        val localCats = localDb.customCategoryDao().getAllActive(uid).associateBy { it.id }
        val remoteCatIds = catSnaps.documents.map { it.id }.toSet()
        val catToUpsert = mutableListOf<CustomCategoryEntity>()
        for (doc in catSnaps.documents) {
            val remoteUpdated = doc.getLong("localUpdatedAtMillis") ?: 0L
            val local = localCats[doc.id]
            if (local == null || (local.syncStatus == SyncStatus.SYNCED.name && remoteUpdated > local.localUpdatedAtMillis)) {
                catToUpsert.add(
                    CustomCategoryEntity(
                        id = doc.id,
                        ownerScope = uid,
                        name = doc.getString("name") ?: "Custom",
                        type = doc.getString("type") ?: "EXPENSE",
                        iconKey = doc.getString("iconKey") ?: "category",
                        colorHex = doc.getLong("colorHex") ?: 0xFF047857L,
                        localUpdatedAtMillis = remoteUpdated,
                        syncStatus = SyncStatus.SYNCED.name
                    )
                )
            }
        }
        if (catToUpsert.isNotEmpty()) localDb.customCategoryDao().upsertAll(catToUpsert)
        for ((localId, local) in localCats) {
            if (local.syncStatus == SyncStatus.SYNCED.name && localId !in remoteCatIds) {
                localDb.customCategoryDao().hardDelete(localId)
            }
        }

        // Savings Goals
        val goalSnaps = userRef.collection("savings_goals").get().await()
        val localGoals = localDb.savingsGoalDao().getAllActive(uid).associateBy { it.id }
        val remoteGoalIds = goalSnaps.documents.map { it.id }.toSet()
        val goalsToUpsert = mutableListOf<SavingsGoalEntity>()
        for (doc in goalSnaps.documents) {
            val remoteUpdated = doc.getLong("localUpdatedAtMillis") ?: 0L
            val local = localGoals[doc.id]
            if (local == null || (local.syncStatus == SyncStatus.SYNCED.name && remoteUpdated > local.localUpdatedAtMillis)) {
                goalsToUpsert.add(
                    SavingsGoalEntity(
                        id = doc.id,
                        ownerScope = uid,
                        name = doc.getString("name") ?: "Goal",
                        category = doc.getString("category") ?: "Custom Goal",
                        targetAmountPaisa = doc.getLong("targetAmountPaisa") ?: 100L,
                        savedAmountPaisa = doc.getLong("savedAmountPaisa") ?: 0L,
                        plannedMonthlyPaisa = doc.getLong("plannedMonthlyPaisa") ?: 0L,
                        targetDateMillis = doc.getLong("targetDateMillis") ?: System.currentTimeMillis(),
                        status = doc.getString("status") ?: "ACTIVE",
                        localUpdatedAtMillis = remoteUpdated,
                        syncStatus = SyncStatus.SYNCED.name
                    )
                )
            }
        }
        if (goalsToUpsert.isNotEmpty()) localDb.savingsGoalDao().upsertAll(goalsToUpsert)
        for ((localId, local) in localGoals) {
            if (local.syncStatus == SyncStatus.SYNCED.name && localId !in remoteGoalIds) {
                localDb.savingsGoalDao().hardDelete(localId)
            }
        }

        // Challenges
        val chSnaps = userRef.collection("challenges").get().await()
        val localChallenges = localDb.savingsChallengeDao().getAllActive(uid).associateBy { it.id }
        val chToUpsert = mutableListOf<SavingsChallengeEntity>()
        for (doc in chSnaps.documents) {
            val remoteUpdated = doc.getLong("localUpdatedAtMillis") ?: 0L
            val local = localChallenges[doc.id]
            if (local == null || (local.syncStatus == SyncStatus.SYNCED.name && remoteUpdated > local.localUpdatedAtMillis)) {
                chToUpsert.add(
                    SavingsChallengeEntity(
                        id = doc.id,
                        ownerScope = uid,
                        title = doc.getString("title") ?: "Challenge",
                        cadence = doc.getString("cadence") ?: "DAILY",
                        stepAmountPaisa = doc.getLong("stepAmountPaisa") ?: 5000L,
                        targetCount = (doc.getLong("targetCount") ?: 30L).toInt(),
                        completedCount = (doc.getLong("completedCount") ?: 0L).toInt(),
                        totalSavedPaisa = doc.getLong("totalSavedPaisa") ?: 0L,
                        active = doc.getBoolean("active") ?: true,
                        lastConfirmedDate = doc.getString("lastConfirmedDate"),
                        completionDatesCsv = doc.getString("completionDatesCsv").orEmpty(),
                        localUpdatedAtMillis = remoteUpdated,
                        syncStatus = SyncStatus.SYNCED.name
                    )
                )
            }
        }
        if (chToUpsert.isNotEmpty()) localDb.savingsChallengeDao().upsertAll(chToUpsert)

        // Budgets
        val budgetSnaps = userRef.collection("budgets").get().await()
        val localBudgets = localDb.categoryBudgetDao().getAllActive(uid).associateBy { it.id }
        val remoteBudgetIds = budgetSnaps.documents.map { it.id }.toSet()
        val budgetsToUpsert = mutableListOf<CategoryBudgetEntity>()
        for (doc in budgetSnaps.documents) {
            val remoteUpdated = doc.getLong("localUpdatedAtMillis") ?: 0L
            val local = localBudgets[doc.id]
            if (local == null || (local.syncStatus == SyncStatus.SYNCED.name && remoteUpdated > local.localUpdatedAtMillis)) {
                budgetsToUpsert.add(
                    CategoryBudgetEntity(
                        id = doc.id,
                        ownerScope = uid,
                        monthKey = doc.getString("monthKey").orEmpty(),
                        category = doc.getString("category") ?: "Food",
                        limitPaisa = doc.getLong("limitPaisa") ?: 100L,
                        alertAt50 = doc.getBoolean("alertAt50") ?: true,
                        alertAt75 = doc.getBoolean("alertAt75") ?: true,
                        alertAt90 = doc.getBoolean("alertAt90") ?: true,
                        alertAt100 = doc.getBoolean("alertAt100") ?: true,
                        lastNotifiedThreshold = local?.lastNotifiedThreshold ?: 0,
                        localUpdatedAtMillis = remoteUpdated,
                        syncStatus = SyncStatus.SYNCED.name
                    )
                )
            }
        }
        if (budgetsToUpsert.isNotEmpty()) localDb.categoryBudgetDao().upsertAll(budgetsToUpsert)
        for ((localId, local) in localBudgets) {
            if (local.syncStatus == SyncStatus.SYNCED.name && localId !in remoteBudgetIds) {
                localDb.categoryBudgetDao().hardDelete(localId)
            }
        }

        // Debts
        val debtSnaps = userRef.collection("debts").get().await()
        val localDebts = localDb.debtRecordDao().getAllActive(uid).associateBy { it.id }
        val remoteDebtIds = debtSnaps.documents.map { it.id }.toSet()
        val debtsToUpsert = mutableListOf<DebtRecordEntity>()
        for (doc in debtSnaps.documents) {
            val remoteUpdated = doc.getLong("localUpdatedAtMillis") ?: 0L
            val local = localDebts[doc.id]
            if (local == null || (local.syncStatus == SyncStatus.SYNCED.name && remoteUpdated > local.localUpdatedAtMillis)) {
                debtsToUpsert.add(
                    DebtRecordEntity(
                        id = doc.id,
                        ownerScope = uid,
                        direction = doc.getString("direction") ?: "BORROWED",
                        personName = doc.getString("personName") ?: "Contact",
                        totalAmountPaisa = doc.getLong("totalAmountPaisa") ?: 100L,
                        paidAmountPaisa = doc.getLong("paidAmountPaisa") ?: 0L,
                        status = doc.getString("status") ?: "PENDING",
                        description = doc.getString("description"),
                        createdDateMillis = doc.getLong("createdDateMillis") ?: System.currentTimeMillis(),
                        dueDateMillis = doc.getLong("dueDateMillis") ?: System.currentTimeMillis(),
                        localUpdatedAtMillis = remoteUpdated,
                        syncStatus = SyncStatus.SYNCED.name
                    )
                )
            }
        }
        if (debtsToUpsert.isNotEmpty()) localDb.debtRecordDao().upsertAll(debtsToUpsert)
        for ((localId, local) in localDebts) {
            if (local.syncStatus == SyncStatus.SYNCED.name && localId !in remoteDebtIds) {
                localDb.debtRecordDao().hardDelete(localId)
            }
        }
    }

    suspend fun deleteAllCloudDataForCurrentUser(): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not signed in."))
        return try {
            val userRef = db.collection("users").document(uid)
            val subcollections = listOf(
                "transactions", "salary_records", "categories",
                "savings_goals", "challenges", "budgets", "debts"
            )
            for (sub in subcollections) {
                val snaps = userRef.collection(sub).get().await()
                for (doc in snaps.documents) {
                    doc.reference.delete().await()
                }
            }
            userRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }
}
