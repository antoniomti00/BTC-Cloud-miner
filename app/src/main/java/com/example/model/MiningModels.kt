package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.roundToLong

enum class MiningPlanType(
    val id: String,
    val hashRateHs: Double,
    val btcPerSecond: Double,
    val withdrawalFeeBtc: Double,
    val poolNodesLabel: String
) {
    FREE(
        id = "FREE",
        hashRateHs = 80.0,
        btcPerSecond = 0.00000032,
        withdrawalFeeBtc = 0.00000050,
        poolNodesLabel = "2 Nodos"
    ),
    PREMIUM(
        id = "PREMIUM",
        hashRateHs = 1250.0,
        btcPerSecond = 0.00000500,
        withdrawalFeeBtc = 0.0,
        poolNodesLabel = "24 Nodos"
    );

    companion object {
        fun fromRaw(raw: String): MiningPlanType =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: FREE
    }
}

@Keep
@IgnoreExtraProperties
data class MinerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val planId: String = MiningPlanType.FREE.id,
    val hashRateHs: Double = MiningPlanType.FREE.hashRateHs,
    val btcBalance: Double = 0.0,
    val totalMinedBtc: Double = 0.0,
    val totalWithdrawnBtc: Double = 0.0,
    val miningActive: Boolean = true,
    val savedWalletAddress: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val activePlan: MiningPlanType
        get() = MiningPlanType.fromRaw(planId)
}

@Keep
@IgnoreExtraProperties
data class WithdrawalRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val walletAddress: String = "",
    val addressType: String = "",
    val amountBtc: Double = 0.0,
    val feeBtc: Double = 0.0,
    val netBtc: Double = 0.0,
    val planAtWithdrawal: String = MiningPlanType.FREE.id,
    val txHash: String = "",
    val status: String = STATUS_CONFIRMED,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        const val STATUS_PROCESSING = "PROCESSING"
        const val STATUS_CONFIRMED = "CONFIRMED"
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

object BtcFormatter {
    const val MIN_WITHDRAWAL_BTC = 0.00000100
    private const val BTC_REFERENCE_USD = 95400.0

    private val btcFormat = DecimalFormat("0.00000000", DecimalFormatSymbols(Locale.US))
    private val usdFormat = DecimalFormat("#,##0.00", DecimalFormatSymbols(Locale.US))
    private val intFormat = DecimalFormat("#,##0", DecimalFormatSymbols(Locale.US))

    fun formatBtc(amount: Double): String = "${btcFormat.format(amount.coerceAtLeast(0.0))} BTC"

    fun formatBtcPlain(amount: Double): String = btcFormat.format(amount.coerceAtLeast(0.0))

    fun formatSats(amountBtc: Double): String {
        val sats = (amountBtc.coerceAtLeast(0.0) * 100_000_000.0).roundToLong()
        return "${intFormat.format(sats)} sats"
    }

    fun formatUsdEstimate(amountBtc: Double): String {
        val usd = amountBtc.coerceAtLeast(0.0) * BTC_REFERENCE_USD
        return "~$${usdFormat.format(usd)} USD"
    }

    fun formatHashRate(hashRateHs: Double): String {
        return if (hashRateHs >= 1000.0) {
            "${intFormat.format(hashRateHs.roundToLong())} H/s"
        } else {
            "${hashRateHs.roundToLong()} H/s"
        }
    }

    fun detectWalletAddressType(rawAddress: String): String {
        val trimmed = rawAddress.trim()
        return when {
            trimmed.startsWith("bc1p", ignoreCase = true) -> "BTC Taproot"
            trimmed.startsWith("bc1q", ignoreCase = true) ||
                trimmed.startsWith("tb1", ignoreCase = true) -> "BTC SegWit (Bech32)"
            trimmed.startsWith("3") && trimmed.length in 26..35 -> "BTC SegWit (P2SH)"
            trimmed.startsWith("1") && trimmed.length in 26..35 -> "BTC Legacy (P2PKH)"
            trimmed.startsWith("0x", ignoreCase = true) && trimmed.length >= 20 -> "Wallet EVM"
            else -> "Wallet Externa"
        }
    }

    fun isValidWalletAddress(rawAddress: String): Boolean {
        val trimmed = rawAddress.trim()
        return trimmed.length in 8..120 && !trimmed.contains(" ")
    }
}
