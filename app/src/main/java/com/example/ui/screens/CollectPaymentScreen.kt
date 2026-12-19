package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.CustomerEntity
import com.example.data.local.ShopSettings
import com.example.ui.CartTotals
import com.example.ui.components.AddCustomerDialog
import com.example.ui.theme.DeepTeal
import com.example.ui.theme.DeepTealContainer
import com.example.ui.theme.DividerLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.ErrorSoft
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SurfaceCanvas
import com.example.util.CurrencyUtils
import com.example.util.QrCodeGenerator

private enum class PaymentTab(val label: String, val icon: ImageVector) {
    UPI("UPI", Icons.Filled.QrCode2),
    CASH("Cash", Icons.Filled.Payments),
    CARD("Card", Icons.Filled.CreditCard),
    UDHAR("Udhar", Icons.Filled.Book),
    SPLIT("Split", Icons.Filled.CallSplit)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectPaymentScreen(
    cartTotals: CartTotals,
    settings: ShopSettings,
    customers: List<CustomerEntity>,
    onBack: () -> Unit,
    onConfirmUpi: () -> Unit,
    onConfirmCash: () -> Unit,
    onConfirmCard: () -> Unit,
    onConfirmUdhar: (CustomerEntity) -> Unit,
    onConfirmSplit: (cashPortion: Double, upiPortion: Double) -> Unit,
    onAddCustomer: (name: String, phone: String, limit: Double, onCreated: (Long) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val tabs = PaymentTab.entries

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SurfaceCanvas)
    ) {
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = "Collect Payment",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Text(
                        text = "${cartTotals.itemCount} items • GST included",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Billing",
                        tint = Color.White
                    )
                }
            },
            actions = {
                Surface(
                    color = EmeraldPrimary,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.padding(end = 12.dp)
                ) {
                    Text(
                        text = CurrencyUtils.formatInr(cartTotals.grandTotal, true),
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = DeepTeal)
        )

        // 5 Payment Mode Tabs
        ScrollableTabRow(
            selectedTabIndex = selectedTabIndex,
            containerColor = Color.White,
            contentColor = DeepTeal,
            edgePadding = 8.dp
        ) {
            tabs.forEachIndexed { index, tab ->
                Tab(
                    selected = selectedTabIndex == index,
                    onClick = { selectedTabIndex = index },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(tab.label, fontWeight = FontWeight.SemiBold)
                        }
                    },
                    modifier = Modifier.testTag("payment_tab_${tab.name.lowercase()}")
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (tabs[selectedTabIndex]) {
                PaymentTab.UPI -> UpiPaymentTab(
                    amount = cartTotals.grandTotal,
                    settings = settings,
                    onConfirm = onConfirmUpi
                )
                PaymentTab.CASH -> CashPaymentTab(
                    amount = cartTotals.grandTotal,
                    onConfirm = onConfirmCash
                )
                PaymentTab.CARD -> CardPaymentTab(
                    amount = cartTotals.grandTotal,
                    onConfirm = onConfirmCard
                )
                PaymentTab.UDHAR -> UdharPaymentTab(
                    amount = cartTotals.grandTotal,
                    settings = settings,
                    customers = customers,
                    onConfirmUdhar = onConfirmUdhar,
                    onAddCustomer = onAddCustomer
                )
                PaymentTab.SPLIT -> SplitPaymentTab(
                    totalAmount = cartTotals.grandTotal,
                    settings = settings,
                    onConfirmSplit = onConfirmSplit
                )
            }
        }
    }
}

