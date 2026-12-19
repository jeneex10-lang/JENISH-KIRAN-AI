package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val price: Double,
    val unit: String,
    val category: String,
    val gstRate: Double = 5.0,
    val stockQty: Int = 20,
    val barcode: String = ""
)

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String,
    val pendingBalance: Double = 0.0,
    val creditLimit: Double = 2000.0,
    val lastUpdated: Long = System.currentTimeMillis()
)

@Entity(tableName = "bills")
data class BillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val billNumber: String,
    val createdAt: Long = System.currentTimeMillis(),
    val itemsSummary: String,
    val itemCount: Int,
    val subtotal: Double,
    val cgst: Double,
    val sgst: Double,
    val grandTotal: Double,
    val paymentMode: String,
    val cashAmount: Double = 0.0,
    val upiAmount: Double = 0.0,
    val cardAmount: Double = 0.0,
    val udharAmount: Double = 0.0,
    val customerId: Long? = null,
    val customerName: String? = null,
    val sentOnWhatsapp: Boolean = false
)

@Entity(tableName = "udhar_ledger")
data class UdharLedgerEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long,
    val amount: Double,
    val note: String,
    val timestamp: Long = System.currentTimeMillis()
)
