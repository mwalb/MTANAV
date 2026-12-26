package tz.mtanav.model

import kotlinx.serialization.Serializable

@Serializable
data class CategoryTaxonomy(
    val mainCategory: String,
    val icon: String,
    val subcategories: List<String>
)

@Serializable
data class SubCategory(
    val id: String,
    val nameEn: String,
    val nameSw: String,
    val keywords: List<String> = emptyList()
) {
    fun label(lang: AppLanguage = MtanavLocale.current): String =
        if (lang == AppLanguage.SW) nameSw else nameEn
}

@Serializable
data class BroadCategory(
    val id: String,
    val nameEn: String,
    val nameSw: String,
    val icon: String,
    val keywords: List<String>,
    val isService: Boolean = false,
    val subcategories: List<SubCategory> = emptyList()
) {
    fun label(lang: AppLanguage = MtanavLocale.current): String =
        if (lang == AppLanguage.SW) nameSw else nameEn
}

object MtanavTaxonomy {
    val BroadProductCategories: List<BroadCategory> = listOf(
        BroadCategory(
            id = "phones",
            nameEn = "Phones & Accessories",
            nameSw = "Simu & Vifaa",
            icon = "phones",
            keywords = listOf("phone", "simu", "smartphone", "charger", "chaja", "earphone", "iphone", "samsung", "tecno", "infinix", "powerbank", "case"),
            subcategories = listOf(
                SubCategory("smartphones", "Smartphones", "Simu Janja", listOf("phone", "smartphone", "iphone", "samsung", "tecno", "infinix")),
                SubCategory("chargers", "Chargers & Cables", "Chaja & Waya", listOf("charger", "chaja", "cable", "type-c")),
                SubCategory("earphones", "Earphones", "Hedifoni", listOf("earphone", "airpods", "earbud", "headset")),
                SubCategory("cases", "Cases & Glass", "Kava & Kioo", listOf("case", "cover", "screen protector", "glass")),
                SubCategory("powerbanks", "Power Banks", "Power Bank", listOf("powerbank", "battery"))
            )
        ),
        BroadCategory(
            id = "electronics",
            nameEn = "Electronics",
            nameSw = "Elektroniki",
            icon = "electronics",
            keywords = listOf("laptop", "computer", "kompyuta", "tv", "television", "speaker", "radio", "tablet", "headphone", "camera", "electronic", "fridge"),
            subcategories = listOf(
                SubCategory("laptops", "Laptops", "Laptop", listOf("laptop", "macbook", "notebook", "computer")),
                SubCategory("tv", "TV & Audio", "TV & Spika", listOf("tv", "television", "speaker", "radio", "subwoofer")),
                SubCategory("appliances", "Home Appliances", "Vifaa vya Umeme", listOf("fridge", "microwave", "kettle", "iron", "fan")),
                SubCategory("tablets", "Tablets", "Tableti", listOf("tablet", "ipad")),
                SubCategory("cameras", "Cameras & Wi-Fi", "Kamera & Wi-Fi", listOf("camera", "router", "wifi"))
            )
        ),
        BroadCategory(
            id = "fashion",
            nameEn = "Fashion & Shoes",
            nameSw = "Mavazi & Viatu",
            icon = "fashion",
            keywords = listOf("shoe", "viatu", "cloth", "nguo", "shirt", "dress", "trouser", "jeans", "bag", "watch", "jewelry", "fashion", "sneaker"),
            subcategories = listOf(
                SubCategory("shoes", "Shoes", "Viatu", listOf("shoe", "viatu", "sneaker", "boot", "sandal")),
                SubCategory("men", "Men's Wear", "Za Kiume", listOf("shirt", "trouser", "jeans", "suit", "men")),
                SubCategory("women", "Women's Wear", "Za Kike", listOf("dress", "gauni", "skirt", "blouse", "women")),
                SubCategory("kids", "Kids' Wear", "Za Watoto", listOf("kid", "child", "baby", "mtoto")),
                SubCategory("bags", "Bags & Watches", "Mikoba & Saa", listOf("bag", "mkoba", "watch", "saa", "belt"))
            )
        ),
        BroadCategory(
            id = "home",
            nameEn = "Home & Kitchen",
            nameSw = "Nyumbani & Jikoni",
            icon = "home",
            keywords = listOf("spoon", "kijiko", "pan", "pot", "sufuria", "cookware", "utensil", "plate", "sahani", "kitchen", "bedding", "shuka", "blender"),
            subcategories = listOf(
                SubCategory("cookware", "Cookware", "Sufuria & Vyombo", listOf("sufuria", "pan", "pot", "cookware")),
                SubCategory("utensils", "Plates & Spoons", "Sahani & Vijiko", listOf("spoon", "kijiko", "plate", "sahani", "cup")),
                SubCategory("bedding", "Bedding", "Mashuka", listOf("bedding", "shuka", "blanket", "pillow")),
                SubCategory("storage", "Storage & Buckets", "Ndoo & Vyombo", listOf("bucket", "container", "flask")),
                SubCategory("cleaning", "Cleaning", "Usafi", listOf("mop", "broom", "detergent", "soap"))
            )
        ),
        BroadCategory(
            id = "furniture",
            nameEn = "Furniture",
            nameSw = "Samani",
            icon = "furniture",
            keywords = listOf("furniture", "samani", "bed", "kitanda", "sofa", "chair", "kiti", "table", "meza", "wardrobe", "kabati", "mattress", "godoro"),
            subcategories = listOf(
                SubCategory("sofas", "Sofas", "Makochi", listOf("sofa", "couch")),
                SubCategory("beds", "Beds", "Vitanda", listOf("bed", "kitanda")),
                SubCategory("mattresses", "Mattresses", "Magodoro", listOf("mattress", "godoro")),
                SubCategory("chairs", "Chairs & Desks", "Viti & Meza", listOf("chair", "kiti", "table", "meza", "desk")),
                SubCategory("wardrobes", "Wardrobes", "Makabati", listOf("wardrobe", "kabati", "shelf"))
            )
        ),
        BroadCategory(
            id = "food",
            nameEn = "Food & Groceries",
            nameSw = "Chakula & Vyakula",
            icon = "food",
            keywords = listOf("rice", "mchele", "maize", "unga", "flour", "bean", "maharage", "sugar", "sukari", "oil", "mafuta", "spice", "grocery", "groceries", "tea", "food"),
            subcategories = listOf(
                SubCategory("rice", "Rice & Grains", "Mchele & Nafaka", listOf("rice", "mchele", "maize", "maharage", "bean")),
                SubCategory("flour", "Flour & Sugar", "Unga & Sukari", listOf("unga", "flour", "sugar", "sukari")),
                SubCategory("oils", "Cooking Oil", "Mafuta ya Kupikia", listOf("oil", "mafuta")),
                SubCategory("spices", "Spices & Tea", "Viungo & Chai", listOf("spice", "viungo", "tea", "chai", "coffee")),
                SubCategory("snacks", "Drinks & Snacks", "Vinywaji & Vitafunwa", listOf("juice", "soda", "water", "snack", "bread"))
            )
        ),
        BroadCategory(
            id = "beauty",
            nameEn = "Beauty & Cosmetics",
            nameSw = "Urembo & Vipodozi",
            icon = "beauty",
            keywords = listOf("cosmetic", "vipodozi", "makeup", "lotion", "perfume", "manukato", "hair", "wig", "soap", "skincare", "beauty"),
            subcategories = listOf(
                SubCategory("skincare", "Skincare & Lotion", "Losheni & Ngozi", listOf("lotion", "cream", "skincare", "soap")),
                SubCategory("perfume", "Perfumes", "Manukato", listOf("perfume", "manukato", "spray", "deodorant")),
                SubCategory("hair", "Hair & Wigs", "Nywele & Wigi", listOf("hair", "wig", "braid", "shampoo")),
                SubCategory("makeup", "Makeup", "Vipodozi", listOf("makeup", "lipstick", "powder")),
                SubCategory("mens", "Men's Grooming", "Za Kiume", listOf("beard", "razor", "aftershave"))
            )
        ),
        BroadCategory(
            id = "hardware",
            nameEn = "Hardware & Building",
            nameSw = "Ujenzi & Vifaa",
            icon = "hardware",
            keywords = listOf("cement", "saruji", "paint", "rangi", "nail", "msumari", "tool", "pipe", "bomba", "electrical", "wire", "hammer", "hardware", "bati", "timber"),
            subcategories = listOf(
                SubCategory("cement", "Cement & Timber", "Saruji & Mbao", listOf("cement", "saruji", "timber", "mbao", "bati")),
                SubCategory("paint", "Paint", "Rangi", listOf("paint", "rangi", "brush")),
                SubCategory("electrical", "Electrical", "Vifaa vya Umeme", listOf("wire", "socket", "bulb", "switch", "electrical")),
                SubCategory("plumbing", "Plumbing", "Vifaa vya Bomba", listOf("pipe", "bomba", "tap", "sink", "plumbing")),
                SubCategory("tools", "Hand Tools", "Zana", listOf("hammer", "drill", "nail", "tool", "wrench"))
            )
        ),
        BroadCategory(
            id = "auto",
            nameEn = "Auto Parts",
            nameSw = "Spea za Magari",
            icon = "auto",
            keywords = listOf("spare", "spea", "tyre", "tire", "tairi", "engine", "battery", "betri", "motor", "car", "bodaboda", "brake", "filter"),
            subcategories = listOf(
                SubCategory("tyres", "Tyres", "Matairi", listOf("tyre", "tire", "tairi", "rim")),
                SubCategory("batteries", "Batteries", "Betri", listOf("battery", "betri")),
                SubCategory("oils", "Oils & Filters", "Oili & Chujio", listOf("oil", "filter", "coolant")),
                SubCategory("brakes", "Brakes & Engine", "Breki & Injini", listOf("brake", "engine", "plug", "belt")),
                SubCategory("boda", "Bodaboda Parts", "Spea Bodaboda", listOf("bodaboda", "motor", "chain", "helmet"))
            )
        ),
        BroadCategory(
            id = "stationery",
            nameEn = "Stationery & Books",
            nameSw = "Vitabu & Shule",
            icon = "stationery",
            keywords = listOf("stationery", "book", "vitabu", "pen", "kalamu", "notebook", "daftari", "paper", "uniform", "ink", "toner"),
            subcategories = listOf(
                SubCategory("books", "Books", "Vitabu", listOf("book", "vitabu", "novel", "textbook")),
                SubCategory("school", "Notebooks & Pens", "Madaftari & Kalamu", listOf("notebook", "daftari", "pen", "kalamu")),
                SubCategory("office", "Office Supplies", "Vifaa vya Ofisi", listOf("paper", "file", "folder", "stapler")),
                SubCategory("uniforms", "Uniforms & Bags", "Sare & Mabegi", listOf("uniform", "sare", "backpack")),
                SubCategory("ink", "Ink & Toner", "Wino", listOf("ink", "toner", "cartridge"))
            )
        )
    )

