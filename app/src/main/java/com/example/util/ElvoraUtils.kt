package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.annotation.DrawableRes
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.DiningTableEntity
import com.example.data.model.OrderEntity
import com.example.data.model.OrderItemEntity
import com.example.data.model.RestaurantEntity
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ElvoraFormat {
  private val nf = NumberFormat.getNumberInstance(Locale.US).apply {
    maximumFractionDigits = 2
    minimumFractionDigits = 0
  }

  fun money(amount: Double, currency: String = "NPR"): String {
    val prefix = when (currency.uppercase()) {
      "NPR" -> "NPR "
      "INR" -> "₹"
      "USD" -> "$"
      "EUR" -> "€"
      else -> "$currency "
    }
    return "$prefix${nf.format(amount)}"
  }

  fun dateTime(millis: Long): String {
    if (millis <= 0L) return "—"
    return SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault()).format(Date(millis))
  }

  fun timeOnly(millis: Long): String {
    if (millis <= 0L) return "—"
    return SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(millis))
  }

  fun shortDate(millis: Long): String {
    if (millis <= 0L) return "—"
    return SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(millis))
  }

  fun elapsedMinutes(createdAt: Long): Long {
    return ((System.currentTimeMillis() - createdAt) / 60_000L).coerceAtLeast(0L)
  }

  @DrawableRes
  fun dishDrawableForKey(key: String): Int = when (key.lowercase()) {
    "thali" -> R.drawable.img_dish_thali
    "beverage" -> R.drawable.img_dish_beverage
    else -> R.drawable.img_dish_momo
  }
}

object ElvoraQrGenerator {
  fun tableQrPayload(restaurantId: String, branchId: String, table: DiningTableEntity): String {
    return "elvora://menu?restaurant=$restaurantId&branch=$branchId&tableId=${table.id}&table=${table.tableNumber}"
  }

  fun generateQrBitmap(
    content: String,
    sizePx: Int = 512,
    fgColor: Int = AndroidColor.parseColor("#0F172A"),
    bgColor: Int = AndroidColor.WHITE,
  ): Bitmap {
    val hints = mapOf(
      EncodeHintType.MARGIN to 2,
      EncodeHintType.CHARACTER_SET to "UTF-8",
    )
    val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val pixels = IntArray(sizePx * sizePx)
    for (y in 0 until sizePx) {
      val offset = y * sizePx
      for (x in 0 until sizePx) {
        pixels[offset + x] = if (matrix.get(x, y)) fgColor else bgColor
      }
    }
    bmp.setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
    return bmp
  }
}

data class QrPayloadInfo(
  val restaurantId: String,
  val branchId: String,
  val tableId: String,
  val tableName: String,
)

object ElvoraQrParser {
  private val shortTableCodeRegex = Regex("^[A-Za-z0-9 _-]{1,20}$")

  private fun parseQueryParams(rawQuery: String?): Map<String, String> {
    if (rawQuery.isNullOrBlank()) return emptyMap()
    return rawQuery.split("&")
      .mapNotNull { pair ->
        val idx = pair.indexOf('=')
        if (idx <= 0) null
        else {
          val k = java.net.URLDecoder.decode(pair.substring(0, idx), "UTF-8")
          val v = java.net.URLDecoder.decode(pair.substring(idx + 1), "UTF-8")
          k to v
        }
      }
      .toMap()
  }

  fun parse(payload: String): QrPayloadInfo? {
    val trimmed = payload.trim()
    if (trimmed.isBlank()) return null
    return try {
      val lower = trimmed.lowercase()
      if (lower.startsWith("elvora://") ||
        lower.contains("elvora.app/menu") ||
        (lower.contains("restaurant=") && (lower.contains("table=") || lower.contains("tableid=")))
      ) {
        val rawQuery = trimmed.substringAfter('?', "")
        val params = if (rawQuery.isNotBlank()) {
          parseQueryParams(rawQuery)
        } else {
          val uri = java.net.URI.create(trimmed)
          parseQueryParams(uri.rawQuery)
        }
        val rest = params["restaurant"].orEmpty()
        val branch = params["branch"].orEmpty()
        val tableId = params["tableId"].orEmpty()
        val table = params["table"]?.ifBlank { null } ?: "Table"
        if (rest.isBlank() && tableId.isBlank() && table == "Table") null
        else QrPayloadInfo(rest, branch, tableId, table)
      } else if (trimmed.startsWith("TABLE:", ignoreCase = true)) {
        val parts = trimmed.split(":")
        if (parts.size >= 3) {
          QrPayloadInfo(parts[1], parts[2], parts.getOrNull(3) ?: "", parts.getOrNull(4) ?: parts[1])
        } else null
      } else if (shortTableCodeRegex.matches(trimmed)) {
        QrPayloadInfo("", "", trimmed, trimmed)
      } else {
        null
      }
    } catch (_: Exception) {
      null
    }
  }
}

