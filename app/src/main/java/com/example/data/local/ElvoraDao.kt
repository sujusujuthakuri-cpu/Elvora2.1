package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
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
import com.example.data.model.PaymentTransactionEntity
import com.example.data.model.ReservationEntity
import com.example.data.model.RestaurantEntity
import com.example.data.model.StaffActivityLogEntity
import com.example.data.model.StockMovementEntity
import com.example.data.model.SubscriptionPaymentEntity
import com.example.data.model.SupplierEntity
import com.example.data.model.SupportTicketEntity
import com.example.data.model.UserEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ElvoraDao {

  // --- Users & Auth ---
  @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:identifier) OR phone = :identifier LIMIT 1")
  suspend fun findUserByEmailOrPhone(identifier: String): UserEntity?

  @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
  suspend fun getUserById(userId: String): UserEntity?

  @Query("SELECT * FROM users WHERE restaurantId = :restaurantId ORDER BY createdAt ASC")
  fun observeStaff(restaurantId: String): Flow<List<UserEntity>>

  @Query("SELECT * FROM users")
  fun observeAllUsers(): Flow<List<UserEntity>>

  @Query("SELECT COUNT(*) FROM users")
  suspend fun getUserCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertUser(user: UserEntity)

  @Query("DELETE FROM users WHERE id = :userId")
  suspend fun deleteUserById(userId: String)

  // --- Restaurants & Branches ---
  @Query("SELECT * FROM restaurants ORDER BY createdAt DESC")
  fun observeAllRestaurants(): Flow<List<RestaurantEntity>>

  @Query("SELECT * FROM restaurants WHERE id = :restaurantId LIMIT 1")
  fun observeRestaurant(restaurantId: String): Flow<RestaurantEntity?>

  @Query("SELECT * FROM restaurants WHERE id = :restaurantId LIMIT 1")
  suspend fun getRestaurantById(restaurantId: String): RestaurantEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRestaurant(restaurant: RestaurantEntity)

  @Query("SELECT * FROM branches WHERE restaurantId = :restaurantId ORDER BY isMainBranch DESC, createdAt ASC")
  fun observeBranches(restaurantId: String): Flow<List<BranchEntity>>

  @Query("SELECT * FROM branches WHERE restaurantId = :restaurantId ORDER BY isMainBranch DESC, createdAt ASC")
  suspend fun getBranchesForRestaurant(restaurantId: String): List<BranchEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertBranch(branch: BranchEntity)

  @Query("DELETE FROM branches WHERE id = :branchId")
  suspend fun deleteBranch(branchId: String)

  // --- Categories & Menu ---
  @Query("SELECT * FROM categories WHERE restaurantId = :restaurantId AND branchId = :branchId ORDER BY sortOrder ASC, name ASC")
  fun observeCategories(restaurantId: String, branchId: String): Flow<List<CategoryEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCategory(category: CategoryEntity)

  @Query("DELETE FROM categories WHERE id = :categoryId")
  suspend fun deleteCategory(categoryId: String)

  @Query("SELECT * FROM menu_items WHERE restaurantId = :restaurantId AND branchId = :branchId ORDER BY soldCount DESC, name ASC")
  fun observeMenuItems(restaurantId: String, branchId: String): Flow<List<MenuItemEntity>>

  @Query("SELECT * FROM menu_items WHERE id = :itemId LIMIT 1")
  suspend fun getMenuItemById(itemId: String): MenuItemEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMenuItem(item: MenuItemEntity)

  @Query("DELETE FROM menu_items WHERE id = :itemId")
  suspend fun deleteMenuItem(itemId: String)

  // --- Tables & Reservations ---
  @Query("SELECT * FROM dining_tables WHERE restaurantId = :restaurantId AND branchId = :branchId ORDER BY area ASC, tableNumber ASC")
  fun observeTables(restaurantId: String, branchId: String): Flow<List<DiningTableEntity>>

  @Query("SELECT * FROM dining_tables WHERE id = :tableId LIMIT 1")
  suspend fun getTableById(tableId: String): DiningTableEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertTable(table: DiningTableEntity)

  @Query("DELETE FROM dining_tables WHERE id = :tableId")
  suspend fun deleteTable(tableId: String)

  @Query("SELECT * FROM reservations WHERE restaurantId = :restaurantId AND branchId = :branchId ORDER BY reservedForMillis ASC")
  fun observeReservations(restaurantId: String, branchId: String): Flow<List<ReservationEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertReservation(reservation: ReservationEntity)

  @Query("DELETE FROM reservations WHERE id = :reservationId")
  suspend fun deleteReservation(reservationId: String)

  // --- Orders & Order Items ---
  @Query("SELECT * FROM orders WHERE restaurantId = :restaurantId AND branchId = :branchId ORDER BY createdAt DESC")
  fun observeOrders(restaurantId: String, branchId: String): Flow<List<OrderEntity>>

  @Query("SELECT * FROM orders WHERE id = :orderId LIMIT 1")
  suspend fun getOrderById(orderId: String): OrderEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertOrder(order: OrderEntity)

  @Query("SELECT * FROM order_items WHERE restaurantId = :restaurantId AND branchId = :branchId")
  fun observeOrderItemsForBranch(restaurantId: String, branchId: String): Flow<List<OrderItemEntity>>

  @Query("SELECT * FROM order_items WHERE orderId = :orderId")
  suspend fun getOrderItemsForOrder(orderId: String): List<OrderItemEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertOrderItems(items: List<OrderItemEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertOrderItem(item: OrderItemEntity)

  @Query("DELETE FROM order_items WHERE orderId = :orderId")
  suspend fun deleteOrderItemsForOrder(orderId: String)

  @Query("DELETE FROM orders WHERE id = :orderId")
  suspend fun deleteOrderById(orderId: String)

  // --- Payments ---
  @Query("SELECT * FROM payment_transactions WHERE restaurantId = :restaurantId AND branchId = :branchId ORDER BY createdAt DESC")
  fun observePayments(restaurantId: String, branchId: String): Flow<List<PaymentTransactionEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPayment(payment: PaymentTransactionEntity)

  @Query("DELETE FROM payment_transactions WHERE orderId = :orderId")
  suspend fun deletePaymentsForOrder(orderId: String)

  // --- Inventory, Suppliers & Stock Movements ---
  @Query("SELECT * FROM inventory_items WHERE restaurantId = :restaurantId AND branchId = :branchId ORDER BY name ASC")
  fun observeInventory(restaurantId: String, branchId: String): Flow<List<InventoryItemEntity>>

  @Query("SELECT * FROM inventory_items WHERE id = :id LIMIT 1")
  suspend fun getInventoryItemById(id: String): InventoryItemEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertInventoryItem(item: InventoryItemEntity)

  @Query("DELETE FROM inventory_items WHERE id = :itemId")
  suspend fun deleteInventoryItem(itemId: String)

  @Query("SELECT * FROM suppliers WHERE restaurantId = :restaurantId AND branchId = :branchId ORDER BY name ASC")
  fun observeSuppliers(restaurantId: String, branchId: String): Flow<List<SupplierEntity>>

  @Query("SELECT * FROM suppliers WHERE id = :id LIMIT 1")
  suspend fun getSupplierById(id: String): SupplierEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSupplier(supplier: SupplierEntity)

  @Query("DELETE FROM suppliers WHERE id = :supplierId")
  suspend fun deleteSupplier(supplierId: String)

  @Query("SELECT * FROM stock_movements WHERE restaurantId = :restaurantId AND branchId = :branchId ORDER BY createdAt DESC")
  fun observeStockMovements(restaurantId: String, branchId: String): Flow<List<StockMovementEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertStockMovement(movement: StockMovementEntity)

  @Query("DELETE FROM stock_movements WHERE id = :movementId")
  suspend fun deleteStockMovement(movementId: String)

  // --- Expenses ---
  @Query("SELECT * FROM expenses WHERE restaurantId = :restaurantId AND branchId = :branchId ORDER BY createdAt DESC")
  fun observeExpenses(restaurantId: String, branchId: String): Flow<List<ExpenseEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertExpense(expense: ExpenseEntity)

  @Query("DELETE FROM expenses WHERE id = :expenseId")
  suspend fun deleteExpense(expenseId: String)

  // --- Customers ---
  @Query("SELECT * FROM customers WHERE restaurantId = :restaurantId ORDER BY totalSpentNpr DESC, name ASC")
  fun observeCustomers(restaurantId: String): Flow<List<CustomerEntity>>

  @Query("SELECT * FROM customers WHERE id = :customerId LIMIT 1")
  suspend fun getCustomerById(customerId: String): CustomerEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCustomer(customer: CustomerEntity)

  @Query("DELETE FROM customers WHERE id = :customerId")
  suspend fun deleteCustomer(customerId: String)

  // --- Staff Activity Logs ---
  @Query("SELECT * FROM staff_logs WHERE restaurantId = :restaurantId ORDER BY createdAt DESC LIMIT 100")
  fun observeStaffLogs(restaurantId: String): Flow<List<StaffActivityLogEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertStaffLog(log: StaffActivityLogEntity)

  @Query("DELETE FROM staff_logs WHERE id = :logId")
  suspend fun deleteStaffLog(logId: String)

  @Query("DELETE FROM staff_logs WHERE restaurantId = :restaurantId")
  suspend fun clearStaffLogs(restaurantId: String)

  // --- Subscriptions & Support (SaaS + Super Admin) ---
  @Query("SELECT * FROM subscription_payments ORDER BY createdAt DESC")
  fun observeAllSubscriptionPayments(): Flow<List<SubscriptionPaymentEntity>>

  @Query("SELECT * FROM subscription_payments WHERE restaurantId = :restaurantId ORDER BY createdAt DESC")
  fun observeRestaurantSubscriptionPayments(restaurantId: String): Flow<List<SubscriptionPaymentEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSubscriptionPayment(payment: SubscriptionPaymentEntity)

  @Query("SELECT * FROM support_tickets ORDER BY createdAt DESC")
  fun observeAllSupportTickets(): Flow<List<SupportTicketEntity>>

  @Query("SELECT * FROM support_tickets WHERE restaurantId = :restaurantId ORDER BY createdAt DESC")
  fun observeRestaurantSupportTickets(restaurantId: String): Flow<List<SupportTicketEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSupportTicket(ticket: SupportTicketEntity)

  @Query("DELETE FROM support_tickets WHERE id = :ticketId")
  suspend fun deleteSupportTicket(ticketId: String)

  // --- Notifications ---
  @Query("SELECT * FROM notifications WHERE restaurantId = :restaurantId AND branchId = :branchId ORDER BY createdAt DESC LIMIT 50")
  fun observeNotifications(restaurantId: String, branchId: String): Flow<List<AppNotificationEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertNotification(notification: AppNotificationEntity)

  @Query("UPDATE notifications SET isRead = 1 WHERE restaurantId = :restaurantId AND branchId = :branchId")
  suspend fun markAllNotificationsRead(restaurantId: String, branchId: String)

  @Query("DELETE FROM notifications WHERE id = :notificationId")
  suspend fun deleteNotification(notificationId: String)

  @Query("DELETE FROM notifications WHERE restaurantId = :restaurantId AND branchId = :branchId")
  suspend fun clearNotifications(restaurantId: String, branchId: String)
}
