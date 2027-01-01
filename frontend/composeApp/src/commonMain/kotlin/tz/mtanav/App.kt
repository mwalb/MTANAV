package tz.mtanav

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import tz.mtanav.model.BusinessProductDto
import tz.mtanav.model.CartItem
import tz.mtanav.model.JobDto
import tz.mtanav.network.MtanavRepository
import tz.mtanav.theme.MtanavTheme
import tz.mtanav.ui.map.LocationNavigator
import tz.mtanav.ui.screens.*
import tz.mtanav.util.observeBrowserPopState
import tz.mtanav.util.pushBrowserRoute
import tz.mtanav.util.readInitialBrowserPath

private fun screenFromPath(path: String?): Screen {
    val clean = path?.trim()?.trimEnd('/')?.ifEmpty { "/" } ?: return Screen.HomeMap
    val shopMatch = Regex("""^/shop/(\d+)$""").find(clean)
    if (shopMatch != null) {
        val id = shopMatch.groupValues[1].toLongOrNull()
        if (id != null) return Screen.ShopProducts(businessId = id)
    }
    val offerMatch = Regex("""^/(?:offers|promotions)/(\d+)$""").find(clean)
    if (offerMatch != null) {
        val id = offerMatch.groupValues[1].toLongOrNull()
        if (id != null) return Screen.PromotionDetails(promotionId = id)
    }
    return when (clean) {
        "/deals", "/promotions" -> Screen.Promotions
        "/jobs" -> Screen.LocalJobs
        else -> Screen.HomeMap
    }
}

private fun pathForScreen(screen: Screen): String? = when (screen) {
    is Screen.HomeMap -> "/"
    is Screen.ShopProducts -> "/shop/${screen.businessId}"
    is Screen.Promotions -> "/deals"
    is Screen.PromotionDetails -> "/offers/${screen.promotionId}"
    is Screen.LocalJobs -> "/jobs"
    else -> null
}

sealed class Screen {
    data object HomeMap : Screen()
    data class Login(val targetScreenAfterAuth: Screen? = null) : Screen()
    data class Register(val targetScreenAfterAuth: Screen? = null, val initialRole: String = "CUSTOMER") : Screen()
    data class BusinessRegistration(val initialBusinessType: String = "Shop / Products") : Screen()
    data object RegisterProduct : Screen()
    data object RegisterService : Screen()
    data class ShopProducts(
        val businessId: Long,
        val selectedProductId: Long? = null,
        val selectedServiceId: Long? = null
    ) : Screen()
    data class ProductDetails(val product: BusinessProductDto) : Screen()
    data class CartCheckout(val items: List<CartItem>) : Screen()
    data class OwnerPortal(
        val initialSection: OwnerSection = OwnerSection.Home,
        val targetConversationId: Long? = null
    ) : Screen()
    data class CustomerPortal(
        val initialSection: CustomerSection = CustomerSection.OrdersAndBookings,
        val initialOrdersSubTab: OrdersSubTab = OrdersSubTab.Orders,
        val initialSavedSubTab: SavedSubTab = SavedSubTab.Shops,
        val initialEarnSubTab: EarnPaymentsSubTab = EarnPaymentsSubTab.ReferralsAndWallet,
        val targetConversationId: Long? = null,
        val targetBusinessIdForMessage: Long? = null
    ) : Screen()
    data object AdminDashboard : Screen()
    data object LocalJobs : Screen()
    data class JobDetails(val jobId: Long, val initialJob: JobDto? = null) : Screen()
    data object Promotions : Screen()
    data class PromotionDetails(val promotionId: Long) : Screen()
}

