package tz.mtanav.model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class AppLanguage {
    EN,
    SW
}

object MtanavLocale {
    var onLanguageChanged: ((AppLanguage) -> Unit)? = null
    private var _current by mutableStateOf(AppLanguage.EN)
    var current: AppLanguage
        get() = _current
        set(value) {
            if (_current != value) {
                _current = value
                onLanguageChanged?.invoke(value)
            }
        }
}

object MtanavStrings {
    fun products(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Bidhaa" else "Products"

    fun services(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Huduma" else "Services"

    fun promotions(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Ofa & Punguzo" else "Deals & Offers"

    fun localJobs(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Kazi" else "Local Jobs"

    fun earnMoney(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Pata Kipato" else "Earn Money"

    fun publicPlaces(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Maeneo ya Umma" else "Public Places"

    fun publicShort(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Umma" else "Public"

    fun subcategoryLabel(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Aina (Subcategory)" else "Subcategory / Type"

    fun subtypeLabel(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Aina Ndogo (Subtype)" else "Specific Subtype"

    fun loadMore(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Pakia zaidi" else "Load more"

    fun noPublicPlacesWithinKm(km: Int, lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Hakuna maeneo ya umma ndani ya km $km" else "No public places found within $km km"

    fun searchPlaceholder(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Tafuta bidhaa, huduma au maeneo..." else "Search products, services & places..."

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

    @Suppress("UNUSED_PARAMETER")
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
        if (lang == AppLanguage.SW) "Duka Langu" else "My Shop"

    fun customerPortal(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Akaunti Yangu" else "My Account"

    fun myAccount(lang: AppLanguage = MtanavLocale.current) =
        customerPortal(lang)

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

    fun freeServicesOnly(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Huduma za bure pekee" else "Free services only"

    fun legendProducts(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Maduka ya Bidhaa" else "Product Shops"

    fun legendServices(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Watoa Huduma" else "Service Providers"

    fun legendYou(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Upo hapa" else "You"

    fun youAreHere(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Upo hapa" else "You are here"

    fun verifiedOnly(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Biashara zilizothibitishwa pekee" else "Verified businesses only"

    fun promotionsOnly(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Zenye ofa" else "Promotions & discounts"

    fun minimumRating(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Nyota za chini" else "Minimum rating"

    fun anyRating(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Yoyote" else "Any rating"

    fun verifiedBadge(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Imethibitishwa" else "Verified"

    fun unverifiedBadge(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Haijathibitishwa" else "Unverified"

    fun pendingReviewBadge(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Inakaguliwa" else "Pending Review"

    // 1km empty radius & expansion
    fun noShopsWithinKm(km: Int, lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Hakuna maduka ndani ya km $km" else "No shops found within $km km"

    fun noServicesWithinKm(km: Int, lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Hakuna huduma ndani ya km $km" else "No services found within $km km"

    fun expandToKm(km: Int, lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Panua hadi km $km" else "Expand to $km km"

    fun groupProducts(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Bidhaa" else "Products"

    fun groupServices(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Huduma" else "Services"

    fun groupShops(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Maduka" else "Shops"

    fun groupCategories(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Makundi" else "Categories"

    fun allLabel(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Zote" else "All"

    // Auth (Login & Signup)
    fun backToMap(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Rudi Kwenye Ramani" else "Back to Map"

    fun tagline(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Tafuta. Fika." else "Find it. Get there."

    fun welcomeBack(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Karibu Tena" else "Welcome Back"

    fun signIn(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Ingia" else "Sign In"

    fun phoneNumber(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Namba ya Simu" else "Phone Number"

    fun sendCodeViaWhatsAppSms(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Tuma Kwenye WhatsApp / SMS" else "Send Code via WhatsApp / SMS"

    fun signInWithPasswordInstead(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Ingia kwa nenosiri" else "Sign in with password instead"

    fun signInWithOtpInstead(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Ingia kwa msimbo wa WhatsApp / SMS" else "Sign in with WhatsApp / SMS code"

    fun forgotPassword(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Umesahau nenosiri?" else "Forgot Password?"

    fun emailOrPhone(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Barua Pepe au Namba ya Simu" else "Email or Phone Number"

    fun emailOrPhonePlaceholder(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "mf. mmiliki@duka.co.tz au 0712 345 678" else "e.g. owner@shop.co.tz or 0712 345 678"

    fun password(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Nenosiri" else "Password"

    fun passwordPlaceholder(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Weka nenosiri lako" else "Enter your password"

    fun otpSentBanner(formattedPhone: String, lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Msimbo umetumwa kwenye WhatsApp / SMS kwenda $formattedPhone" else "Code sent via WhatsApp / SMS to $formattedPhone"

    fun changeNumber(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Badilisha" else "Change"

    fun verificationCode(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Msimbo wa Namba 6" else "6-Digit Code"

    fun otpPlaceholder(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "mf. 583912" else "e.g. 583912"

    fun verifyAndSignIn(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Thibitisha na Ingia" else "Verify & Sign In"

    fun resendCode(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Tuma tena" else "Resend code"

    fun codeResent(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Msimbo mpya umetumwa!" else "New code sent!"

    fun dontHaveAccount(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Huna akaunti?" else "Don't have an account?"

    fun createAccountLink(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Jisajili" else "Create Account"

    fun resetPasswordTitle(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Weka Upya Nenosiri" else "Reset Password"

    fun resetPasswordSubtitle(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Weka namba yako ya simu kupokea msimbo kwenye WhatsApp / SMS." else "Enter your phone number to get a reset code via WhatsApp / SMS."

    fun sendResetCode(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Tuma Msimbo" else "Send Reset Code"

    fun resetCodeSent(formattedPhone: String, lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Msimbo umetumwa kwenda $formattedPhone. Unaweza pia kuingia moja kwa moja kwa msimbo." else "Reset code sent to $formattedPhone. You can also sign in directly with a code."

    fun signInWithCodeNow(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Ingia kwa Msimbo" else "Sign In with Code"

    fun backToPasswordLogin(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Rudi kwenye nenosiri" else "Back to password sign in"

    fun createAccountTitle(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Fungua Akaunti" else "Create Account"

    fun customerAccount(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Mteja" else "Customer"

    fun customerSubtitle(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Tafuta & nunua" else "Browse & buy"

    fun businessOwnerAccount(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Mmiliki wa Duka" else "Business Owner"

    fun businessOwnerSubtitle(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Sajili duka lako" else "List your shop"

    fun stepOf(step: Int, total: Int, lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Hatua ya $step kati ya $total" else "Step $step of $total"

    fun yourAccount(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Akaunti Yako" else "Your Account"

    fun shopDetails(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Taarifa za Duka" else "Shop Details"

    fun shopDetailsSubtitle(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Sajili duka lako kwenye CAMPNAV" else "Set up your shop on CAMPNAV"

    fun fullName(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Jina Kamili" else "Full Name"

    fun fullNamePlaceholder(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "mf. Juma Salum" else "e.g. Juma Salum"

    fun continueAction(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Endelea" else "Continue"

    fun nextShopDetails(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Endelea: Taarifa za Duka" else "Next: Shop Details"

    fun shopBusinessName(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Jina la Duka / Biashara" else "Shop / Business Name"

    fun shopNamePlaceholder(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "mf. Duka la Vifaa Kariakoo" else "e.g. Kariakoo Household Supplies"

    fun areaStreet(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Eneo / Mtaa" else "Area / Street"

    fun areaStreetPlaceholder(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "mf. Mtaa wa Swahili, Kariakoo" else "e.g. Swahili Street, Kariakoo"

    fun createShopAccount(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Fungua Akaunti ya Duka" else "Create Shop Account"

    fun verifyAndContinue(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Thibitisha na Endelea" else "Verify & Continue"

    fun verifyAndCreateShop(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Thibitisha na Fungua Duka" else "Verify & Create Shop"

    fun alreadyHaveAccount(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Tayari una akaunti?" else "Already have an account?"

    fun invalidCredentialsError(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Taarifa si sahihi. Tafadhali jaribu tena." else "Invalid sign-in details. Please try again."

    fun registrationFailedError(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Usajili umeshindikana. Tafadhali jaribu tena." else "Registration failed. Please try again."

    // My Account (Customer Portal)
    fun myAccountHeader(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "AKAUNTI YANGU" else "MY ACCOUNT"

    fun tabOrdersBookings(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Oda & Miadi" else "Orders & Bookings"

    fun tabMessages(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Ujumbe" else "Messages"

    fun tabSaved(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Zilizohifadhiwa" else "Saved"

    fun tabMyJobs(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Kazi Zangu" else "My Jobs"

    fun tabPayments(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Kipato & Malipo" else "Earn & Payments"

    fun subTabReferralsWallet(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Rufaa & Pochi" else "Referrals & Wallet"

    fun subTabPaymentHistory(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Historia ya Malipo" else "Payment History"

    fun subTabVerification(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Uthibitisho" else "Verification"

    fun markAsSoldFinalPrice(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Weka Imeuzwa (Bei ya Mwisho)" else "Mark as Sold (Enter Final Price)"

    fun makeOfferWhatsApp(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Toa Ofa / WhatsApp" else "Make an Offer / Chat on WhatsApp"

    fun orderNow(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Agiza Sasa" else "Order Now"

    fun bookNow(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Weka Miadi" else "Book Now"

    fun readyAction(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Tayari" else "Ready"

    fun completeAction(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Kamilisha" else "Complete"

    fun subTabOrders(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Oda" else "Orders"

    fun subTabBookings(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Miadi" else "Bookings"

    fun subTabCart(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Kikapu" else "Cart"

    fun subTabShops(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Maduka" else "Shops"

    fun subTabOffers(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Ofa" else "Offers"

    fun itemsCount(count: Int, lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Bidhaa $count" else if (count == 1) "1 item" else "$count items"

    fun navigateToShop(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Nenda Dukani" else "Navigate to Shop"

    fun navigateToService(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Nenda Kwenye Huduma" else "Navigate to Service"

    fun cancelAction(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Ghairi" else "Cancel"

    fun orderCancelled(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Oda imeghairiwa." else "Order cancelled."

    fun bookingCancelled(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Miadi imeghairiwa." else "Booking cancelled."

    fun orderPlacedSuccess(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Oda imewekwa kikamilifu." else "Order placed successfully."

    fun storePickup(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Chukua dukani" else "Store pickup"

    fun deliveryLabel(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Letewe" else "Delivery"

    fun deliveryAddressLabel(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Anuani ya Kuletewa" else "Delivery Address"

    fun deliveryAddressPlaceholder(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "mf. Kariakoo, Mtaa wa Swahili, karibu na kituo cha Gerezani" else "e.g. Kariakoo, Swahili Street, near Gerezani bus stop"

    fun noOrdersYet(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Bado hujaagiza bidhaa." else "No product orders yet."

    fun noBookingsYet(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Bado hujaweka miadi ya huduma." else "No service bookings yet."

    fun cartEmptyTitle(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Kikapu chako hakina kitu" else "Your cart is empty"

    fun cartEmptyHint(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Tafuta maduka kwenye ramani uongeze bidhaa." else "Browse shops on the map to add items."

    fun noSavedShops(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Hakuna maduka yaliyohifadhiwa bado" else "No saved shops yet"

    fun noSavedOffers(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Hakuna ofa zilizohifadhiwa bado" else "No saved offers yet"

    fun removeAction(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Ondoa" else "Remove"

    fun conversationsTitle(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Mazungumzo" else "Conversations"

    fun noMessagesYet(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Hakuna ujumbe bado" else "No messages yet"

    fun noMessagesHint(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Tembelea duka ubonyeze Ujumbe kuanza mazungumzo." else "Visit a shop and tap Message to start a chat."

    fun selectConversation(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Chagua mazungumzo kuona ujumbe." else "Select a conversation to view messages."

    fun typeMessagePlaceholder(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Andika ujumbe..." else "Type a message..."

    fun sendAction(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Tuma" else "Send"

    fun noJobApplicationsYet(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Bado hujaomba kazi yoyote" else "No job applications yet"

    fun noJobApplicationsHint(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Tafuta kazi za karibu uombe moja kwa moja kwenye CAMPNAV." else "Find nearby jobs and apply directly from CAMPNAV."

    fun browseLocalJobs(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Tafuta Kazi za Karibu" else "Browse Local Jobs"

    fun withdrawApplication(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Ondoa Ombi" else "Withdraw"

    fun proposedRateLabel(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Malipo uliyopendekeza" else "Proposed Rate"

    fun totalPaid(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Jumla Iliyolipwa" else "Total Paid"

    fun transactionsCount(count: Int, lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) {
            if (count == 1) "Muamala 1" else "Miamala $count"
        } else {
            if (count == 1) "1 transaction" else "$count transactions"
        }

    fun transactionHistory(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Historia ya Malipo" else "Transaction History"

    fun noTransactionsYet(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Hakuna miamala bado." else "No transactions yet."

    fun paymentMethodLabel(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Njia ya Malipo" else "Payment Method"

    fun confirmAndPay(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Thibitisha Oda" else "Confirm & Place Order"

    fun subtotalLabel(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Jumla ndogo" else "Subtotal"

    fun deliveryFeeLabel(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Gharama ya usafiri" else "Delivery Fee"

    fun totalAmountLabel(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Jumla" else "Total"

    fun freeLabel(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Bure" else "Free"

    fun selectedItemsLabel(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Bidhaa ulizochagua" else "Selected Items"

    fun orderWhatsAppMessage(
        orderId: Long,
        shopName: String,
        summary: String,
        lang: AppLanguage = MtanavLocale.current
    ): String {
        return if (lang == AppLanguage.SW) {
            "Habari $shopName, ninafuatilia Oda #$orderId ($summary) kwenye CAMPNAV."
        } else {
            "Hello $shopName, I'm following up on Order #$orderId ($summary) placed on CAMPNAV."
        }
    }

    fun bookingWhatsAppMessage(
        serviceName: String,
        shopName: String,
        date: String,
        time: String,
        lang: AppLanguage = MtanavLocale.current
    ): String {
        return if (lang == AppLanguage.SW) {
            "Habari $shopName, ninafuatilia miadi yangu ya \"$serviceName\" tarehe $date saa $time kwenye CAMPNAV."
        } else {
            "Hello $shopName, I'm following up on my booking for \"$serviceName\" on $date at $time via CAMPNAV."
        }
    }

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
                "Habari, nimeona $shopName kwenye CAMPNAV. Je, \"$itemName\" inapatikana? Bei ni ngapi?"
            } else {
                "Habari, nimeona $shopName kwenye CAMPNAV. Je, bidhaa/huduma yenu inapatikana? Bei ni ngapi?"
            }
        } else {
            if (!itemName.isNullOrBlank()) {
                "Hello, I found $shopName on CAMPNAV. Is \"$itemName\" available? What is the price?"
            } else {
                "Hello, I found $shopName on CAMPNAV. Is your item/service available? What is the price?"
            }
        }
    }

    // =========================================
    // My Shop (Business Owner Portal) Strings
    // =========================================
    fun myShopHeader(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "DUKA LANGU" else "MY SHOP"

    fun ownerTabHome(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Nyumbani" else "Home"

    fun ownerTabProducts(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Bidhaa & Huduma" else "Products & Services"

    fun ownerTabProductsShort(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Bidhaa" else "Products"

    fun ownerTabOrdersShort(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Oda" else "Orders"

    fun ownerTabGrowAndJobs(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Tangaza & Kazi" else "Grow & Jobs"

    fun ownerTabShopProfile(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Wasifu & Mipangilio" else "Shop Profile & Settings"

    fun ownerTabShopShort(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Duka" else "Shop"

    fun quickActions(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Vitendo vya Haraka" else "Quick Actions"

    fun addProductOrService(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Ongeza Bidhaa / Huduma" else "Add Product / Service"

    fun shareShopOnWhatsApp(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Shiriki Duka WhatsApp" else "Share Shop on WhatsApp"

    fun previewShop(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Angalia Duka" else "Preview Shop"

    fun shopSetupChecklist(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Hatua za Kuanza Duka" else "Shop Setup Checklist"

    fun checklistStepPhoto(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "1. Weka Picha ya Duka" else "1. Add Shop Photo"

    fun checklistStepFirstProduct(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "2. Ongeza Bidhaa ya Kwanza" else "2. Add Your First Product"

    fun checklistStepShareWhatsApp(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "3. Shiriki Kwenye WhatsApp" else "3. Share on WhatsApp"

    fun statPendingOrders(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Oda Zinazosubiri" else "Pending Orders"

    fun statUnreadMessages(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Ujumbe Mpya" else "Unread Messages"

    fun statTotalSales(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Jumla ya Mauzo (TSh)" else "Total Sales (TSh)"

    fun statShopViews(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Waliotembelea Duka" else "Shop Views"

    fun myProductsAndServices(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Bidhaa & Huduma" else "My Products & Services"

    fun mySalesAndPayments(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Mauzo & Malipo" else "My Sales & Payments"

    fun shopSettingsTitle(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Mipangilio ya Duka" else "Shop Settings"

    fun backToMapWithArrow(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Rudi Kwenye Ramani" else "Back to Map"

    fun uploadPhotoTakePicture(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Pakia Picha / Piga Picha" else "Upload Photo / Take Picture"

    fun changePhoto(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Badilisha Picha" else "Change Photo"

    fun removePhoto(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Ondoa" else "Remove"

    fun moreDetailsOptional(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Maelezo Zaidi (Si Lazima)" else "More Details (Optional)"

    fun negotiablePriceLabel(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Bei ya Maelewano (Negotiable)" else "Negotiable (Bei ya Maelewano)"

    fun whatsappCustomer(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "WhatsApp Mteja" else "WhatsApp Customer"

    fun callCustomer(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Piga Simu Mteja" else "Call Customer"

    fun acceptAction(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Kubali" else "Accept"

    fun readyCompletedAction(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Tayari" else "Ready"

    fun copyShopWhatsAppLink(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Nakili Kiungo cha WhatsApp" else "Copy Shop WhatsApp Link"

    fun shopWhatsAppShareMessage(
        shopLink: String,
        shopName: String = "",
        lang: AppLanguage = MtanavLocale.current
    ): String {
        val label = if (shopName.isNotBlank()) shopName else if (lang == AppLanguage.SW) "dukani kwangu" else "my shop"
        return if (lang == AppLanguage.SW) {
            "Karibu $label kwenye CAMPNAV! Angalia bidhaa na bei zetu hapa: $shopLink"
        } else {
            "Visit $label on CAMPNAV! Browse our products, services, and prices here: $shopLink"
        }
    }

    fun ownerOrderWhatsAppMessage(
        customerName: String,
        orderId: Long,
        shopName: String,
        lang: AppLanguage = MtanavLocale.current
    ): String = if (lang == AppLanguage.SW) {
        "Habari $customerName, asante kwa oda #$orderId kwenye $shopName (CAMPNAV). Tunathibitisha upatikanaji na uwasilishaji."
    } else {
        "Hello $customerName, thank you for Order #$orderId at $shopName on CAMPNAV. Confirming availability and delivery."
    }

    fun ownerBookingWhatsAppMessage(
        customerName: String,
        serviceName: String,
        date: String,
        time: String,
        shopName: String,
        lang: AppLanguage = MtanavLocale.current
    ): String = if (lang == AppLanguage.SW) {
        "Habari $customerName, tunathibitisha miadi yako ya \"$serviceName\" tarehe $date saa $time kwenye $shopName (CAMPNAV)."
    } else {
        "Hello $customerName, confirming your booking for \"$serviceName\" on $date at $time at $shopName (CAMPNAV)."
    }

    // Google Sign-In & Location Picker
    fun continueWithGoogle(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Endelea na Google" else "Continue with Google"

    fun orDivider(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "au" else "or"

    fun locatingGps(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Inatafuta GPS..." else "Locating..."

    fun gpsPinnedConfirm(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "GPS imehifadhiwa" else "GPS pinned"

    fun tabSettings(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Mipangilio" else "Settings"

    fun languagePreference(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Lugha ya Programu" else "App Language"

    // Local Jobs Overhaul
    fun jobWhatsAppMessage(jobTitle: String): String =
        "Habari, nimeona tangazo la kazi ya $jobTitle kwenye CAMPNAV. Ningependa kuomba."

    fun searchJobsPlaceholder(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Tafuta kazi, ujuzi, au eneo..." else "Search jobs, skills, or area..."

    fun viewShopOnMap(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Angalia Duka kwenye Ramani" else "View Shop on Map"

    fun urgentLabel(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Haraka" else "Urgent"

    fun startsTodayLabel(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Inaanza Leo" else "Starts Today"

    fun closedJobsLabel(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Kazi Zilizofungwa" else "Closed Jobs"

    fun quickApplyTitle(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Omba Kazi Haraka" else "Quick Apply"

    fun areaNeighbourhoodLabel(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Mtaa / Eneo" else "Area / Neighbourhood"

    fun optionalNoteLabel(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Ujumbe mfupi (Si lazima)" else "1-line note (Optional)"

    fun optionalCvLabel(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Kiungo cha CV (Si lazima)" else "CV / Portfolio link (Optional)"

    // All-Tanzania Regions, Radius Pill & Tuma Mkoani
    fun allTanzania(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Tanzania Nzima" else "All Tanzania"

    fun withinKm(km: Int, lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Ndani ya km $km" else "Within $km km"

    fun showAllInRegion(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Onyesha Zote Mkoani" else "Show All in Region"

    fun tumaMkoaniBadge(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Tuma Mkoani" else "Tuma Mkoani"

    fun shipsNationwideToggle(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Tuma Mkoani (Usafirishaji Tanzania Nzima)" else "Ships Nationwide (Tuma Mkoani)"

    fun shipsNationwideSubtitle(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Wateja kutoka mikoa mingine wataona unaweza kuwatumia bidhaa." else "Show buyers across Tanzania that you deliver nationwide."

    fun shipsNationwideFilter(lang: AppLanguage = MtanavLocale.current) =
        if (lang == AppLanguage.SW) "Tuma Mkoani (Usafirishaji Mikoani)" else "Tuma Mkoani (Ships Nationwide)"
}
