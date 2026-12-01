package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.util.InvoiceCalculator

@Composable
fun SectionCard(
  title: String,
  icon: ImageVector,
  modifier: Modifier = Modifier,
  trailingContent: (@Composable () -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    tonalElevation = 1.dp,
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.size(32.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(18.dp),
              )
            }
          }
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        trailingContent?.invoke()
      }
      Spacer(modifier = Modifier.height(14.dp))
      content()
    }
  }
}

@Composable
fun InvoiceTextField(
  value: String,
  onValueChange: (String) -> Unit,
  label: String,
  modifier: Modifier = Modifier,
  placeholder: String? = null,
  singleLine: Boolean = true,
  minLines: Int = 1,
  maxLines: Int = if (singleLine) 1 else 4,
  enabled: Boolean = true,
  readOnly: Boolean = false,
  keyboardType: KeyboardType = KeyboardType.Text,
  capitalization: KeyboardCapitalization = KeyboardCapitalization.Sentences,
  textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
  trailingIcon: (@Composable () -> Unit)? = null,
  testTag: String? = null,
) {
  val mod =
    if (testTag != null) modifier.fillMaxWidth().testTag(testTag) else modifier.fillMaxWidth()
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    label = { Text(text = label, style = MaterialTheme.typography.bodySmall) },
    placeholder =
      placeholder?.let {
        {
          Text(
            text = it,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
          )
        }
      },
    singleLine = singleLine,
    minLines = minLines,
    maxLines = maxLines,
    enabled = enabled,
    readOnly = readOnly,
    textStyle = textStyle,
    keyboardOptions =
      KeyboardOptions(keyboardType = keyboardType, capitalization = capitalization),
    trailingIcon = trailingIcon,
    shape = MaterialTheme.shapes.medium,
    colors =
      OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
        focusedLabelColor = MaterialTheme.colorScheme.primary,
        disabledBorderColor = MaterialTheme.colorScheme.outlineVariant,
      ),
    modifier = mod,
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceDateField(
  value: String,
  onValueChange: (String) -> Unit,
  label: String,
  modifier: Modifier = Modifier,
  placeholder: String = "dd-MMM-yy",
  testTag: String? = null,
) {
  var showPicker by remember { mutableStateOf(false) }

  InvoiceTextField(
    value = value,
    onValueChange = onValueChange,
    label = label,
    placeholder = placeholder,
    modifier = modifier,
    testTag = testTag,
    trailingIcon = {
      IconButton(onClick = { showPicker = true }) {
        Icon(
          imageVector = Icons.Default.CalendarToday,
          contentDescription = "Select $label",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
      }
    },
  )

  if (showPicker) {
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = System.currentTimeMillis())
    DatePickerDialog(
      onDismissRequest = { showPicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            datePickerState.selectedDateMillis?.let { millis ->
              onValueChange(InvoiceCalculator.formatDateMillis(millis))
            }
            showPicker = false
          }
        ) {
          Text("OK", fontWeight = FontWeight.SemiBold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showPicker = false }) { Text("Cancel") }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }
}

@Composable
fun UnitSelectorField(
  value: String,
  onValueChange: (String) -> Unit,
  modifier: Modifier = Modifier,
  testTag: String? = null,
) {
  val commonUnits = remember { listOf("pcs", "box", "ctn", "set", "kg", "unit", "lot", "nos") }
  var expanded by remember { mutableStateOf(false) }

  Box(modifier = modifier) {
    InvoiceTextField(
      value = value,
      onValueChange = onValueChange,
      label = "Unit (per)",
      placeholder = "pcs",
      capitalization = KeyboardCapitalization.None,
      testTag = testTag,
      trailingIcon = {
        IconButton(onClick = { expanded = true }) {
          Icon(
            imageVector = Icons.Default.ArrowDropDown,
            contentDescription = "Choose unit",
          )
        }
      },
    )
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
      commonUnits.forEach { unitOption ->
        DropdownMenuItem(
          text = { Text(unitOption) },
          onClick = {
            onValueChange(unitOption)
            expanded = false
          },
        )
      }
    }
  }
}
