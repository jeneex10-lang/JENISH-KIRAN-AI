package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.BillAccentColor
import com.example.data.local.BillEntity
import com.example.data.local.BillTemplate
import com.example.data.local.CustomerEntity
import com.example.data.local.KhataDatabase
import com.example.data.local.PaperSize
import com.example.data.local.ProductEntity
import com.example.data.local.ShopSettings
import com.example.data.local.ShopSettingsStore
import com.example.data.local.UdharLedgerEntryEntity
import com.example.data.remote.BarcodeProductLookupService
import com.example.data.repository.CartLine
import com.example.data.repository.KhataRepository
import com.example.util.CurrencyUtils
import com.example.util.MrpPriceExtractor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CartTotals(
    val lines: List<CartLine> = emptyList(),
    val itemCount: Int = 0,
    val subtotal: Double = 0.0,
    val cgst: Double = 0.0,
    val sgst: Double = 0.0,
    val grandTotal: Double = 0.0
)

data class SummaryStats(
    val totalCustomers: Int = 0,
    val totalSale: Double = 0.0,
    val totalUdhar: Double = 0.0,
    val billsSentOnWhatsapp: Int = 0,
    val upiAmount: Double = 0.0,
    val cashAmount: Double = 0.0,
    val cardAmount: Double = 0.0,
    val udharAmount: Double = 0.0,
    val billCount: Int = 0
)

data class UnknownBarcodeDraft(
    val barcode: String,
    val suggestedName: String = "",
    val suggestedPrice: Double? = null,
    val suggestedUnit: String = "1 pc",
    val suggestedCategory: String = "General",
    val nameSource: String? = null,
    val mrpNeedsCheck: Boolean = false
)

class KhataViewModel(application: Application) : AndroidViewModel(application) {

    private val database = KhataDatabase.getInstance(application)
    private val settingsStore = ShopSettingsStore(application)
    private val repository = KhataRepository(database, settingsStore)
    private val lookupService = BarcodeProductLookupService()

