package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CloudMiningRepository
import com.example.model.MinerProfile
import com.example.model.MiningPlanType
import com.example.model.UiState
import com.example.model.WithdrawalRecord
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sin

class MiningViewModel(
    private val repository: CloudMiningRepository,
    private val currentUserId: String,
    private val currentUser: FirebaseUser?
) : ViewModel() {

    val profileState: StateFlow<UiState<MinerProfile?>> = repository.observeProfile(currentUserId)
        .map<MinerProfile?, UiState<MinerProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing miner profile", rootError)
            emit(UiState.Error(rootError.message ?: "Error al cargar el perfil de minería"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val withdrawalsState: StateFlow<UiState<List<WithdrawalRecord>>> = repository.observeWithdrawals(currentUserId)
        .map<List<WithdrawalRecord>, UiState<List<WithdrawalRecord>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing withdrawals", rootError)
            emit(UiState.Error(rootError.message ?: "Error al cargar historial de retiros"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _pendingMinedBtc = MutableStateFlow(0.0)
    val pendingMinedBtc: StateFlow<Double> = _pendingMinedBtc.asStateFlow()

    private val _hashWaveSamples = MutableStateFlow(List(24) { 0.85f })
    val hashWaveSamples: StateFlow<List<Float>> = _hashWaveSamples.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _lastWithdrawal = MutableStateFlow<WithdrawalRecord?>(null)
    val lastWithdrawal: StateFlow<WithdrawalRecord?> = _lastWithdrawal.asStateFlow()

    private var tickStep = 0
    private var isSyncing = false

    init {
        viewModelScope.launch {
            repository.ensureProfileExists(currentUser)
        }
        startMiningLoop()
    }

    private fun startMiningLoop() {
        viewModelScope.launch {
            while (isActive) {
                delay(250L)
                val profile = (profileState.value as? UiState.Success)?.data
                if (profile != null && profile.miningActive) {
                    val increment = profile.activePlan.btcPerSecond * 0.25
                    _pendingMinedBtc.update { it + increment }
                    tickStep++
                    val waveRatio = (0.86f + 0.12f * sin(tickStep * 0.45f)).coerceIn(0.65f, 1.0f)
                    _hashWaveSamples.update { current ->
                        (current.drop(1) + waveRatio)
                    }
                    if (tickStep % 32 == 0) {
                        flushPendingMined(profile, profile.miningActive)
                    }
                } else {
                    _hashWaveSamples.update { current ->
                        current.drop(1) + 0.08f
                    }
                }
            }
        }
    }

    private suspend fun flushPendingMined(profile: MinerProfile, nextActive: Boolean): Boolean {
        if (isSyncing) return false
        isSyncing = true
        return try {
            val pending = _pendingMinedBtc.value
            val result = repository.syncMiningProgress(
                userId = currentUserId,
                newBalanceBtc = profile.btcBalance + pending,
                newTotalMinedBtc = profile.totalMinedBtc + pending,
                miningActive = nextActive
            )
            if (result.isSuccess) {
                _pendingMinedBtc.update { (it - pending).coerceAtLeast(0.0) }
                true
            } else {
                _feedbackMessage.value = result.exceptionOrNull()?.localizedMessage
                    ?: "No se pudo sincronizar con la nube"
                false
            }
        } finally {
            isSyncing = false
        }
    }

    fun toggleMining() {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _isBusy.value = true
            flushPendingMined(profile, !profile.miningActive)
            _isBusy.value = false
        }
    }

    fun syncNow() {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val ok = flushPendingMined(profile, profile.miningActive)
            if (ok) {
                _feedbackMessage.value = "Progreso sincronizado en la nube."
            }
            _isBusy.value = false
        }
    }

    fun selectPlan(targetPlan: MiningPlanType) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        if (profile.activePlan == targetPlan) return
        viewModelScope.launch {
            _isBusy.value = true
            flushPendingMined(profile, profile.miningActive)
            val result = repository.switchPlan(currentUserId, targetPlan)
            _feedbackMessage.value = if (result.isSuccess) {
                if (targetPlan == MiningPlanType.PREMIUM) {
                    "Plan Premium activado: 1.250 H/s en la nube."
                } else {
                    "Cambiado a Plan Básico Gratuito (80 H/s)."
                }
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "No se pudo cambiar el plan."
            }
            _isBusy.value = false
        }
    }

    fun submitWithdrawal(walletAddress: String, amountBtc: Double) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val pending = _pendingMinedBtc.value
            val syncedProfile = if (pending > 0.0) {
                val ok = flushPendingMined(profile, profile.miningActive)
                if (ok) {
                    profile.copy(
                        btcBalance = profile.btcBalance + pending,
                        totalMinedBtc = profile.totalMinedBtc + pending
                    )
                } else {
                    profile
                }
            } else {
                profile
            }

            val result = repository.submitWithdrawal(
                userId = currentUserId,
                walletAddress = walletAddress,
                amountBtc = amountBtc,
                currentProfile = syncedProfile
            )
            result.onSuccess { record ->
                _lastWithdrawal.value = record
                _feedbackMessage.value = "Retiro BTC confirmado hacia ${record.addressType}."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "No se pudo procesar el retiro."
            }
            _isBusy.value = false
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun clearLastWithdrawal() {
        _lastWithdrawal.value = null
    }

    private companion object {
        const val TAG = "MiningVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
