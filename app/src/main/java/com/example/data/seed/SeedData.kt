package com.example.data.seed

import com.example.data.local.db.AppDatabase
import com.example.data.local.entity.*
import com.example.data.model.UserRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object SeedData {
    suspend fun populateInitialDataIfEmpty(db: AppDatabase) {
        withContext(Dispatchers.IO) {
            val count = db.productDao().getProductCount()
            if (count > 0) return@withContext

            // 1. Categories
            val catBeverages = CategoryEntity("cat_bev", "Beverages & Coffee", "#2563EB", "coffee", 1)
            val catBakery = CategoryEntity("cat_bake", "Bakery & Pastries", "#D97706", "cake", 2)
            val catFood = CategoryEntity("cat_food", "Fresh Food & Snacks", "#059669", "restaurant", 3)
            val catRetail = CategoryEntity("cat_ret", "Retail Goods", "#7C3AED", "storefront", 4)
            val catMerch = CategoryEntity("cat_merch", "Accessories & Gear", "#DC2626", "devices", 5)

            db.categoryDao().insertCategories(listOf(catBeverages, catBakery, catFood, catRetail, catMerch))

            // 2. Tax Rates
            val standardTax = TaxRateEntity("tax_std", "Standard VAT / Sales Tax", 8.0, isDefault = true, isEnabled = true)
            val reducedTax = TaxRateEntity("tax_red", "Prepared Food Tax", 5.0, isDefault = false, isEnabled = true)
            val zeroTax = TaxRateEntity("tax_zero", "Zero Tax / Essential Goods", 0.0, isDefault = false, isEnabled = true)

            db.taxRateDao().insertTaxRates(listOf(standardTax, reducedTax, zeroTax))

            // 3. Products
            val products = listOf(
                ProductEntity(
                    id = "prod_01",
                    name = "Caramel Macchiato (Large)",
                    sku = "BEV-001",
                    barcode = "012345678901",
                    price = 5.50,
                    costPrice = 1.80,
                    categoryId = catBeverages.id,
                    categoryName = catBeverages.name,
                    taxRate = 0.08,
                    stockQuantity = 85,
                    minStockThreshold = 15
                ),
                ProductEntity(
                    id = "prod_02",
                    name = "Iced Vanilla Latte",
                    sku = "BEV-002",
                    barcode = "012345678902",
                    price = 4.95,
                    costPrice = 1.60,
                    categoryId = catBeverages.id,
                    categoryName = catBeverages.name,
                    taxRate = 0.08,
                    stockQuantity = 60,
                    minStockThreshold = 10
                ),
                ProductEntity(
                    id = "prod_03",
                    name = "Artisan Sourdough Croissant",
                    sku = "BAK-001",
                    barcode = "012345678903",
                    price = 3.75,
                    costPrice = 1.20,
                    categoryId = catBakery.id,
                    categoryName = catBakery.name,
                    taxRate = 0.05,
                    stockQuantity = 24,
                    minStockThreshold = 8
                ),
                ProductEntity(
                    id = "prod_04",
                    name = "Belgian Dark Chocolate Muffin",
                    sku = "BAK-002",
                    barcode = "012345678904",
                    price = 4.25,
                    costPrice = 1.45,
                    categoryId = catBakery.id,
                    categoryName = catBakery.name,
                    taxRate = 0.05,
                    stockQuantity = 4, // Low stock demo!
                    minStockThreshold = 6
                ),
                ProductEntity(
                    id = "prod_05",
                    name = "Avocado Toast with Poached Egg",
                    sku = "FOD-001",
                    barcode = "012345678905",
                    price = 9.50,
                    costPrice = 3.20,
                    categoryId = catFood.id,
                    categoryName = catFood.name,
                    taxRate = 0.08,
                    stockQuantity = 40,
                    minStockThreshold = 10
                ),
                ProductEntity(
                    id = "prod_06",
                    name = "Smoked Salmon Bagel Sandwich",
                    sku = "FOD-002",
                    barcode = "012345678906",
                    price = 11.25,
                    costPrice = 4.10,
                    categoryId = catFood.id,
                    categoryName = catFood.name,
                    taxRate = 0.08,
                    stockQuantity = 18,
                    minStockThreshold = 5
                ),
                ProductEntity(
                    id = "prod_07",
                    name = "Stainless Thermal Tumbler (500ml)",
                    sku = "RET-001",
                    barcode = "012345678907",
                    price = 24.99,
                    costPrice = 9.50,
                    categoryId = catRetail.id,
                    categoryName = catRetail.name,
                    taxRate = 0.08,
                    stockQuantity = 32,
                    minStockThreshold = 5
                ),
                ProductEntity(
                    id = "prod_08",
                    name = "Single Origin Coffee Beans (250g)",
                    sku = "RET-002",
                    barcode = "012345678908",
                    price = 16.00,
                    costPrice = 7.00,
                    categoryId = catRetail.id,
                    categoryName = catRetail.name,
                    taxRate = 0.0,
                    stockQuantity = 2, // Low stock demo!
                    minStockThreshold = 5
                ),
                ProductEntity(
                    id = "prod_09",
                    name = "Eco-Canvas Tote Bag",
                    sku = "MER-001",
                    barcode = "012345678909",
                    price = 14.50,
                    costPrice = 4.20,
                    categoryId = catMerch.id,
                    categoryName = catMerch.name,
                    taxRate = 0.08,
                    stockQuantity = 50,
                    minStockThreshold = 10
                )
            )

            db.productDao().insertProducts(products)

            // 4. Seed Customers
            val customers = listOf(
                CustomerEntity(
                    id = "cust_01",
                    name = "Sophia Martinez",
                    phone = "+1 (555) 234-8901",
                    email = "sophia.m@example.com",
                    address = "742 Evergreen Terrace",
                    notes = "Prefers oat milk in coffee",
                    loyaltyPoints = 145,
                    totalSpent = 145.50
                ),
                CustomerEntity(
                    id = "cust_02",
                    name = "David Chen",
                    phone = "+1 (555) 876-5432",
                    email = "david.chen@example.com",
                    address = "120 Market St, Apt 4B",
                    notes = "VIP Corporate Client",
                    loyaltyPoints = 380,
                    totalSpent = 420.00
                ),
                CustomerEntity(
                    id = "cust_03",
                    name = "Emma Watson",
                    phone = "+1 (555) 345-6789",
                    email = "emma.w@example.com",
                    address = "55 Baker Street",
                    notes = "Bakery loyalty club",
                    loyaltyPoints = 85,
                    totalSpent = 85.00
                )
            )
            db.customerDao().insertCustomers(customers)

            // 5. Seed Users / Staff
            val users = listOf(
                UserEntity(
                    id = "user_admin",
                    name = "Alexander Wright (Admin)",
                    email = "admin@apexstore.com",
                    role = UserRole.ADMIN,
                    pinCode = "1234",
                    isActive = true
                ),
                UserEntity(
                    id = "user_mgr",
                    name = "Elena Rostova (Manager)",
                    email = "manager@apexstore.com",
                    role = UserRole.MANAGER,
                    pinCode = "5678",
                    isActive = true
                ),
                UserEntity(
                    id = "user_cashier",
                    name = "Jordan Miller (Cashier)",
                    email = "jordan@apexstore.com",
                    role = UserRole.CASHIER,
                    pinCode = "0000",
                    isActive = true
                )
            )
            db.userDao().insertUsers(users)

            // 6. Business Profile
            val profile = BusinessProfileEntity(
                id = "default_profile",
                businessName = "Apex Modern POS",
                address = "740 Market St, San Francisco, CA",
                phone = "+1 (415) 880-9200",
                email = "contact@apexpos.com",
                taxId = "US-CA-9928174",
                currencySymbol = "$",
                receiptHeader = "Thank you for shopping with Apex!",
                receiptFooter = "Return policy: 14 days with original receipt.\nVisit apexpos.com",
                autoCutPaper = true,
                paperSizeMm = 80,
                cashDrawerKick = true
            )
            db.businessProfileDao().saveProfile(profile)
        }
    }
}
