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
    val keywords: List<String> = emptyList(),
    val dbId: Long? = null,
    val level: Int = 2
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
    val subcategories: List<SubCategory> = emptyList(),
    val dbId: Long? = null,
    val entityType: String = if (isService) "SERVICE" else "PRODUCT"
) {
    fun label(lang: AppLanguage = MtanavLocale.current): String =
        if (lang == AppLanguage.SW) nameSw else nameEn
}

fun resolveCategorySlugAndIcon(nameEn: String, entityType: String?): String {
    val name = nameEn.lowercase()
    val type = entityType?.trim()?.uppercase() ?: "PRODUCT"
    return when (type) {
        "SERVICE", "PUBLIC" -> when {
            name.contains("market") || name.contains("shopping") -> "markets"
            name.contains("government") || name.contains("public service") -> "government"
            name.contains("school") || name.contains("universit") || name.contains("college") -> "schools"
            name.contains("worship") || name.contains("church") || name.contains("mosque") -> "worship"
            name.contains("beach") || name.contains("leisure") || name.contains("refreshment") -> "beaches"
            name.contains("fundi") || name.contains("home repair") -> "fundi"
            name.contains("financial") || name.contains("wakala") || name.contains("mobile money") -> "financial"
            name.contains("health") || name.contains("medical") -> "health"
            name.contains("garage") || name.contains("car wash") || name.contains("roadside") -> "garage"
            name.contains("beauty") || name.contains("salon") || name.contains("grooming") -> "salon"
            name.contains("transport") || name.contains("delivery") || name.contains("logistics") -> "delivery"
            name.contains("phone") && name.contains("repair") -> "repair"
            name.contains("printing") || name.contains("document") -> "printing"
            name.contains("food") || name.contains("catering") || name.contains("hospitality") -> "catering"
            name.contains("laundry") || name.contains("cleaning") -> "homelaundry"
            name.contains("event") || name.contains("media") || name.contains("entertainment") -> "events"
            name.contains("education") || name.contains("real estate") -> "education"
            else -> "garage"
        }
        else -> when {
            name.contains("phone") || name.contains("tablet") -> "phones"
            name.contains("electronic") || name.contains("computer") -> "electronics"
            name.contains("fashion") || name.contains("clothing") || name.contains("footwear") -> "fashion"
            name.contains("food") || name.contains("grocer") || name.contains("produce") -> "food"
            name.contains("home") || name.contains("kitchen") || name.contains("appliance") -> "home"
            name.contains("furniture") -> "furniture"
            name.contains("hardware") || name.contains("building") || name.contains("construction") -> "hardware"
            name.contains("health") || name.contains("pharmacy") || name.contains("beauty") -> "beauty"
            name.contains("vehicle") || name.contains("motorcycle") || name.contains("auto") -> "auto"
            name.contains("agriculture") || name.contains("livestock") -> "agriculture"
            name.contains("stationery") || name.contains("book") || name.contains("office") -> "stationery"
            name.contains("sport") || name.contains("baby") -> "sports"
            else -> "home"
        }
    }
}

fun CategoryDto.toBroadCategory(): BroadCategory {
    val resolvedType = entityType?.trim()?.uppercase() ?: "PRODUCT"
    val isSvc = resolvedType == "SERVICE"
    val displayEn = nameEn.ifBlank { name ?: "" }
    val displaySw = nameSw.ifBlank { name ?: displayEn }
    val slug = resolveCategorySlugAndIcon(displayEn, resolvedType)
    return BroadCategory(
        id = slug,
        nameEn = displayEn,
        nameSw = displaySw,
        icon = icon?.takeIf { it.isNotBlank() } ?: slug,
        keywords = searchKeywords?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList(),
        isService = isSvc,
        subcategories = emptyList(),
        dbId = id,
        entityType = resolvedType
    )
}

fun CategoryDto.toSubCategory(): SubCategory {
    val displayEn = nameEn.ifBlank { name ?: "" }
    val displaySw = nameSw.ifBlank { name ?: displayEn }
    return SubCategory(
        id = id.toString(),
        nameEn = displayEn,
        nameSw = displaySw,
        keywords = searchKeywords?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList(),
        dbId = id,
        level = level ?: 2
    )
}

