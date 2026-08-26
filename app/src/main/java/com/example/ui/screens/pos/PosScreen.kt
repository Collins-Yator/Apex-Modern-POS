package com.example.ui.screens.pos

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.model.CartItem
import com.example.data.model.CartSummary
import com.example.data.model.PaymentMethod
import com.example.ui.theme.*
import com.example.ui.viewmodel.PosViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosScreen(
    viewModel: PosViewModel,
    onNavigateToCustomers: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val isTabletOrLandscape = configuration.screenWidthDp >= 720 || configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE

    val products by viewModel.filteredProducts.collectAsStateWithLifecycle(initialValue = emptyList())
    val categories by viewModel.allCategories.collectAsStateWithLifecycle(initialValue = emptyList())
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val cartSummary by viewModel.cartSummary.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategoryId.collectAsStateWithLifecycle()
    val selectedCustomer by viewModel.selectedCustomer.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val businessProfile by viewModel.businessProfile.collectAsStateWithLifecycle(initialValue = null)
    val holdCarts by viewModel.holdCarts.collectAsStateWithLifecycle(initialValue = emptyList())

    val showCheckoutDialog by viewModel.showCheckoutDialog.collectAsStateWithLifecycle()
    val showReceiptDialog by viewModel.showReceiptDialog.collectAsStateWithLifecycle()
    val showBarcodeScanner by viewModel.showBarcodeScanner.collectAsStateWithLifecycle()
    val showHoldDialog by viewModel.showHoldDialog.collectAsStateWithLifecycle()
    val showCustomerDialog by viewModel.showCustomerDialog.collectAsStateWithLifecycle()
    val messageSnackbar by viewModel.messageSnackbar.collectAsStateWithLifecycle()
    val lastSale by viewModel.lastCompletedSale.collectAsStateWithLifecycle()
    val lastSaleItems by viewModel.lastSaleItems.collectAsStateWithLifecycle()

    val currency = businessProfile?.currencySymbol ?: "$"

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(messageSnackbar) {
        messageSnackbar?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSnackbar()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (isTabletOrLandscape) {
                // Wide / Tablet Layout: Split 60% Catalog / 40% Cart side-by-side
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.weight(1.3f)) {
                        ProductCatalogPane(
                            products = products,
                            categories = categories,
                            selectedCategory = selectedCategory,
                            searchQuery = searchQuery,
                            currency = currency,
                            onCategorySelect = { viewModel.selectCategory(it) },
                            onSearchChange = { viewModel.setSearchQuery(it) },
                            onProductClick = { viewModel.addToCart(it) },
                            onOpenScanner = { viewModel.openBarcodeScanner() }
                        )
                    }

                    VerticalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

                    Box(modifier = Modifier.weight(1f)) {
                        CartPane(
                            cartItems = cartItems,
                            cartSummary = cartSummary,
                            selectedCustomer = selectedCustomer,
                            holdCartsCount = holdCarts.size,
                            currency = currency,
                            onUpdateQty = { id, v, q -> viewModel.updateQuantity(id, v, q) },
                            onRemoveItem = { id, v -> viewModel.removeItem(id, v) },
                            onClearCart = { viewModel.clearCart() },
                            onOpenCustomer = { viewModel.openCustomerDialog() },
                            onOpenHold = { viewModel.openHoldDialog() },
                            onRetrieveHold = { if (holdCarts.isNotEmpty()) viewModel.retrieveCart(holdCarts.first()) },
                            onCheckout = { viewModel.openCheckout() }
                        )
                    }
                }
            } else {
                // Handheld / Phone Layout: Product Catalog with collapsible Bottom Cart Sheet / Bar
                var showMobileCart by remember { mutableStateOf(false) }

                Column(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.weight(1f)) {
                        ProductCatalogPane(
                            products = products,
                            categories = categories,
                            selectedCategory = selectedCategory,
                            searchQuery = searchQuery,
                            currency = currency,
                            onCategorySelect = { viewModel.selectCategory(it) },
                            onSearchChange = { viewModel.setSearchQuery(it) },
                            onProductClick = { viewModel.addToCart(it) },
                            onOpenScanner = { viewModel.openBarcodeScanner() }
                        )
                    }

                    // Sleek Mobile Cart Bottom Section
                    Surface(
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { if (cartItems.isNotEmpty()) showMobileCart = true }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "CART SUBTOTAL",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "$currency${String.format(Locale.US, "%.2f", cartSummary.totalAmount)}",
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.clickable { showMobileCart = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "${cartSummary.totalItemsCount} ${if (cartSummary.totalItemsCount == 1) "Item" else "Items"}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Icon(
                                            imageVector = Icons.Default.ExpandLess,
                                            contentDescription = "Expand",
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = { viewModel.openCheckout() },
                                enabled = cartItems.isNotEmpty(),
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("mobile_pay_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant
                                ),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
                            ) {
                                Text(
                                    text = "Charge Current Order",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Default.ArrowForward,
                                    contentDescription = "Charge",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                if (showMobileCart) {
                    ModalBottomSheet(
                        onDismissRequest = { showMobileCart = false }
                    ) {
                        CartPane(
                            cartItems = cartItems,
                            cartSummary = cartSummary,
                            selectedCustomer = selectedCustomer,
                            holdCartsCount = holdCarts.size,
                            currency = currency,
                            onUpdateQty = { id, v, q -> viewModel.updateQuantity(id, v, q) },
                            onRemoveItem = { id, v -> viewModel.removeItem(id, v) },
                            onClearCart = { viewModel.clearCart() },
                            onOpenCustomer = { viewModel.openCustomerDialog() },
                            onOpenHold = { viewModel.openHoldDialog() },
                            onRetrieveHold = { if (holdCarts.isNotEmpty()) viewModel.retrieveCart(holdCarts.first()) },
                            onCheckout = {
                                showMobileCart = false
                                viewModel.openCheckout()
                            }
                        )
                    }
                }
            }
        }
    }

    // Modals
    if (showCheckoutDialog) {
        CheckoutDialog(
            cartSummary = cartSummary,
            selectedCustomer = selectedCustomer,
            currency = currency,
            onDismiss = { viewModel.closeCheckout() },
            onConfirmPayment = { method, tendered, points, tip ->
                viewModel.processPayment(method, tendered, points, tip)
            }
        )
    }

    if (showReceiptDialog && lastSale != null && businessProfile != null) {
        ReceiptDialog(
            sale = lastSale!!,
            items = lastSaleItems,
            profile = businessProfile!!,
            printerManager = viewModel.printerManager,
            onDismiss = { viewModel.closeReceiptDialog() }
        )
    }

    if (showBarcodeScanner) {
        BarcodeScannerDialog(
            onBarcodeScanned = { viewModel.onBarcodeScanned(it) },
            onDismiss = { viewModel.closeBarcodeScanner() }
        )
    }

    if (showHoldDialog) {
        HoldCartDialog(
            onDismiss = { viewModel.closeHoldDialog() },
            onConfirmHold = { note -> viewModel.holdCart(note) }
        )
    }

    if (showCustomerDialog) {
        CustomerSelectorDialog(
            currentCustomer = selectedCustomer,
            onSelect = { viewModel.setCustomer(it) },
            onDismiss = { viewModel.closeCustomerDialog() }
        )
    }
}

