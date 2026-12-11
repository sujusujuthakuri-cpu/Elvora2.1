package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.CustomerEntity
import com.example.data.model.DiningTableEntity
import com.example.data.model.MenuChannel
import com.example.data.model.MenuItemEntity
import com.example.data.model.OrderEntity
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.TableStatus
import com.example.data.repository.CartItemInput
import com.example.ui.ElvoraUiState
import com.example.ui.ElvoraViewModel
import com.example.ui.components.StatusPill
import com.example.ui.components.VegIndicator
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.ElvoraExporter
import com.example.util.ElvoraFormat

import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PosBillingScreen(
  state: ElvoraUiState,
  viewModel: ElvoraViewModel,
  initialOrderType: OrderType = OrderType.DINE_IN,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val currency = state.restaurant?.currency ?: "NPR"
  val taxRate = (state.restaurant?.taxPercent ?: 13.0) / 100.0
  val serviceRate = (state.restaurant?.serviceChargePercent ?: 10.0) / 100.0

  var searchQuery by remember { mutableStateOf("") }
  var selectedCategoryId by remember { mutableStateOf<String?>(null) }
  var vegOnly by remember { mutableStateOf(false) }

  var selectedOrderType by remember(initialOrderType) { mutableStateOf(initialOrderType) }
  var selectedTableId by remember { mutableStateOf<String?>(null) }
  val selectedTable = remember(state.tables, selectedTableId) {
    state.tables.firstOrNull { it.id == selectedTableId }
      ?: state.tables.firstOrNull { it.status == TableStatus.AVAILABLE.name }
      ?: state.tables.firstOrNull()
  }
  var selectedCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
  var guestName by remember { mutableStateOf("") }
  var guestPhone by remember { mutableStateOf("") }
  var deliveryAddress by remember { mutableStateOf("") }
  var discountInput by remember { mutableStateOf("0") }
  var specialNotes by remember { mutableStateOf("") }

  val cart = remember { mutableStateListOf<CartItemInput>() }
  var customizingDish by remember { mutableStateOf<MenuItemEntity?>(null) }
  var showCheckoutDialog by remember { mutableStateOf(false) }
  var lastPlacedOrder by remember { mutableStateOf<OrderEntity?>(null) }
  var showMobileCartSheet by remember { mutableStateOf(false) }
  var isExportingPdf by remember { mutableStateOf(false) }

  val filteredMenu = remember(state.menuItems, searchQuery, selectedCategoryId, vegOnly, selectedOrderType) {
    state.menuItems.filter { item ->
      item.available &&
        (selectedCategoryId == null || item.categoryId == selectedCategoryId) &&
        (!vegOnly || item.isVeg) &&
        (searchQuery.isBlank() || item.name.contains(searchQuery, ignoreCase = true)) &&
        (item.menuChannel == MenuChannel.ALL.name ||
          (selectedOrderType == OrderType.DELIVERY && item.menuChannel == MenuChannel.DELIVERY.name) ||
          (selectedOrderType == OrderType.DINE_IN && item.menuChannel == MenuChannel.DINE_IN.name))
    }
  }

  val subtotal = cart.sumOf { it.effectiveUnitPrice * it.quantity }
  val discountNpr = (discountInput.toDoubleOrNull() ?: 0.0).coerceIn(0.0, subtotal)
  val taxable = (subtotal - discountNpr).coerceAtLeast(0.0)
  val serviceCharge = if (selectedOrderType == OrderType.DINE_IN) taxable * serviceRate else 0.0
  val vatAmount = (taxable + serviceCharge) * taxRate
  val grandTotal = taxable + serviceCharge + vatAmount

  fun addToCartQuick(dish: MenuItemEntity) {
    if (dish.variantsSpec.isNotBlank() || dish.addonsSpec.isNotBlank()) {
      customizingDish = dish
    } else {
      val idx = cart.indexOfFirst { it.menuItem.id == dish.id && it.variantName.isEmpty() && it.addonsSummary.isEmpty() }
      if (idx >= 0) {
        cart[idx] = cart[idx].copy(quantity = cart[idx].quantity + 1)
      } else {
        cart.add(CartItemInput(dish, 1))
      }
    }
  }

  val onSendKot: () -> Unit = {
    viewModel.placeOrder(
      orderType = selectedOrderType,
      cartItems = cart.toList(),
      table = if (selectedOrderType == OrderType.DINE_IN) selectedTable else null,
      customer = selectedCustomer,
      guestName = guestName,
      guestPhone = guestPhone,
      deliveryAddress = deliveryAddress,
      discountNpr = discountNpr,
      specialInstructions = specialNotes,
      onPlaced = { placed ->
        lastPlacedOrder = placed
        cart.clear()
        discountInput = "0"
        specialNotes = ""
        showMobileCartSheet = false
      },
    )
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isWide = maxWidth >= 840.dp

    Row(
      modifier = Modifier
        .fillMaxSize()
        .padding(14.dp),
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Left: Menu Grid
      Column(
        modifier = Modifier
          .weight(if (isWide) 1.55f else 1f)
          .fillMaxHeight(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search dishes...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("pos_search_input"),
          )
          FilterChip(
            selected = vegOnly,
            onClick = { vegOnly = !vegOnly },
            label = { Text("Veg") },
          )
          if (!isWide) {
            Button(
              onClick = { showMobileCartSheet = true },
              modifier = Modifier.height(50.dp).testTag("pos_open_cart_mobile"),
            ) {
              Icon(Icons.Default.ShoppingBag, contentDescription = "Cart", modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("${cart.sumOf { it.quantity }}")
            }
          }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          item {
            FilterChip(
              selected = selectedCategoryId == null,
              onClick = { selectedCategoryId = null },
              label = { Text("All Items") },
            )
          }
          items(state.categories, key = { it.id }) { cat ->
            FilterChip(
              selected = selectedCategoryId == cat.id,
              onClick = { selectedCategoryId = cat.id },
              label = { Text(cat.name) },
            )
          }
        }

        LazyVerticalGrid(
          columns = GridCells.Adaptive(minSize = 165.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          contentPadding = PaddingValues(bottom = 18.dp),
          modifier = Modifier.weight(1f),
        ) {
          items(filteredMenu, key = { it.id }) { dish ->
            val discountedPrice = dish.priceNpr * (1.0 - dish.discountPercent / 100.0)
            Card(
              onClick = { addToCartQuick(dish) },
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            ) {
              Column {
                Box(modifier = Modifier.fillMaxWidth().height(104.dp)) {
                  if (dish.customImageUri != null) {
                    AsyncImage(
                      model = dish.customImageUri,
                      contentDescription = dish.name,
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.fillMaxSize(),
                    )
                  } else {
                    Image(
                      painter = painterResource(id = ElvoraFormat.dishDrawableForKey(dish.imageKey)),
                      contentDescription = dish.name,
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.fillMaxSize(),
                    )
                  }
                  VegIndicator(
                    isVeg = dish.isVeg,
                    modifier = Modifier
                      .align(Alignment.TopStart)
                      .padding(8.dp),
                  )
                  if (dish.discountPercent > 0) {
                    StatusPill(
                      text = "-${dish.discountPercent.toInt()}%",
                      color = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
                    )
                  }
                }
                Column(
                  modifier = Modifier.padding(10.dp),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Text(
                    dish.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    ElvoraFormat.money(discountedPrice, currency),
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }
            }
          }
        }
      }

      if (isWide) {
        PosCartPanel(
          modifier = Modifier.weight(1f).fillMaxHeight(),
          cart = cart,
          currency = currency,
          serviceChargePercent = state.restaurant?.serviceChargePercent ?: 10.0,
          taxPercent = state.restaurant?.taxPercent ?: 13.0,
          tables = state.tables,
          customers = state.customers,
          selectedOrderType = selectedOrderType,
          onSelectOrderType = { selectedOrderType = it },
          selectedTable = selectedTable,
          onSelectTable = { selectedTableId = it.id },
          selectedCustomer = selectedCustomer,
          onSelectCustomer = { cust ->
            selectedCustomer = cust
            if (cust != null) {
              guestName = cust.name
              guestPhone = cust.phone
            }
          },
          guestName = guestName,
          onGuestNameChange = { guestName = it },
          deliveryAddress = deliveryAddress,
          onDeliveryAddressChange = { deliveryAddress = it },
          discountInput = discountInput,
          onDiscountInputChange = { discountInput = it },
          subtotal = subtotal,
          serviceCharge = serviceCharge,
          vatAmount = vatAmount,
          grandTotal = grandTotal,
          onRedeemPoints = { cust, pts ->
            viewModel.redeemCustomerPoints(cust, pts) { disc ->
              val cur = discountInput.toDoubleOrNull() ?: 0.0
              discountInput = (cur + disc).toInt().toString()
            }
          },
          onSendKot = onSendKot,
          onPayBill = { showCheckoutDialog = true },
        )
      }
    }
  }

  // Mobile Cart Dialog
  if (showMobileCartSheet) {
    AlertDialog(
      onDismissRequest = { showMobileCartSheet = false },
      title = { Text("ELVORA POS Ticket") },
      text = {
        Box(Modifier.height(440.dp).fillMaxWidth()) {
          PosCartPanel(
            modifier = Modifier.fillMaxSize(),
            cart = cart,
            currency = currency,
            serviceChargePercent = state.restaurant?.serviceChargePercent ?: 10.0,
            taxPercent = state.restaurant?.taxPercent ?: 13.0,
            tables = state.tables,
            customers = state.customers,
            selectedOrderType = selectedOrderType,
            onSelectOrderType = { selectedOrderType = it },
            selectedTable = selectedTable,
            onSelectTable = { selectedTableId = it.id },
            selectedCustomer = selectedCustomer,
            onSelectCustomer = { cust ->
              selectedCustomer = cust
              if (cust != null) {
                guestName = cust.name
                guestPhone = cust.phone
              }
            },
            guestName = guestName,
            onGuestNameChange = { guestName = it },
            deliveryAddress = deliveryAddress,
            onDeliveryAddressChange = { deliveryAddress = it },
            discountInput = discountInput,
            onDiscountInputChange = { discountInput = it },
            subtotal = subtotal,
            serviceCharge = serviceCharge,
            vatAmount = vatAmount,
            grandTotal = grandTotal,
            onRedeemPoints = { cust, pts ->
              viewModel.redeemCustomerPoints(cust, pts) { disc ->
                val cur = discountInput.toDoubleOrNull() ?: 0.0
                discountInput = (cur + disc).toInt().toString()
              }
            },
            onSendKot = onSendKot,
            onPayBill = { showCheckoutDialog = true },
          )
        }
      },
      confirmButton = {
        TextButton(onClick = { showMobileCartSheet = false }) { Text("Close") }
      },
    )
  }

  // Dish Variant & Add-on Customization Dialog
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

  // Checkout Payment Modal (Cash, Card, eSewa, Khalti, Partial/Split)
  if (showCheckoutDialog) {
    var payMethod by remember { mutableStateOf(PaymentMethod.ESEWA) }
    var payAmountStr by remember(grandTotal) { mutableStateOf("%.2f".format(grandTotal)) }
    var refCode by remember { mutableStateOf("ESW-${System.currentTimeMillis().toString().takeLast(5)}") }

    AlertDialog(
      onDismissRequest = { showCheckoutDialog = false },
      title = { Text("Settle Bill • ${ElvoraFormat.money(grandTotal, currency)}") },
      text = {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text("Select Payment Gateway / Mode", style = MaterialTheme.typography.labelLarge)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(PaymentMethod.CASH, PaymentMethod.CARD, PaymentMethod.ESEWA, PaymentMethod.KHALTI).forEach { m ->
              FilterChip(
                selected = payMethod == m,
                onClick = {
                  payMethod = m
                  refCode = when (m) {
                    PaymentMethod.ESEWA -> "ESW-${System.currentTimeMillis().toString().takeLast(5)}"
                    PaymentMethod.KHALTI -> "KHL-${System.currentTimeMillis().toString().takeLast(5)}"
                    PaymentMethod.CARD -> "POS-${System.currentTimeMillis().toString().takeLast(4)}"
                    else -> "CASH"
                  }
                },
                label = { Text(m.label) },
              )
            }
          }
          OutlinedTextField(
            value = payAmountStr,
            onValueChange = { payAmountStr = it },
            label = { Text("Amount Paying Now (supports partial/split)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = refCode,
            onValueChange = { refCode = it },
            label = { Text("Gateway / Receipt Reference") },
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = specialNotes,
            onValueChange = { specialNotes = it },
            label = { Text("Order / Kitchen Instructions") },
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val paid = payAmountStr.toDoubleOrNull() ?: grandTotal
            showCheckoutDialog = false
            viewModel.placeOrder(
              orderType = selectedOrderType,
              cartItems = cart.toList(),
              table = if (selectedOrderType == OrderType.DINE_IN) selectedTable else null,
              customer = selectedCustomer,
              guestName = guestName,
              guestPhone = guestPhone,
              deliveryAddress = deliveryAddress,
              discountNpr = discountNpr,
              specialInstructions = specialNotes,
              initialPaymentMethod = payMethod,
              initialPaidAmount = paid,
              paymentRef = refCode,
              onPlaced = { placed ->
                lastPlacedOrder = placed
                cart.clear()
                discountInput = "0"
                specialNotes = ""
                showMobileCartSheet = false
              },
            )
          },
          modifier = Modifier.testTag("confirm_pos_payment_button"),
        ) {
          Text("Confirm & Generate Invoice")
        }
      },
      dismissButton = {
        TextButton(onClick = { showCheckoutDialog = false }) { Text("Cancel") }
      },
    )
  }

  // Invoice Print / Download Modal after Order Placement
  lastPlacedOrder?.let { order ->
    val orderItems = remember(state.orderItems, order.id) {
      state.orderItems.filter { it.orderId == order.id }
    }
    AlertDialog(
      onDismissRequest = { lastPlacedOrder = null },
      title = { Text("Invoice Ready • ${order.orderNumber}") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Total: ${ElvoraFormat.money(order.totalNpr, currency)}", style = MaterialTheme.typography.titleMedium)
          Text("Paid: ${ElvoraFormat.money(order.paidAmountNpr, currency)} (${order.paymentStatus})")
          Text("KOT/BOT dispatched to kitchen & bar screens.")
        }
      },
      confirmButton = {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            enabled = !isExportingPdf,
            onClick = {
              val rest = state.restaurant ?: return@OutlinedButton
              isExportingPdf = true
              scope.launch {
                val result = withContext(Dispatchers.IO) {
                  runCatching { ElvoraExporter.generateOrderInvoicePdf(context, rest, order, orderItems) }
                }
                isExportingPdf = false
                result.onSuccess { pdf ->
                  ElvoraExporter.shareFile(context, pdf, "application/pdf", "Share Invoice ${order.orderNumber}")
                    .onFailure { viewModel.showBanner(it.message ?: "Unable to share invoice.") }
                }.onFailure {
                  viewModel.showBanner(it.message ?: "Failed to generate invoice PDF.")
                }
              }
            },
          ) {
            Icon(Icons.Default.Download, contentDescription = "Download PDF", modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("PDF")
          }
          Button(
            enabled = !isExportingPdf,
            onClick = {
              val rest = state.restaurant ?: return@Button
              isExportingPdf = true
              scope.launch {
                val result = withContext(Dispatchers.IO) {
                  runCatching { ElvoraExporter.generateOrderInvoicePdf(context, rest, order, orderItems) }
                }
                isExportingPdf = false
                result.onSuccess { pdf ->
                  ElvoraExporter.printPdfFile(context, pdf, "ELVORA Invoice ${order.orderNumber}")
                    .onFailure { viewModel.showBanner(it.message ?: "Print service unavailable.") }
                }.onFailure {
                  viewModel.showBanner(it.message ?: "Failed to prepare invoice print.")
                }
              }
            },
          ) {
            Icon(Icons.Default.Print, contentDescription = "Print", modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Print")
          }
        }
      },
      dismissButton = {
        TextButton(onClick = { lastPlacedOrder = null }) { Text("Done") }
      },
    )
  }
}

@Composable
private fun PosCartPanel(
  modifier: Modifier = Modifier,
  cart: MutableList<CartItemInput>,
  currency: String,
  serviceChargePercent: Double,
  taxPercent: Double,
  tables: List<DiningTableEntity>,
  customers: List<CustomerEntity>,
  selectedOrderType: OrderType,
  onSelectOrderType: (OrderType) -> Unit,
  selectedTable: DiningTableEntity?,
  onSelectTable: (DiningTableEntity) -> Unit,
  selectedCustomer: CustomerEntity?,
  onSelectCustomer: (CustomerEntity?) -> Unit,
  guestName: String,
  onGuestNameChange: (String) -> Unit,
  deliveryAddress: String,
  onDeliveryAddressChange: (String) -> Unit,
  discountInput: String,
  onDiscountInputChange: (String) -> Unit,
  subtotal: Double,
  serviceCharge: Double,
  vatAmount: Double,
  grandTotal: Double,
  onRedeemPoints: (CustomerEntity, Int) -> Unit,
  onSendKot: () -> Unit,
  onPayBill: () -> Unit,
) {
  Card(
    modifier = modifier,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Current Ticket (${cart.sumOf { it.quantity }})", style = MaterialTheme.typography.titleLarge)
        if (cart.isNotEmpty()) {
          TextButton(onClick = { cart.clear() }) { Text("Clear") }
        }
      }

      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(listOf(OrderType.DINE_IN, OrderType.TAKEAWAY, OrderType.DELIVERY, OrderType.ONLINE), key = { it.name }) { type ->
          FilterChip(
            selected = selectedOrderType == type,
            onClick = { onSelectOrderType(type) },
            label = { Text(type.label) },
          )
        }
      }

      if (selectedOrderType == OrderType.DINE_IN) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(tables, key = { it.id }) { table ->
            FilterChip(
              selected = selectedTable?.id == table.id,
              onClick = { onSelectTable(table) },
              label = { Text("${table.tableNumber} (${table.status.take(4)})") },
            )
          }
        }
      }

      OutlinedTextField(
        value = guestName,
        onValueChange = onGuestNameChange,
        label = { Text("Customer Name") },
        placeholder = { Text("Walk-In Guest") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      if (selectedOrderType == OrderType.DELIVERY) {
        OutlinedTextField(
          value = deliveryAddress,
          onValueChange = onDeliveryAddressChange,
          label = { Text("Delivery Address") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }

      if (customers.isNotEmpty()) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          item {
            FilterChip(
              selected = selectedCustomer == null,
              onClick = { onSelectCustomer(null) },
              label = { Text("Walk-In") },
            )
          }
          items(customers, key = { it.id }) { cust ->
            FilterChip(
              selected = selectedCustomer?.id == cust.id,
              onClick = { onSelectCustomer(cust) },
              label = { Text("${cust.name} (${cust.loyaltyPoints} pts)") },
            )
          }
        }
      }

      HorizontalDivider()

      LazyColumn(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (cart.isEmpty()) {
          item {
            Text(
              "Tap any dish on the menu to add it to the POS ticket.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(vertical = 18.dp),
            )
          }
        } else {
          itemsIndexed(cart, key = { idx, line -> "${line.menuItem.id}_${line.variantName}_${line.addonsSummary}_$idx" }) { idx, line ->
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant,
              shape = MaterialTheme.shapes.small,
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(line.menuItem.name, style = MaterialTheme.typography.titleMedium)
                  if (line.variantName.isNotBlank() || line.addonsSummary.isNotBlank()) {
                    Text(
                      "${line.variantName} ${line.addonsSummary}".trim(),
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                  Text(
                    ElvoraFormat.money(line.effectiveUnitPrice * line.quantity, currency),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                  )
                }
                IconButton(onClick = {
                  if (line.quantity > 1) cart[idx] = line.copy(quantity = line.quantity - 1)
                  else cart.removeAt(idx)
                }) {
                  Icon(if (line.quantity > 1) Icons.Default.Remove else Icons.Default.Delete, contentDescription = "Decrease")
                }
                Text("${line.quantity}", style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = { cart[idx] = line.copy(quantity = line.quantity + 1) }) {
                  Icon(Icons.Default.Add, contentDescription = "Increase")
                }
              }
            }
          }
        }
      }

      OutlinedTextField(
        value = discountInput,
        onValueChange = onDiscountInputChange,
        label = { Text("Discount ($currency)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      selectedCustomer?.takeIf { it.loyaltyPoints >= 10 }?.let { cust ->
        TextButton(onClick = { onRedeemPoints(cust, cust.loyaltyPoints.coerceAtMost(50)) }) {
          Text("Redeem up to ${cust.loyaltyPoints.coerceAtMost(50)} Loyalty Pts")
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("Subtotal", style = MaterialTheme.typography.bodyMedium)
          Text(ElvoraFormat.money(subtotal, currency), style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily))
        }
        if (serviceCharge > 0) {
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Service Charge ($serviceChargePercent%)", style = MaterialTheme.typography.bodyMedium)
            Text(ElvoraFormat.money(serviceCharge, currency), style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily))
          }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("VAT ($taxPercent%)", style = MaterialTheme.typography.bodyMedium)
          Text(ElvoraFormat.money(vatAmount, currency), style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("Grand Total", style = MaterialTheme.typography.titleLarge)
          Text(
            ElvoraFormat.money(grandTotal, currency),
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          enabled = cart.isNotEmpty(),
          onClick = onSendKot,
          modifier = Modifier.weight(1f).height(48.dp).testTag("pos_send_kot_button"),
        ) {
          Text("Send KOT")
        }
        Button(
          enabled = cart.isNotEmpty(),
          onClick = onPayBill,
          modifier = Modifier.weight(1.2f).height(48.dp).testTag("pos_checkout_button"),
        ) {
          Text("Pay & Bill")
        }
      }
    }
  }
}

