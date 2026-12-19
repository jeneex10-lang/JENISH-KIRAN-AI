package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.data.local.BillEntity
import com.example.data.local.ShopSettings
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

object CurrencyUtils {
    private val indianLocale = Locale("en", "IN")

    fun formatInr(amount: Double, showDecimals: Boolean = false): String {
        val formatter = NumberFormat.getCurrencyInstance(indianLocale)
        if (!showDecimals && amount % 1.0 == 0.0) {
            formatter.maximumFractionDigits = 0
            formatter.minimumFractionDigits = 0
        } else {
            formatter.maximumFractionDigits = 2
            formatter.minimumFractionDigits = 2
        }
        return formatter.format(amount)
    }

    fun round2(value: Double): Double = (value * 100.0).roundToLong() / 100.0

    fun formatDateTime(timestamp: Long): String {
        val sdf = SimpleDateFormat("dd MMM, hh:mm a", indianLocale)
        return sdf.format(Date(timestamp))
    }

    fun formatTodayHeader(): String {
        val sdf = SimpleDateFormat("EEEE, dd MMM yyyy", indianLocale)
        return sdf.format(Date())
    }

    fun isToday(timestamp: Long): Boolean {
        val calNow = Calendar.getInstance()
        val calTarget = Calendar.getInstance().apply { timeInMillis = timestamp }
        return calNow.get(Calendar.YEAR) == calTarget.get(Calendar.YEAR) &&
            calNow.get(Calendar.DAY_OF_YEAR) == calTarget.get(Calendar.DAY_OF_YEAR)
    }

    fun buildUpiPayUri(
        upiId: String,
        shopName: String,
        amount: Double,
        note: String = "Kirana Bill Payment"
    ): String {
        val cleanUpi = upiId.trim().ifEmpty { "sharmakirana@upi" }
        val encodedName = Uri.encode(shopName.trim().ifEmpty { "Sharma Kirana Store" })
        val encodedNote = Uri.encode(note)
        val formattedAmount = String.format(Locale.US, "%.2f", amount.coerceAtLeast(0.0))
        return "upi://pay?pa=$cleanUpi&pn=$encodedName&am=$formattedAmount&cu=INR&tn=$encodedNote"
    }

    fun buildBillWhatsappMessage(
        settings: ShopSettings,
        bill: BillEntity
    ): String {
        return buildString {
            appendLine("*${settings.shopName}*")
            appendLine("Bill No: ${bill.billNumber}")
            appendLine("Date: ${formatDateTime(bill.createdAt)}")
            appendLine("--------------------")
            appendLine(bill.itemsSummary)
            appendLine("--------------------")
            appendLine("Subtotal: ${formatInr(bill.subtotal, true)}")
            appendLine("CGST: ${formatInr(bill.cgst, true)}")
            appendLine("SGST: ${formatInr(bill.sgst, true)}")
            appendLine("*Grand Total: ${formatInr(bill.grandTotal, true)}*")
            appendLine("Paid via: ${bill.paymentMode}")
            if (bill.udharAmount > 0) {
                appendLine("Added to Udhar: ${formatInr(bill.udharAmount, true)}")
            }
            appendLine()
            appendLine("Thank you for shopping with us!")
        }
    }

    fun buildUdharReminderMessage(
        settings: ShopSettings,
        customerName: String,
        totalDue: Double
    ): String {
        val upiLink = buildUpiPayUri(
            upiId = settings.upiId,
            shopName = settings.shopName,
            amount = totalDue,
            note = "Udhar Payment - $customerName"
        )
        return buildString {
            appendLine("Namaste $customerName ji,")
            appendLine("Friendly reminder from *${settings.shopName}*.")
            appendLine("Your total pending Udhar balance is *${formatInr(totalDue, true)}*.")
            appendLine()
            appendLine("Pay directly via UPI:")
            appendLine(upiLink)
            appendLine()
            appendLine("UPI ID: ${settings.upiId}")
            appendLine("Thank you!")
        }
    }

    fun openWhatsAppMessage(
        context: Context,
        phone10Digits: String?,
        message: String
    ) {
        val encodedText = Uri.encode(message)
        val cleanPhone = phone10Digits?.filter { it.isDigit() }?.takeLast(10).orEmpty()
        val waUrl = if (cleanPhone.length == 10) {
            "https://wa.me/91$cleanPhone?text=$encodedText"
        } else {
            "https://wa.me/?text=$encodedText"
        }
        val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse(waUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(waIntent)
        } catch (_: ActivityNotFoundException) {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            try {
                context.startActivity(
                    Intent.createChooser(shareIntent, "Share via")
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: Exception) {
                Toast.makeText(context, "No sharing app available", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun copyPickedImageToInternal(context: Context, uri: Uri): String? {
        return try {
            val destFile = File(context.filesDir, "shop_logo_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            destFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }
}
