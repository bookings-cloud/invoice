package com.example.pdf

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.domain.model.CalculatedLineItem
import com.example.domain.model.InvoiceCalculations
import com.example.domain.model.InvoiceDraft
import com.example.domain.model.SellerProfile
import com.example.domain.util.InvoiceCalculator
import java.io.File
import java.io.FileOutputStream

object TallyPdfGenerator {

  // Standard A4 in PDF points (72 dpi): 595 x 842
  private const val PAGE_WIDTH = 595
  private const val PAGE_HEIGHT = 842
  private const val MARGIN_X = 26f
  private const val CONTENT_WIDTH = PAGE_WIDTH - 2 * MARGIN_X // 543f
  private const val BOX_TOP = 44f
  private const val BOX_BOTTOM = 804f
  private const val LEFT_COL_WIDTH = 271f
  private const val RIGHT_COL_WIDTH = CONTENT_WIDTH - LEFT_COL_WIDTH // 272f

  // 8-column Middle Items Table widths summing to 543f
  private val COL_WIDTHS = floatArrayOf(28f, 185f, 62f, 58f, 60f, 32f, 80f, 38f)

  fun generatePdf(
    context: Context,
    seller: SellerProfile,
    draft: InvoiceDraft,
    calculations: InvoiceCalculations = InvoiceCalculator.calculate(draft),
  ): File {
    val pdfDir = File(context.cacheDir, "invoices").apply { mkdirs() }
    val safeInvNo =
      draft.invoiceNo.trim().replace(Regex("[^A-Za-z0-9_-]"), "_").ifEmpty { "invoice" }
    val outputFile = File(pdfDir, "Tax_Invoice_$safeInvNo.pdf")

    val document = PdfDocument()
    val paints = PdfPaints()

    var pageNumber = 1
    var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
    var page = document.startPage(pageInfo)
    var canvas = page.canvas

    drawPageTitle(canvas, paints, isContinuation = false, invoiceNo = draft.invoiceNo)
    canvas.drawRect(MARGIN_X, BOX_TOP, MARGIN_X + CONTENT_WIDTH, BOX_BOTTOM, paints.borderPaint)

    val topGridBottom = drawTopSplitGrid(canvas, paints, seller, draft)

    // Measure Bottom Section height so we know exact space available on the final page
    val bottomSectionHeight = measureBottomSectionHeight(paints, seller, calculations)
    val itemsHeaderHeight = 26f
    val summaryRowsHeight = 56f // Subtotal line + Vat row + Total row

    var cursorY = drawItemsTableHeader(canvas, paints, topGridBottom, itemsHeaderHeight)
    val tableColumnTopY = cursorY

    val items = calculations.lineItems
    var itemIndex = 0

    while (itemIndex < items.size) {
      val item = items[itemIndex]
      val rowHeight = measureItemRowHeight(paints, item)
      val isLastItem = itemIndex == items.lastIndex
      val neededBelow =
        if (isLastItem) summaryRowsHeight + bottomSectionHeight else 22f

      if (cursorY + rowHeight + neededBelow > BOX_BOTTOM) {
        // Close current page's column lines with "Continued..."
        drawVerticalColumnDividers(canvas, paints, tableColumnTopY, BOX_BOTTOM - 18f)
        canvas.drawLine(
          MARGIN_X,
          BOX_BOTTOM - 18f,
          MARGIN_X + CONTENT_WIDTH,
          BOX_BOTTOM - 18f,
          paints.thinBorderPaint,
        )
        drawRightAlignedText(
          canvas,
          "Continued on next page...",
          MARGIN_X + CONTENT_WIDTH - 6f,
          BOX_BOTTOM - 6f,
          paints.italicSmall,
        )
        drawFooterNote(canvas, paints)
        document.finishPage(page)

        // Start next page
        pageNumber++
        pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
        page = document.startPage(pageInfo)
        canvas = page.canvas
        drawPageTitle(canvas, paints, isContinuation = true, invoiceNo = draft.invoiceNo)
        canvas.drawRect(MARGIN_X, BOX_TOP, MARGIN_X + CONTENT_WIDTH, BOX_BOTTOM, paints.borderPaint)
        cursorY = drawItemsTableHeader(canvas, paints, BOX_TOP, itemsHeaderHeight)
      }

      drawItemRow(canvas, paints, item, cursorY, rowHeight)
      cursorY += rowHeight
      itemIndex++
    }

    // Check if summary + bottom section fits on current page (e.g., if empty items or tight fit)
    val summaryAndBottomTop = BOX_BOTTOM - bottomSectionHeight - summaryRowsHeight
    if (cursorY > summaryAndBottomTop) {
      drawVerticalColumnDividers(canvas, paints, tableColumnTopY, BOX_BOTTOM - 18f)
      canvas.drawLine(
        MARGIN_X,
        BOX_BOTTOM - 18f,
        MARGIN_X + CONTENT_WIDTH,
        BOX_BOTTOM - 18f,
        paints.thinBorderPaint,
      )
      drawRightAlignedText(
        canvas,
        "Continued on next page...",
        MARGIN_X + CONTENT_WIDTH - 6f,
        BOX_BOTTOM - 6f,
        paints.italicSmall,
      )
      drawFooterNote(canvas, paints)
      document.finishPage(page)

      pageNumber++
      pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
      page = document.startPage(pageInfo)
      canvas = page.canvas
      drawPageTitle(canvas, paints, isContinuation = true, invoiceNo = draft.invoiceNo)
      canvas.drawRect(MARGIN_X, BOX_TOP, MARGIN_X + CONTENT_WIDTH, BOX_BOTTOM, paints.borderPaint)
      cursorY = drawItemsTableHeader(canvas, paints, BOX_TOP, itemsHeaderHeight)
    }

    val summaryStartY = BOX_BOTTOM - bottomSectionHeight - summaryRowsHeight
    // Draw vertical column dividers from table header bottom down to summary/total bottom
    drawVerticalColumnDividers(canvas, paints, if (pageNumber == 1) tableColumnTopY else BOX_TOP + itemsHeaderHeight, BOX_BOTTOM - bottomSectionHeight)

    drawSummaryRows(canvas, paints, calculations, summaryStartY, summaryRowsHeight)
    drawBottomSection(canvas, paints, seller, calculations, BOX_BOTTOM - bottomSectionHeight)
    drawFooterNote(canvas, paints)

    document.finishPage(page)

    FileOutputStream(outputFile).use { out -> document.writeTo(out) }
    document.close()

    return outputFile
  }

