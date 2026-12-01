package com.example.domain.model

import java.math.BigDecimal
import java.util.UUID

data class InvoiceItemDraft(
  val localId: String = UUID.randomUUID().toString(),
  val description: String = "",
  val packages: String = "",
  val quantityText: String = "",
  val unit: String = "pcs",
  val rateText: String = "",
  val vatPercentText: String = "5",
)

data class InvoiceDraft(
  val id: Long? = null,
  val consignee: String = "",
  val sameAsConsignee: Boolean = false,
  val buyer: String = "",
  val emirate: String = "Dubai",
  val country: String = "UAE",
  val placeOfSupply: String = "UAE, Dubai",
  val invoiceNo: String = SellerProfile.DEFAULT_NEXT_INVOICE_NO.toString(),
  val dated: String = "",
  val deliveryNote: String = "",
  val paymentTerms: String = "",
  val suppliersRef: String = "",
  val otherReferences: String = "",
  val buyersOrderNo: String = "",
  val buyersOrderDate: String = "",
  val despatchDocNo: String = "",
  val deliveryNoteDate: String = "",
  val despatchedThrough: String = "",
  val destination: String = "",
  val termsOfDelivery: String = "",
  val items: List<InvoiceItemDraft> = listOf(InvoiceItemDraft()),
  val createdAtMillis: Long = System.currentTimeMillis(),
)

data class CalculatedLineItem(
  val siNo: Int,
  val description: String,
  val packages: String,
  val quantity: BigDecimal,
  val formattedQuantity: String,
  val unit: String,
  val rate: BigDecimal,
  val formattedRate: String,
  val vatPercent: BigDecimal,
  val formattedVatPercent: String,
  val amount: BigDecimal,
  val formattedAmount: String,
  val vatAmount: BigDecimal,
  val formattedVatAmount: String,
)

data class VatBreakdownRow(
  val vatPercent: BigDecimal,
  val formattedVatPercent: String,
  val assessableValue: BigDecimal,
  val formattedAssessableValue: String,
  val taxAmount: BigDecimal,
  val formattedTaxAmount: String,
)

data class InvoiceCalculations(
  val lineItems: List<CalculatedLineItem>,
  val subtotal: BigDecimal,
  val formattedSubtotal: String,
  val vatTotal: BigDecimal,
  val formattedVatTotal: String,
  val grandTotal: BigDecimal,
  val formattedGrandTotal: String,
  val formattedGrandTotalWithCurrency: String,
  val totalQuantityDisplay: String,
  val amountInWords: String,
  val vatBreakdown: List<VatBreakdownRow>,
  val primaryVatPercentDisplay: String,
)
