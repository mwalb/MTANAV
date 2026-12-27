package tz.mtanav.util

import tz.mtanav.model.AppLanguage
import tz.mtanav.model.BusinessProductDto
import tz.mtanav.model.ProductSpecDto

object ProductSpecsHelper {

    private data class SeedEnrichment(
        val displayTitle: String,
        val category: String,
        val condition: String,
        val imageUrl: String,
        val specs: List<ProductSpecDto>
    )

    private val genericTitles = setOf(
        "phones", "phone", "chargers", "charger", "laptops", "laptop",
        "spoon", "spoons", "rice", "shoes", "shoe", "furniture", "clothes"
    )

    private val enrichmentBySku = mapOf(
        "SPN-001-KAZ" to SeedEnrichment(
            displayTitle = "Stainless Steel Dining Spoon Set",
            category = "Household",
            condition = "New",
            imageUrl = "https://images.unsplash.com/photo-1584308666744-24d5c474f2ae?w=600",
            specs = listOf(
                ProductSpecDto("Material", "304 Stainless Steel"),
                ProductSpecDto("Finish", "Mirror Polish"),
                ProductSpecDto("Grade", "Heavy Gauge")
            )
        ),
        "SPN-001" to SeedEnrichment(
            displayTitle = "Stainless Steel Dining Spoon Set",
            category = "Household",
            condition = "New",
            imageUrl = "https://images.unsplash.com/photo-1584308666744-24d5c474f2ae?w=600",
            specs = listOf(
                ProductSpecDto("Material", "304 Stainless Steel"),
                ProductSpecDto("Finish", "Mirror Polish"),
                ProductSpecDto("Grade", "Heavy Gauge")
            )
        ),
        "RICE-001-KYE" to SeedEnrichment(
            displayTitle = "Kyela Super Aromatic Rice (Grade 1)",
            category = "Groceries",
            condition = "Fresh Harvest",
            imageUrl = "https://images.unsplash.com/photo-1586201375761-83865001e31c?w=600",
            specs = listOf(
                ProductSpecDto("Origin", "Kyela, Mbeya"),
                ProductSpecDto("Grade", "Super Grade 1"),
                ProductSpecDto("Packaging", "1kg – 50kg")
            )
        ),
        "PHN-S24-ULT" to SeedEnrichment(
            displayTitle = "Samsung Galaxy S24 Ultra 5G",
            category = "Phones",
            condition = "New",
            imageUrl = "https://images.unsplash.com/photo-1610945265064-0e34e5519bbf?w=600",
            specs = listOf(
                ProductSpecDto("Storage", "256GB"),
                ProductSpecDto("RAM", "12GB RAM"),
                ProductSpecDto("Display", "6.8\" AMOLED"),
                ProductSpecDto("Warranty", "1 Year Official")
            )
        ),
        "CHG-PD-65W" to SeedEnrichment(
            displayTitle = "Anker 65W USB-C PD Fast Charger",
            category = "Accessories",
            condition = "New",
            imageUrl = "https://images.unsplash.com/photo-1583863788434-e58a36330cf0?w=600",
            specs = listOf(
                ProductSpecDto("Output", "65W USB-C PD"),
                ProductSpecDto("Technology", "GaN II Fast Charge"),
                ProductSpecDto("Warranty", "6 Months")
            )
        ),
        "CHG-100" to SeedEnrichment(
            displayTitle = "Anker 65W USB-C PD Fast Charger",
            category = "Accessories",
            condition = "New",
            imageUrl = "https://images.unsplash.com/photo-1583863788434-e58a36330cf0?w=600",
            specs = listOf(
                ProductSpecDto("Output", "65W USB-C PD"),
                ProductSpecDto("Cable", "Braided USB-C"),
                ProductSpecDto("Warranty", "6 Months")
            )
        ),
        "LTP-MAC-M3" to SeedEnrichment(
            displayTitle = "HP EliteBook 840 G6",
            category = "Laptops",
            condition = "Used",
            imageUrl = "https://images.unsplash.com/photo-1496181133206-80ce9b88a853?w=600",
            specs = listOf(
                ProductSpecDto("Storage", "512GB SSD"),
                ProductSpecDto("RAM", "16GB RAM"),
                ProductSpecDto("Processor", "Core i7"),
                ProductSpecDto("Warranty", "6 Months")
            )
        ),
        "SPN-002-PREM" to SeedEnrichment(
            displayTitle = "Premium Hotel Stainless Spoon Set",
            category = "Household",
            condition = "New",
            imageUrl = "https://images.unsplash.com/photo-1584308666744-24d5c474f2ae?w=600",
            specs = listOf(
                ProductSpecDto("Material", "18/10 Stainless"),
                ProductSpecDto("Pack", "Retail & Bulk"),
                ProductSpecDto("Condition", "Original")
            )
        ),
        "FUR-OFF-CHR" to SeedEnrichment(
            displayTitle = "Ergonomic Mesh Executive Office Chair",
            category = "Furniture",
            condition = "New",
            imageUrl = "https://images.unsplash.com/photo-1505843490538-5133c6c7d0e1?w=600",
            specs = listOf(
                ProductSpecDto("Material", "Breathable Mesh"),
                ProductSpecDto("Max Load", "130 kg"),
                ProductSpecDto("Adjustment", "Lumbar & Height")
            )
        ),
        "CHG-USB-C" to SeedEnrichment(
            displayTitle = "25W Super Fast Type-C Wall Charger",
            category = "Accessories",
            condition = "New",
            imageUrl = "https://images.unsplash.com/photo-1583863788434-e58a36330cf0?w=600",
            specs = listOf(
                ProductSpecDto("Output", "25W PD PPS"),
                ProductSpecDto("Cable", "USB-C to USB-C"),
                ProductSpecDto("Condition", "Original")
            )
        ),
        "SHS-LTH-01" to SeedEnrichment(
            displayTitle = "Men's Genuine Leather Oxford Shoes",
            category = "Shoes",
            condition = "New",
            imageUrl = "https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=600",
            specs = listOf(
                ProductSpecDto("Size", "Size 40–44"),
                ProductSpecDto("Material", "Original Leather"),
                ProductSpecDto("Color", "Black / Brown")
            )
        ),
        "SHO-550" to SeedEnrichment(
            displayTitle = "Men's Genuine Leather Oxford Shoes",
            category = "Shoes",
            condition = "New",
            imageUrl = "https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=600",
            specs = listOf(
                ProductSpecDto("Size", "Size 40–44"),
                ProductSpecDto("Material", "Original Leather"),
                ProductSpecDto("Color", "Black / Brown")
            )
        ),
        "SHS-SNK-02" to SeedEnrichment(
            displayTitle = "Classic Everyday Comfort Sneakers",
            category = "Shoes",
            condition = "New",
            imageUrl = "https://images.unsplash.com/photo-1549298916-b41d501d3772?w=600",
            specs = listOf(
                ProductSpecDto("Size", "Size 39–45"),
                ProductSpecDto("Material", "Breathable Knit"),
                ProductSpecDto("Sole", "Anti-Slip Rubber")
            )
        )
    )

