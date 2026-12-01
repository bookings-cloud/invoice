package com.example

import com.example.domain.model.InvoiceDraft
import com.example.domain.model.InvoiceItemDraft
import com.example.domain.util.InvoiceCalculator
import com.example.domain.util.NumberToWords
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class InvoiceCalculatorTest {

  @Test
  fun testNumberToWordsExactExample() {
    val result = NumberToWords.formatAmountChargeable(BigDecimal("61740.00"))
    assertEquals(
      "UAE Dirham Sixty One Thousand Seven Hundred Forty Only (AED 61,740.00)",
      result,
    )
  }

  @Test
  fun testNumberToWordsWithFilsAndZero() {
    assertEquals(
      "UAE Dirham Zero Only (AED 0.00)",
      NumberToWords.formatAmountChargeable(BigDecimal.ZERO),
    )
    assertEquals(
      "UAE Dirham One Thousand Two Hundred Five and Fifty Fils Only (AED 1,205.50)",
      NumberToWords.formatAmountChargeable(BigDecimal("1205.50")),
    )
  }

  @Test
  fun testInvoiceCalculationMatchesPromptExample() {
    val draft =
      InvoiceDraft(
        items =
          listOf(
            InvoiceItemDraft(
              description = "Apple iPhone 18 Pro (256 GB)",
              quantityText = "14",
              unit = "pcs",
              rateText = "4200.00",
              vatPercentText = "5",
            )
          )
      )
    val calc = InvoiceCalculator.calculate(draft)
    assertEquals("58,800.00", calc.formattedSubtotal)
    assertEquals("2,940.00", calc.formattedVatTotal)
    assertEquals("AED 61,740.00", calc.formattedGrandTotalWithCurrency)
    assertEquals("14 pcs", calc.totalQuantityDisplay)
    assertEquals(
      "UAE Dirham Sixty One Thousand Seven Hundred Forty Only (AED 61,740.00)",
      calc.amountInWords,
    )
  }
}
