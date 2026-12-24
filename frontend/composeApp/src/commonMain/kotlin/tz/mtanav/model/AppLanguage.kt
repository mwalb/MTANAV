package tz.mtanav.model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class AppLanguage {
    EN,
    SW
}

object MtanavLocale {
    var current by mutableStateOf(AppLanguage.EN)
}

object MtanavStrings {
    fun products(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Bidhaa" else "Products"

    fun services(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Huduma" else "Services"

    fun promotions(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Ofa" else "Promotions"

    fun localJobs(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Kazi" else "Local Jobs"

    fun earnMoney(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Pata Kipato" else "Earn Money"

    fun searchPlaceholder(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Tafuta bidhaa au huduma..." else "Search products & services..."

    fun findAndBuy(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "TAFUTA & NUNUA" else "FIND & BUY"

    fun opportunities(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "FURSA" else "OPPORTUNITIES (FURSA)"

    fun filter(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Chuja" else "Filter"

    fun signInRegister(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Ingia / Jisajili" else "Sign In / Register"

    fun back(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Rudi" else "Back"

    fun nearby(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Karibu nawe" else "Nearby"

    fun showAll(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Onyesha zote" else "Show all"

    fun loading(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Tunatafuta maduka karibu nawe..." else "Finding shops near you..."

    fun failedToLoad(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Imeshindwa kupakia maduka." else "Could not load shops."

    fun retry(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Jaribu tena" else "Retry"

    fun noResults(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Hakuna duka lililopatikana bado." else "No shops found here yet."

    fun noResultsHint(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Jaribu kundi lingine au futa vichujio." else "Try another category or clear the filters."

    fun viewShop(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "ANGALIA DUKA" else "VIEW SHOP"

    fun navigate(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "NENDA" else "NAVIGATE"

    fun whatsapp(lang: AppLanguage = MtanavLocale.current) = "WhatsApp"

    fun call(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Piga simu" else "Call"

    fun apply(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Tumia" else "Apply"

    fun clear(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Futa" else "Clear"

    // Mobile bottom nav (4 fixed tabs)
    fun tabExplore(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Gundua" else "Explore"

    fun tabDeals(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Ofa" else "Deals"

    fun tabJobs(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Kazi" else "Jobs"

    fun tabEarn(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Kipato" else "Earn"

    // Search suggestions
    fun matchingResults(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "MATOKEO" else "MATCHING RESULTS"

    fun searching(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Inatafuta..." else "Searching..."

    fun noSuggestions(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Hakuna kilichopatikana." else "No matching items found."

    fun viewAllResults(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Angalia matokeo yote" else "View all results"

    // Account footer
    fun ownerDashboard(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Dashibodi ya Mmiliki" else "Owner Dashboard"

    fun customerPortal(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Akaunti ya Mteja" else "Customer Portal"

    fun adminPanel(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Paneli ya Admin" else "Admin Panel"

    fun signOut(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Toka" else "Sign out"

    // Filter modal
    fun locationAndDistance(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Eneo & Umbali" else "Location & Distance"

    fun useCurrentLocation(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Tumia Eneo Nilipo" else "Use My Current Location"

    fun region(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Mkoa" else "Region"

    fun allRegions(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Mikoa yote" else "All Regions"

    fun district(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Wilaya" else "District"

    fun allDistricts(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Wilaya zote" else "All Districts"

    fun neighbourhood(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Mtaa / Eneo" else "Neighbourhood / Area"

    fun distance(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Umbali" else "Distance"

    fun anyDistance(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Umbali wowote" else "Any distance"

    fun priceAndSort(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Bei (TZS) & Mpangilio" else "Price (TZS) & Sort"

    fun minPrice(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Chini (TZS)" else "Min (TZS)"

    fun maxPrice(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Juu (TZS)" else "Max (TZS)"

    fun sortOrder(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Panga" else "Sort"

    fun sortOptionLabel(option: SortOption, lang: AppLanguage = MtanavLocale.current) = when (option) {
        SortOption.NEAREST -> if (lang == AppLanguage.SW) "Karibu kwanza" else "Nearest"
        SortOption.LOWEST_PRICE -> if (lang == AppLanguage.SW) "Bei ya chini" else "Lowest price"
        SortOption.HIGHEST_RATING -> if (lang == AppLanguage.SW) "Nyota nyingi" else "Highest rating"
    }

    fun moreOptions(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Zaidi" else "More options"

    fun inStockOnly(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Zilizopo dukani pekee" else "Available in stock only"

    fun verifiedOnly(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Biashara zilizothibitishwa pekee" else "Verified businesses only"

    fun promotionsOnly(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Zenye ofa" else "Promotions & discounts"

    fun minimumRating(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Nyota za chini" else "Minimum rating"

    fun anyRating(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Yoyote" else "Any rating"

    fun verifiedBadge(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "✓ Imethibitishwa" else "✓ Verified"

    fun normalizeTzPhone(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        if (digits.isEmpty()) return "+255711000001"
        val normalized = when {
            digits.startsWith("00") -> digits.drop(2)
            digits.startsWith("0") -> "255" + digits.drop(1)
            digits.length == 9 -> "255$digits"
            else -> digits
        }
        return "+$normalized"
    }

    fun whatsappInquiryMessage(
        shopName: String,
        itemName: String? = null,
        lang: AppLanguage = MtanavLocale.current
    ): String {
        return if (lang == AppLanguage.SW) {
            if (!itemName.isNullOrBlank()) {
                "Habari, nimeona $shopName kwenye MTANAV. Je, \"$itemName\" inapatikana? Bei ni ngapi?"
            } else {
                "Habari, nimeona $shopName kwenye MTANAV. Je, bidhaa/huduma yenu inapatikana? Bei ni ngapi?"
            }
        } else {
            if (!itemName.isNullOrBlank()) {
                "Hello, I found $shopName on MTANAV. Is \"$itemName\" available? What is the price?"
            } else {
                "Hello, I found $shopName on MTANAV. Is your item/service available? What is the price?"
            }
        }
    }
}
