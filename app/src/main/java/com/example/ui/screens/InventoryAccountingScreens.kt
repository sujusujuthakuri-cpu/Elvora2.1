package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.InventoryItemEntity
import com.example.data.model.SupplierEntity
import com.example.ui.ElvoraUiState
import com.example.ui.ElvoraViewModel
import com.example.ui.components.ElvoraKpiCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.ElvoraFormat
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InventoryScreen(
  state: ElvoraUiState,
  viewModel: ElvoraViewModel,
) {
  val restaurant = state.restaurant ?: return
  val branch = state.activeBranch ?: return
  val currency = restaurant.currency
  var tab by remember { mutableStateOf("STOCK") }
  var showAddItem by remember { mutableStateOf(false) }
  var showAddSupplier by remember { mutableStateOf(false) }
  var purchaseTarget by remember { mutableStateOf<InventoryItemEntity?>(null) }
  var adjustTarget by remember { mutableStateOf<InventoryItemEntity?>(null) }

  val now = remember(state.inventory) { System.currentTimeMillis() }
  val lowStockCount = remember(state.inventory) { state.inventory.count { it.currentStock <= it.minStockThreshold } }
  val totalValue = remember(state.inventory) { state.inventory.sumOf { it.currentStock * it.costPerUnitNpr } }
  val expiringSoonCount = remember(state.inventory, now) {
    state.inventory.count { it.expiryMillis - now <= 5L * 24 * 60 * 60 * 1000 }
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
      Column(modifier = Modifier.weight(1f)) {
        Text("Inventory & Recipe Stock", style = MaterialTheme.typography.headlineMedium)
        Text("Auto-deducted on order completion • Expiry & wastage tracking", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { showAddSupplier = true }) { Text("+ Supplier") }
        Button(onClick = { showAddItem = true }) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Raw Item")
        }
      }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
      val kpiCols = if (maxWidth < 600.dp) 2 else 3
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        maxItemsInEachRow = kpiCols,
      ) {
        ElvoraKpiCard("Stock Value", ElvoraFormat.money(totalValue, currency), "${state.inventory.size} SKUs", Icons.Default.Inventory2, MaterialTheme.colorScheme.primary, Modifier.weight(1f, true))
        ElvoraKpiCard("Low Stock", "$lowStockCount Alerts", "Below min threshold", Icons.AutoMirrored.Filled.TrendingDown, MaterialTheme.colorScheme.error, Modifier.weight(1f, true))
        ElvoraKpiCard("Near Expiry", "$expiringSoonCount Items", "Within 5 days", Icons.Default.Inventory2, MaterialTheme.colorScheme.tertiary, Modifier.weight(1f, true))
      }
    }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      FilterChip(selected = tab == "STOCK", onClick = { tab = "STOCK" }, label = { Text("Raw Materials") })
      FilterChip(selected = tab == "MOVEMENTS", onClick = { tab = "MOVEMENTS" }, label = { Text("Ledger (${state.stockMovements.size})") })
      FilterChip(selected = tab == "SUPPLIERS", onClick = { tab = "SUPPLIERS" }, label = { Text("Suppliers (${state.suppliers.size})") })
    }

    LazyColumn(
      verticalArrangement = Arrangement.spacedBy(10.dp),
      contentPadding = PaddingValues(bottom = 20.dp),
      modifier = Modifier.weight(1f),
    ) {
      when (tab) {
        "STOCK" -> items(state.inventory, key = { it.id }) { item ->
          val isLow = item.currentStock <= item.minStockThreshold
          val daysLeft = ((item.expiryMillis - now) / (24L * 60 * 60 * 1000)).coerceAtLeast(0L)
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, if (isLow) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(item.name, style = MaterialTheme.typography.titleLarge)
                  Text("Supplier: ${item.supplierName.ifBlank { "General" }} • Expires in ${daysLeft}d", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                StatusPill(
                  text = "${"%.2f".format(item.currentStock)} ${item.unit}",
                  color = if (isLow) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                )
              }
              Text(
                "Min: ${item.minStockThreshold} ${item.unit} • Unit Cost: ${ElvoraFormat.money(item.costPerUnitNpr, currency)} • Wastage: ${"%.2f".format(item.wastageTotal)} ${item.unit}",
                style = MaterialTheme.typography.bodyMedium,
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Button(onClick = { purchaseTarget = item }) { Text("Purchase Stock") }
                OutlinedButton(onClick = { adjustTarget = item }) { Text("Adjust / Wastage") }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { viewModel.deleteInventoryItem(item) }) {
                  Icon(Icons.Default.Delete, contentDescription = "Delete ${item.name}", tint = MaterialTheme.colorScheme.error)
                }
              }
            }
          }
        }

        "MOVEMENTS" -> items(state.stockMovements, key = { it.id }) { mov ->
          Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("${mov.itemName} • ${mov.type}", style = MaterialTheme.typography.titleMedium)
                Text("${mov.notes} • ${ElvoraFormat.dateTime(mov.createdAt)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              Text(
                "${if (mov.quantityDelta >= 0) "+" else ""}${"%.2f".format(mov.quantityDelta)}",
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                color = if (mov.quantityDelta >= 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
              )
              IconButton(onClick = { viewModel.deleteStockMovement(mov) }) {
                Icon(Icons.Default.Delete, contentDescription = "Delete Ledger Entry", tint = MaterialTheme.colorScheme.error)
              }
            }
          }
        }

        else -> items(state.suppliers, key = { it.id }) { sup ->
          Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(sup.name, style = MaterialTheme.typography.titleLarge)
                Text("${sup.category} • ${sup.phone}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              Column(horizontalAlignment = Alignment.End) {
                Text("Payable", style = MaterialTheme.typography.labelMedium)
                Text(
                  ElvoraFormat.money(sup.outstandingBalanceNpr, currency),
                  style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                  color = if (sup.outstandingBalanceNpr > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                )
              }
              IconButton(onClick = { viewModel.deleteSupplier(sup) }) {
                Icon(Icons.Default.Delete, contentDescription = "Delete ${sup.name}", tint = MaterialTheme.colorScheme.error)
              }
            }
          }
        }
      }
    }
  }

  if (showAddItem) {
    var name by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("kg") }
    var stockStr by remember { mutableStateOf("10") }
    var minStr by remember { mutableStateOf("3") }
    var costStr by remember { mutableStateOf("200") }
    var selectedSup by remember { mutableStateOf(state.suppliers.firstOrNull()) }

    AlertDialog(
      onDismissRequest = { showAddItem = false },
      title = { Text("Add Raw Material") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Ingredient Name") }, modifier = Modifier.fillMaxWidth())
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit (kg/L/pcs)") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = stockStr, onValueChange = { stockStr = it }, label = { Text("Initial Stock") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = minStr, onValueChange = { minStr = it }, label = { Text("Min Alert") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
            OutlinedTextField(value = costStr, onValueChange = { costStr = it }, label = { Text("Cost/Unit") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
          }
          if (state.suppliers.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              state.suppliers.forEach { sup ->
                FilterChip(selected = selectedSup?.id == sup.id, onClick = { selectedSup = sup }, label = { Text(sup.name) })
              }
            }
          }
        }
      },
      confirmButton = {
        Button(onClick = {
          if (name.isNotBlank()) {
            viewModel.saveInventoryItem(
              InventoryItemEntity(
                id = "inv_${UUID.randomUUID().toString().take(8)}",
                restaurantId = restaurant.id,
                branchId = branch.id,
                name = name.trim(),
                unit = unit.trim(),
                currentStock = stockStr.toDoubleOrNull() ?: 0.0,
                minStockThreshold = minStr.toDoubleOrNull() ?: 2.0,
                costPerUnitNpr = costStr.toDoubleOrNull() ?: 0.0,
                supplierId = selectedSup?.id.orEmpty(),
                supplierName = selectedSup?.name.orEmpty(),
              )
            )
            showAddItem = false
          }
        }) { Text("Save Item") }
      },
      dismissButton = { TextButton(onClick = { showAddItem = false }) { Text("Cancel") } },
    )
  }

  if (showAddSupplier) {
    var sName by remember { mutableStateOf("") }
    var sPhone by remember { mutableStateOf("") }
    var sCat by remember { mutableStateOf("Produce & Dairy") }
    AlertDialog(
      onDismissRequest = { showAddSupplier = false },
      title = { Text("Add Supplier") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = sName, onValueChange = { sName = it }, label = { Text("Supplier Name") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = sPhone, onValueChange = { sPhone = it }, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = sCat, onValueChange = { sCat = it }, label = { Text("Category") }, modifier = Modifier.fillMaxWidth())
        }
      },
      confirmButton = {
        Button(onClick = {
          if (sName.isNotBlank()) {
            viewModel.saveSupplier(
              SupplierEntity("sup_${UUID.randomUUID().toString().take(8)}", restaurant.id, branch.id, sName.trim(), sPhone.trim(), sCat.trim())
            )
            showAddSupplier = false
          }
        }) { Text("Save Supplier") }
      },
      dismissButton = { TextButton(onClick = { showAddSupplier = false }) { Text("Cancel") } },
    )
  }

  purchaseTarget?.let { item ->
    var qtyStr by remember { mutableStateOf("10") }
    var costStr by remember { mutableStateOf("${(item.costPerUnitNpr * 10).toInt()}") }
    var invoice by remember { mutableStateOf("PO-${System.currentTimeMillis().toString().takeLast(4)}") }
    var paidNow by remember { mutableStateOf(true) }
    AlertDialog(
      onDismissRequest = { purchaseTarget = null },
      title = { Text("Purchase ${item.name}") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = qtyStr, onValueChange = { qtyStr = it }, label = { Text("Quantity (${item.unit})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = costStr, onValueChange = { costStr = it }, label = { Text("Total Purchase Cost ($currency)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = invoice, onValueChange = { invoice = it }, label = { Text("Purchase Invoice #") }, modifier = Modifier.fillMaxWidth())
          Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = paidNow, onCheckedChange = { paidNow = it })
            Text("Paid immediately (logs expense; uncheck for supplier credit)")
          }
        }
      },
      confirmButton = {
        Button(onClick = {
          viewModel.purchaseStock(item, qtyStr.toDoubleOrNull() ?: 0.0, costStr.toDoubleOrNull() ?: 0.0, invoice, paidNow)
          purchaseTarget = null
        }) { Text("Confirm Purchase") }
      },
      dismissButton = { TextButton(onClick = { purchaseTarget = null }) { Text("Cancel") } },
    )
  }

  adjustTarget?.let { item ->
    var deltaStr by remember { mutableStateOf("-1.0") }
    var isWastage by remember { mutableStateOf(true) }
    var notes by remember { mutableStateOf("Spoilage / kitchen wastage") }
    AlertDialog(
      onDismissRequest = { adjustTarget = null },
      title = { Text("Adjust / Wastage • ${item.name}") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = deltaStr, onValueChange = { deltaStr = it }, label = { Text("Quantity Change (use negative to deduct)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
          Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = isWastage, onCheckedChange = { isWastage = it })
            Text("Record as Wastage")
          }
          OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Reason / Notes") }, modifier = Modifier.fillMaxWidth())
        }
      },
      confirmButton = {
        Button(onClick = {
          viewModel.adjustStock(item, deltaStr.toDoubleOrNull() ?: 0.0, isWastage, notes)
          adjustTarget = null
        }) { Text("Apply") }
      },
      dismissButton = { TextButton(onClick = { adjustTarget = null }) { Text("Cancel") } },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountingScreen(
  state: ElvoraUiState,
  viewModel: ElvoraViewModel,
) {
  val currency = state.restaurant?.currency ?: "NPR"
  var showAddExpense by remember { mutableStateOf(false) }

  val totalIncome = state.payments.sumOf { it.amountNpr }.coerceAtLeast(0.0)
  val totalExpenses = state.expenses.sumOf { it.amountNpr }
  val netProfit = totalIncome - totalExpenses
  val outstandingReceivable = state.orders.sumOf { (it.totalNpr - it.paidAmountNpr).coerceAtLeast(0.0) }
  val supplierPayables = state.suppliers.sumOf { it.outstandingBalanceNpr }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Accounting, P&L & Cash Flow", style = MaterialTheme.typography.headlineMedium)
          Text("Real-time income, expenses, payables & receivables", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Button(onClick = { showAddExpense = true }) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Add Expense")
        }
      }
    }

    item {
      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val cols = if (maxWidth >= 840.dp) 4 else 2
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          maxItemsInEachRow = cols,
        ) {
          ElvoraKpiCard("Gross Income", ElvoraFormat.money(totalIncome, currency), "${state.payments.size} payments", Icons.AutoMirrored.Filled.TrendingUp, MaterialTheme.colorScheme.secondary, Modifier.weight(1f, true))
          ElvoraKpiCard("Total Expenses", ElvoraFormat.money(totalExpenses, currency), "${state.expenses.size} entries", Icons.AutoMirrored.Filled.TrendingDown, MaterialTheme.colorScheme.error, Modifier.weight(1f, true))
          ElvoraKpiCard("Net Profit (P&L)", ElvoraFormat.money(netProfit, currency), if (netProfit >= 0) "Profitable" else "Loss", Icons.Default.AccountBalance, MaterialTheme.colorScheme.primary, Modifier.weight(1f, true))
          ElvoraKpiCard("Outstanding", ElvoraFormat.money(outstandingReceivable, currency), "Supplier Dues: ${ElvoraFormat.money(supplierPayables, currency)}", Icons.Default.Payments, MaterialTheme.colorScheme.tertiary, Modifier.weight(1f, true))
        }
      }
    }

    if (state.suppliers.any { it.outstandingBalanceNpr > 0 }) {
      item { Text("Supplier Outstanding Payables", style = MaterialTheme.typography.titleLarge) }
      items(state.suppliers.filter { it.outstandingBalanceNpr > 0 }, key = { it.id }) { sup ->
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
          Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
              Text(sup.name, style = MaterialTheme.typography.titleMedium)
              Text("Due: ${ElvoraFormat.money(sup.outstandingBalanceNpr, currency)}", color = MaterialTheme.colorScheme.error)
            }
            Button(onClick = { viewModel.paySupplier(sup, sup.outstandingBalanceNpr) }) {
              Text("Settle Full")
            }
          }
        }
      }
    }

    item {
      HorizontalDivider()
      Text("Expense Ledger", style = MaterialTheme.typography.titleLarge)
    }

    items(state.expenses, key = { it.id }) { exp ->
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(exp.title, style = MaterialTheme.typography.titleMedium)
            Text("${exp.category} • ${exp.paymentMethod} • ${ElvoraFormat.dateTime(exp.createdAt)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          Text(
            "-${ElvoraFormat.money(exp.amountNpr, currency)}",
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.error,
          )
          IconButton(onClick = { viewModel.deleteExpense(exp.id) }) {
            Icon(Icons.Default.Delete, contentDescription = "Delete Expense")
          }
        }
      }
    }
  }

  if (showAddExpense) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("UTILITIES") }
    var amountStr by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("CASH") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
      onDismissRequest = { showAddExpense = false },
      title = { Text("Record Daily Expense") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Expense Title") }, modifier = Modifier.fillMaxWidth())
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("PURCHASE", "UTILITIES", "RENT", "SALARY", "MAINTENANCE", "OTHER").forEach { cat ->
              FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
            }
          }
          OutlinedTextField(value = amountStr, onValueChange = { amountStr = it }, label = { Text("Amount ($currency)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("CASH", "ESEWA", "KHALTI", "CARD").forEach { m ->
              FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) })
            }
          }
          OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
        }
      },
      confirmButton = {
        Button(onClick = {
          val amt = amountStr.toDoubleOrNull() ?: 0.0
          if (title.isNotBlank() && amt > 0) {
            viewModel.addExpense(title, category, amt, method, notes)
            showAddExpense = false
          }
        }) { Text("Save Expense") }
      },
      dismissButton = { TextButton(onClick = { showAddExpense = false }) { Text("Cancel") } },
    )
  }
}
