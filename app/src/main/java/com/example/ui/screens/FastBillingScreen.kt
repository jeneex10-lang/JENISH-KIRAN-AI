package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ProductEntity
import com.example.ui.CartTotals
import com.example.ui.theme.DeepTeal
import com.example.ui.theme.DeepTealContainer
import com.example.ui.theme.DividerLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SurfaceCanvas
import com.example.util.CurrencyUtils

@Composable
fun FastBillingScreen(
    products: List<ProductEntity>,
    cartTotals: CartTotals,
    onAddToCart: (ProductEntity) -> Unit,
    onDecrementFromCart: (Long) -> Unit,
    onRemoveFromCart: (Long) -> Unit,
    onClearCart: () -> Unit,
    onAddNewProduct: (name: String, price: Double, unit: String, category: String, gstRate: Double, stock: Int, barcode: String) -> Unit,
    onScanBarcode: () -> Unit,
    onProceedToPayment: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var showAddProductDialog by remember { mutableStateOf(false) }
    var cartExpanded by remember { mutableStateOf(true) }

    val categories = remember(products) {
        listOf("All") + products.map { it.category }.distinct()
    }
    val filteredProducts = remember(products, searchQuery, selectedCategory) {
        products.filter { product ->
            val matchesSearch = searchQuery.isBlank() ||
                product.name.contains(searchQuery, ignoreCase = true) ||
                product.category.contains(searchQuery, ignoreCase = true)
            val matchesCat = selectedCategory == "All" || product.category == selectedCategory
            matchesSearch && matchesCat
        }
    }
    val qtyByProductId = remember(cartTotals) {
        cartTotals.lines.associate { it.product.id to it.quantity }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(SurfaceCanvas)
    ) {
        val isWide = maxWidth >= 680.dp

        if (isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                ProductCatalogPane(
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    categories = categories,
                    selectedCategory = selectedCategory,
                    onSelectCategory = { selectedCategory = it },
                    filteredProducts = filteredProducts,
                    qtyByProductId = qtyByProductId,
                    onAddToCart = onAddToCart,
                    onOpenAddItem = { showAddProductDialog = true },
                    onScanBarcode = onScanBarcode,
                    modifier = Modifier
                        .weight(1.25f)
                        .fillMaxHeight()
                )
                BillCartPanel(
                    cartTotals = cartTotals,
                    expanded = true,
                    onToggleExpand = {},
                    onIncrement = onAddToCart,
                    onDecrement = onDecrementFromCart,
                    onRemove = onRemoveFromCart,
                    onClear = onClearCart,
                    onCollectPayment = onProceedToPayment,
                    showExpandToggle = false,
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                        .padding(12.dp)
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                ProductCatalogPane(
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    categories = categories,
                    selectedCategory = selectedCategory,
                    onSelectCategory = { selectedCategory = it },
                    filteredProducts = filteredProducts,
                    qtyByProductId = qtyByProductId,
                    onAddToCart = onAddToCart,
                    onOpenAddItem = { showAddProductDialog = true },
                    onScanBarcode = onScanBarcode,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
                BillCartPanel(
                    cartTotals = cartTotals,
                    expanded = cartExpanded,
                    onToggleExpand = { cartExpanded = !cartExpanded },
                    onIncrement = onAddToCart,
                    onDecrement = onDecrementFromCart,
                    onRemove = onRemoveFromCart,
                    onClear = onClearCart,
                    onCollectPayment = onProceedToPayment,
                    showExpandToggle = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showAddProductDialog) {
        AddProductDialog(
            onConfirm = { name, price, unit, category, gst, stock, barcode ->
                onAddNewProduct(name, price, unit, category, gst, stock, barcode)
                showAddProductDialog = false
            },
            onDismiss = { showAddProductDialog = false }
        )
    }
}

@Composable
private fun ProductCatalogPane(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    categories: List<String>,
    selectedCategory: String,
    onSelectCategory: (String) -> Unit,
    filteredProducts: List<ProductEntity>,
    qtyByProductId: Map<Long, Int>,
    onAddToCart: (ProductEntity) -> Unit,
    onOpenAddItem: () -> Unit,
    onScanBarcode: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        // Dark Teal Top Bar
        Surface(
            color = DeepTeal,
            shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Fast Billing",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        Text(
                            text = "Tap any item to add to bill",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onScanBarcode,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("billing_scan_barcode_button")
                        ) {
                            Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Scan")
                        }
                        Button(
                            onClick = onOpenAddItem,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White.copy(alpha = 0.16f),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("add_new_product_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add")
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search milk, rice, atta...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search Products") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("billing_search_input")
                )
            }
        }

        // Category Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories) { category ->
                val selected = category == selectedCategory
                FilterChip(
                    selected = selected,
                    onClick = { onSelectCategory(category) },
                    label = { Text(category) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = DeepTeal,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        // Tappable Product Grid
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 148.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(filteredProducts, key = { it.id }) { product ->
                val inCartQty = qtyByProductId[product.id] ?: 0
                ProductGridCard(
                    product = product,
                    inCartQty = inCartQty,
                    onClick = { onAddToCart(product) }
                )
            }
        }
    }
}

@Composable
private fun ProductGridCard(
    product: ProductEntity,
    inCartQty: Int,
    onClick: () -> Unit
) {
    val isSelected = inCartQty > 0
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("product_card_${product.id}"),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) EmeraldSoft.copy(alpha = 0.35f) else Color.White
        ),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) EmeraldPrimary else DividerLight
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = DeepTealContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = product.unit,
                        style = MaterialTheme.typography.labelSmall,
                        color = DeepTeal,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (inCartQty > 0) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(EmeraldPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$inCartQty",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Text(
                        text = "Stock ${product.stockQty}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (product.stockQty <= 8) ErrorCrimson else SlateMuted
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = product.name,
                style = MaterialTheme.typography.titleMedium,
                color = SlateInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = CurrencyUtils.formatInr(product.price),
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono),
                    color = DeepTeal,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "+ Add",
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun BillCartPanel(
    cartTotals: CartTotals,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onIncrement: (ProductEntity) -> Unit,
    onDecrement: (Long) -> Unit,
    onRemove: (Long) -> Unit,
    onClear: () -> Unit,
    onCollectPayment: () -> Unit,
    showExpandToggle: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = Color.White,
        shadowElevation = 10.dp,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        border = BorderStroke(1.dp, DividerLight)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Cart Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(enabled = showExpandToggle, onClick = onToggleExpand)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(GoldSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ShoppingBag,
                            contentDescription = "Current Bill",
                            tint = GoldAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Current Bill (${cartTotals.itemCount} items)",
                            style = MaterialTheme.typography.titleMedium,
                            color = SlateInk
                        )
                        Text(
                            text = "Total: ${CurrencyUtils.formatInr(cartTotals.grandTotal, true)}",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                            color = EmeraldPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (cartTotals.lines.isNotEmpty()) {
                        TextButton(onClick = onClear) {
                            Text("Clear", color = ErrorCrimson)
                        }
                    }
                    if (showExpandToggle) {
                        IconButton(onClick = onToggleExpand) {
                            Icon(
                                imageVector = if (expanded) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                                contentDescription = if (expanded) "Collapse Bill" else "Expand Bill"
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (cartTotals.lines.isEmpty()) {
                        Text(
                            text = "No items added yet. Tap products above to start billing.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SlateMuted,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    } else {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = DividerLight)
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 175.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(cartTotals.lines, key = { it.product.id }) { line ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = line.product.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = SlateInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${CurrencyUtils.formatInr(line.product.price)} x ${line.quantity} = ${CurrencyUtils.formatInr(line.product.price * line.quantity)}",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
                                            color = SlateMuted
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { onDecrement(line.product.id) }) {
                                            Icon(
                                                imageVector = Icons.Filled.Remove,
                                                contentDescription = "Decrease Quantity",
                                                modifier = Modifier.size(18.dp),
                                                tint = DeepTeal
                                            )
                                        }
                                        Text(
                                            text = "${line.quantity}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                                            fontWeight = FontWeight.Bold
                                        )
                                        IconButton(onClick = { onIncrement(line.product) }) {
                                            Icon(
                                                imageVector = Icons.Filled.Add,
                                                contentDescription = "Increase Quantity",
                                                modifier = Modifier.size(18.dp),
                                                tint = EmeraldPrimary
                                            )
                                        }
                                        IconButton(onClick = { onRemove(line.product.id) }) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = "Remove Item",
                                                modifier = Modifier.size(18.dp),
                                                tint = ErrorCrimson
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = DividerLight)

                        // Subtotal, CGST + SGST, Grand Total Breakdown
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            SummaryAmountRow("Subtotal", cartTotals.subtotal)
                            SummaryAmountRow("CGST (2.5%)", cartTotals.cgst)
                            SummaryAmountRow("SGST (2.5%)", cartTotals.sgst)
                            Spacer(Modifier.height(2.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Grand Total",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SlateInk,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = CurrencyUtils.formatInr(cartTotals.grandTotal, true),
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono),
                                    color = DeepTeal,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            if (cartTotals.lines.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onCollectPayment,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("collect_payment_button")
                ) {
                    Icon(Icons.Filled.Payment, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Save Bill / Collect Payment • ${CurrencyUtils.formatInr(cartTotals.grandTotal, true)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryAmountRow(label: String, amount: Double) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = SlateMuted
        )
        Text(
            text = CurrencyUtils.formatInr(amount, true),
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
            color = SlateInk
        )
    }
}

@Composable
private fun AddProductDialog(
    onConfirm: (name: String, price: Double, unit: String, category: String, gstRate: Double, stock: Int, barcode: String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("1 kg") }
    var category by remember { mutableStateOf("Staples") }
    var gstRate by remember { mutableStateOf("5") }
    var stock by remember { mutableStateOf("25") }
    var barcode by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Kirana Item") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Item Name") },
                    placeholder = { Text("e.g., Mustard Oil") },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Price (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Unit") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = gstRate,
                        onValueChange = { gstRate = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("GST %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = stock,
                        onValueChange = { stock = it.filter { c -> c.isDigit() } },
                        label = { Text("Stock Qty") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = barcode,
                    onValueChange = { barcode = it.trim() },
                    label = { Text("Barcode (Optional)") },
                    placeholder = { Text("e.g., 8901058852417") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = price.toDoubleOrNull() ?: 0.0
                    val g = gstRate.toDoubleOrNull() ?: 5.0
                    val s = stock.toIntOrNull() ?: 20
                    if (name.isNotBlank() && p > 0) {
                        onConfirm(name, p, unit, category, g, s, barcode)
                    }
                },
                enabled = name.isNotBlank() && (price.toDoubleOrNull() ?: 0.0) > 0,
                colors = ButtonDefaults.buttonColors(containerColor = DeepTeal)
            ) {
                Text("Add Item")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
