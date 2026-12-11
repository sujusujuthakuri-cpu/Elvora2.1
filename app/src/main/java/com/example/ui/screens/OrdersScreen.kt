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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.OrderEntity
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.ui.ElvoraUiState
import com.example.ui.ElvoraViewModel
import com.example.ui.components.ElvoraEmptyState
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.ElvoraExporter
import com.example.util.ElvoraFormat

import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrdersScreen(
  state: ElvoraUiState,
  viewModel: ElvoraViewModel,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val currency = state.restaurant?.currency ?: "NPR"
  var statusFilter by remember { mutableStateOf<OrderStatus?>(null) }
  var paymentDialogOrder by remember { mutableStateOf<OrderEntity?>(null) }
  var refundDialogOrder by remember { mutableStateOf<OrderEntity?>(null) }
  var isExportingPdf by remember { mutableStateOf(false) }

  val filteredOrders = remember(state.orders, statusFilter) {
    if (statusFilter == null) state.orders else state.orders.filter { it.status == statusFilter!!.name }
  }
  val itemsByOrder = remember(state.orderItems) {
    state.orderItems.groupBy { it.orderId }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Text("Order Management & Billing History", style = MaterialTheme.typography.headlineMedium)
      Spacer(Modifier.size(8.dp))
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
          FilterChip(
            selected = statusFilter == null,
            onClick = { statusFilter = null },
            label = { Text("All (${state.orders.size})") },
          )
        }
        items(OrderStatus.entries) { st ->
          val count = state.orders.count { it.status == st.name }
          FilterChip(
            selected = statusFilter == st,
            onClick = { statusFilter = st },
            label = { Text("${st.label} ($count)") },
          )
        }
      }
    }

    if (filteredOrders.isEmpty()) {
      item {
        ElvoraEmptyState("No orders in this status", "Create an order from POS or Digital QR Menu.", Icons.AutoMirrored.Filled.ReceiptLong)
      }
    } else {
      items(filteredOrders, key = { it.id }) { order ->
        val items = itemsByOrder[order.id].orEmpty()
        val statusEnum = OrderStatus.entries.firstOrNull { it.name == order.status } ?: OrderStatus.NEW
        val nextStatus = statusEnum.nextOperationalStatus()
        val remaining = (order.totalNpr - order.paidAmountNpr).coerceAtLeast(0.0)

        val statusColor = when (statusEnum) {
          OrderStatus.NEW -> MaterialTheme.colorScheme.tertiary
          OrderStatus.ACCEPTED, OrderStatus.PREPARING -> MaterialTheme.colorScheme.primary
          OrderStatus.READY, OrderStatus.SERVED, OrderStatus.COMPLETED -> MaterialTheme.colorScheme.secondary
          OrderStatus.CANCELLED -> MaterialTheme.colorScheme.error
        }

        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
          modifier = Modifier.testTag("order_card_${order.orderNumber}"),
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
              Column {
                Text(
                  "${order.orderNumber} • ${order.orderType.replace('_', ' ')}",
                  style = MaterialTheme.typography.titleLarge,
                )
                Text(
                  "${order.tableName ?: "Counter"} • ${order.customerName} • ${ElvoraFormat.dateTime(order.createdAt)}",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              StatusPill(text = statusEnum.label, color = statusColor)
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              items.forEach { item ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text(
                    "${item.quantity}x ${item.name}${if (item.variantName.isNotBlank()) " (${item.variantName})" else ""}",
                    style = MaterialTheme.typography.bodyMedium,
                  )
                  Text(
                    ElvoraFormat.money(item.unitPriceNpr * item.quantity, currency),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                  )
                }
              }
            }

            if (order.specialInstructions.isNotBlank()) {
              Text(
                "Note: ${order.specialInstructions}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
              )
            }

            HorizontalDivider()

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(
                  "Total: ${ElvoraFormat.money(order.totalNpr, currency)}",
                  style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                  ),
                )
                Text(
                  "Payment: ${order.paymentStatus} (${order.paymentMethod}) • Due: ${ElvoraFormat.money(remaining, currency)}",
                  style = MaterialTheme.typography.labelMedium,
                  color = if (order.paymentStatus == PaymentStatus.PAID.name) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                )
              }
            }

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              if (nextStatus != null) {
                Button(onClick = { viewModel.advanceOrderStatus(order, nextStatus) }) {
                  Text("Mark ${nextStatus.label}")
                }
              }
              if (remaining > 0.5 && statusEnum != OrderStatus.CANCELLED) {
                OutlinedButton(onClick = { paymentDialogOrder = order }) {
                  Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Collect ${ElvoraFormat.money(remaining, currency)}")
                }
              }
              OutlinedButton(
                enabled = !isExportingPdf,
                onClick = {
                  val rest = state.restaurant ?: return@OutlinedButton
                  isExportingPdf = true
                  scope.launch {
                    val result = withContext(Dispatchers.IO) {
                      runCatching { ElvoraExporter.generateOrderInvoicePdf(context, rest, order, items) }
                    }
                    isExportingPdf = false
                    result.onSuccess { pdf ->
                      ElvoraExporter.shareFile(context, pdf, "application/pdf", "Invoice ${order.orderNumber}")
                        .onFailure { viewModel.showBanner(it.message ?: "Unable to share invoice.") }
                    }.onFailure {
                      viewModel.showBanner(it.message ?: "Failed to generate PDF.")
                    }
                  }
                },
              ) {
                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("PDF")
              }
              OutlinedButton(
                enabled = !isExportingPdf,
                onClick = {
                  val rest = state.restaurant ?: return@OutlinedButton
                  isExportingPdf = true
                  scope.launch {
                    val result = withContext(Dispatchers.IO) {
                      runCatching { ElvoraExporter.generateOrderInvoicePdf(context, rest, order, items) }
                    }
                    isExportingPdf = false
                    result.onSuccess { pdf ->
                      ElvoraExporter.printPdfFile(context, pdf, "ELVORA ${order.orderNumber}")
                        .onFailure { viewModel.showBanner(it.message ?: "Print service unavailable.") }
                    }.onFailure {
                      viewModel.showBanner(it.message ?: "Failed to prepare print job.")
                    }
                  }
                },
              ) {
                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Print")
              }
              if (statusEnum != OrderStatus.CANCELLED) {
                TextButton(onClick = {
                  if (order.paidAmountNpr > 0) refundDialogOrder = order
                  else viewModel.advanceOrderStatus(order, OrderStatus.CANCELLED)
                }) {
                  Text(if (order.paidAmountNpr > 0) "Refund" else "Cancel", color = MaterialTheme.colorScheme.error)
                }
              }
              IconButton(onClick = { viewModel.deleteOrder(order) }) {
                Icon(Icons.Default.Delete, contentDescription = "Delete Order ${order.orderNumber}", tint = MaterialTheme.colorScheme.error)
              }
            }
          }
        }
      }
    }
  }

  paymentDialogOrder?.let { order ->
    val due = (order.totalNpr - order.paidAmountNpr).coerceAtLeast(0.0)
    var amountStr by remember(order.id) { mutableStateOf("%.2f".format(due)) }
    var method by remember(order.id) { mutableStateOf(PaymentMethod.CASH) }
    var ref by remember(order.id) { mutableStateOf("SETTLE-${order.orderNumber}") }

    AlertDialog(
      onDismissRequest = { paymentDialogOrder = null },
      title = { Text("Collect Payment • ${order.orderNumber}") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(PaymentMethod.CASH, PaymentMethod.CARD, PaymentMethod.ESEWA, PaymentMethod.KHALTI).forEach { m ->
              FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m.label) })
            }
          }
          OutlinedTextField(
            value = amountStr,
            onValueChange = { amountStr = it },
            label = { Text("Amount ($currency)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = ref,
            onValueChange = { ref = it },
            label = { Text("Reference Code") },
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(onClick = {
          val amt = amountStr.toDoubleOrNull() ?: due
          viewModel.recordPayment(order, amt, method, ref)
          paymentDialogOrder = null
        }) { Text("Confirm Payment") }
      },
      dismissButton = {
        TextButton(onClick = { paymentDialogOrder = null }) { Text("Cancel") }
      },
    )
  }

  refundDialogOrder?.let { order ->
    var reason by remember { mutableStateOf("Customer requested cancellation") }
    AlertDialog(
      onDismissRequest = { refundDialogOrder = null },
      title = { Text("Refund & Cancel ${order.orderNumber}") },
      text = {
        OutlinedTextField(
          value = reason,
          onValueChange = { reason = it },
          label = { Text("Refund Reason") },
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(onClick = {
          viewModel.refundOrder(order, reason)
          refundDialogOrder = null
        }) { Text("Process Refund") }
      },
      dismissButton = {
        TextButton(onClick = { refundDialogOrder = null }) { Text("Keep Order") }
      },
    )
  }
}
