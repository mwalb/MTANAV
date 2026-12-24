package tz.mtanav.model

import kotlinx.serialization.Serializable

@Serializable
data class CategoryTaxonomy(
    val mainCategory: String,
    val icon: String,
    val subcategories: List<String>
)

@Serializable
data class BroadCategory(
    val id: String,
    val nameEn: String,
    val nameSw: String,
    val icon: String,
    val keywords: List<String>,
    val isService: Boolean = false
) {
    fun label(lang: AppLanguage = MtanavLocale.current): String =
        if (lang == AppLanguage.SW) nameSw else nameEn
}

object MtanavTaxonomy {
    val BroadProductCategories: List<BroadCategory> = listOf(
        BroadCategory(
            id = "electronics",
            nameEn = "Electronics",
            nameSw = "Elektroniki",
            icon = "💻",
            keywords = listOf("laptop", "computer", "tv", "television", "speaker", "radio", "tablet", "headphone", "camera", "cable", "electronic", "charger")
        ),
        BroadCategory(
            id = "phones",
            nameEn = "Phones",
            nameSw = "Simu",
            icon = "📱",
            keywords = listOf("phone", "simu", "smartphone", "charger", "earphone", "iphone", "samsung", "tecno", "infinix")
        ),
        BroadCategory(
            id = "fashion",
            nameEn = "Fashion",
            nameSw = "Mavazi",
            icon = "👕",
            keywords = listOf("shoe", "viatu", "cloth", "nguo", "shirt", "dress", "trouser", "jeans", "bag", "watch", "jewelry", "fashion")
        ),
        BroadCategory(
            id = "home",
            nameEn = "Home & Kitchen",
            nameSw = "Nyumbani",
            icon = "🍳",
            keywords = listOf("spoon", "kijiko", "pan", "pot", "sufuria", "cookware", "furniture", "bed", "sofa", "utensil", "plate", "kitchen", "bedding")
        ),
        BroadCategory(
            id = "food",
            nameEn = "Food & Groceries",
            nameSw = "Chakula",
            icon = "🛒",
            keywords = listOf("rice", "mchele", "maize", "unga", "flour", "bean", "maharage", "sugar", "sukari", "oil", "spice", "grocery", "groceries", "tea", "food")
        ),
        BroadCategory(
            id = "beauty",
            nameEn = "Beauty",
            nameSw = "Urembo",
            icon = "💄",
            keywords = listOf("cosmetic", "makeup", "lotion", "perfume", "hair", "wig", "soap", "skincare", "beauty", "salon")
        ),
        BroadCategory(
            id = "hardware",
            nameEn = "Hardware",
            nameSw = "Ujenzi",
            icon = "🔨",
            keywords = listOf("cement", "paint", "nail", "tool", "pipe", "plumbing", "electrical", "wire", "hammer", "hardware", "bati")
        ),
        BroadCategory(
            id = "auto",
            nameEn = "Auto Parts",
            nameSw = "Magari",
            icon = "🚗",
            keywords = listOf("spare", "tyre", "tire", "engine", "battery", "motor", "car", "bodaboda", "brake", "filter", "garage")
        )
    )

    val BroadServiceCategories: List<BroadCategory> = listOf(
        BroadCategory(
            id = "financial",
            nameEn = "Financial",
            nameSw = "Fedha & Wakala",
            icon = "🏦",
            keywords = listOf("financial", "banking", "bank", "wakala", "mpesa", "m-pesa", "tigopesa", "airtel", "money", "microfinance", "insurance", "accounting"),
            isService = true
        ),
        BroadCategory(
            id = "garage",
            nameEn = "Garage",
            nameSw = "Gereji",
            icon = "🔧",
            keywords = listOf("mechanic", "garage", "car wash", "tire", "vulcanizing", "oil change", "auto"),
            isService = true
        ),
        BroadCategory(
            id = "salon",
            nameEn = "Salon & Barber",
            nameSw = "Saluni",
            icon = "💇",
            keywords = listOf("salon", "barber", "hair", "spa", "massage", "nail"),
            isService = true
        ),
        BroadCategory(
            id = "repair",
            nameEn = "Phone & PC Repair",
            nameSw = "Fundi Simu",
            icon = "📲",
            keywords = listOf("phone repair", "computer repair", "laptop repair", "it support", "repair"),
            isService = true
        ),
        BroadCategory(
            id = "delivery",
            nameEn = "Delivery",
            nameSw = "Usafirishaji",
            icon = "🛵",
            keywords = listOf("delivery", "bodaboda", "bajaji", "cargo", "moving", "truck"),
            isService = true
        ),
        BroadCategory(
            id = "homelaundry",
            nameEn = "Home & Laundry",
            nameSw = "Mafundi",
            icon = "🛠️",
            keywords = listOf("washing", "laundry", "tailoring", "plumbing", "plumber", "electrician", "cleaning", "painting", "carpenter", "carpentry"),
            isService = true
        ),
        BroadCategory(
            id = "printing",
            nameEn = "Printing",
            nameSw = "Uchapishaji",
            icon = "🖨️",
            keywords = listOf("printing", "graphic", "design", "copy", "photocopy", "scanning"),
            isService = true
        ),
        BroadCategory(
            id = "health",
            nameEn = "Health",
            nameSw = "Afya",
            icon = "🏥",
            keywords = listOf("medical", "health", "clinic", "pharmacy", "hospital"),
            isService = true
        )
    )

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
