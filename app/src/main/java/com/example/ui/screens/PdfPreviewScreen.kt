package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.pdf.PdfPrintShareHelper
import com.example.ui.viewmodel.PdfPreviewUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfPreviewScreen(
  previewState: PdfPreviewUiState,
  onBack: () -> Unit,
  onSaveToHistory: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler { onBack() }

  val context = LocalContext.current
  var scale by remember { mutableFloatStateOf(1f) }
  var offset by remember { mutableStateOf(Offset.Zero) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      TopAppBar(
        title = {
          val subtitle =
            when (previewState) {
              is PdfPreviewUiState.Ready ->
                "Invoice #${previewState.invoiceNo} • ${previewState.pages.size} A4 page(s)"
              else -> stringResource(R.string.title_pdf_preview)
            }
          Column {
            Text(
              text = stringResource(R.string.title_pdf_preview),
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = subtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("preview_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back",
            )
          }
        },
        actions = {
          if (scale > 1.05f) {
            IconButton(
              onClick = {
                scale = 1f
                offset = Offset.Zero
              }
            ) {
              Icon(
                imageVector = Icons.Default.ZoomOutMap,
                contentDescription = "Reset zoom",
              )
            }
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
          ),
      )
    },
    bottomBar = {
      if (previewState is PdfPreviewUiState.Ready) {
        Surface(
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 4.dp,
          shadowElevation = 8.dp,
        ) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            FilledTonalButton(
              onClick = onSaveToHistory,
              enabled = !previewState.isSavedInHistory,
              modifier = Modifier.weight(1f).height(48.dp).testTag("save_to_history_button"),
            ) {
              Icon(
                imageVector =
                  if (previewState.isSavedInHistory) Icons.Default.BookmarkAdded
                  else Icons.Default.BookmarkBorder,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text =
                  if (previewState.isSavedInHistory) stringResource(R.string.action_saved)
                  else "Save",
                maxLines = 1,
              )
            }

            OutlinedButton(
              onClick = {
                PdfPrintShareHelper.printPdf(
                  context = context,
                  pdfFile = previewState.pdfFile,
                  invoiceNo = previewState.invoiceNo,
                )
              },
              modifier = Modifier.weight(0.9f).height(48.dp).testTag("print_pdf_button"),
            ) {
              Icon(
                imageVector = Icons.Default.Print,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(text = stringResource(R.string.action_print), maxLines = 1)
            }

            Button(
              onClick = {
                PdfPrintShareHelper.sharePdf(
                  context = context,
                  pdfFile = previewState.pdfFile,
                  invoiceNo = previewState.invoiceNo,
                )
              },
              modifier = Modifier.weight(1.1f).height(48.dp).testTag("share_pdf_button"),
            ) {
              Icon(
                imageVector = Icons.Default.Share,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(text = stringResource(R.string.action_share_pdf), maxLines = 1)
            }
          }
        }
      }
    },
  ) { innerPadding ->
    Box(
      modifier =
        Modifier.fillMaxSize()
          .padding(innerPadding)
          .background(MaterialTheme.colorScheme.surfaceVariant),
      contentAlignment = Alignment.Center,
    ) {
      when (previewState) {
        PdfPreviewUiState.Idle,
        PdfPreviewUiState.Generating -> {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text = "Rendering A4 Tax Invoice PDF...",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        is PdfPreviewUiState.Error -> {
          Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = previewState.message,
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.error,
              textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(onClick = onBack) { Text("Back to Form") }
          }
        }

        is PdfPreviewUiState.Ready -> {
          Box(
            modifier =
              Modifier.fillMaxSize()
                .pointerInput(Unit) {
                  detectTapGestures(
                    onDoubleTap = {
                      if (scale > 1.2f) {
                        scale = 1f
                        offset = Offset.Zero
                      } else {
                        scale = 2f
                      }
                    }
                  )
                }
                .pointerInput(Unit) {
                  detectTransformGestures { _, pan, zoom, _ ->
                    val newScale = (scale * zoom).coerceIn(1f, 3.5f)
                    scale = newScale
                    offset =
                      if (newScale > 1.02f) {
                        Offset(
                          x = (offset.x + pan.x).coerceIn(-600f, 600f),
                          y = (offset.y + pan.y).coerceIn(-900f, 900f),
                        )
                      } else {
                        Offset.Zero
                      }
                  }
                },
            contentAlignment = Alignment.TopCenter,
          ) {
            LazyColumn(
              modifier =
                Modifier.widthIn(max = 680.dp)
                  .fillMaxSize()
                  .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                  },
              contentPadding = PaddingValues(16.dp),
              verticalArrangement = Arrangement.spacedBy(16.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              item {
                Text(
                  text = "Pinch or double-tap to zoom • A4 (210 × 297 mm)",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              itemsIndexed(previewState.pages) { index, bitmap ->
                Surface(
                  modifier = Modifier.fillMaxWidth().aspectRatio(595f / 842f),
                  color = Color.White,
                  shadowElevation = 6.dp,
                ) {
                  Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "A4 Tax Invoice Page ${index + 1}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}
