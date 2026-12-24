package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.KhataDatabase
import com.example.data.local.ShopSettings
import com.example.data.local.ShopSettingsStore
import com.example.data.remote.BarcodeProductLookupService
import com.example.data.repository.CartLine
import com.example.data.repository.KhataRepository
import com.example.util.CurrencyUtils
import com.example.util.MrpPriceExtractor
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

    @Test
    fun `mrp extractor parses indian packet prices and ignores per unit rates`() {
        assertEquals(55.0, MrpPriceExtractor.extractMrpFromText("MRP Rs. 55.00\nRs. 1.10 per g")!!, 0.01)
        assertEquals(20.0, MrpPriceExtractor.extractMrpFromText("M.R.P.: ₹20/- (Incl. of all taxes)")!!, 0.01)
        assertEquals(148.0, MrpPriceExtractor.extractMrpFromText("MRP\n₹148.00")!!, 0.01)
        assertEquals(42.0, MrpPriceExtractor.extractMrpFromText("Net Wt 1kg\n₹42/-")!!, 0.01)
        assertEquals(null, MrpPriceExtractor.extractMrpFromText("Rs. 0.40 per g\nNet Wt 50g"))

        // Exact Balaji Wafers Malasa Masti 30g packet OCR from user video (colon before ₹)
        val balajiText = """
            SERVING SIZE : 22g
            UNIT SALE PRICE ₹ 0.33 per g
            MRP : ₹ 10.00
            (INCL. OF ALL TAXES)
        """.trimIndent()
        val balajiRes = MrpPriceExtractor.extractMrpResult(balajiText, "30g")
        assertNotNull(balajiRes)
        assertEquals(10.0, balajiRes!!.amount, 0.01)
        assertTrue(balajiRes.isSafeForAutoSave)

        // Dropped decimal point ("1000" instead of "10.00") with unit price + pack weight -> auto-corrected to ₹10
        val droppedDotText = """
            UNIT SALE PRICE ₹ 0.33 per g
            MRP : ₹ 1000
            (INCL. OF ALL TAXES)
        """.trimIndent()
        val corrected = MrpPriceExtractor.extractMrpResult(droppedDotText, "30g")
        assertNotNull(corrected)
        assertEquals(10.0, corrected!!.amount, 0.01)
        assertTrue(corrected.verifiedByUnitPrice)
        assertTrue(corrected.isSafeForAutoSave)

        // Dropped decimal point without pack weight -> rejected instead of corrupt ₹1,000
        assertEquals(null, MrpPriceExtractor.extractMrpFromText(droppedDotText))

        // Common glossy packet OCR typos
        assertEquals(10.0, MrpPriceExtractor.extractMrpFromText("MRP : ₹ 10 00")!!, 0.01)
        assertEquals(10.0, MrpPriceExtractor.extractMrpFromText("MRP : 10.0O")!!, 0.01)
        assertEquals(10.0, MrpPriceExtractor.extractMrpFromText("MRP : ₹ 10,00")!!, 0.01)

        // Genuine ₹1,000.00 item with explicit decimal stays ₹1,000.00
        val realThousand = MrpPriceExtractor.extractMrpResult("MRP: ₹1,000.00")
        assertNotNull(realThousand)
        assertEquals(1000.0, realThousand!!.amount, 0.01)
        assertTrue(realThousand.hasExplicitDecimal)
        assertTrue(realThousand.isSafeForAutoSave)
        assertEquals(1250.5, MrpPriceExtractor.extractMrpFromText("MRP: ₹1,250,50")!!, 0.01)

        // Un-dotted "1000" with no unit price must NOT auto-save silently
        val suspicious = MrpPriceExtractor.extractMrpResult("MRP : ₹ 1000")
        assertNotNull(suspicious)
        assertEquals(1000.0, suspicious!!.amount, 0.01)
        assertEquals(false, suspicious.isSafeForAutoSave)
    }

    @Test
    fun `updateProduct fixes saved barcode item price in database`() = runBlocking {
        val saved = repo.addProduct(
            name = "Balaji Wafers Malasa Masti",
            price = 1000.0,
            unit = "30g",
            category = "Snacks",
            gstRate = 5.0,
            stockQty = 20,
            barcode = "8906010501234"
        )
        repo.updateProduct(saved.copy(price = 10.0))
        val reloaded = repo.findProductByBarcode("8906010501234")
        assertNotNull(reloaded)
        assertEquals(10.0, reloaded!!.price, 0.01)
    }

    @Test
    fun `open food facts parser extracts brand name quantity and category`() {
        val sampleJson = """
            {
              "status": 1,
              "product": {
                "brands": "Britannia",
                "product_name": "Milk Bikis",
                "quantity": "100 g",
                "categories": "Snacks, Biscuits"
              }
            }
        """.trimIndent()
        val parsed = BarcodeProductLookupService.parseOpenFactsJson("8901063012345", sampleJson)
        assertNotNull(parsed)
        assertEquals("Britannia Milk Bikis", parsed!!.name)
        assertEquals("100 g", parsed.unit)
        assertEquals("Snacks", parsed.category)

        val missing = BarcodeProductLookupService.parseOpenFactsJson("0000000000000", """{"status":0}""")
        assertEquals(null, missing)
    }
}