object MtanavTaxonomy {
    val BroadProductCategories: List<BroadCategory> = listOf(
        BroadCategory(
            id = "phones",
            nameEn = "Phones, Tablets & Accessories",
            nameSw = "Simu na Vifaa Vyake",
            icon = "phones",
            keywords = listOf("phone", "simu", "smartphone", "tablet", "viswaswadu", "charger", "chaja", "earphone", "iphone", "samsung", "tecno", "infinix")
        ),
        BroadCategory(
            id = "electronics",
            nameEn = "Electronics & Computers",
            nameSw = "Elektroniki na Kompyuta",
            icon = "electronics",
            keywords = listOf("laptop", "computer", "kompyuta", "tv", "solar", "sola", "decoder", "azam", "dstv", "subwoofer", "printer")
        ),
        BroadCategory(
            id = "fashion",
            nameEn = "Fashion, Clothing & Footwear",
            nameSw = "Mavazi na Viatu",
            icon = "fashion",
            keywords = listOf("fashion", "mavazi", "nguo", "viatu", "shoes", "vitenge", "khanga", "mitumba", "raba", "ndala", "handbag")
        ),
        BroadCategory(
            id = "food",
            nameEn = "Food, Groceries & Local Produce",
            nameSw = "Vyakula na Mazao",
            icon = "food",
            keywords = listOf("food", "chakula", "mchele", "sembe", "dona", "maharage", "sukari", "dagaa", "oryx", "taifa gas", "mkaa")
        ),
        BroadCategory(
            id = "home",
            nameEn = "Home, Kitchen & Appliances",
            nameSw = "Vifaa vya Nyumbani na Jikoni",
            icon = "home",
            keywords = listOf("home", "nyumbani", "kitchen", "jokofu", "fridge", "cooker", "sufuria", "vijiko", "magodoro", "chandarua")
        ),
        BroadCategory(
            id = "furniture",
            nameEn = "Furniture",
            nameSw = "Samani",
            icon = "furniture",
            keywords = listOf("furniture", "samani", "sofa", "makochi", "bed", "kitanda", "wardrobe", "kabati", "dining", "office desk")
        ),
        BroadCategory(
            id = "hardware",
            nameEn = "Hardware, Building & Construction",
            nameSw = "Vifaa vya Ujenzi",
            icon = "hardware",
            keywords = listOf("hardware", "ujenzi", "cement", "saruji", "nondo", "mabati", "matofali", "vigae", "rangi", "simtank", "pipes")
        ),
        BroadCategory(
            id = "beauty",
            nameEn = "Health, Pharmacy & Beauty",
            nameSw = "Afya, Dawa na Urembo",
            icon = "beauty",
            keywords = listOf("health", "afya", "pharmacy", "duka la dawa", "vipodozi", "herbal", "rasta", "mawigi", "pampers", "perfume")
        ),
        BroadCategory(
            id = "auto",
            nameEn = "Vehicles, Motorcycles & Auto Parts",
            nameSw = "Magari, Pikipiki na Vipuri",
            icon = "auto",
            keywords = listOf("vehicles", "magari", "bodaboda", "bajaji", "vipuri", "spea", "tyres", "tairi", "battery", "engine oil")
        ),
        BroadCategory(
            id = "agriculture",
            nameEn = "Agriculture, Livestock & Inputs",
            nameSw = "Kilimo na Mifugo",
            icon = "agriculture",
            keywords = listOf("agriculture", "kilimo", "mifugo", "pembejeo", "mbegu", "mbolea", "vifaranga", "chakula cha kuku", "incubator")
        ),
        BroadCategory(
            id = "stationery",
            nameEn = "Stationery, Books & Office",
            nameSw = "Vifaa vya Ofisi na Shule",
            icon = "stationery",
            keywords = listOf("stationery", "vitabu", "madaftari", "pen", "ream", "toner", "receipt book", "packaging")
        ),
        BroadCategory(
            id = "sports",
            nameEn = "Sports, Events & Baby Gear",
            nameSw = "Michezo, Sherehe na Watoto",
            icon = "sports",
            keywords = listOf("sports", "michezo", "jezi", "simba", "yanga", "football", "gym", "stroller", "toys", "balloons")
        )
    )