    val BroadServiceCategories: List<BroadCategory> = listOf(
        BroadCategory(
            id = "health",
            nameEn = "Health & Pharmacy",
            nameSw = "Afya & Dawa",
            icon = "health",
            isService = true,
            keywords = listOf("medical", "health", "afya", "clinic", "kliniki", "pharmacy", "dawa", "hospital", "hospitali", "lab", "dental", "meno"),
            subcategories = listOf(
                SubCategory("pharmacy", "Pharmacy", "Duka la Dawa", listOf("pharmacy", "dawa")),
                SubCategory("clinic", "Clinic", "Kliniki", listOf("clinic", "kliniki", "medical")),
                SubCategory("hospital", "Hospital", "Hospitali", listOf("hospital", "hospitali")),
                SubCategory("lab", "Lab", "Maabara", listOf("lab", "maabara", "diagnostic")),
                SubCategory("dental", "Dental", "Meno", listOf("dental", "meno", "dentist"))
            )
        ),
        BroadCategory(
            id = "garage",
            nameEn = "Garage & Car Wash",
            nameSw = "Gereji & Car Wash",
            icon = "garage",
            isService = true,
            keywords = listOf("mechanic", "garage", "gereji", "car wash", "tire", "tairi", "vulcanizing", "oil change", "auto"),
            subcategories = listOf(
                SubCategory("mechanic", "Mechanic", "Fundi Gari", listOf("mechanic", "garage", "engine")),
                SubCategory("carwash", "Car Wash", "Kuosha Gari", listOf("car wash", "wash", "polish")),
                SubCategory("tyres", "Tyre Repair", "Panja / Tairi", listOf("tire", "tyre", "vulcanizing", "alignment")),
                SubCategory("oil", "Oil Service", "Oili & Sevisi", listOf("oil", "service", "filter")),
                SubCategory("ac", "Auto Electrical & AC", "Umeme wa Gari", listOf("electrical", "ac", "battery"))
            )
        ),
        BroadCategory(
            id = "salon",
            nameEn = "Salon & Barber",
            nameSw = "Saluni & Kinyozi",
            icon = "salon",
            isService = true,
            keywords = listOf("salon", "saluni", "barber", "kinyozi", "hair", "nywele", "spa", "massage", "nail", "kucha"),
            subcategories = listOf(
                SubCategory("salon", "Women's Salon", "Saluni ya Kike", listOf("salon", "hair", "braid", "wig")),
                SubCategory("barber", "Barbershop", "Kinyozi", listOf("barber", "kinyozi", "haircut")),
                SubCategory("nails", "Nails & Makeup", "Kucha & Makeup", listOf("nail", "kucha", "makeup")),
                SubCategory("spa", "Spa & Massage", "Spa & Masaji", listOf("spa", "massage")),
                SubCategory("bridal", "Bridal Styling", "Harusi", listOf("bridal", "harusi"))
            )
        ),
        BroadCategory(
            id = "repair",
            nameEn = "Phone & PC Repair",
            nameSw = "Fundi Simu & PC",
            icon = "repair",
            isService = true,
            keywords = listOf("phone repair", "fundi simu", "computer repair", "laptop repair", "it support", "screen", "repair"),
            subcategories = listOf(
                SubCategory("phones", "Phone Repair", "Fundi Simu", listOf("phone repair", "screen", "simu")),
                SubCategory("laptops", "Laptop & PC", "Kompyuta", listOf("computer", "laptop", "pc")),
                SubCategory("software", "Software & Unlock", "Programu", listOf("software", "windows", "unlock")),
                SubCategory("tv", "TV & Audio Repair", "TV & Spika", listOf("tv", "speaker", "audio")),
                SubCategory("network", "CCTV & Wi-Fi", "CCTV & Wi-Fi", listOf("cctv", "wifi", "network"))
            )
        ),
        BroadCategory(
            id = "financial",
            nameEn = "Financial & Wakala",
            nameSw = "Fedha & Wakala",
            icon = "financial",
            isService = true,
            keywords = listOf("financial", "banking", "bank", "benki", "wakala", "mpesa", "m-pesa", "mixx", "tigopesa", "airtel", "halopesa", "insurance", "bima"),
            subcategories = listOf(
                SubCategory("wakala", "Mobile Money Wakala", "Wakala", listOf("wakala", "mpesa", "m-pesa", "mixx", "airtel", "halopesa")),
                SubCategory("bank", "Bank Agent", "Wakala Benki", listOf("bank", "benki", "crdb", "nmb")),
                SubCategory("forex", "Forex & Transfer", "Fedha za Kigeni", listOf("forex", "transfer")),
                SubCategory("insurance", "Insurance", "Bima", listOf("insurance", "bima")),
                SubCategory("accounting", "Tax & Accounting", "Uhasibu & TRA", listOf("accounting", "tax", "tra"))
            )
        ),
        BroadCategory(
            id = "delivery",
            nameEn = "Delivery & Bodaboda",
            nameSw = "Usafiri & Bodaboda",
            icon = "delivery",
            isService = true,
            keywords = listOf("delivery", "usafirishaji", "bodaboda", "bajaji", "cargo", "mizigo", "moving", "truck", "courier"),
            subcategories = listOf(
                SubCategory("bodaboda", "Bodaboda", "Bodaboda", listOf("bodaboda", "parcel")),
                SubCategory("bajaji", "Bajaji", "Bajaji", listOf("bajaji")),
                SubCategory("cargo", "Cargo & Canter", "Mizigo", listOf("cargo", "truck", "canter")),
                SubCategory("moving", "Moving", "Kuhama", listOf("moving", "relocation")),
                SubCategory("courier", "Courier", "Mjumbe", listOf("courier", "express"))
            )
        ),
        BroadCategory(
            id = "homelaundry",
            nameEn = "Home & Laundry",
            nameSw = "Dobi & Usafi",
            icon = "homelaundry",
            isService = true,
            keywords = listOf("washing", "laundry", "dobi", "dry clean", "tailoring", "cherehani", "cleaning", "usafi"),
            subcategories = listOf(
                SubCategory("laundry", "Laundry / Dobi", "Dobi", listOf("laundry", "dobi", "washing")),
                SubCategory("dryclean", "Dry Cleaning", "Dry Clean", listOf("dry clean", "suit")),
                SubCategory("tailoring", "Tailoring", "Fundi Nguo", listOf("tailor", "cherehani")),
                SubCategory("cleaning", "House Cleaning", "Usafi wa Nyumba", listOf("cleaning", "usafi")),
                SubCategory("carpet", "Carpet & Sofa", "Zulia & Kochi", listOf("carpet", "sofa"))
            )
        ),
        BroadCategory(
            id = "printing",
            nameEn = "Printing & Tech",
            nameSw = "Uchapishaji & Tech",
            icon = "printing",
            isService = true,
            keywords = listOf("printing", "uchapishaji", "graphic", "design", "copy", "photocopy", "scanning", "binding", "branding"),
            subcategories = listOf(
                SubCategory("printing", "Printing & Copy", "Print & Fotokopi", listOf("printing", "copy", "photocopy")),
                SubCategory("design", "Graphic Design", "Ubunifu", listOf("graphic", "design", "logo")),
                SubCategory("branding", "Banners & Merch", "Mabango", listOf("banner", "branding", "t-shirt")),
                SubCategory("binding", "Binding & Scan", "Scan & Bind", listOf("binding", "scan")),
                SubCategory("cyber", "Internet Cafe", "Mtandao", listOf("internet", "cyber", "cafe"))
            )
        ),
        BroadCategory(
            id = "fundi",
            nameEn = "Fundi & Repairs",
            nameSw = "Fundi & Matengenezo",
            icon = "fundi",
            isService = true,
            keywords = listOf("fundi", "plumber", "bomba", "electrician", "umeme", "carpenter", "seremala", "painter", "welder", "ac repair", "fridge repair"),
            subcategories = listOf(
                SubCategory("plumber", "Plumber", "Fundi Bomba", listOf("plumber", "bomba", "pipe")),
                SubCategory("electrician", "Electrician", "Fundi Umeme", listOf("electrician", "umeme")),
                SubCategory("carpenter", "Carpenter", "Seremala", listOf("carpenter", "seremala")),
                SubCategory("ac", "AC & Fridge", "Fundi AC / Friji", listOf("ac", "fridge")),
                SubCategory("painter", "Painter & Welder", "Rangi & Chomelea", listOf("paint", "welder", "chomelea"))
            )
        ),
        BroadCategory(
            id = "education",
            nameEn = "Education & Training",
            nameSw = "Elimu & Mafunzo",
            icon = "education",
            isService = true,
            keywords = listOf("education", "elimu", "training", "mafunzo", "tuition", "tutor", "driving", "udreva", "computer class", "course"),
            subcategories = listOf(
                SubCategory("driving", "Driving School", "Shule ya Udreva", listOf("driving", "udreva")),
                SubCategory("computer", "Computer Classes", "Kozi ya Kompyuta", listOf("computer", "coding")),
                SubCategory("tuition", "Tuition & Tutors", "Masomo ya Ziada", listOf("tuition", "tutor")),
                SubCategory("languages", "Languages", "Lugha", listOf("english", "swahili", "language")),
                SubCategory("vocational", "Vocational Skills", "Ufundi", listOf("vocational", "skill", "training"))
            )
        )
    )

    val ProductCategories: List<CategoryTaxonomy> = BroadProductCategories.map {
        CategoryTaxonomy(it.nameEn, it.icon, it.subcategories.map { s -> s.nameEn })
    }

    val ServiceCategories: List<CategoryTaxonomy> = BroadServiceCategories.map {
        CategoryTaxonomy(it.nameEn, it.icon, it.subcategories.map { s -> s.nameEn })
    }

    fun getAllProductSubcategories(): List<String> = ProductCategories.flatMap { it.subcategories }
    fun getAllServiceSubcategories(): List<String> = ServiceCategories.flatMap { it.subcategories }
}
