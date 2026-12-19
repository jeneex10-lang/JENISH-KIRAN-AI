package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.BillAccentColor
import com.example.data.local.BillEntity
import com.example.data.local.BillTemplate
import com.example.data.local.PaperSize
import com.example.data.local.ShopSettings
import com.example.ui.components.ShopLogoAvatar
import com.example.ui.theme.DeepTeal
import com.example.ui.theme.DividerLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SlateInk
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SurfaceCanvas
import com.example.util.CurrencyUtils

@Composable
fun BillLookScreen(
    settings: ShopSettings,
    latestBill: BillEntity?,
    onSelectTemplate: (BillTemplate) -> Unit,
    onSelectAccentColor: (BillAccentColor) -> Unit,
    onSelectPaperSize: (PaperSize) -> Unit,
    onSaveShopDetails: (shopName: String, upiId: String, phone: String, address: String) -> Unit,
    onUpdateLogoPath: (String?) -> Unit,
    onWhatsappShared: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var shopName by remember(settings.shopName) { mutableStateOf(settings.shopName) }
    var upiId by remember(settings.upiId) { mutableStateOf(settings.upiId) }
    var shopPhone by remember(settings.shopPhone) { mutableStateOf(settings.shopPhone) }
    var shopAddress by remember(settings.shopAddress) { mutableStateOf(settings.shopAddress) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val savedPath = CurrencyUtils.copyPickedImageToInternal(context, uri)
            if (savedPath != null) {
                onUpdateLogoPath(savedPath)
            }
        }
    }

    val accentColor = Color(settings.accentColor.hex)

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
                        text = "Bill Look & Settings",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    Text(
                        text = "Customize invoice template, accent color, paper size & shop branding",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }
            }
        }

        // Template Layout Selector (Receipt, Classic, Bold, Modern)
        item {
            SectionCard(title = "Template Layout") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BillTemplate.entries.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { template ->
                                val selected = settings.billTemplate == template
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onSelectTemplate(template) }
                                        .testTag("template_${template.name.lowercase()}"),
                                    color = if (selected) accentColor.copy(alpha = 0.1f) else Color(0xFFF8FAFA),
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) accentColor else DividerLight
                                    ),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = template.label,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = if (selected) accentColor else SlateInk,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = "Selected",
                                                    tint = accentColor,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = template.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SlateMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Accent Color & Paper Size
        item {
            SectionCard(title = "Accent Color & Paper Size") {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BillAccentColor.entries.forEach { colorOption ->
                            val isSelected = settings.accentColor == colorOption
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable { onSelectAccentColor(colorOption) }
                                        .padding(4.dp)
                                        .clip(CircleShape)
                                        .background(Color(colorOption.hex))
                                        .border(
                                            width = if (isSelected) 3.dp else 0.dp,
                                            color = if (isSelected) SlateInk else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .testTag("accent_${colorOption.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "${colorOption.label} selected",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = colorOption.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SlateMuted
                                )
                            }
                        }
                    }

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        PaperSize.entries.forEachIndexed { idx, size ->
                            SegmentedButton(
                                selected = settings.paperSize == size,
                                onClick = { onSelectPaperSize(size) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = idx,
                                    count = PaperSize.entries.size
                                )
                            ) {
                                Text(size.label)
                            }
                        }
                    }
                }
            }
        }

        // Shop Branding & Logo Upload
        item {
            SectionCard(title = "Shop Branding & Logo") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ShopLogoAvatar(logoPath = settings.logoPath, size = 56.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.testTag("upload_logo_button")
                            ) {
                                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Upload Shop Logo")
                            }
                            if (!settings.logoPath.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = { onUpdateLogoPath(null) }
                                ) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = ErrorCrimson, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Reset Default Logo", color = ErrorCrimson)
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = shopName,
                        onValueChange = { shopName = it },
                        label = { Text("Shop Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = upiId,
                        onValueChange = { upiId = it },
                        label = { Text("Merchant UPI ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = shopPhone,
                            onValueChange = { shopPhone = it },
                            label = { Text("Phone") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = shopAddress,
                            onValueChange = { shopAddress = it },
                            label = { Text("Address") },
                            singleLine = true,
                            modifier = Modifier.weight(1.2f)
                        )
                    }
                    Button(
                        onClick = { onSaveShopDetails(shopName, upiId, shopPhone, shopAddress) },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepTeal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Shop Details")
                    }
                }
            }
        }

        // Live Invoice Preview & Share on WhatsApp
        item {
            SectionCard(title = "Live Invoice Preview (${settings.paperSize.label})") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val previewWidth = if (settings.paperSize == PaperSize.SMALL_RECEIPT) 290.dp else 560.dp
                    Box(
                        modifier = Modifier
                            .widthIn(max = previewWidth)
                            .fillMaxWidth()
                    ) {
                        LiveInvoicePreviewCard(
                            settings = settings.copy(shopName = shopName.ifBlank { settings.shopName }),
                            latestBill = latestBill,
                            accentColor = accentColor
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            val message = if (latestBill != null) {
                                CurrencyUtils.buildBillWhatsappMessage(settings, latestBill)
                            } else {
                                "*${settings.shopName}*\nBill No: KP-1001\nToned Milk x1 = ₹56.00\nBasmati Rice x1 = ₹172.00\nCGST + SGST: ₹11.40\n*Grand Total: ₹239.40*\nUPI: ${settings.upiId}\nThank you!"
                            }
                            CurrencyUtils.openWhatsAppMessage(context, null, message)
                            onWhatsappShared()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("bill_look_whatsapp_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Share on WhatsApp", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveInvoicePreviewCard(
    settings: ShopSettings,
    latestBill: BillEntity?,
    accentColor: Color
) {
    val isReceipt = settings.billTemplate == BillTemplate.RECEIPT
    val isBold = settings.billTemplate == BillTemplate.BOLD
    val isClassic = settings.billTemplate == BillTemplate.CLASSIC
    val monoFont = if (isReceipt) JetBrainsMono else FontFamily.Default

    val sampleBill = latestBill ?: BillEntity(
        billNumber = "KP-1001",
        itemsSummary = "Toned Milk x1 (1 L) = ₹56.00\nBasmati Rice x1 (1 kg) = ₹172.00",
        itemCount = 2,
        subtotal = 228.0,
        cgst = 5.7,
        sgst = 5.7,
        grandTotal = 239.40,
        paymentMode = "UPI"
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(
            width = if (isClassic) 2.dp else 1.dp,
            color = if (isClassic || isBold) accentColor else DividerLight
        ),
        shape = RoundedCornerShape(if (isReceipt) 4.dp else 16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isBold || settings.billTemplate == BillTemplate.MODERN) accentColor else Color.White)
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ShopLogoAvatar(logoPath = settings.logoPath, size = 40.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = settings.shopName,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = monoFont),
                            color = if (isBold || settings.billTemplate == BillTemplate.MODERN) Color.White else accentColor,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${settings.shopAddress} • ${settings.shopPhone}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = monoFont),
                            color = if (isBold || settings.billTemplate == BillTemplate.MODERN) Color.White.copy(alpha = 0.85f) else SlateMuted
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Bill: ${sampleBill.billNumber}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                        color = SlateInk,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Mode: ${sampleBill.paymentMode}",
                        style = MaterialTheme.typography.labelMedium,
                        color = accentColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                HorizontalDivider(color = if (isClassic) accentColor.copy(alpha = 0.4f) else DividerLight)

                sampleBill.itemsSummary.split("\n").forEach { line ->
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = monoFont),
                        color = SlateInk
                    )
                }

                HorizontalDivider(color = if (isClassic) accentColor.copy(alpha = 0.4f) else DividerLight)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Subtotal", style = MaterialTheme.typography.bodyMedium.copy(fontFamily = monoFont), color = SlateMuted)
                    Text(CurrencyUtils.formatInr(sampleBill.subtotal, true), style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("CGST + SGST", style = MaterialTheme.typography.bodyMedium.copy(fontFamily = monoFont), color = SlateMuted)
                    Text(CurrencyUtils.formatInr(sampleBill.cgst + sampleBill.sgst, true), style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(accentColor.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "GRAND TOTAL",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = monoFont),
                        color = accentColor,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = CurrencyUtils.formatInr(sampleBill.grandTotal, true),
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                        color = accentColor,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "UPI: ${settings.upiId} • Thank you, visit again!",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = monoFont),
                    color = SlateMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, DividerLight),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = SlateInk,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}
