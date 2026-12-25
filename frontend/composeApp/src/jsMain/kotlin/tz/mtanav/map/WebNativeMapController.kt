package tz.mtanav.map

import kotlinx.browser.document
import kotlinx.browser.window
import tz.mtanav.config.ApiConfig
import tz.mtanav.model.AppLanguage
import tz.mtanav.model.MapBusiness
import tz.mtanav.model.MtanavLocale
import tz.mtanav.model.hasValidCoordinates

@Suppress("UNUSED_VARIABLE")
class WebNativeMapController(
    private val containerId: String = "map",
    private val onBusinessSelected: (MapBusiness) -> Unit,
    private val onViewShopClicked: (Long) -> Unit,
    private val onNavigateClicked: (MapBusiness) -> Unit,
    private val onHamburgerClicked: () -> Unit = {},
    private val onSearchClicked: (String) -> Unit = {},
    private val onProductsClicked: () -> Unit = {},
    private val onServicesClicked: () -> Unit = {},
    private val onPromotionsClicked: () -> Unit = {},
    private val onJobsClicked: () -> Unit = {},
    private val onEarnClicked: () -> Unit = {},
    private val onAuthClicked: () -> Unit = {},
    private val initialAuthState: String = "guest"
) : NativeMapController {

    fun updateAuthState(authState: String) {
        val ui: dynamic = js("window.MtanavUI")
        if (ui != null && ui.setAuthState != null) {
            ui.setAuthState(authState)
        }
    }

    private var jsMap: dynamic = null
    private val markersMap = mutableMapOf<Long, dynamic>()
    private var activeInfoWindow: dynamic = null

    fun updateNativeMapMarkersFromJs(rawList: Array<dynamic>) {
        val list = rawList.map { item ->
            MapBusiness(
                id = (item.id as Number).toLong(),
                name = item.name.toString(),
                latitude = (item.latitude as Number).toDouble(),
                longitude = (item.longitude as Number).toDouble(),
                rating = (item.rating as? Number)?.toDouble() ?: 0.0,
                reviewCount = (item.reviewCount as? Number)?.toInt() ?: 0,
                address = item.address?.toString() ?: "",
                city = item.city?.toString() ?: "Dar es Salaam",
                buildingName = item.buildingName?.toString(),
                shopNumber = item.shopNumber?.toString(),
                matchingProduct = item.matchingItemName?.toString(),
                matchingService = null,
                price = (item.startingPrice as? Number)?.toDouble(),
                imageUrl = item.logoUrl?.toString(),
                phone = item.phone?.toString(),
                whatsapp = item.phone?.toString()
            )
        }
        showBusinesses(list)
    }

    fun focusBusinessById(id: dynamic) {
        val key = (id as Number).toLong()
        val target = markersMap[key]
        if (target != null && jsMap != null) {
            val mapInstance = jsMap
            js("mapInstance.panTo(target.getPosition())")
            js("google.maps.event.trigger(target, 'click')")
        }
    }

    override fun initialize() {
        ApiConfig.log("MAP_WEB", "MAP INIT START")
        val container = document.getElementById(containerId) ?: return

        val lat = ApiConfig.DEFAULT_LATITUDE
        val lng = ApiConfig.DEFAULT_LONGITUDE
        val zoomVal = ApiConfig.DEFAULT_ZOOM

        jsMap = js("""
            new google.maps.Map(container, {
                zoom: zoomVal,
                center: { lat: lat, lng: lng },
                disableDefaultUI: true,
                zoomControl: false,
                mapTypeControl: false,
                scaleControl: false,
                streetViewControl: false,
                rotateControl: false,
                fullscreenControl: false
            })
        """)

        val mapInst = jsMap

        // Bridge used by the HTML/JS UI (mtanav-ui.js) to drive the Kotlin marker layer.
        val updateFn: (dynamic) -> Unit = { list -> updateNativeMapMarkersFromJs(list.unsafeCast<Array<dynamic>>()) }
        val focusFn: (dynamic) -> Unit = { id -> focusBusinessById(id) }
        js("window.mtanavUpdateMapMarkers = updateFn; window.mtanavFocusBusiness = focusFn;")

        // Hand the map + navigation callbacks to the UI (sidebar / bottom sheet / filter modal / SW-EN toggle).
        val opts: dynamic = js("({})")
        opts.map = mapInst
        opts.apiBase = ApiConfig.getBaseUrl()
        opts.onAuth = onAuthClicked
        opts.onPromotions = onPromotionsClicked
        opts.onJobs = onJobsClicked
        opts.onEarn = onEarnClicked
        opts.lang = if (MtanavLocale.current == AppLanguage.SW) "sw" else "en"
        opts.authState = initialAuthState
        opts.onLangChange = { l: dynamic ->
            MtanavLocale.current = if (l?.toString() == "sw") AppLanguage.SW else AppLanguage.EN
        }
        val ui: dynamic = js("window.MtanavUI")
        ui.init(opts)

        ApiConfig.log("MAP_WEB", "MAP INITIALIZED WITH INTERACTIVE NATIVE HTML SIDEBAR & CONTROL")
    }

    override fun clearMarkers() {
        markersMap.values.forEach { marker ->
            marker.setMap(null)
        }
        markersMap.clear()
        activeInfoWindow?.close()
        activeInfoWindow = null
        ApiConfig.log("MAP_WEB", "MAP MARKERS CLEARED")
    }

    override fun showBusinesses(businesses: List<MapBusiness>) {
        clearMarkers()

        val validBusinesses = businesses.filter { it.hasValidCoordinates() }
        if (validBusinesses.isEmpty() || jsMap == null) return

        val mapInstance = jsMap
        val ui: dynamic = js("window.MtanavUI")
        val bounds = js("new google.maps.LatLngBounds()")

        validBusinesses.forEach { business ->
            val bLat = business.latitude
            val bLng = business.longitude
            val bName = business.name
            val bId = business.id
            val bRating = business.rating
            val bReviews = business.reviewCount
            val bAddress = business.address

            js("bounds.extend({ lat: bLat, lng: bLng })")

            // Popup content (WhatsApp / Call / View shop / Navigate) is rendered by mtanav-ui.js
            val bizData: dynamic = js("({})")
            bizData.id = bId.toString()
            bizData.name = bName
            bizData.rating = bRating
            bizData.reviewCount = bReviews
            bizData.address = bAddress
            bizData.matchingProduct = business.matchingProduct
            bizData.matchingService = business.matchingService
            bizData.price = business.price
            bizData.phone = business.phone ?: business.whatsapp
            val infoHtml = ui.buildInfoHtml(bizData) as String

            val marker = js("""
                new google.maps.Marker({
                    position: { lat: bLat, lng: bLng },
                    map: mapInstance,
                    title: bName,
                    icon: {
                        path: google.maps.SymbolPath.CIRCLE,
                        scale: 8,
                        fillColor: "#124E4A",
                        fillOpacity: 1,
                        strokeWeight: 2,
                        strokeColor: "#E8AD4A"
                    }
                })
            """)

            val infoWindow = js("new google.maps.InfoWindow({ content: infoHtml })")

            marker.addListener("click", {
                activeInfoWindow?.close()
                infoWindow.setContent(ui.buildInfoHtml(bizData))
                infoWindow.open(mapInstance, marker)
                activeInfoWindow = infoWindow
                onBusinessSelected(business)
                ui.onMarkerClick()

                val viewCallback: () -> Unit = { onViewShopClicked(bId) }
                val navCallback: () -> Unit = { onNavigateClicked(business) }
                ui.wirePopup(bizData, viewCallback, navCallback)
            })

            markersMap[business.id] = marker
        }

        ApiConfig.log("MAP_WEB", "MAP MARKERS ADDED: ${validBusinesses.size}")

        if (validBusinesses.size == 1) {
            val first = validBusinesses.first()
            val fLat = first.latitude
            val fLng = first.longitude
            js("mapInstance.setCenter({ lat: fLat, lng: fLng })")
            js("mapInstance.setZoom(15)")
        } else if (validBusinesses.size > 1) {
            js("mapInstance.fitBounds(bounds)")
            ApiConfig.log("MAP_WEB", "MAP FIT BOUNDS")
        }
    }

    override fun focusBusiness(business: MapBusiness) {
        if (!business.hasValidCoordinates() || jsMap == null) return
        val mapInstance = jsMap
        val bLat = business.latitude
        val bLng = business.longitude
        js("mapInstance.setCenter({ lat: bLat, lng: bLng })")
        js("mapInstance.setZoom(16)")
        showBusinessInfo(business)
    }

    override fun fitBusinesses(businesses: List<MapBusiness>) {
        val valid = businesses.filter { it.hasValidCoordinates() }
        if (valid.isEmpty() || jsMap == null) return
        if (valid.size == 1) {
            focusBusiness(valid.first())
            return
        }
        val mapInstance = jsMap
        val bounds = js("new google.maps.LatLngBounds()")
        valid.forEach { b ->
            val lat = b.latitude
            val lng = b.longitude
            js("bounds.extend({ lat: lat, lng: lng })")
        }
        js("mapInstance.fitBounds(bounds)")
    }

    override fun moveCamera(latitude: Double, longitude: Double, zoom: Float) {
        if (jsMap == null) return
        val mapInstance = jsMap
        js("mapInstance.setCenter({ lat: latitude, lng: longitude })")
        js("mapInstance.setZoom(zoom)")
    }

    override fun showBusinessInfo(business: MapBusiness) {
        val targetMarker = markersMap[business.id] ?: return
        js("google.maps.event.trigger(targetMarker, 'click')")
    }

    override fun clearSelection() {
        activeInfoWindow?.close()
        activeInfoWindow = null
    }

    override fun destroy() {
        clearMarkers()
        jsMap = null
    }
}
