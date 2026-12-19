package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.BillEntity
import com.example.data.local.ShopSettings
import com.example.ui.SummaryStats
import com.example.ui.theme.ChartCardColor
import com.example.ui.theme.ChartCashColor
import com.example.ui.theme.ChartUdharColor
import com.example.ui.theme.ChartUpiColor
import com.example.ui.theme.DeepTeal
import com.example.ui.theme.DeepTealContainer
import com.example.ui.theme.DividerLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SurfaceCanvas
import com.example.util.CurrencyUtils

private data class PaymentMixEntry(
    val label: String,
    val amount: Double,
    val color: Color
)

@Composable
fun ReportsSummaryScreen(
    settings: ShopSettings,
    todayStats: SummaryStats,
    bills: List<BillEntity>,
    onMarkBillWhatsapp: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val todayBills = remember(bills) { bills.filter { CurrencyUtils.isToday(it.createdAt) } }

    val paymentMix = remember(todayStats) {
        listOf(
            PaymentMixEntry("UPI", todayStats.upiAmount, ChartUpiColor),
            PaymentMixEntry("Cash", todayStats.cashAmount, ChartCashColor),
            PaymentMixEntry("Card", todayStats.cardAmount, ChartCardColor),
            PaymentMixEntry("Udhar", todayStats.udharAmount, ChartUdharColor)
        )
    }
    val maxMixAmount = remember(paymentMix) {
        (paymentMix.maxOfOrNull { it.amount } ?: 0.0).coerceAtLeast(1.0)
    }
    val totalMixSum = remember(paymentMix) {
        paymentMix.sumOf { it.amount }.coerceAtLeast(1.0)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(SurfaceCanvas),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            Surface(
                color = DeepTeal,
                shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Text(
                        text = "Aaj Ka Hisaab",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    Text(
                        text = "${settings.shopName} • ${CurrencyUtils.formatTodayHeader()}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }
            }
        }

        // 4 KPI Cards (Total Customers, Total Sale, Total Udhar, Bills sent on WhatsApp)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiStatCard(
                        title = "Total Customers",
                        value = "${todayStats.totalCustomers}",
                        icon = Icons.Filled.Groups,
                        iconTint = DeepTeal,
                        iconBg = DeepTealContainer,
                        modifier = Modifier.weight(1f)
                    )
                    KpiStatCard(
                        title = "Total Sale",
                        value = CurrencyUtils.formatInr(todayStats.totalSale, true),
                        icon = Icons.Filled.CurrencyRupee,
                        iconTint = EmeraldPrimary,
                        iconBg = EmeraldSoft,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiStatCard(
                        title = "Total Udhar",
                        value = CurrencyUtils.formatInr(todayStats.totalUdhar, true),
                        icon = Icons.Filled.Book,
                        iconTint = GoldAccent,
                        iconBg = GoldSoft,
                        modifier = Modifier.weight(1f)
                    )
                    KpiStatCard(
                        title = "Bills on WhatsApp",
                        value = "${todayStats.billsSentOnWhatsapp}",
                        icon = Icons.Filled.Share,
                        iconTint = EmeraldPrimary,
                        iconBg = EmeraldSoft,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Payment Mix Horizontal Bar Chart
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, DividerLight),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Payment Mix Breakdown",
                                style = MaterialTheme.typography.titleMedium,
                                color = SlateInk,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "UPI, Cash, Card & Udhar share today",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SlateMuted
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.Assessment,
                            contentDescription = null,
                            tint = DeepTeal
                        )
                    }

                    paymentMix.forEach { entry ->
                        val ratio = if (todayStats.totalSale > 0) {
                            (entry.amount / maxMixAmount).toFloat().coerceIn(0f, 1f)
                        } else 0f
                        val pct = if (todayStats.totalSale > 0) {
                            ((entry.amount / totalMixSum) * 100).toInt()
                        } else 0

                        val animatedFraction by animateFloatAsState(
                            targetValue = ratio,
                            animationSpec = tween(durationMillis = 500),
                            label = "bar_${entry.label}"
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(entry.color)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = entry.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = SlateInk
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "($pct%)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SlateMuted
                                    )
                                }
                                Text(
                                    text = CurrencyUtils.formatInr(entry.amount, true),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                                    color = SlateInk,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(14.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(Color(0xFFF1F5F9))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(animatedFraction)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(entry.color)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Today's Bills Section
        item {
            Text(
                text = "Today's Bills (${todayBills.size})",
                style = MaterialTheme.typography.titleLarge,
                color = SlateInk,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 8.dp)
            )
        }

        if (todayBills.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, DividerLight),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = "No bills recorded today yet. Complete a sale in Fast Billing to populate Aaj Ka Hisaab.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateMuted,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(todayBills, key = { it.id }) { bill ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 5.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, DividerLight),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${bill.billNumber} • ${bill.paymentMode}",
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                                color = SlateInk,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${CurrencyUtils.formatDateTime(bill.createdAt)} • GST ${CurrencyUtils.formatInr(bill.cgst + bill.sgst, true)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SlateMuted
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = CurrencyUtils.formatInr(bill.grandTotal, true),
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                                color = DeepTeal,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = {
                                    val msg = CurrencyUtils.buildBillWhatsappMessage(settings, bill)
                                    CurrencyUtils.openWhatsAppMessage(context, null, msg)
                                    onMarkBillWhatsapp(bill.id)
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = "Share Bill on WhatsApp",
                                    tint = EmeraldPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, DividerLight),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono),
                color = SlateInk,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = SlateMuted
            )
        }
    }
}
