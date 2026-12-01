package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.SellerProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "seller_settings")

class SettingsRepository(private val context: Context) {

  private object Keys {
    val COMPANY_NAME = stringPreferencesKey("company_name")
    val ADDRESS = stringPreferencesKey("company_address")
    val TRN = stringPreferencesKey("company_trn")
    val EMAIL = stringPreferencesKey("company_email")
    val NEXT_INVOICE_NO = longPreferencesKey("next_invoice_no")
  }

  val sellerProfileFlow: Flow<SellerProfile> =
    context.settingsDataStore.data.map { prefs ->
      SellerProfile(
        companyName = prefs[Keys.COMPANY_NAME] ?: SellerProfile.DEFAULT_COMPANY_NAME,
        address = prefs[Keys.ADDRESS] ?: SellerProfile.DEFAULT_ADDRESS,
        trn = prefs[Keys.TRN] ?: SellerProfile.DEFAULT_TRN,
        email = prefs[Keys.EMAIL] ?: SellerProfile.DEFAULT_EMAIL,
      )
    }

  val nextInvoiceNumberFlow: Flow<Long> =
    context.settingsDataStore.data.map { prefs ->
      prefs[Keys.NEXT_INVOICE_NO] ?: SellerProfile.DEFAULT_NEXT_INVOICE_NO
    }

  suspend fun saveSellerSettings(profile: SellerProfile, nextInvoiceNo: Long) {
    context.settingsDataStore.edit { prefs ->
      prefs[Keys.COMPANY_NAME] = profile.companyName.trim().ifEmpty { SellerProfile.DEFAULT_COMPANY_NAME }
      prefs[Keys.ADDRESS] = profile.address.trim().ifEmpty { SellerProfile.DEFAULT_ADDRESS }
      prefs[Keys.TRN] = profile.trn.trim().ifEmpty { SellerProfile.DEFAULT_TRN }
      prefs[Keys.EMAIL] = profile.email.trim().ifEmpty { SellerProfile.DEFAULT_EMAIL }
      prefs[Keys.NEXT_INVOICE_NO] = nextInvoiceNo.coerceAtLeast(1L)
    }
  }

  suspend fun restoreDefaults() {
    context.settingsDataStore.edit { prefs ->
      prefs[Keys.COMPANY_NAME] = SellerProfile.DEFAULT_COMPANY_NAME
      prefs[Keys.ADDRESS] = SellerProfile.DEFAULT_ADDRESS
      prefs[Keys.TRN] = SellerProfile.DEFAULT_TRN
      prefs[Keys.EMAIL] = SellerProfile.DEFAULT_EMAIL
      prefs[Keys.NEXT_INVOICE_NO] = SellerProfile.DEFAULT_NEXT_INVOICE_NO
    }
  }

  suspend fun advanceInvoiceNumberAfterSave(savedInvoiceNoText: String) {
    val parsed = savedInvoiceNoText.trim().toLongOrNull()
    context.settingsDataStore.edit { prefs ->
      val currentNext = prefs[Keys.NEXT_INVOICE_NO] ?: SellerProfile.DEFAULT_NEXT_INVOICE_NO
      if (parsed != null && parsed >= currentNext) {
        prefs[Keys.NEXT_INVOICE_NO] = parsed + 1L
      }
    }
  }
}
