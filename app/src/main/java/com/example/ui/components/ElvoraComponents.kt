package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun ElvoraLogoMark(
  modifier: Modifier = Modifier,
  iconSize: Dp = 36.dp,
  showSubtitle: Boolean = false,
) {
  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Surface(
      color = Color(0xFFFCF8ED),
      shape = RoundedCornerShape(10.dp),
      border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
    ) {
      Image(
        painter = painterResource(id = R.drawable.elvora_brand_logo),
        contentDescription = "ELVORA Logo",
        contentScale = ContentScale.Fit,
        modifier = Modifier
          .size(iconSize)
          .padding(3.dp),
      )
    }
    Column {
      Text(
        text = "ELVORA",
        style = MaterialTheme.typography.titleLarge.copy(
          fontFamily = MaterialTheme.typography.displayMedium.fontFamily,
          letterSpacing = androidx.compose.ui.unit.TextUnit(2.2f, androidx.compose.ui.unit.TextUnitType.Sp),
        ),
        color = MaterialTheme.colorScheme.onSurface,
      )
      if (showSubtitle) {
        Text(
          text = "RESTAURANT OS",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}

@Composable
fun ElvoraKpiCard(
  title: String,
  value: String,
  subtitle: String,
  icon: ImageVector,
  accentColor: Color,
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
) {
  val cardColors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
  val content: @Composable () -> Unit = {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Box(
          modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(accentColor.copy(alpha = 0.16f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = accentColor,
            modifier = Modifier.size(18.dp),
          )
        }
      }
      Text(
        text = value,
        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFontFamily),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = accentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }

  if (onClick != null) {
    Card(
      onClick = onClick,
      modifier = modifier,
      colors = cardColors,
      shape = MaterialTheme.shapes.medium,
      border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
    ) { content() }
  } else {
    Card(
      modifier = modifier,
      colors = cardColors,
      shape = MaterialTheme.shapes.medium,
      border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
    ) { content() }
  }
}

@Composable
fun StatusPill(
  text: String,
  color: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    color = color.copy(alpha = 0.16f),
    shape = RoundedCornerShape(50),
    border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.35f)),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
      color = color,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      maxLines = 1,
    )
  }
}

@Composable
fun VegIndicator(isVeg: Boolean, modifier: Modifier = Modifier) {
  val color = if (isVeg) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
  Box(
    modifier = modifier
      .size(16.dp)
      .border(1.5.dp, color, RoundedCornerShape(3.dp)),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = Modifier
        .size(8.dp)
        .clip(CircleShape)
        .background(color),
    )
  }
}

data class ChartBarPoint(
  val label: String,
  val primaryValue: Float,
  val secondaryValue: Float = 0f,
)

