package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Loyalty
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SoupKitchen
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TableRestaurant
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.OrderType
import com.example.data.model.StaffRole
import com.example.ui.components.ElvoraLiveOrderNotificationBanner
import com.example.ui.components.ElvoraLogoMark
import com.example.ui.components.StatusPill
import com.example.ui.screens.AccountingScreen
import com.example.ui.screens.CustomerQrMenuScreen
import com.example.ui.screens.CustomersLoyaltyScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.KitchenDisplayScreen
import com.example.ui.screens.MenuManagementScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.PosBillingScreen
import com.example.ui.screens.QrStudioScreen
import com.example.ui.screens.ReportsAnalyticsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StaffManagementScreen
import com.example.ui.screens.SubscriptionsScreen
import com.example.ui.screens.SuperAdminScreen
import com.example.ui.screens.TablesManagementScreen
import com.example.util.ElvoraFormat
import kotlinx.coroutines.launch

data class ElvoraNavDestination(
  val route: String,
  val label: String,
  val icon: ImageVector,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ElvoraAppShell(
  state: ElvoraUiState,
  viewModel: ElvoraViewModel,
) {
  val user = state.currentUser ?: return
  val role = remember(user.role) {
    StaffRole.entries.firstOrNull { it.name == user.role } ?: StaffRole.WAITER
  }

  // Dedicated Customer-Facing Digital QR Menu Mode
  state.qrCustomerModeTable?.let { qrTable ->
    CustomerQrMenuScreen(
      table = qrTable,
      state = state,
      viewModel = viewModel,
      onExit = { viewModel.closeCustomerQrMenu() },
    )
    return
  }

  val navItems = remember(role) {
    buildList {
      add(ElvoraNavDestination("dashboard", "Home", Icons.Default.Dashboard))
      if (role.canAccessPos()) add(ElvoraNavDestination("pos", "POS & Billing", Icons.Default.PointOfSale))
      add(ElvoraNavDestination("orders", "Orders", Icons.AutoMirrored.Filled.ReceiptLong))
      if (role.canAccessKds()) add(ElvoraNavDestination("kds", "Kitchen KDS", Icons.Default.SoupKitchen))
      if (role.canAccessPos()) add(ElvoraNavDestination("tables", "Tables & Floor", Icons.Default.TableRestaurant))
      if (role.canManageMenu()) add(ElvoraNavDestination("menu", "Menu Manager", Icons.Default.RestaurantMenu))
      if (role.canAccessPos()) add(ElvoraNavDestination("qr", "QR Menu Studio", Icons.Default.QrCode2))
      if (role.canManageInventory()) add(ElvoraNavDestination("inventory", "Inventory", Icons.Default.Inventory2))
      if (role.canAccessAccounting()) add(ElvoraNavDestination("accounting", "Accounting", Icons.Default.AccountBalance))
      if (role.canManageStaff()) add(ElvoraNavDestination("staff", "Staff & Roles", Icons.Default.Badge))
      if (role.canAccessPos()) add(ElvoraNavDestination("customers", "Customers", Icons.Default.Loyalty))
      if (role.canAccessReports()) add(ElvoraNavDestination("reports", "Reports & BI", Icons.Default.Assessment))
      if (role.canManageSettings()) add(ElvoraNavDestination("subscriptions", "Subscriptions", Icons.Default.WorkspacePremium))
      if (role.canManageSettings()) add(ElvoraNavDestination("settings", "Settings", Icons.Default.Settings))
      if (role.isSuperAdmin()) add(ElvoraNavDestination("superadmin", "Super Admin", Icons.Default.AdminPanelSettings))
    }
  }

  var currentRoute by remember(user.id) {
    mutableStateOf(
      when (role) {
        StaffRole.KITCHEN_STAFF -> "kds"
        StaffRole.SUPER_ADMIN -> "superadmin"
        else -> "dashboard"
      }
    )
  }
  var preferredOrderType by remember { mutableStateOf(OrderType.DINE_IN) }

  BackHandler(enabled = currentRoute != "dashboard" && role != StaffRole.SUPER_ADMIN) {
    currentRoute = "dashboard"
  }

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

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(state.bannerMessage) {
    state.bannerMessage?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      viewModel.clearBanner()
    }
  }

  val drawerState = rememberDrawerState(DrawerValue.Closed)
  val scope = rememberCoroutineScope()
  var showBranchMenu by remember { mutableStateOf(false) }
  var showNotificationsDialog by remember { mutableStateOf(false) }
  var showQuickCreateSheet by remember { mutableStateOf(false) }
  val unreadNotifs = state.notifications.count { !it.isRead }

  val userInitials = remember(user.name) {
    user.name.trim().split(" ").filter { it.isNotBlank() }.take(2)
      .joinToString("") { it.first().uppercaseChar().toString() }.ifBlank { "EL" }
  }

  val navigateTo: (String) -> Unit = { route ->
    if (route != "pos") preferredOrderType = OrderType.DINE_IN
    currentRoute = route
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isWideScreen = maxWidth >= 880.dp

    if (isWideScreen) {
      Row(modifier = Modifier.fillMaxSize()) {
        Surface(
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 1.dp,
          modifier = Modifier
            .width(250.dp)
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding(),
        ) {
          ElvoraSidebarContent(
            userName = user.name,
            roleLabel = role.label,
            navItems = navItems,
            currentRoute = currentRoute,
            onSelectRoute = navigateTo,
            onSignOut = { viewModel.signOut() },
          )
        }

        Scaffold(
          snackbarHost = { SnackbarHost(snackbarHostState) },
          topBar = {
            TopAppBar(
              title = { Text(navItems.firstOrNull { it.route == currentRoute }?.label ?: "ELVORA") },
              colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
              actions = {
                OutlinedButton(
                  onClick = { showQuickCreateSheet = true },
                  modifier = Modifier.padding(end = 6.dp),
                ) {
                  Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Quick Create")
                }
                Box {
                  TextButton(onClick = { showBranchMenu = true }) {
                    Icon(Icons.Default.Storefront, contentDescription = "Branch", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(state.activeBranch?.name ?: "Branch")
                  }
                  DropdownMenu(expanded = showBranchMenu, onDismissRequest = { showBranchMenu = false }) {
                    state.branches.forEach { br ->
                      DropdownMenuItem(
                        text = { Text(br.name) },
                        onClick = { viewModel.switchBranch(br); showBranchMenu = false },
                      )
                    }
                  }
                }
                IconButton(onClick = { viewModel.toggleDarkMode(!state.darkMode) }) {
                  Icon(
                    if (state.darkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                    contentDescription = "Toggle Theme",
                  )
                }
                IconButton(onClick = { showNotificationsDialog = true; viewModel.markNotificationsRead() }) {
                  BadgedBox(badge = { if (unreadNotifs > 0) Badge { Text("$unreadNotifs") } }) {
                    Icon(Icons.Default.Notifications, contentDescription = "Notifications")
                  }
                }
              },
            )
          },
          modifier = Modifier.weight(1f),
        ) { padding ->
          Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            ElvoraScreenBody(
              currentRoute = currentRoute,
              state = state,
              viewModel = viewModel,
              navItems = navItems,
              preferredOrderType = preferredOrderType,
              onNavigateRoute = navigateTo,
              onOpenNotifications = { showNotificationsDialog = true; viewModel.markNotificationsRead() },
              onOpenQuickCreate = { showQuickCreateSheet = true },
              onSignOut = { viewModel.signOut() },
            )
            ElvoraLiveOrderNotificationBanner(
              alert = state.liveOrderAlert,
              onDismiss = { viewModel.dismissLiveOrderAlert() },
              modifier = Modifier.align(Alignment.TopCenter),
            )
          }
        }
      }
    } else {
      ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
          ModalDrawerSheet(modifier = Modifier.width(290.dp)) {
            ElvoraSidebarContent(
              userName = user.name,
              roleLabel = role.label,
              navItems = navItems,
              currentRoute = currentRoute,
              onSelectRoute = { route ->
                navigateTo(route)
                scope.launch { drawerState.close() }
              },
              onSignOut = { viewModel.signOut() },
            )
          }
        },
      ) {
        val currentTitle = when (currentRoute) {
          "dashboard" -> "Home"
          "manage" -> "Manage"
          else -> navItems.firstOrNull { it.route == currentRoute }?.label ?: "ELVORA"
        }
        Scaffold(
          snackbarHost = { SnackbarHost(snackbarHostState) },
          topBar = {
            TopAppBar(
              navigationIcon = {
                IconButton(onClick = { scope.launch { drawerState.open() } }, modifier = Modifier.testTag("drawer_menu_button")) {
                  Icon(Icons.Default.Menu, contentDescription = "Open ELVORA Menu")
                }
              },
              title = {
                Column {
                  Text(currentTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                  Text(
                    state.restaurant?.name ?: "ELVORA",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              },
              colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
              actions = {
                Surface(
                  onClick = { if (role.canManageSettings()) navigateTo("settings") else navigateTo("manage") },
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.surface,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                  Text(
                    text = userInitials,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                  )
                }
                Spacer(Modifier.width(6.dp))
                Surface(
                  onClick = { showQuickCreateSheet = true },
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.surface,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                  Icon(
                    Icons.Default.Search,
                    contentDescription = "Quick Search",
                    modifier = Modifier.padding(7.dp).size(19.dp),
                  )
                }
                Spacer(Modifier.width(6.dp))
                Surface(
                  onClick = { showNotificationsDialog = true; viewModel.markNotificationsRead() },
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.surface,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                  modifier = Modifier.padding(end = 8.dp),
                ) {
                  BadgedBox(
                    badge = { if (unreadNotifs > 0) Badge { Text("$unreadNotifs") } },
                    modifier = Modifier.padding(7.dp),
                  ) {
                    Icon(Icons.Default.Notifications, contentDescription = "Notifications", modifier = Modifier.size(19.dp))
                  }
                }
              },
            )
          },
          bottomBar = {
            val orderRoute = if (role == StaffRole.KITCHEN_STAFF) "kds" else "orders"
            val analyticsRoute = if (role.canAccessReports()) "reports" else if (role.canAccessKds()) "kds" else "tables"
            ElvoraSaasBottomBar(
              currentRoute = currentRoute,
              orderRoute = orderRoute,
              analyticsRoute = analyticsRoute,
              analyticsLabel = if (role.canAccessReports()) "Analytics" else "Kitchen",
              onSelectRoute = navigateTo,
              onOpenQuickCreate = { showQuickCreateSheet = true },
            )
          },
        ) { padding ->
          Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            ElvoraScreenBody(
              currentRoute = currentRoute,
              state = state,
              viewModel = viewModel,
              navItems = navItems,
              preferredOrderType = preferredOrderType,
              onNavigateRoute = navigateTo,
              onOpenNotifications = { showNotificationsDialog = true; viewModel.markNotificationsRead() },
              onOpenQuickCreate = { showQuickCreateSheet = true },
              onSignOut = { viewModel.signOut() },
            )
            ElvoraLiveOrderNotificationBanner(
              alert = state.liveOrderAlert,
              onDismiss = { viewModel.dismissLiveOrderAlert() },
              modifier = Modifier.align(Alignment.TopCenter),
            )
          }
        }
      }
    }
  }

  if (showQuickCreateSheet) {
    ElvoraQuickCreateModal(
      role = role,
      onDismiss = { showQuickCreateSheet = false },
      onNavigate = { route, orderType ->
        showQuickCreateSheet = false
        if (orderType != null) preferredOrderType = orderType
        currentRoute = route
      },
      onOpenQrMenu = {
        showQuickCreateSheet = false
        val firstTable = state.tables.firstOrNull()
        if (firstTable != null) viewModel.openCustomerQrMenu(firstTable) else currentRoute = "qr"
      },
      onOpenQrScanner = {
        showQuickCreateSheet = false
        viewModel.openQrScanner()
      },
    )
  }

  if (showNotificationsDialog) {
    AlertDialog(
      onDismissRequest = { showNotificationsDialog = false },
      title = { Text("ELVORA Real-Time Alerts") },
      text = {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (state.notifications.isEmpty()) {
            Text("No notifications yet.")
          } else {
            state.notifications.take(20).forEach { notif ->
              Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(10.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(notif.title, style = MaterialTheme.typography.titleMedium)
                    Text(notif.message, style = MaterialTheme.typography.bodyMedium)
                    Text(ElvoraFormat.dateTime(notif.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                  IconButton(onClick = { viewModel.deleteNotification(notif.id) }) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete Alert", tint = MaterialTheme.colorScheme.error)
                  }
                }
              }
            }
          }
        }
      },
      confirmButton = { TextButton(onClick = { showNotificationsDialog = false }) { Text("Close") } },
      dismissButton = {
        if (state.notifications.isNotEmpty()) {
          TextButton(onClick = { viewModel.clearNotifications() }) {
            Text("Clear All", color = MaterialTheme.colorScheme.error)
          }
        }
      },
    )
  }
}

