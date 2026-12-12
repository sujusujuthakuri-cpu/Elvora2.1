package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Loyalty
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SoupKitchen
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.TableRestaurant
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.OrderStatus
import com.example.data.model.TableStatus
import com.example.ui.ElvoraUiState
import com.example.ui.ElvoraViewModel
import com.example.ui.components.ChartBarPoint
import com.example.ui.components.ElvoraColorThemePicker
import com.example.ui.components.ElvoraEmptyState
import com.example.ui.components.ElvoraRevenueChart
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.ElvoraFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

private data class QuickLinkTile(
  val title: String,
  val route: String,
  val icon: ImageVector,
  val tint: Color,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
  state: ElvoraUiState,
  viewModel: ElvoraViewModel,
  onNavigateRoute: (String) -> Unit,
  onOpenQrCustomerMenu: () -> Unit,
  onOpenAlerts: () -> Unit,
  onOpenQuickCreate: () -> Unit,
) {
  val context = LocalContext.current
  val currency = state.restaurant?.currency ?: "NPR"
  val userName = state.currentUser?.name ?: "Owner"

  var searchQuery by rememberSaveable { mutableStateOf("") }
  var maskCurrency by rememberSaveable { mutableStateOf(false) }

  // Customizable Dashboard Section Toggles ("Edit Layout")
  var showEditLayout by remember { mutableStateOf(false) }
  var showFinanceKpis by rememberSaveable { mutableStateOf(true) }
  var showQuickLinks by rememberSaveable { mutableStateOf(true) }
  var showOrderKpis by rememberSaveable { mutableStateOf(true) }
  var showInventoryKpis by rememberSaveable { mutableStateOf(true) }
  var showChartSection by rememberSaveable { mutableStateOf(true) }
  var showSupportSection by rememberSaveable { mutableStateOf(true) }

  // Interactive Info & Support Modals
  var showSupportTicketDialog by remember { mutableStateOf(false) }
  var showAppearanceDialog by remember { mutableStateOf(false) }
  var infoModalTitle by remember { mutableStateOf<String?>(null) }
  var infoModalBody by remember { mutableStateOf("") }

  val nepalTimeZone = remember { TimeZone.getTimeZone("Asia/Kathmandu") }
  var currentTimeMillis by remember { mutableStateOf(System.currentTimeMillis()) }

  androidx.compose.runtime.LaunchedEffect(Unit) {
    while (true) {
      currentTimeMillis = System.currentTimeMillis()
      kotlinx.coroutines.delay(1000L)
    }
  }

  val greeting = remember(currentTimeMillis) {
    val cal = Calendar.getInstance(nepalTimeZone).apply { timeInMillis = currentTimeMillis }
    when (cal.get(Calendar.HOUR_OF_DAY)) {
      in 5..11 -> "Good Morning ☀️"
      in 12..16 -> "Good Afternoon 🌤️"
      else -> "Good Evening 🌙"
    }
  }

  val nepalTimeFormatted = remember(currentTimeMillis) {
    val sdf = SimpleDateFormat("hh:mm:ss a", Locale.getDefault()).apply { timeZone = nepalTimeZone }
    sdf.format(java.util.Date(currentTimeMillis))
  }

  val startOfToday = remember {
    Calendar.getInstance().apply {
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
  }

  val validOrders = remember(state.orders) {
    state.orders.filter { it.status != OrderStatus.CANCELLED.name }
  }
  val todayOrders = remember(validOrders, startOfToday) {
    validOrders.filter { it.createdAt >= startOfToday }
  }
  val todaysSales = remember(todayOrders) {
    todayOrders.sumOf { it.totalNpr }
  }
  val dailyAvgSales = remember(validOrders) {
    val byDay = validOrders.groupBy { it.createdAt / (24L * 60 * 60 * 1000) }
    if (byDay.isEmpty()) 0.0 else validOrders.sumOf { it.totalNpr } / byDay.size
  }
  val todaysIncome = remember(state.payments, startOfToday) {
    state.payments.filter { it.createdAt >= startOfToday && !it.isRefund }.sumOf { it.amountNpr }
  }
  val todaysPurchases = remember(state.stockMovements, startOfToday) {
    state.stockMovements.filter { it.type == "PURCHASE" && it.createdAt >= startOfToday }.sumOf { it.costNpr }
  }

  val activeOrdersCount = remember(validOrders) {
    validOrders.count { it.status !in listOf(OrderStatus.COMPLETED.name, OrderStatus.CANCELLED.name) }
  }
  val activeKotCount = remember(validOrders) {
    validOrders.count { it.status in listOf(OrderStatus.NEW.name, OrderStatus.ACCEPTED.name, OrderStatus.PREPARING.name) }
  }
  val activeGuests = remember(state.tables) {
    state.tables.filter { it.status == TableStatus.OCCUPIED.name }.sumOf { it.capacity }
  }
  val peakHourLabel = remember(validOrders) {
    if (validOrders.isEmpty()) "—"
    else {
      val cal = Calendar.getInstance()
      val peakHour = validOrders.groupBy {
        cal.timeInMillis = it.createdAt
        cal.get(Calendar.HOUR_OF_DAY)
      }.maxByOrNull { it.value.size }?.key ?: 13
      val suffix = if (peakHour >= 12) "PM" else "AM"
      val h12 = if (peakHour % 12 == 0) 12 else peakHour % 12
      "$h12 $suffix"
    }
  }

  val lowStockCount = remember(state.inventory) { state.inventory.count { it.currentStock <= it.minStockThreshold } }
  val stockValue = remember(state.inventory) { state.inventory.sumOf { it.currentStock * it.costPerUnitNpr } }
  val todaysConsumption = remember(state.stockMovements, state.inventory, startOfToday) {
    val costById = state.inventory.associateBy { it.id }
    state.stockMovements
      .filter { it.type == "RECIPE_DEDUCTION" && it.createdAt >= startOfToday }
      .sumOf { mov ->
        val unitCost = costById[mov.inventoryItemId]?.costPerUnitNpr ?: 0.0
        kotlin.math.abs(mov.quantityDelta) * unitCost
      }
  }

  fun moneyOrMask(amount: Double): String =
    if (maskCurrency) "$currency xxxx" else ElvoraFormat.money(amount, currency)

  val quickLinks = remember {
    listOf(
      QuickLinkTile("Table", "tables", Icons.Default.TableRestaurant, Color(0xFF4F46E5)),
      QuickLinkTile("Menu", "menu", Icons.Default.MenuBook, Color(0xFF10B981)),
      QuickLinkTile("Finance", "accounting", Icons.Default.AccountBalance, Color(0xFFF59E0B)),
      QuickLinkTile("Transactions", "orders", Icons.Default.CreditCard, Color(0xFF6366F1)),
      QuickLinkTile("Daybook", "accounting", Icons.Default.MenuBook, Color(0xFF7C3AED)),
      QuickLinkTile("Reports", "reports", Icons.Default.Assessment, Color(0xFF059669)),
      QuickLinkTile("Inventory", "inventory", Icons.Default.ShoppingCart, Color(0xFF0284C7)),
      QuickLinkTile("Stock Items", "inventory", Icons.Default.Inventory2, Color(0xFF0EA5E9)),
      QuickLinkTile("Stock History", "inventory", Icons.Default.Layers, Color(0xFF14B8A6)),
      QuickLinkTile("Customer", "customers", Icons.Default.Loyalty, Color(0xFF334155)),
      QuickLinkTile("Staff", "staff", Icons.Default.Badge, Color(0xFF475569)),
      QuickLinkTile("Setting", "settings", Icons.Default.Settings, Color(0xFF374151)),
    )
  }

  val filteredQuickLinks = remember(quickLinks, searchQuery) {
    if (searchQuery.isBlank()) quickLinks else quickLinks.filter { it.title.contains(searchQuery, ignoreCase = true) }
  }

  var chartMode by remember { mutableStateOf("7D") }
  val chartPoints = remember(validOrders, state.expenses, chartMode, startOfToday) {
    val dayMs = 24L * 60 * 60 * 1000
    val cal = Calendar.getInstance()
    val slots = if (chartMode == "7D") 7 else 6
    (slots - 1 downTo 0).map { offset ->
      if (chartMode == "7D") {
        val dayStart = startOfToday - offset * dayMs
        val dayEnd = dayStart + dayMs
        cal.timeInMillis = dayStart
        val label = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")[cal.get(Calendar.DAY_OF_WEEK) - 1]
        val rev = validOrders.filter { it.createdAt in dayStart until dayEnd }.sumOf { it.totalNpr }.toFloat()
        val exp = state.expenses.filter { it.createdAt in dayStart until dayEnd }.sumOf { it.amountNpr }.toFloat()
        ChartBarPoint(label, rev, exp)
      } else {
        val bucketMs = 4L * 60 * 60 * 1000
        val bStart = startOfToday + (5 - offset) * bucketMs
        val bEnd = bStart + bucketMs
        val hourLabel = "${(5 - offset) * 4}h"
        val rev = todayOrders.filter { it.createdAt in bStart until bEnd }.sumOf { it.totalNpr }.toFloat()
        val exp = state.expenses.filter { it.createdAt in bStart until bEnd }.sumOf { it.amountNpr }.toFloat()
        ChartBarPoint(hourLabel, rev, exp)
      }
    }
  }

  val bestSellers = remember(state.menuItems) {
    state.menuItems.sortedByDescending { it.soldCount }.take(4)
  }

  val promoPagerState = rememberPagerState(pageCount = { 3 })

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // 1. Greeting Header & Search
    item {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "$greeting • NPT $nepalTimeFormatted",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = "$userName 👋",
              style = MaterialTheme.typography.headlineLarge,
              fontWeight = FontWeight.ExtraBold,
            )
          }
          Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            StatusPill(
              text = state.activeBranch?.name ?: "Main Branch",
              color = MaterialTheme.colorScheme.secondary,
            )
            Surface(
              onClick = { showAppearanceDialog = true },
              color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
              shape = RoundedCornerShape(50),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
              modifier = Modifier.testTag("dash_theme_chip"),
            ) {
              Text(
                text = "Theme: ${state.colorTheme.title}",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }
        }

        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = { Text("Search modules, menu, reports...") },
          leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        )

        // 4 Top Shortcut Cards: Profile | QR | Show/Hide Rs. | Alerts
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          TopShortcutCard(
            label = "Profile",
            icon = Icons.Default.Person,
            iconTint = MaterialTheme.colorScheme.onSurface,
            onClick = { onNavigateRoute("settings") },
            modifier = Modifier.weight(1f),
          )
          TopShortcutCard(
            label = "Order Food",
            icon = Icons.Default.QrCode2,
            iconTint = Color(0xFFD97706),
            onClick = onOpenQrCustomerMenu,
            modifier = Modifier.weight(1f).testTag("dash_open_qr_menu"),
          )
          TopShortcutCard(
            label = if (maskCurrency) "Show $currency" else "Hide $currency",
            icon = if (maskCurrency) Icons.Default.Visibility else Icons.Default.VisibilityOff,
            iconTint = MaterialTheme.colorScheme.onSurface,
            onClick = { maskCurrency = !maskCurrency },
            modifier = Modifier.weight(1f).testTag("dash_toggle_mask"),
          )
          TopShortcutCard(
            label = "Alerts",
            icon = Icons.Default.Inbox,
            iconTint = Color(0xFFD97706),
            onClick = onOpenAlerts,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    // 2. Promo / Loyalty Highlight Carousel + POS/KDS Quick Triggers
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalPager(
          state = promoPagerState,
          pageSpacing = 10.dp,
        ) { page ->
          when (page) {
            0 -> PromoHighlightCard(
              headline = "Build Loyalty That Keeps Customers Coming Back 👋",
              actionLabel = "Open CRM & Rewards",
              accent = MaterialTheme.colorScheme.secondary,
              icon = Icons.Default.Loyalty,
              onClick = { onNavigateRoute("customers") },
            )
            1 -> PromoHighlightCard(
              headline = "Instant Kitchen KOT & Bar BOT Display Sync",
              actionLabel = "Open Kitchen ($activeKotCount active)",
              accent = Color(0xFFD97706),
              icon = Icons.Default.SoupKitchen,
              onClick = { onNavigateRoute("kds") },
            )
            else -> PromoHighlightCard(
              headline = "Fast POS Billing, Split Pay & eSewa / Khalti Ready",
              actionLabel = "Start POS Order",
              accent = MaterialTheme.colorScheme.primary,
              icon = Icons.Default.PointOfSale,
              onClick = { onNavigateRoute("pos") },
            )
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          repeat(3) { idx ->
            val selected = promoPagerState.currentPage == idx
            Box(
              modifier = Modifier
                .padding(horizontal = 3.dp)
                .height(6.dp)
                .width(if (selected) 20.dp else 6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline),
            )
          }
        }

        // Fast Operational Buttons preserving core POS/KDS shortcuts
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = { onNavigateRoute("pos") },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).testTag("dash_open_pos"),
          ) {
            Icon(Icons.Default.PointOfSale, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("New POS Order", maxLines = 1)
          }
          OutlinedButton(
            onClick = { onNavigateRoute("kds") },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).testTag("dash_open_kds"),
          ) {
            Icon(Icons.Default.SoupKitchen, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("KDS ($activeKotCount)", maxLines = 1)
          }
        }
      }
    }

    // 3. Finance KPIs
    if (showFinanceKpis) {
      item {
        SectionHeaderLine("Finance KPIs")
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricQuadCard(
              title = "Daily Average Sales",
              value = moneyOrMask(dailyAvgSales),
              icon = Icons.AutoMirrored.Filled.TrendingUp,
              badgeColor = Color(0xFF0284C7),
              onClick = { onNavigateRoute("reports") },
              modifier = Modifier.weight(1f),
            )
            MetricQuadCard(
              title = "Today's Sales",
              value = moneyOrMask(todaysSales),
              icon = Icons.AutoMirrored.Filled.TrendingUp,
              badgeColor = Color(0xFFD97706),
              onClick = { onNavigateRoute("orders") },
              modifier = Modifier.weight(1f),
            )
          }
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricQuadCard(
              title = "Today's Purchases",
              value = moneyOrMask(todaysPurchases),
              icon = Icons.Default.ShoppingCart,
              badgeColor = Color(0xFF059669),
              onClick = { onNavigateRoute("inventory") },
              modifier = Modifier.weight(1f),
            )
            MetricQuadCard(
              title = "Today's Income",
              value = moneyOrMask(todaysIncome),
              icon = Icons.Default.Payments,
              badgeColor = Color(0xFF7C3AED),
              onClick = { onNavigateRoute("accounting") },
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }

    // 4. Quick Links (4x3 Grid)
    if (showQuickLinks) {
      item {
        SectionHeaderLine("Quick Links")
        Spacer(Modifier.height(10.dp))
        if (filteredQuickLinks.isEmpty()) {
          ElvoraEmptyState("No matching module", "Try searching Table, Menu, Finance, or Inventory.")
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            filteredQuickLinks.chunked(4).forEach { rowItems ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                rowItems.forEach { tile ->
                  Card(
                    onClick = { onNavigateRoute(tile.route) },
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(14.dp),
                  ) {
                    Column(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp, horizontal = 4.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Icon(tile.icon, contentDescription = tile.title, tint = tile.tint, modifier = Modifier.size(24.dp))
                      Text(
                        text = tile.title,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                      )
                    }
                  }
                }
                repeat(4 - rowItems.size) {
                  Spacer(modifier = Modifier.weight(1f))
                }
              }
            }
          }
        }
      }
    }

    // 5. Order KPIs
    if (showOrderKpis) {
      item {
        SectionHeaderLine("Order KPIs")
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricQuadCard(
              title = "Active Orders",
              value = "$activeOrdersCount",
              icon = Icons.AutoMirrored.Filled.ReceiptLong,
              badgeColor = Color(0xFF0284C7),
              onClick = { onNavigateRoute("orders") },
              modifier = Modifier.weight(1f),
            )
            MetricQuadCard(
              title = "Active KOTs",
              value = "$activeKotCount",
              icon = Icons.Default.SoupKitchen,
              badgeColor = Color(0xFFD97706),
              onClick = { onNavigateRoute("kds") },
              modifier = Modifier.weight(1f),
            )
          }
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricQuadCard(
              title = "Active Guests",
              value = "$activeGuests",
              icon = Icons.Default.Groups,
              badgeColor = Color(0xFF059669),
              onClick = { onNavigateRoute("tables") },
              modifier = Modifier.weight(1f),
            )
            MetricQuadCard(
              title = "Peak Hour",
              value = peakHourLabel,
              icon = Icons.Default.Schedule,
              badgeColor = Color(0xFF7C3AED),
              onClick = { onNavigateRoute("reports") },
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }

    // 6. Inventory KPIs + Edit Layout pill button
    if (showInventoryKpis) {
      item {
        SectionHeaderLine("Inventory KPIs")
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricQuadCard(
              title = "Today's Consumption",
              value = moneyOrMask(todaysConsumption),
              icon = Icons.Default.Layers,
              badgeColor = Color(0xFF0284C7),
              onClick = { onNavigateRoute("inventory") },
              modifier = Modifier.weight(1f),
            )
            MetricQuadCard(
              title = "Low Stock Items",
              value = "$lowStockCount",
              icon = Icons.Default.Warning,
              badgeColor = if (lowStockCount > 0) MaterialTheme.colorScheme.error else Color(0xFFD97706),
              onClick = { onNavigateRoute("inventory") },
              modifier = Modifier.weight(1f),
            )
          }
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricQuadCard(
              title = "Current Stock Value",
              value = moneyOrMask(stockValue),
              icon = Icons.Default.Inventory2,
              badgeColor = Color(0xFF059669),
              onClick = { onNavigateRoute("inventory") },
              modifier = Modifier.weight(1f),
            )
            MetricQuadCard(
              title = "Today's Purchase",
              value = moneyOrMask(todaysPurchases),
              icon = Icons.Default.ShoppingCart,
              badgeColor = Color(0xFF7C3AED),
              onClick = { onNavigateRoute("inventory") },
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }

    // Edit Layout Pill Button
    item {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Surface(
          onClick = { showEditLayout = true },
          color = Color(0xFF1E293B),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.testTag("dash_edit_layout"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(Icons.Default.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            Text("Edit Layout", color = Color.White, style = MaterialTheme.typography.labelLarge)
          }
        }
      }
    }

    // 7. Interactive Sales vs Expense Chart + Top Dishes
    if (showChartSection) {
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text("Sales vs Expense Analytics", style = MaterialTheme.typography.titleLarge)
                Text(
                  "Revenue bars • Expense trend",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = chartMode == "7D", onClick = { chartMode = "7D" }, label = { Text("7D") })
                FilterChip(selected = chartMode == "TODAY", onClick = { chartMode = "TODAY" }, label = { Text("Today") })
              }
            }
            ElvoraRevenueChart(
              points = chartPoints,
              primaryColor = MaterialTheme.colorScheme.primary,
              secondaryColor = MaterialTheme.colorScheme.secondary,
            )
          }
        }
      }

      if (bestSellers.isNotEmpty()) {
        item { SectionHeaderLine("Best-Selling Items") }
        items(bestSellers, key = { it.id }) { dish ->
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              if (!dish.customImageUri.isNullOrBlank()) {
                AsyncImage(
                  model = dish.customImageUri,
                  contentDescription = dish.name,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)),
                )
              } else {
                Image(
                  painter = painterResource(id = ElvoraFormat.dishDrawableForKey(dish.imageKey)),
                  contentDescription = dish.name,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)),
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(dish.name, style = MaterialTheme.typography.titleMedium)
                Text(
                  "${moneyOrMask(dish.priceNpr)} • ${dish.station}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              StatusPill("${dish.soldCount} sold", MaterialTheme.colorScheme.primary)
            }
          }
        }
      }
    }

    // 8. ELVORA Support Section (Royal Blue Banner Card matching Screenshot 1)
    if (showSupportSection) {
      item {
        SectionHeaderLine("ELVORA Support")
        Spacer(Modifier.height(10.dp))
        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        ) {
          Column {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .background(
                  Brush.horizontalGradient(listOf(Color(0xFF1E40AF), Color(0xFF2563EB)))
                )
                .padding(18.dp),
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  Icon(Icons.Default.SupportAgent, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                  Text("ELVORA SUPPORT", color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.labelMedium)
                }
                Text("We're here to help you 👋", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
              }
            }

            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
              ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box {
                      Image(
                        painter = painterResource(id = R.drawable.elvora_brand_logo),
                        contentDescription = "ELVORA Support Desk",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                          .size(48.dp)
                          .clip(CircleShape)
                          .background(Color(0xFFFCF8ED))
                          .padding(4.dp),
                      )
                      Box(
                        modifier = Modifier
                          .size(12.dp)
                          .clip(CircleShape)
                          .background(Color(0xFF10B981))
                          .align(Alignment.BottomEnd),
                      )
                    }
                    Column {
                      Text("ELVORA Hospitality Desk", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                      Text("+977 9802853066", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                  }
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                      onClick = { showSupportTicketDialog = true },
                      colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF15803D)),
                      shape = RoundedCornerShape(10.dp),
                      modifier = Modifier.weight(1f),
                    ) {
                      Icon(Icons.Default.SupportAgent, contentDescription = null, modifier = Modifier.size(17.dp))
                      Spacer(Modifier.width(6.dp))
                      Text("Send Support Ticket", maxLines = 1)
                    }
                    OutlinedButton(
                      onClick = {
                        runCatching {
                          context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:+9779802853066")))
                        }.onFailure {
                          viewModel.showBanner("Dial +977 9802853066 for priority assistance.")
                        }
                      },
                      shape = RoundedCornerShape(10.dp),
                    ) {
                      Icon(Icons.Default.Call, contentDescription = "Call ELVORA Support")
                    }
                  }
                }
              }

              Text("TALK TO SALES", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  Box(
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF0284C7).copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = Color(0xFF0284C7), modifier = Modifier.size(20.dp))
                  }
                  Column {
                    Text("ELVORA Enterprise Sales", style = MaterialTheme.typography.titleMedium)
                    Text("Multi-branch & custom POS plans", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                }
                TextButton(onClick = { onNavigateRoute("subscriptions") }) { Text("Plans") }
              }
            }
          }
        }
      }
    }

    // 9. ELVORA Info & Utilities Card (Matching Screenshot 5)
    item {
      SectionHeaderLine("ELVORA")
      Spacer(Modifier.height(10.dp))
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(16.dp),
      ) {
        Column {
          ElvoraMenuRow(Icons.Default.Info, "About ELVORA") {
            infoModalTitle = "About ELVORA"
            infoModalBody = "ELVORA v3.32.0 is a complete Restaurant Management, POS, Billing, Digital QR Menu, KOT/BOT Kitchen Display, Inventory & Accounting platform tailored for hospitality businesses in Nepal (NPR)."
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
          ElvoraMenuRow(Icons.Default.ThumbUp, "Support & Feedback") { showSupportTicketDialog = true }
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
          ElvoraMenuRow(Icons.Default.NewReleases, "Release Notes") {
            infoModalTitle = "ELVORA Release Notes (v3.32.0)"
            infoModalBody = "• Refreshed Home KPIs, Quick Links & Raised Quick-Create Hub\n• Privacy Toggle (Hide/Show Currency)\n• Auto-recipe stock deduction & supplier credit settlement\n• Separate Food KOT & Beverage BOT Kitchen Displays\n• PDF Tax Invoices, QR Standee Bulk Prints & CSV Exports"
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
          ElvoraMenuRow(Icons.Default.PlayCircleOutline, "Tutorials & Workflow") {
            infoModalTitle = "Quick Start Guide"
            infoModalBody = "1. Tap the center Grid button (+) anytime to create dishes, add stock, or open a new POS/Delivery order.\n2. Open Order Food (QR Menu) so guests can place orders with sound notifications.\n3. Tap Kitchen KDS to advance tickets from Preparing to Ready with sound alerts."
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
          ElvoraMenuRow(
            icon = Icons.Default.DarkMode,
            label = "Appearance (${state.colorTheme.title})",
            badgeText = if (state.darkMode) "Dark" else "Light",
            badgeColor = MaterialTheme.colorScheme.primary,
          ) {
            showAppearanceDialog = true
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
          ElvoraMenuRow(Icons.AutoMirrored.Filled.HelpOutline, "FAQs") {
            infoModalTitle = "Frequently Asked Questions"
            infoModalBody = "• Can I run multiple branches?\nYes! Add branches under Settings > Restaurant Branches.\n\n• How do QR orders reach the kitchen?\nCustomer QR orders immediately create Food KOT & Bar BOT tickets on KDS."
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
          ElvoraMenuRow(
            icon = Icons.Default.WorkspacePremium,
            label = "Subscription Plan",
            badgeText = state.restaurant?.subscriptionStatus ?: "ACTIVE",
            badgeColor = Color(0xFF15803D),
          ) {
            onNavigateRoute("subscriptions")
          }
        }
      }

      Spacer(Modifier.height(14.dp))
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(16.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(
            modifier = Modifier
              .weight(1f)
              .clickable { showSupportTicketDialog = true }
              .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(Icons.Default.SupportAgent, contentDescription = "Support", tint = MaterialTheme.colorScheme.secondary)
            Text("Feedback", style = MaterialTheme.typography.bodyMedium)
          }
          Column(
            modifier = Modifier
              .weight(1f)
              .clickable { onNavigateRoute("reports") }
              .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(Icons.Default.Assessment, contentDescription = "Export Reports", tint = MaterialTheme.colorScheme.tertiary)
            Text("BI Reports", style = MaterialTheme.typography.bodyMedium)
          }
          Column(
            modifier = Modifier
              .weight(1f)
              .clickable {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                  type = "text/plain"
                  putExtra(Intent.EXTRA_TEXT, "Manage your restaurant seamlessly with ELVORA POS, Kitchen Display & Digital QR Menu!")
                }
                runCatching {
                  context.startActivity(Intent.createChooser(shareIntent, "Share ELVORA"))
                }.onFailure {
                  viewModel.showBanner("ELVORA Restaurant OS — Share link copied.")
                }
              }
              .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(Icons.Default.Share, contentDescription = "Share App", tint = Color(0xFF0284C7))
            Text("Share App", style = MaterialTheme.typography.bodyMedium)
          }
        }
      }

      Spacer(Modifier.height(14.dp))
      Column(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text("Our Promise", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(16.dp))
            Text("100% Safe & Secure", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(Icons.Default.CloudDone, contentDescription = null, tint = Color(0xFF6366F1), modifier = Modifier.size(16.dp))
            Text("Real-Time Data Sync", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
      }
    }
  }

  // Edit Layout Dialog
  if (showEditLayout) {
    AlertDialog(
      onDismissRequest = { showEditLayout = false },
      title = { Text("Customize Home Layout") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          LayoutToggleRow("Finance KPIs", showFinanceKpis) { showFinanceKpis = it }
          LayoutToggleRow("Quick Links Grid", showQuickLinks) { showQuickLinks = it }
          LayoutToggleRow("Order KPIs", showOrderKpis) { showOrderKpis = it }
          LayoutToggleRow("Inventory KPIs", showInventoryKpis) { showInventoryKpis = it }
          LayoutToggleRow("Sales vs Expense Chart", showChartSection) { showChartSection = it }
          LayoutToggleRow("ELVORA Support Card", showSupportSection) { showSupportSection = it }
        }
      },
      confirmButton = {
        Button(onClick = { showEditLayout = false }) { Text("Done") }
      },
    )
  }

  // Support Ticket Dialog
  if (showSupportTicketDialog) {
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showSupportTicketDialog = false },
      title = { Text("ELVORA Priority Support") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("How can we help?") }, minLines = 3, modifier = Modifier.fillMaxWidth())
        }
      },
      confirmButton = {
        Button(onClick = {
          if (subject.isNotBlank()) {
            viewModel.submitSupportTicket(subject, message)
            showSupportTicketDialog = false
          }
        }) { Text("Submit Ticket") }
      },
      dismissButton = { TextButton(onClick = { showSupportTicketDialog = false }) { Text("Cancel") } },
    )
  }

  // Informational Dialog (About / Release Notes / Tutorials / FAQs)
  infoModalTitle?.let { title ->
    AlertDialog(
      onDismissRequest = { infoModalTitle = null },
      title = { Text(title) },
      text = { Text(infoModalBody, style = MaterialTheme.typography.bodyMedium) },
      confirmButton = { TextButton(onClick = { infoModalTitle = null }) { Text("Close") } },
    )
  }

  // Color Theme & Appearance Picker Dialog
  if (showAppearanceDialog) {
    AlertDialog(
      onDismissRequest = { showAppearanceDialog = false },
      title = { Text("ELVORA Color Theme & Mode") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Dark Luxury Mode", style = MaterialTheme.typography.titleMedium)
              Text("Switch between bright daylight & luxury dark", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = state.darkMode, onCheckedChange = { viewModel.toggleDarkMode(it) })
          }
          HorizontalDivider()
          Text("Choose Brand Palette", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
          ElvoraColorThemePicker(
            selectedTheme = state.colorTheme,
            darkMode = state.darkMode,
            onSelectTheme = { viewModel.setColorTheme(it) },
          )
        }
      },
      confirmButton = {
        Button(onClick = { showAppearanceDialog = false }) { Text("Done") }
      },
    )
  }
}