  private fun drawPageTitle(
    canvas: Canvas,
    paints: PdfPaints,
    isContinuation: Boolean,
    invoiceNo: String,
  ) {
    val title =
      if (isContinuation) "Tax Invoice (Continued - No. $invoiceNo)" else "Tax Invoice"
    val width = paints.titleBold.measureText(title)
    canvas.drawText(title, (PAGE_WIDTH - width) / 2f, 34f, paints.titleBold)
  }

  private fun drawFooterNote(canvas: Canvas, paints: PdfPaints) {
    val note = "This is a Computer Generated Invoice"
    val width = paints.regularSmall.measureText(note)
    canvas.drawText(note, (PAGE_WIDTH - width) / 2f, 820f, paints.regularSmall)
  }

  private fun drawTopSplitGrid(
    canvas: Canvas,
    paints: PdfPaints,
    seller: SellerProfile,
    draft: InvoiceDraft,
  ): Float {
    val pad = 5f
    val leftTextWidth = (LEFT_COL_WIDTH - pad * 2).toInt()
    val effectiveBuyer =
      if (draft.sameAsConsignee) draft.consignee.trim() else draft.buyer.trim()

    // Measure Left Column blocks
    val sellerNameLayout = buildLayout(seller.companyName, paints.boldBody, leftTextWidth)
    val sellerAddrLayout = buildLayout(seller.address, paints.regularBody, leftTextWidth)
    val sellerExtraLines = 2 // TRN + E-Mail
    val sellerBlockHeight =
      pad + sellerNameLayout.height + 2f + sellerAddrLayout.height + 2f + (sellerExtraLines * 11f) + pad

    val consigneeVal = draft.consignee.trim().ifEmpty { " " }
    val consigneeLayout = buildLayout(consigneeVal, paints.boldBody, leftTextWidth)
    val consigneeBlockHeight = maxOf(48f, pad + 11f + consigneeLayout.height + pad)

    val buyerVal = effectiveBuyer.ifEmpty { " " }
    val buyerLayout = buildLayout(buyerVal, paints.boldBody, leftTextWidth)
    val buyerBlockHeight = maxOf(68f, pad + 11f + buyerLayout.height + 4f + 36f + pad)

    val totalLeftHeight = sellerBlockHeight + consigneeBlockHeight + buyerBlockHeight

    // Measure Right Column rows
    val subColWidth = RIGHT_COL_WIDTH / 2f
    val rightCellTextWidth = (subColWidth - pad * 2).toInt()
    val fullRightTextWidth = (RIGHT_COL_WIDTH - pad * 2).toInt()

    val metaRows =
      listOf(
        Pair("Invoice No." to draft.invoiceNo.trim(), "Dated" to draft.dated.trim()),
        Pair("Delivery Note" to draft.deliveryNote.trim(), "Mode/Terms of Payment" to draft.paymentTerms.trim()),
        Pair("Supplier's Ref." to draft.suppliersRef.trim(), "Other Reference(s)" to draft.otherReferences.trim()),
        Pair("Buyer's Order No." to draft.buyersOrderNo.trim(), "Dated" to draft.buyersOrderDate.trim()),
        Pair("Despatch Document No." to draft.despatchDocNo.trim(), "Delivery Note Date" to draft.deliveryNoteDate.trim()),
        Pair("Despatched through" to draft.despatchedThrough.trim(), "Destination" to draft.destination.trim()),
      )

    val rowHeights =
      metaRows.map { (leftPair, rightPair) ->
        val lValLayout = buildLayout(leftPair.second.ifEmpty { " " }, paints.boldSmall, rightCellTextWidth)
        val rValLayout = buildLayout(rightPair.second.ifEmpty { " " }, paints.boldSmall, rightCellTextWidth)
        maxOf(24f, pad + 10f + maxOf(lValLayout.height, rValLayout.height) + 4f)
      }

    val termsLayout =
      buildLayout(draft.termsOfDelivery.trim().ifEmpty { " " }, paints.boldSmall, fullRightTextWidth)
    val termsMinHeight = maxOf(28f, pad + 10f + termsLayout.height + 5f)
    val totalRightHeight = rowHeights.sum() + termsMinHeight

    val gridHeight = maxOf(totalLeftHeight, totalRightHeight)
    val gridBottom = BOX_TOP + gridHeight

    // Vertical divider between Left and Right columns
    val midX = MARGIN_X + LEFT_COL_WIDTH
    canvas.drawLine(midX, BOX_TOP, midX, gridBottom, paints.thinBorderPaint)

    // Draw Left Column
    var ly = BOX_TOP
    // Seller Block
    drawLayout(canvas, sellerNameLayout, MARGIN_X + pad, ly + pad)
    var sy = ly + pad + sellerNameLayout.height + 2f
    drawLayout(canvas, sellerAddrLayout, MARGIN_X + pad, sy)
    sy += sellerAddrLayout.height + 11f
    canvas.drawText("TRN : ${seller.trn}", MARGIN_X + pad, sy, paints.regularBody)
    sy += 11f
    canvas.drawText("E-Mail : ${seller.email}", MARGIN_X + pad, sy, paints.regularBody)
    ly += sellerBlockHeight
    canvas.drawLine(MARGIN_X, ly, midX, ly, paints.thinBorderPaint)

    // Consignee Block
    canvas.drawText("Consignee (Ship to)", MARGIN_X + pad, ly + pad + 8f, paints.regularSmall)
    drawLayout(canvas, consigneeLayout, MARGIN_X + pad, ly + pad + 12f)
    ly += consigneeBlockHeight
    canvas.drawLine(MARGIN_X, ly, midX, ly, paints.thinBorderPaint)

    // Buyer Block (fills down to gridBottom)
    canvas.drawText("Buyer (Bill to)", MARGIN_X + pad, ly + pad + 8f, paints.regularSmall)
    drawLayout(canvas, buyerLayout, MARGIN_X + pad, ly + pad + 12f)
    var by = ly + pad + 12f + buyerLayout.height + 6f
    canvas.drawText("Emirate         : ${draft.emirate.trim()}", MARGIN_X + pad, by + 8f, paints.regularBody)
    by += 11f
    canvas.drawText("Country         : ${draft.country.trim()}", MARGIN_X + pad, by + 8f, paints.regularBody)
    by += 11f
    canvas.drawText("Place of Supply : ${draft.placeOfSupply.trim()}", MARGIN_X + pad, by + 8f, paints.regularBody)

    // Draw Right Column
    var ry = BOX_TOP
    val subMidX = midX + subColWidth
    val metaGridBottom = BOX_TOP + rowHeights.sum()
    canvas.drawLine(subMidX, BOX_TOP, subMidX, metaGridBottom, paints.thinBorderPaint)

    metaRows.forEachIndexed { idx, (leftPair, rightPair) ->
      val rh = rowHeights[idx]
      // Left subcell
      canvas.drawText(leftPair.first, midX + pad, ry + 10f, paints.regularSmall)
      if (leftPair.second.isNotEmpty()) {
        val lLayout = buildLayout(leftPair.second, paints.boldSmall, rightCellTextWidth)
        drawLayout(canvas, lLayout, midX + pad, ry + 13f)
      }
      // Right subcell
      canvas.drawText(rightPair.first, subMidX + pad, ry + 10f, paints.regularSmall)
      if (rightPair.second.isNotEmpty()) {
        val rLayout = buildLayout(rightPair.second, paints.boldSmall, rightCellTextWidth)
        drawLayout(canvas, rLayout, subMidX + pad, ry + 13f)
      }
      ry += rh
      canvas.drawLine(midX, ry, MARGIN_X + CONTENT_WIDTH, ry, paints.thinBorderPaint)
    }

    // Terms of Delivery cell (fills down to gridBottom)
    canvas.drawText("Terms of Delivery", midX + pad, ry + 10f, paints.regularSmall)
    if (draft.termsOfDelivery.trim().isNotEmpty()) {
      drawLayout(canvas, termsLayout, midX + pad, ry + 13f)
    }

    // Bottom horizontal border of Top Split Grid
    canvas.drawLine(MARGIN_X, gridBottom, MARGIN_X + CONTENT_WIDTH, gridBottom, paints.thinBorderPaint)
    return gridBottom
  }