@Composable
fun ProductCatalogPane(
    products: List<ProductEntity>,
    categories: List<CategoryEntity>,
    selectedCategory: String?,
    searchQuery: String,
    currency: String,
    onCategorySelect: (String?) -> Unit,
    onSearchChange: (String) -> Unit,
    onProductClick: (ProductEntity) -> Unit,
    onOpenScanner: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        // Search bar & Barcode button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search name, SKU, barcode...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("product_search_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedContainerColor = MaterialTheme.colorScheme.surface
                )
            )

            FilledTonalIconButton(
                onClick = onOpenScanner,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .size(52.dp)
                    .testTag("barcode_scanner_button")
            ) {
                Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan Barcode")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Category Horizontal Pills
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                val isAllSelected = selectedCategory == null
                Surface(
                    shape = CircleShape,
                    color = if (isAllSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    border = if (!isAllSelected) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
                    modifier = Modifier
                        .clickable { onCategorySelect(null) }
                        .testTag("category_chip_all")
                ) {
                    Text(
                        text = "All Products",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isAllSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isAllSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
            items(categories) { cat ->
                val isSelected = selectedCategory == cat.id
                Surface(
                    shape = CircleShape,
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    border = if (!isSelected) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
                    modifier = Modifier
                        .clickable { onCategorySelect(cat.id) }
                        .testTag("category_chip_${cat.id}")
                ) {
                    Text(
                        text = cat.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Product Grid
        if (products.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.SearchOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No products found",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Try adjusting your search query or category filter",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 145.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(products, key = { it.id }) { product ->
                    ProductCard(
                        product = product,
                        currency = currency,
                        onClick = { onProductClick(product) }
                    )
                }
            }
        }
    }
}

@Composable
fun ProductCard(
    product: ProductEntity,
    currency: String,
    onClick: () -> Unit
) {
    val isLowStock = product.stockQuantity <= product.minStockThreshold

    // Helper for category emoji icon
    val categoryEmoji = remember(product.categoryName) {
        val catLower = product.categoryName.lowercase()
        when {
            catLower.contains("coffee") || catLower.contains("latte") || catLower.contains("espresso") -> "☕"
            catLower.contains("tea") || catLower.contains("matcha") -> "🍵"
            catLower.contains("bakery") || catLower.contains("pastry") || catLower.contains("croissant") -> "🥐"
            catLower.contains("cake") || catLower.contains("dessert") -> "🍰"
            catLower.contains("drink") || catLower.contains("beverage") || catLower.contains("juice") -> "🥤"
            catLower.contains("food") || catLower.contains("snack") || catLower.contains("sandwich") -> "🥪"
            else -> "✨"
        }
    }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
            .testTag("product_card_${product.sku}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Sleek Preview Box with soft lavender background
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = categoryEmoji,
                    fontSize = 28.sp
                )

                if (isLowStock) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = PosWarningAmber.copy(alpha = 0.2f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                    ) {
                        Text(
                            text = "${product.stockQuantity} left",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = PosWarningAmber,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$currency${String.format(Locale.US, "%.2f", product.price)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun CartPane(
    cartItems: List<CartItem>,
    cartSummary: CartSummary,
    selectedCustomer: CustomerEntity?,
    holdCartsCount: Int,
    currency: String,
    onUpdateQty: (String, String?, Int) -> Unit,
    onRemoveItem: (String, String?) -> Unit,
    onClearCart: () -> Unit,
    onOpenCustomer: () -> Unit,
    onOpenHold: () -> Unit,
    onRetrieveHold: () -> Unit,
    onCheckout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp)
    ) {
        // Customer Selector Banner
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenCustomer() }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = selectedCustomer?.name ?: "Walk-in Customer",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (selectedCustomer != null) {
                            Text(
                                text = "Loyalty: ${selectedCustomer.loyaltyPoints} pts",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else {
                            Text(
                                text = "Tap to attach customer profile",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Select Customer",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Hold / Recall Top Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onOpenHold,
                enabled = cartItems.isNotEmpty(),
                shape = CircleShape,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.PauseCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Hold", style = MaterialTheme.typography.labelMedium)
            }

            if (holdCartsCount > 0) {
                FilledTonalButton(
                    onClick = onRetrieveHold,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Recall ($holdCartsCount)", style = MaterialTheme.typography.labelMedium)
                }
            }

            IconButton(
                onClick = onClearCart,
                enabled = cartItems.isNotEmpty()
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteSweep,
                    contentDescription = "Clear Cart",
                    tint = PosErrorRed
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
        Spacer(modifier = Modifier.height(6.dp))

        // Cart Line Items List
        if (cartItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.ShoppingCart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Cart is empty",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Tap items from catalog to build order",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(cartItems, key = { "${it.productId}_${it.selectedVariant}" }) { item ->
                    CartItemRow(
                        item = item,
                        currency = currency,
                        onIncrement = { onUpdateQty(item.productId, item.selectedVariant, item.quantity + 1) },
                        onDecrement = { onUpdateQty(item.productId, item.selectedVariant, item.quantity - 1) },
                        onDelete = { onRemoveItem(item.productId, item.selectedVariant) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
        Spacer(modifier = Modifier.height(8.dp))

        // Sleek Financial Summary breakdown
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Cart Subtotal (${cartSummary.totalItemsCount} items)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "$currency${String.format(Locale.US, "%.2f", cartSummary.subtotal)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (cartSummary.orderDiscountAmount > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Discount (${cartSummary.orderDiscountPercent.toInt()}%)", style = MaterialTheme.typography.bodyMedium, color = PosSuccessGreen)
                        Text("-$currency${String.format(Locale.US, "%.2f", cartSummary.orderDiscountAmount)}", style = MaterialTheme.typography.bodyMedium, color = PosSuccessGreen, fontWeight = FontWeight.Bold)
                    }
                }

                if (cartSummary.totalTax > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Estimated Tax", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$currency${String.format(Locale.US, "%.2f", cartSummary.totalTax)}", style = MaterialTheme.typography.bodyMedium)
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TOTAL DUE",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$currency${String.format(Locale.US, "%.2f", cartSummary.totalAmount)}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Sleek Pill Charge Order Button
        Button(
            onClick = onCheckout,
            enabled = cartItems.isNotEmpty(),
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("checkout_charge_button"),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
        ) {
            Text(
                text = "Charge Current Order",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Default.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun CartItemRow(
    item: CartItem,
    currency: String,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.productName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$currency${String.format(Locale.US, "%.2f", item.unitPrice)} each",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Quantity Stepper
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilledTonalIconButton(
                    onClick = onDecrement,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = if (item.quantity == 1) Icons.Default.Delete else Icons.Default.Remove,
                        contentDescription = "Decrease",
                        modifier = Modifier.size(14.dp),
                        tint = if (item.quantity == 1) PosErrorRed else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = "${item.quantity}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.widthIn(min = 20.dp),
                    textAlign = TextAlign.Center
                )

                FilledTonalIconButton(
                    onClick = onIncrement,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Increase",
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = "$currency${String.format(Locale.US, "%.2f", item.lineTotal)}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun HoldCartDialog(
    onDismiss: () -> Unit,
    onConfirmHold: (String) -> Unit
) {
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Hold Current Order") },
        text = {
            Column {
                Text("Place this cart on hold to serve another customer. You can retrieve it anytime.")
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note / Table / Customer Name (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirmHold(note) }) {
                Text("Hold Order")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun CustomerSelectorDialog(
    currentCustomer: CustomerEntity?,
    onSelect: (CustomerEntity?) -> Unit,
    onDismiss: () -> Unit
) {
    // Basic dialog to select Walk-in or clear customer
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Customer Profile") },
        text = {
            Column {
                Text("Attach a customer to earn loyalty points and track purchase history.")
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { onSelect(null) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Set as Walk-in Customer")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