@Composable
fun ElvoraRevenueChart(
  points: List<ChartBarPoint>,
  primaryColor: Color,
  secondaryColor: Color,
  modifier: Modifier = Modifier,
) {
  if (points.isEmpty()) return
  val maxVal = points.maxOf { maxOf(it.primaryValue, it.secondaryValue) }.coerceAtLeast(100f)
  val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)

  Column(modifier = modifier.fillMaxWidth()) {
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(170.dp)
        .padding(top = 8.dp),
    ) {
      val h = size.height
      val w = size.width
      for (i in 0..3) {
        val y = h * (i / 3f)
        drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
      }

      val slotW = w / points.size
      val barW = (slotW * 0.34f).coerceAtMost(24.dp.toPx())
      val linePath = Path()

      points.forEachIndexed { idx, pt ->
        val centerX = slotW * idx + slotW / 2f
        val barH = (pt.primaryValue / maxVal) * (h - 12.dp.toPx())
        val topY = h - barH

        drawRoundRect(
          brush = Brush.verticalGradient(
            listOf(primaryColor, primaryColor.copy(alpha = 0.35f)),
          ),
          topLeft = Offset(centerX - barW / 2f, topY),
          size = Size(barW, barH),
          cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
        )

        val secH = (pt.secondaryValue / maxVal) * (h - 12.dp.toPx())
        val secY = h - secH
        if (idx == 0) linePath.moveTo(centerX, secY) else linePath.lineTo(centerX, secY)
        drawCircle(secondaryColor, radius = 3.5.dp.toPx(), center = Offset(centerX, secY))
      }

      if (points.any { it.secondaryValue > 0f }) {
        drawPath(
          path = linePath,
          color = secondaryColor,
          style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
        )
      }
    }
    Spacer(Modifier.height(6.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceAround,
    ) {
      points.forEach { pt ->
        Text(
          text = pt.label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun ElvoraEmptyState(
  title: String,
  subtitle: String,
  icon: ImageVector = Icons.Default.Notifications,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(36.dp),
      )
      Text(title, style = MaterialTheme.typography.titleMedium)
      Text(
        subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun ElvoraLiveOrderNotificationBanner(
  alert: com.example.ui.LiveOrderAlert?,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  androidx.compose.animation.AnimatedVisibility(
    visible = alert != null,
    enter = androidx.compose.animation.slideInVertically(initialOffsetY = { -it }) + androidx.compose.animation.fadeIn(),
    exit = androidx.compose.animation.slideOutVertically(targetOffsetY = { -it }) + androidx.compose.animation.fadeOut(),
    modifier = modifier,
  ) {
    alert?.let { item ->
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 8.dp),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.weight(1f),
            ) {
              Box(
                modifier = Modifier
                  .size(34.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Default.Notifications,
                  contentDescription = "New Order Notification",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
              }
              Column {
                Text(
                  text = "${item.statusLabel} • ${item.orderNumber}",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.primary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = item.totalFormatted,
                  style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                  color = MaterialTheme.colorScheme.secondary,
                )
              }
            }
            androidx.compose.material3.TextButton(onClick = onDismiss) {
              Text("Dismiss")
            }
          }

          @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
          androidx.compose.foundation.layout.FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            StatusPill(
              text = "Customer: ${item.customerName}",
              color = MaterialTheme.colorScheme.primary,
            )
            StatusPill(
              text = "Table: ${item.tableDisplay}",
              color = MaterialTheme.colorScheme.secondary,
            )
          }

          if (item.itemsSummary.isNotBlank()) {
            Text(
              text = item.itemsSummary,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
fun ElvoraColorThemePicker(
  selectedTheme: com.example.ui.theme.ElvoraColorTheme,
  darkMode: Boolean,
  onSelectTheme: (com.example.ui.theme.ElvoraColorTheme) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    com.example.ui.theme.ElvoraColorTheme.entries.forEach { theme ->
      val isSelected = theme == selectedTheme
      val primarySwatch = if (darkMode) theme.darkPrimary else theme.lightPrimary
      val secondarySwatch = if (darkMode) theme.darkSecondary else theme.lightSecondary
      Card(
        onClick = { onSelectTheme(theme) },
        colors = CardDefaults.cardColors(
          containerColor = if (isSelected) {
            primarySwatch.copy(alpha = 0.10f)
          } else {
            MaterialTheme.colorScheme.surface
          },
        ),
        border = androidx.compose.foundation.BorderStroke(
          width = if (isSelected) 1.75.dp else 1.dp,
          color = if (isSelected) primarySwatch else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
        ),
        shape = RoundedCornerShape(14.dp),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
          ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              Box(
                modifier = Modifier
                  .size(22.dp)
                  .clip(CircleShape)
                  .background(primarySwatch),
              )
              Box(
                modifier = Modifier
                  .size(22.dp)
                  .clip(CircleShape)
                  .background(secondarySwatch),
              )
            }
            Column {
              Text(
                text = theme.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
              )
              Text(
                text = theme.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          if (isSelected) {
            StatusPill("Active", primarySwatch)
          }
        }
      }
    }
  }
}

