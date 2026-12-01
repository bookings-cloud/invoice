package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.InvoiceRepository
import com.example.data.local.SavedInvoiceSummary
import com.example.data.local.SettingsRepository
import com.example.domain.model.InvoiceCalculations
import com.example.domain.model.InvoiceDraft
import com.example.domain.model.InvoiceItemDraft
import com.example.domain.model.SellerProfile
import com.example.domain.util.InvoiceCalculator
import com.example.pdf.PdfPrintShareHelper
import com.example.pdf.TallyPdfGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

sealed interface PdfPreviewUiState {
  data object Idle : PdfPreviewUiState

  data object Generating : PdfPreviewUiState

  data class Ready(
    val pdfFile: File,
    val pages: List<Bitmap>,
    val invoiceNo: String,
    val isSavedInHistory: Boolean,
    val previewDraft: InvoiceDraft,
  ) : PdfPreviewUiState

  data class Error(val message: String) : PdfPreviewUiState
}

class InvoiceViewModel(application: Application) : AndroidViewModel(application) {

  private val db = AppDatabase.getInstance(application)
  private val invoiceRepository = InvoiceRepository(db.invoiceDao())
  private val settingsRepository = SettingsRepository(application)

  val sellerProfile: StateFlow<SellerProfile> =
    settingsRepository.sellerProfileFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = SellerProfile(),
    )

  val nextInvoiceNumber: StateFlow<Long> =
    settingsRepository.nextInvoiceNumberFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = SellerProfile.DEFAULT_NEXT_INVOICE_NO,
    )

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  val filteredInvoices: StateFlow<List<SavedInvoiceSummary>> =
    combine(invoiceRepository.savedInvoicesFlow, _searchQuery) { list, query ->
        val q = query.trim().lowercase()
        if (q.isEmpty()) {
          list
        } else {
          list.filter { item ->
            item.invoiceNo.lowercase().contains(q) ||
              item.buyerDisplay.lowercase().contains(q) ||
              item.consigneeDisplay.lowercase().contains(q) ||
              item.dated.lowercase().contains(q) ||
              item.emirate.lowercase().contains(q)
          }
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )

  private val _draft =
    MutableStateFlow(InvoiceDraft(dated = InvoiceCalculator.todayFormatted()))
  val draft: StateFlow<InvoiceDraft> = _draft.asStateFlow()

  val calculations: StateFlow<InvoiceCalculations> =
    _draft
      .map { InvoiceCalculator.calculate(it) }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = InvoiceCalculator.calculate(_draft.value),
      )

  private val _previewState = MutableStateFlow<PdfPreviewUiState>(PdfPreviewUiState.Idle)
  val previewState: StateFlow<PdfPreviewUiState> = _previewState.asStateFlow()

  private val _uiMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val uiMessages: SharedFlow<String> = _uiMessages.asSharedFlow()

  private var hasUserEditedInvoiceNo = false

  init {
    viewModelScope.launch {
      val initialNext = settingsRepository.nextInvoiceNumberFlow.first()
      if (!hasUserEditedInvoiceNo && _draft.value.id == null) {
        _draft.update { it.copy(invoiceNo = initialNext.toString()) }
      }
    }
  }

  fun updateSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun updateConsignee(value: String) {
    _draft.update { current ->
      if (current.sameAsConsignee) {
        current.copy(consignee = value, buyer = value)
      } else {
        current.copy(consignee = value)
      }
    }
  }

  fun toggleSameAsConsignee(checked: Boolean) {
    _draft.update { current ->
      if (checked) {
        current.copy(sameAsConsignee = true, buyer = current.consignee)
      } else {
        current.copy(sameAsConsignee = false)
      }
    }
  }

  fun updateBuyer(value: String) {
    _draft.update { it.copy(buyer = value) }
  }

  fun updateEmirate(value: String) {
    _draft.update { current ->
      val oldAutoSupply = "UAE, ${current.emirate.trim()}"
      val shouldAutoSyncSupply =
        current.placeOfSupply.isBlank() ||
          current.placeOfSupply.equals(oldAutoSupply, ignoreCase = true)
      val newSupply =
        if (shouldAutoSyncSupply && value.isNotBlank()) "UAE, ${value.trim()}"
        else current.placeOfSupply
      current.copy(emirate = value, placeOfSupply = newSupply)
    }
  }

  fun updateCountry(value: String) {
    _draft.update { it.copy(country = value) }
  }

  fun updatePlaceOfSupply(value: String) {
    _draft.update { it.copy(placeOfSupply = value) }
  }

  fun updateInvoiceNo(value: String) {
    hasUserEditedInvoiceNo = true
    _draft.update { it.copy(invoiceNo = value) }
  }

  fun updateDated(value: String) {
    _draft.update { it.copy(dated = value) }
  }

  fun updateDeliveryNote(value: String) {
    _draft.update { it.copy(deliveryNote = value) }
  }

  fun updatePaymentTerms(value: String) {
    _draft.update { it.copy(paymentTerms = value) }
  }

  fun updateSuppliersRef(value: String) {
    _draft.update { it.copy(suppliersRef = value) }
  }

  fun updateOtherReferences(value: String) {
    _draft.update { it.copy(otherReferences = value) }
  }

  fun updateBuyersOrderNo(value: String) {
    _draft.update { it.copy(buyersOrderNo = value) }
  }

  fun updateBuyersOrderDate(value: String) {
    _draft.update { it.copy(buyersOrderDate = value) }
  }

  fun updateDespatchDocNo(value: String) {
    _draft.update { it.copy(despatchDocNo = value) }
  }

  fun updateDeliveryNoteDate(value: String) {
    _draft.update { it.copy(deliveryNoteDate = value) }
  }

  fun updateDespatchedThrough(value: String) {
    _draft.update { it.copy(despatchedThrough = value) }
  }

  fun updateDestination(value: String) {
    _draft.update { it.copy(destination = value) }
  }

  fun updateTermsOfDelivery(value: String) {
    _draft.update { it.copy(termsOfDelivery = value) }
  }

  fun addLineItem() {
    _draft.update { current ->
      current.copy(items = current.items + InvoiceItemDraft())
    }
  }

  fun removeLineItem(localId: String) {
    _draft.update { current ->
      if (current.items.size <= 1) {
        current.copy(items = listOf(InvoiceItemDraft()))
      } else {
        current.copy(items = current.items.filterNot { it.localId == localId })
      }
    }
  }

  fun updateLineItem(localId: String, transform: (InvoiceItemDraft) -> InvoiceItemDraft) {
    _draft.update { current ->
      current.copy(
        items = current.items.map { item -> if (item.localId == localId) transform(item) else item }
      )
    }
  }

  fun resetForNewInvoice() {
    hasUserEditedInvoiceNo = false
    val nextNo = nextInvoiceNumber.value
    _draft.value =
      InvoiceDraft(
        invoiceNo = nextNo.toString(),
        dated = InvoiceCalculator.todayFormatted(),
      )
  }

  fun loadInvoiceForEdit(summary: SavedInvoiceSummary) {
    hasUserEditedInvoiceNo = true
    _draft.value = summary.draft
  }

  fun duplicateInvoice(summary: SavedInvoiceSummary) {
    hasUserEditedInvoiceNo = false
    val nextNo = nextInvoiceNumber.value
    _draft.value =
      summary.draft.copy(
        id = null,
        invoiceNo = nextNo.toString(),
        dated = InvoiceCalculator.todayFormatted(),
        createdAtMillis = System.currentTimeMillis(),
      )
    _uiMessages.tryEmit("Duplicated as Invoice #$nextNo")
  }

  fun generatePdfForCurrentDraft() {
    val targetDraft = _draft.value
    val activeSeller = sellerProfile.value
    generatePdfInternal(
      targetDraft = targetDraft,
      activeSeller = activeSeller,
      isSavedInHistory = targetDraft.id != null,
    )
  }

  fun viewSavedInvoicePdf(summary: SavedInvoiceSummary) {
    val activeSeller = sellerProfile.value
    generatePdfInternal(
      targetDraft = summary.draft,
      activeSeller = activeSeller,
      isSavedInHistory = true,
    )
  }

  private fun generatePdfInternal(
    targetDraft: InvoiceDraft,
    activeSeller: SellerProfile,
    isSavedInHistory: Boolean,
  ) {
    viewModelScope.launch {
      _previewState.value = PdfPreviewUiState.Generating
      try {
        val pdfFile =
          withContext(Dispatchers.IO) {
            TallyPdfGenerator.generatePdf(
              context = getApplication(),
              seller = activeSeller,
              draft = targetDraft,
            )
          }
        val pages = PdfPrintShareHelper.renderPdfPages(pdfFile)
        _previewState.value =
          PdfPreviewUiState.Ready(
            pdfFile = pdfFile,
            pages = pages,
            invoiceNo = targetDraft.invoiceNo,
            isSavedInHistory = isSavedInHistory,
            previewDraft = targetDraft,
          )
      } catch (e: Exception) {
        _previewState.value =
          PdfPreviewUiState.Error(e.message ?: "Unable to generate PDF invoice.")
      }
    }
  }

  fun saveCurrentPreviewToHistory() {
    val currentPreview = _previewState.value as? PdfPreviewUiState.Ready ?: return
    val targetDraft = currentPreview.previewDraft
    viewModelScope.launch {
      val wasNew = targetDraft.id == null
      val savedId = invoiceRepository.saveInvoice(targetDraft)
      if (wasNew) {
        settingsRepository.advanceInvoiceNumberAfterSave(targetDraft.invoiceNo)
      }
      val updatedDraft = targetDraft.copy(id = savedId)
      if (_draft.value.invoiceNo == targetDraft.invoiceNo && _draft.value.id == targetDraft.id) {
        _draft.value = updatedDraft
      }
      _previewState.value =
        currentPreview.copy(isSavedInHistory = true, previewDraft = updatedDraft)
      _uiMessages.emit("Invoice #${targetDraft.invoiceNo} saved to history")
    }
  }

  fun deleteSavedInvoice(id: Long) {
    viewModelScope.launch {
      invoiceRepository.deleteInvoice(id)
      if (_draft.value.id == id) {
        _draft.update { it.copy(id = null) }
      }
      _uiMessages.emit("Invoice deleted from history")
    }
  }

  fun saveSellerSettings(profile: SellerProfile, nextInvoiceNo: Long) {
    viewModelScope.launch {
      settingsRepository.saveSellerSettings(profile, nextInvoiceNo)
      if (!hasUserEditedInvoiceNo && _draft.value.id == null) {
        _draft.update { it.copy(invoiceNo = nextInvoiceNo.toString()) }
      }
      _uiMessages.emit("Company settings saved")
    }
  }

  fun restoreDefaultSettings() {
    viewModelScope.launch {
      settingsRepository.restoreDefaults()
      if (!hasUserEditedInvoiceNo && _draft.value.id == null) {
        _draft.update {
          it.copy(invoiceNo = SellerProfile.DEFAULT_NEXT_INVOICE_NO.toString())
        }
      }
      _uiMessages.emit("Restored default company details")
    }
  }
}
