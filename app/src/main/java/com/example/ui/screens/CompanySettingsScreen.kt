package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.SellerProfile
import com.example.ui.components.InvoiceTextField
import com.example.ui.components.SectionCard
import com.example.ui.theme.MonoLabelStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompanySettingsScreen(
  sellerProfile: SellerProfile,
  nextInvoiceNumber: Long,
  onSaveSettings: (SellerProfile, Long) -> Unit,
  onRestoreDefaults: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var companyName by remember(sellerProfile) { mutableStateOf(sellerProfile.companyName) }
  var address by remember(sellerProfile) { mutableStateOf(sellerProfile.address) }
  var trn by remember(sellerProfile) { mutableStateOf(sellerProfile.trn) }
  var email by remember(sellerProfile) { mutableStateOf(sellerProfile.email) }
  var nextInvText by remember(nextInvoiceNumber) { mutableStateOf(nextInvoiceNumber.toString()) }

  LaunchedEffect(sellerProfile, nextInvoiceNumber) {
    companyName = sellerProfile.companyName
    address = sellerProfile.address
    trn = sellerProfile.trn
    email = sellerProfile.email
    nextInvText = nextInvoiceNumber.toString()
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = stringResource(R.string.title_settings),
              style = MaterialTheme.typography.titleLarge,
            )
            Text(
              text = "Fixed Seller Header & Invoice Numbering",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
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
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        item {
          SectionCard(title = "Seller / Company Header", icon = Icons.Default.Business) {
            InvoiceTextField(
              value = companyName,
              onValueChange = { companyName = it },
              label = "Company Name",
              placeholder = SellerProfile.DEFAULT_COMPANY_NAME,
              testTag = "settings_company_name",
            )
            Spacer(modifier = Modifier.height(10.dp))
            InvoiceTextField(
              value = address,
              onValueChange = { address = it },
              label = "Address",
              placeholder = SellerProfile.DEFAULT_ADDRESS,
              singleLine = false,
              minLines = 2,
              maxLines = 4,
              testTag = "settings_address",
            )
            Spacer(modifier = Modifier.height(10.dp))
            InvoiceTextField(
              value = trn,
              onValueChange = { trn = it },
              label = "TRN (Tax Registration Number)",
              placeholder = SellerProfile.DEFAULT_TRN,
              keyboardType = KeyboardType.Number,
              textStyle = MonoLabelStyle.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize),
              testTag = "settings_trn",
            )
            Spacer(modifier = Modifier.height(10.dp))
            InvoiceTextField(
              value = email,
              onValueChange = { email = it },
              label = "E-Mail",
              placeholder = SellerProfile.DEFAULT_EMAIL,
              keyboardType = KeyboardType.Email,
              capitalization = KeyboardCapitalization.None,
              testTag = "settings_email",
            )
          }
        }

        item {
          SectionCard(title = "Invoice Numbering", icon = Icons.Default.Numbers) {
            InvoiceTextField(
              value = nextInvText,
              onValueChange = { nextInvText = it },
              label = "Next Auto-Increment Invoice No.",
              placeholder = SellerProfile.DEFAULT_NEXT_INVOICE_NO.toString(),
              keyboardType = KeyboardType.Number,
              textStyle = MonoLabelStyle.copy(fontSize = MaterialTheme.typography.bodyLarge.fontSize),
              testTag = "settings_next_invoice_no",
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "Automatically increments by +1 each time a new invoice is saved to history.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        item {
          Button(
            onClick = {
              val parsedNext =
                nextInvText.trim().toLongOrNull() ?: SellerProfile.DEFAULT_NEXT_INVOICE_NO
              onSaveSettings(
                SellerProfile(
                  companyName = companyName,
                  address = address,
                  trn = trn,
                  email = email,
                ),
                parsedNext,
              )
            },
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("settings_save_button"),
          ) {
            Icon(
              imageVector = Icons.Default.Save,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Save Company Settings")
          }
        }

        item {
          OutlinedButton(
            onClick = onRestoreDefaults,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_restore_button"),
          ) {
            Icon(
              imageVector = Icons.Default.Restore,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Restore Default Company Details")
          }
        }
      }
    }
  }
}