    val BroadServiceCategories: List<BroadCategory> = listOf(
        BroadCategory(
            id = "fundi",
            nameEn = "Fundi & Home Repairs",
            nameSw = "Mafundi na Matengenezo",
            icon = "fundi",
            isService = true,
            keywords = listOf("fundi", "fundi bomba", "plumber", "fundi umeme", "seremala", "mjenzi", "fundi friji", "ac repair")
        ),
        BroadCategory(
            id = "financial",
            nameEn = "Financial, Mobile Money & Wakala",
            nameSw = "Huduma za Kifedha",
            icon = "financial",
            isService = true,
            keywords = listOf("financial", "wakala", "m-pesa", "mixx by yas", "tigo pesa", "airtel money", "halopesa", "crdb", "nmb", "bima")
        ),
        BroadCategory(
            id = "health",
            nameEn = "Health & Medical Services",
            nameSw = "Afya na Matibabu",
            icon = "health",
            isService = true,
            keywords = listOf("health", "afya", "duka la dawa", "pharmacy", "zahanati", "hospitali", "maabara", "meno", "macho", "mifugo")
        ),
        BroadCategory(
            id = "garage",
            nameEn = "Auto Garage, Car Wash & Roadside",
            nameSw = "Gereji na Magari",
            icon = "garage",
            isService = true,
            keywords = listOf("garage", "gereji", "fundi magari", "car wash", "fundi pacha", "breakdown", "towing", "bodaboda garage")
        ),
        BroadCategory(
            id = "salon",
            nameEn = "Beauty, Salon & Grooming",
            nameSw = "Saluni na Urembo",
            icon = "salon",
            isService = true,
            keywords = listOf("salon", "saluni", "kinyozi", "barber", "kusuka", "makeup", "hina", "fundi cherehani", "fundi viatu")
        ),
        BroadCategory(
            id = "delivery",
            nameEn = "Transport, Delivery & Logistics",
            nameSw = "Usafiri na Usafirishaji",
            icon = "delivery",
            isService = true,
            keywords = listOf("delivery", "usafirishaji", "bodaboda", "bajaji", "kirikuu", "canter", "car rental", "clearing")
        ),
        BroadCategory(
            id = "repair",
            nameEn = "Phone, PC & Tech Repair",
            nameSw = "Matengenezo ya Simu na Kompyuta",
            icon = "repair",
            isService = true,
            keywords = listOf("phone repair", "fundi simu", "laptop repair", "fundi kompyuta", "cctv", "wifi", "graphic design")
        ),
        BroadCategory(
            id = "printing",
            nameEn = "Printing, Stationery & Document Services",
            nameSw = "Stationery na Nyaraka",
            icon = "printing",
            isService = true,
            keywords = listOf("printing", "stationery", "fotokopi", "binding", "lamination", "nida", "rita", "tra tin", "brela", "heslb")
        ),
        BroadCategory(
            id = "catering",
            nameEn = "Food, Catering & Hospitality",
            nameSw = "Chakula na Malazi",
            icon = "catering",
            isService = true,
            keywords = listOf("catering", "mama ntilie", "mgahawa", "nyama choma", "chips", "cafe", "bakery", "hotel", "lodge")
        ),
        BroadCategory(
            id = "homelaundry",
            nameEn = "Home, Cleaning & Laundry",
            nameSw = "Usafi na Dobi",
            icon = "homelaundry",
            isService = true,
            keywords = listOf("dobi", "laundry", "dry cleaner", "usafi", "fumigation", "fundi bustani", "gari la maji taka")
        ),
        BroadCategory(
            id = "events",
            nameEn = "Events, Media & Entertainment",
            nameSw = "Sherehe na Burudani",
            icon = "events",
            isService = true,
            keywords = listOf("events", "sherehe", "mc", "dj", "mahema", "mapambo", "ukumbi", "photography", "drone", "studio")
        ),
        BroadCategory(
            id = "education",
            nameEn = "Education, Real Estate & Professional",
            nameSw = "Elimu, Nyumba na Taaluma",
            icon = "education",
            isService = true,
            keywords = listOf("education", "elimu", "tuition", "driving", "dalali", "real estate", "surveyor", "architect", "wakili", "walinzi")
        ),
        BroadCategory(
            id = "markets",
            nameEn = "Markets & Shopping Centers",
            nameSw = "Masoko na Maduka Makubwa",
            icon = "markets",
            isService = true,
            keywords = listOf("markets", "soko", "soko kuu", "soko la samaki", "ferry", "mnada", "machinga complex", "mlimani city", "mall"),
            entityType = "SERVICE"
        ),
        BroadCategory(
            id = "government",
            nameEn = "Government & Public Services",
            nameSw = "Huduma za Serikali na Umma",
            icon = "government",
            isService = true,
            keywords = listOf("government", "serikali", "nida", "tra", "rita", "uhamiaji", "polisi", "tanesco", "dawasa", "posta", "stendi", "sgr"),
            entityType = "SERVICE"
        ),
        BroadCategory(
            id = "schools",
            nameEn = "Schools, Colleges & Universities",
            nameSw = "Shule, Vyuo na Elimu",
            icon = "schools",
            isService = true,
            keywords = listOf("schools", "shule", "chuo kikuu", "university", "college", "chekechea", "sekondari", "veta", "maktaba"),
            entityType = "SERVICE"
        ),
        BroadCategory(
            id = "worship",
            nameEn = "Places of Worship",
            nameSw = "Nyumba za Ibada",
            icon = "worship",
            isService = true,
            keywords = listOf("worship", "ibada", "kanisa", "church", "msikiti", "mosque", "kkkt", "catholic", "madrasa", "temple"),
            entityType = "SERVICE"
        ),
        BroadCategory(
            id = "beaches",
            nameEn = "Beaches, Leisure & Refreshment Areas",
            nameSw = "Fukwe, Starehe na Mapumziko",
            icon = "beaches",
            isService = true,
            keywords = listOf("beaches", "fukwe", "pwani", "resort", "baa", "lounge", "park", "bustani", "gym", "cinema", "makumbusho"),
            entityType = "SERVICE"
        )
    )

    val BroadPublicCategories: List<BroadCategory> = emptyList()

    val ProductCategories: List<CategoryTaxonomy> = BroadProductCategories.map {
        CategoryTaxonomy(it.nameEn, it.icon, it.subcategories.map { s -> s.nameEn })
    }

    val ServiceCategories: List<CategoryTaxonomy> = BroadServiceCategories.map {
        CategoryTaxonomy(it.nameEn, it.icon, it.subcategories.map { s -> s.nameEn })
    }

    fun getAllProductSubcategories(): List<String> = ProductCategories.flatMap { it.subcategories }
    fun getAllServiceSubcategories(): List<String> = ServiceCategories.flatMap { it.subcategories }
}