object ElvoraQrDecoder {
  fun decodeBitmap(bitmap: Bitmap): String? {
    val maxDim = maxOf(bitmap.width, bitmap.height)
    val working = if (maxDim > 1024) {
      val scale = 1024f / maxDim.toFloat()
      val targetW = (bitmap.width * scale).toInt().coerceAtLeast(1)
      val targetH = (bitmap.height * scale).toInt().coerceAtLeast(1)
      Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    } else {
      bitmap
    }
    return try {
      val width = working.width
      val height = working.height
      val pixels = IntArray(width * height)
      working.getPixels(pixels, 0, width, 0, 0, width, height)
      val source = com.google.zxing.RGBLuminanceSource(width, height, pixels)
      decodeLuminanceSource(source)
    } finally {
      if (working !== bitmap && !working.isRecycled) {
        working.recycle()
      }
    }
  }

  fun decodeYuvLumaPlane(yuvBytes: ByteArray, width: Int, height: Int): String? {
    val source = com.google.zxing.PlanarYUVLuminanceSource(
      yuvBytes, width, height, 0, 0, width, height, false
    )
    return decodeLuminanceSource(source)
  }

  private fun decodeLuminanceSource(source: com.google.zxing.LuminanceSource): String? {
    val reader = com.google.zxing.MultiFormatReader()
    val hints = mapOf(
      com.google.zxing.DecodeHintType.TRY_HARDER to true,
      com.google.zxing.DecodeHintType.CHARACTER_SET to "UTF-8",
      com.google.zxing.DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
    )

    try {
      val binarizer = com.google.zxing.common.HybridBinarizer(source)
      val bitmap = com.google.zxing.BinaryBitmap(binarizer)
      return reader.decode(bitmap, hints).text
    } catch (_: Exception) {
      // ignore
    } finally {
      reader.reset()
    }

    try {
      val binarizer = com.google.zxing.common.GlobalHistogramBinarizer(source)
      val bitmap = com.google.zxing.BinaryBitmap(binarizer)
      return reader.decode(bitmap, hints).text
    } catch (_: Exception) {
      // ignore
    } finally {
      reader.reset()
    }

    try {
      val inverted = source.invert()
      val binarizer = com.google.zxing.common.HybridBinarizer(inverted)
      val bitmap = com.google.zxing.BinaryBitmap(binarizer)
      return reader.decode(bitmap, hints).text
    } catch (_: Exception) {
      // ignore
    } finally {
      reader.reset()
    }

    return null
  }
}


