package tz.mtanav.model

import kotlinx.serialization.Serializable

@Serializable
data class CategoryTaxonomy(
    val mainCategory: String,
    val icon: String,
    val subcategories: List<String>
)

object MtanavTaxonomy {
    val ProductCategories: List<CategoryTaxonomy> = listOf(
        CategoryTaxonomy(
            mainCategory = "Cereals & Foodstuffs",
            icon = "🍚",
            subcategories = listOf("Rice", "Wheat", "Corn / Maize", "Beans & Pulses", "Spices", "Spoon & Kitchenware", "Groceries")
        ),
        CategoryTaxonomy(
            mainCategory = "Electronics & Gadgets",
            icon = "📱",
            subcategories = listOf("Phones", "Chargers", "Laptops & Computers", "Tablets", "Audio & Speakers", "TV & Home Entertainment", "Accessories")
        ),
        CategoryTaxonomy(
            mainCategory = "Clothing & Fashion",
            icon = "👟",
            subcategories = listOf("Shoes", "Men's Wear", "Women's Wear", "Children's Wear", "Bags & Leather", "Watches & Jewelry")
        ),
        CategoryTaxonomy(
            mainCategory = "Home & Household",
            icon = "🏠",
            subcategories = listOf("Cookware & Utensils", "Furniture", "Bedding & Linens", "Lighting", "Cleaning Supplies", "Appliances")
        ),
        CategoryTaxonomy(
            mainCategory = "Automotive & Spare Parts",
            icon = "🚗",
            subcategories = listOf("Engine Parts", "Tires & Wheels", "Batteries", "Fluids & Oils", "Body Parts", "Motorbike Parts")
        ),
        CategoryTaxonomy(
            mainCategory = "General Hardware & Tools",
            icon = "🔨",
            subcategories = listOf("Construction Tools", "Electrical Supplies", "Plumbing Supplies", "Paints & Coatings", "Hand Tools")
        )
    )

    val ServiceCategories: List<CategoryTaxonomy> = listOf(
        CategoryTaxonomy(
            mainCategory = "Auto Maintenance & Care",
            icon = "⚙️",
            subcategories = listOf("Mechanic & Engine Repair", "Car Wash & Detailing", "Tire Alignment & Vulcanizing", "Oil Change & Inspection")
        ),
        CategoryTaxonomy(
            mainCategory = "Delivery & Logistics",
            icon = "🛵",
            subcategories = listOf("Bodaboda Express", "Bajaji Cargo", "Truck & Hauling", "Relocation & Moving")
        ),
        CategoryTaxonomy(
            mainCategory = "Home & Repair Services",
            icon = "🔧",
            subcategories = listOf("Plumbing", "Electrical Repairs", "House Cleaning", "Painting & Decorating", "Carpentry & Joinery")
        ),
        CategoryTaxonomy(
            mainCategory = "Beauty & Personal Care",
            icon = "✂️",
            subcategories = listOf("Salon & Hair Styling", "Barbershop", "Spa & Massage", "Nail & Skincare")
        ),
        CategoryTaxonomy(
            mainCategory = "Professional & Business",
            icon = "💼",
            subcategories = listOf("IT Support & Computer Repairs", "Accounting & Audit", "Legal Consulting", "Printing & Graphic Design")
        )
    )

    fun getAllProductSubcategories(): List<String> = ProductCategories.flatMap { it.subcategories }
    fun getAllServiceSubcategories(): List<String> = ServiceCategories.flatMap { it.subcategories }
}