  private fun drawItemsTableHeader(
    canvas: Canvas,
    paints: PdfPaints,
    startY: Float,
    headerHeight: Float,
  ): Float {
    val headers =
      arrayOf(
        "SI\nNo.",
        "Description of Goods",
        "No. & Kind\nof Pkgs.",
        "Quantity",
        "Rate",
        "per",
        "Amount",
        "VAT %",
      )
    var x = MARGIN_X
    headers.forEachIndexed { i, title ->
      val colW = COL_WIDTHS[i]
      val layout = buildCenteredLayout(title, paints.boldSmall, (colW - 4f).toInt())
      val textY = startY + (headerHeight - layout.height) / 2f
      drawLayout(canvas, layout, x + 2f, textY)
      x += colW
    }
    drawVerticalColumnDividers(canvas, paints, startY, startY + headerHeight)
    val endY = startY + headerHeight
    canvas.drawLine(MARGIN_X, endY, MARGIN_X + CONTENT_WIDTH, endY, paints.thinBorderPaint)
    return endY
  }

  private fun measureItemRowHeight(paints: PdfPaints, item: CalculatedLineItem): Float {
    val descWidth = (COL_WIDTHS[1] - 8f).toInt()
    val pkgWidth = (COL_WIDTHS[2] - 6f).toInt()
    val descLayout = buildLayout(item.description.ifEmpty { " " }, paints.boldBody, descWidth)
    val pkgLayout = buildLayout(item.packages.ifEmpty { " " }, paints.regularSmall, pkgWidth)
    return maxOf(18f, maxOf(descLayout.height, pkgLayout.height) + 7f)
  }