    private val enrichmentByBaseName = mapOf(
        "phones" to enrichmentBySku["PHN-S24-ULT"]!!,
        "laptops" to enrichmentBySku["LTP-MAC-M3"]!!,
        "chargers" to enrichmentBySku["CHG-PD-65W"]!!,
        "spoon" to enrichmentBySku["SPN-001-KAZ"]!!,
        "rice" to enrichmentBySku["RICE-001-KYE"]!!,
        "shoes" to enrichmentBySku["SHS-LTH-01"]!!,
        "furniture" to enrichmentBySku["FUR-OFF-CHR"]!!
    )

    fun enrichProductForDisplay(product: BusinessProductDto): BusinessProductDto {
        val normTitle = product.productName.trim().lowercase()
        val skuKey = product.sku?.trim()?.uppercase()
        val seed = skuKey?.let { enrichmentBySku[it] }
            ?: if (normTitle in genericTitles) enrichmentByBaseName[normTitle] else null

        if (seed == null) {
            return product
        }

        val resolvedTitle = if (normTitle in genericTitles || product.productName.isBlank()) {
            seed.displayTitle
        } else {
            product.productName
        }
        val resolvedCategory = product.category?.takeIf { it.isNotBlank() } ?: seed.category
        val resolvedCondition = product.condition?.takeIf { it.isNotBlank() } ?: seed.condition
        val resolvedImage = product.imageUrl?.takeIf { it.isNotBlank() }
            ?: product.imageUrls.firstOrNull { it.isNotBlank() }
            ?: seed.imageUrl
        val resolvedSpecs = if (product.specs.isNotEmpty()) product.specs else seed.specs

        return product.copy(
            productName = resolvedTitle,
            category = resolvedCategory,
            condition = resolvedCondition,
            imageUrl = resolvedImage,
            imageUrls = if (product.imageUrls.isNotEmpty()) product.imageUrls else listOf(resolvedImage),
            specs = resolvedSpecs
        )
    }