object ElvoraExporter {
  fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String): Result<Unit> = runCatching {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = mimeType
      putExtra(Intent.EXTRA_STREAM, uri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(intent, chooserTitle).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(chooser)
  }

  fun printPdfFile(context: Context, file: File, jobName: String): Result<Unit> = runCatching {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
      ?: throw IllegalStateException("Print service is unavailable on this device.")
    val adapter = object : PrintDocumentAdapter() {
      override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?,
      ) {
        if (cancellationSignal?.isCanceled == true) {
          callback.onLayoutCancelled()
          return
        }
        val info = PrintDocumentInfo.Builder(file.name)
          .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
          .build()
        callback.onLayoutFinished(info, true)
      }

      override fun onWrite(
        pages: Array<out PageRange>?,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback,
      ) {
        try {
          FileInputStream(file).use { input ->
            FileOutputStream(destination.fileDescriptor).use { output ->
              input.copyTo(output)
            }
          }
          callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: Exception) {
          callback.onWriteFailed(e.message)
        }
      }
    }
    printManager.print(jobName, adapter, null)
  }

  fun generateOrderInvoicePdf(
    context: Context,
    restaurant: RestaurantEntity,
    order: OrderEntity,
    items: List<OrderItemEntity>,
  ): File {
    val doc = PdfDocument()
    var pageNum = 1
    var page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNum).create())
    var canvas = page.canvas

    val titlePaint = Paint().apply {
      color = AndroidColor.parseColor("#0F172A")
      textSize = 20f
      typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    val boldBodyPaint = Paint().apply {
      color = AndroidColor.parseColor("#0F172A")
      textSize = 12f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val headerPaint = Paint().apply {
      color = AndroidColor.parseColor("#D97706")
      textSize = 11f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val bodyPaint = Paint().apply {
      color = AndroidColor.parseColor("#1E293B")
      textSize = 11f
    }
    val mutedPaint = Paint().apply {
      color = AndroidColor.parseColor("#64748B")
      textSize = 10f
    }
    val linePaint = Paint().apply {
      color = AndroidColor.parseColor("#CBD5E1")
      strokeWidth = 1f
    }

    val logoBmp = runCatching {
      BitmapFactory.decodeResource(context.resources, R.drawable.elvora_brand_logo)
    }.getOrNull()
    if (logoBmp != null) {
      canvas.drawBitmap(logoBmp, null, RectF(505f, 32f, 553f, 80f), null)
      logoBmp.recycle()
    }

    var y = 50f
    canvas.drawText("ELVORA", 42f, y, headerPaint)
    y += 22f
    canvas.drawText(restaurant.name.take(38), 42f, y, titlePaint)
    y += 18f
    canvas.drawText("${restaurant.address}  •  ${restaurant.phone}", 42f, y, mutedPaint)
    y += 22f
    canvas.drawLine(42f, y, 553f, y, linePaint)
    y += 22f

    canvas.drawText("TAX INVOICE: ${order.orderNumber}", 42f, y, headerPaint)
    canvas.drawText("Date: ${ElvoraFormat.dateTime(order.createdAt)}", 360f, y, bodyPaint)
    y += 18f
    canvas.drawText("Guest: ${order.customerName} (${order.customerPhone.ifBlank { "Walk-In" }})", 42f, y, bodyPaint)
    canvas.drawText("Type: ${order.orderType}${order.tableName?.let { " • $it" } ?: ""}", 360f, y, bodyPaint)
    y += 22f
    canvas.drawLine(42f, y, 553f, y, linePaint)
    y += 18f

    canvas.drawText("ITEM", 42f, y, headerPaint)
    canvas.drawText("QTY", 330f, y, headerPaint)
    canvas.drawText("RATE", 400f, y, headerPaint)
    canvas.drawText("AMOUNT", 485f, y, headerPaint)
    y += 14f
    canvas.drawLine(42f, y, 553f, y, linePaint)
    y += 18f

    for (item in items) {
      if (y > 730f) {
        doc.finishPage(page)
        pageNum += 1
        page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNum).create())
        canvas = page.canvas
        y = 52f
      }
      val lineTotal = item.unitPriceNpr * item.quantity
      canvas.drawText(item.name.take(36), 42f, y, bodyPaint)
      canvas.drawText("${item.quantity}", 335f, y, bodyPaint)
      canvas.drawText(ElvoraFormat.money(item.unitPriceNpr, restaurant.currency), 395f, y, bodyPaint)
      canvas.drawText(ElvoraFormat.money(lineTotal, restaurant.currency), 480f, y, bodyPaint)
      y += 16f
      if (item.variantName.isNotBlank() || item.addonsSummary.isNotBlank()) {
        canvas.drawText("  ${item.variantName} ${item.addonsSummary}".trim().take(48), 42f, y, mutedPaint)
        y += 14f
      }
    }

    if (y > 670f) {
      doc.finishPage(page)
      pageNum += 1
      page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNum).create())
      canvas = page.canvas
      y = 52f
    }

    y += 10f
    canvas.drawLine(42f, y, 553f, y, linePaint)
    y += 20f

    fun drawRow(label: String, value: String, bold: Boolean = false) {
      val paint = if (bold) boldBodyPaint else bodyPaint
      canvas.drawText(label, 340f, y, paint)
      canvas.drawText(value, 470f, y, paint)
      y += 18f
    }

    drawRow("Subtotal:", ElvoraFormat.money(order.subtotalNpr, restaurant.currency))
    if (order.discountNpr > 0) drawRow("Discount:", "-${ElvoraFormat.money(order.discountNpr, restaurant.currency)}")
    if (order.serviceChargeNpr > 0) drawRow("Service (${restaurant.serviceChargePercent}%):", ElvoraFormat.money(order.serviceChargeNpr, restaurant.currency))
    drawRow("VAT (${restaurant.taxPercent}%):", ElvoraFormat.money(order.taxNpr, restaurant.currency))
    drawRow("GRAND TOTAL:", ElvoraFormat.money(order.totalNpr, restaurant.currency), bold = true)
    drawRow("Paid (${order.paymentMethod}):", ElvoraFormat.money(order.paidAmountNpr, restaurant.currency))

    y += 28f
    canvas.drawText("Thank you for dining with ${restaurant.name} • Powered by ELVORA POS", 42f, y, mutedPaint)
    doc.finishPage(page)

    val outFile = File(context.cacheDir, "Invoice_${order.orderNumber}.pdf")
    FileOutputStream(outFile).use { doc.writeTo(it) }
    doc.close()
    return outFile
  }

  fun generateThermalKotPdf(
    context: Context,
    restaurantName: String,
    order: OrderEntity,
    stationLabel: String,
    items: List<OrderItemEntity>,
  ): File {
    val estimatedHeight = (150 + items.size * 44).coerceIn(360, 1400)
    val doc = PdfDocument()
    val pageInfo = PdfDocument.PageInfo.Builder(280, estimatedHeight, 1).create()
    val page = doc.startPage(pageInfo)
    val c = page.canvas
    val bold = Paint().apply { textSize = 12f; typeface = Typeface.DEFAULT_BOLD; color = AndroidColor.BLACK }
    val body = Paint().apply { textSize = 10f; typeface = Typeface.MONOSPACE; color = AndroidColor.BLACK }

    var y = 26f
    c.drawText("ELVORA $stationLabel TICKET", 16f, y, bold); y += 16f
    c.drawText(restaurantName.take(28), 16f, y, body); y += 14f
    c.drawText("Order: ${order.orderNumber} (${order.orderType})", 16f, y, body); y += 14f
    c.drawText("Table: ${order.tableName ?: "Counter"} | ${ElvoraFormat.timeOnly(order.createdAt)}", 16f, y, body); y += 16f
    c.drawText("--------------------------------", 16f, y, body); y += 14f
    for (item in items) {
      c.drawText("${item.quantity}x ${item.name.take(24)}", 16f, y, bold); y += 14f
      if (item.variantName.isNotBlank()) { c.drawText("  [${item.variantName}]", 16f, y, body); y += 12f }
      if (item.addonsSummary.isNotBlank()) { c.drawText("  + ${item.addonsSummary.take(24)}", 16f, y, body); y += 12f }
      if (item.notes.isNotBlank()) { c.drawText("  * ${item.notes.take(24)}", 16f, y, body); y += 12f }
    }
    if (order.specialInstructions.isNotBlank()) {
      y += 6f
      c.drawText("NOTE: ${order.specialInstructions.take(26)}", 16f, y, bold)
    }
    doc.finishPage(page)
    val outFile = File(context.cacheDir, "${stationLabel}_${order.orderNumber}.pdf")
    FileOutputStream(outFile).use { doc.writeTo(it) }
    doc.close()
    return outFile
  }

  fun generateBulkTableQrPdf(
    context: Context,
    restaurant: RestaurantEntity,
    branchId: String,
    tables: List<DiningTableEntity>,
  ): File {
    val doc = PdfDocument()
    val cols = 2
    val rows = 3
    val perPage = cols * rows
    val titlePaint = Paint().apply { color = AndroidColor.parseColor("#0F172A"); textSize = 14f; typeface = Typeface.DEFAULT_BOLD }
    val subPaint = Paint().apply { color = AndroidColor.parseColor("#64748B"); textSize = 10f }
    val brandPaint = Paint().apply { color = AndroidColor.parseColor("#D97706"); textSize = 10f; typeface = Typeface.DEFAULT_BOLD }

    if (tables.isEmpty()) {
      val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
      page.canvas.drawText("ELVORA DIGITAL MENU QR STANDS — ${restaurant.name}", 36f, 44f, brandPaint)
      page.canvas.drawText("No dining tables configured in this branch yet.", 36f, 80f, titlePaint)
      doc.finishPage(page)
    } else if (tables.size == 1) {
      val table = tables.first()
      val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
      val canvas = page.canvas
      val centerBrandPaint = Paint(brandPaint).apply { textAlign = Paint.Align.CENTER; textSize = 14f }
      val centerTitlePaint = Paint(titlePaint).apply { textAlign = Paint.Align.CENTER; textSize = 26f }
      val centerSubPaint = Paint(subPaint).apply { textAlign = Paint.Align.CENTER; textSize = 14f }
      val qrColor = runCatching { AndroidColor.parseColor(table.qrColorHex) }.getOrDefault(AndroidColor.parseColor("#0F172A"))
      val bmp = ElvoraQrGenerator.generateQrBitmap(
        ElvoraQrGenerator.tableQrPayload(restaurant.id, branchId, table),
        sizePx = 420,
        fgColor = qrColor,
      )
      canvas.drawText("${restaurant.name} • DIGITAL TABLE MENU", 297.5f, 88f, centerBrandPaint)
      canvas.drawText("${table.name} (${table.tableNumber})", 297.5f, 128f, centerTitlePaint)
      canvas.drawText("${table.area} • ${table.capacity} seats", 297.5f, 156f, centerSubPaint)
      canvas.drawBitmap(bmp, (595f - 420f) / 2f, 195f, null)
      bmp.recycle()
      canvas.drawText(table.qrTagline.take(48), 297.5f, 655f, centerTitlePaint.apply { textSize = 16f })
      doc.finishPage(page)
    } else {
      val chunks = tables.chunked(perPage)
      chunks.forEachIndexed { idx, group ->
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, idx + 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas
        canvas.drawText("ELVORA DIGITAL MENU QR STANDS — ${restaurant.name}", 36f, 34f, brandPaint)

        group.forEachIndexed { pos, table ->
          val col = pos % cols
          val row = pos / cols
          val x = 42f + col * 265f
          val y = 60f + row * 255f
          val qrColor = runCatching { AndroidColor.parseColor(table.qrColorHex) }.getOrDefault(AndroidColor.parseColor("#0F172A"))
          val bmp = ElvoraQrGenerator.generateQrBitmap(
            ElvoraQrGenerator.tableQrPayload(restaurant.id, branchId, table),
            sizePx = 360,
            fgColor = qrColor,
          )
          canvas.drawText("${table.name} (${table.area})", x, y + 14f, titlePaint)
          canvas.drawBitmap(bmp, null, RectF(x, y + 22f, x + 185f, y + 207f), null)
          bmp.recycle()
          canvas.drawText(table.qrTagline.take(36), x, y + 224f, subPaint)
        }
        doc.finishPage(page)
      }
    }

    val outFile = File(context.cacheDir, "ELVORA_Table_QRs.pdf")
    FileOutputStream(outFile).use { doc.writeTo(it) }
    doc.close()
    return outFile
  }

  fun generateAnalyticsCsv(
    context: Context,
    restaurant: RestaurantEntity,
    orders: List<OrderEntity>,
  ): File {
    val file = File(context.cacheDir, "ELVORA_Sales_Report.csv")
    val sb = StringBuilder()
    sb.appendLine("OrderNumber,Type,Status,Table,Customer,Subtotal(${restaurant.currency}),Discount,Service,VAT,Total,Paid,Method,Date")
    orders.forEach { o ->
      val safeCustomer = o.customerName.replace("\"", "\"\"")
      sb.appendLine(
        "${o.orderNumber},${o.orderType},${o.status},${o.tableName ?: "Counter"},\"$safeCustomer\",${o.subtotalNpr},${o.discountNpr},${o.serviceChargeNpr},${o.taxNpr},${o.totalNpr},${o.paidAmountNpr},${o.paymentMethod},\"${ElvoraFormat.dateTime(o.createdAt)}\""
      )
    }
    file.writeText(sb.toString())
    return file
  }

  fun generateAnalyticsPdf(
    context: Context,
    restaurant: RestaurantEntity,
    periodLabel: String,
    totalRevenue: Double,
    totalExpenses: Double,
    netProfit: Double,
    totalOrders: Int,
  ): File {
    val doc = PdfDocument()
    val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
    val c = page.canvas
    val h1 = Paint().apply { textSize = 20f; typeface = Typeface.DEFAULT_BOLD; color = AndroidColor.parseColor("#0F172A") }
    val brand = Paint().apply { textSize = 11f; typeface = Typeface.DEFAULT_BOLD; color = AndroidColor.parseColor("#D97706") }
    val body = Paint().apply { textSize = 13f; color = AndroidColor.parseColor("#1E293B") }
    var y = 50f
    c.drawText("ELVORA FINANCIAL & ANALYTICS REPORT", 40f, y, brand); y += 24f
    c.drawText("${restaurant.name} ($periodLabel)", 40f, y, h1); y += 30f
    c.drawText("Total Orders: $totalOrders", 40f, y, body); y += 22f
    c.drawText("Total Revenue: ${ElvoraFormat.money(totalRevenue, restaurant.currency)}", 40f, y, body); y += 22f
    c.drawText("Total Expenses: ${ElvoraFormat.money(totalExpenses, restaurant.currency)}", 40f, y, body); y += 22f
    c.drawText("Net Profit: ${ElvoraFormat.money(netProfit, restaurant.currency)}", 40f, y, h1); y += 34f
    c.drawText("Generated on ${ElvoraFormat.dateTime(System.currentTimeMillis())} • ELVORA Hospitality OS", 40f, y, body)
    doc.finishPage(page)
    val file = File(context.cacheDir, "ELVORA_Analytics_${periodLabel.replace(" ", "_")}.pdf")
    FileOutputStream(file).use { doc.writeTo(it) }
    doc.close()
    return file
  }
}
