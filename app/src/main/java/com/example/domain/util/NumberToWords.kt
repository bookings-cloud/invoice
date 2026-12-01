package com.example.domain.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object NumberToWords {

  private val units =
    arrayOf(
      "",
      "One",
      "Two",
      "Three",
      "Four",
      "Five",
      "Six",
      "Seven",
      "Eight",
      "Nine",
      "Ten",
      "Eleven",
      "Twelve",
      "Thirteen",
      "Fourteen",
      "Fifteen",
      "Sixteen",
      "Seventeen",
      "Eighteen",
      "Nineteen",
    )

  private val tens =
    arrayOf(
      "",
      "",
      "Twenty",
      "Thirty",
      "Forty",
      "Fifty",
      "Sixty",
      "Seventy",
      "Eighty",
      "Ninety",
    )

  private val scales = arrayOf("", "Thousand", "Million", "Billion", "Trillion")

  fun formatAmountChargeable(amount: BigDecimal): String {
    val scaled = amount.max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
    val wholeDirhams = scaled.toBigInteger().toLong()
    val fils = scaled.remainder(BigDecimal.ONE).movePointRight(2).abs().toInt()

    val dirhamWords = if (wholeDirhams == 0L) "Zero" else convertLongToWords(wholeDirhams)
    val formattedNumber = formatCurrencyNumber(scaled)

    return if (fils > 0) {
      val filsWords = convertLongToWords(fils.toLong())
      "UAE Dirham $dirhamWords and $filsWords Fils Only (AED $formattedNumber)"
    } else {
      "UAE Dirham $dirhamWords Only (AED $formattedNumber)"
    }
  }

  fun formatCurrencyNumber(amount: BigDecimal): String {
    val symbols = DecimalFormatSymbols(Locale.ENGLISH)
    val formatter = DecimalFormat("#,##0.00", symbols)
    return formatter.format(amount.setScale(2, RoundingMode.HALF_UP))
  }

  fun convertLongToWords(number: Long): String {
    if (number == 0L) return "Zero"
    if (number < 0L) return "Minus ${convertLongToWords(-number)}"

    var remaining = number
    var scaleIndex = 0
    val parts = mutableListOf<String>()

    while (remaining > 0L) {
      val chunk = (remaining % 1000L).toInt()
      if (chunk != 0) {
        val chunkWords = convertChunk(chunk)
        val scale = scales.getOrElse(scaleIndex) { "" }
        val combined = if (scale.isNotEmpty()) "$chunkWords $scale" else chunkWords
        parts.add(0, combined)
      }
      remaining /= 1000L
      scaleIndex++
    }

    return parts.joinToString(" ").trim()
  }

  private fun convertChunk(number: Int): String {
    val sb = StringBuilder()
    val hundreds = number / 100
    val remainder = number % 100

    if (hundreds > 0) {
      sb.append(units[hundreds]).append(" Hundred")
      if (remainder > 0) sb.append(" ")
    }

    if (remainder > 0) {
      if (remainder < 20) {
        sb.append(units[remainder])
      } else {
        sb.append(tens[remainder / 10])
        val unit = remainder % 10
        if (unit > 0) {
          sb.append(" ").append(units[unit])
        }
      }
    }

    return sb.toString()
  }
}