  private fun drawItemRow(
    canvas: Canvas,
    paints: PdfPaints,
    item: CalculatedLineItem,
    topY: Float,
    rowHeight: Float,
  ) {
    val colX = columnStartOffsets()
    val textBaseline = topY + 11.5f

    // SI No.
    drawCenteredText(
      canvas,
      item.siNo.toString(),
      colX[0] + COL_WIDTHS[0] / 2f,
      textBaseline,
      paints.regularBody,
    )

    // Description of Goods
    val descLayout =
      buildLayout(item.description.ifEmpty { " " }, paints.boldBody, (COL_WIDTHS[1] - 8f).toInt())
    drawLayout(canvas, descLayout, colX[1] + 4f, topY + 3.5f)

    // No. & Kind of Pkgs.
    if (item.packages.isNotEmpty()) {
      val pkgLayout =
        buildCenteredLayout(item.packages, paints.regularSmall, (COL_WIDTHS[2] - 6f).toInt())
      drawLayout(canvas, pkgLayout, colX[2] + 3f, topY + 3.5f)
    }

    // Quantity (e.g. "14 pcs")
    val qtyDisplay = "${item.formattedQuantity} ${item.unit}"
    drawRightAlignedText(
      canvas,
      qtyDisplay,
      colX[3] + COL_WIDTHS[3] - 4f,
      textBaseline,
      paints.boldBody,
    )

    // Rate
    drawRightAlignedText(
      canvas,
      item.formattedRate,
      colX[4] + COL_WIDTHS[4] - 4f,
      textBaseline,
      paints.regularBody,
    )

    // per
    drawCenteredText(
      canvas,
      item.unit,
      colX[5] + COL_WIDTHS[5] / 2f,
      textBaseline,
      paints.regularBody,
    )

    // Amount
    drawRightAlignedText(
      canvas,
      item.formattedAmount,
      colX[6] + COL_WIDTHS[6] - 4f,
      textBaseline,
      paints.boldBody,
    )

    // VAT %
    drawRightAlignedText(
      canvas,
      item.formattedVatPercent,
      colX[7] + COL_WIDTHS[7] - 4f,
      textBaseline,
      paints.regularBody,
    )
  }