    fun cardSpecChips(product: BusinessProductDto, maxChips: Int = 3): List<String> {
        val enriched = enrichProductForDisplay(product)
        val rawChips = mutableListOf<String>()
        enriched.specs.forEach { spec ->
            val v = spec.value.trim()
            if (v.isNotBlank() && v.length <= 22 && rawChips.none { it.equals(v, ignoreCase = true) }) {
                rawChips.add(v)
            }
        }
        if (rawChips.isEmpty()) {
            enriched.condition?.trim()?.takeIf { it.isNotBlank() }?.let { rawChips.add(it) }
            enriched.category?.trim()?.takeIf { it.isNotBlank() }?.let { rawChips.add(it) }
        }
        return rawChips.take(maxChips)
    }

    fun fullSpecRows(product: BusinessProductDto, language: AppLanguage): List<ProductSpecDto> {
        val enriched = enrichProductForDisplay(product)
        val rows = mutableListOf<ProductSpecDto>()
        val seenKeys = mutableSetOf<String>()

        enriched.condition?.trim()?.takeIf { it.isNotBlank() }?.let { cond ->
            val condKey = if (language == AppLanguage.SW) "Hali" else "Condition"
            rows.add(ProductSpecDto(condKey, cond))
            seenKeys.add("condition")
            seenKeys.add("hali")
        }

        enriched.specs.forEach { spec ->
            val k = spec.key.trim()
            val v = spec.value.trim()
            if (k.isNotBlank() && v.isNotBlank() && seenKeys.add(k.lowercase())) {
                rows.add(ProductSpecDto(k, v))
            }
        }

        enriched.category?.trim()?.takeIf { it.isNotBlank() }?.let { cat ->
            val catKey = if (language == AppLanguage.SW) "Kundi" else "Category"
            if (seenKeys.add("category") && seenKeys.add("kundi")) {
                rows.add(ProductSpecDto(catKey, cat))
            }
        }

        return rows
    }

    fun deriveShopCategoryLabel(product: BusinessProductDto): String {
        val enriched = enrichProductForDisplay(product)
        val raw = enriched.subcategory?.takeIf { it.isNotBlank() }
            ?: enriched.category?.takeIf { it.isNotBlank() }
            ?: ""
        val lower = raw.lowercase()
        val nameLower = enriched.productName.lowercase()
        return when {
            lower.contains("laptop") || nameLower.contains("laptop") || nameLower.contains("elitebook") || nameLower.contains("macbook") -> "Laptops"
            lower.contains("phone") || lower.contains("smartphone") || nameLower.contains("galaxy") || nameLower.contains("iphone") -> "Phones"
            lower.contains("accessor") || lower.contains("charger") || nameLower.contains("charger") || nameLower.contains("cable") || nameLower.contains("earphone") -> "Accessories"
            lower.contains("shoe") || nameLower.contains("shoe") || nameLower.contains("sneaker") || nameLower.contains("oxford") -> "Shoes"
            lower.contains("fashion") || lower.contains("apparel") || lower.contains("cloth") -> "Fashion"
            lower.contains("furniture") || nameLower.contains("chair") || nameLower.contains("table") -> "Furniture"
            lower.contains("grocer") || lower.contains("food") || nameLower.contains("rice") -> "Groceries"
            lower.contains("house") || lower.contains("kitchen") || nameLower.contains("spoon") -> "Household"
            lower.contains("hardware") || lower.contains("tool") -> "Hardware"
            lower.contains("electronic") -> "Electronics"
            raw.isNotBlank() -> raw.substringBefore("&").trim().ifBlank { raw }
            else -> "General"
        }
    }
}
