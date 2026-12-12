package com.example.ui

import android.content.Context
import android.media.ToneGenerator
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ElvoraDatabase
import com.example.data.model.AppNotificationEntity
import com.example.data.model.BranchEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.CustomerEntity
import com.example.data.model.DiningTableEntity
import com.example.data.model.ExpenseEntity
import com.example.data.model.InventoryItemEntity
import com.example.data.model.MenuItemEntity
import com.example.data.model.OrderEntity
import com.example.data.model.OrderItemEntity
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentTransactionEntity
import com.example.data.model.ReservationEntity
import com.example.data.model.RestaurantEntity
import com.example.data.model.StaffActivityLogEntity
import com.example.data.model.StaffRole
import com.example.data.model.StockMovementEntity
import com.example.data.model.SubscriptionPaymentEntity
import com.example.data.model.SubscriptionPlan
import com.example.data.model.SupplierEntity
import com.example.data.model.SupportTicketEntity
import com.example.data.model.TableStatus
import com.example.data.model.UserEntity
import com.example.data.repository.CartItemInput
import com.example.data.repository.ElvoraRepository
import com.example.ui.theme.ElvoraColorTheme
import com.example.util.ElvoraFormat
import com.example.util.ElvoraSystemNotifier
import com.example.util.ElvoraVoiceSoundEngine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LiveOrderAlert(
  val id: String,
  val orderNumber: String,
  val customerName: String,
  val tableDisplay: String,
  val itemsSummary: String,
  val totalFormatted: String,
  val statusLabel: String,
  val timestamp: Long = System.currentTimeMillis(),
)

data class CustomerQrSession(
  val table: DiningTableEntity?,
  val restaurantId: String,
  val branchId: String,
)

