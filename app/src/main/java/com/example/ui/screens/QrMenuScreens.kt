package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.model.DiningTableEntity
import com.example.data.model.MenuItemEntity
import com.example.data.model.OrderEntity
import com.example.data.model.OrderType
import com.example.data.repository.CartItemInput
import com.example.ui.ElvoraUiState
import com.example.ui.ElvoraViewModel
import com.example.ui.components.ElvoraEmptyState
import com.example.ui.components.ElvoraLiveOrderNotificationBanner
import com.example.ui.components.ElvoraLogoMark
import com.example.ui.components.StatusPill
import com.example.ui.components.VegIndicator
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.ElvoraExporter
import com.example.util.ElvoraFormat
import com.example.util.ElvoraQrGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QrStudioScreen(
  state: ElvoraUiState,
  viewModel: ElvoraViewModel,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val restaurant = state.restaurant ?: return
  val branch = state.activeBranch ?: return
  var editingTable by remember { mutableStateOf<DiningTableEntity?>(null) }
  var bigQrTable by remember { mutableStateOf<DiningTableEntity?>(null) }
  var isExporting by remember { mutableStateOf(false) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text("ELVORA Digital QR Studio", style = MaterialTheme.typography.headlineMedium)
        Text(
          "Unique scannable table QR codes • Custom colors & bulk print",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedButton(
          onClick = { viewModel.openQrScanner() },
          modifier = Modifier.testTag("qr_studio_scan_button"),
        ) {
          Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Scan QR")
        }
        OutlinedButton(
          enabled = !isExporting && state.tables.isNotEmpty(),
          onClick = {
            isExporting = true
            scope.launch {
              val result = withContext(Dispatchers.IO) {
                runCatching {
                  ElvoraExporter.generateBulkTableQrPdf(context, restaurant, branch.id, state.tables)
                }
              }
              isExporting = false
              result.onSuccess { pdf ->
                ElvoraExporter.shareFile(context, pdf, "application/pdf", "Export All Table QRs")
                  .onFailure { viewModel.showBanner(it.message ?: "Unable to share QR PDF.") }
              }.onFailure {
                viewModel.showBanner(it.message ?: "Failed to generate QR PDF.")
              }
            }
          },
          modifier = Modifier.testTag("qr_bulk_download_button"),
        ) {
          Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Bulk PDF")
        }
        Button(
          enabled = !isExporting && state.tables.isNotEmpty(),
          onClick = {
            isExporting = true
            scope.launch {
              val result = withContext(Dispatchers.IO) {
                runCatching {
                  ElvoraExporter.generateBulkTableQrPdf(context, restaurant, branch.id, state.tables)
                }
              }
              isExporting = false
              result.onSuccess { pdf ->
                ElvoraExporter.printPdfFile(context, pdf, "ELVORA Bulk Table QRs")
                  .onFailure { viewModel.showBanner(it.message ?: "Print service unavailable.") }
              }.onFailure {
                viewModel.showBanner(it.message ?: "Failed to prepare QR print job.")
              }
            }
          },
          modifier = Modifier.testTag("qr_bulk_print_button"),
        ) {
          Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Print All")
        }
      }
    }

    LazyVerticalGrid(
      columns = GridCells.Adaptive(minSize = 300.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
      horizontalArrangement = Arrangement.spacedBy(14.dp),
      contentPadding = PaddingValues(bottom = 24.dp),
      modifier = Modifier.weight(1f),
    ) {
      items(state.tables, key = { it.id }) { table ->
        val payload = remember(restaurant.id, branch.id, table.id, table.tableNumber) {
          ElvoraQrGenerator.tableQrPayload(restaurant.id, branch.id, table)
        }
        val fgInt = remember(table.qrColorHex) {
          runCatching { AndroidColor.parseColor(table.qrColorHex) }.getOrDefault(AndroidColor.parseColor("#0F172A"))
        }
        val qrBitmap by produceState<Bitmap?>(initialValue = null, payload, fgInt) {
          value = withContext(Dispatchers.Default) {
            ElvoraQrGenerator.generateQrBitmap(payload, sizePx = 720, fgColor = fgInt)
          }
        }

        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Column(modifier = Modifier.weight(1f)) {
                Text("${table.name} (${table.tableNumber})", style = MaterialTheme.typography.titleLarge)
                Text("${table.area} • ${table.capacity} seats", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              TextButton(onClick = { editingTable = table }) { Text("Customize") }
            }

            Surface(
              color = Color.White,
              shape = RoundedCornerShape(18.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
              modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 280.dp)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(18.dp))
                .clickable { bigQrTable = table }
                .testTag("qr_box_${table.id}"),
            ) {
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .padding(14.dp),
                contentAlignment = Alignment.Center,
              ) {
                val bmp = qrBitmap
                if (bmp != null) {
                  Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "QR Code for ${table.name}. Tap for big QR.",
                    modifier = Modifier.fillMaxSize(),
                  )
                } else {
                  CircularProgressIndicator(modifier = Modifier.size(32.dp), strokeWidth = 3.dp)
                }
              }
            }

            Text(
              text = table.qrTagline,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = payload,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              OutlinedButton(
                onClick = { bigQrTable = table },
                modifier = Modifier.testTag("big_qr_button_${table.id}"),
              ) {
                Icon(Icons.Default.ZoomIn, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Big QR")
              }
              OutlinedButton(
                enabled = qrBitmap != null && !isExporting,
                onClick = {
                  val bmp = qrBitmap ?: return@OutlinedButton
                  isExporting = true
                  scope.launch {
                    val result = withContext(Dispatchers.IO) {
                      runCatching {
                        val pngFile = File(context.cacheDir, "QR_${table.tableNumber}.png")
                        FileOutputStream(pngFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                        pngFile
                      }
                    }
                    isExporting = false
                    result.onSuccess { png ->
                      ElvoraExporter.shareFile(context, png, "image/png", "Share QR ${table.name}")
                        .onFailure { viewModel.showBanner(it.message ?: "Unable to share PNG.") }
                    }.onFailure {
                      viewModel.showBanner(it.message ?: "Failed to export PNG.")
                    }
                  }
                },
              ) {
                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("PNG")
              }
              OutlinedButton(
                enabled = !isExporting,
                onClick = {
                  isExporting = true
                  scope.launch {
                    val result = withContext(Dispatchers.IO) {
                      runCatching {
                        ElvoraExporter.generateBulkTableQrPdf(context, restaurant, branch.id, listOf(table))
                      }
                    }
                    isExporting = false
                    result.onSuccess { pdf ->
                      ElvoraExporter.printPdfFile(context, pdf, "ELVORA QR ${table.name}")
                        .onFailure { viewModel.showBanner(it.message ?: "Print service unavailable.") }
                    }.onFailure {
                      viewModel.showBanner(it.message ?: "Failed to prepare QR print.")
                    }
                  }
                },
              ) {
                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Print")
              }
              OutlinedButton(
                onClick = {
                  runCatching {
                    val launchIntent = Intent(Intent.ACTION_VIEW, Uri.parse(payload)).apply {
                      setPackage(context.packageName)
                    }
                    context.startActivity(launchIntent)
                  }.onFailure {
                    viewModel.handleScannedQrPayload(payload)
                  }
                },
              ) {
                Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Launch QR")
              }
              Button(onClick = { viewModel.openCustomerQrMenu(table) }) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Open Menu")
              }
            }
          }
        }
      }
    }
  }

  bigQrTable?.let { table ->
    val payload = remember(restaurant.id, branch.id, table.id, table.tableNumber) {
      ElvoraQrGenerator.tableQrPayload(restaurant.id, branch.id, table)
    }
    val fgInt = remember(table.qrColorHex) {
      runCatching { AndroidColor.parseColor(table.qrColorHex) }.getOrDefault(AndroidColor.parseColor("#0F172A"))
    }
    val bigBitmap by produceState<Bitmap?>(initialValue = null, payload, fgInt) {
      value = withContext(Dispatchers.Default) {
        ElvoraQrGenerator.generateQrBitmap(payload, sizePx = 1024, fgColor = fgInt)
      }
    }
    Dialog(
      onDismissRequest = { bigQrTable = null },
      properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp)
          .widthIn(max = 480.dp)
          .testTag("big_qr_dialog"),
      ) {
        Column(
          modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                restaurant.name,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                "${table.name} (${table.tableNumber})",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                "${branch.name} • ${table.area} • ${table.capacity} seats",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(
              onClick = { bigQrTable = null },
              modifier = Modifier.testTag("big_qr_close_button"),
            ) {
              Icon(Icons.Default.Close, contentDescription = "Close Big QR preview")
            }
          }

          BoxWithConstraints(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
          ) {
            val qrDisplaySize = if (maxWidth < 360.dp) maxWidth else 360.dp
            Surface(
              color = Color.White,
              shape = RoundedCornerShape(22.dp),
              border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
              modifier = Modifier.size(qrDisplaySize),
            ) {
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .padding(18.dp),
                contentAlignment = Alignment.Center,
              ) {
                val bmp = bigBitmap
                if (bmp != null) {
                  Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Large scannable QR Code for ${table.name}",
                    modifier = Modifier.fillMaxSize(),
                  )
                } else {
                  CircularProgressIndicator(modifier = Modifier.size(40.dp), strokeWidth = 3.dp)
                }
              }
            }
          }

          Text(
            text = table.qrTagline,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
          )
          Text(
            text = payload,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            OutlinedButton(
              enabled = bigBitmap != null && !isExporting,
              onClick = {
                val bmp = bigBitmap ?: return@OutlinedButton
                isExporting = true
                scope.launch {
                  val result = withContext(Dispatchers.IO) {
                    runCatching {
                      val pngFile = File(context.cacheDir, "QR_${table.tableNumber}_HD.png")
                      FileOutputStream(pngFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                      pngFile
                    }
                  }
                  isExporting = false
                  result.onSuccess { png ->
                    ElvoraExporter.shareFile(context, png, "image/png", "Share HD QR ${table.name}")
                      .onFailure { viewModel.showBanner(it.message ?: "Unable to share PNG.") }
                  }.onFailure {
                    viewModel.showBanner(it.message ?: "Failed to export PNG.")
                  }
                }
              },
            ) {
              Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Share HD PNG")
            }
            OutlinedButton(
              enabled = !isExporting,
              onClick = {
                isExporting = true
                scope.launch {
                  val result = withContext(Dispatchers.IO) {
                    runCatching {
                      ElvoraExporter.generateBulkTableQrPdf(context, restaurant, branch.id, listOf(table))
                    }
                  }
                  isExporting = false
                  result.onSuccess { pdf ->
                    ElvoraExporter.printPdfFile(context, pdf, "ELVORA Standee QR ${table.name}")
                      .onFailure { viewModel.showBanner(it.message ?: "Print service unavailable.") }
                  }.onFailure {
                    viewModel.showBanner(it.message ?: "Failed to prepare QR print.")
                  }
                }
              },
            ) {
              Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Print Standee")
            }
            Button(
              onClick = {
                bigQrTable = null
                viewModel.openCustomerQrMenu(table)
              },
            ) {
              Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Open Menu")
            }
          }
        }
      }
    }
  }

  editingTable?.let { table ->
    var tagline by remember(table.id) { mutableStateOf(table.qrTagline) }
    var colorHex by remember(table.id) { mutableStateOf(table.qrColorHex) }
    AlertDialog(
      onDismissRequest = { editingTable = null },
      title = { Text("Customize QR • ${table.name}") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = tagline,
            onValueChange = { tagline = it },
            label = { Text("Standee Tagline") },
            modifier = Modifier.fillMaxWidth(),
          )
          Text("QR Ink Color", style = MaterialTheme.typography.labelLarge)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
              "Obsidian" to "#0F172A",
              "Amber" to "#B45309",
              "Emerald" to "#047857",
              "Royal Indigo" to "#312E81",
            ).forEach { (label, hex) ->
              FilterChip(
                selected = colorHex.equals(hex, ignoreCase = true),
                onClick = { colorHex = hex },
                label = { Text(label) },
              )
            }
          }
        }
      },
      confirmButton = {
        Button(onClick = {
          viewModel.saveTable(table.copy(qrTagline = tagline, qrColorHex = colorHex))
          editingTable = null
        }) { Text("Save QR Style") }
      },
      dismissButton = {
        TextButton(onClick = { editingTable = null }) { Text("Cancel") }
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomerQrMenuScreen(
  table: DiningTableEntity,
  state: ElvoraUiState,
  viewModel: ElvoraViewModel,
  onExit: () -> Unit,
) {
  BackHandler { onExit() }

  val context = LocalContext.current
  val notifPermissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission(),
  ) { }
  LaunchedEffect(Unit) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
      if (!granted) {
        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      }
    }
  }

  val currency = state.restaurant?.currency ?: "NPR"
  var selectedTableId by remember(table.id) { mutableStateOf(table.id) }
  val selectedTable = remember(state.tables, selectedTableId, table) {
    state.tables.firstOrNull { it.id == selectedTableId }
      ?: state.tables.firstOrNull { it.tableNumber.equals(table.tableNumber, ignoreCase = true) }
      ?: table
  }
  var searchQuery by remember { mutableStateOf("") }
  var selectedCategoryId by remember { mutableStateOf<String?>(null) }
  var vegOnly by remember { mutableStateOf(false) }
  var orderChannel by remember { mutableStateOf(OrderType.QR_DINE_IN) }
  var customerName by remember { mutableStateOf("") }
  var customerPhone by remember { mutableStateOf("") }
  var specialNotes by remember { mutableStateOf("") }
  var customizingDish by remember { mutableStateOf<MenuItemEntity?>(null) }
  var showCartDialog by remember { mutableStateOf(false) }
  var trackedOrderId by remember { mutableStateOf<String?>(null) }

  val cart = remember { mutableStateListOf<CartItemInput>() }
  val trackedOrder: OrderEntity? = remember(state.orders, trackedOrderId) {
    state.orders.firstOrNull { it.id == trackedOrderId }
  }

  val filteredMenu = remember(state.menuItems, searchQuery, selectedCategoryId, vegOnly) {
    state.menuItems.filter { item ->
      (selectedCategoryId == null || item.categoryId == selectedCategoryId) &&
        (!vegOnly || item.isVeg) &&
        (searchQuery.isBlank() || item.name.contains(searchQuery, ignoreCase = true) || item.description.contains(searchQuery, ignoreCase = true))
    }
  }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        modifier = Modifier.statusBarsPadding(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(onClick = onExit) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Staff Portal")
            }
            ElvoraLogoMark(iconSize = 30.dp)
          }
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusPill(
              text = "${selectedTable.name} (${selectedTable.tableNumber})",
              color = MaterialTheme.colorScheme.primary,
            )
            IconButton(
              onClick = { viewModel.openQrScanner() },
              modifier = Modifier.testTag("customer_menu_scan_qr_button"),
            ) {
              Icon(
                Icons.Default.QrCodeScanner,
                contentDescription = "Scan Another Table QR",
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }
    },
    bottomBar = {
      if (cart.isNotEmpty()) {
        val total = cart.sumOf { it.effectiveUnitPrice * it.quantity }
        Surface(
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 8.dp,
          modifier = Modifier.navigationBarsPadding(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text("${cart.sumOf { it.quantity }} Items in Basket", style = MaterialTheme.typography.titleMedium)
              Text(
                ElvoraFormat.money(total, currency),
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Button(
              onClick = { showCartDialog = true },
              modifier = Modifier.testTag("qr_menu_review_cart"),
            ) {
              Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Review & Order")
            }
          }
        }
      }
    },
  ) { padding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(padding),
    ) {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Restaurant Header Card & Table Selector
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                state.restaurant?.logoUri?.let { uri ->
                  AsyncImage(
                    model = uri,
                    contentDescription = "${state.restaurant.name} Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)),
                  )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                  Text(state.restaurant?.name ?: "ELVORA Restaurant", style = MaterialTheme.typography.headlineLarge)
                  Text(
                    "${state.activeBranch?.name ?: ""} • ${selectedTable.name} (${selectedTable.tableNumber})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  StatusPill(
                    text = "⚡ Offline-Ready • Local Storage Active",
                    color = MaterialTheme.colorScheme.secondary,
                  )
                }
              }
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                  selected = orderChannel == OrderType.QR_DINE_IN,
                  onClick = { orderChannel = OrderType.QR_DINE_IN },
                  label = { Text("Dine-In (${selectedTable.tableNumber})") },
                )
                FilterChip(
                  selected = orderChannel == OrderType.ONLINE,
                  onClick = { orderChannel = OrderType.ONLINE },
                  label = { Text("Online / Pickup") },
                )
              }
              if (state.tables.isNotEmpty() && orderChannel == OrderType.QR_DINE_IN) {
                Text("Confirm Table Number", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  items(state.tables, key = { it.id }) { tbl ->
                    FilterChip(
                      selected = selectedTable.id == tbl.id,
                      onClick = { selectedTableId = tbl.id },
                      label = { Text("${tbl.tableNumber} • ${tbl.name}") },
                    )
                  }
                }
              }
            }
          }
        }

        // Live Customer Order Confirmation & Status Tracker
        trackedOrder?.let { ord ->
          item {
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
              border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary),
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Icon(Icons.Default.CheckCircle, contentDescription = "Confirmed", tint = MaterialTheme.colorScheme.secondary)
                  Text("Order ${ord.orderNumber} Confirmed!", style = MaterialTheme.typography.titleLarge)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  StatusPill("Customer: ${ord.customerName}", MaterialTheme.colorScheme.primary)
                  StatusPill("Table: ${ord.tableName ?: ord.orderType}", MaterialTheme.colorScheme.secondary)
                }
                Text(
                  "Live Status: ${ord.status} • Total ${ElvoraFormat.money(ord.totalNpr, currency)}",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.primary,
                )
                Text(
                  "Notification sent with your name & table number. Synced directly with the ELVORA Kitchen Display.",
                  style = MaterialTheme.typography.bodyMedium,
                )
              }
            }
          }
        }

      // Search & Filters
      item {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search dishes, momos, coffee...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          FilterChip(selected = vegOnly, onClick = { vegOnly = !vegOnly }, label = { Text("Veg") })
        }
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          item {
            FilterChip(selected = selectedCategoryId == null, onClick = { selectedCategoryId = null }, label = { Text("All") })
          }
          items(state.categories, key = { it.id }) { cat ->
            FilterChip(selected = selectedCategoryId == cat.id, onClick = { selectedCategoryId = cat.id }, label = { Text(cat.name) })
          }
        }
      }

      // Menu Items
      if (filteredMenu.isEmpty()) {
        item {
          ElvoraEmptyState(
            icon = Icons.Default.RestaurantMenu,
            title = "No matching dishes",
            subtitle = "Try clearing your search or Veg filter to browse the full menu.",
          )
        }
      }
      items(filteredMenu, key = { it.id }) { dish ->
        val netPrice = dish.priceNpr * (1.0 - dish.discountPercent / 100.0)
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (dish.customImageUri != null) {
              AsyncImage(
                model = dish.customImageUri,
                contentDescription = dish.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(84.dp).clip(RoundedCornerShape(12.dp)),
              )
            } else {
              Image(
                painter = painterResource(id = ElvoraFormat.dishDrawableForKey(dish.imageKey)),
                contentDescription = dish.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(84.dp).clip(RoundedCornerShape(12.dp)),
              )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                VegIndicator(dish.isVeg)
                Text(dish.name, style = MaterialTheme.typography.titleMedium)
              }
              Text(
                dish.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  ElvoraFormat.money(netPrice, currency),
                  style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                  color = MaterialTheme.colorScheme.primary,
                )
                if (dish.available) {
                  Button(onClick = { customizingDish = dish }) {
                    Text("Add")
                  }
                } else {
                  StatusPill("Sold Out", MaterialTheme.colorScheme.error)
                }
              }
            }
          }
        }
      }
      }
      ElvoraLiveOrderNotificationBanner(
        alert = state.liveOrderAlert,
        onDismiss = { viewModel.dismissLiveOrderAlert() },
        modifier = Modifier.align(Alignment.TopCenter),
      )
    }
  }

  customizingDish?.let { dish ->
    DishCustomizationDialog(
      dish = dish,
      currency = currency,
      onDismiss = { customizingDish = null },
      onAdd = { input ->
        cart.add(input)
        customizingDish = null
      },
    )
  }

  if (showCartDialog) {
    AlertDialog(
      onDismissRequest = { showCartDialog = false },
      title = { Text("Confirm Order • ${selectedTable.name} (${selectedTable.tableNumber})") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          StatusPill(
            text = if (orderChannel == OrderType.QR_DINE_IN) "Table: ${selectedTable.name} (${selectedTable.tableNumber})" else "Online / Pickup Order",
            color = MaterialTheme.colorScheme.primary,
          )
          cart.forEachIndexed { idx, line ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Text("${line.quantity}x ${line.menuItem.name}", modifier = Modifier.weight(1f))
              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                  if (line.quantity > 1) cart[idx] = line.copy(quantity = line.quantity - 1)
                  else cart.removeAt(idx)
                }) { Icon(Icons.Default.Remove, contentDescription = "Minus") }
                IconButton(onClick = { cart[idx] = line.copy(quantity = line.quantity + 1) }) {
                  Icon(Icons.Default.Add, contentDescription = "Plus")
                }
              }
            }
          }
          HorizontalDivider()
          OutlinedTextField(
            value = customerName,
            onValueChange = { customerName = it },
            label = { Text("Customer Name") },
            placeholder = { Text("e.g. Aayush") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("qr_customer_name_input"),
          )
          OutlinedTextField(
            value = customerPhone,
            onValueChange = { customerPhone = it },
            label = { Text("Phone Number (Optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = specialNotes,
            onValueChange = { specialNotes = it },
            label = { Text("Kitchen Instructions") },
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          enabled = cart.isNotEmpty(),
          onClick = {
            showCartDialog = false
            val targetTable = if (orderChannel == OrderType.QR_DINE_IN) selectedTable else null
            viewModel.placeOrder(
              orderType = orderChannel,
              cartItems = cart.toList(),
              table = targetTable,
              customer = null,
              guestName = customerName.trim().ifBlank { "${selectedTable.tableNumber} Guest" },
              guestPhone = customerPhone,
              deliveryAddress = "",
              discountNpr = 0.0,
              specialInstructions = specialNotes,
              onPlaced = { placed ->
                trackedOrderId = placed.id
                cart.clear()
                specialNotes = ""
              },
            )
          },
          modifier = Modifier.testTag("qr_place_order_button"),
        ) {
          Text("Place Order Now")
        }
      },
      dismissButton = {
        TextButton(onClick = { showCartDialog = false }) { Text("Back") }
      },
    )
  }
}
