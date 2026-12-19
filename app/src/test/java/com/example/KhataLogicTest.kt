package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.KhataDatabase
import com.example.data.local.ShopSettings
import com.example.data.local.ShopSettingsStore
import com.example.data.repository.CartLine
import com.example.data.repository.KhataRepository
import com.example.util.CurrencyUtils
import com.example.util.QrCodeGenerator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KhataLogicTest {

    private lateinit var context: Context
    private lateinit var db: KhataDatabase
    private lateinit var repo: KhataRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, KhataDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = KhataRepository(db, ShopSettingsStore(context))
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `qr generator produces bitmap for upi uri`() {
        val uri = CurrencyUtils.buildUpiPayUri("sharmakirana@upi", "Sharma Kirana Store", 228.0)
        assertTrue(uri.startsWith("upi://pay?"))
        assertTrue(uri.contains("am=228.00"))
        val bitmap = QrCodeGenerator.generateQrBitmap(uri, 256)
        assertNotNull(bitmap)
        assertEquals(256, bitmap!!.width)
    }

    @Test
    fun `udhar reminder message contains total due and upi link`() {
        val msg = CurrencyUtils.buildUdharReminderMessage(
            settings = ShopSettings(),
            customerName = "Ravi Kumar",
            totalDue = 678.50
        )
        assertTrue(msg.contains("Sharma Kirana Store"))
        assertTrue(msg.contains("Ravi Kumar"))
        assertTrue(msg.contains("upi://pay?"))
    }

    @Test
    fun `seed and complete udhar sale updates stock and customer balance`() = runBlocking {
        repo.seedIfEmpty()
        val products = repo.products.first()
        val customers = repo.customers.first()
        assertTrue(products.isNotEmpty())
        val milk = products.first { it.name == "Toned Milk" }
        val ravi = customers.first { it.name == "Ravi Kumar" }
        val initialStock = milk.stockQty
        val initialDue = ravi.pendingBalance

        val savedBill = repo.completeSale(
            cartLines = listOf(CartLine(milk, 2)),
            subtotal = 112.0,
            cgst = 2.8,
            sgst = 2.8,
            grandTotal = 117.6,
            paymentMode = "UDHAR",
            udharAmount = 117.6,
            customerId = ravi.id,
            customerName = ravi.name
        )

        assertEquals("KP-1001", savedBill.billNumber)
        val updatedMilk = repo.products.first().first { it.id == milk.id }
        val updatedRavi = repo.customers.first().first { it.id == ravi.id }
        assertEquals(initialStock - 2, updatedMilk.stockQty)
        assertEquals(initialDue + 117.6, updatedRavi.pendingBalance, 0.01)
    }

    @Test
    fun `barcode lookup finds seeded item and saves new barcode item`() = runBlocking {
        repo.seedIfEmpty()
        val found = repo.findProductByBarcode("8901058852417")
        assertNotNull(found)
        assertEquals("Toned Milk", found!!.name)

        val created = repo.addProduct(
            name = "Milk Bickis",
            price = 10.0,
            unit = "1 pcs",
            category = "Snacks",
            gstRate = 5.0,
            stockQty = 30,
            barcode = "8901234567890"
        )
        val foundNew = repo.findProductByBarcode("8901234567890")
        assertNotNull(foundNew)
        assertEquals(created.id, foundNew!!.id)
    }
}
