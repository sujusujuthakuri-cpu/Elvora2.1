package com.example.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.withTransaction
import com.example.data.local.ElvoraDao
import com.example.data.local.ElvoraDatabase
import com.example.data.model.AppNotificationEntity
import com.example.data.model.BranchEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.CustomerEntity
import com.example.data.model.DiningTableEntity
import com.example.data.model.ExpenseEntity
import com.example.data.model.InventoryItemEntity
import com.example.data.model.KitchenStation
import com.example.data.model.MenuChannel
import com.example.data.model.MenuItemEntity
import com.example.data.model.OrderEntity
import com.example.data.model.OrderItemEntity
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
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
import com.example.ui.theme.ElvoraColorTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.util.UUID
import kotlin.math.max
import kotlin.random.Random

private val Context.elvoraPrefs by preferencesDataStore(name = "elvora_session")

data class CartItemInput(
  val menuItem: MenuItemEntity,
  val quantity: Int,
  val variantName: String = "",
  val variantExtraNpr: Double = 0.0,
  val addonsSummary: String = "",
  val addonsExtraNpr: Double = 0.0,
  val notes: String = "",
) {
  val effectiveUnitPrice: Double
    get() {
      val base = menuItem.priceNpr * (1.0 - menuItem.discountPercent / 100.0)
      return base + variantExtraNpr + addonsExtraNpr
    }
}