@Composable
fun DishCustomizationDialog(
  dish: MenuItemEntity,
  currency: String,
  onDismiss: () -> Unit,
  onAdd: (CartItemInput) -> Unit,
) {
  val variants = remember(dish.id, dish.variantsSpec) {
    dish.variantsSpec.split(",").mapNotNull { entry ->
      val p = entry.split(":")
      if (p.size == 2) p[0].trim() to (p[1].trim().toDoubleOrNull() ?: 0.0) else null
    }
  }
  val addons = remember(dish.id, dish.addonsSpec) {
    dish.addonsSpec.split(",").mapNotNull { entry ->
      val p = entry.split(":")
      if (p.size == 2) p[0].trim() to (p[1].trim().toDoubleOrNull() ?: 0.0) else null
    }
  }
  var selectedVariant by remember(dish.id) { mutableStateOf(variants.firstOrNull()) }
  val selectedAddons = remember(dish.id) { mutableStateListOf<Pair<String, Double>>() }
  var quantity by remember(dish.id) { mutableStateOf(1) }
  var notes by remember(dish.id) { mutableStateOf("") }

  val unitPrice = dish.priceNpr * (1.0 - dish.discountPercent / 100.0) +
    (selectedVariant?.second ?: 0.0) +
    selectedAddons.sumOf { it.second }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(dish.name) },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(dish.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (variants.isNotEmpty()) {
          Text("Select Size / Style", style = MaterialTheme.typography.labelLarge)
          variants.forEach { variant ->
            Row(verticalAlignment = Alignment.CenterVertically) {
              RadioButton(selected = selectedVariant == variant, onClick = { selectedVariant = variant })
              Text("${variant.first} (${if (variant.second >= 0) "+" else ""}${ElvoraFormat.money(variant.second, currency)})")
            }
          }
        }
        if (addons.isNotEmpty()) {
          Text("Add-ons & Extras", style = MaterialTheme.typography.labelLarge)
          addons.forEach { addon ->
            val checked = selectedAddons.contains(addon)
            Row(verticalAlignment = Alignment.CenterVertically) {
              Checkbox(
                checked = checked,
                onCheckedChange = { if (it) selectedAddons.add(addon) else selectedAddons.remove(addon) },
              )
              Text("${addon.first} (+${ElvoraFormat.money(addon.second, currency)})")
            }
          }
        }
        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Special instructions (e.g., no garlic, less spicy)") },
          modifier = Modifier.fillMaxWidth(),
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          Text("Quantity:", style = MaterialTheme.typography.labelLarge)
          IconButton(onClick = { if (quantity > 1) quantity-- }) { Icon(Icons.Default.Remove, contentDescription = "Decrease") }
          Text("$quantity", style = MaterialTheme.typography.titleLarge)
          IconButton(onClick = { quantity++ }) { Icon(Icons.Default.Add, contentDescription = "Increase") }
        }
      }
    },
    confirmButton = {
      Button(onClick = {
        onAdd(
          CartItemInput(
            menuItem = dish,
            quantity = quantity,
            variantName = selectedVariant?.first.orEmpty(),
            variantExtraNpr = selectedVariant?.second ?: 0.0,
            addonsSummary = selectedAddons.joinToString(", ") { it.first },
            addonsExtraNpr = selectedAddons.sumOf { it.second },
            notes = notes,
          )
        )
      }) {
        Text("Add • ${ElvoraFormat.money(unitPrice * quantity, currency)}")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
