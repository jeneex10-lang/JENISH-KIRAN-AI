package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.ProductEntity
import com.example.ui.CartTotals
import com.example.ui.theme.DeepTeal
import com.example.ui.theme.DeepTealContainer
import com.example.ui.theme.DividerLight
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SlateMuted
import com.example.util.CurrencyUtils
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import kotlinx.coroutines.delay

@Composable
fun BarcodeScannerScreen(
    cartTotals: CartTotals,
    products: List<ProductEntity>,
    scanFeedback: String?,
    unknownBarcode: String?,
    onBarcodeDetected: (String) -> Unit,
    onClearFeedback: () -> Unit,
    onDismissUnknownBarcode: () -> Unit,
    onSaveUnknownProduct: (name: String, price: Double, unit: String, category: String, gstRate: Double, stock: Int, barcode: String) -> Unit,
    onIncrementProduct: (ProductEntity) -> Unit,
    onDecrementProduct: (Long) -> Unit,
    onRemoveProduct: (Long) -> Unit,
    onCheckout: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var torchEnabled by remember { mutableStateOf(false) }
    var showManualDialog by remember { mutableStateOf(false) }
    var lastCode by remember { mutableStateOf("") }
    var lastScanTime by remember { mutableLongStateOf(0L) }
    var flashSuccessBorder by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(scanFeedback) {
        if (scanFeedback != null) {
            flashSuccessBorder = true
            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            delay(1800)
            flashSuccessBorder = false
            onClearFeedback()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // TOP HALF: CameraX Barcode Viewfinder with dashed frame
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.45f)
                .background(Color(0xFF0A1D1E))
        ) {
            if (hasCameraPermission) {
                CameraBarcodePreview(
                    torchEnabled = torchEnabled,
                    onBarcodeScanned = { code ->
                        val now = System.currentTimeMillis()
                        if (code != lastCode || (now - lastScanTime) > 1400L) {
                            lastCode = code
                            lastScanTime = now
                            onBarcodeDetected(code)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.QrCodeScanner,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Camera permission needed to scan barcodes",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                        ) {
                            Text("Enable Camera")
                        }
                        OutlinedButton(
                            onClick = { showManualDialog = true },
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f))
                        ) {
                            Text("Enter Barcode", color = Color.White)
                        }
                    }
                }
            }

            // Dashed Frame Reticle Overlay (matching screenshot)
            if (hasCameraPermission) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val frameW = size.width * 0.62f
                    val frameH = size.height * 0.54f
                    val left = (size.width - frameW) / 2f
                    val top = (size.height - frameH) / 2f - 10.dp.toPx()

                    val strokeColor = if (flashSuccessBorder) EmeraldBright else Color.White.copy(alpha = 0.92f)
                    drawRoundRect(
                        color = strokeColor,
                        topLeft = Offset(left, top),
                        size = Size(frameW, frameH),
                        cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                        style = Stroke(
                            width = 3.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(22f, 14f), 0f)
                        )
                    )
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.62f),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp)
                ) {
                    Text(
                        text = "Align barcode within frame",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            // Top Floating Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.45f),
                    shape = CircleShape
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.45f),
                        shape = CircleShape
                    ) {
                        IconButton(
                            onClick = { showManualDialog = true },
                            modifier = Modifier.testTag("manual_barcode_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Keyboard,
                                contentDescription = "Manual Barcode Entry",
                                tint = Color.White
                            )
                        }
                    }
                    if (hasCameraPermission) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.45f),
                            shape = CircleShape
                        ) {
                            IconButton(
                                onClick = { torchEnabled = !torchEnabled },
                                modifier = Modifier.testTag("scanner_torch_button")
                            ) {
                                Icon(
                                    imageVector = if (torchEnabled) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                                    contentDescription = "Toggle Flash",
                                    tint = if (torchEnabled) EmeraldBright else Color.White
                                )
                            }
                        }
                    }
                }
            }

            // Live Scan Feedback Toast Pill
            androidx.compose.animation.AnimatedVisibility(
                visible = scanFeedback != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 60.dp)
            ) {
                Surface(
                    color = EmeraldPrimary,
                    shape = RoundedCornerShape(24.dp),
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = scanFeedback.orEmpty(),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // BOTTOM HALF: Live Scanned Cart List + Total & Checkout Footer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.55f)
                .background(Color.White)
        ) {
            if (cartTotals.lines.isEmpty()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.QrCodeScanner,
                        contentDescription = null,
                        tint = DeepTeal.copy(alpha = 0.6f),
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Point camera at any product barcode",
                        style = MaterialTheme.typography.titleMedium,
                        color = SlateInk
                    )
                    Text(
                        text = "Scanned items appear here automatically with live GST total.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateMuted
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Quick test scan (sample barcodes):",
                        style = MaterialTheme.typography.labelMedium,
                        color = SlateMuted
                    )
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(products.filter { it.barcode.isNotBlank() }.take(5), key = { it.id }) { prod ->
                            AssistChip(
                                onClick = { onBarcodeDetected(prod.barcode) },
                                label = { Text("${prod.name} • ${CurrencyUtils.formatInr(prod.price)}") }
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(cartTotals.lines, key = { it.product.id }) { line ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Icon + Quantity Badge (matching screenshot)
                            Box(modifier = Modifier.size(46.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .align(Alignment.BottomStart)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(DeepTealContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Inventory2,
                                        contentDescription = null,
                                        tint = DeepTeal,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .align(Alignment.TopEnd)
                                        .offset(x = 2.dp, y = (-2).dp)
                                        .clip(CircleShape)
                                        .background(EmeraldPrimary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${line.quantity}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Spacer(Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = line.product.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SlateInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${line.product.unit} • @ ${CurrencyUtils.formatInr(line.product.price, true)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SlateMuted
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onDecrementProduct(line.product.id) }) {
                                    Icon(
                                        imageVector = Icons.Filled.Remove,
                                        contentDescription = "Decrease quantity",
                                        tint = DeepTeal,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(onClick = { onIncrementProduct(line.product) }) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Increase quantity",
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = CurrencyUtils.formatInr(line.product.price * line.quantity, true),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                                    color = SlateInk,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(onClick = { onRemoveProduct(line.product.id) }) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Remove item",
                                        tint = ErrorCrimson,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = DividerLight.copy(alpha = 0.6f))
                    }
                }
            }

            HorizontalDivider(color = DividerLight)

            // Sticky Total + Checkout Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Total: ${CurrencyUtils.formatInr(cartTotals.grandTotal, true)}",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono),
                        color = SlateInk,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (cartTotals.itemCount > 0) {
                            "${cartTotals.itemCount} items • Incl. GST ${CurrencyUtils.formatInr(cartTotals.cgst + cartTotals.sgst, true)}"
                        } else {
                            "Scan items to calculate bill"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = SlateMuted
                    )
                }

                Button(
                    onClick = onCheckout,
                    enabled = cartTotals.lines.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepTeal),
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("scanner_checkout_button")
                ) {
                    Text(
                        text = "Checkout",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showManualDialog) {
        var manualCode by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showManualDialog = false },
            title = { Text("Enter Barcode Number") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = manualCode,
                        onValueChange = { manualCode = it.trim() },
                        label = { Text("Barcode (e.g. 8901058852417)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Tip: Scanning an unknown barcode lets you add it to your catalog immediately.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateMuted
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (manualCode.isNotBlank()) {
                            onBarcodeDetected(manualCode)
                        }
                        showManualDialog = false
                    },
                    enabled = manualCode.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepTeal)
                ) {
                    Text("Scan Code")
                }
            },
            dismissButton = {
                TextButton(onClick = { showManualDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (unknownBarcode != null) {
        QuickAddBarcodeProductDialog(
            barcode = unknownBarcode,
            onConfirm = { name, price, unit, category, gst, stock ->
                onSaveUnknownProduct(name, price, unit, category, gst, stock, unknownBarcode)
            },
            onDismiss = onDismissUnknownBarcode
        )
    }
}

@Composable
private fun CameraBarcodePreview(
    torchEnabled: Boolean,
    onBarcodeScanned: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val barcodeScanner = remember {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E,
                Barcode.FORMAT_CODE_128,
                Barcode.FORMAT_CODE_39,
                Barcode.FORMAT_QR_CODE
            )
            .build()
        BarcodeScanning.getClient(options)
    }

    val cameraController = remember(context) {
        LifecycleCameraController(context).apply {
            setEnabledUseCases(CameraController.IMAGE_ANALYSIS)
        }
    }

    LaunchedEffect(torchEnabled) {
        cameraController.enableTorch(torchEnabled)
    }

    DisposableEffect(lifecycleOwner, cameraController, barcodeScanner) {
        val executor = ContextCompat.getMainExecutor(context)
        cameraController.setImageAnalysisAnalyzer(
            executor,
            MlKitAnalyzer(
                listOf(barcodeScanner),
                CameraController.COORDINATE_SYSTEM_VIEW_REFERENCED,
                executor
            ) { result ->
                val barcodes = result?.getValue(barcodeScanner)
                val firstValue = barcodes?.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                if (!firstValue.isNullOrBlank()) {
                    onBarcodeScanned(firstValue)
                }
            }
        )
        cameraController.bindToLifecycle(lifecycleOwner)
        onDispose {
            cameraController.clearImageAnalysisAnalyzer()
            cameraController.unbind()
            barcodeScanner.close()
        }
    }

    AndroidView(
        factory = { ctx ->
            PreviewView(ctx).apply {
                controller = cameraController
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
        },
        modifier = modifier
    )
}

@Composable
private fun QuickAddBarcodeProductDialog(
    barcode: String,
    onConfirm: (name: String, price: Double, unit: String, category: String, gstRate: Double, stock: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("1 pc") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Barcode Scanned") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(color = EmeraldSoft, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = "Barcode: $barcode",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                        color = DeepTeal,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                Text(
                    text = "Save this item once and future scans will add it to the bill automatically.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateMuted
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Product Name") },
                    placeholder = { Text("e.g., Milk Bickis") },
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
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = price.toDoubleOrNull() ?: 0.0
                    if (name.isNotBlank() && p > 0) {
                        onConfirm(name, p, unit, "General", 5.0, 20)
                    }
                },
                enabled = name.isNotBlank() && (price.toDoubleOrNull() ?: 0.0) > 0,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Text("Save & Add to Bill")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