  private fun drawSummaryRows(
    canvas: Canvas,
    paints: PdfPaints,
    calculations: InvoiceCalculations,
    startY: Float,
    totalHeight: Float,
  ) {
    val colX = columnStartOffsets()
    val subtotalY = startY
    val vatY = startY + 17f
    val totalY = startY + 35f
    val endY = startY + totalHeight

    // Subtotal thin line inside Amount column
    canvas.drawLine(colX[6], subtotalY, colX[6] + COL_WIDTHS[6], subtotalY, paints.thinBorderPaint)
    drawRightAlignedText(
      canvas,
      calculations.formattedSubtotal,
      colX[6] + COL_WIDTHS[6] - 4f,
      subtotalY + 12f,
      paints.regularBody,
    )

    // Vat 5% row
    val vatLabel = "Vat ${calculations.primaryVatPercentDisplay}"
    drawRightAlignedText(
      canvas,
      vatLabel,
      colX[1] + COL_WIDTHS[1] - 6f,
      vatY + 12.5f,
      paints.boldItalicBody,
    )
    drawRightAlignedText(
      canvas,
      calculations.primaryVatPercentDisplay,
      colX[7] + COL_WIDTHS[7] - 4f,
      vatY + 12.5f,
      paints.regularBody,
    )
    drawRightAlignedText(
      canvas,
      calculations.formattedVatTotal,
      colX[6] + COL_WIDTHS[6] - 4f,
      vatY + 12.5f,
      paints.boldBody,
    )

    // Total row top & bottom borders
    canvas.drawLine(MARGIN_X, totalY, MARGIN_X + CONTENT_WIDTH, totalY, paints.thinBorderPaint)
    val totalBaseline = totalY + (endY - totalY) / 2f + 3f

    drawRightAlignedText(
      canvas,
      "Total",
      colX[1] + COL_WIDTHS[1] - 6f,
      totalBaseline,
      paints.boldBody,
    )
    drawRightAlignedText(
      canvas,
      calculations.totalQuantityDisplay,
      colX[3] + COL_WIDTHS[3] - 4f,
      totalBaseline,
      paints.boldBody,
    )
    drawRightAlignedText(
      canvas,
      calculations.formattedGrandTotalWithCurrency,
      colX[6] + COL_WIDTHS[6] - 4f,
      totalBaseline,
      paints.boldBody,
    )

    canvas.drawLine(MARGIN_X, endY, MARGIN_X + CONTENT_WIDTH, endY, paints.thinBorderPaint)
  }

  private fun measureBottomSectionHeight(
    paints: PdfPaints,
    seller: SellerProfile,
    calculations: InvoiceCalculations,
  ): Float {
    val wordsLayout =
      buildLayout(calculations.amountInWords, paints.boldBody, (CONTENT_WIDTH - 12f).toInt())
    val wordsBoxHeight = maxOf(34f, 16f + wordsLayout.height + 6f)

    val vatRowCount = maxOf(1, calculations.vatBreakdown.size)
    val vatTableHeight = 18f + (vatRowCount * 15f) + 17f // Header + rows + Total row

    val declText =
      "We declare that this invoice shows the actual price of the goods described and that all particulars are true and correct."
    val declLayout = buildLayout(declText, paints.regularSmall, 275)
    val footerHeight = maxOf(68f, 20f + declLayout.height + 10f)

    return wordsBoxHeight + vatTableHeight + footerHeight
  }

