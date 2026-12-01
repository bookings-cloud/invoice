package com.example.data.local

import com.example.domain.model.InvoiceDraft
import com.example.domain.model.InvoiceItemDraft
import com.example.domain.util.InvoiceCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class SavedInvoiceSummary(
  val id: Long,
  val invoiceNo: String,
  val dated: String,
  val buyerDisplay: String,
  val consigneeDisplay: String,
  val emirate: String,
  val itemCount: Int,
  val totalQuantityDisplay: String,
  val grandTotalWithCurrency: String,
  val updatedAtMillis: Long,
  val draft: InvoiceDraft,
)

class InvoiceRepository(private val dao: InvoiceDao) {

  val savedInvoicesFlow: Flow<List<SavedInvoiceSummary>> =
    dao.getAllInvoicesWithItems().map { list -> list.map { it.toSummary() } }

  suspend fun saveInvoice(draft: InvoiceDraft): Long {
    val calc = InvoiceCalculator.calculate(draft)
    val now = System.currentTimeMillis()
    val effectiveBuyer =
      if (draft.sameAsConsignee) draft.consignee else draft.buyer

    val entity =
      InvoiceEntity(
        id = draft.id ?: 0L,
        invoiceNo = draft.invoiceNo.trim(),
        dated = draft.dated.trim(),
        consignee = draft.consignee.trim(),
        sameAsConsignee = draft.sameAsConsignee,
        buyer = effectiveBuyer.trim(),
        emirate = draft.emirate.trim(),
        country = draft.country.trim(),
        placeOfSupply = draft.placeOfSupply.trim(),
        deliveryNote = draft.deliveryNote.trim(),
        paymentTerms = draft.paymentTerms.trim(),
        suppliersRef = draft.suppliersRef.trim(),
        otherReferences = draft.otherReferences.trim(),
        buyersOrderNo = draft.buyersOrderNo.trim(),
        buyersOrderDate = draft.buyersOrderDate.trim(),
        despatchDocNo = draft.despatchDocNo.trim(),
        deliveryNoteDate = draft.deliveryNoteDate.trim(),
        despatchedThrough = draft.despatchedThrough.trim(),
        destination = draft.destination.trim(),
        termsOfDelivery = draft.termsOfDelivery.trim(),
        subtotalFormatted = calc.formattedSubtotal,
        vatTotalFormatted = calc.formattedVatTotal,
        grandTotalFormatted = calc.formattedGrandTotalWithCurrency,
        totalQuantityDisplay = calc.totalQuantityDisplay,
        createdAtMillis = if (draft.id == null) now else draft.createdAtMillis,
        updatedAtMillis = now,
      )

    val itemEntities =
      draft.items.mapIndexed { idx, item ->
        InvoiceItemEntity(
          invoiceId = draft.id ?: 0L,
          sortOrder = idx,
          description = item.description.trim(),
          packages = item.packages.trim(),
          quantityText = item.quantityText.trim(),
          unit = item.unit.trim().ifEmpty { "pcs" },
          rateText = item.rateText.trim(),
          vatPercentText = item.vatPercentText.trim().ifEmpty { "5" },
        )
      }

    return dao.saveInvoiceWithItems(entity, itemEntities)
  }

  suspend fun deleteInvoice(id: Long) {
    dao.deleteInvoiceById(id)
  }

  private fun InvoiceWithItems.toSummary(): SavedInvoiceSummary {
    val orderedItems =
      items.sortedBy { it.sortOrder }.map { item ->
        InvoiceItemDraft(
          description = item.description,
          packages = item.packages,
          quantityText = item.quantityText,
          unit = item.unit,
          rateText = item.rateText,
          vatPercentText = item.vatPercentText,
        )
      }
    val draft =
      InvoiceDraft(
        id = invoice.id,
        consignee = invoice.consignee,
        sameAsConsignee = invoice.sameAsConsignee,
        buyer = invoice.buyer,
        emirate = invoice.emirate,
        country = invoice.country,
        placeOfSupply = invoice.placeOfSupply,
        invoiceNo = invoice.invoiceNo,
        dated = invoice.dated,
        deliveryNote = invoice.deliveryNote,
        paymentTerms = invoice.paymentTerms,
        suppliersRef = invoice.suppliersRef,
        otherReferences = invoice.otherReferences,
        buyersOrderNo = invoice.buyersOrderNo,
        buyersOrderDate = invoice.buyersOrderDate,
        despatchDocNo = invoice.despatchDocNo,
        deliveryNoteDate = invoice.deliveryNoteDate,
        despatchedThrough = invoice.despatchedThrough,
        destination = invoice.destination,
        termsOfDelivery = invoice.termsOfDelivery,
        items = orderedItems.ifEmpty { listOf(InvoiceItemDraft()) },
        createdAtMillis = invoice.createdAtMillis,
      )

    return SavedInvoiceSummary(
      id = invoice.id,
      invoiceNo = invoice.invoiceNo,
      dated = invoice.dated,
      buyerDisplay = invoice.buyer.ifBlank { invoice.consignee }.ifBlank { "Unnamed Buyer" },
      consigneeDisplay = invoice.consignee,
      emirate = invoice.emirate,
      itemCount = orderedItems.size,
      totalQuantityDisplay = invoice.totalQuantityDisplay,
      grandTotalWithCurrency = invoice.grandTotalFormatted,
      updatedAtMillis = invoice.updatedAtMillis,
      draft = draft,
    )
  }
}
