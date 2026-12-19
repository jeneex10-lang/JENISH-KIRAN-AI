package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "khata_shop_settings")

enum class BillTemplate(val label: String, val subtitle: String) {
    RECEIPT("Receipt", "Compact thermal POS look"),
    CLASSIC("Classic", "Traditional Kirana bill book"),
    BOLD("Bold", "High-contrast header & totals"),
    MODERN("Modern", "Fintech card & clean grid")
}

enum class BillAccentColor(val label: String, val hex: Long) {
    TEAL("Teal", 0xFF0B3B3C),
    BLUE("Blue", 0xFF1D4ED8),
    ORANGE("Orange", 0xFFD97706),
    RED("Red", 0xFFDC2626),
    DARK("Dark", 0xFF18181B)
}

enum class PaperSize(val label: String) {
    A4("A4"),
    SMALL_RECEIPT("Small receipt")
}

data class ShopSettings(
    val shopName: String = "Sharma Kirana Store",
    val upiId: String = "sharmakirana@upi",
    val shopPhone: String = "+91 98765 00000",
    val shopAddress: String = "Shop 12, Main Market, Sector 4",
    val billTemplate: BillTemplate = BillTemplate.MODERN,
    val accentColor: BillAccentColor = BillAccentColor.TEAL,
    val paperSize: PaperSize = PaperSize.SMALL_RECEIPT,
    val logoPath: String? = null,
    val whatsappTemplateShares: Int = 0
)

class ShopSettingsStore(private val context: Context) {

    private object Keys {
        val SHOP_NAME = stringPreferencesKey("shop_name")
        val UPI_ID = stringPreferencesKey("upi_id")
        val SHOP_PHONE = stringPreferencesKey("shop_phone")
        val SHOP_ADDRESS = stringPreferencesKey("shop_address")
        val BILL_TEMPLATE = stringPreferencesKey("bill_template")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val PAPER_SIZE = stringPreferencesKey("paper_size")
        val LOGO_PATH = stringPreferencesKey("logo_path")
        val WHATSAPP_SHARES = intPreferencesKey("whatsapp_template_shares")
    }

    val settings: Flow<ShopSettings> = context.dataStore.data.map { prefs ->
        ShopSettings(
            shopName = prefs[Keys.SHOP_NAME] ?: "Sharma Kirana Store",
            upiId = prefs[Keys.UPI_ID] ?: "sharmakirana@upi",
            shopPhone = prefs[Keys.SHOP_PHONE] ?: "+91 98765 00000",
            shopAddress = prefs[Keys.SHOP_ADDRESS] ?: "Shop 12, Main Market, Sector 4",
            billTemplate = prefs[Keys.BILL_TEMPLATE]?.let {
                runCatching { BillTemplate.valueOf(it) }.getOrNull()
            } ?: BillTemplate.MODERN,
            accentColor = prefs[Keys.ACCENT_COLOR]?.let {
                runCatching { BillAccentColor.valueOf(it) }.getOrNull()
            } ?: BillAccentColor.TEAL,
            paperSize = prefs[Keys.PAPER_SIZE]?.let {
                runCatching { PaperSize.valueOf(it) }.getOrNull()
            } ?: PaperSize.SMALL_RECEIPT,
            logoPath = prefs[Keys.LOGO_PATH],
            whatsappTemplateShares = prefs[Keys.WHATSAPP_SHARES] ?: 0
        )
    }

    suspend fun updateShopName(name: String) {
        context.dataStore.edit { it[Keys.SHOP_NAME] = name.trim().ifEmpty { "Sharma Kirana Store" } }
    }

    suspend fun updateShopDetails(
        shopName: String,
        upiId: String,
        phone: String,
        address: String
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SHOP_NAME] = shopName.trim().ifEmpty { "Sharma Kirana Store" }
            prefs[Keys.UPI_ID] = upiId.trim().ifEmpty { "sharmakirana@upi" }
            prefs[Keys.SHOP_PHONE] = phone.trim()
            prefs[Keys.SHOP_ADDRESS] = address.trim()
        }
    }

    suspend fun updateBillTemplate(template: BillTemplate) {
        context.dataStore.edit { it[Keys.BILL_TEMPLATE] = template.name }
    }

    suspend fun updateAccentColor(color: BillAccentColor) {
        context.dataStore.edit { it[Keys.ACCENT_COLOR] = color.name }
    }

    suspend fun updatePaperSize(size: PaperSize) {
        context.dataStore.edit { it[Keys.PAPER_SIZE] = size.name }
    }

    suspend fun updateLogoPath(path: String?) {
        context.dataStore.edit { prefs ->
            if (path == null) prefs.remove(Keys.LOGO_PATH) else prefs[Keys.LOGO_PATH] = path
        }
    }

    suspend fun incrementWhatsappShares() {
        context.dataStore.edit { prefs ->
            prefs[Keys.WHATSAPP_SHARES] = (prefs[Keys.WHATSAPP_SHARES] ?: 0) + 1
        }
    }
}
