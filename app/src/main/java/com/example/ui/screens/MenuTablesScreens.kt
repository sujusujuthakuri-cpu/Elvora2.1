package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MergeType
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventSeat
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.CategoryEntity
import com.example.data.model.DiningTableEntity
import com.example.data.model.KitchenStation
import com.example.data.model.MenuChannel
import com.example.data.model.MenuItemEntity
import com.example.data.model.TableStatus
import com.example.ui.ElvoraUiState
import com.example.ui.ElvoraViewModel
import com.example.ui.components.StatusPill
import com.example.ui.components.VegIndicator
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.ElvoraFormat
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MenuManagementScreen(
  state: ElvoraUiState,
  viewModel: ElvoraViewModel,
) {
  val context = LocalContext.current
  val restaurant = state.restaurant ?: return
  val branch = state.activeBranch ?: return
  var showCategoryDialog by remember { mutableStateOf(false) }
  var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
  var editingDish by remember { mutableStateOf<MenuItemEntity?>(null) }
  var showCreateDish by remember { mutableStateOf(false) }
  var selectedCatFilter by remember { mutableStateOf<String?>(null) }

  val displayedDishes = remember(state.menuItems, selectedCatFilter) {
    if (selectedCatFilter == null) state.menuItems else state.menuItems.filter { it.categoryId == selectedCatFilter }
  }
  val selectedCategoryObj = remember(state.categories, selectedCatFilter) {
    state.categories.firstOrNull { it.id == selectedCatFilter }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text("Menu & Photo Catalog", style = MaterialTheme.typography.headlineMedium)
        Text("Customize dish photos, categories & live QR Menu", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { showCategoryDialog = true }) { Text("+ Category") }
        Button(onClick = { showCreateDish = true }) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Add Dish")
        }
      }
    }

    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      item {
        FilterChip(selected = selectedCatFilter == null, onClick = { selectedCatFilter = null }, label = { Text("All (${state.menuItems.size})") })
      }
      items(state.categories, key = { it.id }) { cat ->
        FilterChip(
          selected = selectedCatFilter == cat.id,
          onClick = { selectedCatFilter = cat.id },
          label = { Text("${cat.name} (${cat.station})") },
        )
      }
    }

    selectedCategoryObj?.let { cat ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Category: ${cat.name}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
        OutlinedButton(onClick = { editingCategory = cat }) {
          Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Edit")
        }
        OutlinedButton(onClick = {
          viewModel.deleteCategory(cat.id)
          selectedCatFilter = null
        }) {
          Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
          Spacer(Modifier.width(4.dp))
          Text("Delete", color = MaterialTheme.colorScheme.error)
        }
      }
    }

    LazyColumn(
      verticalArrangement = Arrangement.spacedBy(10.dp),
      contentPadding = PaddingValues(bottom = 20.dp),
      modifier = Modifier.weight(1f),
    ) {
      items(displayedDishes, key = { it.id }) { dish ->
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (dish.customImageUri != null) {
              AsyncImage(
                model = dish.customImageUri,
                contentDescription = dish.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)),
              )
            } else {
              Image(
                painter = painterResource(id = ElvoraFormat.dishDrawableForKey(dish.imageKey)),
                contentDescription = dish.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)),
              )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                VegIndicator(dish.isVeg)
                Text(dish.name, style = MaterialTheme.typography.titleMedium)
                if (dish.isCombo) StatusPill("Combo", MaterialTheme.colorScheme.primary)
              }
              Text(
                "${ElvoraFormat.money(dish.priceNpr, restaurant.currency)} • ${dish.station} • ${dish.menuChannel}",
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.primary,
              )
              if (dish.recipeSpec.isNotBlank()) {
                Text("Auto-recipe linked", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
              }
            }
            Switch(
              checked = dish.available,
              onCheckedChange = { viewModel.toggleMenuAvailability(dish) },
            )
            IconButton(onClick = { editingDish = dish }) {
              Icon(Icons.Default.Edit, contentDescription = "Edit Dish")
            }
            IconButton(onClick = { viewModel.deleteMenuItem(dish.id) }) {
              Icon(Icons.Default.Delete, contentDescription = "Delete Dish", tint = MaterialTheme.colorScheme.error)
            }
          }
        }
      }
    }
  }

  if (showCategoryDialog || editingCategory != null) {
    val existingCat = editingCategory
    val catDialogKey = existingCat?.id ?: "new_cat"
    var catName by remember(catDialogKey) { mutableStateOf(existingCat?.name ?: "") }
    var station by remember(catDialogKey) {
      mutableStateOf(KitchenStation.entries.firstOrNull { it.name == existingCat?.station } ?: KitchenStation.KITCHEN)
    }
    AlertDialog(
      onDismissRequest = { showCategoryDialog = false; editingCategory = null },
      title = { Text(if (existingCat == null) "Create Menu Category" else "Edit Category") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(value = catName, onValueChange = { catName = it }, label = { Text("Category Name") }, modifier = Modifier.fillMaxWidth())
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KitchenStation.entries.forEach { st ->
              FilterChip(selected = station == st, onClick = { station = st }, label = { Text(st.label) })
            }
          }
        }
      },
      confirmButton = {
        Button(onClick = {
          if (catName.isNotBlank()) {
            viewModel.saveCategory(
              CategoryEntity(
                id = existingCat?.id ?: "cat_${UUID.randomUUID().toString().take(8)}",
                restaurantId = restaurant.id,
                branchId = branch.id,
                name = catName.trim(),
                station = station.name,
                sortOrder = existingCat?.sortOrder ?: (state.categories.size + 1),
              )
            )
            showCategoryDialog = false
            editingCategory = null
          }
        }) { Text("Save") }
      },
      dismissButton = {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          if (existingCat != null) {
            TextButton(onClick = {
              viewModel.deleteCategory(existingCat.id)
              if (selectedCatFilter == existingCat.id) selectedCatFilter = null
              editingCategory = null
            }) {
              Text("Delete", color = MaterialTheme.colorScheme.error)
            }
          }
          TextButton(onClick = { showCategoryDialog = false; editingCategory = null }) { Text("Cancel") }
        }
      },
    )
  }

  if (showCreateDish || editingDish != null) {
    val existing = editingDish
    val dialogKey = existing?.id ?: "new_dish"
    var name by remember(dialogKey) { mutableStateOf(existing?.name ?: "") }
    var desc by remember(dialogKey) { mutableStateOf(existing?.description ?: "") }
    var priceStr by remember(dialogKey) { mutableStateOf(existing?.priceNpr?.toString() ?: "") }
    var discountStr by remember(dialogKey) { mutableStateOf(existing?.discountPercent?.toString() ?: "0") }
    var catId by remember(dialogKey) { mutableStateOf(existing?.categoryId ?: state.categories.firstOrNull()?.id.orEmpty()) }
    var isVeg by remember(dialogKey) { mutableStateOf(existing?.isVeg ?: true) }
    var isCombo by remember(dialogKey) { mutableStateOf(existing?.isCombo ?: false) }
    var station by remember(dialogKey) { mutableStateOf(KitchenStation.entries.firstOrNull { it.name == existing?.station } ?: KitchenStation.KITCHEN) }
    var channel by remember(dialogKey) { mutableStateOf(MenuChannel.entries.firstOrNull { it.name == existing?.menuChannel } ?: MenuChannel.ALL) }
    var variantsSpec by remember(dialogKey) { mutableStateOf(existing?.variantsSpec ?: "") }
    var addonsSpec by remember(dialogKey) { mutableStateOf(existing?.addonsSpec ?: "") }
    var recipeSpec by remember(dialogKey) { mutableStateOf(existing?.recipeSpec ?: "") }
    var imageKey by remember(dialogKey) { mutableStateOf(existing?.imageKey ?: "momo") }
    var imageUri by remember(dialogKey) { mutableStateOf(existing?.customImageUri) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        runCatching {
          context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        imageUri = uri.toString()
      }
    }

    AlertDialog(
      onDismissRequest = { showCreateDish = false; editingDish = null },
      title = { Text(if (existing == null) "Add Menu Dish" else "Edit ${existing.name}") },
      text = {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (!imageUri.isNullOrBlank()) {
              AsyncImage(
                model = imageUri,
                contentDescription = name.ifBlank { "Dish photo" },
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(72.dp).clip(RoundedCornerShape(14.dp)),
              )
            } else {
              Image(
                painter = painterResource(id = ElvoraFormat.dishDrawableForKey(imageKey)),
                contentDescription = name.ifBlank { "Dish preset" },
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(72.dp).clip(RoundedCornerShape(14.dp)),
              )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              OutlinedButton(
                onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (imageUri == null) "Pick Gallery Photo" else "Change Photo")
              }
              if (imageUri != null) {
                TextButton(onClick = { imageUri = null }) {
                  Text("Remove Custom Photo", color = MaterialTheme.colorScheme.error)
                }
              }
            }
          }
          Text("Built-in Dish Photo Style", style = MaterialTheme.typography.labelMedium)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Momo" to "momo", "Thali" to "thali", "Beverage" to "beverage").forEach { (label, key) ->
              FilterChip(
                selected = imageUri == null && imageKey == key,
                onClick = {
                  imageKey = key
                  imageUri = null
                },
                label = { Text(label) },
              )
            }
          }
          OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Dish Name") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = priceStr,
              onValueChange = { priceStr = it },
              label = { Text("Price (${restaurant.currency})") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = discountStr,
              onValueChange = { discountStr = it },
              label = { Text("Discount %") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              modifier = Modifier.weight(1f),
            )
          }
          Text("Category", style = MaterialTheme.typography.labelLarge)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            state.categories.forEach { cat ->
              FilterChip(
                selected = catId == cat.id,
                onClick = {
                  catId = cat.id
                  station = KitchenStation.entries.firstOrNull { it.name == cat.station } ?: KitchenStation.KITCHEN
                },
                label = { Text(cat.name) },
              )
            }
          }
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Checkbox(checked = isVeg, onCheckedChange = { isVeg = it })
              Text("Vegetarian")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              Checkbox(checked = isCombo, onCheckedChange = { isCombo = it })
              Text("Combo Offer")
            }
          }
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MenuChannel.entries.forEach { ch ->
              FilterChip(selected = channel == ch, onClick = { channel = ch }, label = { Text(ch.label) })
            }
          }
          OutlinedTextField(
            value = variantsSpec,
            onValueChange = { variantsSpec = it },
            label = { Text("Variants (Name:Delta, e.g. Regular:0,Large:120)") },
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = addonsSpec,
            onValueChange = { addonsSpec = it },
            label = { Text("Add-ons (Name:Price, e.g. Extra Cheese:80)") },
            modifier = Modifier.fillMaxWidth(),
          )
          if (state.inventory.isNotEmpty()) {
            Text("Quick Recipe Link (tap ingredient to deduct 0.1 unit per dish)", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              state.inventory.forEach { inv ->
                FilterChip(
                  selected = recipeSpec.contains(inv.id),
                  onClick = {
                    val token = "${inv.id}:0.15"
                    recipeSpec = if (recipeSpec.contains(inv.id)) {
                      recipeSpec.split(",").filterNot { it.startsWith(inv.id) }.joinToString(",")
                    } else {
                      listOf(recipeSpec, token).filter { it.isNotBlank() }.joinToString(",")
                    }
                  },
                  label = { Text(inv.name) },
                )
              }
            }
          }
        }
      },
      confirmButton = {
        Button(onClick = {
          val price = priceStr.toDoubleOrNull() ?: 0.0
          if (name.isNotBlank() && price > 0) {
            viewModel.saveMenuItem(
              MenuItemEntity(
                id = existing?.id ?: "menu_${UUID.randomUUID().toString().take(8)}",
                restaurantId = restaurant.id,
                branchId = branch.id,
                categoryId = catId,
                name = name.trim(),
                description = desc.trim(),
                priceNpr = price,
                discountPercent = discountStr.toDoubleOrNull() ?: 0.0,
                isVeg = isVeg,
                available = existing?.available ?: true,
                isCombo = isCombo,
                menuChannel = channel.name,
                station = station.name,
                variantsSpec = variantsSpec,
                addonsSpec = addonsSpec,
                recipeSpec = recipeSpec,
                imageKey = imageKey,
                customImageUri = imageUri,
                soldCount = existing?.soldCount ?: 0,
              )
            )
            showCreateDish = false
            editingDish = null
          }
        }) { Text("Save Dish") }
      },
      dismissButton = {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          if (existing != null) {
            TextButton(onClick = {
              viewModel.deleteMenuItem(existing.id)
              editingDish = null
            }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
          }
          TextButton(onClick = { showCreateDish = false; editingDish = null }) { Text("Cancel") }
        }
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TablesManagementScreen(
  state: ElvoraUiState,
  viewModel: ElvoraViewModel,
  onOpenPos: () -> Unit,
) {
  val restaurant = state.restaurant ?: return
  val branch = state.activeBranch ?: return
  var selectedArea by remember { mutableStateOf<String?>(null) }
  var showAddTableDialog by remember { mutableStateOf(false) }
  var editingTable by remember { mutableStateOf<DiningTableEntity?>(null) }
  var showReserveDialog by remember { mutableStateOf<DiningTableEntity?>(null) }
  var showTransferDialog by remember { mutableStateOf<DiningTableEntity?>(null) }
  var showMergeDialog by remember { mutableStateOf<DiningTableEntity?>(null) }

  val areas = remember(state.tables) { state.tables.map { it.area }.distinct() }
  val filteredTables = remember(state.tables, selectedArea) {
    if (selectedArea == null) state.tables else state.tables.filter { it.area == selectedArea }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text("Floor, Tables & Reservations", style = MaterialTheme.typography.headlineMedium)
        Text("Indoor, Rooftop, Garden & VIP • Merge, Transfer & Reserve", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Button(onClick = { showAddTableDialog = true }) {
        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("Add Table")
      }
    }

    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      item { FilterChip(selected = selectedArea == null, onClick = { selectedArea = null }, label = { Text("All Areas") }) }
      items(areas) { area ->
        FilterChip(selected = selectedArea == area, onClick = { selectedArea = area }, label = { Text(area) })
      }
    }

    LazyVerticalGrid(
      columns = GridCells.Adaptive(minSize = 230.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      contentPadding = PaddingValues(bottom = 16.dp),
      modifier = Modifier.weight(1f),
    ) {
      items(filteredTables, key = { it.id }) { table ->
        val statusColor = when (table.status) {
          TableStatus.AVAILABLE.name -> MaterialTheme.colorScheme.secondary
          TableStatus.OCCUPIED.name -> MaterialTheme.colorScheme.primary
          TableStatus.RESERVED.name -> MaterialTheme.colorScheme.tertiary
          else -> MaterialTheme.colorScheme.onSurfaceVariant
        }
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.5.dp, statusColor.copy(alpha = 0.65f)),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Text("${table.name} (${table.tableNumber})", style = MaterialTheme.typography.titleLarge)
              StatusPill(table.status, statusColor)
            }
            Text("${table.area} • ${table.capacity} Seats", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (table.mergedWithTableId != null) {
              Text("Merged with table", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              if (table.status == TableStatus.AVAILABLE.name) {
                Button(onClick = onOpenPos) { Text("Assign Order") }
                OutlinedButton(onClick = { showReserveDialog = table }) {
                  Icon(Icons.Default.EventSeat, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Reserve")
                }
              } else {
                OutlinedButton(onClick = { viewModel.updateTableStatus(table.id, TableStatus.AVAILABLE) }) {
                  Text("Mark Free")
                }
              }
              if (table.currentOrderId != null) {
                OutlinedButton(onClick = { showTransferDialog = table }) {
                  Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Transfer")
                }
              }
              OutlinedButton(onClick = { showMergeDialog = table }) {
                Icon(Icons.AutoMirrored.Filled.MergeType, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Merge")
              }
              IconButton(onClick = { editingTable = table }) {
                Icon(Icons.Default.Edit, contentDescription = "Edit ${table.name}")
              }
              IconButton(onClick = { viewModel.deleteTable(table) }) {
                Icon(Icons.Default.Delete, contentDescription = "Delete ${table.name}", tint = MaterialTheme.colorScheme.error)
              }
            }
          }
        }
      }
    }

    if (state.reservations.isNotEmpty()) {
      Text("Upcoming Reservations (${state.reservations.size})", style = MaterialTheme.typography.titleLarge)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(state.reservations, key = { it.id }) { res ->
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.width(260.dp),
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(res.customerName, style = MaterialTheme.typography.titleMedium)
                StatusPill(res.status, MaterialTheme.colorScheme.tertiary)
              }
              Text("${res.tableName} • Party of ${res.partySize} • ${res.customerPhone}", style = MaterialTheme.typography.bodyMedium)
              Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  if (res.status == "CONFIRMED") {
                    TextButton(onClick = { viewModel.updateReservationStatus(res, "SEATED") }) { Text("Seat Guest") }
                    TextButton(onClick = { viewModel.updateReservationStatus(res, "CANCELLED") }) { Text("Cancel") }
                  }
                }
                IconButton(onClick = { viewModel.deleteReservation(res) }) {
                  Icon(Icons.Default.Delete, contentDescription = "Delete Reservation", tint = MaterialTheme.colorScheme.error)
                }
              }
            }
          }
        }
      }
    }
  }

  if (showAddTableDialog || editingTable != null) {
    val existingTbl = editingTable
    val tblKey = existingTbl?.id ?: "new_table"
    var num by remember(tblKey) { mutableStateOf(existingTbl?.tableNumber ?: "T${state.tables.size + 1}") }
    var name by remember(tblKey) { mutableStateOf(existingTbl?.name ?: "Table ${state.tables.size + 1}") }
    var area by remember(tblKey) { mutableStateOf(existingTbl?.area ?: "Indoor Main") }
    var capStr by remember(tblKey) { mutableStateOf((existingTbl?.capacity ?: 4).toString()) }

    AlertDialog(
      onDismissRequest = { showAddTableDialog = false; editingTable = null },
      title = { Text(if (existingTbl == null) "Add Dining Table" else "Edit ${existingTbl.name}") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = num, onValueChange = { num = it }, label = { Text("Table Code (e.g. T8, R3)") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Table Display Name") }, modifier = Modifier.fillMaxWidth())
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Indoor Main", "Rooftop Terrace", "Garden Patio", "VIP Lounge").forEach { a ->
              FilterChip(selected = area == a, onClick = { area = a }, label = { Text(a) })
            }
          }
          OutlinedTextField(
            value = capStr,
            onValueChange = { capStr = it },
            label = { Text("Seating Capacity") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(onClick = {
          viewModel.saveTable(
            DiningTableEntity(
              id = existingTbl?.id ?: "tbl_${UUID.randomUUID().toString().take(8)}",
              restaurantId = restaurant.id,
              branchId = branch.id,
              tableNumber = num.trim(),
              name = name.trim(),
              area = area,
              capacity = capStr.toIntOrNull() ?: 4,
              status = existingTbl?.status ?: TableStatus.AVAILABLE.name,
              mergedWithTableId = existingTbl?.mergedWithTableId,
              currentOrderId = existingTbl?.currentOrderId,
              qrColorHex = existingTbl?.qrColorHex ?: "#0F172A",
              qrTagline = existingTbl?.qrTagline ?: "Scan to Order • Powered by ELVORA",
            )
          )
          showAddTableDialog = false
          editingTable = null
        }) { Text(if (existingTbl == null) "Create Table" else "Save Table") }
      },
      dismissButton = { TextButton(onClick = { showAddTableDialog = false; editingTable = null }) { Text("Cancel") } },
    )
  }

  showReserveDialog?.let { table ->
    var guest by remember(table.id) { mutableStateOf("") }
    var phone by remember(table.id) { mutableStateOf("") }
    var party by remember(table.id) { mutableStateOf("${table.capacity}") }
    var notes by remember(table.id) { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showReserveDialog = null },
      title = { Text("Reserve ${table.name}") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = guest, onValueChange = { guest = it }, label = { Text("Guest Name") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = party, onValueChange = { party = it }, label = { Text("Party Size") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Special Request") }, modifier = Modifier.fillMaxWidth())
        }
      },
      confirmButton = {
        Button(onClick = {
          if (guest.isNotBlank()) {
            viewModel.createReservation(table, guest, phone, party.toIntOrNull() ?: 2, System.currentTimeMillis() + 3_600_000L, notes)
            showReserveDialog = null
          }
        }) { Text("Confirm Booking") }
      },
      dismissButton = { TextButton(onClick = { showReserveDialog = null }) { Text("Cancel") } },
    )
  }

  showTransferDialog?.let { fromTable ->
    val availableTargets = state.tables.filter { it.id != fromTable.id && it.status == TableStatus.AVAILABLE.name }
    AlertDialog(
      onDismissRequest = { showTransferDialog = null },
      title = { Text("Transfer Order from ${fromTable.name}") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          if (availableTargets.isEmpty()) Text("No available tables to transfer to.")
          availableTargets.forEach { target ->
            OutlinedButton(
              onClick = {
                fromTable.currentOrderId?.let { ordId ->
                  viewModel.transferOrder(ordId, fromTable.id, target.id)
                }
                showTransferDialog = null
              },
              modifier = Modifier.fillMaxWidth(),
            ) { Text("Move to ${target.name} (${target.area})") }
          }
        }
      },
      confirmButton = { TextButton(onClick = { showTransferDialog = null }) { Text("Close") } },
    )
  }

  showMergeDialog?.let { srcTable ->
    val otherTables = state.tables.filter { it.id != srcTable.id }
    AlertDialog(
      onDismissRequest = { showMergeDialog = null },
      title = { Text("Merge ${srcTable.name} With") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          otherTables.forEach { target ->
            OutlinedButton(
              onClick = {
                viewModel.mergeTables(srcTable.id, target.id)
                showMergeDialog = null
              },
              modifier = Modifier.fillMaxWidth(),
            ) { Text("${target.name} (${target.capacity} seats)") }
          }
        }
      },
      confirmButton = { TextButton(onClick = { showMergeDialog = null }) { Text("Close") } },
    )
  }
}