data class ElvoraUiState(
  val isBootstrapping: Boolean = true,
  val currentUser: UserEntity? = null,
  val restaurant: RestaurantEntity? = null,
  val branches: List<BranchEntity> = emptyList(),
  val activeBranch: BranchEntity? = null,
  val categories: List<CategoryEntity> = emptyList(),
  val menuItems: List<MenuItemEntity> = emptyList(),
  val tables: List<DiningTableEntity> = emptyList(),
  val reservations: List<ReservationEntity> = emptyList(),
  val orders: List<OrderEntity> = emptyList(),
  val orderItems: List<OrderItemEntity> = emptyList(),
  val payments: List<PaymentTransactionEntity> = emptyList(),
  val inventory: List<InventoryItemEntity> = emptyList(),
  val suppliers: List<SupplierEntity> = emptyList(),
  val stockMovements: List<StockMovementEntity> = emptyList(),
  val expenses: List<ExpenseEntity> = emptyList(),
  val customers: List<CustomerEntity> = emptyList(),
  val staff: List<UserEntity> = emptyList(),
  val staffLogs: List<StaffActivityLogEntity> = emptyList(),
  val notifications: List<AppNotificationEntity> = emptyList(),
  val allRestaurants: List<RestaurantEntity> = emptyList(),
  val allSubscriptionPayments: List<SubscriptionPaymentEntity> = emptyList(),
  val supportTickets: List<SupportTicketEntity> = emptyList(),
  val allUsers: List<UserEntity> = emptyList(),
  val darkMode: Boolean = false,
  val colorTheme: ElvoraColorTheme = ElvoraColorTheme.EMERALD_GOLD,
  val soundEnabled: Boolean = true,
  val authError: String? = null,
  val activeOtpHint: String? = null,
  val bannerMessage: String? = null,
  val liveOrderAlert: LiveOrderAlert? = null,
  val qrCustomerModeTable: DiningTableEntity? = null,
  val showQrScanner: Boolean = false,
  val customerQrSession: CustomerQrSession? = null,
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class ElvoraViewModel(
  private val repo: ElvoraRepository,
  private val voiceEngine: ElvoraVoiceSoundEngine,
  private val systemNotifier: ElvoraSystemNotifier,
) : ViewModel() {

  private val isBootstrapping = MutableStateFlow(true)
  private val currentUserFlow = MutableStateFlow<UserEntity?>(null)
  private val authError = MutableStateFlow<String?>(null)
  private val activeOtpHint = MutableStateFlow<String?>(null)
  private val bannerMessage = MutableStateFlow<String?>(null)
  private val liveOrderAlert = MutableStateFlow<LiveOrderAlert?>(null)
  private val qrCustomerTable = MutableStateFlow<DiningTableEntity?>(null)
  private val showQrScanner = MutableStateFlow(false)
  private val customerQrSession = MutableStateFlow<CustomerQrSession?>(null)

  init {
    viewModelScope.launch {
      repo.ensureSeeded()
      currentUserFlow.value = repo.getCurrentUser()
      isBootstrapping.value = false
    }
  }

  private val scopeKeyFlow = combine(
    currentUserFlow,
    customerQrSession,
    repo.activeRestaurantIdFlow,
    repo.activeBranchIdFlow,
  ) { user, qrSession, restId, branchId ->
    val resolvedRestId = qrSession?.restaurantId?.ifBlank { null }
      ?: user?.restaurantId
      ?: restId
      ?: "rest_elvora_kathmandu"
    val resolvedBranchId = qrSession?.branchId?.ifBlank { null }
      ?: user?.branchId
      ?: branchId
      ?: "br_durbar_marg"
    Triple(user, resolvedRestId, resolvedBranchId)
  }

  private val tenantDataFlow = scopeKeyFlow.flatMapLatest { scope ->
    if (scope == null) {
      flowOf(TenantBundle())
    } else {
      val (user, restId, branchId) = scope
      val primaryFlow = combine(
        repo.observeRestaurant(restId),
        repo.observeBranches(restId),
        repo.observeCategories(restId, branchId),
        repo.observeMenuItems(restId, branchId),
        repo.observeTables(restId, branchId),
      ) { rest, branches, cats, menu, tables ->
        val resolvedBranch = branches.firstOrNull { it.id == branchId } ?: branches.firstOrNull()
        TenantPart1(rest, branches, resolvedBranch, cats, menu, tables)
      }

      val opsFlow = combine(
        repo.observeReservations(restId, branchId),
        repo.observeOrders(restId, branchId),
        repo.observeOrderItems(restId, branchId),
        repo.observePayments(restId, branchId),
        repo.observeInventory(restId, branchId),
      ) { reservations, orders, orderItems, payments, inventory ->
        TenantPart2(reservations, orders, orderItems, payments, inventory)
      }

      val backOfficeFlow = combine(
        repo.observeSuppliers(restId, branchId),
        repo.observeStockMovements(restId, branchId),
        repo.observeExpenses(restId, branchId),
        repo.observeCustomers(restId),
        repo.observeStaff(restId),
      ) { suppliers, movements, expenses, customers, staff ->
        TenantPart3(suppliers, movements, expenses, customers, staff)
      }

      val adminFlow = combine(
        repo.observeStaffLogs(restId),
        repo.observeNotifications(restId, branchId),
        if (user?.role == StaffRole.SUPER_ADMIN.name) repo.observeAllRestaurants() else flowOf(emptyList()),
        if (user?.role == StaffRole.SUPER_ADMIN.name) repo.observeAllSubscriptionPayments() else repo.observeRestaurantSubscriptionPayments(restId),
        if (user?.role == StaffRole.SUPER_ADMIN.name) repo.observeAllSupportTickets() else repo.observeRestaurantSupportTickets(restId),
        if (user?.role == StaffRole.SUPER_ADMIN.name) repo.observeAllUsers() else flowOf(emptyList()),
      ) { values ->
        @Suppress("UNCHECKED_CAST")
        TenantPart4(
          logs = values[0] as List<StaffActivityLogEntity>,
          notifications = values[1] as List<AppNotificationEntity>,
          allRestaurants = values[2] as List<RestaurantEntity>,
          subPayments = values[3] as List<SubscriptionPaymentEntity>,
          supportTickets = values[4] as List<SupportTicketEntity>,
          allUsers = values[5] as List<UserEntity>,
        )
      }

      combine(primaryFlow, opsFlow, backOfficeFlow, adminFlow) { p1, p2, p3, p4 ->
        TenantBundle(p1, p2, p3, p4)
      }
    }
  }.debounce(25L)

  private val prefsFlow = combine(
    repo.darkModeFlow,
    repo.colorThemeFlow,
    repo.soundEnabledFlow,
  ) { dark, theme, sound -> PrefsState(dark, theme, sound) }

  private val transientFlow = combine(
    combine(isBootstrapping, authError, activeOtpHint, bannerMessage) { boot, err, otp, banner ->
      listOf(boot, err, otp, banner)
    },
    liveOrderAlert,
    qrCustomerTable,
    showQrScanner,
    customerQrSession,
  ) { base, alert, qrTbl, showScan, qrSess ->
    TransientState(
      bootstrapping = base[0] as Boolean,
      authError = base[1] as String?,
      otpHint = base[2] as String?,
      banner = base[3] as String?,
      liveOrderAlert = alert,
      qrTable = qrTbl,
      showScanner = showScan,
      customerQrSession = qrSess,
    )
  }

  val uiState: StateFlow<ElvoraUiState> = combine(
    currentUserFlow,
    tenantDataFlow,
    prefsFlow,
    transientFlow,
  ) { user, tenant, prefs, tr ->
    ElvoraUiState(
      isBootstrapping = tr.bootstrapping,
      currentUser = user,
      restaurant = tenant.p1.restaurant,
      branches = tenant.p1.branches,
      activeBranch = tenant.p1.activeBranch,
      categories = tenant.p1.categories,
      menuItems = tenant.p1.menuItems,
      tables = tenant.p1.tables,
      reservations = tenant.p2.reservations,
      orders = tenant.p2.orders,
      orderItems = tenant.p2.orderItems,
      payments = tenant.p2.payments,
      inventory = tenant.p2.inventory,
      suppliers = tenant.p3.suppliers,
      stockMovements = tenant.p3.movements,
      expenses = tenant.p3.expenses,
      customers = tenant.p3.customers,
      staff = tenant.p3.staff,
      staffLogs = tenant.p4.logs,
      notifications = tenant.p4.notifications,
      allRestaurants = tenant.p4.allRestaurants,
      allSubscriptionPayments = tenant.p4.subPayments,
      supportTickets = tenant.p4.supportTickets,
      allUsers = tenant.p4.allUsers,
      darkMode = prefs.darkMode,
      colorTheme = prefs.colorTheme,
      soundEnabled = prefs.soundEnabled,
      authError = tr.authError,
      activeOtpHint = tr.otpHint,
      bannerMessage = tr.banner,
      liveOrderAlert = tr.liveOrderAlert,
      qrCustomerModeTable = tr.qrTable,
      showQrScanner = tr.showScanner,
      customerQrSession = tr.customerQrSession,
    )
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ElvoraUiState())

  fun clearBanner() {
    bannerMessage.value = null
  }

  fun dismissLiveOrderAlert() {
    liveOrderAlert.value = null
  }

  fun clearAuthError() {
    authError.value = null
  }

  fun showBanner(msg: String) {
    bannerMessage.value = msg
  }

  // --- Auth & Session ---
  fun loginWithCredentials(identifier: String, password: String) {
    viewModelScope.launch {
      authError.value = null
      repo.loginWithCredentials(identifier, password).fold(
        onSuccess = { currentUserFlow.value = it },
        onFailure = { authError.value = it.message ?: "Login failed" },
      )
    }
  }

  fun loginWithPin(identifier: String, pin: String) {
    viewModelScope.launch {
      authError.value = null
      repo.loginWithPin(identifier, pin).fold(
        onSuccess = { currentUserFlow.value = it },
        onFailure = { authError.value = it.message ?: "Invalid PIN" },
      )
    }
  }

  fun signInLocalGoogle(name: String, email: String) {
    viewModelScope.launch {
      authError.value = null
      repo.signInLocalGoogleAccount(name, email).fold(
        onSuccess = { currentUserFlow.value = it },
        onFailure = { authError.value = it.message ?: "Google sign-in failed" },
      )
    }
  }

  fun registerOwner(
    ownerName: String,
    email: String,
    phone: String,
    password: String,
    restaurantName: String,
    address: String,
    currency: String,
    taxPercent: Double,
  ) {
    viewModelScope.launch {
      authError.value = null
      repo.registerRestaurantOwner(ownerName, email, phone, password, restaurantName, address, currency, taxPercent).fold(
        onSuccess = {
          currentUserFlow.value = it
          bannerMessage.value = "Welcome to ELVORA! Your restaurant workspace is live."
        },
        onFailure = { authError.value = it.message ?: "Registration failed" },
      )
    }
  }

  fun requestOtpReset(): String {
    val otp = repo.generateOtpCode()
    activeOtpHint.value = "Verification OTP sent: $otp"
    return otp
  }

  fun completeOtpPasswordReset(identifier: String, newPassword: String) {
    viewModelScope.launch {
      repo.resetPasswordWithOtp(identifier, newPassword).fold(
        onSuccess = {
          activeOtpHint.value = null
          bannerMessage.value = "Password updated. You can now sign in."
        },
        onFailure = { authError.value = it.message },
      )
    }
  }

  fun signOut() {
    viewModelScope.launch {
      repo.signOut()
      qrCustomerTable.value = null
      currentUserFlow.value = null
    }
  }

  // --- Preferences & Branch Switching ---
  fun toggleDarkMode(enabled: Boolean) {
    viewModelScope.launch { repo.setDarkMode(enabled) }
  }

  fun setColorTheme(theme: ElvoraColorTheme) {
    viewModelScope.launch {
      repo.setColorTheme(theme)
      bannerMessage.value = "Color theme changed to ${theme.title}"
    }
  }

  fun toggleSound(enabled: Boolean) {
    viewModelScope.launch { repo.setSoundEnabled(enabled) }
  }

  fun switchBranch(branch: BranchEntity) {
    viewModelScope.launch {
      repo.setActiveBranch(branch.id)
      bannerMessage.value = "Switched to branch: ${branch.name}"
    }
  }

  fun switchTenantRestaurant(restaurant: RestaurantEntity) {
    viewModelScope.launch {
      repo.setActiveRestaurantAndBranch(restaurant.id, "")
      bannerMessage.value = "Viewing tenant: ${restaurant.name}"
    }
  }

  fun updateRestaurantProfile(restaurant: RestaurantEntity) {
    viewModelScope.launch {
      repo.updateRestaurantProfile(restaurant)
      bannerMessage.value = "Restaurant profile saved"
    }
  }

  fun addBranch(name: String, address: String, phone: String) {
    val state = uiState.value
    val rest = state.restaurant ?: return
    val plan = SubscriptionPlan.entries.firstOrNull { it.name == rest.subscriptionPlan } ?: SubscriptionPlan.FREE_TRIAL
    if (state.branches.size >= plan.maxBranches) {
      bannerMessage.value = "${plan.title} supports up to ${plan.maxBranches} branch(es). Upgrade your plan in Subscriptions."
      return
    }
    viewModelScope.launch {
      val br = repo.addBranch(rest.id, name, address, phone)
      repo.setActiveBranch(br.id)
      bannerMessage.value = "Branch '${br.name}' created & activated"
    }
  }

  fun deleteBranch(branch: BranchEntity) {
    val state = uiState.value
    if (state.branches.size <= 1) {
      bannerMessage.value = "Cannot delete the only branch of the restaurant."
      return
    }
    viewModelScope.launch {
      val fallback = state.branches.firstOrNull { it.id != branch.id }
      if (state.activeBranch?.id == branch.id && fallback != null) {
        repo.setActiveBranch(fallback.id)
      }
      repo.deleteBranch(branch.id)
      bannerMessage.value = "Branch '${branch.name}' deleted"
    }
  }

  // --- Orders, POS, KOT/BOT & Billing ---
  fun placeOrder(
    orderType: OrderType,
    cartItems: List<CartItemInput>,
    table: DiningTableEntity?,
    customer: CustomerEntity?,
    guestName: String,
    guestPhone: String,
    deliveryAddress: String,
    discountNpr: Double,
    specialInstructions: String,
    initialPaymentMethod: PaymentMethod = PaymentMethod.NONE,
    initialPaidAmount: Double = 0.0,
    paymentRef: String = "",
    onPlaced: (OrderEntity) -> Unit = {},
  ) {
    val state = uiState.value
    val rest = state.restaurant ?: return
    val branch = state.activeBranch ?: state.branches.firstOrNull() ?: return
    viewModelScope.launch {
      repo.placeOrder(
        restaurantId = rest.id,
        branchId = branch.id,
        orderType = orderType,
        cartItems = cartItems,
        table = table,
        customer = customer,
        guestName = guestName,
        guestPhone = guestPhone,
        deliveryAddress = deliveryAddress,
        discountNpr = discountNpr,
        specialInstructions = specialInstructions,
        staff = state.currentUser,
        initialPaymentMethod = initialPaymentMethod,
        initialPaidAmount = initialPaidAmount,
        paymentRef = paymentRef,
      ).fold(
        onSuccess = { order ->
          val tableDisplay = table?.let { "${it.name} (${it.tableNumber})" }
            ?: order.tableName
            ?: orderType.label
          val custName = order.customerName
          val itemsSummary = cartItems.joinToString(", ") { "${it.quantity}x ${it.menuItem.name}" }
          val totalFormatted = ElvoraFormat.money(order.totalNpr, rest.currency)

          systemNotifier.notifyOrderPlaced(
            orderNumber = order.orderNumber,
            customerName = custName,
            tableDisplay = tableDisplay,
            itemsSummary = itemsSummary,
            totalFormatted = totalFormatted,
          )
          voiceEngine.playNotificationSound(
            soundEnabled = state.soundEnabled,
            chimeType = ToneGenerator.TONE_PROP_BEEP2,
          )
          val alertId = order.id
          liveOrderAlert.value = LiveOrderAlert(
            id = alertId,
            orderNumber = order.orderNumber,
            customerName = custName,
            tableDisplay = tableDisplay,
            itemsSummary = itemsSummary,
            totalFormatted = totalFormatted,
            statusLabel = "New Order Placed",
          )
          viewModelScope.launch {
            delay(8500L)
            if (liveOrderAlert.value?.id == alertId) {
              liveOrderAlert.value = null
            }
          }
          bannerMessage.value = "New Order ${order.orderNumber} • $custName ($tableDisplay)"
          onPlaced(order)
        },
        onFailure = { bannerMessage.value = it.message },
      )
    }
  }

  fun advanceOrderStatus(order: OrderEntity, nextStatus: OrderStatus) {
    val state = uiState.value
    viewModelScope.launch {
      repo.updateOrderStatus(order, nextStatus, state.currentUser)
      val tableDisplay = order.tableName ?: order.orderType
      when (nextStatus) {
        OrderStatus.ACCEPTED -> voiceEngine.playNotificationSound(
          soundEnabled = state.soundEnabled,
          chimeType = ToneGenerator.TONE_PROP_ACK,
        )
        OrderStatus.READY -> {
          systemNotifier.notifyOrderReady(
            orderNumber = order.orderNumber,
            customerName = order.customerName,
            tableDisplay = tableDisplay,
          )
          voiceEngine.playNotificationSound(
            soundEnabled = state.soundEnabled,
            chimeType = ToneGenerator.TONE_PROP_PROMPT,
          )
        }
        OrderStatus.COMPLETED -> voiceEngine.playNotificationSound(
          soundEnabled = state.soundEnabled,
          chimeType = ToneGenerator.TONE_PROP_ACK,
        )
        else -> Unit
      }
      bannerMessage.value = "${order.orderNumber} (${order.customerName}) -> ${nextStatus.label}"
    }
  }

  fun updateTicketItemStatus(item: OrderItemEntity, status: OrderStatus) {
    val state = uiState.value
    viewModelScope.launch {
      repo.updateTicketItemStatus(item, status)
      if (status == OrderStatus.READY) {
        voiceEngine.playNotificationSound(
          soundEnabled = state.soundEnabled,
          chimeType = ToneGenerator.TONE_PROP_PROMPT,
        )
      }
    }
  }

  fun recordPayment(order: OrderEntity, amountNpr: Double, method: PaymentMethod, reference: String) {
    val state = uiState.value
    viewModelScope.launch {
      repo.recordPayment(order, amountNpr, method, reference, state.currentUser).fold(
        onSuccess = {
          voiceEngine.playNotificationSound(
            soundEnabled = state.soundEnabled,
            chimeType = ToneGenerator.TONE_PROP_BEEP,
          )
          bannerMessage.value = "Payment recorded (${method.label})"
        },
        onFailure = { bannerMessage.value = it.message },
      )
    }
  }

  fun refundOrder(order: OrderEntity, reason: String) {
    viewModelScope.launch {
      repo.refundOrder(order, reason, uiState.value.currentUser)
      bannerMessage.value = "${order.orderNumber} refunded & cancelled"
    }
  }

  fun deleteOrder(order: OrderEntity) {
    viewModelScope.launch {
      repo.deleteOrder(order)
      bannerMessage.value = "Order ${order.orderNumber} deleted"
    }
  }

  // --- Menu ---
  fun saveCategory(category: CategoryEntity) {
    viewModelScope.launch {
      repo.saveCategory(category)
      bannerMessage.value = "Category '${category.name}' saved"
    }
  }

  fun deleteCategory(categoryId: String) {
    viewModelScope.launch { repo.deleteCategory(categoryId) }
  }

  fun saveMenuItem(item: MenuItemEntity) {
    viewModelScope.launch {
      repo.saveMenuItem(item)
      bannerMessage.value = "Dish '${item.name}' synced to POS & QR Menu"
    }
  }

  fun toggleMenuAvailability(item: MenuItemEntity) {
    viewModelScope.launch { repo.toggleMenuItemAvailability(item) }
  }

  fun deleteMenuItem(itemId: String) {
    viewModelScope.launch { repo.deleteMenuItem(itemId) }
  }

  // --- Tables & Reservations & QR Mode ---
  fun saveTable(table: DiningTableEntity) {
    viewModelScope.launch {
      repo.saveTable(table)
      bannerMessage.value = "Table ${table.name} saved"
    }
  }

  fun deleteTable(table: DiningTableEntity) {
    viewModelScope.launch {
      repo.deleteTable(table.id)
      bannerMessage.value = "Table ${table.name} deleted"
    }
  }

  fun updateTableStatus(tableId: String, status: TableStatus) {
    viewModelScope.launch { repo.updateTableStatus(tableId, status) }
  }

  fun mergeTables(sourceId: String, targetId: String) {
    viewModelScope.launch {
      repo.mergeTables(sourceId, targetId)
      bannerMessage.value = "Tables merged successfully"
    }
  }

  fun transferOrder(orderId: String, fromTableId: String?, toTableId: String) {
    viewModelScope.launch {
      repo.transferOrderToTable(orderId, fromTableId, toTableId)
      bannerMessage.value = "Order transferred to new table"
    }
  }

  fun createReservation(
    table: DiningTableEntity,
    customerName: String,
    customerPhone: String,
    partySize: Int,
    reservedForMillis: Long,
    notes: String,
  ) {
    val rest = uiState.value.restaurant ?: return
    val br = uiState.value.activeBranch ?: return
    viewModelScope.launch {
      repo.createReservation(rest.id, br.id, table, customerName, customerPhone, partySize, reservedForMillis, notes)
      bannerMessage.value = "Reservation confirmed for $customerName"
    }
  }

  fun updateReservationStatus(res: ReservationEntity, status: String) {
    viewModelScope.launch { repo.updateReservationStatus(res, status) }
  }

  fun deleteReservation(res: ReservationEntity) {
    viewModelScope.launch {
      repo.deleteReservation(res.id)
      bannerMessage.value = "Reservation deleted"
    }
  }

  fun openCustomerQrMenu(table: DiningTableEntity?) {
    qrCustomerTable.value = table
    customerQrSession.value = CustomerQrSession(
      table = table,
      restaurantId = table?.restaurantId ?: (uiState.value.restaurant?.id ?: ""),
      branchId = table?.branchId ?: (uiState.value.activeBranch?.id ?: ""),
    )
  }

  fun closeCustomerQrMenu() {
    qrCustomerTable.value = null
    customerQrSession.value = null
  }

  fun openQrScanner() {
    showQrScanner.value = true
  }

  fun closeQrScanner() {
    showQrScanner.value = false
  }

  fun openCustomerBrowseMode(table: DiningTableEntity?) {
    showQrScanner.value = false
    qrCustomerTable.value = table
    val rest = uiState.value.restaurant
    val branch = uiState.value.activeBranch
    customerQrSession.value = CustomerQrSession(
      table = table,
      restaurantId = table?.restaurantId ?: (rest?.id ?: ""),
      branchId = table?.branchId ?: (branch?.id ?: ""),
    )
  }

  fun handleScannedQrPayload(payload: String) {
    val info = com.example.util.ElvoraQrParser.parse(payload)
    if (info == null) {
      bannerMessage.value = "Invalid ELVORA QR code or table code."
      return
    }
    showQrScanner.value = false
    val matchedTable = uiState.value.tables.firstOrNull { it.id == info.tableId || it.tableNumber.equals(info.tableName, true) }
      ?: DiningTableEntity(
        id = info.tableId.ifBlank { "tbl_scanned_${System.currentTimeMillis()}" },
        restaurantId = info.restaurantId.ifBlank { uiState.value.restaurant?.id ?: "rest_elvora_kathmandu" },
        branchId = info.branchId.ifBlank { uiState.value.activeBranch?.id ?: "br_durbar_marg" },
        tableNumber = info.tableName.ifBlank { "1" },
        name = if (info.tableName.isNotBlank()) "Table ${info.tableName}" else "Table 1",
        area = "Main",
        capacity = 4,
        status = TableStatus.OCCUPIED.name,
      )

    qrCustomerTable.value = matchedTable
    customerQrSession.value = CustomerQrSession(
      table = matchedTable,
      restaurantId = matchedTable.restaurantId,
      branchId = matchedTable.branchId,
    )
    bannerMessage.value = "Connected to ${matchedTable.name}"
  }

  // --- Inventory & Suppliers ---
  fun saveInventoryItem(item: InventoryItemEntity) {
    viewModelScope.launch {
      repo.saveInventoryItem(item)
      bannerMessage.value = "Inventory item '${item.name}' saved"
    }
  }

  fun deleteInventoryItem(item: InventoryItemEntity) {
    viewModelScope.launch {
      repo.deleteInventoryItem(item.id)
      bannerMessage.value = "Inventory item '${item.name}' deleted"
    }
  }

  fun saveSupplier(supplier: SupplierEntity) {
    viewModelScope.launch {
      repo.saveSupplier(supplier)
      bannerMessage.value = "Supplier '${supplier.name}' saved"
    }
  }

  fun deleteSupplier(supplier: SupplierEntity) {
    viewModelScope.launch {
      repo.deleteSupplier(supplier.id)
      bannerMessage.value = "Supplier '${supplier.name}' deleted"
    }
  }

  fun deleteStockMovement(movement: StockMovementEntity) {
    viewModelScope.launch {
      repo.deleteStockMovement(movement.id)
      bannerMessage.value = "Stock ledger entry deleted"
    }
  }

  fun purchaseStock(item: InventoryItemEntity, qty: Double, totalCost: Double, invoiceRef: String, paidNow: Boolean) {
    viewModelScope.launch {
      repo.purchaseStock(item, qty, totalCost, invoiceRef, paidNow)
      bannerMessage.value = "Purchased +$qty ${item.unit} of ${item.name}"
    }
  }

  fun adjustStock(item: InventoryItemEntity, delta: Double, isWastage: Boolean, notes: String) {
    viewModelScope.launch {
      repo.recordStockAdjustmentOrWastage(item, delta, isWastage, notes)
      bannerMessage.value = if (isWastage) "Wastage recorded for ${item.name}" else "Stock adjusted"
    }
  }

  // --- Accounting & Expenses ---
  fun addExpense(title: String, category: String, amount: Double, method: String, notes: String) {
    val rest = uiState.value.restaurant ?: return
    val br = uiState.value.activeBranch ?: return
    viewModelScope.launch {
      repo.addExpense(rest.id, br.id, title, category, amount, method, notes)
      bannerMessage.value = "Expense recorded"
    }
  }

  fun paySupplier(supplier: SupplierEntity, amount: Double) {
    viewModelScope.launch {
      repo.paySupplierBalance(supplier, amount)
      bannerMessage.value = "Paid supplier ${supplier.name}"
    }
  }

  fun deleteExpense(expenseId: String) {
    viewModelScope.launch { repo.deleteExpense(expenseId) }
  }

  // --- Staff & Customers ---
  fun addStaffMember(
    name: String,
    email: String,
    phone: String,
    role: StaffRole,
    pinCode: String,
    shiftStart: String,
    shiftEnd: String,
    password: String,
    photoUri: String? = null,
  ) {
    val rest = uiState.value.restaurant ?: return
    val br = uiState.value.activeBranch ?: return
    viewModelScope.launch {
      repo.saveStaffMember(rest.id, br.id, name, email, phone, role, pinCode, shiftStart, shiftEnd, password, photoUri).fold(
        onSuccess = { bannerMessage.value = "${it.name} (${role.label}) added" },
        onFailure = { bannerMessage.value = it.message },
      )
    }
  }

  fun updateStaffMember(member: UserEntity) {
    viewModelScope.launch {
      repo.updateStaffMember(member)
      bannerMessage.value = "Updated ${member.name}"
    }
  }

  fun updateStaffPhoto(member: UserEntity, photoUri: String?) {
    viewModelScope.launch {
      repo.updateStaffPhoto(member, photoUri)
      bannerMessage.value = if (photoUri == null) "Removed photo for ${member.name}" else "Updated photo for ${member.name}"
    }
  }

  fun deleteStaffMember(member: UserEntity) {
    if (member.id == uiState.value.currentUser?.id) {
      bannerMessage.value = "Cannot delete the currently signed-in account."
      return
    }
    viewModelScope.launch {
      repo.deleteStaffMember(member.id)
      bannerMessage.value = "Staff member '${member.name}' deleted"
    }
  }

  fun deleteStaffLog(logId: String) {
    viewModelScope.launch {
      repo.deleteStaffLog(logId)
      bannerMessage.value = "Activity log removed"
    }
  }

  fun clearStaffLogs() {
    val rest = uiState.value.restaurant ?: return
    viewModelScope.launch {
      repo.clearStaffLogs(rest.id)
      bannerMessage.value = "All staff activity logs cleared"
    }
  }

  fun toggleStaffCheckIn(member: UserEntity) {
    viewModelScope.launch { repo.toggleStaffCheckIn(member) }
  }

  fun toggleStaffActive(member: UserEntity) {
    viewModelScope.launch { repo.toggleStaffActive(member) }
  }

  fun saveCustomer(customer: CustomerEntity) {
    viewModelScope.launch {
      repo.saveCustomer(customer)
      bannerMessage.value = "Customer '${customer.name}' saved"
    }
  }

  fun deleteCustomer(customer: CustomerEntity) {
    viewModelScope.launch {
      repo.deleteCustomer(customer.id)
      bannerMessage.value = "Customer '${customer.name}' deleted"
    }
  }

  fun redeemCustomerPoints(customer: CustomerEntity, points: Int, onRedeemed: (Double) -> Unit) {
    viewModelScope.launch {
      repo.redeemLoyaltyPoints(customer, points).fold(
        onSuccess = { discount ->
          bannerMessage.value = "Redeemed $points pts for NPR ${discount.toInt()} discount"
          onRedeemed(discount)
        },
        onFailure = { bannerMessage.value = it.message },
      )
    }
  }

  // --- Subscriptions, Support & Super Admin ---
  fun upgradeSubscription(plan: SubscriptionPlan, method: String) {
    val rest = uiState.value.restaurant ?: return
    viewModelScope.launch {
      repo.upgradeSubscription(rest, plan, method)
      bannerMessage.value = "Subscribed to ${plan.title}"
    }
  }

  fun toggleRestaurantSuspension(restaurant: RestaurantEntity) {
    viewModelScope.launch {
      repo.toggleRestaurantSuspension(restaurant)
      bannerMessage.value = "${restaurant.name} status updated"
    }
  }

  fun submitSupportTicket(subject: String, message: String) {
    val rest = uiState.value.restaurant ?: return
    viewModelScope.launch {
      repo.createSupportTicket(rest, subject, message)
      bannerMessage.value = "Support request sent to ELVORA team"
    }
  }

  fun updateTicketStatus(ticket: SupportTicketEntity, status: String) {
    viewModelScope.launch { repo.updateSupportTicketStatus(ticket, status) }
  }

  fun deleteSupportTicket(ticketId: String) {
    viewModelScope.launch {
      repo.deleteSupportTicket(ticketId)
      bannerMessage.value = "Support ticket deleted"
    }
  }

  fun markNotificationsRead() {
    val rest = uiState.value.restaurant ?: return
    val br = uiState.value.activeBranch ?: return
    viewModelScope.launch { repo.markNotificationsRead(rest.id, br.id) }
  }

  fun deleteNotification(notificationId: String) {
    viewModelScope.launch {
      repo.deleteNotification(notificationId)
    }
  }

  fun clearNotifications() {
    val rest = uiState.value.restaurant ?: return
    val br = uiState.value.activeBranch ?: return
    viewModelScope.launch {
      repo.clearNotifications(rest.id, br.id)
      bannerMessage.value = "All notifications cleared"
    }
  }

  override fun onCleared() {
    super.onCleared()
    voiceEngine.shutdown()
  }

  class Factory(private val context: Context) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      val appCtx = context.applicationContext
      val db = ElvoraDatabase.getInstance(appCtx)
      val repo = ElvoraRepository(db, appCtx)
      val voice = ElvoraVoiceSoundEngine(appCtx)
      val notifier = ElvoraSystemNotifier(appCtx)
      return ElvoraViewModel(repo, voice, notifier) as T
    }
  }
}