@Composable
private fun UpiPaymentTab(
    amount: Double,
    settings: ShopSettings,
    onConfirm: () -> Unit
) {
    val upiUri = remember(settings.upiId, settings.shopName, amount) {
        CurrencyUtils.buildUpiPayUri(settings.upiId, settings.shopName, amount)
    }
    val qrBitmap = remember(upiUri) {
        QrCodeGenerator.generateQrBitmap(upiUri, 540)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, DividerLight),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                color = EmeraldSoft,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "SCAN & PAY VIA ANY UPI APP",
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = settings.shopName,
                style = MaterialTheme.typography.titleLarge,
                color = SlateInk
            )
            Text(
                text = settings.upiId,
                style = MaterialTheme.typography.bodyMedium,
                color = SlateMuted
            )
            Spacer(Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(2.dp, DeepTeal.copy(alpha = 0.2f)),
                color = Color.White
            ) {
                if (qrBitmap != null) {
                    Image(
                        bitmap = qrBitmap,
                        contentDescription = "UPI QR Code for ${settings.shopName}",
                        modifier = Modifier
                            .size(216.dp)
                            .padding(12.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier.size(216.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("QR unavailable")
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = CurrencyUtils.formatInr(amount, true),
                style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMono),
                color = DeepTeal
            )
            Text(
                text = "Exact bill amount pre-filled in QR",
                style = MaterialTheme.typography.bodyMedium,
                color = SlateMuted
            )
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("upi_mark_received_button")
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Customer paid — mark received", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun CashPaymentTab(
    amount: Double,
    onConfirm: () -> Unit
) {
    var cashInput by remember(amount) { mutableStateOf("") }
    val cashReceived = cashInput.toDoubleOrNull() ?: 0.0
    val changeToReturn = CurrencyUtils.round2(cashReceived - amount)
    val notes = listOf(10, 20, 50, 100, 200, 500)

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, DividerLight),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Tap Notes Received",
                style = MaterialTheme.typography.titleMedium,
                color = SlateInk
            )

            // 6 Tappable Indian Note Buttons (2 rows x 3 cols)
            notes.chunked(3).forEach { rowNotes ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowNotes.forEach { note ->
                        OutlinedButton(
                            onClick = {
                                val next = CurrencyUtils.round2(cashReceived + note)
                                cashInput = if (next % 1.0 == 0.0) next.toInt().toString() else next.toString()
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, DeepTeal.copy(alpha = 0.4f)),
                            contentPadding = PaddingValues(vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("note_button_$note")
                        ) {
                            Text(
                                text = "₹$note",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                                color = DeepTeal,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        cashInput = if (amount % 1.0 == 0.0) amount.toInt().toString() else String.format("%.2f", amount)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Exact ${CurrencyUtils.formatInr(amount, true)}")
                }
                OutlinedButton(
                    onClick = { cashInput = "" },
                    modifier = Modifier.weight(0.6f)
                ) {
                    Text("Clear", color = ErrorCrimson)
                }
            }

            OutlinedTextField(
                value = cashInput,
                onValueChange = { cashInput = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("Cash Received (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Change / Give Back Banner
            Surface(
                color = when {
                    cashReceived == 0.0 -> DeepTealContainer.copy(alpha = 0.4f)
                    changeToReturn >= 0 -> EmeraldSoft
                    else -> GoldSoft
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            cashReceived == 0.0 -> "Bill Amount"
                            changeToReturn >= 0 -> "Give back:"
                            else -> "Remaining cash:"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = SlateInk
                    )
                    Text(
                        text = when {
                            cashReceived == 0.0 -> CurrencyUtils.formatInr(amount, true)
                            changeToReturn >= 0 -> CurrencyUtils.formatInr(changeToReturn, true)
                            else -> CurrencyUtils.formatInr(-changeToReturn, true)
                        },
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMono),
                        color = when {
                            cashReceived == 0.0 -> DeepTeal
                            changeToReturn >= 0 -> EmeraldPrimary
                            else -> GoldAccent
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Button(
                onClick = onConfirm,
                enabled = cashReceived == 0.0 || changeToReturn >= 0,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_cash_payment_button")
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (changeToReturn > 0) {
                        "Confirm Cash (Return ${CurrencyUtils.formatInr(changeToReturn, true)})"
                    } else {
                        "Confirm Cash Payment"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun CardPaymentTab(
    amount: Double,
    onConfirm: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, DividerLight),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(DeepTealContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.CreditCard,
                    contentDescription = "Card POS",
                    tint = DeepTeal,
                    modifier = Modifier.size(34.dp)
                )
            }
            Text(
                text = "Card / POS Swipe",
                style = MaterialTheme.typography.titleLarge,
                color = SlateInk
            )
            Text(
                text = "RuPay • Visa • Mastercard • Debit / Credit",
                style = MaterialTheme.typography.bodyMedium,
                color = SlateMuted,
                textAlign = TextAlign.Center
            )
            Text(
                text = CurrencyUtils.formatInr(amount, true),
                style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMono),
                color = DeepTeal
            )
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = DeepTeal),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("mark_card_received_button")
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Mark Card Payment Received", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun UdharPaymentTab(
    amount: Double,
    settings: ShopSettings,
    customers: List<CustomerEntity>,
    onConfirmUdhar: (CustomerEntity) -> Unit,
    onAddCustomer: (name: String, phone: String, limit: Double, onCreated: (Long) -> Unit) -> Unit
) {
    val context = LocalContext.current
    var selectedCustomerId by remember { mutableStateOf<Long?>(null) }
    var showAddCustomer by remember { mutableStateOf(false) }

    LaunchedEffect(customers) {
        if (selectedCustomerId == null && customers.isNotEmpty()) {
            selectedCustomerId = customers.first().id
        }
    }

    val selectedCustomer = customers.firstOrNull { it.id == selectedCustomerId } ?: customers.firstOrNull()

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, DividerLight),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Select Customer",
                    style = MaterialTheme.typography.titleMedium,
                    color = SlateInk
                )
                OutlinedButton(onClick = { showAddCustomer = true }) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Customer")
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(customers, key = { it.id }) { customer ->
                    val isSelected = customer.id == selectedCustomer?.id
                    Surface(
                        color = if (isSelected) DeepTeal else Color(0xFFF6F8F8),
                        border = BorderStroke(1.dp, if (isSelected) DeepTeal else DividerLight),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedCustomerId = customer.id }
                            .testTag("udhar_customer_${customer.id}")
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text(
                                text = customer.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isSelected) Color.White else SlateInk
                            )
                            Text(
                                text = "Due: ${CurrencyUtils.formatInr(customer.pendingBalance)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) GoldSoft else GoldAccent
                            )
                        }
                    }
                }
            }

            if (selectedCustomer != null) {
                val newTotalDue = CurrencyUtils.round2(selectedCustomer.pendingBalance + amount)
                val limitRatio = if (selectedCustomer.creditLimit > 0) {
                    (newTotalDue / selectedCustomer.creditLimit).toFloat().coerceIn(0f, 1f)
                } else 1f
                val overLimit = newTotalDue > selectedCustomer.creditLimit

                Surface(
                    color = if (overLimit) ErrorSoft.copy(alpha = 0.55f) else GoldSoft.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LedgerRow("Previous Pending Balance", selectedCustomer.pendingBalance)
                        LedgerRow("Current Bill", amount)
                        HorizontalDivider(color = DividerLight)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "New Total Due",
                                style = MaterialTheme.typography.titleMedium,
                                color = SlateInk,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = CurrencyUtils.formatInr(newTotalDue, true),
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono),
                                color = if (overLimit) ErrorCrimson else GoldAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { limitRatio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (overLimit) ErrorCrimson else GoldAccent,
                            trackColor = Color.White
                        )
                        Text(
                            text = if (overLimit) {
                                "Exceeds credit limit of ${CurrencyUtils.formatInr(selectedCustomer.creditLimit)}"
                            } else {
                                "Credit limit: ${CurrencyUtils.formatInr(selectedCustomer.creditLimit)}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (overLimit) ErrorCrimson else SlateMuted
                        )
                    }
                }

                Button(
                    onClick = { onConfirmUdhar(selectedCustomer) },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("add_to_udhar_button")
                ) {
                    Icon(Icons.Filled.Book, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Add ${CurrencyUtils.formatInr(amount, true)} to Udhar & Save", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        val msg = CurrencyUtils.buildUdharReminderMessage(
                            settings = settings,
                            customerName = selectedCustomer.name,
                            totalDue = newTotalDue
                        )
                        CurrencyUtils.openWhatsAppMessage(context, selectedCustomer.phone, msg)
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, EmeraldPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("send_udhar_whatsapp_reminder")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, tint = EmeraldPrimary)
                    Spacer(Modifier.width(8.dp))
                    Text("Send WhatsApp Reminder (with UPI link)", color = EmeraldPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (showAddCustomer) {
        AddCustomerDialog(
            onConfirm = { name, phone, limit ->
                onAddCustomer(name, phone, limit) { newId ->
                    selectedCustomerId = newId
                }
                showAddCustomer = false
            },
            onDismiss = { showAddCustomer = false }
        )
    }
}

@Composable
private fun LedgerRow(label: String, value: Double) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = SlateMuted)
        Text(
            text = CurrencyUtils.formatInr(value, true),
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
            color = SlateInk,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun SplitPaymentTab(
    totalAmount: Double,
    settings: ShopSettings,
    onConfirmSplit: (cashPortion: Double, upiPortion: Double) -> Unit
) {
    var cashInput by remember(totalAmount) {
        val half = CurrencyUtils.round2(totalAmount / 2.0)
        mutableStateOf(if (half % 1.0 == 0.0) half.toInt().toString() else half.toString())
    }
    val cashAmount = (cashInput.toDoubleOrNull() ?: 0.0).coerceIn(0.0, totalAmount)
    val upiAmount = CurrencyUtils.round2((totalAmount - cashAmount).coerceAtLeast(0.0))

    val splitUpiUri = remember(settings.upiId, settings.shopName, upiAmount) {
        CurrencyUtils.buildUpiPayUri(settings.upiId, settings.shopName, upiAmount, "Split Bill UPI")
    }
    val splitQr = remember(splitUpiUri) {
        if (upiAmount > 0) QrCodeGenerator.generateQrBitmap(splitUpiUri, 360) else null
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, DividerLight),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Split Cash + UPI",
                style = MaterialTheme.typography.titleMedium,
                color = SlateInk
            )
            Text(
                text = "Enter the Cash portion received; remaining UPI amount updates automatically.",
                style = MaterialTheme.typography.bodyMedium,
                color = SlateMuted
            )

            OutlinedTextField(
                value = cashInput,
                onValueChange = { raw ->
                    val filtered = raw.filter { c -> c.isDigit() || c == '.' }
                    val parsed = filtered.toDoubleOrNull()
                    if (parsed == null || parsed <= totalAmount) {
                        cashInput = filtered
                    }
                },
                label = { Text("Cash Amount (₹)") },
                leadingIcon = { Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("split_cash_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(50, 100, 200, 500).filter { it <= totalAmount }.forEach { preset ->
                    OutlinedButton(
                        onClick = { cashInput = preset.toString() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("₹$preset")
                    }
                }
            }

            Surface(
                color = EmeraldSoft.copy(alpha = 0.6f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Remaining UPI Amount", style = MaterialTheme.typography.bodyMedium, color = SlateMuted)
                        Text(
                            text = CurrencyUtils.formatInr(upiAmount, true),
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMono),
                            color = EmeraldPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (splitQr != null) {
                        Image(
                            bitmap = splitQr,
                            contentDescription = "Split UPI QR",
                            modifier = Modifier
                                .size(92.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White)
                                .padding(4.dp)
                        )
                    }
                }
            }

            Button(
                onClick = { onConfirmSplit(cashAmount, upiAmount) },
                colors = ButtonDefaults.buttonColors(containerColor = DeepTeal),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_split_payment_button")
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Confirm Split (${CurrencyUtils.formatInr(cashAmount)} Cash + ${CurrencyUtils.formatInr(upiAmount)} UPI)",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