@Composable
private fun ElvoraSaasBottomBar(
  currentRoute: String,
  orderRoute: String,
  analyticsRoute: String,
  analyticsLabel: String,
  onSelectRoute: (String) -> Unit,
  onOpenQuickCreate: () -> Unit,
) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .navigationBarsPadding(),
  ) {
    Surface(
      color = MaterialTheme.colorScheme.surface,
      shadowElevation = 10.dp,
      border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
      modifier = Modifier
        .fillMaxWidth()
        .height(64.dp)
        .align(Alignment.BottomCenter),
    ) {
      Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        BottomTabItem(
          label = "Home",
          selected = currentRoute == "dashboard",
          icon = if (currentRoute == "dashboard") Icons.Filled.Home else Icons.Outlined.Home,
          onClick = { onSelectRoute("dashboard") },
          modifier = Modifier.weight(1f).testTag("bottom_home"),
        )
        BottomTabItem(
          label = "Order",
          selected = currentRoute == orderRoute,
          icon = if (currentRoute == orderRoute) Icons.AutoMirrored.Filled.ReceiptLong else Icons.AutoMirrored.Outlined.ReceiptLong,
          onClick = { onSelectRoute(orderRoute) },
          modifier = Modifier.weight(1f).testTag("bottom_order"),
        )
        Spacer(modifier = Modifier.width(68.dp))
        BottomTabItem(
          label = analyticsLabel,
          selected = currentRoute == analyticsRoute,
          icon = if (currentRoute == analyticsRoute) Icons.Filled.Assessment else Icons.Outlined.Assessment,
          onClick = { onSelectRoute(analyticsRoute) },
          modifier = Modifier.weight(1f).testTag("bottom_analytics"),
        )
        BottomTabItem(
          label = "Manage",
          selected = currentRoute == "manage",
          icon = if (currentRoute == "manage") Icons.Filled.MoreHoriz else Icons.Outlined.MoreHoriz,
          onClick = { onSelectRoute("manage") },
          modifier = Modifier.weight(1f).testTag("bottom_manage"),
        )
      }
    }

    // Center Raised Quick-Create Tile (Matching Screenshot Center Grid-Plus Button)
    Surface(
      onClick = onOpenQuickCreate,
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.surface,
      shadowElevation = 8.dp,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
      modifier = Modifier
        .align(Alignment.TopCenter)
        .offset(y = (-12).dp)
        .size(50.dp)
        .testTag("quick_create_fab"),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = Icons.Default.GridView,
          contentDescription = "Quick Create Menu",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(25.dp),
        )
      }
    }
  }
}

