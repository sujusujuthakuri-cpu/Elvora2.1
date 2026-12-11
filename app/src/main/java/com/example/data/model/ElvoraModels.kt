package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class StaffRole(val label: String, val level: Int) {
  SUPER_ADMIN("Super Admin", 100),
  OWNER("Restaurant Owner", 90),
  MANAGER("Manager", 75),
  CASHIER("Cashier", 55),
  WAITER("Waiter", 40),
  KITCHEN_STAFF("Kitchen Staff", 35),
  DELIVERY_STAFF("Delivery Staff", 30);

  fun canAccessPos(): Boolean = this in setOf(OWNER, MANAGER, CASHIER, WAITER)
  fun canManageBilling(): Boolean = this in setOf(OWNER, MANAGER, CASHIER)
  fun canAccessKds(): Boolean = this in setOf(OWNER, MANAGER, KITCHEN_STAFF, WAITER)
  fun canManageMenu(): Boolean = this in setOf(OWNER, MANAGER)
  fun canManageInventory(): Boolean = this in setOf(OWNER, MANAGER, KITCHEN_STAFF)
  fun canAccessAccounting(): Boolean = this in setOf(OWNER, MANAGER, CASHIER)
  fun canManageStaff(): Boolean = this in setOf(OWNER, MANAGER)
  fun canAccessReports(): Boolean = this in setOf(OWNER, MANAGER, CASHIER)
  fun canManageSettings(): Boolean = this in setOf(OWNER, MANAGER)
  fun isSuperAdmin(): Boolean = this == SUPER_ADMIN
}

enum class OrderType(val label: String) {
  DINE_IN("Dine-In"),
  QR_DINE_IN("QR Dine-In"),
  TAKEAWAY("Takeaway"),
  DELIVERY("Delivery"),
  ONLINE("Online"),
}

enum class OrderStatus(val label: String) {
  NEW("New"),
  ACCEPTED("Accepted"),
  PREPARING("Preparing"),
  READY("Ready"),
  SERVED("Served"),
  COMPLETED("Completed"),
  CANCELLED("Cancelled");

  fun nextOperationalStatus(): OrderStatus? = when (this) {
    NEW -> ACCEPTED
    ACCEPTED -> PREPARING
    PREPARING -> READY
    READY -> SERVED
    SERVED -> COMPLETED
    COMPLETED, CANCELLED -> null
  }
}

enum class PaymentStatus(val label: String) {
  UNPAID("Unpaid"),
  PARTIAL("Partial"),
  PAID("Paid"),
  REFUNDED("Refunded"),
}

enum class PaymentMethod(val label: String) {
  NONE("Unpaid"),
  CASH("Cash"),
  CARD("Card"),
  ESEWA("eSewa"),
  KHALTI("Khalti"),
  SPLIT("Split"),
}

enum class KitchenStation(val label: String) {
  KITCHEN("Kitchen (KOT)"),
  BAR("Bar (BOT)"),
}

enum class TableStatus(val label: String) {
  AVAILABLE("Available"),
  OCCUPIED("Occupied"),
  RESERVED("Reserved"),
  CLEANING("Cleaning"),
}

enum class MenuChannel(val label: String) {
  ALL("All Channels"),
  DINE_IN("Dine-In Only"),
  DELIVERY("Delivery Only"),
}

enum class SubscriptionPlan(
  val title: String,
  val cycle: String,
  val priceNpr: Double,
  val maxBranches: Int,
  val tagline: String,
) {
  FREE_TRIAL("14-Day Free Trial", "Trial", 0.0, 2, "Full access to explore ELVORA"),
  STARTER_MONTHLY("Elvora Starter", "Monthly", 2999.0, 1, "Single branch POS, QR Menu & KDS"),
  PRO_MONTHLY("Elvora Pro", "Monthly", 5999.0, 5, "Multi-branch, Inventory Recipes & Analytics"),
  ENTERPRISE_YEARLY("Elvora Enterprise", "Yearly", 54999.0, 25, "Unlimited scale + priority support"),
}

