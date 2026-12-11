package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Loyalty
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.TableChart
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.CustomerEntity
import com.example.data.model.OrderStatus
import com.example.data.model.StaffRole
import com.example.data.model.UserEntity
import com.example.ui.ElvoraUiState
import com.example.ui.ElvoraViewModel
import com.example.ui.components.ChartBarPoint
import com.example.ui.components.ElvoraEmptyState
import com.example.ui.components.ElvoraKpiCard
import com.example.ui.components.ElvoraRevenueChart
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.ElvoraExporter
import com.example.util.ElvoraFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StaffManagementScreen(
  state: ElvoraUiState,
  viewModel: ElvoraViewModel,
) {
  val context = LocalContext.current
  val currency = state.restaurant?.currency ?: "NPR"
  var showAddStaff by remember { mutableStateOf(false) }
  var editingStaff by remember { mutableStateOf<UserEntity?>(null) }
  var previewPhotoStaff by remember { mutableStateOf<UserEntity?>(null) }
  var quickUploadTarget by remember { mutableStateOf<UserEntity?>(null) }
  var tab by remember { mutableStateOf("STAFF") }

  val ordersByStaff = remember(state.orders) {
    state.orders.filter { it.status != OrderStatus.CANCELLED.name }.groupBy { it.staffId }
  }
  val staffWithPhotos = remember(state.staff) {
    state.staff.filter { !it.photoUri.isNullOrBlank() }
  }
  val staffWithoutPhotos = remember(state.staff) {
    state.staff.filter { it.photoUri.isNullOrBlank() }
  }

  val quickPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    val target = quickUploadTarget
    if (uri != null && target != null) {
      runCatching {
        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      viewModel.updateStaffPhoto(target, uri.toString())
    }
    quickUploadTarget = null
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
      Column(modifier = Modifier.weight(1f)) {
        Text("Staff, Roles & Photos", style = MaterialTheme.typography.headlineMedium)
        Text("Upload staff gallery photos, shifts & permissions", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Button(onClick = { showAddStaff = true }, modifier = Modifier.testTag("staff_add_button")) {
        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("Add Staff")
      }
    }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      FilterChip(selected = tab == "STAFF", onClick = { tab = "STAFF" }, label = { Text("Team (${state.staff.size})") })
      FilterChip(selected = tab == "PHOTOS", onClick = { tab = "PHOTOS" }, label = { Text("All Photos (${staffWithPhotos.size})") }, modifier = Modifier.testTag("staff_photos_tab"))
      FilterChip(selected = tab == "LOGS", onClick = { tab = "LOGS" }, label = { Text("Activity Logs (${state.staffLogs.size})") })
    }

    LazyColumn(
      verticalArrangement = Arrangement.spacedBy(10.dp),
      contentPadding = PaddingValues(bottom = 20.dp),
      modifier = Modifier.weight(1f),
    ) {
      when (tab) {
        "STAFF" -> {
          items(state.staff, key = { it.id }) { member ->
            val handledOrders = ordersByStaff[member.id].orEmpty()
            val handledSales = handledOrders.sumOf { it.totalNpr }
            val isSelf = member.id == state.currentUser?.id
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  StaffAvatar(
                    name = member.name,
                    photoUri = member.photoUri,
                    sizeDp = 52,
                    onClick = {
                      if (!member.photoUri.isNullOrBlank()) {
                        previewPhotoStaff = member
                      } else {
                        quickUploadTarget = member
                        quickPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                      }
                    },
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(member.name, style = MaterialTheme.typography.titleLarge)
                    Text("${member.email} • PIN: ${member.pinCode}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                  StatusPill(member.role.replace('_', ' '), MaterialTheme.colorScheme.primary)
                }

                Text(
                  "Shift: ${member.shiftStart} – ${member.shiftEnd} • ${handledOrders.size} orders (${ElvoraFormat.money(handledSales, currency)})",
                  style = MaterialTheme.typography.bodyMedium,
                )

                FlowRow(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Button(onClick = { viewModel.toggleStaffCheckIn(member) }) {
                    Text(if (member.checkedIn) "Checked In ✓" else "Check In")
                  }
                  OutlinedButton(onClick = {
                    quickUploadTarget = member
                    quickPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                  }) {
                    Icon(Icons.Default.AddAPhoto, contentDescription = "Upload Photo", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (member.photoUri == null) "Upload Photo" else "Change Photo")
                  }
                  if (!member.photoUri.isNullOrBlank()) {
                    OutlinedButton(onClick = { previewPhotoStaff = member }) {
                      Text("View Photo")
                    }
                  }
                  IconButton(onClick = { editingStaff = member }) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit ${member.name}")
                  }
                  if (!isSelf) {
                    IconButton(onClick = { viewModel.deleteStaffMember(member) }) {
                      Icon(Icons.Default.Delete, contentDescription = "Delete ${member.name}", tint = MaterialTheme.colorScheme.error)
                    }
                  }
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Active", style = MaterialTheme.typography.labelMedium)
                    Switch(checked = member.active, enabled = !isSelf, onCheckedChange = { viewModel.toggleStaffActive(member) })
                  }
                }
              }
            }
          }
        }

        "PHOTOS" -> {
          item {
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("Staff Photo Gallery", style = MaterialTheme.typography.titleLarge)
                  Text(
                    "${staffWithPhotos.size} of ${state.staff.size} team members have profile photos",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (staffWithPhotos.isNotEmpty()) {
                  TextButton(onClick = {
                    staffWithPhotos.forEach { viewModel.updateStaffPhoto(it, null) }
                  }) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(4.dp))
                    Text("Remove All", color = MaterialTheme.colorScheme.error)
                  }
                }
              }
            }
          }

          if (staffWithPhotos.isEmpty()) {
            item {
              ElvoraEmptyState(
                title = "No staff photos uploaded yet",
                subtitle = "Tap Upload Photo on any staff member below to add photos from your gallery.",
                icon = Icons.Default.PhotoLibrary,
              )
            }
          } else {
            items(staffWithPhotos.chunked(2), key = { row -> row.joinToString("_") { it.id } }) { rowStaff ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                rowStaff.forEach { member ->
                  Card(
                    onClick = { previewPhotoStaff = member },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                    modifier = Modifier.weight(1f),
                  ) {
                    Column {
                      AsyncImage(
                        model = member.photoUri,
                        contentDescription = "${member.name} photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                          .fillMaxWidth()
                          .height(155.dp),
                      )
                      Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(member.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(member.role.replace('_', ' '), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Row(
                          modifier = Modifier.fillMaxWidth(),
                          horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                          TextButton(onClick = {
                            quickUploadTarget = member
                            quickPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                          }) {
                            Text("Change")
                          }
                          IconButton(onClick = { viewModel.updateStaffPhoto(member, null) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Photo", tint = MaterialTheme.colorScheme.error)
                          }
                        }
                      }
                    }
                  }
                }
                if (rowStaff.size == 1) {
                  Spacer(modifier = Modifier.weight(1f))
                }
              }
            }
          }

          if (staffWithoutPhotos.isNotEmpty()) {
            item {
              Text("Upload Photo for Team Members", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 6.dp))
            }
            items(staffWithoutPhotos, key = { "no_photo_${it.id}" }) { member ->
              Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    StaffAvatar(name = member.name, photoUri = null, sizeDp = 40, onClick = {})
                    Column {
                      Text(member.name, style = MaterialTheme.typography.titleMedium)
                      Text(member.role.replace('_', ' '), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                  }
                  OutlinedButton(onClick = {
                    quickUploadTarget = member
                    quickPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                  }) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Gallery")
                  }
                }
              }
            }
          }
        }

        else -> {
          if (state.staffLogs.isNotEmpty()) {
            item {
              Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                OutlinedButton(onClick = { viewModel.clearStaffLogs() }) {
                  Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                  Spacer(Modifier.width(4.dp))
                  Text("Clear All Logs", color = MaterialTheme.colorScheme.error)
                }
              }
            }
          }
          items(state.staffLogs, key = { it.id }) { log ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${log.userName} (${log.role})", style = MaterialTheme.typography.titleMedium)
                    StatusPill(log.action, MaterialTheme.colorScheme.tertiary)
                  }
                  Text("${log.details} • ${ElvoraFormat.dateTime(log.createdAt)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { viewModel.deleteStaffLog(log.id) }) {
                  Icon(Icons.Default.Delete, contentDescription = "Delete Log", tint = MaterialTheme.colorScheme.error)
                }
              }
            }
          }
        }
      }
    }
  }

  // Full Photo Preview Modal
  previewPhotoStaff?.let { member ->
    AlertDialog(
      onDismissRequest = { previewPhotoStaff = null },
      title = { Text("${member.name} • ${member.role.replace('_', ' ')}") },
      text = {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          if (!member.photoUri.isNullOrBlank()) {
            AsyncImage(
              model = member.photoUri,
              contentDescription = member.name,
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .clip(RoundedCornerShape(16.dp)),
            )
          }
          Text("${member.email} • ${member.phone}", style = MaterialTheme.typography.bodyMedium)
        }
      },
      confirmButton = {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(onClick = {
            quickUploadTarget = member
            previewPhotoStaff = null
            quickPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
          }) {
            Text("Change")
          }
          Button(onClick = {
            viewModel.updateStaffPhoto(member, null)
            previewPhotoStaff = null
          }) {
            Text("Remove Photo")
          }
        }
      },
      dismissButton = {
        TextButton(onClick = { previewPhotoStaff = null }) { Text("Close") }
      },
    )
  }

  // Add or Edit Staff Dialog with Gallery Photo Picker
  if (showAddStaff || editingStaff != null) {
    val existing = editingStaff
    val dialogKey = existing?.id ?: "new_staff"
    var name by remember(dialogKey) { mutableStateOf(existing?.name ?: "") }
    var email by remember(dialogKey) { mutableStateOf(existing?.email ?: "") }
    var phone by remember(dialogKey) { mutableStateOf(existing?.phone ?: "") }
    var pin by remember(dialogKey) { mutableStateOf(existing?.pinCode ?: "4567") }
    var pass by remember(dialogKey) { mutableStateOf("elvora123") }
    var role by remember(dialogKey) {
      mutableStateOf(StaffRole.entries.firstOrNull { it.name == existing?.role } ?: StaffRole.WAITER)
    }
    var shiftStart by remember(dialogKey) { mutableStateOf(existing?.shiftStart ?: "09:00 AM") }
    var shiftEnd by remember(dialogKey) { mutableStateOf(existing?.shiftEnd ?: "06:00 PM") }
    var photoUri by remember(dialogKey) { mutableStateOf(existing?.photoUri) }

    val dialogPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        runCatching {
          context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        photoUri = uri.toString()
      }
    }

    AlertDialog(
      onDismissRequest = { showAddStaff = false; editingStaff = null },
      title = { Text(if (existing == null) "Create Staff Account" else "Edit ${existing.name}") },
      text = {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StaffAvatar(
              name = name.ifBlank { "Staff" },
              photoUri = photoUri,
              sizeDp = 56,
              onClick = { dialogPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              OutlinedButton(onClick = {
                dialogPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
              }) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (photoUri == null) "Upload Photo from Gallery" else "Change Photo")
              }
              if (photoUri != null) {
                TextButton(onClick = { photoUri = null }) {
                  Text("Remove Photo", color = MaterialTheme.colorScheme.error)
                }
              }
            }
          }
          OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth())
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = pin, onValueChange = { pin = it.take(4) }, label = { Text("4-Digit PIN") }, modifier = Modifier.weight(1f))
            if (existing == null) {
              OutlinedTextField(value = pass, onValueChange = { pass = it }, label = { Text("Password") }, modifier = Modifier.weight(1f))
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = shiftStart, onValueChange = { shiftStart = it }, label = { Text("Shift Start") }, modifier = Modifier.weight(1f))
            OutlinedTextField(value = shiftEnd, onValueChange = { shiftEnd = it }, label = { Text("Shift End") }, modifier = Modifier.weight(1f))
          }
          Text("Assign Role", style = MaterialTheme.typography.labelLarge)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(StaffRole.OWNER, StaffRole.MANAGER, StaffRole.CASHIER, StaffRole.WAITER, StaffRole.KITCHEN_STAFF, StaffRole.DELIVERY_STAFF).forEach { r ->
              FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r.label) })
            }
          }
        }
      },
      confirmButton = {
        Button(onClick = {
          if (existing == null) {
            viewModel.addStaffMember(name, email, phone, role, pin, shiftStart, shiftEnd, pass, photoUri)
          } else {
            viewModel.updateStaffMember(
              existing.copy(
                name = name.trim().ifBlank { existing.name },
                email = email.trim().ifBlank { existing.email },
                phone = phone.trim(),
                pinCode = pin.ifBlank { existing.pinCode },
                role = role.name,
                shiftStart = shiftStart,
                shiftEnd = shiftEnd,
                photoUri = photoUri,
              )
            )
          }
          showAddStaff = false
          editingStaff = null
        }) { Text(if (existing == null) "Create Account" else "Save Changes") }
      },
      dismissButton = { TextButton(onClick = { showAddStaff = false; editingStaff = null }) { Text("Cancel") } },
    )
  }
}