  private fun drawBottomSection(
    canvas: Canvas,
    paints: PdfPaints,
    seller: SellerProfile,
    calculations: InvoiceCalculations,
    startY: Float,
  ) {
    var y = startY
    val pad = 5f

    // 1. Amount Chargeable (in words) + E. & O.E.
    val wordsLayout =
      buildLayout(calculations.amountInWords, paints.boldBody, (CONTENT_WIDTH - 12f).toInt())
    val wordsBoxHeight = maxOf(34f, 16f + wordsLayout.height + 6f)

    canvas.drawText("Amount Chargeable (in words)", MARGIN_X + pad, y + 11f, paints.regularSmall)
    drawRightAlignedText(
      canvas,
      "E. & O.E.",
      MARGIN_X + CONTENT_WIDTH - pad,
      y + 11f,
      paints.italicSmall,
    )
    drawLayout(canvas, wordsLayout, MARGIN_X + pad, y + 15f)
    y += wordsBoxHeight
    canvas.drawLine(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y, paints.thinBorderPaint)

    // 2. VAT Breakdown Table: VAT% | Assessable Value | Total
    val vatColWidths = floatArrayOf(153f, 195f, 195f) // sums to 543f
    val vatCol1X = MARGIN_X
    val vatCol2X = vatCol1X + vatColWidths[0]
    val vatCol3X = vatCol2X + vatColWidths[1]

    val headerH = 18f
    drawCenteredText(canvas, "VAT%", vatCol1X + vatColWidths[0] / 2f, y + 12f, paints.boldSmall)
    drawRightAlignedText(
      canvas,
      "Assessable Value",
      vatCol2X + vatColWidths[1] - pad,
      y + 12f,
      paints.boldSmall,
    )
    drawRightAlignedText(
      canvas,
      "Total",
      vatCol3X + vatColWidths[2] - pad,
      y + 12f,
      paints.boldSmall,
    )

    val breakdownStartY = y
    y += headerH
    canvas.drawLine(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y, paints.thinBorderPaint)

    val rows =
      calculations.vatBreakdown.ifEmpty {
        listOf(
          com.example.domain.model.VatBreakdownRow(
            vatPercent = java.math.BigDecimal(5),
            formattedVatPercent = "5%",
            assessableValue = java.math.BigDecimal.ZERO,
            formattedAssessableValue = "0.00",
            taxAmount = java.math.BigDecimal.ZERO,
            formattedTaxAmount = "0.00",
          )
        )
      }

    rows.forEach { row ->
      val rowH = 15f
      drawCenteredText(
        canvas,
        row.formattedVatPercent,
        vatCol1X + vatColWidths[0] / 2f,
        y + 11f,
        paints.regularBody,
      )
      drawRightAlignedText(
        canvas,
        row.formattedAssessableValue,
        vatCol2X + vatColWidths[1] - pad,
        y + 11f,
        paints.regularBody,
      )
      drawRightAlignedText(
        canvas,
        row.formattedTaxAmount,
        vatCol3X + vatColWidths[2] - pad,
        y + 11f,
        paints.regularBody,
      )
      y += rowH
    }

    // Total row of VAT Breakdown Table
    canvas.drawLine(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y, paints.thinBorderPaint)
    val vatTotalRowH = 17f
    drawRightAlignedText(
      canvas,
      "Total",
      vatCol2X - pad,
      y + 12f,
      paints.boldBody,
    )
    drawRightAlignedText(
      canvas,
      calculations.formattedSubtotal,
      vatCol2X + vatColWidths[1] - pad,
      y + 12f,
      paints.boldBody,
    )
    drawRightAlignedText(
      canvas,
      calculations.formattedVatTotal,
      vatCol3X + vatColWidths[2] - pad,
      y + 12f,
      paints.boldBody,
    )
    y += vatTotalRowH
    canvas.drawLine(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y, paints.thinBorderPaint)

    // Vertical lines for VAT Breakdown Table
    canvas.drawLine(vatCol2X, breakdownStartY, vatCol2X, y, paints.thinBorderPaint)
    canvas.drawLine(vatCol3X, breakdownStartY, vatCol3X, y, paints.thinBorderPaint)

    // 3. Footer: Declaration (left) & Authorised Signatory Box (right)
    val footerSplitX = MARGIN_X + 295f
    val footerTopY = y
    val footerBottomY = BOX_BOTTOM

    // Declaration
    canvas.drawText("Declaration", MARGIN_X + pad, footerTopY + 13f, paints.boldUnderlineSmall)
    val declText =
      "We declare that this invoice shows the actual price of the goods described and that all particulars are true and correct."
    val declLayout = buildLayout(declText, paints.regularSmall, 282)
    drawLayout(canvas, declLayout, MARGIN_X + pad, footerTopY + 18f)

    // Bordered Signature Box on right
    canvas.drawLine(footerSplitX, footerTopY, footerSplitX, footerBottomY, paints.thinBorderPaint)
    val forCompany = "for ${seller.companyName.trim()}"
    drawRightAlignedText(
      canvas,
      forCompany,
      MARGIN_X + CONTENT_WIDTH - pad,
      footerTopY + 14f,
      paints.boldSmall,
    )
    drawRightAlignedText(
      canvas,
      "Authorised Signatory",
      MARGIN_X + CONTENT_WIDTH - pad,
      footerBottomY - 8f,
      paints.regularSmall,
    )
  }