@Composable
private fun BottomTabItem(
  label: String,
  selected: Boolean,
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(10.dp))
      .clickable(onClick = onClick)
      .padding(vertical = 6.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
    Spacer(Modifier.height(2.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = tint,
      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
      maxLines = 1,
    )
  }
}

private data class QuickActionSpec(
  val section: String,
  val label: String,
  val icon: ImageVector,
  val allowed: Boolean,
  val onClick: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ElvoraQuickCreateModal(
  role: StaffRole,
  onDismiss: () -> Unit,
  onNavigate: (String, OrderType?) -> Unit,
  onOpenQrMenu: () -> Unit,
  onOpenQrScanner: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var query by remember { mutableStateOf("") }

  val actions = remember(role) {
    listOf(
      QuickActionSpec("Menu", "Create Dishes", Icons.Default.Restaurant, role.canManageMenu()) { onNavigate("menu", null) },
      QuickActionSpec("Menu", "Create Category", Icons.Default.RestaurantMenu, role.canManageMenu()) { onNavigate("menu", null) },
      QuickActionSpec("Menu", "QR Sub Menu", Icons.Default.QrCode2, role.canAccessPos()) { onOpenQrMenu() },
      QuickActionSpec("Menu", "Scan Table QR", Icons.Default.QrCodeScanner, true) { onOpenQrScanner() },
      QuickActionSpec("Finance", "Add Income", Icons.Default.Receipt, role.canAccessAccounting()) { onNavigate("orders", null) },
      QuickActionSpec("Finance", "Add Expense", Icons.Default.Payments, role.canAccessAccounting()) { onNavigate("accounting", null) },
      QuickActionSpec("Finance", "Add Purchase", Icons.Default.ShoppingCart, role.canManageInventory()) { onNavigate("inventory", null) },
      QuickActionSpec("Inventory", "Stock Adjust", Icons.Default.SwapHoriz, role.canManageInventory()) { onNavigate("inventory", null) },
      QuickActionSpec("Inventory", "Create New Stock", Icons.Default.Inventory2, role.canManageInventory()) { onNavigate("inventory", null) },
      QuickActionSpec("Create Users", "Customer", Icons.Default.Loyalty, role.canAccessPos()) { onNavigate("customers", null) },
      QuickActionSpec("Create Users", "Supplier", Icons.Default.Storefront, role.canManageInventory()) { onNavigate("inventory", null) },
      QuickActionSpec("Create Users", "Staff", Icons.Default.PersonAdd, role.canManageStaff()) { onNavigate("staff", null) },
    ).filter { it.allowed }
  }

  val filtered = remember(actions, query) {
    if (query.isBlank()) actions else actions.filter {
      it.label.contains(query, ignoreCase = true) || it.section.contains(query, ignoreCase = true)
    }
  }
  val grouped = remember(filtered) { filtered.groupBy { it.section } }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.background,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        placeholder = { Text("Search here") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search actions") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
      )

      grouped.forEach { (section, sectionItems) ->
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(section, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
          val cols = if (sectionItems.size == 2) 2 else 3
          sectionItems.chunked(cols).forEach { rowItems ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              rowItems.forEach { act ->
                Card(
                  onClick = act.onClick,
                  modifier = Modifier.weight(1f),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                  shape = RoundedCornerShape(14.dp),
                ) {
                  Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(act.icon, contentDescription = act.label, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(22.dp))
                    Text(
                      text = act.label,
                      style = MaterialTheme.typography.bodySmall,
                      fontWeight = FontWeight.Medium,
                      textAlign = TextAlign.Center,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
              repeat(cols - rowItems.size) {
                Spacer(modifier = Modifier.weight(1f))
              }
            }
          }
        }
      }

      if (role.canAccessPos()) {
        Button(
          onClick = { onNavigate("pos", OrderType.DINE_IN) },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("quick_add_order"),
        ) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Add New Order", fontWeight = FontWeight.SemiBold)
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Card(
            onClick = { onNavigate("orders", null) },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.weight(1f),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 13.dp),
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Quick Billing", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelLarge)
            }
          }
          Card(
            onClick = { onNavigate("pos", OrderType.DELIVERY) },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.weight(1f),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 13.dp),
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Default.DeliveryDining, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Delivery Order", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ElvoraManageHubScreen(
  state: ElvoraUiState,
  viewModel: ElvoraViewModel,
  navItems: List<ElvoraNavDestination>,
  onNavigateRoute: (String) -> Unit,
  onSignOut: () -> Unit,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          ElvoraLogoMark(iconSize = 40.dp, showSubtitle = true)
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text(state.restaurant?.name ?: "ELVORA Restaurant", style = MaterialTheme.typography.titleLarge)
              Text("Active Branch: ${state.activeBranch?.name ?: "Main Branch"}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            StatusPill(state.restaurant?.subscriptionPlan ?: "ACTIVE", MaterialTheme.colorScheme.secondary)
          }
          if (state.branches.size > 1) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              state.branches.forEach { br ->
                val isSelected = br.id == state.activeBranch?.id
                OutlinedButton(onClick = { viewModel.switchBranch(br) }) {
                  Text(if (isSelected) "✓ ${br.name}" else br.name)
                }
              }
            }
          }
        }
      }
    }

    item {
      Text("All Workspace Modules", style = MaterialTheme.typography.titleLarge)
    }

    item {
      val moduleItems = navItems.filter { it.route != "dashboard" }
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column {
          moduleItems.forEachIndexed { idx, dest ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable { onNavigateRoute(dest.route) }
                .padding(horizontal = 16.dp, vertical = 14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                  modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(dest.icon, contentDescription = dest.label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                }
                Text(dest.label, style = MaterialTheme.typography.titleMedium)
              }
              Text("Open →", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            if (idx < moduleItems.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
          }
        }
      }
    }

    item {
      OutlinedButton(
        onClick = onSignOut,
        modifier = Modifier.fillMaxWidth().height(48.dp),
      ) {
        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Sign Out of ELVORA")
      }
    }
  }
}