private data class PrefsState(
  val darkMode: Boolean,
  val colorTheme: ElvoraColorTheme,
  val soundEnabled: Boolean,
)

private data class TenantPart1(
  val restaurant: RestaurantEntity? = null,
  val branches: List<BranchEntity> = emptyList(),
  val activeBranch: BranchEntity? = null,
  val categories: List<CategoryEntity> = emptyList(),
  val menuItems: List<MenuItemEntity> = emptyList(),
  val tables: List<DiningTableEntity> = emptyList(),
)

private data class TenantPart2(
  val reservations: List<ReservationEntity> = emptyList(),
  val orders: List<OrderEntity> = emptyList(),
  val orderItems: List<OrderItemEntity> = emptyList(),
  val payments: List<PaymentTransactionEntity> = emptyList(),
  val inventory: List<InventoryItemEntity> = emptyList(),
)

private data class TenantPart3(
  val suppliers: List<SupplierEntity> = emptyList(),
  val movements: List<StockMovementEntity> = emptyList(),
  val expenses: List<ExpenseEntity> = emptyList(),
  val customers: List<CustomerEntity> = emptyList(),
  val staff: List<UserEntity> = emptyList(),
)

private data class TenantPart4(
  val logs: List<StaffActivityLogEntity> = emptyList(),
  val notifications: List<AppNotificationEntity> = emptyList(),
  val allRestaurants: List<RestaurantEntity> = emptyList(),
  val subPayments: List<SubscriptionPaymentEntity> = emptyList(),
  val supportTickets: List<SupportTicketEntity> = emptyList(),
  val allUsers: List<UserEntity> = emptyList(),
)

private data class TenantBundle(
  val p1: TenantPart1 = TenantPart1(),
  val p2: TenantPart2 = TenantPart2(),
  val p3: TenantPart3 = TenantPart3(),
  val p4: TenantPart4 = TenantPart4(),
)

private data class TransientState(
  val bootstrapping: Boolean,
  val authError: String?,
  val otpHint: String?,
  val banner: String?,
  val liveOrderAlert: LiveOrderAlert?,
  val qrTable: DiningTableEntity?,
  val showScanner: Boolean,
  val customerQrSession: CustomerQrSession?,
)
