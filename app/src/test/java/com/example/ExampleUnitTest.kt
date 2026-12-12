package com.example

import com.example.data.model.DiningTableEntity
import com.example.data.model.MenuItemEntity
import com.example.data.model.OrderStatus
import com.example.data.model.StaffRole
import com.example.data.repository.CartItemInput
import com.example.ui.theme.ElvoraColorTheme
import com.example.util.ElvoraFormat
import com.example.util.ElvoraOrderNotificationFormatter
import com.example.util.ElvoraQrGenerator
import com.example.util.ElvoraQrParser
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun `npr currency formatting and time helpers`() {
    assertEquals("NPR 1,250", ElvoraFormat.money(1250.0, "NPR"))
    assertEquals("$49.5", ElvoraFormat.money(49.5, "USD"))
  }

  @Test
  fun `rbac permissions enforce role boundaries`() {
    assertTrue(StaffRole.OWNER.canManageStaff())
    assertTrue(StaffRole.OWNER.canManageMenu())
    assertFalse(StaffRole.WAITER.canManageStaff())
    assertFalse(StaffRole.WAITER.canAccessAccounting())
    assertTrue(StaffRole.KITCHEN_STAFF.canAccessKds())
    assertFalse(StaffRole.KITCHEN_STAFF.canManageBilling())
    assertTrue(StaffRole.SUPER_ADMIN.isSuperAdmin())
    assertFalse(StaffRole.MANAGER.isSuperAdmin())
  }

  @Test
  fun `cart item pricing applies discount variants and addons`() {
    val dish = MenuItemEntity(
      id = "m1",
      restaurantId = "r1",
      branchId = "b1",
      categoryId = "c1",
      name = "Truffle Momo",
      description = "",
      priceNpr = 400.0,
      discountPercent = 10.0, // 360.0
    )
    val item = CartItemInput(
      menuItem = dish,
      quantity = 2,
      variantName = "Pan-Seared",
      variantExtraNpr = 40.0,
      addonsSummary = "Cheese",
      addonsExtraNpr = 80.0,
    )
    assertEquals(480.0, item.effectiveUnitPrice, 0.001)
    assertEquals(960.0, item.effectiveUnitPrice * item.quantity, 0.001)
  }

  @Test
  fun `order status lifecycle progresses cleanly`() {
    assertEquals(OrderStatus.ACCEPTED, OrderStatus.NEW.nextOperationalStatus())
    assertEquals(OrderStatus.PREPARING, OrderStatus.ACCEPTED.nextOperationalStatus())
    assertEquals(OrderStatus.READY, OrderStatus.PREPARING.nextOperationalStatus())
    assertEquals(OrderStatus.SERVED, OrderStatus.READY.nextOperationalStatus())
    assertEquals(OrderStatus.COMPLETED, OrderStatus.SERVED.nextOperationalStatus())
    assertEquals(null, OrderStatus.COMPLETED.nextOperationalStatus())
  }

  @Test
  fun `qr payload encodes restaurant branch and table and generates matrix`() {
    val table = DiningTableEntity("tbl_1", "rest_1", "br_1", "T1", "Table 1", "Indoor", 4)
    val payload = ElvoraQrGenerator.tableQrPayload("rest_1", "br_1", table)
    assertTrue(payload.contains("rest_1") && payload.contains("br_1") && payload.contains("tbl_1"))
    val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, 128, 128)
    assertEquals(128, matrix.width)
    assertEquals(128, matrix.height)
  }

  @Test
  fun `color theme lookup resolves valid themes and defaults safely`() {
    assertEquals(ElvoraColorTheme.EMERALD_GOLD, ElvoraColorTheme.fromName(null))
    assertEquals(ElvoraColorTheme.EMERALD_GOLD, ElvoraColorTheme.fromName("unknown"))
    assertEquals(ElvoraColorTheme.ROYAL_INDIGO, ElvoraColorTheme.fromName("ROYAL_INDIGO"))
    assertEquals(ElvoraColorTheme.SAFFRON_AMBER, ElvoraColorTheme.fromName("saffron_amber"))
    assertEquals(ElvoraColorTheme.CRIMSON_PRO, ElvoraColorTheme.fromName("CRIMSON_PRO"))
  }

  @Test
  fun `order notification formatter includes customer name and table number`() {
    val notif = ElvoraOrderNotificationFormatter.formatNewOrder(
      orderNumber = "ELV-4821",
      customerName = "Aayush Bishwas",
      tableDisplay = "Table 3 (T3)",
      itemsSummary = "2x Steam Momo, 1x Masala Tea",
      totalFormatted = "NPR 940",
    )
    assertTrue(notif.title.contains("ELV-4821"))
    assertTrue(notif.title.contains("Aayush Bishwas"))
    assertTrue(notif.title.contains("Table 3 (T3)"))
    assertTrue(notif.body.contains("Customer: Aayush Bishwas"))
    assertTrue(notif.body.contains("Table: Table 3 (T3)"))
    assertTrue(notif.bigText.contains("2x Steam Momo"))

    val ready = ElvoraOrderNotificationFormatter.formatOrderReady("ELV-4821", "Aayush Bishwas", "Table 3 (T3)")
    assertTrue(ready.title.contains("Aayush Bishwas") && ready.title.contains("Table 3 (T3)"))
  }

  @Test
  fun `qr parser handles elvora scheme, table codes, and rejects external urls`() {
    val table = DiningTableEntity("tbl_g1", "rest_elvora_kathmandu", "br_durbar_marg", "G1", "Garden 1", "Garden", 4)
    val payload = ElvoraQrGenerator.tableQrPayload("rest_elvora_kathmandu", "br_durbar_marg", table)
    val parsed = ElvoraQrParser.parse(payload)
    assertNotNull(parsed)
    assertEquals("rest_elvora_kathmandu", parsed?.restaurantId)
    assertEquals("br_durbar_marg", parsed?.branchId)
    assertEquals("tbl_g1", parsed?.tableId)
    assertEquals("G1", parsed?.tableName)

    val shortCode = ElvoraQrParser.parse("G1")
    assertNotNull(shortCode)
    assertEquals("G1", shortCode?.tableName)

    assertNull(ElvoraQrParser.parse("https://google.com"))
    assertNull(ElvoraQrParser.parse("WIFI:T:WPA;S:MyWifi;P:123456;;"))
  }
}
