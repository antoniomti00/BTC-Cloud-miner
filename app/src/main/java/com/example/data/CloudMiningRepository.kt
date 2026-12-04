package com.example.data

import android.content.Context
import com.example.R
import com.example.model.MinerProfile
import com.example.model.MiningPlanType
import com.example.model.WithdrawalRecord
import com.example.model.BtcFormatter
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class CloudMiningRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Usuario no autenticado en Google Sign-In.")
    }

    fun observeProfile(userId: String): Flow<MinerProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Sesión cambiada; lectura rechazada." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        MinerProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeWithdrawals(userId: String): Flow<List<WithdrawalRecord>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Sesión cambiada; lectura rechazada." }
        val path = "users/$uid/withdrawals"
        emitAll(
            db.collection("users").document(uid)
                .collection("withdrawals")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WithdrawalRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureProfileExists(user: FirebaseUser?): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sin sesión"))
        val docPath = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val safeName = (user?.displayName?.takeIf { it.isNotBlank() } ?: "Minero Cloud")
                    .take(80)
                val safeEmail = (user?.email ?: "").take(120)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "planId" to MiningPlanType.FREE.id,
                    "hashRateHs" to MiningPlanType.FREE.hashRateHs,
                    "btcBalance" to 0.0,
                    "totalMinedBtc" to 0.0,
                    "totalWithdrawnBtc" to 0.0,
                    "miningActive" to true,
                    "savedWalletAddress" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else if (
                snapshot.getString("planId") == MiningPlanType.FREE.id &&
                (snapshot.getDouble("hashRateHs") ?: 0.0) != MiningPlanType.FREE.hashRateHs
            ) {
                docRef.update(
                    mapOf(
                        "planId" to MiningPlanType.FREE.id,
                        "hashRateHs" to MiningPlanType.FREE.hashRateHs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncMiningProgress(
        userId: String,
        newBalanceBtc: Double,
        newTotalMinedBtc: Double,
        miningActive: Boolean
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Sesión cambiada; escritura rechazada." }
            val safeBalance = newBalanceBtc.coerceIn(0.0, 1000.0)
            val safeTotal = newTotalMinedBtc.coerceIn(0.0, 1000.0)
            db.collection("users").document(uid).update(
                mapOf(
                    "btcBalance" to safeBalance,
                    "totalMinedBtc" to safeTotal,
                    "miningActive" to miningActive,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun switchPlan(
        userId: String,
        targetPlan: MiningPlanType
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Sesión cambiada; escritura rechazada." }
            db.collection("users").document(uid).update(
                mapOf(
                    "planId" to targetPlan.id,
                    "hashRateHs" to targetPlan.hashRateHs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitWithdrawal(
        userId: String,
        walletAddress: String,
        amountBtc: Double,
        currentProfile: MinerProfile
    ): Result<WithdrawalRecord> {
        val trimmedAddress = walletAddress.trim()
        val docPath = "users/$userId/withdrawals"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Sesión cambiada; retiro rechazado." }
            require(BtcFormatter.isValidWalletAddress(trimmedAddress)) {
                "Dirección wallet inválida."
            }
            require(amountBtc >= BtcFormatter.MIN_WITHDRAWAL_BTC && amountBtc <= currentProfile.btcBalance) {
                "Monto inválido o saldo insuficiente."
            }

            val plan = currentProfile.activePlan
            val fee = if (amountBtc > plan.withdrawalFeeBtc) plan.withdrawalFeeBtc else 0.0
            val net = (amountBtc - fee).coerceAtLeast(0.00000001)
            val addressType = BtcFormatter.detectWalletAddressType(trimmedAddress).take(40)
            val txHash = "btc_${UUID.randomUUID().toString().replace("-", "").take(28)}"

            val userRef = db.collection("users").document(uid)
            val withdrawalRef = userRef.collection("withdrawals").document()

            val newBalance = (currentProfile.btcBalance - amountBtc).coerceAtLeast(0.0)
            val newTotalWithdrawn = (currentProfile.totalWithdrawnBtc + amountBtc).coerceAtMost(1000.0)

            val withdrawalPayload = mapOf(
                "userId" to uid,
                "walletAddress" to trimmedAddress,
                "addressType" to addressType,
                "amountBtc" to amountBtc,
                "feeBtc" to fee,
                "netBtc" to net,
                "planAtWithdrawal" to plan.id,
                "txHash" to txHash,
                "status" to WithdrawalRecord.STATUS_CONFIRMED,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val profileUpdate = mapOf(
                "btcBalance" to newBalance,
                "totalWithdrawnBtc" to newTotalWithdrawn,
                "savedWalletAddress" to trimmedAddress,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            db.runBatch { batch ->
                batch.set(withdrawalRef, withdrawalPayload)
                batch.update(userRef, profileUpdate)
            }.await()

            Result.success(
                WithdrawalRecord(
                    id = withdrawalRef.id,
                    userId = uid,
                    walletAddress = trimmedAddress,
                    addressType = addressType,
                    amountBtc = amountBtc,
                    feeBtc = fee,
                    netBtc = net,
                    planAtWithdrawal = plan.id,
                    txHash = txHash,
                    status = WithdrawalRecord.STATUS_CONFIRMED
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