    val products: StateFlow<List<ProductEntity>> = repository.products
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customers: StateFlow<List<CustomerEntity>> = repository.customers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bills: StateFlow<List<BillEntity>> = repository.bills
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val shopSettings: StateFlow<ShopSettings> = repository.shopSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ShopSettings())

    private val _cartQuantities = MutableStateFlow<Map<Long, Int>>(emptyMap())

    val cartTotals: StateFlow<CartTotals> = combine(products, _cartQuantities) { allProducts, qtyMap ->
        val productMap = allProducts.associateBy { it.id }
        val lines = qtyMap.mapNotNull { (productId, qty) ->
            val product = productMap[productId]
            if (product != null && qty > 0) CartLine(product, qty) else null
        }
        val subtotal = CurrencyUtils.round2(lines.sumOf { it.product.price * it.quantity })
        val totalGst = lines.sumOf { (it.product.price * it.quantity) * (it.product.gstRate / 100.0) }
        val cgst = CurrencyUtils.round2(totalGst / 2.0)
        val sgst = CurrencyUtils.round2(totalGst / 2.0)
        val grandTotal = CurrencyUtils.round2(subtotal + cgst + sgst)
        CartTotals(
            lines = lines,
            itemCount = lines.sumOf { it.quantity },
            subtotal = subtotal,
            cgst = cgst,
            sgst = sgst,
            grandTotal = grandTotal
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CartTotals())

    val todayStats: StateFlow<SummaryStats> = combine(bills, customers, shopSettings) { allBills, _, settings ->
        val todayBills = allBills.filter { CurrencyUtils.isToday(it.createdAt) }
        val upiTotal = CurrencyUtils.round2(todayBills.sumOf { it.upiAmount })
        val cashTotal = CurrencyUtils.round2(todayBills.sumOf { it.cashAmount })
        val cardTotal = CurrencyUtils.round2(todayBills.sumOf { it.cardAmount })
        val udharTotal = CurrencyUtils.round2(todayBills.sumOf { it.udharAmount })
        val totalSale = CurrencyUtils.round2(todayBills.sumOf { it.grandTotal })
        val billWhatsappCount = todayBills.count { it.sentOnWhatsapp } + settings.whatsappTemplateShares

        SummaryStats(
            totalCustomers = todayBills.size,
            totalSale = totalSale,
            totalUdhar = udharTotal,
            billsSentOnWhatsapp = billWhatsappCount,
            upiAmount = upiTotal,
            cashAmount = cashTotal,
            cardAmount = cardTotal,
            udharAmount = udharTotal,
            billCount = todayBills.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SummaryStats())

    private val _lastCompletedBill = MutableStateFlow<BillEntity?>(null)
    val lastCompletedBill: StateFlow<BillEntity?> = _lastCompletedBill.asStateFlow()

    private val _scanFeedback = MutableStateFlow<String?>(null)
    val scanFeedback: StateFlow<String?> = _scanFeedback.asStateFlow()

    private val _unknownBarcodeDraft = MutableStateFlow<UnknownBarcodeDraft?>(null)
    val unknownBarcodeDraft: StateFlow<UnknownBarcodeDraft?> = _unknownBarcodeDraft.asStateFlow()

    private val _isLookingUpBarcode = MutableStateFlow(false)
    val isLookingUpBarcode: StateFlow<Boolean> = _isLookingUpBarcode.asStateFlow()

    init {
        viewModelScope.launch {
            repository.seedIfEmpty()
        }
    }

    fun getCustomerLedger(customerId: Long): Flow<List<UdharLedgerEntryEntity>> =
        repository.getLedgerEntries(customerId)

    fun addToCart(product: ProductEntity) {
        _cartQuantities.update { current ->
            val nextQty = (current[product.id] ?: 0) + 1
            current + (product.id to nextQty)
        }
    }

    fun onBarcodeScanned(
        rawBarcode: String,
        detectedMrp: MrpPriceExtractor.ExtractedMrp? = null,
        rawOcrText: String? = null
    ) {
        val code = rawBarcode.trim()
        if (code.isEmpty() || _unknownBarcodeDraft.value != null || _isLookingUpBarcode.value) return
        viewModelScope.launch {
            val match = repository.findProductByBarcode(code)
                ?: products.value.firstOrNull { it.barcode == code }
            if (match != null) {
                addToCart(match)
                _scanFeedback.value = "Added ${match.name} (${CurrencyUtils.formatInr(match.price)})"
                return@launch
            }

            _isLookingUpBarcode.value = true
            val lookedUp = lookupService.lookup(code)
            _isLookingUpBarcode.value = false

            // Re-run MRP extraction with the fetched pack weight (e.g. "30 g") so unit-sale-price
            // cross-checking can catch and fix dropped decimals (e.g. "1000" -> "10.00").
            val refinedMrp = if (!rawOcrText.isNullOrBlank()) {
                MrpPriceExtractor.extractMrpResult(rawOcrText, lookedUp?.unit) ?: detectedMrp
            } else {
                detectedMrp
            }

            if (lookedUp != null && refinedMrp != null && refinedMrp.amount > 0.0 && refinedMrp.isSafeForAutoSave) {
                val created = repository.addProduct(
                    name = lookedUp.name,
                    price = refinedMrp.amount,
                    unit = lookedUp.unit,
                    category = lookedUp.category,
                    gstRate = 5.0,
                    stockQty = 20,
                    barcode = code
                )
                addToCart(created)
                _scanFeedback.value = "Auto-added ${created.name} (${CurrencyUtils.formatInr(created.price)})"
            } else {
                val needsCheck = refinedMrp != null && !refinedMrp.isSafeForAutoSave && refinedMrp.amount >= 500.0
                _unknownBarcodeDraft.value = UnknownBarcodeDraft(
                    barcode = code,
                    suggestedName = lookedUp?.name.orEmpty(),
                    suggestedPrice = refinedMrp?.amount,
                    suggestedUnit = lookedUp?.unit ?: "1 pc",
                    suggestedCategory = lookedUp?.category ?: "General",
                    nameSource = lookedUp?.source,
                    mrpNeedsCheck = needsCheck
                )
            }
        }
    }

    fun clearScanFeedback() {
        _scanFeedback.value = null
    }

    fun dismissUnknownBarcode() {
        _unknownBarcodeDraft.value = null
    }

    fun addProductFromScan(
        name: String,
        price: Double,
        unit: String,
        category: String,
        gstRate: Double,
        stockQty: Int,
        barcode: String
    ) {
        viewModelScope.launch {
            val created = repository.addProduct(name, price, unit, category, gstRate, stockQty, barcode)
            addToCart(created)
            _unknownBarcodeDraft.value = null
            _scanFeedback.value = "Saved & added ${created.name} (${CurrencyUtils.formatInr(created.price)})"
        }
    }

    fun decrementFromCart(productId: Long) {
        _cartQuantities.update { current ->
            val existing = current[productId] ?: 0
            if (existing <= 1) current - productId else current + (productId to (existing - 1))
        }
    }

    fun removeFromCart(productId: Long) {
        _cartQuantities.update { it - productId }
    }

    fun clearCart() {
        _cartQuantities.value = emptyMap()
    }

    fun addProduct(
        name: String,
        price: Double,
        unit: String,
        category: String,
        gstRate: Double,
        stockQty: Int,
        barcode: String = ""
    ) {
        viewModelScope.launch {
            repository.addProduct(name, price, unit, category, gstRate, stockQty, barcode)
        }
    }

    fun updateProduct(product: ProductEntity) {
        if (product.name.isBlank() || product.price <= 0.0) return
        viewModelScope.launch {
            repository.updateProduct(product)
            _scanFeedback.value = "Updated ${product.name.trim()} (${CurrencyUtils.formatInr(product.price, true)})"
        }
    }

    fun updateProductPrice(productId: Long, newPrice: Double) {
        if (newPrice <= 0.0) return
        val existing = products.value.firstOrNull { it.id == productId } ?: return
        viewModelScope.launch {
            repository.updateProduct(existing.copy(price = CurrencyUtils.round2(newPrice)))
            _scanFeedback.value = "Updated ${existing.name} to ${CurrencyUtils.formatInr(newPrice, true)}"
        }
    }

    fun restockProduct(productId: Long, addedQty: Int) {
        viewModelScope.launch {
            repository.restockProduct(productId, addedQty)
        }
    }

    fun addCustomer(name: String, phone: String, creditLimit: Double, onCreated: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.addCustomer(name, phone, creditLimit)
            onCreated(id)
        }
    }

    fun recordUdharPayment(customerId: Long, amount: Double) {
        viewModelScope.launch {
            repository.recordUdharPayment(customerId, amount)
        }
    }

    fun completeUpiPayment(onSuccess: (BillEntity) -> Unit) {
        val totals = cartTotals.value
        if (totals.lines.isEmpty()) return
        viewModelScope.launch {
            val bill = repository.completeSale(
                cartLines = totals.lines,
                subtotal = totals.subtotal,
                cgst = totals.cgst,
                sgst = totals.sgst,
                grandTotal = totals.grandTotal,
                paymentMode = "UPI",
                upiAmount = totals.grandTotal
            )
            clearCart()
            _lastCompletedBill.value = bill
            onSuccess(bill)
        }
    }

    fun completeCashPayment(onSuccess: (BillEntity) -> Unit) {
        val totals = cartTotals.value
        if (totals.lines.isEmpty()) return
        viewModelScope.launch {
            val bill = repository.completeSale(
                cartLines = totals.lines,
                subtotal = totals.subtotal,
                cgst = totals.cgst,
                sgst = totals.sgst,
                grandTotal = totals.grandTotal,
                paymentMode = "CASH",
                cashAmount = totals.grandTotal
            )
            clearCart()
            _lastCompletedBill.value = bill
            onSuccess(bill)
        }
    }

    fun completeCardPayment(onSuccess: (BillEntity) -> Unit) {
        val totals = cartTotals.value
        if (totals.lines.isEmpty()) return
        viewModelScope.launch {
            val bill = repository.completeSale(
                cartLines = totals.lines,
                subtotal = totals.subtotal,
                cgst = totals.cgst,
                sgst = totals.sgst,
                grandTotal = totals.grandTotal,
                paymentMode = "CARD",
                cardAmount = totals.grandTotal
            )
            clearCart()
            _lastCompletedBill.value = bill
            onSuccess(bill)
        }
    }

    fun completeUdharPayment(customer: CustomerEntity, onSuccess: (BillEntity) -> Unit) {
        val totals = cartTotals.value
        if (totals.lines.isEmpty()) return
        viewModelScope.launch {
            val bill = repository.completeSale(
                cartLines = totals.lines,
                subtotal = totals.subtotal,
                cgst = totals.cgst,
                sgst = totals.sgst,
                grandTotal = totals.grandTotal,
                paymentMode = "UDHAR",
                udharAmount = totals.grandTotal,
                customerId = customer.id,
                customerName = customer.name
            )
            clearCart()
            _lastCompletedBill.value = bill
            onSuccess(bill)
        }
    }

    fun completeSplitPayment(cashPortion: Double, upiPortion: Double, onSuccess: (BillEntity) -> Unit) {
        val totals = cartTotals.value
        if (totals.lines.isEmpty()) return
        viewModelScope.launch {
            val bill = repository.completeSale(
                cartLines = totals.lines,
                subtotal = totals.subtotal,
                cgst = totals.cgst,
                sgst = totals.sgst,
                grandTotal = totals.grandTotal,
                paymentMode = "SPLIT",
                cashAmount = CurrencyUtils.round2(cashPortion),
                upiAmount = CurrencyUtils.round2(upiPortion)
            )
            clearCart()
            _lastCompletedBill.value = bill
            onSuccess(bill)
        }
    }

    fun markBillSentOnWhatsapp(billId: Long) {
        viewModelScope.launch {
            repository.markBillSentOnWhatsapp(billId)
        }
    }

    fun dismissLastCompletedBill() {
        _lastCompletedBill.value = null
    }

    fun updateShopName(name: String) {
        viewModelScope.launch { repository.updateShopName(name) }
    }

    fun updateShopDetails(shopName: String, upiId: String, phone: String, address: String) {
        viewModelScope.launch { repository.updateShopDetails(shopName, upiId, phone, address) }
    }

    fun updateBillTemplate(template: BillTemplate) {
        viewModelScope.launch { repository.updateBillTemplate(template) }
    }

    fun updateAccentColor(color: BillAccentColor) {
        viewModelScope.launch { repository.updateAccentColor(color) }
    }

    fun updatePaperSize(size: PaperSize) {
        viewModelScope.launch { repository.updatePaperSize(size) }
    }

    fun updateLogoPath(path: String?) {
        viewModelScope.launch { repository.updateLogoPath(path) }
    }

    fun incrementTemplateWhatsappShare() {
        viewModelScope.launch { repository.incrementWhatsappShares() }
    }
}