@Entity(tableName = "users")
data class UserEntity(
  @PrimaryKey val id: String,
  val name: String,
  val email: String,
  val phone: String,
  val passwordHash: String,
  val role: String,
  val restaurantId: String,
  val branchId: String,
  val pinCode: String,
  val active: Boolean = true,
  val checkedIn: Boolean = false,
  val shiftStart: String = "09:00 AM",
  val shiftEnd: String = "06:00 PM",
  val lastCheckInAt: Long = 0L,
  val photoUri: String? = null,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "restaurants")
data class RestaurantEntity(
  @PrimaryKey val id: String,
  val ownerUserId: String,
  val name: String,
  val address: String,
  val phone: String,
  val email: String,
  val currency: String = "NPR",
  val taxPercent: Double = 13.0,
  val serviceChargePercent: Double = 10.0,
  val logoUri: String? = null,
  val subscriptionPlan: String = SubscriptionPlan.PRO_MONTHLY.name,
  val subscriptionStatus: String = "ACTIVE",
  val subscriptionExpiresAt: Long = System.currentTimeMillis() + 30L * 24 * 60 * 60 * 1000,
  val isSuspended: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "branches")
data class BranchEntity(
  @PrimaryKey val id: String,
  val restaurantId: String,
  val name: String,
  val address: String,
  val phone: String,
  val isMainBranch: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "categories")
data class CategoryEntity(
  @PrimaryKey val id: String,
  val restaurantId: String,
  val branchId: String,
  val name: String,
  val station: String = KitchenStation.KITCHEN.name,
  val sortOrder: Int = 0,
)

@Entity(tableName = "menu_items")
data class MenuItemEntity(
  @PrimaryKey val id: String,
  val restaurantId: String,
  val branchId: String,
  val categoryId: String,
  val name: String,
  val description: String,
  val priceNpr: Double,
  val discountPercent: Double = 0.0,
  val isVeg: Boolean = true,
  val available: Boolean = true,
  val isCombo: Boolean = false,
  val menuChannel: String = MenuChannel.ALL.name,
  val station: String = KitchenStation.KITCHEN.name,
  val variantsSpec: String = "",
  val addonsSpec: String = "",
  val recipeSpec: String = "",
  val imageKey: String = "momo",
  val customImageUri: String? = null,
  val soldCount: Int = 0,
)

@Entity(tableName = "dining_tables")
data class DiningTableEntity(
  @PrimaryKey val id: String,
  val restaurantId: String,
  val branchId: String,
  val tableNumber: String,
  val name: String,
  val area: String,
  val capacity: Int,
  val status: String = TableStatus.AVAILABLE.name,
  val mergedWithTableId: String? = null,
  val currentOrderId: String? = null,
  val qrColorHex: String = "#0F172A",
  val qrTagline: String = "Scan to Order • Powered by ELVORA",
)

@Entity(tableName = "reservations")
data class ReservationEntity(
  @PrimaryKey val id: String,
  val restaurantId: String,
  val branchId: String,
  val tableId: String,
  val tableName: String,
  val customerName: String,
  val customerPhone: String,
  val partySize: Int,
  val reservedForMillis: Long,
  val notes: String = "",
  val status: String = "CONFIRMED",
)

@Entity(tableName = "orders")
data class OrderEntity(
  @PrimaryKey val id: String,
  val restaurantId: String,
  val branchId: String,
  val orderNumber: String,
  val orderType: String,
  val status: String,
  val tableId: String? = null,
  val tableName: String? = null,
  val customerId: String? = null,
  val customerName: String = "Walk-In Guest",
  val customerPhone: String = "",
  val deliveryAddress: String = "",
  val subtotalNpr: Double,
  val discountNpr: Double = 0.0,
  val taxNpr: Double = 0.0,
  val serviceChargeNpr: Double = 0.0,
  val totalNpr: Double,
  val paidAmountNpr: Double = 0.0,
  val paymentStatus: String = PaymentStatus.UNPAID.name,
  val paymentMethod: String = PaymentMethod.NONE.name,
  val specialInstructions: String = "",
  val staffId: String = "",
  val staffName: String = "POS Counter",
  val inventoryDeducted: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "order_items")