@Composable
private fun ElvoraSidebarContent(
  userName: String,
  roleLabel: String,
  navItems: List<ElvoraNavDestination>,
  currentRoute: String,
  onSelectRoute: (String) -> Unit,
  onSignOut: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxHeight()
      .verticalScroll(rememberScrollState())
      .padding(12.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    ElvoraLogoMark(iconSize = 34.dp, showSubtitle = true, modifier = Modifier.padding(8.dp))
    StatusPill(
      text = "$userName • $roleLabel",
      color = MaterialTheme.colorScheme.primary,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    )
    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
    navItems.forEach { dest ->
      NavigationDrawerItem(
        selected = currentRoute == dest.route,
        onClick = { onSelectRoute(dest.route) },
        icon = { Icon(dest.icon, contentDescription = dest.label) },
        label = { Text(dest.label) },
        modifier = Modifier.testTag("nav_${dest.route}"),
      )
    }
    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
    NavigationDrawerItem(
      selected = false,
      onClick = onSignOut,
      icon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Sign Out") },
      label = { Text("Sign Out") },
      modifier = Modifier.testTag("nav_sign_out"),
    )
  }
}

@Composable
private fun ElvoraScreenBody(
  currentRoute: String,
  state: ElvoraUiState,
  viewModel: ElvoraViewModel,
  navItems: List<ElvoraNavDestination>,
  preferredOrderType: OrderType,
  onNavigateRoute: (String) -> Unit,
  onOpenNotifications: () -> Unit,
  onOpenQuickCreate: () -> Unit,
  onSignOut: () -> Unit,
) {
  Crossfade(
    targetState = currentRoute,
    animationSpec = tween(durationMillis = 150),
    label = "elvora_screen_crossfade",
  ) { route ->
    when (route) {
      "dashboard" -> DashboardScreen(
        state = state,
        viewModel = viewModel,
        onNavigateRoute = onNavigateRoute,
        onOpenQrCustomerMenu = {
          val firstTable = state.tables.firstOrNull()
          if (firstTable != null) viewModel.openCustomerQrMenu(firstTable)
          else onNavigateRoute("qr")
        },
        onOpenAlerts = onOpenNotifications,
        onOpenQuickCreate = onOpenQuickCreate,
      )
      "manage" -> ElvoraManageHubScreen(state, viewModel, navItems, onNavigateRoute, onSignOut)
      "pos" -> PosBillingScreen(state, viewModel, initialOrderType = preferredOrderType)
      "orders" -> OrdersScreen(state, viewModel)
      "kds" -> KitchenDisplayScreen(state, viewModel)
      "tables" -> TablesManagementScreen(state, viewModel, onOpenPos = { onNavigateRoute("pos") })
      "menu" -> MenuManagementScreen(state, viewModel)
      "qr" -> QrStudioScreen(state, viewModel)
      "inventory" -> InventoryScreen(state, viewModel)
      "accounting" -> AccountingScreen(state, viewModel)
      "staff" -> StaffManagementScreen(state, viewModel)
      "customers" -> CustomersLoyaltyScreen(state, viewModel)
      "reports" -> ReportsAnalyticsScreen(state, viewModel)
      "subscriptions" -> SubscriptionsScreen(state, viewModel)
      "settings" -> SettingsScreen(state, viewModel, onNavigateSubscriptions = { onNavigateRoute("subscriptions") })
      "superadmin" -> SuperAdminScreen(state, viewModel, onInspectDashboard = { onNavigateRoute("dashboard") })
      else -> DashboardScreen(state, viewModel, onNavigateRoute, {}, onOpenNotifications, onOpenQuickCreate)
    }
  }
}
