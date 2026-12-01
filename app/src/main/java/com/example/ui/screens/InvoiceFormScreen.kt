package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.CalculatedLineItem
import com.example.domain.model.InvoiceCalculations
import com.example.domain.model.InvoiceDraft
import com.example.domain.model.InvoiceItemDraft
import com.example.domain.model.SellerProfile
import com.example.ui.components.InvoiceDateField
import com.example.ui.components.InvoiceTextField
import com.example.ui.components.SectionCard
import com.example.ui.components.UnitSelectorField
import com.example.ui.theme.MonoAmountStyle
import com.example.ui.theme.MonoLabelStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceFormScreen(
  sellerProfile: SellerProfile,
  draft: InvoiceDraft,
  calculations: InvoiceCalculations,
  onConsigneeChange: (String) -> Unit,
  onSameAsConsigneeToggle: (Boolean) -> Unit,
  onBuyerChange: (String) -> Unit,
  onEmirateChange: (String) -> Unit,
  onCountryChange: (String) -> Unit,
  onPlaceOfSupplyChange: (String) -> Unit,
  onInvoiceNoChange: (String) -> Unit,
  onDatedChange: (String) -> Unit,
  onDeliveryNoteChange: (String) -> Unit,
  onPaymentTermsChange: (String) -> Unit,
  onSuppliersRefChange: (String) -> Unit,
  onOtherReferencesChange: (String) -> Unit,
  onBuyersOrderNoChange: (String) -> Unit,
  onBuyersOrderDateChange: (String) -> Unit,
  onDespatchDocNoChange: (String) -> Unit,
  onDeliveryNoteDateChange: (String) -> Unit,
  onDespatchedThroughChange: (String) -> Unit,
  onDestinationChange: (String) -> Unit,
  onTermsOfDeliveryChange: (String) -> Unit,
  onAddItem: () -> Unit,
  onRemoveItem: (String) -> Unit,
  onUpdateItem: (String, (InvoiceItemDraft) -> InvoiceItemDraft) -> Unit,
  onResetForm: () -> Unit,
  onOpenSettings: () -> Unit,
  onGeneratePdf: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showDispatchDetails by remember { mutableStateOf(false) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text =
                if (draft.id == null) {
                  stringResource(R.string.title_new_invoice)
                } else {
                  "${stringResource(R.string.title_edit_invoice)} #${draft.invoiceNo}"
                },
              style = MaterialTheme.typography.titleLarge,
            )
            Text(
              text = "UAE VAT 5% • Tally A4 Format",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        actions = {
          TextButton(
            onClick = onResetForm,
            modifier = Modifier.testTag("reset_invoice_button"),
          ) {
            Icon(
              imageVector = Icons.Default.RestartAlt,
              contentDescription = "New blank invoice",
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("New")
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
          ),
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // 1. Active Seller Banner
        item(key = "seller_banner") {
          SellerHeaderBanner(seller = sellerProfile, onEditClick = onOpenSettings)
        }

        // 2. Buyer / Consignee Details
        item(key = "buyer_consignee") {
          BuyerConsigneeSection(
            draft = draft,
            onConsigneeChange = onConsigneeChange,
            onSameAsConsigneeToggle = onSameAsConsigneeToggle,
            onBuyerChange = onBuyerChange,
            onEmirateChange = onEmirateChange,
            onCountryChange = onCountryChange,
            onPlaceOfSupplyChange = onPlaceOfSupplyChange,
          )
        }

        // 3. Invoice Metadata
        item(key = "invoice_metadata") {
          InvoiceMetadataSection(
            draft = draft,
            showDispatchDetails = showDispatchDetails,
            onToggleDispatchDetails = { showDispatchDetails = !showDispatchDetails },
            onInvoiceNoChange = onInvoiceNoChange,
            onDatedChange = onDatedChange,
            onDeliveryNoteChange = onDeliveryNoteChange,
            onPaymentTermsChange = onPaymentTermsChange,
            onSuppliersRefChange = onSuppliersRefChange,
            onOtherReferencesChange = onOtherReferencesChange,
            onBuyersOrderNoChange = onBuyersOrderNoChange,
            onBuyersOrderDateChange = onBuyersOrderDateChange,
            onDespatchDocNoChange = onDespatchDocNoChange,
            onDeliveryNoteDateChange = onDeliveryNoteDateChange,
            onDespatchedThroughChange = onDespatchedThroughChange,
            onDestinationChange = onDestinationChange,
            onTermsOfDeliveryChange = onTermsOfDeliveryChange,
          )
        }

        // 4. Line Items Header
        item(key = "items_header") {
          Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.size(32.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Default.Inventory2,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(
                  text = "Line Items (${draft.items.size})",
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = "Total Qty: ${calculations.totalQuantityDisplay}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            FilledTonalButton(
              onClick = onAddItem,
              modifier = Modifier.testTag("add_item_top_button"),
            ) {
              Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(stringResource(R.string.action_add_item))
            }
          }
        }

        // 5. Line Item Cards
        itemsIndexed(
          items = draft.items,
          key = { _, item -> item.localId },
        ) { index, item ->
          val calculated = calculations.lineItems.getOrNull(index)
          LineItemCard(
            siNo = index + 1,
            item = item,
            calculated = calculated,
            canDelete = draft.items.size > 1,
            onUpdate = { transform -> onUpdateItem(item.localId, transform) },
            onDelete = { onRemoveItem(item.localId) },
          )
        }

        // Quick Add Item Footer Button
        item(key = "add_item_footer") {
          FilledTonalButton(
            onClick = onAddItem,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_item_button"),
          ) {
            Icon(
              imageVector = Icons.Default.Add,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.action_add_item))
          }
        }

        // 6. Live Calculations & Amount in Words Summary + Generate CTA
        item(key = "totals_summary") {
          TotalsSummaryCard(
            calculations = calculations,
            onGeneratePdf = onGeneratePdf,
          )
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
      }
    }
  }
}