@Composable
private fun StaffAvatar(
  name: String,
  photoUri: String?,
  sizeDp: Int,
  onClick: () -> Unit,
) {
  val initials = remember(name) {
    name.trim().split(" ").filter { it.isNotBlank() }.take(2)
      .joinToString("") { it.first().uppercaseChar().toString() }.ifBlank { "ST" }
  }
  if (!photoUri.isNullOrBlank()) {
    AsyncImage(
      model = photoUri,
      contentDescription = "$name avatar",
      contentScale = ContentScale.Crop,
      modifier = Modifier
        .size(sizeDp.dp)
        .clip(CircleShape)
        .clickable(onClick = onClick),
    )
  } else {
    Surface(
      onClick = onClick,
      shape = CircleShape,
      color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
      modifier = Modifier.size(sizeDp.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Text(
          text = initials,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}

@Composable
fun CustomersLoyaltyScreen(
  state: ElvoraUiState,
  viewModel: ElvoraViewModel,
) {
  val restaurant = state.restaurant ?: return
  val currency = restaurant.currency
  var showAddCustomer by remember { mutableStateOf(false) }
  var selectedCustomerId by remember { mutableStateOf<String?>(null) }

  val ordersByCustomerId = remember(state.orders) {
    state.orders.filter { it.customerId != null }.groupBy { it.customerId!! }
  }
  val ordersByPhone = remember(state.orders) {
    state.orders.filter { it.customerPhone.isNotBlank() }.groupBy { it.customerPhone.trim() }
  }
  val selectedCustomer = remember(state.customers, selectedCustomerId) {
    state.customers.firstOrNull { it.id == selectedCustomerId }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
      Column(modifier = Modifier.weight(1f)) {
        Text("Customers & Loyalty CRM", style = MaterialTheme.typography.headlineMedium)
        Text("1 Point per NPR 100 • Tap a guest for Order History & Rewards", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Button(onClick = { showAddCustomer = true }) {
        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("Add Guest")
      }
    }

    LazyColumn(
      verticalArrangement = Arrangement.spacedBy(10.dp),
      contentPadding = PaddingValues(bottom = 20.dp),
      modifier = Modifier.weight(1f),
    ) {
      items(state.customers, key = { it.id }) { cust ->
        val tierLabel = when {
          cust.loyaltyPoints >= 250 -> "Gold VIP"
          cust.loyaltyPoints >= 100 -> "Silver"
          else -> "Member"
        }
        val customerOrders = (ordersByCustomerId[cust.id].orEmpty() + ordersByPhone[cust.phone.trim()].orEmpty())
          .distinctBy { it.id }
          .sortedByDescending { it.createdAt }

        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
          modifier = Modifier.clickable { selectedCustomerId = cust.id },
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Column(modifier = Modifier.weight(1f)) {
                Text(cust.name, style = MaterialTheme.typography.titleLarge)
                Text("${cust.phone} • ${cust.email.ifBlank { "No email" }}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                StatusPill("${cust.loyaltyPoints} pts • $tierLabel", MaterialTheme.colorScheme.primary)
              }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text("Total Spend: ${ElvoraFormat.money(cust.totalSpentNpr, currency)}", style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily))
              Text("Visits: ${cust.visitCount} • Orders: ${customerOrders.size}", style = MaterialTheme.typography.bodyMedium)
            }
            if (cust.birthday.isNotBlank()) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Cake, contentDescription = "Birthday", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.secondary)
                Text("Birthday Offer Eligible (${cust.birthday})", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
              }
            }
            if (cust.feedbackNote.isNotBlank()) {
              Text("Feedback: \"${cust.feedbackNote}\"", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              IconButton(onClick = { viewModel.deleteCustomer(cust) }) {
                Icon(Icons.Default.Delete, contentDescription = "Delete ${cust.name}", tint = MaterialTheme.colorScheme.error)
              }
              TextButton(onClick = { selectedCustomerId = cust.id }) {
                Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("History & Rewards")
              }
            }
          }
        }
      }
    }
  }

  selectedCustomer?.let { cust ->
    val customerOrders = (ordersByCustomerId[cust.id].orEmpty() + ordersByPhone[cust.phone.trim()].orEmpty())
      .distinctBy { it.id }
      .sortedByDescending { it.createdAt }
    val rewardValue = cust.loyaltyPoints * 5.0

    AlertDialog(
      onDismissRequest = { selectedCustomerId = null },
      title = { Text("${cust.name} • CRM & Order History") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            "Points Balance: ${cust.loyaltyPoints} pts (Worth ${ElvoraFormat.money(rewardValue, currency)} at POS)",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
          )
          if (cust.loyaltyPoints >= 10) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedButton(
                onClick = { viewModel.redeemCustomerPoints(cust, 10) {} },
              ) { Text("Redeem 10 pts (NPR 50)") }
              if (cust.loyaltyPoints >= 50) {
                OutlinedButton(
                  onClick = { viewModel.redeemCustomerPoints(cust, 50) {} },
                ) { Text("50 pts (NPR 250)") }
              }
            }
          }
          HorizontalDivider()
          Text("Recent Orders (${customerOrders.size})", style = MaterialTheme.typography.titleMedium)
          if (customerOrders.isEmpty()) {
            Text("No completed or active orders linked to this guest yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
          } else {
            customerOrders.take(6).forEach { ord ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("${ord.orderNumber} • ${ord.orderType}", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                  Text("${ElvoraFormat.dateTime(ord.createdAt)} • ${ord.status}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                  ElvoraFormat.money(ord.totalNpr, currency),
                  style = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.secondary,
                )
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { selectedCustomerId = null }) { Text("Close") }
      },
    )
  }

  if (showAddCustomer) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var birthday by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf("") }

    AlertDialog(
      onDismissRequest = { showAddCustomer = false },
      title = { Text("Add Loyalty Customer") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Guest Name") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = birthday, onValueChange = { birthday = it }, label = { Text("Birthday (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = feedback, onValueChange = { feedback = it }, label = { Text("Preferences / Feedback") }, modifier = Modifier.fillMaxWidth())
        }
      },
      confirmButton = {
        Button(onClick = {
          if (name.isNotBlank() && phone.isNotBlank()) {
            viewModel.saveCustomer(
              CustomerEntity("cust_${UUID.randomUUID().toString().take(8)}", restaurant.id, name.trim(), phone.trim(), email.trim(), 20, 0.0, 1, birthday.trim(), feedback.trim())
            )
            showAddCustomer = false
          }
        }) { Text("Save Customer") }
      },
      dismissButton = { TextButton(onClick = { showAddCustomer = false }) { Text("Cancel") } },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportsAnalyticsScreen(
  state: ElvoraUiState,
  viewModel: ElvoraViewModel,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val restaurant = state.restaurant ?: return
  val currency = restaurant.currency
  var period by remember { mutableStateOf("Monthly") }
  var isExporting by remember { mutableStateOf(false) }

  val windowMs = when (period) {
    "Daily" -> 24L * 60 * 60 * 1000
    "Weekly" -> 7L * 24 * 60 * 60 * 1000
    "Monthly" -> 30L * 24 * 60 * 60 * 1000
    else -> 365L * 24 * 60 * 60 * 1000
  }
  val cutoff = remember(period, state.orders.size, state.payments.size) {
    System.currentTimeMillis() - windowMs
  }
  val filteredOrders = remember(state.orders, cutoff) {
    state.orders.filter { it.createdAt >= cutoff && it.status != OrderStatus.CANCELLED.name }
  }
  val filteredPayments = remember(state.payments, cutoff) {
    state.payments.filter { it.createdAt >= cutoff }
  }
  val filteredExpenses = remember(state.expenses, cutoff) {
    state.expenses.filter { it.createdAt >= cutoff }
  }

  val totalRev = filteredPayments.sumOf { it.amountNpr }.coerceAtLeast(0.0)
  val totalExp = filteredExpenses.sumOf { it.amountNpr }
  val netProfit = totalRev - totalExp

  val paymentBreakdown = remember(filteredPayments) {
    filteredPayments.filter { !it.isRefund }.groupBy { it.method }.mapValues { (_, list) -> list.sumOf { it.amountNpr } }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
          Text("ELVORA Reports & BI Analytics", style = MaterialTheme.typography.headlineMedium)
          Text("Export PDF financial summaries & Excel CSV spreadsheets", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
      Spacer(Modifier.size(8.dp))
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Daily", "Weekly", "Monthly", "Yearly").forEach { p ->
          FilterChip(selected = period == p, onClick = { period = p }, label = { Text(p) })
        }
        OutlinedButton(
          enabled = !isExporting,
          onClick = {
            isExporting = true
            scope.launch {
              val result = withContext(Dispatchers.IO) {
                runCatching {
                  ElvoraExporter.generateAnalyticsPdf(context, restaurant, period, totalRev, totalExp, netProfit, filteredOrders.size)
                }
              }
              isExporting = false
              result.onSuccess { pdf ->
                ElvoraExporter.shareFile(context, pdf, "application/pdf", "Export $period PDF Report")
                  .onFailure { viewModel.showBanner(it.message ?: "Unable to share PDF report.") }
              }.onFailure {
                viewModel.showBanner(it.message ?: "Failed to generate PDF report.")
              }
            }
          },
        ) {
          Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("PDF Report")
        }
        Button(
          enabled = !isExporting,
          onClick = {
            isExporting = true
            scope.launch {
              val result = withContext(Dispatchers.IO) {
                runCatching {
                  ElvoraExporter.generateAnalyticsCsv(context, restaurant, filteredOrders)
                }
              }
              isExporting = false
              result.onSuccess { csv ->
                ElvoraExporter.shareFile(context, csv, "text/csv", "Export Excel CSV")
                  .onFailure { viewModel.showBanner(it.message ?: "Unable to share CSV.") }
              }.onFailure {
                viewModel.showBanner(it.message ?: "Failed to export CSV.")
              }
            }
          },
        ) {
          Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Excel CSV")
        }
      }
    }

    item {
      BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val kpiCols = if (maxWidth < 600.dp) 2 else 3
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          maxItemsInEachRow = kpiCols,
        ) {
          ElvoraKpiCard("$period Revenue", ElvoraFormat.money(totalRev, currency), "${filteredOrders.size} orders", Icons.Default.Assessment, MaterialTheme.colorScheme.primary, Modifier.weight(1f, true))
          ElvoraKpiCard("$period Expenses", ElvoraFormat.money(totalExp, currency), "${filteredExpenses.size} bills", Icons.Default.Assessment, MaterialTheme.colorScheme.error, Modifier.weight(1f, true))
          ElvoraKpiCard("Net Profit", ElvoraFormat.money(netProfit, currency), "After tax & expenses", Icons.Default.Loyalty, MaterialTheme.colorScheme.secondary, Modifier.weight(1f, true))
        }
      }
    }

    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Payment Channel Breakdown", style = MaterialTheme.typography.titleLarge)
          if (paymentBreakdown.isEmpty()) {
            Text("No payments recorded in this period.", style = MaterialTheme.typography.bodyMedium)
          } else {
            val pts = paymentBreakdown.entries.map { ChartBarPoint(it.key, it.value.toFloat()) }
            ElvoraRevenueChart(pts, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
            HorizontalDivider()
            paymentBreakdown.forEach { (method, amt) ->
              Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(method, style = MaterialTheme.typography.titleMedium)
                Text(ElvoraFormat.money(amt, currency), style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold))
              }
            }
          }
        }
      }
    }
  }
}
