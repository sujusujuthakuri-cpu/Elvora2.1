package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalBar
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.SoupKitchen
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.KitchenStation
import com.example.data.model.OrderStatus
import com.example.ui.ElvoraUiState
import com.example.ui.ElvoraViewModel
import com.example.ui.components.ElvoraEmptyState
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.ElvoraExporter
import com.example.util.ElvoraFormat

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KitchenDisplayScreen(
  state: ElvoraUiState,
  viewModel: ElvoraViewModel,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var stationFilter by remember { mutableStateOf<KitchenStation?>(null) }
  var timerTick by remember { mutableIntStateOf(0) }

  LaunchedEffect(Unit) {
    while (true) {
      delay(30_000L)
      timerTick++
    }
  }

  val ticketItemsByOrder = remember(state.orderItems, stationFilter) {
    state.orderItems
      .filter { stationFilter == null || it.station == stationFilter!!.name }
      .groupBy { it.orderId }
  }

  val activeOrders = remember(state.orders, ticketItemsByOrder) {
    state.orders.filter { order ->
      order.status in listOf(
        OrderStatus.NEW.name,
        OrderStatus.ACCEPTED.name,
        OrderStatus.PREPARING.name,
        OrderStatus.READY.name,
      ) && ticketItemsByOrder[order.id].orEmpty().isNotEmpty()
    }
  }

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
      Column {
        Text("KOT / BOT Kitchen Display", style = MaterialTheme.typography.headlineMedium)
        Text(
          "Auto-split Food (KOT) & Beverage (BOT) • Real-time station sync",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      StatusPill(
        text = "${activeOrders.size} Active Tickets",
        color = MaterialTheme.colorScheme.primary,
      )
    }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      FilterChip(
        selected = stationFilter == null,
        onClick = { stationFilter = null },
        label = { Text("All Stations") },
      )
      FilterChip(
        selected = stationFilter == KitchenStation.KITCHEN,
        onClick = { stationFilter = KitchenStation.KITCHEN },
        leadingIcon = { Icon(Icons.Default.SoupKitchen, contentDescription = null, modifier = Modifier.size(16.dp)) },
        label = { Text("Kitchen (KOT)") },
      )
      FilterChip(
        selected = stationFilter == KitchenStation.BAR,
        onClick = { stationFilter = KitchenStation.BAR },
        leadingIcon = { Icon(Icons.Default.LocalBar, contentDescription = null, modifier = Modifier.size(16.dp)) },
        label = { Text("Bar (BOT)") },
      )
    }

    if (activeOrders.isEmpty()) {
      ElvoraEmptyState(
        title = "Kitchen & Bar Queue Clear",
        subtitle = "New POS, Dine-In, and Customer QR Menu orders automatically appear here as KOT/BOT tickets.",
        icon = Icons.Default.CheckCircle,
      )
    } else {
      LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 300.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        modifier = Modifier.weight(1f),
      ) {
        items(activeOrders, key = { it.id }) { order ->
          val ticketItems = ticketItemsByOrder[order.id].orEmpty()
          val mins = remember(order.createdAt, timerTick) { ElvoraFormat.elapsedMinutes(order.createdAt) }
          val accent = when (order.status) {
            OrderStatus.READY.name -> MaterialTheme.colorScheme.secondary
            OrderStatus.PREPARING.name -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.tertiary
          }

          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.7f)),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    "${order.orderNumber} • ${order.tableName ?: order.orderType}",
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                  )
                  Text(
                    "Customer: ${order.customerName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.Timer, contentDescription = "Elapsed", modifier = Modifier.size(14.dp), tint = accent)
                    Text("${mins}m ago • ${order.staffName}", style = MaterialTheme.typography.labelMedium, color = accent)
                  }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                  IconButton(onClick = {
                    val label = if (stationFilter == KitchenStation.BAR) "BOT" else "KOT"
                    val restName = state.restaurant?.name ?: "ELVORA"
                    scope.launch {
                      val result = withContext(Dispatchers.IO) {
                        runCatching { ElvoraExporter.generateThermalKotPdf(context, restName, order, label, ticketItems) }
                      }
                      result.onSuccess { pdf ->
                        ElvoraExporter.printPdfFile(context, pdf, "$label ${order.orderNumber}")
                          .onFailure { viewModel.showBanner(it.message ?: "Print service unavailable.") }
                      }.onFailure {
                        viewModel.showBanner(it.message ?: "Failed to generate thermal ticket.")
                      }
                    }
                  }) {
                    Icon(Icons.Default.Print, contentDescription = "Print Thermal Ticket")
                  }
                  StatusPill(text = order.status, color = accent)
                }
              }

              HorizontalDivider()

              ticketItems.forEach { item ->
                val isItemReady = item.ticketStatus == OrderStatus.READY.name
                Surface(
                  color = MaterialTheme.colorScheme.surfaceVariant,
                  shape = MaterialTheme.shapes.small,
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        "${item.quantity}x ${item.name}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                      )
                      Text(
                        "${if (item.station == KitchenStation.BAR.name) "BOT" else "KOT"}${if (item.variantName.isNotBlank()) " • ${item.variantName}" else ""}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                      )
                      if (item.addonsSummary.isNotBlank()) {
                        Text("+ ${item.addonsSummary}", style = MaterialTheme.typography.bodyMedium)
                      }
                      if (item.notes.isNotBlank()) {
                        Text("Note: ${item.notes}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                      }
                    }
                    if (!isItemReady) {
                      OutlinedButton(
                        onClick = { viewModel.updateTicketItemStatus(item, OrderStatus.READY) },
                      ) {
                        Text("Ready")
                      }
                    } else {
                      StatusPill("Done", MaterialTheme.colorScheme.secondary)
                    }
                  }
                }
              }

              if (order.specialInstructions.isNotBlank()) {
                Surface(
                  color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                  shape = MaterialTheme.shapes.small,
                ) {
                  Text(
                    "Chef Note: ${order.specialInstructions}",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                  )
                }
              }

              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (order.status == OrderStatus.NEW.name || order.status == OrderStatus.ACCEPTED.name) {
                  Button(
                    onClick = { viewModel.advanceOrderStatus(order, OrderStatus.PREPARING) },
                    modifier = Modifier.weight(1f),
                  ) {
                    Text("Start Preparing")
                  }
                }
                if (order.status != OrderStatus.READY.name) {
                  Button(
                    onClick = { viewModel.advanceOrderStatus(order, OrderStatus.READY) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    modifier = Modifier.weight(1f),
                  ) {
                    Text("Mark Order Ready")
                  }
                } else {
                  Button(
                    onClick = { viewModel.advanceOrderStatus(order, OrderStatus.SERVED) },
                    modifier = Modifier.weight(1f),
                  ) {
                    Text("Mark Served")
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