class ElvoraRepository(
  private val db: ElvoraDatabase,
  private val context: Context,
) {
  private val dao: ElvoraDao = db.elvoraDao()

  constructor(dao: ElvoraDao, context: Context) : this(
    ElvoraDatabase.getInstance(context),
    context,
  )

  companion object {
    private val KEY_USER_ID = stringPreferencesKey("session_user_id")
    private val KEY_RESTAURANT_ID = stringPreferencesKey("session_restaurant_id")
    private val KEY_BRANCH_ID = stringPreferencesKey("session_branch_id")
    private val KEY_DARK_MODE = booleanPreferencesKey("pref_dark_mode")
    private val KEY_COLOR_THEME = stringPreferencesKey("pref_color_theme")
    private val KEY_SOUND_ENABLED = booleanPreferencesKey("pref_sound_enabled")
    private const val SALT = "ELVORA_HOSPITALITY_2026"
  }

  val sessionUserIdFlow: Flow<String?> = context.elvoraPrefs.data.map { it[KEY_USER_ID] }
  val activeRestaurantIdFlow: Flow<String?> = context.elvoraPrefs.data.map { it[KEY_RESTAURANT_ID] }
  val activeBranchIdFlow: Flow<String?> = context.elvoraPrefs.data.map { it[KEY_BRANCH_ID] }
  val darkModeFlow: Flow<Boolean> = context.elvoraPrefs.data.map { it[KEY_DARK_MODE] ?: false }
  val colorThemeFlow: Flow<ElvoraColorTheme> = context.elvoraPrefs.data.map { ElvoraColorTheme.fromName(it[KEY_COLOR_THEME]) }
  val soundEnabledFlow: Flow<Boolean> = context.elvoraPrefs.data.map { it[KEY_SOUND_ENABLED] ?: true }

  suspend fun setDarkMode(enabled: Boolean) {
    context.elvoraPrefs.edit { it[KEY_DARK_MODE] = enabled }
  }

  suspend fun setColorTheme(theme: ElvoraColorTheme) {
    context.elvoraPrefs.edit { it[KEY_COLOR_THEME] = theme.name }
  }

  suspend fun setSoundEnabled(enabled: Boolean) {
    context.elvoraPrefs.edit { it[KEY_SOUND_ENABLED] = enabled }
  }

  suspend fun setActiveBranch(branchId: String) {
    context.elvoraPrefs.edit { it[KEY_BRANCH_ID] = branchId }
  }

  suspend fun setActiveRestaurantAndBranch(restaurantId: String, branchId: String) {
    val resolvedBranchId = branchId.ifBlank {
      dao.getBranchesForRestaurant(restaurantId).firstOrNull()?.id.orEmpty()
    }
    context.elvoraPrefs.edit {
      it[KEY_RESTAURANT_ID] = restaurantId
      it[KEY_BRANCH_ID] = resolvedBranchId
    }
  }

  suspend fun getCurrentUser(): UserEntity? {
    val uid = sessionUserIdFlow.first() ?: return null
    return dao.getUserById(uid)
  }

  suspend fun signOut() {
    context.elvoraPrefs.edit {
      it.remove(KEY_USER_ID)
      it.remove(KEY_RESTAURANT_ID)
      it.remove(KEY_BRANCH_ID)
    }
  }

  fun hashPassword(raw: String): String {
    val bytes = MessageDigest.getInstance("SHA-256")
      .digest("$SALT:$raw".toByteArray(Charsets.UTF_8))
    return bytes.joinToString("") { "%02x".format(it) }
  }

  suspend fun loginWithCredentials(identifier: String, password: String): Result<UserEntity> {
    val user = dao.findUserByEmailOrPhone(identifier.trim())
      ?: return Result.failure(IllegalArgumentException("No ELVORA account found for '$identifier'."))
    if (!user.active) {
      return Result.failure(IllegalStateException("This staff account has been deactivated."))
    }
    if (user.passwordHash != hashPassword(password)) {
      return Result.failure(IllegalArgumentException("Incorrect password or PIN."))
    }
    val restaurant = dao.getRestaurantById(user.restaurantId)
    if (restaurant?.isSuspended == true && user.role != StaffRole.SUPER_ADMIN.name) {
      return Result.failure(IllegalStateException("Restaurant subscription is suspended. Contact ELVORA Super Admin."))
    }
    persistSession(user)
    logStaffAction(
      user.restaurantId,
      user.branchId,
      user,
      "LOGIN",
      "Signed in via credentials",
    )
    return Result.success(user)
  }

  suspend fun loginWithPin(identifier: String, pin: String): Result<UserEntity> {
    val user = dao.findUserByEmailOrPhone(identifier.trim())
      ?: return Result.failure(IllegalArgumentException("Staff member not found."))
    if (!user.active) {
      return Result.failure(IllegalStateException("Account deactivated."))
    }
    if (user.pinCode != pin.trim()) {
      return Result.failure(IllegalArgumentException("Invalid 4-digit staff PIN."))
    }
    persistSession(user)
    logStaffAction(user.restaurantId, user.branchId, user, "PIN_LOGIN", "Quick PIN terminal unlock")
    return Result.success(user)
  }

  suspend fun signInLocalGoogleAccount(name: String, email: String): Result<UserEntity> {
    val existing = dao.findUserByEmailOrPhone(email.trim())
    if (existing != null) {
      persistSession(existing)
      return Result.success(existing)
    }
    return registerRestaurantOwner(
      ownerName = name,
      email = email,
      phone = "+977-9800000000",
      password = UUID.randomUUID().toString(),
      restaurantName = "$name's Bistro",
      address = "Kathmandu, Nepal",
      currency = "NPR",
      taxPercent = 13.0,
    )
  }

  suspend fun registerRestaurantOwner(
    ownerName: String,
    email: String,
    phone: String,
    password: String,
    restaurantName: String,
    address: String,
    currency: String = "NPR",
    taxPercent: Double = 13.0,
  ): Result<UserEntity> {
    if (ownerName.isBlank() || email.isBlank() || restaurantName.isBlank()) {
      return Result.failure(IllegalArgumentException("Name, email, and restaurant name are required."))
    }
    if (!email.trim().contains("@") || !email.trim().contains(".")) {
      return Result.failure(IllegalArgumentException("Please enter a valid email address."))
    }
    if (password.length < 4) {
      return Result.failure(IllegalArgumentException("Password must be at least 4 characters."))
    }
    if (dao.findUserByEmailOrPhone(email.trim()) != null) {
      return Result.failure(IllegalArgumentException("An account with this email already exists."))
    }
    val restaurantId = "rest_${UUID.randomUUID().toString().take(8)}"
    val branchId = "br_${UUID.randomUUID().toString().take(8)}"
    val userId = "usr_${UUID.randomUUID().toString().take(8)}"
    val now = System.currentTimeMillis()

    val restaurant = RestaurantEntity(
      id = restaurantId,
      ownerUserId = userId,
      name = restaurantName.trim(),
      address = address.trim().ifBlank { "Kathmandu, Nepal" },
      phone = phone.trim(),
      email = email.trim(),
      currency = currency,
      taxPercent = taxPercent,
      serviceChargePercent = 10.0,
      subscriptionPlan = SubscriptionPlan.FREE_TRIAL.name,
      subscriptionStatus = "TRIAL",
      subscriptionExpiresAt = now + 14L * 24 * 60 * 60 * 1000,
    )
    val mainBranch = BranchEntity(
      id = branchId,
      restaurantId = restaurantId,
      name = "Main Branch",
      address = restaurant.address,
      phone = restaurant.phone,
      isMainBranch = true,
    )
    val owner = UserEntity(
      id = userId,
      name = ownerName.trim(),
      email = email.trim(),
      phone = phone.trim(),
      passwordHash = hashPassword(password),
      role = StaffRole.OWNER.name,
      restaurantId = restaurantId,
      branchId = branchId,
      pinCode = "1111",
      checkedIn = true,
      lastCheckInAt = now,
    )
    db.withTransaction {
      dao.upsertRestaurant(restaurant)
      dao.upsertBranch(mainBranch)
      dao.upsertUser(owner)
      seedStarterCatalogForRestaurant(restaurantId, branchId)
    }
    persistSession(owner)
    return Result.success(owner)
  }

  suspend fun resetPasswordWithOtp(identifier: String, newPassword: String): Result<Unit> {
    val user = dao.findUserByEmailOrPhone(identifier.trim())
      ?: return Result.failure(IllegalArgumentException("No account found for '$identifier'."))
    dao.upsertUser(user.copy(passwordHash = hashPassword(newPassword)))
    return Result.success(Unit)
  }

  fun generateOtpCode(): String = Random.nextInt(100000, 999999).toString()

  private suspend fun persistSession(user: UserEntity) {
    context.elvoraPrefs.edit {
      it[KEY_USER_ID] = user.id
      it[KEY_RESTAURANT_ID] = user.restaurantId
      it[KEY_BRANCH_ID] = user.branchId
    }
  }

  // --- Observation Streams ---
  fun observeAllRestaurants(): Flow<List<RestaurantEntity>> = dao.observeAllRestaurants()
  fun observeRestaurant(restaurantId: String): Flow<RestaurantEntity?> = dao.observeRestaurant(restaurantId)
  fun observeBranches(restaurantId: String): Flow<List<BranchEntity>> = dao.observeBranches(restaurantId)
  fun observeCategories(restaurantId: String, branchId: String): Flow<List<CategoryEntity>> =
    dao.observeCategories(restaurantId, branchId)
  fun observeMenuItems(restaurantId: String, branchId: String): Flow<List<MenuItemEntity>> =
    dao.observeMenuItems(restaurantId, branchId)
  fun observeTables(restaurantId: String, branchId: String): Flow<List<DiningTableEntity>> =
    dao.observeTables(restaurantId, branchId)
  fun observeReservations(restaurantId: String, branchId: String): Flow<List<ReservationEntity>> =
    dao.observeReservations(restaurantId, branchId)
  fun observeOrders(restaurantId: String, branchId: String): Flow<List<OrderEntity>> =
    dao.observeOrders(restaurantId, branchId)
  fun observeOrderItems(restaurantId: String, branchId: String): Flow<List<OrderItemEntity>> =
    dao.observeOrderItemsForBranch(restaurantId, branchId)
  fun observePayments(restaurantId: String, branchId: String): Flow<List<PaymentTransactionEntity>> =
    dao.observePayments(restaurantId, branchId)
  fun observeInventory(restaurantId: String, branchId: String): Flow<List<InventoryItemEntity>> =
    dao.observeInventory(restaurantId, branchId)
  fun observeSuppliers(restaurantId: String, branchId: String): Flow<List<SupplierEntity>> =
    dao.observeSuppliers(restaurantId, branchId)
  fun observeStockMovements(restaurantId: String, branchId: String): Flow<List<StockMovementEntity>> =
    dao.observeStockMovements(restaurantId, branchId)
  fun observeExpenses(restaurantId: String, branchId: String): Flow<List<ExpenseEntity>> =
    dao.observeExpenses(restaurantId, branchId)
  fun observeCustomers(restaurantId: String): Flow<List<CustomerEntity>> =
    dao.observeCustomers(restaurantId)
  fun observeStaff(restaurantId: String): Flow<List<UserEntity>> =
    dao.observeStaff(restaurantId)
  fun observeStaffLogs(restaurantId: String): Flow<List<StaffActivityLogEntity>> =
    dao.observeStaffLogs(restaurantId)
  fun observeAllUsers(): Flow<List<UserEntity>> = dao.observeAllUsers()
  fun observeAllSubscriptionPayments(): Flow<List<SubscriptionPaymentEntity>> =
    dao.observeAllSubscriptionPayments()
  fun observeRestaurantSubscriptionPayments(restaurantId: String): Flow<List<SubscriptionPaymentEntity>> =
    dao.observeRestaurantSubscriptionPayments(restaurantId)
  fun observeAllSupportTickets(): Flow<List<SupportTicketEntity>> = dao.observeAllSupportTickets()
  fun observeRestaurantSupportTickets(restaurantId: String): Flow<List<SupportTicketEntity>> =
    dao.observeRestaurantSupportTickets(restaurantId)
  fun observeNotifications(restaurantId: String, branchId: String): Flow<List<AppNotificationEntity>> =
    dao.observeNotifications(restaurantId, branchId)

  // --- Restaurant & Branch Settings ---
  suspend fun updateRestaurantProfile(restaurant: RestaurantEntity) {
    dao.upsertRestaurant(restaurant)
  }

  suspend fun addBranch(restaurantId: String, name: String, address: String, phone: String): BranchEntity {
    val branch = BranchEntity(
      id = "br_${UUID.randomUUID().toString().take(8)}",
      restaurantId = restaurantId,
      name = name.trim(),
      address = address.trim(),
      phone = phone.trim(),
      isMainBranch = false,
    )
    db.withTransaction {
      dao.upsertBranch(branch)
      seedStarterCatalogForRestaurant(restaurantId, branch.id)
    }
    return branch
  }

  suspend fun deleteBranch(branchId: String) {
    dao.deleteBranch(branchId)
  }

  // --- Menu & Categories ---
  suspend fun saveCategory(category: CategoryEntity) {
    dao.upsertCategory(category)
  }

  suspend fun deleteCategory(categoryId: String) {
    dao.deleteCategory(categoryId)
  }

  suspend fun saveMenuItem(item: MenuItemEntity) {
    dao.upsertMenuItem(item)
  }

  suspend fun toggleMenuItemAvailability(item: MenuItemEntity) {
    dao.upsertMenuItem(item.copy(available = !item.available))
  }

  suspend fun deleteMenuItem(itemId: String) {
    dao.deleteMenuItem(itemId)
  }

  // --- Tables & Reservations ---
  suspend fun saveTable(table: DiningTableEntity) {
    dao.upsertTable(table)
  }

  suspend fun deleteTable(tableId: String) {
    dao.deleteTable(tableId)
  }

  suspend fun updateTableStatus(tableId: String, status: TableStatus, orderId: String? = null) {
    val table = dao.getTableById(tableId) ?: return
    dao.upsertTable(table.copy(status = status.name, currentOrderId = orderId ?: if (status == TableStatus.AVAILABLE) null else table.currentOrderId))
  }

  suspend fun mergeTables(sourceTableId: String, targetTableId: String) {
    db.withTransaction {
      val src = dao.getTableById(sourceTableId) ?: return@withTransaction
      val tgt = dao.getTableById(targetTableId) ?: return@withTransaction
      dao.upsertTable(src.copy(status = TableStatus.OCCUPIED.name, mergedWithTableId = tgt.id))
      dao.upsertTable(tgt.copy(status = TableStatus.OCCUPIED.name))
    }
  }

  suspend fun transferOrderToTable(orderId: String, fromTableId: String?, toTableId: String) {
    db.withTransaction {
      val order = dao.getOrderById(orderId) ?: return@withTransaction
      val target = dao.getTableById(toTableId) ?: return@withTransaction
      if (fromTableId != null) {
        val oldTable = dao.getTableById(fromTableId)
        if (oldTable != null) {
          dao.upsertTable(oldTable.copy(status = TableStatus.CLEANING.name, currentOrderId = null))
        }
      }
      dao.upsertOrder(order.copy(tableId = target.id, tableName = "${target.name} (${target.tableNumber})", updatedAt = System.currentTimeMillis()))
      dao.upsertTable(target.copy(status = TableStatus.OCCUPIED.name, currentOrderId = order.id))
    }
  }

  suspend fun createReservation(
    restaurantId: String,
    branchId: String,
    table: DiningTableEntity,
    customerName: String,
    customerPhone: String,
    partySize: Int,
    reservedForMillis: Long,
    notes: String,
  ) {
    val res = ReservationEntity(
      id = "res_${UUID.randomUUID().toString().take(8)}",
      restaurantId = restaurantId,
      branchId = branchId,
      tableId = table.id,
      tableName = table.name,
      customerName = customerName.trim(),
      customerPhone = customerPhone.trim(),
      partySize = partySize,
      reservedForMillis = reservedForMillis,
      notes = notes.trim(),
    )
    db.withTransaction {
      dao.upsertReservation(res)
      if (table.status == TableStatus.AVAILABLE.name) {
        dao.upsertTable(table.copy(status = TableStatus.RESERVED.name))
      }
    }
  }

  suspend fun updateReservationStatus(reservation: ReservationEntity, status: String) {
    db.withTransaction {
      dao.upsertReservation(reservation.copy(status = status))
      val table = dao.getTableById(reservation.tableId) ?: return@withTransaction
      if (status == "SEATED") {
        dao.upsertTable(table.copy(status = TableStatus.OCCUPIED.name))
      } else if (status == "CANCELLED" && table.status == TableStatus.RESERVED.name) {
        dao.upsertTable(table.copy(status = TableStatus.AVAILABLE.name))
      }
    }
  }

  suspend fun deleteReservation(reservationId: String) {
    dao.deleteReservation(reservationId)
  }

  suspend fun deleteOrder(order: OrderEntity) {
    db.withTransaction {
      dao.deleteOrderItemsForOrder(order.id)
      dao.deletePaymentsForOrder(order.id)
      dao.deleteOrderById(order.id)
      if (order.tableId != null) {
        dao.getTableById(order.tableId)?.let { tbl ->
          if (tbl.currentOrderId == order.id) {
            dao.upsertTable(tbl.copy(status = TableStatus.AVAILABLE.name, currentOrderId = null))
          }
        }
      }
    }
  }

  // --- Orders, KOT/BOT & Billing ---
  suspend fun placeOrder(
    restaurantId: String,
    branchId: String,
    orderType: OrderType,
    cartItems: List<CartItemInput>,
    table: DiningTableEntity?,
    customer: CustomerEntity?,
    guestName: String,
    guestPhone: String,
    deliveryAddress: String,
    discountNpr: Double,
    specialInstructions: String,
    staff: UserEntity?,
    initialPaymentMethod: PaymentMethod = PaymentMethod.NONE,
    initialPaidAmount: Double = 0.0,
    paymentRef: String = "",
  ): Result<OrderEntity> {
    if (cartItems.isEmpty()) {
      return Result.failure(IllegalArgumentException("Add at least one menu item to place an order."))
    }
    val restaurant = dao.getRestaurantById(restaurantId)
    val taxRate = (restaurant?.taxPercent ?: 13.0) / 100.0
    val serviceRate = if (orderType == OrderType.DINE_IN || orderType == OrderType.QR_DINE_IN) {
      (restaurant?.serviceChargePercent ?: 10.0) / 100.0
    } else 0.0

    val subtotal = cartItems.sumOf { it.effectiveUnitPrice * it.quantity }
    val safeDiscount = discountNpr.coerceIn(0.0, subtotal)
    val taxableBase = (subtotal - safeDiscount).coerceAtLeast(0.0)
    val serviceCharge = taxableBase * serviceRate
    val taxAmount = (taxableBase + serviceCharge) * taxRate
    val grandTotal = taxableBase + serviceCharge + taxAmount

    val orderId = "ord_${UUID.randomUUID().toString().take(8)}"
    val orderNumber = "ELV-${Random.nextInt(1000, 9999)}"
    val now = System.currentTimeMillis()

    val paid = initialPaidAmount.coerceIn(0.0, grandTotal)
    val paymentStatus = when {
      paid <= 0.0 -> PaymentStatus.UNPAID
      paid + 0.5 >= grandTotal -> PaymentStatus.PAID
      else -> PaymentStatus.PARTIAL
    }

    val order = OrderEntity(
      id = orderId,
      restaurantId = restaurantId,
      branchId = branchId,
      orderNumber = orderNumber,
      orderType = orderType.name,
      status = if (orderType == OrderType.QR_DINE_IN) OrderStatus.NEW.name else OrderStatus.ACCEPTED.name,
      tableId = table?.id,
      tableName = table?.let { "${it.name} (${it.tableNumber})" },
      customerId = customer?.id,
      customerName = customer?.name ?: guestName.trim().ifBlank { "Walk-In Guest" },
      customerPhone = customer?.phone ?: guestPhone,
      deliveryAddress = deliveryAddress,
      subtotalNpr = subtotal,
      discountNpr = safeDiscount,
      taxNpr = taxAmount,
      serviceChargeNpr = serviceCharge,
      totalNpr = grandTotal,
      paidAmountNpr = paid,
      paymentStatus = paymentStatus.name,
      paymentMethod = if (paid > 0) initialPaymentMethod.name else PaymentMethod.NONE.name,
      specialInstructions = specialInstructions.trim(),
      staffId = staff?.id ?: "qr_guest",
      staffName = staff?.name ?: "QR Guest Self-Order",
      createdAt = now,
      updatedAt = now,
    )

    val itemEntities = cartItems.map { input ->
      OrderItemEntity(
        id = "oi_${UUID.randomUUID().toString().take(8)}",
        orderId = orderId,
        restaurantId = restaurantId,
        branchId = branchId,
        menuItemId = input.menuItem.id,
        name = input.menuItem.name,
        station = input.menuItem.station,
        quantity = input.quantity,
        unitPriceNpr = input.effectiveUnitPrice,
        variantName = input.variantName,
        addonsSummary = input.addonsSummary,
        notes = input.notes,
        ticketStatus = OrderStatus.NEW.name,
      )
    }

    val hasKitchen = itemEntities.any { it.station == KitchenStation.KITCHEN.name }
    val hasBar = itemEntities.any { it.station == KitchenStation.BAR.name }
    val ticketSummary = buildString {
      if (hasKitchen) append("KOT")
      if (hasKitchen && hasBar) append(" & ")
      if (hasBar) append("BOT")
    }

    db.withTransaction {
      dao.upsertOrder(order)
      dao.upsertOrderItems(itemEntities)

      for (input in cartItems) {
        val freshDish = dao.getMenuItemById(input.menuItem.id) ?: input.menuItem
        dao.upsertMenuItem(freshDish.copy(soldCount = freshDish.soldCount + input.quantity))
      }

      if (table != null) {
        dao.upsertTable(table.copy(status = TableStatus.OCCUPIED.name, currentOrderId = orderId))
      }

      if (paid > 0.0 && initialPaymentMethod != PaymentMethod.NONE) {
        recordPaymentInternal(order, paid, initialPaymentMethod, paymentRef.ifBlank { "TXN-${orderNumber}" }, staff?.name ?: "POS")
        if (paymentStatus == PaymentStatus.PAID && customer != null) {
          val freshCust = dao.getCustomerById(customer.id) ?: customer
          val earnedPoints = (grandTotal / 100.0).toInt().coerceAtLeast(1)
          dao.upsertCustomer(
            freshCust.copy(
              loyaltyPoints = freshCust.loyaltyPoints + earnedPoints,
              totalSpentNpr = freshCust.totalSpentNpr + grandTotal,
              visitCount = freshCust.visitCount + 1,
            )
          )
        }
      }

      val tableLabel = table?.let { "${it.name} (${it.tableNumber})" } ?: orderType.label
      insertNotification(
        restaurantId,
        branchId,
        title = "New Order $orderNumber • ${order.customerName}",
        message = "Customer: ${order.customerName} • Table: $tableLabel • $ticketSummary dispatched",
        type = "ORDER_NEW",
      )

      if (staff != null) {
        logStaffAction(restaurantId, branchId, staff, "ORDER_PLACED", "Created $orderNumber (NPR ${grandTotal.toInt()})")
      }
    }

    return Result.success(order)
  }

  suspend fun updateOrderStatus(order: OrderEntity, newStatus: OrderStatus, staff: UserEntity?) {
    db.withTransaction {
      updateOrderStatusInternal(order, newStatus, staff)
    }
  }

  private suspend fun updateOrderStatusInternal(order: OrderEntity, newStatus: OrderStatus, staff: UserEntity?) {
    val now = System.currentTimeMillis()
    var updated = order.copy(status = newStatus.name, updatedAt = now)

    if (newStatus == OrderStatus.COMPLETED && !order.inventoryDeducted) {
      deductInventoryForOrder(order)
      updated = updated.copy(inventoryDeducted = true)
    }

    dao.upsertOrder(updated)

    if ((newStatus == OrderStatus.COMPLETED || newStatus == OrderStatus.CANCELLED) && order.tableId != null) {
      val table = dao.getTableById(order.tableId)
      if (table != null && table.currentOrderId == order.id) {
        val nextTableStatus = if (newStatus == OrderStatus.COMPLETED) TableStatus.CLEANING.name else TableStatus.AVAILABLE.name
        dao.upsertTable(table.copy(status = nextTableStatus, currentOrderId = null))
      }
    }

    val items = dao.getOrderItemsForOrder(order.id)
    if (items.isNotEmpty()) {
      dao.upsertOrderItems(items.map { it.copy(ticketStatus = newStatus.name) })
    }

    when (newStatus) {
      OrderStatus.ACCEPTED -> insertNotification(
        order.restaurantId,
        order.branchId,
        "Order Accepted • ${order.customerName}",
        "${order.orderNumber} (${order.tableName ?: order.orderType}) accepted by kitchen",
        "ORDER_ACCEPTED",
      )
      OrderStatus.READY -> insertNotification(
        order.restaurantId,
        order.branchId,
        "Order Ready • ${order.customerName}",
        "${order.orderNumber} • Table: ${order.tableName ?: order.orderType} • Customer: ${order.customerName} is ready",
        "ORDER_READY",
      )
      else -> Unit
    }

    if (staff != null) {
      logStaffAction(order.restaurantId, order.branchId, staff, "ORDER_STATUS", "${order.orderNumber} -> ${newStatus.label}")
    }
  }

  suspend fun updateTicketItemStatus(item: OrderItemEntity, status: OrderStatus) {
    db.withTransaction {
      dao.upsertOrderItem(item.copy(ticketStatus = status.name))
      val allItems = dao.getOrderItemsForOrder(item.orderId)
      val order = dao.getOrderById(item.orderId) ?: return@withTransaction
      val allReady = allItems.all { it.ticketStatus == OrderStatus.READY.name || it.ticketStatus == OrderStatus.SERVED.name }
      val anyPreparing = allItems.any { it.ticketStatus == OrderStatus.PREPARING.name }
      val nextOrderStatus = when {
        allReady && order.status != OrderStatus.COMPLETED.name && order.status != OrderStatus.SERVED.name -> OrderStatus.READY
        anyPreparing && (order.status == OrderStatus.NEW.name || order.status == OrderStatus.ACCEPTED.name) -> OrderStatus.PREPARING
        else -> null
      }
      if (nextOrderStatus != null) {
        updateOrderStatusInternal(order, nextOrderStatus, null)
      }
    }
  }

  suspend fun recordPayment(
    order: OrderEntity,
    amountNpr: Double,
    method: PaymentMethod,
    referenceCode: String,
    staff: UserEntity?,
  ): Result<OrderEntity> {
    if (amountNpr <= 0) return Result.failure(IllegalArgumentException("Amount must be greater than 0."))
    val remaining = (order.totalNpr - order.paidAmountNpr).coerceAtLeast(0.0)
    if (remaining <= 0.01) {
      return Result.failure(IllegalStateException("Order ${order.orderNumber} is already fully paid."))
    }
    val applied = amountNpr.coerceAtMost(remaining)
    val newPaid = order.paidAmountNpr + applied
    val newPaymentStatus = if (newPaid + 0.5 >= order.totalNpr) PaymentStatus.PAID else PaymentStatus.PARTIAL
    val effectiveMethod = if (order.paidAmountNpr > 0 && order.paymentMethod != method.name) {
      PaymentMethod.SPLIT.name
    } else method.name

    val updated = order.copy(
      paidAmountNpr = newPaid,
      paymentStatus = newPaymentStatus.name,
      paymentMethod = effectiveMethod,
      updatedAt = System.currentTimeMillis(),
    )
    db.withTransaction {
      dao.upsertOrder(updated)
      recordPaymentInternal(updated, applied, method, referenceCode.ifBlank { "PAY-${order.orderNumber}" }, staff?.name ?: "Cashier")

      if (newPaymentStatus == PaymentStatus.PAID && order.customerId != null) {
        val customer = dao.getCustomerById(order.customerId)
        if (customer != null) {
          val earnedPoints = (order.totalNpr / 100.0).toInt().coerceAtLeast(1)
          dao.upsertCustomer(
            customer.copy(
              loyaltyPoints = customer.loyaltyPoints + earnedPoints,
              totalSpentNpr = customer.totalSpentNpr + order.totalNpr,
              visitCount = customer.visitCount + 1,
            )
          )
        }
      }

      insertNotification(
        order.restaurantId,
        order.branchId,
        "Payment Confirmed",
        "NPR ${applied.toInt()} via ${method.label} for ${order.orderNumber}",
        "PAYMENT",
      )
      if (staff != null) {
        logStaffAction(order.restaurantId, order.branchId, staff, "PAYMENT", "${order.orderNumber}: NPR ${applied.toInt()} via ${method.label}")
      }
    }
    return Result.success(updated)
  }

  suspend fun refundOrder(order: OrderEntity, reason: String, staff: UserEntity?) {
    if (order.paidAmountNpr <= 0) return
    db.withTransaction {
      val tx = PaymentTransactionEntity(
        id = "pay_${UUID.randomUUID().toString().take(8)}",
        restaurantId = order.restaurantId,
        branchId = order.branchId,
        orderId = order.id,
        orderNumber = order.orderNumber,
        amountNpr = -order.paidAmountNpr,
        method = order.paymentMethod,
        referenceCode = "REF-${order.orderNumber}",
        isRefund = true,
        notes = reason.ifBlank { "Order refund" },
        staffName = staff?.name ?: "Manager",
      )
      dao.upsertPayment(tx)
      val updated = order.copy(
        status = OrderStatus.CANCELLED.name,
        paymentStatus = PaymentStatus.REFUNDED.name,
        paidAmountNpr = 0.0,
        updatedAt = System.currentTimeMillis(),
      )
      dao.upsertOrder(updated)
      if (order.tableId != null) {
        dao.getTableById(order.tableId)?.let { tbl ->
          if (tbl.currentOrderId == order.id) {
            dao.upsertTable(tbl.copy(status = TableStatus.AVAILABLE.name, currentOrderId = null))
          }
        }
      }
      if (staff != null) {
        logStaffAction(order.restaurantId, order.branchId, staff, "REFUND", "Refunded ${order.orderNumber}: $reason")
      }
    }
  }

  private suspend fun recordPaymentInternal(
    order: OrderEntity,
    amountNpr: Double,
    method: PaymentMethod,
    referenceCode: String,
    staffName: String,
  ) {
    dao.upsertPayment(
      PaymentTransactionEntity(
        id = "pay_${UUID.randomUUID().toString().take(8)}",
        restaurantId = order.restaurantId,
        branchId = order.branchId,
        orderId = order.id,
        orderNumber = order.orderNumber,
        amountNpr = amountNpr,
        method = method.name,
        referenceCode = referenceCode,
        isRefund = false,
        staffName = staffName,
      )
    )
  }

  // --- Inventory & Auto-Recipe Deduction ---
  private suspend fun deductInventoryForOrder(order: OrderEntity) {
    val items = dao.getOrderItemsForOrder(order.id)
    for (orderItem in items) {
      val menuItem = dao.getMenuItemById(orderItem.menuItemId) ?: continue
      if (menuItem.recipeSpec.isBlank()) continue
      // Format: "invId:qtyPerUnit,invId2:qtyPerUnit"
      val pairs = menuItem.recipeSpec.split(",").mapNotNull { entry ->
        val parts = entry.trim().split(":")
        if (parts.size == 2) parts[0].trim() to (parts[1].trim().toDoubleOrNull() ?: 0.0) else null
      }
      for ((invId, qtyPerUnit) in pairs) {
        if (qtyPerUnit <= 0) continue
        val inv = dao.getInventoryItemById(invId) ?: continue
        val deduct = qtyPerUnit * orderItem.quantity
        val nextStock = max(0.0, inv.currentStock - deduct)
        dao.upsertInventoryItem(inv.copy(currentStock = nextStock, updatedAt = System.currentTimeMillis()))
        dao.insertStockMovement(
          StockMovementEntity(
            id = "mov_${UUID.randomUUID().toString().take(8)}",
            restaurantId = order.restaurantId,
            branchId = order.branchId,
            inventoryItemId = inv.id,
            itemName = inv.name,
            type = "RECIPE_DEDUCTION",
            quantityDelta = -deduct,
            invoiceRef = order.orderNumber,
            notes = "Auto-deducted for ${orderItem.quantity}x ${orderItem.name}",
          )
        )
        if (nextStock <= inv.minStockThreshold) {
          insertNotification(
            order.restaurantId,
            order.branchId,
            "Low Stock Alert: ${inv.name}",
            "Only ${"%.2f".format(nextStock)} ${inv.unit} remaining (threshold ${inv.minStockThreshold} ${inv.unit})",
            "LOW_STOCK",
          )
        }
      }
    }
  }

  suspend fun saveInventoryItem(item: InventoryItemEntity) {
    dao.upsertInventoryItem(item)
  }

  suspend fun deleteInventoryItem(itemId: String) {
    dao.deleteInventoryItem(itemId)
  }

  suspend fun saveSupplier(supplier: SupplierEntity) {
    dao.upsertSupplier(supplier)
  }

  suspend fun deleteSupplier(supplierId: String) {
    dao.deleteSupplier(supplierId)
  }

  suspend fun deleteStockMovement(movementId: String) {
    dao.deleteStockMovement(movementId)
  }

  suspend fun purchaseStock(
    item: InventoryItemEntity,
    quantityAdded: Double,
    totalCostNpr: Double,
    invoiceRef: String,
    markPaidImmediately: Boolean,
  ) {
    db.withTransaction {
      val newStock = item.currentStock + quantityAdded
      val updatedUnitCost = if (quantityAdded > 0 && totalCostNpr > 0) totalCostNpr / quantityAdded else item.costPerUnitNpr
      dao.upsertInventoryItem(
        item.copy(
          currentStock = newStock,
          costPerUnitNpr = updatedUnitCost,
          updatedAt = System.currentTimeMillis(),
        )
      )
      dao.insertStockMovement(
        StockMovementEntity(
          id = "mov_${UUID.randomUUID().toString().take(8)}",
          restaurantId = item.restaurantId,
          branchId = item.branchId,
          inventoryItemId = item.id,
          itemName = item.name,
          type = "PURCHASE",
          quantityDelta = quantityAdded,
          costNpr = totalCostNpr,
          invoiceRef = invoiceRef.ifBlank { "PO-${Random.nextInt(100, 999)}" },
          notes = "Stock purchase from ${item.supplierName.ifBlank { "Supplier" }}",
        )
      )
      if (markPaidImmediately && totalCostNpr > 0) {
        dao.upsertExpense(
          ExpenseEntity(
            id = "exp_${UUID.randomUUID().toString().take(8)}",
            restaurantId = item.restaurantId,
            branchId = item.branchId,
            title = "Stock Purchase: ${item.name}",
            category = "PURCHASE",
            amountNpr = totalCostNpr,
            paymentMethod = "CASH",
            notes = "Invoice $invoiceRef (${quantityAdded} ${item.unit})",
          )
        )
      } else if (!markPaidImmediately && item.supplierId.isNotBlank() && totalCostNpr > 0) {
        dao.getSupplierById(item.supplierId)?.let { sup ->
          dao.upsertSupplier(sup.copy(outstandingBalanceNpr = sup.outstandingBalanceNpr + totalCostNpr))
        }
      }
    }
  }

  suspend fun recordStockAdjustmentOrWastage(
    item: InventoryItemEntity,
    delta: Double,
    isWastage: Boolean,
    notes: String,
  ) {
    db.withTransaction {
      val nextStock = max(0.0, item.currentStock + delta)
      val addedWastage = if (isWastage && delta < 0) -delta else 0.0
      dao.upsertInventoryItem(
        item.copy(
          currentStock = nextStock,
          wastageTotal = item.wastageTotal + addedWastage,
          updatedAt = System.currentTimeMillis(),
        )
      )
      dao.insertStockMovement(
        StockMovementEntity(
          id = "mov_${UUID.randomUUID().toString().take(8)}",
          restaurantId = item.restaurantId,
          branchId = item.branchId,
          inventoryItemId = item.id,
          itemName = item.name,
          type = if (isWastage) "WASTAGE" else "ADJUSTMENT",
          quantityDelta = delta,
          costNpr = addedWastage * item.costPerUnitNpr,
          notes = notes,
        )
      )
    }
  }

  // --- Accounting & Expenses ---
  suspend fun addExpense(
    restaurantId: String,
    branchId: String,
    title: String,
    category: String,
    amountNpr: Double,
    paymentMethod: String,
    notes: String,
  ) {
    dao.upsertExpense(
      ExpenseEntity(
        id = "exp_${UUID.randomUUID().toString().take(8)}",
        restaurantId = restaurantId,
        branchId = branchId,
        title = title.trim(),
        category = category,
        amountNpr = amountNpr,
        paymentMethod = paymentMethod,
        notes = notes.trim(),
      )
    )
  }

  suspend fun paySupplierBalance(supplier: SupplierEntity, amountNpr: Double) {
    val paid = amountNpr.coerceIn(0.0, supplier.outstandingBalanceNpr)
    if (paid <= 0) return
    db.withTransaction {
      dao.upsertSupplier(supplier.copy(outstandingBalanceNpr = supplier.outstandingBalanceNpr - paid))
      dao.upsertExpense(
        ExpenseEntity(
          id = "exp_${UUID.randomUUID().toString().take(8)}",
          restaurantId = supplier.restaurantId,
          branchId = supplier.branchId,
          title = "Supplier Settlement: ${supplier.name}",
          category = "SUPPLIER_PAYMENT",
          amountNpr = paid,
          paymentMethod = "ESEWA",
          notes = "Cleared supplier outstanding balance",
        )
      )
    }
  }

  suspend fun deleteExpense(expenseId: String) {
    dao.deleteExpense(expenseId)
  }

  // --- Staff & Roles ---
  suspend fun saveStaffMember(
    restaurantId: String,
    branchId: String,
    name: String,
    email: String,
    phone: String,
    role: StaffRole,
    pinCode: String,
    shiftStart: String,
    shiftEnd: String,
    password: String,
    photoUri: String? = null,
  ): Result<UserEntity> {
    if (name.isBlank() || email.isBlank()) {
      return Result.failure(IllegalArgumentException("Name and email are required."))
    }
    val staff = UserEntity(
      id = "usr_${UUID.randomUUID().toString().take(8)}",
      name = name.trim(),
      email = email.trim(),
      phone = phone.trim(),
      passwordHash = hashPassword(password.ifBlank { "123456" }),
      role = role.name,
      restaurantId = restaurantId,
      branchId = branchId,
      pinCode = pinCode.ifBlank { "1234" },
      shiftStart = shiftStart,
      shiftEnd = shiftEnd,
      photoUri = photoUri,
    )
    dao.upsertUser(staff)
    return Result.success(staff)
  }

  suspend fun updateStaffMember(member: UserEntity) {
    dao.upsertUser(member)
  }

  suspend fun updateStaffPhoto(member: UserEntity, photoUri: String?) {
    dao.upsertUser(member.copy(photoUri = photoUri))
  }

  suspend fun deleteStaffMember(userId: String) {
    dao.deleteUserById(userId)
  }

  suspend fun toggleStaffCheckIn(member: UserEntity) {
    val next = !member.checkedIn
    val now = System.currentTimeMillis()
    dao.upsertUser(member.copy(checkedIn = next, lastCheckInAt = if (next) now else member.lastCheckInAt))
    logStaffAction(
      member.restaurantId,
      member.branchId,
      member,
      if (next) "SHIFT_CHECK_IN" else "SHIFT_CHECK_OUT",
      "${member.name} ${if (next) "checked in" else "checked out"}",
    )
  }

  suspend fun toggleStaffActive(member: UserEntity) {
    dao.upsertUser(member.copy(active = !member.active))
  }

  suspend fun logStaffAction(
    restaurantId: String,
    branchId: String,
    staff: UserEntity,
    action: String,
    details: String,
  ) {
    dao.insertStaffLog(
      StaffActivityLogEntity(
        id = "log_${UUID.randomUUID().toString().take(8)}",
        restaurantId = restaurantId,
        branchId = branchId,
        userId = staff.id,
        userName = staff.name,
        role = staff.role,
        action = action,
        details = details,
      )
    )
  }

  suspend fun deleteStaffLog(logId: String) {
    dao.deleteStaffLog(logId)
  }

  suspend fun clearStaffLogs(restaurantId: String) {
    dao.clearStaffLogs(restaurantId)
  }

  // --- Customers & Loyalty ---
  suspend fun saveCustomer(customer: CustomerEntity) {
    dao.upsertCustomer(customer)
  }

  suspend fun deleteCustomer(customerId: String) {
    dao.deleteCustomer(customerId)
  }

  suspend fun redeemLoyaltyPoints(customer: CustomerEntity, points: Int): Result<Double> {
    if (points <= 0 || points > customer.loyaltyPoints) {
      return Result.failure(IllegalArgumentException("Insufficient loyalty points."))
    }
    dao.upsertCustomer(customer.copy(loyaltyPoints = customer.loyaltyPoints - points))
    // 1 point = NPR 5 discount
    return Result.success(points * 5.0)
  }

  // --- SaaS Subscription & Super Admin ---
  suspend fun upgradeSubscription(
    restaurant: RestaurantEntity,
    plan: SubscriptionPlan,
    paymentMethod: String,
  ) {
    val durationDays = if (plan == SubscriptionPlan.ENTERPRISE_YEARLY) 365L else 30L
    val now = System.currentTimeMillis()
    db.withTransaction {
      dao.upsertRestaurant(
        restaurant.copy(
          subscriptionPlan = plan.name,
          subscriptionStatus = if (plan == SubscriptionPlan.FREE_TRIAL) "TRIAL" else "ACTIVE",
          subscriptionExpiresAt = now + durationDays * 24 * 60 * 60 * 1000,
          isSuspended = false,
        )
      )
      if (plan.priceNpr > 0) {
        dao.insertSubscriptionPayment(
          SubscriptionPaymentEntity(
            id = "sub_${UUID.randomUUID().toString().take(8)}",
            restaurantId = restaurant.id,
            restaurantName = restaurant.name,
            planName = plan.title,
            amountNpr = plan.priceNpr,
            status = "PAID",
            method = paymentMethod,
          )
        )
      }
    }
  }

  suspend fun toggleRestaurantSuspension(restaurant: RestaurantEntity) {
    val nextSuspended = !restaurant.isSuspended
    dao.upsertRestaurant(
      restaurant.copy(
        isSuspended = nextSuspended,
        subscriptionStatus = if (nextSuspended) "SUSPENDED" else "ACTIVE",
      )
    )
  }

  suspend fun createSupportTicket(restaurant: RestaurantEntity, subject: String, message: String) {
    dao.upsertSupportTicket(
      SupportTicketEntity(
        id = "tkt_${UUID.randomUUID().toString().take(8)}",
        restaurantId = restaurant.id,
        restaurantName = restaurant.name,
        subject = subject.trim(),
        message = message.trim(),
      )
    )
  }

  suspend fun updateSupportTicketStatus(ticket: SupportTicketEntity, status: String) {
    dao.upsertSupportTicket(ticket.copy(status = status))
  }

  suspend fun deleteSupportTicket(ticketId: String) {
    dao.deleteSupportTicket(ticketId)
  }

  suspend fun insertNotification(
    restaurantId: String,
    branchId: String,
    title: String,
    message: String,
    type: String,
  ) {
    dao.insertNotification(
      AppNotificationEntity(
        id = "not_${UUID.randomUUID().toString().take(8)}",
        restaurantId = restaurantId,
        branchId = branchId,
        title = title,
        message = message,
        type = type,
      )
    )
  }

  suspend fun markNotificationsRead(restaurantId: String, branchId: String) {
    dao.markAllNotificationsRead(restaurantId, branchId)
  }

  suspend fun deleteNotification(notificationId: String) {
    dao.deleteNotification(notificationId)
  }

  suspend fun clearNotifications(restaurantId: String, branchId: String) {
    dao.clearNotifications(restaurantId, branchId)
  }

  // --- Initial Database Seed (Real SQLite Records on First Launch) ---
  suspend fun ensureSeeded() {
    if (dao.getUserCount() > 0) return

    db.withTransaction {
      if (dao.getUserCount() > 0) return@withTransaction

      val now = System.currentTimeMillis()
      val hour = 60L * 60 * 1000
      val day = 24L * hour

      val restId = "rest_elvora_kathmandu"
      val branchKtm = "br_durbar_marg"
      val branchPkr = "br_lakeside"

      val ownerId = "usr_owner_1"
      val superAdminId = "usr_superadmin_1"
      val managerId = "usr_manager_1"
      val cashierId = "usr_cashier_1"
      val waiterId = "usr_waiter_1"
      val chefId = "usr_chef_1"
      val deliveryId = "usr_delivery_1"

      dao.upsertRestaurant(
        RestaurantEntity(
          id = restId,
          ownerUserId = ownerId,
          name = "ELVORA Himalayan Kitchen",
          address = "Durbar Marg, Kathmandu 44600, Nepal",
          phone = "+977-01-4428890",
          email = "concierge@elvora.com.np",
          currency = "NPR",
          taxPercent = 13.0,
          serviceChargePercent = 10.0,
          subscriptionPlan = SubscriptionPlan.PRO_MONTHLY.name,
          subscriptionStatus = "ACTIVE",
          subscriptionExpiresAt = now + 26L * day,
        )
      )
      // Second tenant restaurant for Super Admin multi-tenant management
      val rest2Id = "rest_pokhara_roastery"
      val branchRest2 = "br_fewa_roastery"
      dao.upsertRestaurant(
        RestaurantEntity(
          id = rest2Id,
          ownerUserId = "usr_owner_2",
          name = "Annapurna Bistro & Bar",
          address = "Lakeside Street 6, Pokhara",
          phone = "+977-061-465120",
          email = "hello@annapurnabistro.com.np",
          currency = "NPR",
          taxPercent = 13.0,
          serviceChargePercent = 10.0,
          subscriptionPlan = SubscriptionPlan.STARTER_MONTHLY.name,
          subscriptionStatus = "ACTIVE",
          subscriptionExpiresAt = now + 18L * day,
        )
      )
      dao.upsertBranch(BranchEntity(branchKtm, restId, "Durbar Marg Flagship", "Durbar Marg, Kathmandu", "+977-01-4428890", true))
      dao.upsertBranch(BranchEntity(branchPkr, restId, "Pokhara Lakeside", "Lakeside Rd, Pokhara", "+977-061-463210", false))
      dao.upsertBranch(BranchEntity(branchRest2, rest2Id, "Lakeside Main", "Lakeside Street 6, Pokhara", "+977-061-465120", true))

      val defaultPassHash = hashPassword("elvora123")
      listOf(
        UserEntity(ownerId, "Aarav Shrestha", "owner@elvora.com", "9801122334", defaultPassHash, StaffRole.OWNER.name, restId, branchKtm, "1111", checkedIn = true, lastCheckInAt = now - 3 * hour),
        UserEntity(managerId, "Prativa Gurung", "manager@elvora.com", "9802233445", defaultPassHash, StaffRole.MANAGER.name, restId, branchKtm, "2222", checkedIn = true, lastCheckInAt = now - 3 * hour),
        UserEntity(cashierId, "Rohan Tamang", "cashier@elvora.com", "9803344556", defaultPassHash, StaffRole.CASHIER.name, restId, branchKtm, "3333", checkedIn = true, lastCheckInAt = now - 2 * hour),
        UserEntity(waiterId, "Suman Rai", "waiter@elvora.com", "9804455667", defaultPassHash, StaffRole.WAITER.name, restId, branchKtm, "4444", checkedIn = true, lastCheckInAt = now - 2 * hour),
        UserEntity(chefId, "Chef Bikram Thapa", "kitchen@elvora.com", "9805566778", defaultPassHash, StaffRole.KITCHEN_STAFF.name, restId, branchKtm, "5555", checkedIn = true, lastCheckInAt = now - 4 * hour),
        UserEntity(deliveryId, "Nabin Karki", "delivery@elvora.com", "9806677889", defaultPassHash, StaffRole.DELIVERY_STAFF.name, restId, branchKtm, "6666", checkedIn = false),
        UserEntity(superAdminId, "ELVORA Platform Admin", "superadmin@elvora.com", "9800000001", defaultPassHash, StaffRole.SUPER_ADMIN.name, restId, branchKtm, "9999", checkedIn = true),
      ).forEach { dao.upsertUser(it) }

      seedStarterCatalogForRestaurant(restId, branchKtm, includeSampleActivity = true)
      seedStarterCatalogForRestaurant(restId, branchPkr, includeSampleActivity = false)
      seedStarterCatalogForRestaurant(rest2Id, branchRest2, includeSampleActivity = false)

      dao.insertSubscriptionPayment(
        SubscriptionPaymentEntity("sub_101", restId, "ELVORA Himalayan Kitchen", "Elvora Pro", 5999.0, "PAID", "ESEWA", now - 4 * day)
      )
      dao.insertSubscriptionPayment(
        SubscriptionPaymentEntity("sub_102", rest2Id, "Annapurna Bistro & Bar", "Elvora Starter", 2999.0, "PAID", "KHALTI", now - 12 * day)
      )
      dao.upsertSupportTicket(
        SupportTicketEntity("tkt_1", rest2Id, "Annapurna Bistro & Bar", "Thermal KOT Printer Width", "Requesting 80mm ESC/POS layout profile verification.", "IN_PROGRESS", now - 2 * day)
      )
    }
  }

  private suspend fun seedStarterCatalogForRestaurant(
    restaurantId: String,
    branchId: String,
    includeSampleActivity: Boolean = false,
  ) {
    val catMomo = "cat_${branchId}_momo"
    val catThali = "cat_${branchId}_thali"
    val catGrill = "cat_${branchId}_grill"
    val catBar = "cat_${branchId}_bar"

    listOf(
      CategoryEntity(catMomo, restaurantId, branchId, "Signature Momos", KitchenStation.KITCHEN.name, 1),
      CategoryEntity(catThali, restaurantId, branchId, "Royal Thalis", KitchenStation.KITCHEN.name, 2),
      CategoryEntity(catGrill, restaurantId, branchId, "Tandoor & Grills", KitchenStation.KITCHEN.name, 3),
      CategoryEntity(catBar, restaurantId, branchId, "Craft Bar & Coffee", KitchenStation.BAR.name, 4),
    ).forEach { dao.upsertCategory(it) }

    // Suppliers & Inventory
    val sup1 = SupplierEntity("sup_${branchId}_1", restaurantId, branchId, "Himalayan Fresh Farms", "+977-9841223344", "Produce & Meats", 12500.0)
    val sup2 = SupplierEntity("sup_${branchId}_2", restaurantId, branchId, "Kathmandu Beverage Guild", "+977-9851199887", "Coffee & Beverages", 6400.0)
    dao.upsertSupplier(sup1)
    dao.upsertSupplier(sup2)

    val invFlour = "inv_${branchId}_flour"
    val invChicken = "inv_${branchId}_chicken"
    val invBasmati = "inv_${branchId}_rice"
    val invCoffee = "inv_${branchId}_coffee"
    val invCheese = "inv_${branchId}_cheese"
    val now = System.currentTimeMillis()
    val day = 24L * 60 * 60 * 1000

    listOf(
      InventoryItemEntity(invFlour, restaurantId, branchId, "Artisan Momo Flour", "kg", 24.5, 8.0, 140.0, sup1.id, sup1.name, now + 45 * day),
      InventoryItemEntity(invChicken, restaurantId, branchId, "Free-Range Chicken Mince", "kg", 14.0, 5.0, 480.0, sup1.id, sup1.name, now + 3 * day),
      InventoryItemEntity(invBasmati, restaurantId, branchId, "Aged Basmati Rice", "kg", 42.0, 15.0, 185.0, sup1.id, sup1.name, now + 120 * day),
      InventoryItemEntity(invCoffee, restaurantId, branchId, "Illy Espresso Beans", "kg", 2.4, 3.0, 2800.0, sup2.id, sup2.name, now + 60 * day),
      InventoryItemEntity(invCheese, restaurantId, branchId, "Himalayan Yak Cheese", "kg", 3.2, 4.0, 1450.0, sup1.id, sup1.name, now + 5 * day),
    ).forEach { dao.upsertInventoryItem(it) }

    val m1 = MenuItemEntity(
      id = "menu_${branchId}_1",
      restaurantId = restaurantId,
      branchId = branchId,
      categoryId = catMomo,
      name = "Jhol Chicken Momo",
      description = "Hand-pleated steamed dumplings bathed in roasted sesame & Sichuan timur tomato jhol.",
      priceNpr = 380.0,
      discountPercent = 0.0,
      isVeg = false,
      available = true,
      isCombo = false,
      menuChannel = MenuChannel.ALL.name,
      station = KitchenStation.KITCHEN.name,
      variantsSpec = "Half (6 pcs):-100,Full (10 pcs):0,Platter (16 pcs):190",
      addonsSpec = "Extra Sesame Jhol:50,Chili Oil:35",
      recipeSpec = "$invFlour:0.15,$invChicken:0.20",
      imageKey = "momo",
      soldCount = if (includeSampleActivity) 48 else 0,
    )
    val m2 = MenuItemEntity(
      id = "menu_${branchId}_2",
      restaurantId = restaurantId,
      branchId = branchId,
      categoryId = catMomo,
      name = "Truffle Mushroom Veg Momo",
      description = "Wild shiitake, bok choy & yak cheese parcels with roasted tomato-cilantro achar.",
      priceNpr = 340.0,
      discountPercent = 10.0,
      isVeg = true,
      available = true,
      menuChannel = MenuChannel.ALL.name,
      station = KitchenStation.KITCHEN.name,
      variantsSpec = "Steamed:0,Kothey Pan-Seared:40,C-Momo Chili:60",
      addonsSpec = "Yak Cheese Melt:90,Crispy Garlic:40",
      recipeSpec = "$invFlour:0.15,$invCheese:0.08",
      imageKey = "momo",
      soldCount = if (includeSampleActivity) 36 else 0,
    )
    val m3 = MenuItemEntity(
      id = "menu_${branchId}_3",
      restaurantId = restaurantId,
      branchId = branchId,
      categoryId = catThali,
      name = "Elvora Royal Thakali Thali",
      description = "Mustang black dal, slow-braised mutton or paneer curry, gundruk, ghee rice & papad.",
      priceNpr = 890.0,
      isVeg = false,
      available = true,
      isCombo = true,
      menuChannel = MenuChannel.ALL.name,
      station = KitchenStation.KITCHEN.name,
      variantsSpec = "Mutton Thali:0,Local Chicken Thali:-120,Paneer Veg Thali:-190",
      addonsSpec = "Extra Ghee:60,Mutton Sukuti Side:220",
      recipeSpec = "$invBasmati:0.25,$invChicken:0.25",
      imageKey = "thali",
      soldCount = if (includeSampleActivity) 29 else 0,
    )
    val m4 = MenuItemEntity(
      id = "menu_${branchId}_4",
      restaurantId = restaurantId,
      branchId = branchId,
      categoryId = catGrill,
      name = "Himalayan Herb Sekuwa Platter",
      description = "Charcoal-grilled spiced chicken skewers served with beaten rice & mint chutney.",
      priceNpr = 640.0,
      isVeg = false,
      available = true,
      menuChannel = MenuChannel.ALL.name,
      station = KitchenStation.KITCHEN.name,
      variantsSpec = "Regular:0,Family Share:450",
      addonsSpec = "Extra Bhatmas Sadeko:110",
      recipeSpec = "$invChicken:0.35",
      imageKey = "thali",
      soldCount = if (includeSampleActivity) 21 else 0,
    )
    val m5 = MenuItemEntity(
      id = "menu_${branchId}_5",
      restaurantId = restaurantId,
      branchId = branchId,
      categoryId = catBar,
      name = "Smoked Orange Cold Brew",
      description = "18-hour single-origin Illy cold brew infused with charred navel orange & rosemary.",
      priceNpr = 320.0,
      isVeg = true,
      available = true,
      menuChannel = MenuChannel.ALL.name,
      station = KitchenStation.BAR.name,
      variantsSpec = "Regular:0,Double Espresso Shot:90",
      addonsSpec = "Oat Milk:70,Vanilla Bean Foam:60",
      recipeSpec = "$invCoffee:0.03",
      imageKey = "beverage",
      soldCount = if (includeSampleActivity) 42 else 0,
    )
    val m6 = MenuItemEntity(
      id = "menu_${branchId}_6",
      restaurantId = restaurantId,
      branchId = branchId,
      categoryId = catBar,
      name = "Himalayan Yuzu Peach Fizz",
      description = "Sparkling botanical mocktail with Nepali peach reduction, yuzu & crushed mint.",
      priceNpr = 290.0,
      isVeg = true,
      available = true,
      menuChannel = MenuChannel.ALL.name,
      station = KitchenStation.BAR.name,
      variantsSpec = "Glass:0,Pitcher (4x):760",
      addonsSpec = "Chia Pearls:45",
      recipeSpec = "",
      imageKey = "beverage",
      soldCount = if (includeSampleActivity) 31 else 0,
    )
    listOf(m1, m2, m3, m4, m5, m6).forEach { dao.upsertMenuItem(it) }

    // Dining Tables across 4 areas
    val t1 = DiningTableEntity("tbl_${branchId}_1", restaurantId, branchId, "T1", "Table 1", "Indoor Main", 4, TableStatus.OCCUPIED.name)
    val t2 = DiningTableEntity("tbl_${branchId}_2", restaurantId, branchId, "T2", "Table 2", "Indoor Main", 2, TableStatus.AVAILABLE.name)
    val t3 = DiningTableEntity("tbl_${branchId}_3", restaurantId, branchId, "T3", "Table 3", "Indoor Main", 6, TableStatus.RESERVED.name)
    val t4 = DiningTableEntity("tbl_${branchId}_4", restaurantId, branchId, "R1", "Rooftop 1", "Rooftop Terrace", 4, TableStatus.OCCUPIED.name)
    val t5 = DiningTableEntity("tbl_${branchId}_5", restaurantId, branchId, "R2", "Rooftop 2", "Rooftop Terrace", 4, TableStatus.AVAILABLE.name)
    val t6 = DiningTableEntity("tbl_${branchId}_6", restaurantId, branchId, "G1", "Garden 1", "Garden Patio", 6, TableStatus.AVAILABLE.name)
    val t7 = DiningTableEntity("tbl_${branchId}_7", restaurantId, branchId, "V1", "Royal Suite", "VIP Lounge", 8, TableStatus.AVAILABLE.name)
    listOf(t1, t2, t3, t4, t5, t6, t7).forEach { dao.upsertTable(it) }

    if (!includeSampleActivity) return

    // Customers
    val c1 = CustomerEntity("cust_1", restaurantId, "Anisha Lama", "9841001122", "anisha@example.com", 145, 14500.0, 6, "1996-04-12", "Prefers extra timur achar")
    val c2 = CustomerEntity("cust_2", restaurantId, "Bibek Adhikari", "9851002233", "bibek@example.com", 92, 9200.0, 4, "1993-12-18", "Regular espresso guest")
    val c3 = CustomerEntity("cust_3", restaurantId, "Kriti Maharjan", "9801003344", "kriti@example.com", 64, 6400.0, 3, "1998-08-03", "Vegetarian menu lover")
    listOf(c1, c2, c3).forEach { dao.upsertCustomer(it) }

    // Reservations
    dao.upsertReservation(
      ReservationEntity("res_1", restaurantId, branchId, t3.id, t3.name, "Dipendra Basnet", "9849112233", 5, now + 2 * 60 * 60 * 1000, "Anniversary dinner setup")
    )

    // Historical & Live Orders (so dashboard charts, KOT/BOT, POS & reports reflect real SQLite rows immediately!)
    val ordCompleted1 = OrderEntity(
      id = "ord_seed_1",
      restaurantId = restaurantId,
      branchId = branchId,
      orderNumber = "ELV-1038",
      orderType = OrderType.DINE_IN.name,
      status = OrderStatus.COMPLETED.name,
      tableId = t2.id,
      tableName = t2.name,
      customerId = c1.id,
      customerName = c1.name,
      customerPhone = c1.phone,
      subtotalNpr = 1910.0,
      discountNpr = 0.0,
      taxNpr = 273.13,
      serviceChargeNpr = 191.0,
      totalNpr = 2374.13,
      paidAmountNpr = 2374.13,
      paymentStatus = PaymentStatus.PAID.name,
      paymentMethod = PaymentMethod.ESEWA.name,
      staffId = "usr_cashier_1",
      staffName = "Rohan Tamang",
      inventoryDeducted = true,
      createdAt = now - 3 * 60 * 60 * 1000,
      updatedAt = now - 2 * 60 * 60 * 1000,
    )
    val ordCompleted2 = OrderEntity(
      id = "ord_seed_2",
      restaurantId = restaurantId,
      branchId = branchId,
      orderNumber = "ELV-1039",
      orderType = OrderType.TAKEAWAY.name,
      status = OrderStatus.COMPLETED.name,
      customerId = c2.id,
      customerName = c2.name,
      customerPhone = c2.phone,
      subtotalNpr = 1360.0,
      discountNpr = 100.0,
      taxNpr = 163.8,
      serviceChargeNpr = 0.0,
      totalNpr = 1423.8,
      paidAmountNpr = 1423.8,
      paymentStatus = PaymentStatus.PAID.name,
      paymentMethod = PaymentMethod.KHALTI.name,
      staffId = "usr_cashier_1",
      staffName = "Rohan Tamang",
      inventoryDeducted = true,
      createdAt = now - 1 * day,
      updatedAt = now - 1 * day,
    )
    val ordCompleted3 = OrderEntity(
      id = "ord_seed_3",
      restaurantId = restaurantId,
      branchId = branchId,
      orderNumber = "ELV-1040",
      orderType = OrderType.DELIVERY.name,
      status = OrderStatus.COMPLETED.name,
      customerId = c3.id,
      customerName = c3.name,
      customerPhone = c3.phone,
      deliveryAddress = "Jhamsikhel, Lalitpur",
      subtotalNpr = 1650.0,
      discountNpr = 0.0,
      taxNpr = 214.5,
      serviceChargeNpr = 0.0,
      totalNpr = 1864.5,
      paidAmountNpr = 1864.5,
      paymentStatus = PaymentStatus.PAID.name,
      paymentMethod = PaymentMethod.CARD.name,
      staffId = "usr_manager_1",
      staffName = "Prativa Gurung",
      inventoryDeducted = true,
      createdAt = now - 2 * day,
      updatedAt = now - 2 * day,
    )
    val ordLive1 = OrderEntity(
      id = "ord_seed_4",
      restaurantId = restaurantId,
      branchId = branchId,
      orderNumber = "ELV-1041",
      orderType = OrderType.QR_DINE_IN.name,
      status = OrderStatus.PREPARING.name,
      tableId = t1.id,
      tableName = t1.name,
      customerName = "Table 1 Guest",
      subtotalNpr = 1590.0,
      taxNpr = 227.37,
      serviceChargeNpr = 159.0,
      totalNpr = 1976.37,
      paidAmountNpr = 0.0,
      paymentStatus = PaymentStatus.UNPAID.name,
      paymentMethod = PaymentMethod.NONE.name,
      specialInstructions = "Less spicy jhol on one momo plate",
      staffId = "qr_guest",
      staffName = "QR Self-Order",
      createdAt = now - 12 * 60 * 1000,
      updatedAt = now - 8 * 60 * 1000,
    )
    val ordLive2 = OrderEntity(
      id = "ord_seed_5",
      restaurantId = restaurantId,
      branchId = branchId,
      orderNumber = "ELV-1042",
      orderType = OrderType.DINE_IN.name,
      status = OrderStatus.NEW.name,
      tableId = t4.id,
      tableName = t4.name,
      customerName = "Rooftop Guest",
      subtotalNpr = 930.0,
      taxNpr = 132.99,
      serviceChargeNpr = 93.0,
      totalNpr = 1155.99,
      paidAmountNpr = 0.0,
      paymentStatus = PaymentStatus.UNPAID.name,
      paymentMethod = PaymentMethod.NONE.name,
      specialInstructions = "Serve cold brew before starters",
      staffId = "usr_waiter_1",
      staffName = "Suman Rai",
      createdAt = now - 4 * 60 * 1000,
      updatedAt = now - 4 * 60 * 1000,
    )
    listOf(ordCompleted1, ordCompleted2, ordCompleted3, ordLive1, ordLive2).forEach { dao.upsertOrder(it) }
    dao.upsertTable(t1.copy(currentOrderId = ordLive1.id))
    dao.upsertTable(t4.copy(currentOrderId = ordLive2.id))

    dao.upsertOrderItems(
      listOf(
        OrderItemEntity("oi_s1", ordCompleted1.id, restaurantId, branchId, m3.id, m3.name, KitchenStation.KITCHEN.name, 2, 890.0, "Mutton Thali", "", "", OrderStatus.SERVED.name),
        OrderItemEntity("oi_s2", ordCompleted2.id, restaurantId, branchId, m1.id, m1.name, KitchenStation.KITCHEN.name, 2, 380.0, "Full (10 pcs)", "", "", OrderStatus.SERVED.name),
        OrderItemEntity("oi_s3", ordCompleted2.id, restaurantId, branchId, m5.id, m5.name, KitchenStation.BAR.name, 2, 300.0, "Regular", "", "", OrderStatus.SERVED.name),
        OrderItemEntity("oi_s4", ordCompleted3.id, restaurantId, branchId, m4.id, m4.name, KitchenStation.KITCHEN.name, 2, 640.0, "Regular", "", "", OrderStatus.SERVED.name),
        OrderItemEntity("oi_s5", ordLive1.id, restaurantId, branchId, m1.id, m1.name, KitchenStation.KITCHEN.name, 2, 380.0, "Full (10 pcs)", "Extra Sesame Jhol", "1x mild spice", OrderStatus.PREPARING.name),
        OrderItemEntity("oi_s6", ordLive1.id, restaurantId, branchId, m3.id, m3.name, KitchenStation.KITCHEN.name, 1, 830.0, "Local Chicken Thali", "", "", OrderStatus.PREPARING.name),
        OrderItemEntity("oi_s7", ordLive2.id, restaurantId, branchId, m4.id, m4.name, KitchenStation.KITCHEN.name, 1, 640.0, "Regular", "", "", OrderStatus.NEW.name),
        OrderItemEntity("oi_s8", ordLive2.id, restaurantId, branchId, m5.id, m5.name, KitchenStation.BAR.name, 1, 290.0, "Regular", "", "Extra ice", OrderStatus.NEW.name),
      )
    )

    listOf(
      PaymentTransactionEntity("pay_s1", restaurantId, branchId, ordCompleted1.id, ordCompleted1.orderNumber, ordCompleted1.totalNpr, PaymentMethod.ESEWA.name, "ESW-99421", false, "", "Rohan Tamang", now - 2 * 60 * 60 * 1000),
      PaymentTransactionEntity("pay_s2", restaurantId, branchId, ordCompleted2.id, ordCompleted2.orderNumber, ordCompleted2.totalNpr, PaymentMethod.KHALTI.name, "KHL-77219", false, "", "Rohan Tamang", now - 1 * day),
      PaymentTransactionEntity("pay_s3", restaurantId, branchId, ordCompleted3.id, ordCompleted3.orderNumber, ordCompleted3.totalNpr, PaymentMethod.CARD.name, "VISA-4821", false, "", "Prativa Gurung", now - 2 * day),
    ).forEach { dao.upsertPayment(it) }

    listOf(
      ExpenseEntity("exp_s1", restaurantId, branchId, "Fresh Chicken & Produce", "PURCHASE", 1850.0, "CASH", "Daily kitchen morning market", now - 5 * 60 * 60 * 1000),
      ExpenseEntity("exp_s2", restaurantId, branchId, "NEA Electricity Bill", "UTILITIES", 1420.0, "ESEWA", "Monthly commercial meter", now - 2 * day),
    ).forEach { dao.upsertExpense(it) }

    dao.insertNotification(
      AppNotificationEntity("not_s1", restaurantId, branchId, "Low Stock Alert: Illy Espresso Beans", "Only 2.40 kg remaining (threshold 3.0 kg)", "LOW_STOCK", false, now - 30 * 60 * 1000)
    )
    dao.insertNotification(
      AppNotificationEntity("not_s2", restaurantId, branchId, "New QR Order ELV-1041", "Table 1 Guest placed an order via Table QR Menu", "ORDER_NEW", false, now - 12 * 60 * 1000)
    )
  }
}
