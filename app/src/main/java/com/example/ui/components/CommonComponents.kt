package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.BillEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.ProductEntity
import com.example.data.local.ShopSettings
import com.example.ui.theme.DeepTeal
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
import com.example.util.CurrencyUtils
import java.io.File

@Composable
fun ShopLogoAvatar(
    logoPath: String?,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val hasCustomFile = remember(logoPath) {
        !logoPath.isNullOrBlank() && File(logoPath).exists()
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White)
            .border(1.5.dp, Color.White.copy(alpha = 0.6f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (hasCustomFile) {
            AsyncImage(
                model = File(logoPath!!),
                contentDescription = "Shop Logo",
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.img_kirana_badge_1797600844179),
                contentDescription = "Default Store Logo",
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        }
    }
}

@Composable
fun BillSavedSuccessDialog(
    bill: BillEntity,
    settings: ShopSettings,
    onShareWhatsapp: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        icon = {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(EmeraldSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Payment Saved",
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(34.dp)
                )
            }
        },
        title = {
            Text(
                text = "Bill Saved!",
                style = MaterialTheme.typography.headlineSmall,
                color = SlateInk
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${bill.billNumber} • ${bill.paymentMode}",
                    style = MaterialTheme.typography.labelLarge,
                    color = EmeraldPrimary
                )
                Text(
                    text = CurrencyUtils.formatInr(bill.grandTotal, showDecimals = true),
                    style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMono),
                    color = DeepTeal
                )
                Text(
                    text = "${bill.itemCount} items • Stock updated automatically.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateMuted
                )
                if (bill.customerName != null && bill.udharAmount > 0) {
                    Surface(
                        color = GoldSoft,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "Added ${CurrencyUtils.formatInr(bill.udharAmount, true)} to ${bill.customerName}'s Udhar Khata.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SlateInk,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val msg = CurrencyUtils.buildBillWhatsappMessage(settings, bill)
                    CurrencyUtils.openWhatsAppMessage(context, null, msg)
                    onShareWhatsapp()
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier.testTag("bill_saved_whatsapp_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Share on WhatsApp")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("bill_saved_done_button")
            ) {
                Text("Done")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockInventorySheet(
    products: List<ProductEntity>,
    onRestock: (Long, Int) -> Unit,
    onUpdateProduct: (ProductEntity) -> Unit,
    onAddNewItem: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Stock Inventory",
                        style = MaterialTheme.typography.headlineSmall,
                        color = SlateInk
                    )
                    Text(
                        text = "${products.size} products • ${products.sumOf { it.stockQty }} total units",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateMuted
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = onAddNewItem) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Item")
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Stock Sheet")
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.height(400.dp)
            ) {
                items(products, key = { it.id }) { product ->
                    val isLow = product.stockQty <= 8
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isLow) ErrorSoft.copy(alpha = 0.45f) else Color(0xFFF8FAFA)
                        ),
                        border = BorderStroke(1.dp, if (isLow) ErrorCrimson.copy(alpha = 0.3f) else DividerLight),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = product.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SlateInk
                                )
                                Text(
                                    text = "${product.unit} • ${CurrencyUtils.formatInr(product.price)} • GST ${product.gstRate.toInt()}%",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SlateMuted
                                )
                                Text(
                                    text = if (isLow) "Low stock: ${product.stockQty} left" else "In stock: ${product.stockQty}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isLow) ErrorCrimson else EmeraldPrimary
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { editingProduct = product },
                                    modifier = Modifier.testTag("edit_stock_product_${product.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = "Edit ${product.name}",
                                        tint = DeepTeal,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Button(
                                    onClick = { onRestock(product.id, 10) },
                                    colors = ButtonDefaults.buttonColors(containerColor = DeepTeal),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("+10 Stock")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingProduct?.let { target ->
        EditProductDialog(
            product = target,
            onSave = { updated ->
                onUpdateProduct(updated)
                editingProduct = null
            },
            onDismiss = { editingProduct = null }
        )
    }
}

@Composable
fun EditProductDialog(
    product: ProductEntity,
    onSave: (ProductEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(product.id) { mutableStateOf(product.name) }
    var price by remember(product.id) {
        mutableStateOf(
            if (product.price % 1.0 == 0.0) product.price.toInt().toString()
            else String.format("%.2f", product.price)
        )
    }
    var unit by remember(product.id) { mutableStateOf(product.unit) }
    var barcode by remember(product.id) { mutableStateOf(product.barcode) }
    var gstRate by remember(product.id) { mutableStateOf(product.gstRate) }
    val gstOptions = remember { listOf(0.0, 5.0, 12.0, 18.0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text("Edit Product") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Product Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_product_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Price / MRP (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_product_price_input")
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Unit") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = barcode,
                    onValueChange = { barcode = it.trim() },
                    label = { Text("Barcode (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "GST Rate",
                        style = MaterialTheme.typography.labelMedium,
                        color = SlateMuted
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        gstOptions.forEach { rate ->
                            FilterChip(
                                selected = gstRate == rate,
                                onClick = { gstRate = rate },
                                label = { Text("${rate.toInt()}%") }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            val parsedPrice = price.toDoubleOrNull() ?: 0.0
            Button(
                onClick = {
                    if (name.isNotBlank() && parsedPrice > 0.0) {
                        onSave(
                            product.copy(
                                name = name.trim(),
                                price = CurrencyUtils.round2(parsedPrice),
                                unit = unit.trim().ifEmpty { "1 pc" },
                                barcode = barcode.trim(),
                                gstRate = gstRate
                            )
                        )
                    }
                },
                enabled = name.isNotBlank() && parsedPrice > 0.0,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier.testTag("edit_product_save_button")
            ) {
                Text("Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UdharKhataDirectorySheet(
    customers: List<CustomerEntity>,
    settings: ShopSettings,
    onRecordPayment: (Long, Double) -> Unit,
    onAddCustomer: (String, String, Double) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showAddDialog by remember { mutableStateOf(false) }
    var settleCustomer by remember { mutableStateOf<CustomerEntity?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Udhar Khata",
                        style = MaterialTheme.typography.headlineSmall,
                        color = SlateInk
                    )
                    val totalPending = customers.sumOf { it.pendingBalance }
                    Text(
                        text = "${customers.size} customers • Total due ${CurrencyUtils.formatInr(totalPending)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = GoldAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { showAddDialog = true }) {
                        Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Udhar Khata")
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.height(420.dp)
            ) {
                items(customers, key = { it.id }) { customer ->
                    val ratio = if (customer.creditLimit > 0) {
                        (customer.pendingBalance / customer.creditLimit).toFloat().coerceIn(0f, 1f)
                    } else 0f
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFDFBF7)),
                        border = BorderStroke(1.dp, DividerLight),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = customer.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SlateInk
                                    )
                                    Text(
                                        text = "+91 ${customer.phone}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SlateMuted
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = CurrencyUtils.formatInr(customer.pendingBalance, true),
                                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono),
                                        color = if (customer.pendingBalance > 0) GoldAccent else EmeraldPrimary
                                    )
                                    Text(
                                        text = "Limit: ${CurrencyUtils.formatInr(customer.creditLimit)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SlateMuted
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = if (ratio > 0.85f) ErrorCrimson else GoldAccent,
                                trackColor = Color(0xFFEDE9DF)
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { settleCustomer = customer },
                                    enabled = customer.pendingBalance > 0,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Settle / Pay")
                                }
                                Button(
                                    onClick = {
                                        val msg = CurrencyUtils.buildUdharReminderMessage(
                                            settings = settings,
                                            customerName = customer.name,
                                            totalDue = customer.pendingBalance
                                        )
                                        CurrencyUtils.openWhatsAppMessage(context, customer.phone, msg)
                                    },
                                    enabled = customer.pendingBalance > 0,
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("WhatsApp Remind")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddCustomerDialog(
            onConfirm = { name, phone, limit ->
                onAddCustomer(name, phone, limit)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }

    settleCustomer?.let { target ->
        var amountInput by remember(target.id) { mutableStateOf(target.pendingBalance.toInt().toString()) }
        AlertDialog(
            onDismissRequest = { settleCustomer = null },
            title = { Text("Record Udhar Payment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Customer: ${target.name}")
                    Text(
                        "Pending: ${CurrencyUtils.formatInr(target.pendingBalance, true)}",
                        fontWeight = FontWeight.SemiBold,
                        color = GoldAccent
                    )
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Amount Received (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountInput.toDoubleOrNull() ?: 0.0
                        if (amt > 0) onRecordPayment(target.id, amt)
                        settleCustomer = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("Save Payment")
                }
            },
            dismissButton = {
                TextButton(onClick = { settleCustomer = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun AddCustomerDialog(
    onConfirm: (String, String, Double) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var limit by remember { mutableStateOf("2000") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Udhar Customer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Customer Name") },
                    placeholder = { Text("e.g., Ravi Kumar") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { ch -> ch.isDigit() }.take(10) },
                    label = { Text("WhatsApp Phone (10 digits)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true
                )
                OutlinedTextField(
                    value = limit,
                    onValueChange = { limit = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Credit Limit (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedLimit = limit.toDoubleOrNull() ?: 2000.0
                    if (name.isNotBlank()) {
                        onConfirm(name.trim(), phone.ifBlank { "9876543210" }, parsedLimit)
                    }
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = DeepTeal)
            ) {
                Text("Add Customer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
