package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.BillEntity
import com.example.data.local.CustomerEntity
import com.example.data.local.KhataDatabase
import com.example.data.local.ProductEntity
import com.example.data.local.ShopSettings
import com.example.data.local.ShopSettingsStore
import com.example.data.local.UdharLedgerEntryEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class CartLine(
    val product: ProductEntity,
    val quantity: Int
)

class KhataRepository(
    private val database: KhataDatabase,
    private val settingsStore: ShopSettingsStore
) {
    private val productDao = database.productDao()
    private val customerDao = database.customerDao()
    private val billDao = database.billDao()
    private val ledgerDao = database.udharLedgerDao()
    private val seedMutex = Mutex()

    val products: Flow<List<ProductEntity>> = productDao.getAllProducts()
    val customers: Flow<List<CustomerEntity>> = customerDao.getAllCustomers()
    val bills: Flow<List<BillEntity>> = billDao.getAllBills()
    val shopSettings: Flow<ShopSettings> = settingsStore.settings

    fun getLedgerEntries(customerId: Long): Flow<List<UdharLedgerEntryEntity>> =
        ledgerDao.getEntriesForCustomer(customerId)

    suspend fun seedIfEmpty() = withContext(Dispatchers.IO) {
        seedMutex.withLock {
            if (productDao.getProductCount() == 0) {
                productDao.insertProducts(
                    listOf(
                        ProductEntity(name = "Toned Milk", price = 56.0, unit = "1 L", category = "Dairy", gstRate = 5.0, stockQty = 24, barcode = "8901058852417"),
                        ProductEntity(name = "Basmati Rice", price = 172.0, unit = "1 kg", category = "Grains", gstRate = 5.0, stockQty = 18, barcode = "8901491101813"),
                        ProductEntity(name = "Sunflower Oil", price = 148.0, unit = "1 L", category = "Oil & Ghee", gstRate = 5.0, stockQty = 15, barcode = "8901063162112"),
                        ProductEntity(name = "Wheat Atta", price = 42.0, unit = "1 kg", category = "Staples", gstRate = 5.0, stockQty = 32, barcode = "8901725121114"),
                        ProductEntity(name = "Eggs", price = 43.0, unit = "6 pcs", category = "Dairy", gstRate = 5.0, stockQty = 28, barcode = "8906002083718"),
                        ProductEntity(name = "Sugar", price = 45.0, unit = "1 kg", category = "Staples", gstRate = 5.0, stockQty = 35, barcode = "8901491103015"),
                        ProductEntity(name = "Toor Dal", price = 138.0, unit = "1 kg", category = "Grains", gstRate = 5.0, stockQty = 20, barcode = "8901491104517"),
                        ProductEntity(name = "Tata Salt", price = 28.0, unit = "1 kg", category = "Staples", gstRate = 5.0, stockQty = 45, barcode = "8904043901015"),
                        ProductEntity(name = "Masala Tea", price = 120.0, unit = "250 g", category = "Beverages", gstRate = 5.0, stockQty = 16, barcode = "8901030865213"),
                        ProductEntity(name = "Parle-G Gold", price = 20.0, unit = "200 g", category = "Snacks", gstRate = 18.0, stockQty = 50, barcode = "8901719110115")
                    )
                )
            }
            if (customerDao.getCustomerCount() == 0) {
                val now = System.currentTimeMillis()
                val raviId = customerDao.insertCustomer(
                    CustomerEntity(name = "Ravi Kumar", phone = "9876543210", pendingBalance = 450.0, creditLimit = 2000.0, lastUpdated = now)
                )
                val sunitaId = customerDao.insertCustomer(
                    CustomerEntity(name = "Sunita Devi", phone = "9811223344", pendingBalance = 180.0, creditLimit = 1500.0, lastUpdated = now)
                )
                customerDao.insertCustomer(
                    CustomerEntity(name = "Amit Verma", phone = "9988776655", pendingBalance = 0.0, creditLimit = 3000.0, lastUpdated = now)
                )
                ledgerDao.insertEntry(
                    UdharLedgerEntryEntity(customerId = raviId, amount = 450.0, note = "Opening Khata Balance", timestamp = now - 86_400_000L)
                )
                ledgerDao.insertEntry(
                    UdharLedgerEntryEntity(customerId = sunitaId, amount = 180.0, note = "Opening Khata Balance", timestamp = now - 86_400_000L)
                )
            }
        }
    }

    suspend fun findProductByBarcode(barcode: String): ProductEntity? = withContext(Dispatchers.IO) {
        productDao.findByBarcode(barcode.trim())
    }

    suspend fun addProduct(
        name: String,
        price: Double,
        unit: String,
        category: String,
        gstRate: Double,
        stockQty: Int,
        barcode: String = ""
    ): ProductEntity = withContext(Dispatchers.IO) {
        val entity = ProductEntity(
            name = name.trim(),
            price = price,
            unit = unit.trim().ifEmpty { "1 pc" },
            category = category.trim().ifEmpty { "General" },
            gstRate = gstRate,
            stockQty = stockQty.coerceAtLeast(0),
            barcode = barcode.trim()
        )
        val id = productDao.insertProduct(entity)
        entity.copy(id = id)
    }

    suspend fun updateProduct(product: ProductEntity) = withContext(Dispatchers.IO) {
        productDao.updateProduct(
            product.copy(
                name = product.name.trim(),
                unit = product.unit.trim().ifEmpty { "1 pc" },
                category = product.category.trim().ifEmpty { "General" },
                barcode = product.barcode.trim(),
                stockQty = product.stockQty.coerceAtLeast(0)
            )
        )
    }

    suspend fun restockProduct(productId: Long, addedQty: Int) = withContext(Dispatchers.IO) {
        productDao.addStock(productId, addedQty)
    }

    suspend fun addCustomer(name: String, phone: String, creditLimit: Double): Long =
        withContext(Dispatchers.IO) {
            customerDao.insertCustomer(
                CustomerEntity(
                    name = name.trim(),
                    phone = phone.filter { it.isDigit() }.takeLast(10),
                    pendingBalance = 0.0,
                    creditLimit = creditLimit.coerceAtLeast(500.0)
                )
            )
        }

    suspend fun recordUdharPayment(customerId: Long, amount: Double, note: String = "Udhar Payment Received") =
        withContext(Dispatchers.IO) {
            if (amount <= 0.0) return@withContext
            database.withTransaction {
                val customer = customerDao.getCustomerById(customerId) ?: return@withTransaction
                val actualReduction = minOf(amount, customer.pendingBalance)
                customerDao.adjustBalance(customerId, -actualReduction)
                ledgerDao.insertEntry(
                    UdharLedgerEntryEntity(
                        customerId = customerId,
                        amount = -actualReduction,
                        note = note
                    )
                )
            }
        }

    suspend fun completeSale(
        cartLines: List<CartLine>,
        subtotal: Double,
        cgst: Double,
        sgst: Double,
        grandTotal: Double,
        paymentMode: String,
        cashAmount: Double = 0.0,
        upiAmount: Double = 0.0,
        cardAmount: Double = 0.0,
        udharAmount: Double = 0.0,
        customerId: Long? = null,
        customerName: String? = null
    ): BillEntity = withContext(Dispatchers.IO) {
        database.withTransaction {
            val nextNumber = billDao.getBillCount() + 1001
            val billNumber = "KP-$nextNumber"
            val summary = cartLines.joinToString("\n") { line ->
                "${line.product.name} x${line.quantity} (${line.product.unit}) = ₹${String.format("%.2f", line.product.price * line.quantity)}"
            }
            val totalQty = cartLines.sumOf { it.quantity }
            val now = System.currentTimeMillis()
            val bill = BillEntity(
                billNumber = billNumber,
                createdAt = now,
                itemsSummary = summary,
                itemCount = totalQty,
                subtotal = subtotal,
                cgst = cgst,
                sgst = sgst,
                grandTotal = grandTotal,
                paymentMode = paymentMode,
                cashAmount = cashAmount,
                upiAmount = upiAmount,
                cardAmount = cardAmount,
                udharAmount = udharAmount,
                customerId = customerId,
                customerName = customerName,
                sentOnWhatsapp = false
            )
            val insertedId = billDao.insertBill(bill)

            cartLines.forEach { line ->
                productDao.decrementStock(line.product.id, line.quantity)
            }

            if (udharAmount > 0.0 && customerId != null) {
                customerDao.adjustBalance(customerId, udharAmount, now)
                ledgerDao.insertEntry(
                    UdharLedgerEntryEntity(
                        customerId = customerId,
                        amount = udharAmount,
                        note = "Bill $billNumber",
                        timestamp = now
                    )
                )
            }

            bill.copy(id = insertedId)
        }
    }

    suspend fun markBillSentOnWhatsapp(billId: Long) = withContext(Dispatchers.IO) {
        billDao.markSentOnWhatsapp(billId)
    }

    suspend fun updateShopName(name: String) = settingsStore.updateShopName(name)
    suspend fun updateShopDetails(shopName: String, upiId: String, phone: String, address: String) =
        settingsStore.updateShopDetails(shopName, upiId, phone, address)
    suspend fun updateBillTemplate(template: com.example.data.local.BillTemplate) =
        settingsStore.updateBillTemplate(template)
    suspend fun updateAccentColor(color: com.example.data.local.BillAccentColor) =
        settingsStore.updateAccentColor(color)
    suspend fun updatePaperSize(size: com.example.data.local.PaperSize) =
        settingsStore.updatePaperSize(size)
    suspend fun updateLogoPath(path: String?) = settingsStore.updateLogoPath(path)
    suspend fun incrementWhatsappShares() = settingsStore.incrementWhatsappShares()
}
