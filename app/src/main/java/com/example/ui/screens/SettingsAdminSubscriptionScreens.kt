package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.SubscriptionPlan
import com.example.ui.ElvoraUiState
import com.example.ui.ElvoraViewModel
import com.example.ui.components.ElvoraColorThemePicker
import com.example.ui.components.ElvoraKpiCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.ElvoraFormat

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  state: ElvoraUiState,
  viewModel: ElvoraViewModel,
  onNavigateSubscriptions: () -> Unit,
) {
  val restaurant = state.restaurant ?: return
  var name by remember(restaurant.id) { mutableStateOf(restaurant.name) }
  var address by remember(restaurant.id) { mutableStateOf(restaurant.address) }
  var phone by remember(restaurant.id) { mutableStateOf(restaurant.phone) }
  var currency by remember(restaurant.id) { mutableStateOf(restaurant.currency) }
  var taxStr by remember(restaurant.id) { mutableStateOf(restaurant.taxPercent.toString()) }
  var serviceStr by remember(restaurant.id) { mutableStateOf(restaurant.serviceChargePercent.toString()) }
  var logoUri by remember(restaurant.id) { mutableStateOf(restaurant.logoUri) }

  var showAddBranch by remember { mutableStateOf(false) }
  var showSupportDialog by remember { mutableStateOf(false) }

  val context = LocalContext.current
  val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    if (uri != null) {
      runCatching {
        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      logoUri = uri.toString()
    }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Text("Restaurant, Branch & Sound Settings", style = MaterialTheme.typography.headlineMedium)
    }

    // Profile & Tax Card
    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (logoUri != null) {
              AsyncImage(
                model = logoUri,
                contentDescription = "Restaurant Logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)),
              )
            }
            OutlinedButton(onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
              Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text(if (logoUri == null) "Upload Restaurant Logo" else "Change Logo")
            }
            if (logoUri != null) {
              IconButton(onClick = { logoUri = null }) {
                Icon(Icons.Default.Delete, contentDescription = "Remove Logo", tint = MaterialTheme.colorScheme.error)
              }
            }
          }
          OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Restaurant Name") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth())
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = currency, onValueChange = { currency = it.uppercase().take(3) }, label = { Text("Currency") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = taxStr, onValueChange = { taxStr = it }, label = { Text("VAT %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
            OutlinedTextField(value = serviceStr, onValueChange = { serviceStr = it }, label = { Text("Service %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
          }
          Button(onClick = {
            viewModel.updateRestaurantProfile(
              restaurant.copy(
                name = name.trim(),
                address = address.trim(),
                phone = phone.trim(),
                currency = currency.ifBlank { "NPR" },
                taxPercent = taxStr.toDoubleOrNull() ?: 13.0,
                serviceChargePercent = serviceStr.toDoubleOrNull() ?: 10.0,
                logoUri = logoUri,
              )
            )
          }) { Text("Save Restaurant Profile") }
        }
      }
    }

    // Multi-Branch Management
    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Restaurant Branches (${state.branches.size})", style = MaterialTheme.typography.titleLarge)
            OutlinedButton(onClick = { showAddBranch = true }) {
              Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("New Branch")
            }
          }
          state.branches.forEach { br ->
            val isCurrent = br.id == state.activeBranch?.id
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Column(modifier = Modifier.weight(1f)) {
                Text(br.name, style = MaterialTheme.typography.titleMedium)
                Text(br.address, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              if (isCurrent) {
                StatusPill("Active Branch", MaterialTheme.colorScheme.secondary)
              } else {
                OutlinedButton(onClick = { viewModel.switchBranch(br) }) { Text("Switch") }
              }
              if (state.branches.size > 1) {
                IconButton(onClick = { viewModel.deleteBranch(br) }) {
                  Icon(Icons.Default.Delete, contentDescription = "Delete Branch ${br.name}", tint = MaterialTheme.colorScheme.error)
                }
              }
            }
            HorizontalDivider()
          }
        }
      }
    }

    // Theme & Sound Controls (Sound Only, Voice Removed)
    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Appearance & Notification Sound", style = MaterialTheme.typography.titleLarge)
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Dark Luxury Mode", style = MaterialTheme.typography.bodyLarge)
            Switch(checked = state.darkMode, onCheckedChange = { viewModel.toggleDarkMode(it) })
          }
          Text("Color Theme Palette", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
          ElvoraColorThemePicker(
            selectedTheme = state.colorTheme,
            darkMode = state.darkMode,
            onSelectTheme = { viewModel.setColorTheme(it) },
          )
          HorizontalDivider()
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Order Notification Sound Only", style = MaterialTheme.typography.bodyLarge)
              Text("Chime alert for customer & kitchen orders", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = state.soundEnabled, onCheckedChange = { viewModel.toggleSound(it) })
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onNavigateSubscriptions) {
              Icon(Icons.Default.WorkspacePremium, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Manage Subscription")
            }
            OutlinedButton(onClick = { showSupportDialog = true }) {
              Icon(Icons.Default.SupportAgent, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Contact Support")
            }
          }
        }
      }
    }
  }

  if (showAddBranch) {
    var bName by remember { mutableStateOf("") }
    var bAddress by remember { mutableStateOf("") }
    var bPhone by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showAddBranch = false },
      title = { Text("Add Restaurant Branch") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = bName, onValueChange = { bName = it }, label = { Text("Branch Name (e.g. Patan Heritage)") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = bAddress, onValueChange = { bAddress = it }, label = { Text("Branch Address") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = bPhone, onValueChange = { bPhone = it }, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth())
        }
      },
      confirmButton = {
        Button(onClick = {
          if (bName.isNotBlank()) {
            viewModel.addBranch(bName, bAddress, bPhone)
            showAddBranch = false
          }
        }) { Text("Create Branch") }
      },
      dismissButton = { TextButton(onClick = { showAddBranch = false }) { Text("Cancel") } },
    )
  }

  if (showSupportDialog) {
    var subject by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showSupportDialog = false },
      title = { Text("ELVORA Priority Support") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = msg, onValueChange = { msg = it }, label = { Text("Describe your request") }, minLines = 3, modifier = Modifier.fillMaxWidth())
        }
      },
      confirmButton = {
        Button(onClick = {
          if (subject.isNotBlank()) {
            viewModel.submitSupportTicket(subject, msg)
            showSupportDialog = false
          }
        }) { Text("Submit Ticket") }
      },
      dismissButton = { TextButton(onClick = { showSupportDialog = false }) { Text("Cancel") } },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubscriptionsScreen(
  state: ElvoraUiState,
  viewModel: ElvoraViewModel,
) {
  val restaurant = state.restaurant ?: return
  var selectedMethod by remember { mutableStateOf("ESEWA") }
  val daysLeft = remember(restaurant.subscriptionExpiresAt) {
    ((restaurant.subscriptionExpiresAt - System.currentTimeMillis()) / (24L * 60 * 60 * 1000)).coerceAtLeast(0L)
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Text("ELVORA SaaS Subscriptions", style = MaterialTheme.typography.headlineMedium)
      Text(
        "Current Plan: ${restaurant.subscriptionPlan} (${restaurant.subscriptionStatus}) • $daysLeft days remaining",
        style = MaterialTheme.typography.bodyMedium,
        color = if (daysLeft <= 5) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
      )
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("ESEWA", "KHALTI", "CARD").forEach { m ->
          FilterChip(selected = selectedMethod == m, onClick = { selectedMethod = m }, label = { Text("Pay via $m") })
        }
      }
    }

    items(SubscriptionPlan.entries) { plan ->
      val isCurrent = restaurant.subscriptionPlan == plan.name
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
              Text(plan.title, style = MaterialTheme.typography.titleLarge)
              Text("${plan.cycle} • Up to ${plan.maxBranches} branches", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
              if (plan.priceNpr == 0.0) "FREE" else ElvoraFormat.money(plan.priceNpr, "NPR"),
              style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Text(plan.tagline, style = MaterialTheme.typography.bodyMedium)
          Button(
            enabled = !isCurrent,
            onClick = { viewModel.upgradeSubscription(plan, selectedMethod) },
          ) {
            Text(if (isCurrent) "Active Plan" else "Switch to ${plan.title}")
          }
        }
      }
    }

    item {
      Text("Subscription Billing History", style = MaterialTheme.typography.titleLarge)
    }
    items(state.allSubscriptionPayments, key = { it.id }) { pay ->
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
          Column {
            Text("${pay.planName} (${pay.method})", style = MaterialTheme.typography.titleMedium)
            Text(ElvoraFormat.dateTime(pay.createdAt), style = MaterialTheme.typography.bodyMedium)
          }
          Text(ElvoraFormat.money(pay.amountNpr, "NPR"), style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily))
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SuperAdminScreen(
  state: ElvoraUiState,
  viewModel: ElvoraViewModel,
  onInspectDashboard: () -> Unit,
) {
  val totalMrr = state.allSubscriptionPayments.sumOf { it.amountNpr }
  val activeTenants = state.allRestaurants.count { !it.isSuspended }
  var userSearch by remember { mutableStateOf("") }
  val filteredUsers = remember(state.allUsers, userSearch) {
    state.allUsers.filter { u ->
      userSearch.isBlank() ||
        u.name.contains(userSearch, ignoreCase = true) ||
        u.email.contains(userSearch, ignoreCase = true) ||
        u.role.contains(userSearch, ignoreCase = true)
    }
  }
  val restaurantNamesById = remember(state.allRestaurants) {
    state.allRestaurants.associate { it.id to it.name }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Text("ELVORA Platform Super Admin", style = MaterialTheme.typography.headlineMedium)
      Text("Multi-tenant SaaS management, billing, users, plans & support", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    item {
      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val cols = if (maxWidth < 600.dp) 2 else 3
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          maxItemsInEachRow = cols,
        ) {
          ElvoraKpiCard("Registered Tenants", "${state.allRestaurants.size}", "$activeTenants active", Icons.Default.Business, MaterialTheme.colorScheme.primary, Modifier.weight(1f, true))
          ElvoraKpiCard("SaaS Revenue", ElvoraFormat.money(totalMrr, "NPR"), "${state.allSubscriptionPayments.size} invoices", Icons.Default.WorkspacePremium, MaterialTheme.colorScheme.secondary, Modifier.weight(1f, true))
          ElvoraKpiCard("Support Tickets", "${state.supportTickets.count { it.status != "RESOLVED" }} Open", "${state.supportTickets.size} total • ${state.allUsers.size} users", Icons.Default.AdminPanelSettings, MaterialTheme.colorScheme.tertiary, Modifier.weight(1f, true))
        }
      }
    }

    item { Text("Registered Restaurants", style = MaterialTheme.typography.titleLarge) }
    items(state.allRestaurants, key = { it.id }) { rest ->
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (rest.isSuspended) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text(rest.name, style = MaterialTheme.typography.titleLarge)
              Text("${rest.address} • ${rest.email}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            StatusPill(
              text = if (rest.isSuspended) "SUSPENDED" else rest.subscriptionPlan,
              color = if (rest.isSuspended) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
              viewModel.switchTenantRestaurant(rest)
              onInspectDashboard()
            }) { Text("Inspect Workspace") }
            OutlinedButton(onClick = { viewModel.toggleRestaurantSuspension(rest) }) {
              Text(if (rest.isSuspended) "Activate Account" else "Suspend Account")
            }
          }
        }
      }
    }

    item {
      Text("Platform Plans & Pricing Tiers", style = MaterialTheme.typography.titleLarge)
    }
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          SubscriptionPlan.entries.forEachIndexed { idx, plan ->
            val tenantCount = state.allRestaurants.count { it.subscriptionPlan == plan.name }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Column(modifier = Modifier.weight(1f)) {
                Text("${plan.title} (${plan.cycle})", style = MaterialTheme.typography.titleMedium)
                Text("Max ${plan.maxBranches} branches • $tenantCount active tenant(s)", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              Text(
                if (plan.priceNpr == 0.0) "FREE" else ElvoraFormat.money(plan.priceNpr, "NPR"),
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
              )
            }
            if (idx < SubscriptionPlan.entries.lastIndex) HorizontalDivider()
          }
        }
      }
    }

    item {
      Text("Platform Users (${state.allUsers.size})", style = MaterialTheme.typography.titleLarge)
      Spacer(Modifier.size(6.dp))
      OutlinedTextField(
        value = userSearch,
        onValueChange = { userSearch = it },
        placeholder = { Text("Search users by name, email, or role...") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
    }
    items(filteredUsers, key = { it.id }) { user ->
      val isSelf = user.id == state.currentUser?.id
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(user.name, style = MaterialTheme.typography.titleMedium)
            Text(
              "${user.email} • ${user.role.replace('_', ' ')}",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              restaurantNamesById[user.restaurantId] ?: "ELVORA Platform",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StatusPill(
              text = if (user.active) "ACTIVE" else "DISABLED",
              color = if (user.active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
            )
            Switch(
              checked = user.active,
              enabled = !isSelf,
              onCheckedChange = { viewModel.toggleStaffActive(user) },
            )
          }
        }
      }
    }

    item { Text("Platform Support Requests", style = MaterialTheme.typography.titleLarge) }
    items(state.supportTickets, key = { it.id }) { ticket ->
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("${ticket.restaurantName} • ${ticket.subject}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            StatusPill(ticket.status, MaterialTheme.colorScheme.primary)
          }
          Text(ticket.message, style = MaterialTheme.typography.bodyMedium)
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            if (ticket.status != "RESOLVED") {
              OutlinedButton(onClick = { viewModel.updateTicketStatus(ticket, "RESOLVED") }) {
                Text("Mark Resolved")
              }
            } else {
              Spacer(Modifier.width(1.dp))
            }
            IconButton(onClick = { viewModel.deleteSupportTicket(ticket.id) }) {
              Icon(Icons.Default.Delete, contentDescription = "Delete Ticket", tint = MaterialTheme.colorScheme.error)
            }
          }
        }
      }
    }
  }
}
