package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class LookedUpProductInfo(
    val barcode: String,
    val name: String,
    val unit: String,
    val category: String,
    val source: String
)

class BarcodeProductLookupService(
    private val client: OkHttpClient = defaultClient()
) {
    suspend fun lookup(barcode: String): LookedUpProductInfo? = withContext(Dispatchers.IO) {
        val cleanCode = barcode.trim()
        if (cleanCode.isEmpty()) return@withContext null

        val endpoints = listOf(
            "https://world.openfoodfacts.org/api/v2/product/$cleanCode.json?fields=product_name,product_name_en,quantity,brands,categories,categories_tags" to "Open Food Facts",
            "https://world.openproductsfacts.org/api/v2/product/$cleanCode.json?fields=product_name,product_name_en,quantity,brands,categories,categories_tags" to "Open Products Facts"
        )

        for ((url, sourceName) in endpoints) {
            val info = fetchFromUrl(cleanCode, url, sourceName)
            if (info != null) return@withContext info
        }
        null
    }

    private fun fetchFromUrl(barcode: String, url: String, sourceName: String): LookedUpProductInfo? {
        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "KhataPro/1.0 (Android Kirana POS)")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body?.string() ?: return null
                parseOpenFactsJson(barcode = barcode, json = body, sourceName = sourceName)
            }
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .build()

        fun parseOpenFactsJson(
            barcode: String,
            json: String,
            sourceName: String = "Open Food Facts"
        ): LookedUpProductInfo? {
            return try {
                val root = JSONObject(json)
                if (root.optInt("status", 0) != 1) return null
                val product = root.optJSONObject("product") ?: return null

                val rawName = product.optString("product_name").trim()
                    .ifEmpty { product.optString("product_name_en").trim() }
                val brand = product.optString("brands")
                    .split(",")
                    .firstOrNull()
                    ?.trim()
                    .orEmpty()

                val combinedName = when {
                    rawName.isNotEmpty() && brand.isNotEmpty() &&
                        !rawName.contains(brand, ignoreCase = true) -> "$brand $rawName"
                    rawName.isNotEmpty() -> rawName
                    brand.isNotEmpty() -> brand
                    else -> return null
                }

                val unit = product.optString("quantity").trim().ifEmpty { "1 pc" }
                val categoriesText = buildString {
                    append(product.optString("categories"))
                    val tags = product.optJSONArray("categories_tags")
                    if (tags != null) {
                        for (i in 0 until tags.length()) {
                            append(' ')
                            append(tags.optString(i))
                        }
                    }
                }.lowercase()

                LookedUpProductInfo(
                    barcode = barcode,
                    name = combinedName,
                    unit = unit,
                    category = mapCategory(categoriesText),
                    source = sourceName
                )
            } catch (_: Exception) {
                null
            }
        }

        private fun mapCategory(rawCategories: String): String {
            return when {
                listOf("milk", "dairy", "butter", "cheese", "paneer", "curd", "yogurt", "egg").any { rawCategories.contains(it) } -> "Dairy"
                listOf("rice", "dal", "lentil", "pulse", "grain", "wheat", "atta", "flour").any { rawCategories.contains(it) } -> "Grains"
                listOf("oil", "ghee", "fat").any { rawCategories.contains(it) } -> "Oil & Ghee"
                listOf("tea", "coffee", "juice", "drink", "beverage", "soda", "water").any { rawCategories.contains(it) } -> "Beverages"
                listOf("biscuit", "cookie", "chip", "snack", "noodle", "chocolate", "sweet", "candy", "namkeen").any { rawCategories.contains(it) } -> "Snacks"
                listOf("soap", "shampoo", "toothpaste", "detergent", "wash", "cleaner", "care").any { rawCategories.contains(it) } -> "Personal Care"
                listOf("salt", "sugar", "spice", "masala", "sauce", "ketchup").any { rawCategories.contains(it) } -> "Staples"
                else -> "General"
            }
        }
    }
}
