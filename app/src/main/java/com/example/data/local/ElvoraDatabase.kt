package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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

@Database(
  entities = [
    UserEntity::class,
    RestaurantEntity::class,
    BranchEntity::class,
    CategoryEntity::class,
    MenuItemEntity::class,
    DiningTableEntity::class,
    ReservationEntity::class,
    OrderEntity::class,
    OrderItemEntity::class,
    PaymentTransactionEntity::class,
    InventoryItemEntity::class,
    SupplierEntity::class,
    StockMovementEntity::class,
    ExpenseEntity::class,
    CustomerEntity::class,
    StaffActivityLogEntity::class,
    SubscriptionPaymentEntity::class,
    SupportTicketEntity::class,
    AppNotificationEntity::class,
  ],
  version = 2,
  exportSchema = false,
)
abstract class ElvoraDatabase : RoomDatabase() {
  abstract fun elvoraDao(): ElvoraDao

  companion object {
    @Volatile
    private var INSTANCE: ElvoraDatabase? = null

    private val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE users ADD COLUMN photoUri TEXT")
      }
    }

    fun getInstance(context: Context): ElvoraDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          ElvoraDatabase::class.java,
          "elvora_hospitality.db",
        )
          .addMigrations(MIGRATION_1_2)
          .fallbackToDestructiveMigration(dropAllTables = true)
          .build()
          .also { INSTANCE = it }
      }
    }
  }
}
