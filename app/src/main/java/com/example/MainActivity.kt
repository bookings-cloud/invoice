package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.CompanySettingsScreen
import com.example.ui.screens.InvoiceFormScreen
import com.example.ui.screens.InvoiceHistoryScreen
import com.example.ui.screens.PdfPreviewScreen
import com.example.ui.theme.TaxInvoiceTheme
import com.example.ui.viewmodel.InvoiceViewModel

private const val ROUTE_FORM = "invoice_form"
private const val ROUTE_HISTORY = "invoice_history"
private const val ROUTE_SETTINGS = "company_settings"
private const val ROUTE_PREVIEW = "invoice_preview"

private data class NavDestinationItem(
  val route: String,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      TaxInvoiceTheme {
        TaxInvoiceApp()
      }
    }
  }
}

@Composable
fun TaxInvoiceApp(viewModel: InvoiceViewModel = viewModel()) {
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_FORM

  val sellerProfile by viewModel.sellerProfile.collectAsStateWithLifecycle()
  val nextInvoiceNumber by viewModel.nextInvoiceNumber.collectAsStateWithLifecycle()
  val draft by viewModel.draft.collectAsStateWithLifecycle()
  val calculations by viewModel.calculations.collectAsStateWithLifecycle()
  val savedInvoices by viewModel.filteredInvoices.collectAsStateWithLifecycle()
  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  val previewState by viewModel.previewState.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(Unit) {
    viewModel.uiMessages.collect { message ->
      snackbarHostState.showSnackbar(message)
    }
  }

  val navItems = remember {
    listOf(
      NavDestinationItem(
        route = ROUTE_FORM,
        labelRes = R.string.nav_create,
        selectedIcon = Icons.Filled.ReceiptLong,
        unselectedIcon = Icons.Outlined.ReceiptLong,
        testTag = "nav_create",
      ),
      NavDestinationItem(
        route = ROUTE_HISTORY,
        labelRes = R.string.nav_history,
        selectedIcon = Icons.Filled.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_history",
      ),
      NavDestinationItem(
        route = ROUTE_SETTINGS,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings",
      ),
    )
  }

  val showTopLevelNav = currentRoute != ROUTE_PREVIEW

  val navigateToTab: (String) -> Unit = { targetRoute ->
    navController.navigate(targetRoute) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavRail = maxWidth >= 600.dp

    Scaffold(
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      bottomBar = {
        if (showTopLevelNav && !useNavRail) {
          NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
            navItems.forEach { item ->
              val selected = currentRoute == item.route
              NavigationBarItem(
                selected = selected,
                onClick = { navigateToTab(item.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = stringResource(item.labelRes),
                  )
                },
                label = { Text(stringResource(item.labelRes)) },
                modifier = Modifier.testTag(item.testTag),
              )
            }
          }
        }
      },
    ) { outerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(outerPadding)) {
        if (showTopLevelNav && useNavRail) {
          NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
            navItems.forEach { item ->
              val selected = currentRoute == item.route
              NavigationRailItem(
                selected = selected,
                onClick = { navigateToTab(item.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = stringResource(item.labelRes),
                  )
                },
                label = { Text(stringResource(item.labelRes)) },
                modifier = Modifier.testTag(item.testTag),
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
          NavHost(
            navController = navController,
            startDestination = ROUTE_FORM,
          ) {
            composable(ROUTE_FORM) {
              InvoiceFormScreen(
                sellerProfile = sellerProfile,
                draft = draft,
                calculations = calculations,
                onConsigneeChange = viewModel::updateConsignee,
                onSameAsConsigneeToggle = viewModel::toggleSameAsConsignee,
                onBuyerChange = viewModel::updateBuyer,
                onEmirateChange = viewModel::updateEmirate,
                onCountryChange = viewModel::updateCountry,
                onPlaceOfSupplyChange = viewModel::updatePlaceOfSupply,
                onInvoiceNoChange = viewModel::updateInvoiceNo,
                onDatedChange = viewModel::updateDated,
                onDeliveryNoteChange = viewModel::updateDeliveryNote,
                onPaymentTermsChange = viewModel::updatePaymentTerms,
                onSuppliersRefChange = viewModel::updateSuppliersRef,
                onOtherReferencesChange = viewModel::updateOtherReferences,
                onBuyersOrderNoChange = viewModel::updateBuyersOrderNo,
                onBuyersOrderDateChange = viewModel::updateBuyersOrderDate,
                onDespatchDocNoChange = viewModel::updateDespatchDocNo,
                onDeliveryNoteDateChange = viewModel::updateDeliveryNoteDate,
                onDespatchedThroughChange = viewModel::updateDespatchedThrough,
                onDestinationChange = viewModel::updateDestination,
                onTermsOfDeliveryChange = viewModel::updateTermsOfDelivery,
                onAddItem = viewModel::addLineItem,
                onRemoveItem = viewModel::removeLineItem,
                onUpdateItem = viewModel::updateLineItem,
                onResetForm = viewModel::resetForNewInvoice,
                onOpenSettings = { navigateToTab(ROUTE_SETTINGS) },
                onGeneratePdf = {
                  viewModel.generatePdfForCurrentDraft()
                  navController.navigate(ROUTE_PREVIEW)
                },
              )
            }

            composable(ROUTE_PREVIEW) {
              PdfPreviewScreen(
                previewState = previewState,
                onBack = { navController.popBackStack() },
                onSaveToHistory = viewModel::saveCurrentPreviewToHistory,
              )
            }

            composable(ROUTE_HISTORY) {
              InvoiceHistoryScreen(
                invoices = savedInvoices,
                searchQuery = searchQuery,
                onSearchQueryChange = viewModel::updateSearchQuery,
                onViewPdf = { summary ->
                  viewModel.viewSavedInvoicePdf(summary)
                  navController.navigate(ROUTE_PREVIEW)
                },
                onEditInvoice = { summary ->
                  viewModel.loadInvoiceForEdit(summary)
                  navigateToTab(ROUTE_FORM)
                },
                onDuplicateInvoice = { summary ->
                  viewModel.duplicateInvoice(summary)
                  navigateToTab(ROUTE_FORM)
                },
                onDeleteInvoice = viewModel::deleteSavedInvoice,
                onCreateNew = {
                  viewModel.resetForNewInvoice()
                  navigateToTab(ROUTE_FORM)
                },
              )
            }

            composable(ROUTE_SETTINGS) {
              CompanySettingsScreen(
                sellerProfile = sellerProfile,
                nextInvoiceNumber = nextInvoiceNumber,
                onSaveSettings = viewModel::saveSellerSettings,
                onRestoreDefaults = viewModel::restoreDefaultSettings,
              )
            }
          }
        }
      }
    }
  }
}
