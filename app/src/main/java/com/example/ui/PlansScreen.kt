package com.example.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BtcFormatter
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

@Composable
fun PlansScreen(
    activePlan: MiningPlanType,
    isBusy: Boolean,
    onSelectPlan: (MiningPlanType) -> Unit,
    modifier: Modifier = Modifier
) {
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
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.plans_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.plans_subtitle),
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary
                    )
                }
            }

            item {
                PlanCard(
                    title = stringResource(R.string.plan_free_name),
                    badge = stringResource(R.string.plan_free_badge),
                    price = stringResource(R.string.plan_free_price),
                    hashRate = stringResource(R.string.plan_free_hash),
                    description = stringResource(R.string.plan_free_desc),
                    dailyYield = BtcFormatter.formatBtc(MiningPlanType.FREE.btcPerSecond * 86400.0),
                    features = listOf(
                        "Minado automático de entrada a 80 H/s",
                        "2 nodos cloud compartidos (Pool Estándar)",
                        "Retiro directo a cualquier dirección BTC o wallet",
                        "Comisión estándar de red: 50 sats"
                    ),
                    accentColor = QuantumCyan,
                    isActive = activePlan == MiningPlanType.FREE,
                    isPremiumCard = false,
                    isBusy = isBusy,
                    actionLabel = stringResource(R.string.plan_activate_free),
                    testTag = "select_free_plan_button",
                    onSelect = { onSelectPlan(MiningPlanType.FREE) }
                )
            }

            item {
                PlanCard(
                    title = stringResource(R.string.plan_premium_name),
                    badge = stringResource(R.string.plan_premium_badge),
                    price = stringResource(R.string.plan_premium_price),
                    hashRate = stringResource(R.string.plan_premium_hash),
                    description = stringResource(R.string.plan_premium_desc),
                    dailyYield = BtcFormatter.formatBtc(MiningPlanType.PREMIUM.btcPerSecond * 86400.0),
                    features = listOf(
                        "Potencia turbo de 1.250 H/s (15,6x más rápido)",
                        "24 nodos ASIC cloud dedicados (Pool Prioritario)",
                        "0% comisión en todos los retiros BTC",
                        "Procesamiento instantáneo a cualquier wallet"
                    ),
                    accentColor = BitcoinAmber,
                    isActive = activePlan == MiningPlanType.PREMIUM,
                    isPremiumCard = true,
                    isBusy = isBusy,
                    actionLabel = stringResource(R.string.plan_activate_premium),
                    testTag = "select_premium_plan_button",
                    onSelect = { onSelectPlan(MiningPlanType.PREMIUM) }
                )
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun PlanCard(
    title: String,
    badge: String,
    price: String,
    hashRate: String,
    description: String,
    dailyYield: String,
    features: List<String>,
    accentColor: Color,
    isActive: Boolean,
    isPremiumCard: Boolean,
    isBusy: Boolean,
    actionLabel: String,
    testTag: String,
    onSelect: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isPremiumCard) ObsidianSurfaceElevated else ObsidianSurface
        ),
        border = BorderStroke(
            width = if (isActive || isPremiumCard) 1.5.dp else 1.dp,
            color = if (isActive) EmeraldActive else if (isPremiumCard) BitcoinAmber.copy(alpha = 0.65f) else ObsidianBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = accentColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (isPremiumCard) Icons.Filled.Diamond else Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor
                        )
                    }
                }

                if (isActive) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = EmeraldActive.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, EmeraldActive)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = null,
                                tint = EmeraldActive,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.plan_active_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldActive
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = price,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isPremiumCard) BitcoinGold else TextSecondary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianCanvas,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = hashRate,
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                        Text(
                            text = "~$dailyYield / 24h",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                features.forEach { feature ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = if (isActive) EmeraldActive else accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = feature,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (isActive) {
                OutlinedButton(
                    onClick = {},
                    enabled = false,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, EmeraldActive.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag(testTag)
                ) {
                    Text(
                        text = stringResource(R.string.plan_active_badge),
                        color = EmeraldActive,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            } else if (isPremiumCard) {
                Button(
                    onClick = onSelect,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BitcoinAmber,
                        contentColor = ObsidianCanvas
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag(testTag)
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                OutlinedButton(
                    onClick = onSelect,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, QuantumCyan),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = QuantumCyan),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag(testTag)
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
