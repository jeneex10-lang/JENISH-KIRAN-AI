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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.ProductEntity
import com.example.ui.CartTotals
import com.example.ui.UnknownBarcodeDraft
import com.example.ui.components.EditProductDialog
import com.example.ui.theme.DeepTeal
import com.example.ui.theme.DeepTealContainer
import com.example.ui.theme.DividerLight
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldSoft
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SlateMuted
import com.example.util.CurrencyUtils
import com.example.util.MrpPriceExtractor
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.math.abs
import kotlinx.coroutines.delay

@Composable
fun BarcodeScannerScreen(
    cartTotals: CartTotals,
    products: List<ProductEntity>,
    scanFeedback: String?,
    isLookingUp: Boolean,
    unknownBarcodeDraft: UnknownBarcodeDraft?,
    onBarcodeDetected: (String, MrpPriceExtractor.ExtractedMrp?, String?) -> Unit,
    onClearFeedback: () -> Unit,
    onDismissUnknownBarcode: () -> Unit,
    onSaveUnknownProduct: (name: String, price: Double, unit: String, category: String, gstRate: Double, stock: Int, barcode: String) -> Unit,
    onIncrementProduct: (ProductEntity) -> Unit,
    onDecrementProduct: (Long) -> Unit,
    onRemoveProduct: (Long) -> Unit,
    onUpdateProduct: (ProductEntity) -> Unit,
    onUpdateProductPrice: (Long, Double) -> Unit,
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
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var lastCode by remember { mutableStateOf("") }
    var lastScanTime by remember { mutableLongStateOf(0L) }
    var flashSuccessBorder by remember { mutableStateOf(false) }

    // Keep the highest-confidence MRP detected on the packet for 6.5s so scanning MRP + barcode together works seamlessly
    var detectedMrpResult by remember { mutableStateOf<MrpPriceExtractor.ExtractedMrp?>(null) }
    var detectedMrpRawText by remember { mutableStateOf<String?>(null) }
    var detectedMrpTime by remember { mutableLongStateOf(0L) }
    val detectedMrp = detectedMrpResult?.amount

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
            delay(2000)
            flashSuccessBorder = false
            onClearFeedback()
        }
    }

    LaunchedEffect(detectedMrpTime) {
        if (detectedMrpTime > 0L) {
            delay(6500)
            if (System.currentTimeMillis() - detectedMrpTime >= 6000L) {
                detectedMrpResult = null
                detectedMrpRawText = null
            }
        }
    }

    fun freshMrpResult(): MrpPriceExtractor.ExtractedMrp? {
        val current = detectedMrpResult
        return if (current != null && (System.currentTimeMillis() - detectedMrpTime) <= 6500L) {
            current
        } else {
            null
        }
    }

    fun freshRawOcr(): String? {
        return if ((System.currentTimeMillis() - detectedMrpTime) <= 6500L) {
            detectedMrpRawText
        } else {
            null
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // TOP HALF: CameraX Barcode + MRP OCR Viewfinder with dashed frame
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.45f)
                .background(Color(0xFF0A1D1E))
        ) {
            if (hasCameraPermission) {
                CameraBarcodePreview(
                    torchEnabled = torchEnabled,
                    onMrpDetected = { extracted, rawText ->
                        val now = System.currentTimeMillis()
                        val existing = detectedMrpResult
                        val existingFresh = existing != null && (now - detectedMrpTime) <= 4500L
                        val existingQuality = if (existing?.hasExplicitDecimal == true || existing?.verifiedByUnitPrice == true) 2 else if (existing?.fromMrpLabel == true) 1 else 0
                        val newQuality = if (extracted.hasExplicitDecimal || extracted.verifiedByUnitPrice) 2 else if (extracted.fromMrpLabel) 1 else 0
                        if (!existingFresh || newQuality >= existingQuality) {
                            detectedMrpResult = extracted
                            detectedMrpRawText = rawText
                            detectedMrpTime = now
                        }
                    },
                    onBarcodeScanned = { code ->
                        val now = System.currentTimeMillis()
                        if (code != lastCode || (now - lastScanTime) > 1500L) {
                            lastCode = code
                            lastScanTime = now
                            onBarcodeDetected(code, freshMrpResult(), freshRawOcr())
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

            // Dashed Frame Reticle Overlay
            if (hasCameraPermission) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val frameW = size.width * 0.66f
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

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = detectedMrp != null,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Surface(
                            color = GoldAccent,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocalOffer,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "MRP spotted: ${CurrencyUtils.formatInr(detectedMrp ?: 0.0)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Surface(
                        color = Color.Black.copy(alpha = 0.62f),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(
                            text = "Keep barcode & MRP in frame for auto-add",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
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

            // Looking Up Product Pill
            androidx.compose.animation.AnimatedVisibility(
                visible = isLookingUp,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 60.dp)
            ) {
                Surface(
                    color = DeepTeal,
                    shape = RoundedCornerShape(24.dp),
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = EmeraldBright,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Finding product name...",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }
            }

            // Live Scan Feedback Toast Pill
            androidx.compose.animation.AnimatedVisibility(
                visible = scanFeedback != null && !isLookingUp,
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
                        text = "Point camera at product barcode & MRP",
                        style = MaterialTheme.typography.titleMedium,
                        color = SlateInk,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Saved items add instantly. New items auto-fetch name online and read MRP from the packet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateMuted,
                        textAlign = TextAlign.Center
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
                                onClick = { onBarcodeDetected(prod.barcode, null, null) },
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
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(cartTotals.lines, key = { it.product.id }) { line ->
                        val spottedMismatch = detectedMrpResult?.let { spotted ->
                            val isActiveLine = line.product.barcode.isNotBlank() &&
                                (line.product.barcode == lastCode || cartTotals.lines.size == 1)
                            if (
                                isActiveLine &&
                                spotted.isSafeForAutoSave &&
                                abs(spotted.amount - line.product.price) >= 0.50
                            ) {
                                spotted.amount
                            } else null
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            // Row 1: Icon + Qty Badge, Full Product Name, Edit + Delete
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.size(44.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .align(Alignment.BottomStart)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(DeepTealContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Inventory2,
                                            contentDescription = null,
                                            tint = DeepTeal,
                                            modifier = Modifier.size(19.dp)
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

                                Text(
                                    text = line.product.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SlateInk,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )

                                IconButton(
                                    onClick = { editingProduct = line.product },
                                    modifier = Modifier.testTag("scanner_edit_item_${line.product.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = "Edit ${line.product.name}",
                                        tint = DeepTeal,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { onRemoveProduct(line.product.id) },
                                    modifier = Modifier.testTag("scanner_remove_item_${line.product.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Remove item",
                                        tint = ErrorCrimson,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }

                            // Row 2: Unit & Price per unit, compact -/+ Stepper, Bold Line Total
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 56.dp, end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${line.product.unit} • @ ${CurrencyUtils.formatInr(line.product.price, true)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SlateMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onDecrementProduct(line.product.id) }) {
                                        Icon(
                                            imageVector = Icons.Filled.Remove,
                                            contentDescription = "Decrease quantity",
                                            tint = DeepTeal,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = "${line.quantity}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                                        color = SlateInk,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    IconButton(onClick = { onIncrementProduct(line.product) }) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = "Increase quantity",
                                            tint = EmeraldPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = CurrencyUtils.formatInr(line.product.price * line.quantity, true),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                                        color = SlateInk,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }

                            if (spottedMismatch != null) {
                                AssistChip(
                                    onClick = { onUpdateProductPrice(line.product.id, spottedMismatch) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.LocalOffer,
                                            contentDescription = null,
                                            tint = GoldAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = "Update price to ${CurrencyUtils.formatInr(spottedMismatch, true)}?",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = SlateInk
                                        )
                                    },
                                    colors = AssistChipDefaults.assistChipColors(containerColor = GoldSoft),
                                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .padding(start = 56.dp, top = 2.dp)
                                        .testTag("update_price_chip_${line.product.id}")
                                )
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
                        text = "Tip: Unknown barcodes are looked up automatically in Open Food Facts.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateMuted
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (manualCode.isNotBlank()) {
                            onBarcodeDetected(manualCode, freshMrpResult(), freshRawOcr())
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

    if (unknownBarcodeDraft != null) {
        QuickAddBarcodeProductDialog(
            draft = unknownBarcodeDraft,
            liveDetectedMrp = detectedMrp,
            onConfirm = { name, price, unit, category, gst, stock ->
                onSaveUnknownProduct(name, price, unit, category, gst, stock, unknownBarcodeDraft.barcode)
            },
            onDismiss = onDismissUnknownBarcode
        )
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
private fun CameraBarcodePreview(
    torchEnabled: Boolean,
    onMrpDetected: (MrpPriceExtractor.ExtractedMrp, String) -> Unit,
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

    val textRecognizer = remember {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    val cameraController = remember(context) {
        LifecycleCameraController(context).apply {
            setEnabledUseCases(CameraController.IMAGE_ANALYSIS)
        }
    }

    LaunchedEffect(torchEnabled) {
        cameraController.enableTorch(torchEnabled)
    }

    DisposableEffect(lifecycleOwner, cameraController, barcodeScanner, textRecognizer) {
        val executor = ContextCompat.getMainExecutor(context)
        cameraController.setImageAnalysisAnalyzer(
            executor,
            MlKitAnalyzer(
                listOf(barcodeScanner, textRecognizer),
                CameraController.COORDINATE_SYSTEM_VIEW_REFERENCED,
                executor
            ) { result ->
                val textResult = result?.getValue(textRecognizer)
                val rawText = textResult?.text
                val extractedMrp = rawText?.let { MrpPriceExtractor.extractMrpResult(it) }
                if (extractedMrp != null && rawText != null) {
                    onMrpDetected(extractedMrp, rawText)
                }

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
            textRecognizer.close()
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
    draft: UnknownBarcodeDraft,
    liveDetectedMrp: Double?,
    onConfirm: (name: String, price: Double, unit: String, category: String, gstRate: Double, stock: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(draft.barcode, draft.suggestedName) { mutableStateOf(draft.suggestedName) }
    var price by remember(draft.barcode, draft.suggestedPrice) {
        mutableStateOf(
            draft.suggestedPrice?.let {
                if (it % 1.0 == 0.0) it.toInt().toString() else String.format("%.2f", it)
            }.orEmpty()
        )
    }
    var unit by remember(draft.barcode, draft.suggestedUnit) { mutableStateOf(draft.suggestedUnit) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (draft.nameSource != null) "Confirm Scanned Item" else "New Barcode Scanned") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(color = EmeraldSoft, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = "Barcode: ${draft.barcode}",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                        color = DeepTeal,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                if (draft.nameSource != null) {
                    Surface(color = DeepTealContainer, shape = RoundedCornerShape(8.dp)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = DeepTeal,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Name auto-filled from ${draft.nameSource}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepTeal
                            )
                        }
                    }
                }

                if (draft.suggestedPrice != null) {
                    Surface(color = GoldSoft, shape = RoundedCornerShape(8.dp)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocalOffer,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (draft.mrpNeedsCheck) {
                                    "Detected ${CurrencyUtils.formatInr(draft.suggestedPrice, true)} — please double-check MRP"
                                } else {
                                    "MRP ${CurrencyUtils.formatInr(draft.suggestedPrice, true)} detected from packet"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateInk
                            )
                        }
                    }
                }

                Text(
                    text = if (draft.suggestedName.isNotBlank() && draft.suggestedPrice == null) {
                        "Just enter the MRP once — future scans will add it automatically."
                    } else {
                        "Save this item once and future scans will add it to the bill automatically."
                    },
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

                if (price.isBlank() && liveDetectedMrp != null && liveDetectedMrp > 0.0) {
                    AssistChip(
                        onClick = {
                            price = if (liveDetectedMrp % 1.0 == 0.0) {
                                liveDetectedMrp.toInt().toString()
                            } else {
                                String.format("%.2f", liveDetectedMrp)
                            }
                        },
                        label = { Text("Use spotted MRP ${CurrencyUtils.formatInr(liveDetectedMrp, true)}") }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = price.toDoubleOrNull() ?: 0.0
                    if (name.isNotBlank() && p > 0) {
                        onConfirm(name, p, unit, draft.suggestedCategory, 5.0, 20)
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
