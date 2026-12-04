package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.CurrencyBitcoin
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BtcFormatter
import com.example.model.MinerProfile
import com.example.model.MiningPlanType
import com.example.ui.theme.BitcoinAmber
import com.example.ui.theme.BitcoinGold
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.QuantumCyan
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun DashboardScreen(
    profile: MinerProfile,
    pendingMinedBtc: Double,
    waveSamples: List<Float>,
    isBusy: Boolean,
    onToggleMining: () -> Unit,
    onSyncNow: () -> Unit,
    onNavigateToPlans: () -> Unit,
    onNavigateToWithdraw: () -> Unit,
    modifier: Modifier = Modifier
) {
    val liveBalance = profile.btcBalance + pendingMinedBtc
    val liveTotalMined = profile.totalMinedBtc + pendingMinedBtc
    val activePlan = profile.activePlan
    val estimatedDailyBtc = activePlan.btcPerSecond * 86400.0

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                CloudRigHeroCard(
                    profile = profile,
                    liveBalance = liveBalance,
                    isBusy = isBusy,
                    onToggleMining = onToggleMining,
                    onSyncNow = onSyncNow
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onNavigateToWithdraw,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BitcoinAmber,
                            contentColor = ObsidianCanvas
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("dashboard_withdraw_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Wallet,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.dashboard_quick_withdraw),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = onNavigateToPlans,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            1.dp,
                            if (activePlan == MiningPlanType.FREE) QuantumCyan else BitcoinGold
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (activePlan == MiningPlanType.FREE) QuantumCyan else BitcoinGold
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("dashboard_plans_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RocketLaunch,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (activePlan == MiningPlanType.FREE) {
                                stringResource(R.string.dashboard_quick_upgrade)
                            } else {
                                "Ver Planes"
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            item {
                HashWaveTelemetryCard(
                    activePlan = activePlan,
                    isMiningActive = profile.miningActive,
                    waveSamples = waveSamples
                )
            }

            item {
                Text(
                    text = stringResource(R.string.dashboard_telemetry_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TelemetryStatCard(
                        title = stringResource(R.string.dashboard_yield_daily),
                        value = BtcFormatter.formatBtc(estimatedDailyBtc),
                        subtitle = BtcFormatter.formatUsdEstimate(estimatedDailyBtc),
                        accent = BitcoinGold,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryStatCard(
                        title = stringResource(R.string.dashboard_pool_status),
                        value = activePlan.poolNodesLabel,
                        subtitle = if (activePlan == MiningPlanType.PREMIUM) "Pool Prioritario" else "Pool Estándar",
                        accent = QuantumCyan,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TelemetryStatCard(
                        title = stringResource(R.string.dashboard_total_mined),
                        value = BtcFormatter.formatBtc(liveTotalMined),
                        subtitle = BtcFormatter.formatSats(liveTotalMined),
                        accent = EmeraldActive,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryStatCard(
                        title = stringResource(R.string.dashboard_total_withdrawn),
                        value = BtcFormatter.formatBtc(profile.totalWithdrawnBtc),
                        subtitle = BtcFormatter.formatSats(profile.totalWithdrawnBtc),
                        accent = TextSecondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (activePlan == MiningPlanType.FREE) {
                item {
                    PremiumPromoBanner(onUpgradeClick = onNavigateToPlans)
                }
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun CloudRigHeroCard(
    profile: MinerProfile,
    liveBalance: Double,
    isBusy: Boolean,
    onToggleMining: () -> Unit,
    onSyncNow: () -> Unit
) {
    val activePlan = profile.activePlan
    val infiniteTransition = rememberInfiniteTransition(label = "hash_ring")
    val pulseAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_angle"
    )

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(
            1.dp,
            if (profile.miningActive) BitcoinAmber.copy(alpha = 0.5f) else ObsidianBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_cloud_rig_banner_1796379522875),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.24f,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianSurface.copy(alpha = 0.78f),
                                ObsidianCanvas.copy(alpha = 0.94f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (profile.miningActive) {
                            EmeraldActive.copy(alpha = 0.18f)
                        } else {
                            ObsidianSurfaceElevated
                        },
                        border = BorderStroke(
                            1.dp,
                            if (profile.miningActive) EmeraldActive.copy(alpha = 0.55f) else ObsidianBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (profile.miningActive) EmeraldActive else TextSecondary)
                            )
                            Text(
                                text = if (profile.miningActive) {
                                    stringResource(R.string.dashboard_active_miner)
                                } else {
                                    stringResource(R.string.dashboard_paused_miner)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (profile.miningActive) EmeraldActive else TextSecondary
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (activePlan == MiningPlanType.PREMIUM) {
                            BitcoinAmber.copy(alpha = 0.2f)
                        } else {
                            QuantumCyan.copy(alpha = 0.16f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (activePlan == MiningPlanType.PREMIUM) BitcoinAmber else QuantumCyan
                        )
                    ) {
                        Text(
                            text = if (activePlan == MiningPlanType.PREMIUM) {
                                "PREMIUM • 1.250 H/s"
                            } else {
                                "BÁSICO • 80 H/s"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (activePlan == MiningPlanType.PREMIUM) BitcoinGold else QuantumCyan,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.dashboard_balance_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = BtcFormatter.formatBtc(liveBalance),
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.testTag("btc_balance_text")
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = BtcFormatter.formatSats(liveBalance),
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelMedium,
                                color = BitcoinGold
                            )
                            Text(
                                text = BtcFormatter.formatUsdEstimate(liveBalance),
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                        }
                    }

                    Box(
                        modifier = Modifier.size(86.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeWidth = 6.dp.toPx()
                            val diameter = size.minDimension - strokeWidth
                            val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                            drawArc(
                                color = ObsidianBorder,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = Size(diameter, diameter),
                                style = Stroke(width = strokeWidth)
                            )
                            if (profile.miningActive) {
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        colors = listOf(Color.Transparent, QuantumCyan, BitcoinAmber)
                                    ),
                                    startAngle = pulseAngle,
                                    sweepAngle = 210f,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = Size(diameter, diameter),
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                )
                                val rad = ((pulseAngle + 210f) * PI / 180.0).toFloat()
                                val radius = diameter / 2f
                                val dotX = center.x + radius * cos(rad)
                                val dotY = center.y + radius * sin(rad)
                                drawCircle(
                                    color = BitcoinGold,
                                    radius = 4.5.dp.toPx(),
                                    center = Offset(dotX, dotY)
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Filled.CurrencyBitcoin,
                                contentDescription = null,
                                tint = if (profile.miningActive) BitcoinAmber else TextSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = BtcFormatter.formatHashRate(profile.hashRateHs),
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (profile.miningActive) QuantumCyan else TextSecondary
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onToggleMining,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (profile.miningActive) {
                                ObsidianSurfaceElevated
                            } else {
                                EmeraldActive
                            },
                            contentColor = if (profile.miningActive) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                ObsidianCanvas
                            }
                        ),
                        border = if (profile.miningActive) BorderStroke(1.dp, ObsidianBorder) else null,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("toggle_mining_button")
                    ) {
                        Icon(
                            imageVector = if (profile.miningActive) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (profile.miningActive) {
                                stringResource(R.string.dashboard_pause_mining)
                            } else {
                                stringResource(R.string.dashboard_start_mining)
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    TextButton(
                        onClick = onSyncNow,
                        enabled = !isBusy,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("sync_mining_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Sync,
                            contentDescription = stringResource(R.string.dashboard_sync_cloud),
                            tint = QuantumCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.dashboard_sync_cloud),
                            color = QuantumCyan
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HashWaveTelemetryCard(
    activePlan: MiningPlanType,
    isMiningActive: Boolean,
    waveSamples: List<Float>
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = null,
                        tint = QuantumCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.dashboard_live_pulse),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = if (isMiningActive) {
                        "${BtcFormatter.formatHashRate(activePlan.hashRateHs)} estables"
                    } else {
                        "0 H/s (En pausa)"
                    },
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isMiningActive) EmeraldActive else TextSecondary
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(78.dp)
            ) {
                if (waveSamples.size < 2) return@Canvas
                val stepX = size.width / (waveSamples.size - 1)
                val linePath = Path()
                val fillPath = Path()

                waveSamples.forEachIndexed { index, sample ->
                    val x = index * stepX
                    val y = size.height - (sample.coerceIn(0.05f, 1f) * size.height * 0.85f) - 4.dp.toPx()
                    if (index == 0) {
                        linePath.moveTo(x, y)
                        fillPath.moveTo(x, size.height)
                        fillPath.lineTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                }
                fillPath.lineTo(size.width, size.height)
                fillPath.close()

                val waveColor = if (isMiningActive) QuantumCyan else TextSecondary
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(waveColor.copy(alpha = 0.28f), Color.Transparent)
                    )
                )
                drawPath(
                    path = linePath,
                    color = waveColor,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    }
}

@Composable
private fun TelemetryStatCard(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
            Text(
                text = value,
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun PremiumPromoBanner(onUpgradeClick: () -> Unit) {
    Card(
        onClick = onUpgradeClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceElevated),
        border = BorderStroke(1.dp, BitcoinAmber.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("premium_promo_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = BitcoinAmber.copy(alpha = 0.18f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudQueue,
                        contentDescription = null,
                        tint = BitcoinAmber,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(22.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Escala a 1.250 H/s (Plan Premium)",
                        style = MaterialTheme.typography.titleMedium,
                        color = BitcoinGold
                    )
                    Text(
                        text = "Hasta 1.250 H/s de potencia cloud y 0% comisión en retiros BTC.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = stringResource(R.string.dashboard_quick_upgrade),
                tint = BitcoinAmber
            )
        }
    }
}
