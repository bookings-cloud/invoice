package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "invoices")
data class InvoiceEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val invoiceNo: String,
  val dated: String,
  val consignee: String,
  val sameAsConsignee: Boolean,
  val buyer: String,
  val emirate: String,
  val country: String,
  val placeOfSupply: String,
  val deliveryNote: String,
  val paymentTerms: String,
  val suppliersRef: String,
  val otherReferences: String,
  val buyersOrderNo: String,
  val buyersOrderDate: String,
  val despatchDocNo: String,
  val deliveryNoteDate: String,
  val despatchedThrough: String,
  val destination: String,
  val termsOfDelivery: String,
  val subtotalFormatted: String,
  val vatTotalFormatted: String,
  val grandTotalFormatted: String,
  val totalQuantityDisplay: String,
  val createdAtMillis: Long,
  val updatedAtMillis: Long,
)

@Entity(
  tableName = "invoice_items",
  foreignKeys =
    [
      ForeignKey(
        entity = InvoiceEntity::class,
        parentColumns = ["id"],
        childColumns = ["invoiceId"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index(value = ["invoiceId"])],
)
data class InvoiceItemEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val invoiceId: Long,
  val sortOrder: Int,
  val description: String,
  val packages: String,
  val quantityText: String,
  val unit: String,
  val rateText: String,
  val vatPercentText: String,
)

data class InvoiceWithItems(
  @Embedded val invoice: InvoiceEntity,
  @Relation(parentColumn = "id", entityColumn = "invoiceId")
  val items: List<InvoiceItemEntity>,
)