@Composable
private fun TopShortcutCard(
  label: String,
  icon: ImageVector,
  iconTint: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    onClick = onClick,
    modifier = modifier,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
    shape = RoundedCornerShape(14.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 12.dp, horizontal = 4.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(icon, contentDescription = label, tint = iconTint, modifier = Modifier.size(22.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun PromoHighlightCard(
  headline: String,
  actionLabel: String,
  accent: Color,
  icon: ImageVector,
  onClick: () -> Unit,
) {
  Card(
    onClick = onClick,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = headline,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        StatusPill(text = actionLabel, color = accent)
      }
      Box(
        modifier = Modifier
          .size(60.dp)
          .clip(RoundedCornerShape(16.dp))
          .background(accent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = actionLabel, tint = accent, modifier = Modifier.size(32.dp))
      }
    }
  }
}

@Composable
private fun SectionHeaderLine(title: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    HorizontalDivider(
      modifier = Modifier.weight(1f),
      color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
    )
  }
}

@Composable
private fun MetricQuadCard(
  title: String,
  value: String,
  icon: ImageVector,
  badgeColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    onClick = onClick,
    modifier = modifier,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
    shape = RoundedCornerShape(16.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f).padding(end = 6.dp),
        )
        Box(
          modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(badgeColor.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(icon, contentDescription = title, tint = badgeColor, modifier = Modifier.size(17.dp))
        }
      }
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge.copy(
          fontFamily = JetBrainsMonoFontFamily,
          fontWeight = FontWeight.Bold,
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun ElvoraMenuRow(
  icon: ImageVector,
  label: String,
  badgeText: String? = null,
  badgeColor: Color = MaterialTheme.colorScheme.secondary,
  onClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .padding(horizontal = 16.dp, vertical = 14.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
      Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
      if (badgeText != null) {
        StatusPill(badgeText, badgeColor)
      }
    }
    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
  }
}

@Composable
private fun LayoutToggleRow(
  label: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(label, style = MaterialTheme.typography.bodyLarge)
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}
