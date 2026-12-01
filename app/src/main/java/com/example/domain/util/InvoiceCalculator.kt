package com.example.domain.util

import com.example.domain.model.CalculatedLineItem
import com.example.domain.model.InvoiceCalculations
import com.example.domain.model.InvoiceDraft
import com.example.domain.model.VatBreakdownRow
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object InvoiceCalculator {

  private val dateFormatter = SimpleDateFormat("dd-MMM-yy", Locale.ENGLISH)

  fun todayFormatted(): String = dateFormatter.format(Date())

  fun formatDateMillis(millis: Long): String = dateFormatter.format(Date(millis))

  fun parseDecimalOrZero(raw: String): BigDecimal {
    val cleaned = raw.trim().replace(",", "")
    if (cleaned.isEmpty()) return BigDecimal.ZERO
    return cleaned.toBigDecimalOrNull()?.max(BigDecimal.ZERO) ?: BigDecimal.ZERO
  }

  fun formatCleanDecimal(value: BigDecimal): String {
    val stripped = value.stripTrailingZeros()
    val symbols = DecimalFormatSymbols(Locale.ENGLISH)
    val pattern = if (stripped.scale() <= 0) "#,##0" else "#,##0.###"
    return DecimalFormat(pattern, symbols).format(stripped)
  }

  fun formatVatPercent(value: BigDecimal): String {
    val clean = value.stripTrailingZeros()
    val plain =
      if (clean.scale() <= 0) {
        clean.toBigInteger().toString()
      } else {
        clean.toPlainString()
      }
    return "$plain%"
  }

  fun calculate(draft: InvoiceDraft): InvoiceCalculations {
    val calculatedItems =
      draft.items.mapIndexed { index, item ->
        val qty = parseDecimalOrZero(item.quantityText)
        val rate = parseDecimalOrZero(item.rateText)
        val vatPct =
          if (item.vatPercentText.isBlank()) BigDecimal.ZERO
          else parseDecimalOrZero(item.vatPercentText)

        val amount = qty.multiply(rate).setScale(2, RoundingMode.HALF_UP)
        val vatAmount =
          amount.multiply(vatPct).divide(BigDecimal(100), 2, RoundingMode.HALF_UP)

        val unitClean = item.unit.trim().ifEmpty { "pcs" }

        CalculatedLineItem(
          siNo = index + 1,
          description = item.description.trim(),
          packages = item.packages.trim(),
          quantity = qty,
          formattedQuantity = formatCleanDecimal(qty),
          unit = unitClean,
          rate = rate,
          formattedRate = NumberToWords.formatCurrencyNumber(rate),
          vatPercent = vatPct,
          formattedVatPercent = formatVatPercent(vatPct),
          amount = amount,
          formattedAmount = NumberToWords.formatCurrencyNumber(amount),
          vatAmount = vatAmount,
          formattedVatAmount = NumberToWords.formatCurrencyNumber(vatAmount),
        )
      }

    val subtotal =
      calculatedItems.fold(BigDecimal.ZERO) { acc, item -> acc.add(item.amount) }
        .setScale(2, RoundingMode.HALF_UP)

    val breakdownRows =
      calculatedItems
        .groupBy { it.vatPercent.stripTrailingZeros() }
        .toSortedMap()
        .map { (pctKey, itemsForPct) ->
          val assessable =
            itemsForPct.fold(BigDecimal.ZERO) { acc, it -> acc.add(it.amount) }
              .setScale(2, RoundingMode.HALF_UP)
          val tax =
            assessable.multiply(pctKey).divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
          VatBreakdownRow(
            vatPercent = pctKey,
            formattedVatPercent = formatVatPercent(pctKey),
            assessableValue = assessable,
            formattedAssessableValue = NumberToWords.formatCurrencyNumber(assessable),
            taxAmount = tax,
            formattedTaxAmount = NumberToWords.formatCurrencyNumber(tax),
          )
        }

    val vatTotal =
      breakdownRows.fold(BigDecimal.ZERO) { acc, row -> acc.add(row.taxAmount) }
        .setScale(2, RoundingMode.HALF_UP)

    val grandTotal = subtotal.add(vatTotal).setScale(2, RoundingMode.HALF_UP)

    val unitGroups = calculatedItems.filter { it.quantity > BigDecimal.ZERO }.groupBy { it.unit }
    val totalQuantityDisplay =
      when {
        unitGroups.isEmpty() -> {
          val defaultUnit = calculatedItems.firstOrNull()?.unit ?: "pcs"
          "0 $defaultUnit"
        }
        unitGroups.size == 1 -> {
          val (unit, items) = unitGroups.entries.first()
          val sumQty = items.fold(BigDecimal.ZERO) { acc, it -> acc.add(it.quantity) }
          "${formatCleanDecimal(sumQty)} $unit"
        }
        else -> {
          unitGroups.entries.joinToString(", ") { (unit, items) ->
            val sumQty = items.fold(BigDecimal.ZERO) { acc, it -> acc.add(it.quantity) }
            "${formatCleanDecimal(sumQty)} $unit"
          }
        }
      }

    val primaryVatPct =
      if (breakdownRows.size == 1) {
        breakdownRows.first().formattedVatPercent
      } else {
        "5%"
      }

    val formattedGrand = NumberToWords.formatCurrencyNumber(grandTotal)

    return InvoiceCalculations(
      lineItems = calculatedItems,
      subtotal = subtotal,
      formattedSubtotal = NumberToWords.formatCurrencyNumber(subtotal),
      vatTotal = vatTotal,
      formattedVatTotal = NumberToWords.formatCurrencyNumber(vatTotal),
      grandTotal = grandTotal,
      formattedGrandTotal = formattedGrand,
      formattedGrandTotalWithCurrency = "AED $formattedGrand",
      totalQuantityDisplay = totalQuantityDisplay,
      amountInWords = NumberToWords.formatAmountChargeable(grandTotal),
      vatBreakdown = breakdownRows,
      primaryVatPercentDisplay = primaryVatPct,
    )
  }
}