  private fun columnStartOffsets(): FloatArray {
    val starts = FloatArray(COL_WIDTHS.size)
    var x = MARGIN_X
    for (i in COL_WIDTHS.indices) {
      starts[i] = x
      x += COL_WIDTHS[i]
    }
    return starts
  }

  private fun drawVerticalColumnDividers(
    canvas: Canvas,
    paints: PdfPaints,
    topY: Float,
    bottomY: Float,
  ) {
    var x = MARGIN_X
    for (i in 0 until COL_WIDTHS.lastIndex) {
      x += COL_WIDTHS[i]
      canvas.drawLine(x, topY, x, bottomY, paints.thinBorderPaint)
    }
  }

  private fun drawCenteredText(
    canvas: Canvas,
    text: String,
    centerX: Float,
    baselineY: Float,
    paint: TextPaint,
  ) {
    val w = paint.measureText(text)
    canvas.drawText(text, centerX - w / 2f, baselineY, paint)
  }

  private fun drawRightAlignedText(
    canvas: Canvas,
    text: String,
    rightX: Float,
    baselineY: Float,
    paint: TextPaint,
  ) {
    val w = paint.measureText(text)
    canvas.drawText(text, rightX - w, baselineY, paint)
  }

  private fun buildLayout(text: String, paint: TextPaint, width: Int): StaticLayout {
    return StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(10))
      .setAlignment(Layout.Alignment.ALIGN_NORMAL)
      .setLineSpacing(1.5f, 1.0f)
      .setIncludePad(false)
      .build()
  }

  private fun buildCenteredLayout(text: String, paint: TextPaint, width: Int): StaticLayout {
    return StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(10))
      .setAlignment(Layout.Alignment.ALIGN_CENTER)
      .setLineSpacing(1.0f, 1.0f)
      .setIncludePad(false)
      .build()
  }

  private fun drawLayout(canvas: Canvas, layout: StaticLayout, x: Float, y: Float) {
    canvas.save()
    canvas.translate(x, y)
    layout.draw(canvas)
    canvas.restore()
  }

  private class PdfPaints {
    private val sansRegular = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    private val sansBold = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    private val sansItalic = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
    private val sansBoldItalic = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD_ITALIC)

    val borderPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        style = Paint.Style.STROKE
        strokeWidth = 1.0f
      }

    val thinBorderPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        style = Paint.Style.STROKE
        strokeWidth = 0.7f
      }

    val titleBold =
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        typeface = sansBold
        textSize = 13f
      }

    val boldBody =
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        typeface = sansBold
        textSize = 8.2f
      }

    val regularBody =
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        typeface = sansRegular
        textSize = 8.2f
      }

    val boldItalicBody =
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        typeface = sansBoldItalic
        textSize = 8.2f
      }

    val boldSmall =
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        typeface = sansBold
        textSize = 7.6f
      }

    val boldUnderlineSmall =
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        typeface = sansBold
        textSize = 7.6f
        isUnderlineText = true
      }

    val regularSmall =
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        typeface = sansRegular
        textSize = 7.3f
      }

    val italicSmall =
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        typeface = sansItalic
        textSize = 7.3f
      }
  }
}
