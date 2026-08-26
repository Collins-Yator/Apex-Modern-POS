package com.example.ui.screens.inventory

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.StockMovementEntity
import com.example.ui.theme.PosErrorRed
import com.example.ui.theme.PosSuccessGreen
import com.example.ui.theme.PosWarningAmber
import com.example.ui.viewmodel.InventoryViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryScreen(
    viewModel: InventoryViewModel
) {
    val products by viewModel.filteredProducts.collectAsStateWithLifecycle(initialValue = emptyList())
    val categories by viewModel.allCategories.collectAsStateWithLifecycle(initialValue = emptyList())
    val lowStockProducts by viewModel.lowStockProducts.collectAsStateWithLifecycle(initialValue = emptyList())
    val stockMovements by viewModel.stockMovements.collectAsStateWithLifecycle(initialValue = emptyList())

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val filterCategory by viewModel.filterCategory.collectAsStateWithLifecycle()
    val onlyLowStock by viewModel.onlyLowStock.collectAsStateWithLifecycle()

    val showAddEdit by viewModel.showAddEditDialog.collectAsStateWithLifecycle()
    val editingProduct by viewModel.editingProduct.collectAsStateWithLifecycle()
    val showStockAdjust by viewModel.showStockAdjustDialog.collectAsStateWithLifecycle()
    val stockAdjustProduct by viewModel.stockAdjustProduct.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(0) } // 0 = Catalog, 1 = Stock Audit Trail

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (selectedTab == 0) {
                ExtendedFloatingActionButton(
                    onClick = { viewModel.openAddProduct() },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("New Product") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_product_fab")
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            // Screen Header & Tab Switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Inventory & Stock",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${products.size} active products • ${lowStockProducts.size} low stock",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Tab Switcher
                SingleChoiceSegmentedButtonRow {
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Text("Catalog")
                    }
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        Text("Audit Log")
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (selectedTab == 0) {
                // Catalog Tab
                // Search & Filter
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.setSearchQuery(it) },
                        placeholder = { Text("Search catalog...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )

                    FilterChip(
                        selected = onlyLowStock,
                        onClick = { viewModel.toggleLowStockFilter() },
                        label = { Text("Low Stock (${lowStockProducts.size})") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = null,
                                tint = if (onlyLowStock) PosWarningAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        shape = RoundedCornerShape(10.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Categories
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        FilterChip(
                            selected = filterCategory == null,
                            onClick = { viewModel.setFilterCategory(null) },
                            label = { Text("All Categories") },
                            shape = RoundedCornerShape(8.dp)
                        )
                    }
                    items(categories) { cat ->
                        FilterChip(
                            selected = filterCategory == cat.id,
                            onClick = { viewModel.setFilterCategory(cat.id) },
                            label = { Text(cat.name) },
                            shape = RoundedCornerShape(8.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Product Items List
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(products, key = { it.id }) { product ->
                        InventoryProductRow(
                            product = product,
                            onEdit = { viewModel.openEditProduct(product) },
                            onAdjustStock = { viewModel.openStockAdjustment(product) },
                            onArchive = { viewModel.archiveProduct(product.id) }
                        )
                    }
                }
            } else {
                // Stock Audit Trail Tab
                StockMovementsList(movements = stockMovements)
            }
        }
    }

    if (showAddEdit) {
        AddEditProductDialog(
            initialProduct = editingProduct,
            categories = categories,
            onDismiss = { viewModel.closeAddEditDialog() },
            onSave = { id, name, sku, barcode, price, cost, catId, catName, tax, stock, minStock ->
                viewModel.saveProduct(id, name, sku, barcode, price, cost, catId, catName, tax, stock, minStock)
            }
        )
    }

    if (showStockAdjust && stockAdjustProduct != null) {
        StockAdjustmentDialog(
            product = stockAdjustProduct!!,
            onDismiss = { viewModel.closeStockAdjustDialog() },
            onConfirm = { change, reason, note ->
                viewModel.adjustStock(stockAdjustProduct!!.id, change, reason, note)
            }
        )
    }
}

@Composable
fun InventoryProductRow(
    product: ProductEntity,
    onEdit: () -> Unit,
    onAdjustStock: () -> Unit,
    onArchive: () -> Unit
) {
    val isLowStock = product.stockQuantity <= product.minStockThreshold

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (isLowStock) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = PosWarningAmber.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = "LOW STOCK",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = PosWarningAmber,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "SKU: ${product.sku} • Barcode: ${product.barcode} • Cat: ${product.categoryName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        text = "Price: $${String.format(Locale.US, "%.2f", product.price)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Cost: $${String.format(Locale.US, "%.2f", product.costPrice)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Margin: ${if (product.price > 0) String.format(Locale.US, "%.0f%%", ((product.price - product.costPrice) / product.price) * 100) else "0%"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PosSuccessGreen,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Stock Count & Action Buttons
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isLowStock) PosWarningAmber.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.clickable { onAdjustStock() }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${product.stockQuantity}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isLowStock) PosWarningAmber else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "units",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit Product", tint = MaterialTheme.colorScheme.primary)
                }

                IconButton(onClick = onArchive) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Archive Product", tint = PosErrorRed)
                }
            }
        }
    }
}

@Composable
fun StockMovementsList(movements: List<StockMovementEntity>) {
    val dateFormat = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())

    if (movements.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No stock movements recorded yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    } else {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(movements, key = { it.id }) { move ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = move.productName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${move.reason.name} • ${move.staffName} • ${dateFormat.format(Date(move.timestamp))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (move.referenceId.isNotBlank()) {
                                Text(
                                    text = "Ref: ${move.referenceId}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (move.changeAmount > 0) "+${move.changeAmount}" else "${move.changeAmount}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (move.changeAmount > 0) PosSuccessGreen else PosErrorRed
                            )
                            Text(
                                text = "Stock: ${move.previousStock} → ${move.newStock}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