@Composable
private fun SellerHeaderBanner(
  seller: SellerProfile,
  onEditClick: () -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.Top) {
        Icon(
          imageVector = Icons.Default.Business,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(top = 2.dp).size(20.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column {
          Text(
            text = seller.companyName,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "TRN: ${seller.trn}",
            style = MonoLabelStyle,
            color = MaterialTheme.colorScheme.primary,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = seller.address,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      IconButton(
        onClick = onEditClick,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("edit_seller_button"),
      ) {
        Icon(
          imageVector = Icons.Default.Edit,
          contentDescription = "Edit Seller Header in Settings",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@Composable
private fun BuyerConsigneeSection(
  draft: InvoiceDraft,
  onConsigneeChange: (String) -> Unit,
  onSameAsConsigneeToggle: (Boolean) -> Unit,
  onBuyerChange: (String) -> Unit,
  onEmirateChange: (String) -> Unit,
  onCountryChange: (String) -> Unit,
  onPlaceOfSupplyChange: (String) -> Unit,
) {
  val emirates = remember {
    listOf("Dubai", "Abu Dhabi", "Sharjah", "Ajman", "Umm Al Quwain", "Ras Al Khaimah", "Fujairah")
  }
  var emirateMenuExpanded by remember { mutableStateOf(false) }

  SectionCard(title = "Buyer & Consignee Details", icon = Icons.Default.Person) {
    InvoiceTextField(
      value = draft.consignee,
      onValueChange = onConsigneeChange,
      label = "Consignee Name & ID/Passport No.",
      placeholder = "WASIM AKRAM PP NO C6227274",
      singleLine = false,
      minLines = 2,
      maxLines = 3,
      capitalization = KeyboardCapitalization.Characters,
      testTag = "consignee_input",
    )

    Spacer(modifier = Modifier.height(6.dp))

    Row(
      modifier =
        Modifier.fillMaxWidth()
          .minimumInteractiveComponentSize()
          .clickable { onSameAsConsigneeToggle(!draft.sameAsConsignee) }
          .padding(vertical = 2.dp)
          .testTag("same_as_consignee_row"),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Checkbox(
        checked = draft.sameAsConsignee,
        onCheckedChange = onSameAsConsigneeToggle,
        modifier = Modifier.testTag("same_as_consignee_checkbox"),
      )
      Spacer(modifier = Modifier.width(4.dp))
      Text(
        text = "Same as Consignee",
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
      )
    }

    Spacer(modifier = Modifier.height(6.dp))

    InvoiceTextField(
      value = if (draft.sameAsConsignee) draft.consignee else draft.buyer,
      onValueChange = onBuyerChange,
      label = "Buyer Name & ID/Passport No.",
      placeholder = "WASIM AKRAM PP NO C6227274",
      singleLine = false,
      minLines = 2,
      maxLines = 3,
      enabled = !draft.sameAsConsignee,
      capitalization = KeyboardCapitalization.Characters,
      testTag = "buyer_input",
    )

    Spacer(modifier = Modifier.height(10.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(modifier = Modifier.weight(1f)) {
        InvoiceTextField(
          value = draft.emirate,
          onValueChange = onEmirateChange,
          label = "Emirate",
          placeholder = "Dubai",
          testTag = "emirate_input",
          trailingIcon = {
            IconButton(onClick = { emirateMenuExpanded = true }) {
              Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = "Select Emirate",
              )
            }
          },
        )
        DropdownMenu(
          expanded = emirateMenuExpanded,
          onDismissRequest = { emirateMenuExpanded = false },
        ) {
          emirates.forEach { emirate ->
            DropdownMenuItem(
              text = { Text(emirate) },
              onClick = {
                onEmirateChange(emirate)
                emirateMenuExpanded = false
              },
            )
          }
        }
      }

      InvoiceTextField(
        value = draft.country,
        onValueChange = onCountryChange,
        label = "Country",
        placeholder = "UAE",
        modifier = Modifier.weight(0.75f),
        testTag = "country_input",
      )
    }

    Spacer(modifier = Modifier.height(10.dp))

    InvoiceTextField(
      value = draft.placeOfSupply,
      onValueChange = onPlaceOfSupplyChange,
      label = "Place of Supply",
      placeholder = "UAE, Dubai",
      testTag = "place_of_supply_input",
    )
  }
}

@Composable
private fun InvoiceMetadataSection(
  draft: InvoiceDraft,
  showDispatchDetails: Boolean,
  onToggleDispatchDetails: () -> Unit,
  onInvoiceNoChange: (String) -> Unit,
  onDatedChange: (String) -> Unit,
  onDeliveryNoteChange: (String) -> Unit,
  onPaymentTermsChange: (String) -> Unit,
  onSuppliersRefChange: (String) -> Unit,
  onOtherReferencesChange: (String) -> Unit,
  onBuyersOrderNoChange: (String) -> Unit,
  onBuyersOrderDateChange: (String) -> Unit,
  onDespatchDocNoChange: (String) -> Unit,
  onDeliveryNoteDateChange: (String) -> Unit,
  onDespatchedThroughChange: (String) -> Unit,
  onDestinationChange: (String) -> Unit,
  onTermsOfDeliveryChange: (String) -> Unit,
) {
  SectionCard(title = "Invoice Metadata", icon = Icons.Default.Description) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      InvoiceTextField(
        value = draft.invoiceNo,
        onValueChange = onInvoiceNoChange,
        label = "Invoice No.",
        placeholder = "48902041",
        keyboardType = KeyboardType.Number,
        textStyle = MonoLabelStyle.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize),
        modifier = Modifier.weight(1f),
        testTag = "invoice_no_input",
      )

      InvoiceDateField(
        value = draft.dated,
        onValueChange = onDatedChange,
        label = "Dated",
        placeholder = "27-Nov-26",
        modifier = Modifier.weight(1f),
        testTag = "invoice_dated_input",
      )
    }

    Spacer(modifier = Modifier.height(10.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      InvoiceTextField(
        value = draft.suppliersRef,
        onValueChange = onSuppliersRefChange,
        label = "Supplier's Ref.",
        placeholder = "4894 dt. 27-Nov-26",
        modifier = Modifier.weight(1f),
        testTag = "suppliers_ref_input",
      )
      InvoiceTextField(
        value = draft.paymentTerms,
        onValueChange = onPaymentTermsChange,
        label = "Mode/Terms of Payment",
        placeholder = "Cash / Bank",
        modifier = Modifier.weight(1f),
        testTag = "payment_terms_input",
      )
    }

    Spacer(modifier = Modifier.height(10.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      InvoiceTextField(
        value = draft.deliveryNote,
        onValueChange = onDeliveryNoteChange,
        label = "Delivery Note",
        modifier = Modifier.weight(1f),
        testTag = "delivery_note_input",
      )
      InvoiceTextField(
        value = draft.otherReferences,
        onValueChange = onOtherReferencesChange,
        label = "Other Reference(s)",
        modifier = Modifier.weight(1f),
        testTag = "other_references_input",
      )
    }

    Spacer(modifier = Modifier.height(10.dp))

    Surface(
      onClick = onToggleDispatchDetails,
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
      modifier = Modifier.fillMaxWidth().testTag("toggle_dispatch_details"),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Order, Despatch & Delivery Terms (Optional)",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Icon(
          imageVector =
            if (showDispatchDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
          contentDescription = if (showDispatchDetails) "Collapse" else "Expand",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    AnimatedVisibility(visible = showDispatchDetails) {
      Column(modifier = Modifier.padding(top = 12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          InvoiceTextField(
            value = draft.buyersOrderNo,
            onValueChange = onBuyersOrderNoChange,
            label = "Buyer's Order No.",
            modifier = Modifier.weight(1f),
            testTag = "buyers_order_no_input",
          )
          InvoiceDateField(
            value = draft.buyersOrderDate,
            onValueChange = onBuyersOrderDateChange,
            label = "Order Dated",
            modifier = Modifier.weight(1f),
            testTag = "buyers_order_date_input",
          )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          InvoiceTextField(
            value = draft.despatchDocNo,
            onValueChange = onDespatchDocNoChange,
            label = "Despatch Doc No.",
            modifier = Modifier.weight(1f),
            testTag = "despatch_doc_no_input",
          )
          InvoiceDateField(
            value = draft.deliveryNoteDate,
            onValueChange = onDeliveryNoteDateChange,
            label = "Delivery Note Date",
            modifier = Modifier.weight(1f),
            testTag = "delivery_note_date_input",
          )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          InvoiceTextField(
            value = draft.despatchedThrough,
            onValueChange = onDespatchedThroughChange,
            label = "Despatched through",
            modifier = Modifier.weight(1f),
            testTag = "despatched_through_input",
          )
          InvoiceTextField(
            value = draft.destination,
            onValueChange = onDestinationChange,
            label = "Destination",
            modifier = Modifier.weight(1f),
            testTag = "destination_input",
          )
        }

        Spacer(modifier = Modifier.height(10.dp))

        InvoiceTextField(
          value = draft.termsOfDelivery,
          onValueChange = onTermsOfDeliveryChange,
          label = "Terms of Delivery",
          singleLine = false,
          minLines = 1,
          maxLines = 3,
          testTag = "terms_of_delivery_input",
        )
      }
    }
  }
}

@Composable
private fun LineItemCard(
  siNo: Int,
  item: InvoiceItemDraft,
  calculated: CalculatedLineItem?,
  canDelete: Boolean,
  onUpdate: ((InvoiceItemDraft) -> InvoiceItemDraft) -> Unit,
  onDelete: () -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth().testTag("line_item_card_$siNo"),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    tonalElevation = 1.dp,
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Surface(
            color = MaterialTheme.colorScheme.primary,
            shape = MaterialTheme.shapes.small,
          ) {
            Text(
              text = "SI #$siNo",
              style = MonoLabelStyle,
              color = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = "AED ${calculated?.formattedAmount ?: "0.00"}",
            style = MonoAmountStyle,
            color = MaterialTheme.colorScheme.primary,
          )
        }

        IconButton(
          onClick = onDelete,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("delete_item_$siNo"),
        ) {
          Icon(
            imageVector = Icons.Default.DeleteOutline,
            contentDescription = if (canDelete) "Remove item $siNo" else "Clear item $siNo",
            tint = MaterialTheme.colorScheme.error,
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      InvoiceTextField(
        value = item.description,
        onValueChange = { text -> onUpdate { it.copy(description = text) } },
        label = "Description of Goods",
        placeholder = "Apple iPhone 18 Pro (256 GB)",
        singleLine = false,
        minLines = 1,
        maxLines = 3,
        testTag = "item_description_$siNo",
      )

      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        InvoiceTextField(
          value = item.packages,
          onValueChange = { text -> onUpdate { it.copy(packages = text) } },
          label = "No. & Kind of Pkgs.",
          placeholder = "Optional",
          modifier = Modifier.weight(1.2f),
          testTag = "item_packages_$siNo",
        )
        UnitSelectorField(
          value = item.unit,
          onValueChange = { text -> onUpdate { it.copy(unit = text) } },
          modifier = Modifier.weight(1f),
          testTag = "item_unit_$siNo",
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        InvoiceTextField(
          value = item.quantityText,
          onValueChange = { text -> onUpdate { it.copy(quantityText = text) } },
          label = "Quantity",
          placeholder = "14",
          keyboardType = KeyboardType.Decimal,
          textStyle = MonoLabelStyle.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize),
          modifier = Modifier.weight(1f),
          testTag = "item_qty_$siNo",
        )
        InvoiceTextField(
          value = item.rateText,
          onValueChange = { text -> onUpdate { it.copy(rateText = text) } },
          label = "Rate",
          placeholder = "4200.00",
          keyboardType = KeyboardType.Decimal,
          textStyle = MonoLabelStyle.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize),
          modifier = Modifier.weight(1.2f),
          testTag = "item_rate_$siNo",
        )
        InvoiceTextField(
          value = item.vatPercentText,
          onValueChange = { text -> onUpdate { it.copy(vatPercentText = text) } },
          label = "VAT %",
          placeholder = "5",
          keyboardType = KeyboardType.Decimal,
          textStyle = MonoLabelStyle.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize),
          modifier = Modifier.weight(0.8f),
          testTag = "item_vat_$siNo",
        )
      }
    }
  }
}

@Composable
private fun TotalsSummaryCard(
  calculations: InvoiceCalculations,
  onGeneratePdf: () -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
    tonalElevation = 2.dp,
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Default.ReceiptLong,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Invoice Summary",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      SummaryLineRow("Total Quantity", calculations.totalQuantityDisplay)
      Spacer(modifier = Modifier.height(6.dp))
      SummaryLineRow("Subtotal (Assessable Value)", "AED ${calculations.formattedSubtotal}")
      Spacer(modifier = Modifier.height(6.dp))
      SummaryLineRow(
        "VAT (${calculations.primaryVatPercentDisplay})",
        "AED ${calculations.formattedVatTotal}",
      )

      HorizontalDivider(
        modifier = Modifier.padding(vertical = 10.dp),
        color = MaterialTheme.colorScheme.outlineVariant,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Grand Total",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = calculations.formattedGrandTotalWithCurrency,
          style = MonoAmountStyle.copy(fontSize = MaterialTheme.typography.titleLarge.fontSize),
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.testTag("grand_total_text"),
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp)) {
          Text(
            text = "Amount Chargeable (in words)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(3.dp))
          Text(
            text = calculations.amountInWords,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("amount_in_words_text"),
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      Button(
        onClick = onGeneratePdf,
        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("generate_pdf_button"),
        shape = MaterialTheme.shapes.medium,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
      ) {
        Icon(
          imageVector = Icons.Default.PictureAsPdf,
          contentDescription = null,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = stringResource(R.string.action_generate_pdf),
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }
}

@Composable
private fun SummaryLineRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MonoLabelStyle,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}
