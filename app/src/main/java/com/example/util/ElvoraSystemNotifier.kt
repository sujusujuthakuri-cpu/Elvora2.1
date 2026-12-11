package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

data class FormattedOrderNotification(
  val title: String,
  val body: String,
  val bigText: String,
)

object ElvoraOrderNotificationFormatter {
  fun formatNewOrder(
    orderNumber: String,
    customerName: String,
    tableDisplay: String,
    itemsSummary: String,
    totalFormatted: String,
  ): FormattedOrderNotification {
    val safeName = customerName.trim().ifBlank { "Walk-In Guest" }
    val safeTable = tableDisplay.trim().ifBlank { "Counter" }
    val title = "New Order $orderNumber • $safeName ($safeTable)"
    val body = "Customer: $safeName • Table: $safeTable • $totalFormatted"
    val bigText = buildString {
      append("Customer: ").append(safeName)
      append(" | Table: ").append(safeTable)
      if (itemsSummary.isNotBlank()) {
        append("\nItems: ").append(itemsSummary)
      }
      append("\nTotal: ").append(totalFormatted)
    }
    return FormattedOrderNotification(title = title, body = body, bigText = bigText)
  }

  fun formatOrderReady(
    orderNumber: String,
    customerName: String,
    tableDisplay: String,
  ): FormattedOrderNotification {
    val safeName = customerName.trim().ifBlank { "Walk-In Guest" }
    val safeTable = tableDisplay.trim().ifBlank { "Counter" }
    val title = "Order Ready $orderNumber • $safeName ($safeTable)"
    val body = "Ready to serve Customer: $safeName at Table: $safeTable"
    return FormattedOrderNotification(title = title, body = body, bigText = body)
  }
}

class ElvoraSystemNotifier(private val context: Context) {
  companion object {
    const val CHANNEL_ID_ORDERS = "elvora_orders_sound_v2"
    private const val CHANNEL_NAME = "ELVORA Order Alerts"
    private const val CHANNEL_DESC = "Sound notifications with customer name and table number"
  }

  init {
    ensureChannel()
  }

  private fun ensureChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
      val existing = manager.getNotificationChannel(CHANNEL_ID_ORDERS)
      if (existing == null) {
        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttrs = AudioAttributes.Builder()
          .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
          .setUsage(AudioAttributes.USAGE_NOTIFICATION)
          .build()
        val channel = NotificationChannel(
          CHANNEL_ID_ORDERS,
          CHANNEL_NAME,
          NotificationManager.IMPORTANCE_HIGH,
        ).apply {
          description = CHANNEL_DESC
          setSound(soundUri, audioAttrs)
          enableVibration(true)
          enableLights(true)
        }
        manager.createNotificationChannel(channel)
      }
    }
  }

  fun hasNotificationPermission(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun notifyOrderPlaced(
    orderNumber: String,
    customerName: String,
    tableDisplay: String,
    itemsSummary: String,
    totalFormatted: String,
  ) {
    val formatted = ElvoraOrderNotificationFormatter.formatNewOrder(
      orderNumber = orderNumber,
      customerName = customerName,
      tableDisplay = tableDisplay,
      itemsSummary = itemsSummary,
      totalFormatted = totalFormatted,
    )
    postNotification(
      notificationId = (System.currentTimeMillis() and 0x7FFFFFFF).toInt(),
      formatted = formatted,
    )
  }

  fun notifyOrderReady(
    orderNumber: String,
    customerName: String,
    tableDisplay: String,
  ) {
    val formatted = ElvoraOrderNotificationFormatter.formatOrderReady(
      orderNumber = orderNumber,
      customerName = customerName,
      tableDisplay = tableDisplay,
    )
    postNotification(
      notificationId = ((System.currentTimeMillis() + 17) and 0x7FFFFFFF).toInt(),
      formatted = formatted,
    )
  }

  private fun postNotification(notificationId: Int, formatted: FormattedOrderNotification) {
    if (!hasNotificationPermission()) return
    ensureChannel()
    val launchIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val pendingIntent = PendingIntent.getActivity(
      context,
      notificationId,
      launchIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    val notification = NotificationCompat.Builder(context, CHANNEL_ID_ORDERS)
      .setSmallIcon(R.drawable.ic_notification_elvora)
      .setContentTitle(formatted.title)
      .setContentText(formatted.body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(formatted.bigText))
      .setSound(soundUri)
      .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setCategory(NotificationCompat.CATEGORY_STATUS)
      .setAutoCancel(true)
      .setContentIntent(pendingIntent)
      .build()

    runCatching {
      NotificationManagerCompat.from(context).notify(notificationId, notification)
    }
  }
}