@Composable
fun App(locationNavigator: LocationNavigator) {
    val repository = remember { MtanavRepository() }

    var currentScreen by remember { mutableStateOf<Screen>(screenFromPath(readInitialBrowserPath())) }
    var cartItems by remember { mutableStateOf<List<CartItem>>(emptyList()) }
    var pendingMapFocusBusinessId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(currentScreen) {
        pathForScreen(currentScreen)?.let { pushBrowserRoute(it) }
    }

    DisposableEffect(Unit) {
        val dispose = observeBrowserPopState { newPath ->
            val target = screenFromPath(newPath)
            if (target != currentScreen) {
                currentScreen = target
            }
        }
        onDispose(dispose)
    }

    fun routeAfterAuth(target: Screen? = null) {
        val user = repository.currentUser
        val roles = user?.roles ?: emptyList()
        val isOwner = roles.contains("ROLE_BUSINESS_OWNER") || roles.contains("ROLE_OWNER")
        val isAdmin = roles.contains("ROLE_SUPER_ADMIN") || roles.contains("ROLE_ADMIN")

        if (target != null) {
            when (target) {
                is Screen.OwnerPortal -> {
                    if (isOwner || isAdmin) {
                        currentScreen = target
                    } else {
                        currentScreen = Screen.BusinessRegistration(initialBusinessType = "Shop / Products")
                    }
                }
                is Screen.CustomerPortal -> {
                    val isOwnerOnly = isOwner && !roles.contains("ROLE_CUSTOMER") && !isAdmin
                    if (!isOwnerOnly) {
                        currentScreen = target
                    } else {
                        currentScreen = Screen.OwnerPortal()
                    }
                }
                is Screen.RegisterProduct -> {
                    if (isOwner || isAdmin) {
                        currentScreen = Screen.OwnerPortal(initialSection = OwnerSection.ProductsAndServices)
                    } else {
                        currentScreen = Screen.BusinessRegistration(initialBusinessType = "Shop / Products")
                    }
                }
                is Screen.RegisterService -> {
                    if (isOwner || isAdmin) {
                        currentScreen = Screen.OwnerPortal(initialSection = OwnerSection.ProductsAndServices)
                    } else {
                        currentScreen = Screen.BusinessRegistration(initialBusinessType = "Service Provider")
                    }
                }
                is Screen.BusinessRegistration -> {
                    currentScreen = target
                }
                else -> {
                    currentScreen = target
                }
            }
        } else {
            when {
                isAdmin -> currentScreen = Screen.AdminDashboard
                isOwner -> currentScreen = Screen.OwnerPortal()
                else -> currentScreen = Screen.HomeMap
            }
        }
    }

    fun openAccountForCurrentUser() {
        val user = repository.currentUser ?: run {
            currentScreen = Screen.Login()
            return
        }
        val roles = user.roles
        val isOwner = roles.contains("ROLE_BUSINESS_OWNER") || roles.contains("ROLE_OWNER")
        val isAdmin = roles.contains("ROLE_SUPER_ADMIN") || roles.contains("ROLE_ADMIN")
        when {
            isAdmin -> currentScreen = Screen.AdminDashboard
            isOwner -> currentScreen = Screen.OwnerPortal()
            else -> currentScreen = Screen.CustomerPortal()
        }
    }

    MtanavTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            when (val screen = currentScreen) {
                is Screen.HomeMap -> {
                    HomeMapScreen(
                        repository = repository,
                        locationNavigator = locationNavigator,
                        initialFocusBusinessId = pendingMapFocusBusinessId,
                        onInitialFocusConsumed = { pendingMapFocusBusinessId = null },
                        onViewShopClicked = { businessId, selectedProductId, selectedServiceId ->
                            currentScreen = Screen.ShopProducts(
                                businessId = businessId,
                                selectedProductId = selectedProductId,
                                selectedServiceId = selectedServiceId
                            )
                        },
                        onOpenOwnerDashboard = {
                            if (repository.currentUser == null) {
                                currentScreen = Screen.Login(targetScreenAfterAuth = Screen.OwnerPortal())
                            } else {
                                routeAfterAuth(Screen.OwnerPortal())
                            }
                        },
                        onOpenCustomerPortal = {
                            if (repository.currentUser == null) {
                                currentScreen = Screen.Login(targetScreenAfterAuth = Screen.CustomerPortal())
                            } else {
                                routeAfterAuth(Screen.CustomerPortal())
                            }
                        },
                        onOpenAdminDashboard = {
                            if (repository.currentUser == null) {
                                currentScreen = Screen.Login(targetScreenAfterAuth = Screen.AdminDashboard)
                            } else {
                                currentScreen = Screen.AdminDashboard
                            }
                        },
                        onAuthRequested = {
                            if (repository.currentUser == null) {
                                currentScreen = Screen.Login()
                            } else {
                                openAccountForCurrentUser()
                            }
                        },
                        onOpenJobsRequested = {
                            currentScreen = Screen.LocalJobs
                        },
                        onOpenPromotionsRequested = {
                            currentScreen = Screen.Promotions
                        },
                        onOpenEarnRequested = {
                            val earnTarget = Screen.CustomerPortal(
                                initialSection = CustomerSection.EarnAndPayments,
                                initialEarnSubTab = EarnPaymentsSubTab.ReferralsAndWallet
                            )
                            if (repository.currentUser == null) {
                                currentScreen = Screen.Login(targetScreenAfterAuth = earnTarget)
                            } else {
                                routeAfterAuth(earnTarget)
                            }
                        },
                        onRegisterBusinessRequested = {
                            if (repository.currentUser == null) {
                                currentScreen = Screen.Login(targetScreenAfterAuth = Screen.BusinessRegistration())
                            } else {
                                val roles = repository.currentUser?.roles ?: emptyList()
                                if (roles.contains("ROLE_BUSINESS_OWNER") || roles.contains("ROLE_OWNER")) {
                                    currentScreen = Screen.OwnerPortal(initialSection = OwnerSection.ProductsAndServices)
                                } else {
                                    currentScreen = Screen.BusinessRegistration()
                                }
                            }
                        },
                        onRegisterProductRequested = {
                            if (repository.currentUser == null) {
                                currentScreen = Screen.Login(targetScreenAfterAuth = Screen.RegisterProduct)
                            } else {
                                routeAfterAuth(Screen.RegisterProduct)
                            }
                        },
                        onRegisterServiceRequested = {
                            if (repository.currentUser == null) {
                                currentScreen = Screen.Login(targetScreenAfterAuth = Screen.RegisterService)
                            } else {
                                routeAfterAuth(Screen.RegisterService)
                            }
                        }
                    )
                }

                is Screen.RegisterProduct -> {
                    val user = repository.currentUser
                    if (user == null) {
                        currentScreen = Screen.Login(targetScreenAfterAuth = Screen.RegisterProduct)
                    } else {
                        val roles = user.roles
                        val isOwner = roles.contains("ROLE_BUSINESS_OWNER") || roles.contains("ROLE_OWNER") || roles.contains("ROLE_SUPER_ADMIN") || roles.contains("ROLE_ADMIN")
                        if (isOwner) {
                            currentScreen = Screen.OwnerPortal(initialSection = OwnerSection.ProductsAndServices)
                        } else {
                            currentScreen = Screen.BusinessRegistration(initialBusinessType = "Shop / Products")
                        }
                    }
                }

                is Screen.RegisterService -> {
                    val user = repository.currentUser
                    if (user == null) {
                        currentScreen = Screen.Login(targetScreenAfterAuth = Screen.RegisterService)
                    } else {
                        val roles = user.roles
                        val isOwner = roles.contains("ROLE_BUSINESS_OWNER") || roles.contains("ROLE_OWNER") || roles.contains("ROLE_SUPER_ADMIN") || roles.contains("ROLE_ADMIN")
                        if (isOwner) {
                            currentScreen = Screen.OwnerPortal(initialSection = OwnerSection.ProductsAndServices)
                        } else {
                            currentScreen = Screen.BusinessRegistration(initialBusinessType = "Service Provider")
                        }
                    }
                }

                is Screen.LocalJobs -> {
                    LocalJobsScreen(
                        repository = repository,
                        locationNavigator = locationNavigator,
                        onBackClicked = { currentScreen = Screen.HomeMap },
                        onJobSelected = { selectedJob ->
                            currentScreen = Screen.JobDetails(jobId = selectedJob.id, initialJob = selectedJob)
                        }
                    )
                }

                is Screen.JobDetails -> {
                    JobDetailsScreen(
                        jobId = screen.jobId,
                        initialJob = screen.initialJob,
                        repository = repository,
                        locationNavigator = locationNavigator,
                        onBackClicked = { currentScreen = Screen.LocalJobs },
                        onAuthRequested = { currentScreen = Screen.Login(targetScreenAfterAuth = Screen.JobDetails(screen.jobId, screen.initialJob)) },
                        onApplicationSubmitted = {
                            if (repository.currentUser == null) {
                                currentScreen = Screen.Login(targetScreenAfterAuth = Screen.CustomerPortal(CustomerSection.MyJobs))
                            } else {
                                routeAfterAuth(Screen.CustomerPortal(CustomerSection.MyJobs))
                            }
                        },
                        onViewShopClicked = { businessId ->
                            currentScreen = Screen.ShopProducts(businessId = businessId)
                        },
                        onViewShopOnMap = { businessId, _, _ ->
                            pendingMapFocusBusinessId = businessId
                            currentScreen = Screen.HomeMap
                        }
                    )
                }

                is Screen.Promotions -> {
                    PromotionsScreen(
                        repository = repository,
                        onBackClicked = { currentScreen = Screen.HomeMap },
                        onPromotionSelected = { promoId ->
                            currentScreen = Screen.PromotionDetails(promoId)
                        },
                        onViewShopClicked = { businessId, _, _ ->
                            currentScreen = Screen.ShopProducts(
                                businessId = businessId,
                                selectedProductId = null,
                                selectedServiceId = null
                            )
                        }
                    )
                }

                is Screen.PromotionDetails -> {
                    PromotionDetailsScreen(
                        promotionId = screen.promotionId,
                        repository = repository,
                        locationNavigator = locationNavigator,
                        onBackClicked = { currentScreen = Screen.Promotions },
                        onViewShopClicked = { businessId, _, _ ->
                            currentScreen = Screen.ShopProducts(
                                businessId = businessId,
                                selectedProductId = null,
                                selectedServiceId = null
                            )
                        },
                        onAuthRequested = { currentScreen = Screen.Login() }
                    )
                }

                is Screen.Login -> {
                    LoginScreen(
                        onLoginSuccess = {
                            if (screen.targetScreenAfterAuth != null) {
                                routeAfterAuth(screen.targetScreenAfterAuth)
                            } else {
                                routeAfterAuth()
                            }
                        },
                        onRegisterClicked = {
                            val target = screen.targetScreenAfterAuth
                            val roleHint = if (
                                target is Screen.OwnerPortal ||
                                target is Screen.RegisterProduct ||
                                target is Screen.RegisterService ||
                                target is Screen.BusinessRegistration
                            ) {
                                "BUSINESS_OWNER"
                            } else {
                                "CUSTOMER"
                            }
                            currentScreen = Screen.Register(
                                targetScreenAfterAuth = target,
                                initialRole = roleHint
                            )
                        },
                        onBackClicked = {
                            currentScreen = Screen.HomeMap
                        },
                        onLoginSubmit = { emailOrPhone, password ->
                            repository.login(mapOf("email" to emailOrPhone, "password" to password))
                            Unit
                        },
                        onRequestOtp = { phoneE164, purpose ->
                            repository.requestOtp(phoneE164, purpose)
                        },
                        onVerifyOtpLogin = { phoneE164, code ->
                            repository.verifyOtpLogin(phoneE164, code)
                            Unit
                        },
                        onResetPassword = { phoneE164, code, newPassword ->
                            repository.resetPasswordWithOtp(phoneE164, code, newPassword)
                            Unit
                        },
                        onGoogleSignIn = { cred ->
                            repository.authenticateWithGoogle(
                                idToken = cred.idToken,
                                accessToken = cred.accessToken,
                                email = cred.email,
                                fullName = cred.fullName,
                                googleSub = cred.googleSub,
                                role = "CUSTOMER"
                            )
                            Unit
                        }
                    )
                }

                is Screen.Register -> {
                    RegisterScreen(
                        locationNavigator = locationNavigator,
                        initialRole = screen.initialRole,
                        onCustomerRegistered = {
                            if (screen.targetScreenAfterAuth != null) {
                                routeAfterAuth(screen.targetScreenAfterAuth)
                            } else {
                                currentScreen = Screen.HomeMap
                            }
                        },
                        onBusinessOwnerRegistered = {
                            val user = repository.currentUser
                            if (user != null) {
                                val roles = user.roles.toMutableList()
                                if (!roles.contains("ROLE_BUSINESS_OWNER")) roles.add("ROLE_BUSINESS_OWNER")
                                repository.currentUser = user.copy(roles = roles)
                            }
                            currentScreen = Screen.OwnerPortal()
                        },
                        onLoginClicked = {
                            currentScreen = Screen.Login(targetScreenAfterAuth = screen.targetScreenAfterAuth)
                        },
                        onBackClicked = {
                            currentScreen = Screen.HomeMap
                        },
                        onRequestOtp = { phoneE164, purpose, fullName, shopName, areaStreet, latitude, longitude ->
                            repository.requestOtp(
                                phoneNumber = phoneE164,
                                purpose = purpose,
                                fullName = fullName,
                                shopName = shopName,
                                areaStreet = areaStreet,
                                latitude = latitude,
                                longitude = longitude
                            )
                        },
                        onVerifyOtpRegister = { phoneE164, code, fullName, role, shopName, areaStreet, regionCity, latitude, longitude ->
                            repository.verifyOtpRegister(
                                phoneNumber = phoneE164,
                                code = code,
                                fullName = fullName,
                                role = role,
                                shopName = shopName,
                                areaStreet = areaStreet,
                                city = regionCity,
                                latitude = latitude,
                                longitude = longitude
                            )
                            Unit
                        },
                        onGoogleSignIn = { cred, role, shopName, areaStreet, regionCity, latitude, longitude ->
                            repository.authenticateWithGoogle(
                                idToken = cred.idToken,
                                accessToken = cred.accessToken,
                                email = cred.email,
                                fullName = cred.fullName,
                                googleSub = cred.googleSub,
                                role = role,
                                shopName = shopName,
                                areaStreet = areaStreet,
                                city = regionCity,
                                latitude = latitude,
                                longitude = longitude
                            )
                            Unit
                        }
                    )
                }

                is Screen.BusinessRegistration -> {
                    val user = repository.currentUser
                    if (user == null) {
                        currentScreen = Screen.Login(targetScreenAfterAuth = screen)
                    } else {
                        BusinessRegistrationScreen(
                            repository = repository,
                            locationNavigator = locationNavigator,
                            initialBusinessType = screen.initialBusinessType,
                            onSubmittedSuccess = {
                                val roles = user.roles.toMutableList()
                                if (!roles.contains("ROLE_BUSINESS_OWNER")) roles.add("ROLE_BUSINESS_OWNER")
                                repository.currentUser = user.copy(roles = roles)
                                currentScreen = Screen.OwnerPortal()
                            },
                            onBackClicked = {
                                currentScreen = Screen.HomeMap
                            }
                        )
                    }
                }

                is Screen.ShopProducts -> {
                    ShopProductsScreen(
                        businessId = screen.businessId,
                        selectedProductId = screen.selectedProductId,
                        selectedServiceId = screen.selectedServiceId,
                        repository = repository,
                        locationNavigator = locationNavigator,
                        onBackClicked = { currentScreen = Screen.HomeMap },
                        onProductSelected = { product ->
                            currentScreen = Screen.ProductDetails(product)
                        },
                        onMessageShopOwnerClicked = { bId ->
                            if (repository.currentUser == null) {
                                currentScreen = Screen.Login(
                                    targetScreenAfterAuth = Screen.CustomerPortal(
                                        initialSection = CustomerSection.Messages,
                                        targetBusinessIdForMessage = bId
                                    )
                                )
                            } else {
                                routeAfterAuth(
                                    Screen.CustomerPortal(
                                        initialSection = CustomerSection.Messages,
                                        targetBusinessIdForMessage = bId
                                    )
                                )
                            }
                        }
                    )
                }

                is Screen.ProductDetails -> {
                    ProductDetailsScreen(
                        product = screen.product,
                        repository = repository,
                        locationNavigator = locationNavigator,
                        onBackClicked = { currentScreen = Screen.HomeMap },
                        onMessageShopClicked = { bId, _ ->
                            val msgTarget = Screen.CustomerPortal(
                                initialSection = CustomerSection.Messages,
                                targetBusinessIdForMessage = bId
                            )
                            if (repository.currentUser == null) {
                                currentScreen = Screen.Login(targetScreenAfterAuth = msgTarget)
                            } else {
                                routeAfterAuth(msgTarget)
                            }
                        },
                        onAddToCartClicked = { cartItem ->
                            cartItems = cartItems + cartItem
                            val cartTarget = Screen.CustomerPortal(
                                initialSection = CustomerSection.OrdersAndBookings,
                                initialOrdersSubTab = OrdersSubTab.Cart
                            )
                            if (repository.currentUser == null) {
                                currentScreen = Screen.Login(targetScreenAfterAuth = cartTarget)
                            } else {
                                routeAfterAuth(cartTarget)
                            }
                        }
                    )
                }

                is Screen.CartCheckout -> {
                    CartAndCheckoutScreen(
                        repository = repository,
                        cartItems = screen.items,
                        onBackClicked = {
                            val cartTarget = Screen.CustomerPortal(
                                initialSection = CustomerSection.OrdersAndBookings,
                                initialOrdersSubTab = OrdersSubTab.Cart
                            )
                            if (repository.currentUser == null) {
                                currentScreen = Screen.Login(targetScreenAfterAuth = cartTarget)
                            } else {
                                routeAfterAuth(cartTarget)
                            }
                        },
                        onOrderPlaced = {
                            cartItems = emptyList()
                            routeAfterAuth(
                                Screen.CustomerPortal(
                                    initialSection = CustomerSection.OrdersAndBookings,
                                    initialOrdersSubTab = OrdersSubTab.Orders
                                )
                            )
                        }
                    )
                }

                is Screen.OwnerPortal -> {
                    val user = repository.currentUser
                    if (user == null) {
                        currentScreen = Screen.Login(targetScreenAfterAuth = screen)
                    } else {
                        val roles = user.roles
                        val isOwner = roles.contains("ROLE_BUSINESS_OWNER") || roles.contains("ROLE_OWNER") || roles.contains("ROLE_SUPER_ADMIN") || roles.contains("ROLE_ADMIN")
                        if (!isOwner) {
                            currentScreen = Screen.BusinessRegistration(initialBusinessType = "Shop / Products")
                        } else {
                            OwnerPortalScreen(
                                repository = repository,
                                locationNavigator = locationNavigator,
                                initialSection = screen.initialSection,
                                targetConversationId = screen.targetConversationId,
                                onNavigateToPublicMap = { currentScreen = Screen.HomeMap },
                                onOpenPublicShop = { bId -> currentScreen = Screen.ShopProducts(bId) },
                                onLogoutClicked = {
                                    repository.authToken = null
                                    repository.currentUser = null
                                    currentScreen = Screen.HomeMap
                                }
                            )
                        }
                    }
                }

                is Screen.CustomerPortal -> {
                    val user = repository.currentUser
                    if (user == null) {
                        currentScreen = Screen.Login(targetScreenAfterAuth = screen)
                    } else {
                        val roles = user.roles
                        val isOwnerOnly = (roles.contains("ROLE_BUSINESS_OWNER") || roles.contains("ROLE_OWNER")) &&
                            !roles.contains("ROLE_CUSTOMER") &&
                            !roles.contains("ROLE_SUPER_ADMIN") &&
                            !roles.contains("ROLE_ADMIN")
                        if (isOwnerOnly) {
                            currentScreen = Screen.OwnerPortal()
                        } else {
                            CustomerPortalScreen(
                                repository = repository,
                                locationNavigator = locationNavigator,
                                cartItems = cartItems,
                                initialSection = screen.initialSection,
                                initialOrdersSubTab = screen.initialOrdersSubTab,
                                initialSavedSubTab = screen.initialSavedSubTab,
                                initialEarnSubTab = screen.initialEarnSubTab,
                                targetConversationId = screen.targetConversationId,
                                targetBusinessIdForMessage = screen.targetBusinessIdForMessage,
                                onNavigateToPublicMap = { currentScreen = Screen.HomeMap },
                                onBrowseJobsClicked = { currentScreen = Screen.LocalJobs },
                                onOpenShopClicked = { bId -> currentScreen = Screen.ShopProducts(bId) },
                                onLogoutClicked = {
                                    repository.authToken = null
                                    repository.currentUser = null
                                    currentScreen = Screen.HomeMap
                                },
                                onCartUpdated = { updatedCart ->
                                    cartItems = updatedCart
                                }
                            )
                        }
                    }
                }

                is Screen.AdminDashboard -> {
                    val user = repository.currentUser
                    if (user == null) {
                        currentScreen = Screen.Login(targetScreenAfterAuth = screen)
                    } else {
                        val roles = user.roles
                        val isAdmin = roles.contains("ROLE_SUPER_ADMIN") || roles.contains("ROLE_ADMIN")
                        if (!isAdmin) {
                            routeAfterAuth()
                        } else {
                            AdminDashboardScreen(
                                repository = repository,
                                onBackClicked = { currentScreen = Screen.HomeMap }
                            )
                        }
                    }
                }
            }
        }
    }
}