data class OrderItemEntity(
  @PrimaryKey val id: String,
  val orderId: String,
  val restaurantId: String,
  val branchId: String,
  val menuItemId: String,
  val name: String,
  val station: String,
  val quantity: Int,
  val unitPriceNpr: Double,
  val variantName: String = "",
  val addonsSummary: String = "",
  val notes: String = "",
  val ticketStatus: String = OrderStatus.NEW.name,
)

@Entity(tableName = "payment_transactions")
data class PaymentTransactionEntity(
  @PrimaryKey val id: String,
  val restaurantId: String,
  val branchId: String,
  val orderId: String,
  val orderNumber: String,
  val amountNpr: Double,
  val method: String,
  val referenceCode: String,
  val isRefund: Boolean = false,
  val notes: String = "",
  val staffName: String = "",
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "inventory_items")
data class InventoryItemEntity(
  @PrimaryKey val id: String,
  val restaurantId: String,
  val branchId: String,
  val name: String,
  val unit: String,
  val currentStock: Double,
  val minStockThreshold: Double,
  val costPerUnitNpr: Double,
  val supplierId: String = "",
  val supplierName: String = "",
  val expiryMillis: Long = System.currentTimeMillis() + 14L * 24 * 60 * 60 * 1000,
  val wastageTotal: Double = 0.0,
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "suppliers")
data class SupplierEntity(
  @PrimaryKey val id: String,
  val restaurantId: String,
  val branchId: String,
  val name: String,
  val phone: String,
  val category: String,
  val outstandingBalanceNpr: Double = 0.0,
)

@Entity(tableName = "stock_movements")
data class StockMovementEntity(
  @PrimaryKey val id: String,
  val restaurantId: String,
  val branchId: String,
  val inventoryItemId: String,
  val itemName: String,
  val type: String,
  val quantityDelta: Double,
  val costNpr: Double = 0.0,
  val invoiceRef: String = "",
  val notes: String = "",
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "expenses")
data class ExpenseEntity(
  @PrimaryKey val id: String,
  val restaurantId: String,
  val branchId: String,
  val title: String,
  val category: String,
  val amountNpr: Double,
  val paymentMethod: String = "CASH",
  val notes: String = "",
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "customers")
data class CustomerEntity(
  @PrimaryKey val id: String,
  val restaurantId: String,
  val name: String,
  val phone: String,
  val email: String = "",
  val loyaltyPoints: Int = 0,
  val totalSpentNpr: Double = 0.0,
  val visitCount: Int = 0,
  val birthday: String = "",
  val feedbackNote: String = "",
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "staff_logs")
data class StaffActivityLogEntity(
  @PrimaryKey val id: String,
  val restaurantId: String,
  val branchId: String,
  val userId: String,
  val userName: String,
  val role: String,
  val action: String,
  val details: String,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "subscription_payments")
data class SubscriptionPaymentEntity(
  @PrimaryKey val id: String,
  val restaurantId: String,
  val restaurantName: String,
  val planName: String,
  val amountNpr: Double,
  val status: String = "PAID",
  val method: String = "ESEWA",
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "support_tickets")
data class SupportTicketEntity(
  @PrimaryKey val id: String,
  val restaurantId: String,
  val restaurantName: String,
  val subject: String,
  val message: String,
  val status: String = "OPEN",
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "notifications")
data class AppNotificationEntity(
  @PrimaryKey val id: String,
  val restaurantId: String,
  val branchId: String,
  val title: String,
  val message: String,
  val type: String,
  val isRead: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
)
