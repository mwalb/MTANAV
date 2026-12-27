package tz.mtanav.map

import androidx.compose.runtime.NoLiveLiterals
import kotlinx.browser.document
import tz.mtanav.config.ApiConfig
import tz.mtanav.model.AppLanguage
import tz.mtanav.model.MapBusiness
import tz.mtanav.model.MtanavLocale
import tz.mtanav.model.hasValidCoordinates

@NoLiveLiterals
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
    private val initialAuthState: String = "guest",
    private val initialFocusBusinessId: Long? = null
) : NativeMapController {

    fun updateAuthState(authState: String) {
        val ui: dynamic = js("window.MtanavUI")
        if (ui != null && ui.setAuthState != null) {
            ui.setAuthState(authState)
        }
    }

    fun focusBusinessOnMap(businessId: Long) {
        val ui: dynamic = js("window.MtanavUI")
        if (ui != null && ui.focusBusinessOnMap != null) {
            ui.focusBusinessOnMap(businessId.toDouble())
        }
    }

    private var jsMap: dynamic = null
    private val markersMap = mutableMapOf<Long, dynamic>()
    private val markerPinUrlMap = mutableMapOf<Long, String>()
    private var selectedBusinessId: Long? = null
    private var activeInfoWindow: dynamic = null
    private var userLocationMarker: dynamic = null
    private var lastUserLat: Double? = null
    private var lastUserLng: Double? = null
    private var lastUserTitle: String = "You are here"

    fun updateNativeMapMarkersFromJs(rawList: Array<dynamic>, autoFit: Boolean = true) {
        val list = rawList.map { item ->
            val rawType = item.type?.toString()?.lowercase() ?: "product"
            val rawItemName = item.matchingItemName?.toString()
            val rawCategories: List<String> = try {
                val arr = item.categories
                if (arr != null && arr.length != null) {
                    val len = (arr.length as Number).toInt()
                    (0 until len).map { idx -> arr[idx].toString().lowercase() }
                } else {
                    emptyList()
                }
            } catch (_: Throwable) {
                emptyList()
            }
            val rawStatus = item.verificationStatus?.toString() ?: "UNVERIFIED"
            val isVer = (item.verified as? Boolean) ?: rawStatus.equals("VERIFIED", ignoreCase = true)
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
                matchingProduct = if (rawType == "service") null else rawItemName,
                matchingService = if (rawType == "service") rawItemName else null,
                price = (item.startingPrice as? Number)?.toDouble(),
                category = item.category?.toString()?.lowercase(),
                type = rawType,
                categories = rawCategories,
                imageUrl = item.logoUrl?.toString(),
                phone = item.phone?.toString(),
                whatsapp = item.phone?.toString(),
                verified = isVer,
                verificationStatus = rawStatus
            )
        }
        showBusinessesInternal(list, autoFit)
    }

    fun focusBusinessById(id: dynamic) {
        val key = (id as Number).toLong()
        val target = markersMap[key]
        if (target != null && jsMap != null) {
            val mapInstance = jsMap
            js("""
                mapInstance.panTo(target.getPosition());
                var currentZoom = mapInstance.getZoom();
                if (currentZoom == null || currentZoom < 16) {
                    mapInstance.setZoom(16);
                }
                google.maps.event.trigger(target, 'click');
            """)
        }
    }

    fun setUserLocation(lat: Double, lng: Double, title: String = "You are here") {
        lastUserLat = lat
        lastUserLng = lng
        lastUserTitle = title
        val mapInstance = jsMap ?: return
        val ui: dynamic = js("window.MtanavUI")
        val iconUrl = if (ui != null && ui.buildUserLocationUrl != null) js("ui.buildUserLocationUrl()").toString() else return

        if (userLocationMarker == null) {
            userLocationMarker = js("""
                new google.maps.Marker({
                    position: { lat: lat, lng: lng },
                    map: mapInstance,
                    title: title,
                    clickable: false,
                    optimized: false,
                    zIndex: 1000,
                    icon: {
                        url: iconUrl,
                        scaledSize: new google.maps.Size(36, 36),
                        anchor: new google.maps.Point(18, 18)
                    }
                })
            """)
        } else {
            val marker = userLocationMarker
            js("""
                marker.setPosition({ lat: lat, lng: lng });
                marker.setTitle(title);
                marker.setMap(mapInstance);
            """)
        }
    }

    fun clearUserLocation() {
        lastUserLat = null
        lastUserLng = null
        val marker = userLocationMarker
        if (marker != null) {
            js("marker.setMap(null);")
            userLocationMarker = null
        }
    }

    private fun animateMarkerScale(marker: dynamic, pinUrl: String, targetScale: Double, zIndexVal: Int) {
        js("""
            (function() {
                var baseW = 38, baseH = 48, anchorX = 19, anchorY = 46;
                var startScale = marker._mtanavScale != null ? marker._mtanavScale : 1.0;
                marker.setZIndex(zIndexVal);
                if (marker._mtanavRaf) {
                    cancelAnimationFrame(marker._mtanavRaf);
                    marker._mtanavRaf = null;
                }
                if (Math.abs(startScale - targetScale) < 0.005) {
                    marker._mtanavScale = targetScale;
                    marker.setIcon({
                        url: pinUrl,
                        scaledSize: new google.maps.Size(Math.round(baseW * targetScale), Math.round(baseH * targetScale)),
                        anchor: new google.maps.Point(Math.round(anchorX * targetScale), Math.round(anchorY * targetScale))
                    });
                    return;
                }
                var duration = 120;
                var startTime = (typeof performance !== 'undefined' && performance.now) ? performance.now() : Date.now();
                function step(now) {
                    var t = Math.min(1, (now - startTime) / duration);
                    var eased = 1 - Math.pow(1 - t, 3);
                    var s = startScale + (targetScale - startScale) * eased;
                    marker._mtanavScale = s;
                    marker.setIcon({
                        url: pinUrl,
                        scaledSize: new google.maps.Size(Math.round(baseW * s), Math.round(baseH * s)),
                        anchor: new google.maps.Point(Math.round(anchorX * s), Math.round(anchorY * s))
                    });
                    if (t < 1) {
                        marker._mtanavRaf = requestAnimationFrame(step);
                    } else {
                        marker._mtanavRaf = null;
                    }
                }
                marker._mtanavRaf = requestAnimationFrame(step);
            })();
        """)
    }

    private fun resetSelectedMarker() {
        val prevId = selectedBusinessId ?: return
        val prevMarker = markersMap[prevId]
        val prevUrl = markerPinUrlMap[prevId]
        if (prevMarker != null && prevUrl != null) {
            animateMarkerScale(prevMarker, prevUrl, 1.0, 10)
        }
        selectedBusinessId = null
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
                fullscreenControl: false,
                clickableIcons: false,
                styles: [
                    {
                        featureType: "poi.business",
                        stylers: [{ visibility: "off" }]
                    },
                    {
                        featureType: "poi.medical",
                        stylers: [{ visibility: "off" }]
                    },
                    {
                        featureType: "poi.school",
                        stylers: [{ visibility: "off" }]
                    },
                    {
                        featureType: "poi.attraction",
                        stylers: [{ visibility: "off" }]
                    },
                    {
                        featureType: "poi.sports_complex",
                        stylers: [{ visibility: "off" }]
                    },
                    {
                        featureType: "poi.park",
                        elementType: "labels.icon",
                        stylers: [{ visibility: "off" }]
                    },
                    {
                        featureType: "poi.place_of_worship",
                        stylers: [{ visibility: "on" }, { saturation: -100 }, { lightness: 20 }]
                    },
                    {
                        featureType: "transit.station",
                        stylers: [{ visibility: "on" }, { saturation: -90 }, { lightness: 15 }]
                    },
                    {
                        featureType: "landscape",
                        stylers: [{ saturation: -85 }, { lightness: 10 }]
                    },
                    {
                        featureType: "road",
                        elementType: "geometry",
                        stylers: [{ saturation: -100 }, { lightness: 20 }]
                    },
                    {
                        featureType: "road",
                        elementType: "labels.text.fill",
                        stylers: [{ color: "#4b5563" }]
                    },
                    {
                        featureType: "water",
                        stylers: [{ color: "#a5d8e6" }]
                    }
                ]
            })
        """)

        val mapInst = jsMap
        val onMapClick: () -> Unit = {
            clearSelection()
            val ui: dynamic = js("window.MtanavUI")
            if (ui != null && ui.setSelectedBusiness != null) {
                js("ui.setSelectedBusiness(null)")
            }
        }
        val onMapIdle: () -> Unit = {
            val ui: dynamic = js("window.MtanavUI")
            if (ui != null && ui.updateNearbyServicesPill != null) {
                js("ui.updateNearbyServicesPill()")
            }
        }
        js("""
            google.maps.event.addListener(mapInst, 'click', onMapClick);
            google.maps.event.addListener(mapInst, 'idle', onMapIdle);
        """)

        // Re-attach user blue dot if location was already acquired before map recreation.
        val cachedLat = lastUserLat
        val cachedLng = lastUserLng
        if (cachedLat != null && cachedLng != null) {
            setUserLocation(cachedLat, cachedLng, lastUserTitle)
        }

        // Bridge used by the HTML/JS UI (mtanav-ui.js) to drive the Kotlin marker layer & camera.
        val updateFn: dynamic = { list: dynamic, mode: dynamic, autoFit: dynamic ->
            val shouldFit = if (autoFit == undefined || autoFit == null) true else autoFit as Boolean
            updateNativeMapMarkersFromJs(list.unsafeCast<Array<dynamic>>(), shouldFit)
        }
        val focusFn: dynamic = { id: dynamic -> focusBusinessById(id) }
        val moveCamFn: dynamic = { cLat: dynamic, cLng: dynamic, cZoom: dynamic ->
            moveCamera((cLat as Number).toDouble(), (cLng as Number).toDouble(), (cZoom as Number).toFloat())
        }
        val fitAllFn: dynamic = {
            val mapI = jsMap
            if (mapI != null && markersMap.isNotEmpty()) {
                val bounds = js("new google.maps.LatLngBounds()")
                markersMap.values.forEach { mk ->
                    js("bounds.extend(mk.getPosition())")
                }
                js("""
                    mapI.fitBounds(bounds, { top: 68, right: 40, bottom: 56, left: 40 });
                    google.maps.event.addListenerOnce(mapI, 'bounds_changed', function() {
                        if (mapI.getZoom() > 16) mapI.setZoom(16);
                    });
                """)
            }
        }
        val setUserLocFn: dynamic = { uLat: dynamic, uLng: dynamic, uTitle: dynamic ->
            setUserLocation((uLat as Number).toDouble(), (uLng as Number).toDouble(), uTitle?.toString() ?: "You are here")
        }
        val clearUserLocFn: dynamic = { clearUserLocation() }
        js("""
            window.mtanavUpdateMapMarkers = updateFn;
            window.mtanavFocusBusiness = focusFn;
            window.mtanavMoveCamera = moveCamFn;
            window.mtanavFitBounds = fitAllFn;
            window.mtanavSetUserLocation = setUserLocFn;
            window.mtanavClearUserLocation = clearUserLocFn;
        """)

        // Hand the map + navigation callbacks to the UI (sidebar / bottom sheet / filter modal / SW-EN toggle).
        val opts: dynamic = js("({})")
        opts.map = mapInst
        opts.apiBase = ApiConfig.getBaseUrl()
        opts.onAuth = onAuthClicked
        opts.onPromotions = onPromotionsClicked
        opts.onJobs = onJobsClicked
        opts.onEarn = onEarnClicked
        opts.onViewShop = { id: dynamic -> onViewShopClicked((id as Number).toLong()) }
        opts.lang = if (MtanavLocale.current == AppLanguage.SW) "sw" else "en"
        opts.authState = initialAuthState
        if (initialFocusBusinessId != null) {
            opts.focusBusinessId = initialFocusBusinessId.toDouble()
        }
        opts.onLangChange = { l: dynamic ->
            MtanavLocale.current = if (l?.toString() == "sw") AppLanguage.SW else AppLanguage.EN
        }
        val ui: dynamic = js("window.MtanavUI")
        ui.init(opts)

        ApiConfig.log("MAP_WEB", "MAP INITIALIZED WITH INTERACTIVE NATIVE HTML SIDEBAR & CONTROL")
    }

    override fun clearMarkers() {
        markersMap.values.forEach { marker ->
            js("""
                if (marker._mtanavRaf) {
                    cancelAnimationFrame(marker._mtanavRaf);
                    marker._mtanavRaf = null;
                }
                marker.setMap(null);
            """)
        }
        markersMap.clear()
        markerPinUrlMap.clear()
        selectedBusinessId = null
        activeInfoWindow?.close()
        activeInfoWindow = null
        val ui: dynamic = js("window.MtanavUI")
        if (ui != null && ui.updateNearbyServicesPill != null) {
            js("ui.updateNearbyServicesPill()")
        }
        ApiConfig.log("MAP_WEB", "MAP MARKERS CLEARED")
    }

    override fun showBusinesses(businesses: List<MapBusiness>) {
        showBusinessesInternal(businesses, autoFit = true)
    }

    private fun showBusinessesInternal(businesses: List<MapBusiness>, autoFit: Boolean) {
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
            bizData.type = business.type
            bizData.category = business.category
            bizData.verified = business.verified
            val infoHtml = ui.buildInfoHtml(bizData) as String

            val pinKind = (ui.resolvePinKind(bizData) as? String) ?: "product"
            val pinUrl = ui.buildPinUrl(pinKind) as String

            val marker = js("""
                new google.maps.Marker({
                    position: { lat: bLat, lng: bLng },
                    map: mapInstance,
                    title: bName,
                    optimized: false,
                    zIndex: 10,
                    icon: {
                        url: pinUrl,
                        scaledSize: new google.maps.Size(38, 48),
                        anchor: new google.maps.Point(19, 46)
                    }
                })
            """)
            js("marker._mtanavScale = 1.0;")

            val infoWindow = js("new google.maps.InfoWindow({ content: infoHtml })")
            val onCloseClick: () -> Unit = {
                if (selectedBusinessId == bId) {
                    resetSelectedMarker()
                    val uiLocal: dynamic = js("window.MtanavUI")
                    if (uiLocal != null && uiLocal.setSelectedBusiness != null) {
                        js("uiLocal.setSelectedBusiness(null)")
                    }
                }
            }
            js("google.maps.event.addListener(infoWindow, 'closeclick', onCloseClick)")

            val onMouseOver: () -> Unit = {
                if (selectedBusinessId != bId) {
                    animateMarkerScale(marker, pinUrl, 1.16, 500)
                }
            }
            js("google.maps.event.addListener(marker, 'mouseover', onMouseOver)")

            val onMouseOut: () -> Unit = {
                if (selectedBusinessId != bId) {
                    animateMarkerScale(marker, pinUrl, 1.0, 10)
                }
            }
            js("google.maps.event.addListener(marker, 'mouseout', onMouseOut)")

            val onMarkerClick: () -> Unit = {
                if (selectedBusinessId != bId) {
                    resetSelectedMarker()
                    selectedBusinessId = bId
                }
                animateMarkerScale(marker, pinUrl, 1.22, 900)

                activeInfoWindow?.close()
                val uiLocal: dynamic = js("window.MtanavUI")
                if (uiLocal != null && uiLocal.buildInfoHtml != null) {
                    infoWindow.setContent(uiLocal.buildInfoHtml(bizData))
                }
                infoWindow.open(mapInstance, marker)
                activeInfoWindow = infoWindow
                onBusinessSelected(business)
                if (uiLocal != null && uiLocal.setSelectedBusiness != null) {
                    val bIdStr = bId.toString()
                    js("uiLocal.setSelectedBusiness(bIdStr)")
                }
                if (uiLocal != null && uiLocal.onMarkerClick != null) {
                    js("uiLocal.onMarkerClick()")
                }

                val viewCallback: dynamic = { onViewShopClicked(bId) }
                val navCallback: dynamic = { onNavigateClicked(business) }
                if (uiLocal != null && uiLocal.wirePopup != null) {
                    uiLocal.wirePopup(bizData, viewCallback, navCallback)
                }
            }
            js("google.maps.event.addListener(marker, 'click', onMarkerClick)")

            markersMap[business.id] = marker
            markerPinUrlMap[business.id] = pinUrl
        }

        ApiConfig.log("MAP_WEB", "MAP MARKERS ADDED: ${validBusinesses.size}")

        if (autoFit) {
            if (validBusinesses.size == 1) {
                val first = validBusinesses.first()
                val fLat = first.latitude
                val fLng = first.longitude
                js("mapInstance.setCenter({ lat: fLat, lng: fLng })")
                js("mapInstance.setZoom(15)")
            } else if (validBusinesses.size > 1) {
                js("""
                    mapInstance.fitBounds(bounds, { top: 68, right: 40, bottom: 56, left: 40 });
                    google.maps.event.addListenerOnce(mapInstance, 'bounds_changed', function() {
                        if (mapInstance.getZoom() > 16) mapInstance.setZoom(16);
                    });
                """)
                ApiConfig.log("MAP_WEB", "MAP FIT BOUNDS")
            }
        }
        if (ui != null && ui.updateNearbyServicesPill != null) {
            js("ui.updateNearbyServicesPill()")
        }
    }

    override fun focusBusiness(business: MapBusiness) {
        if (!business.hasValidCoordinates() || jsMap == null) return
        val mapInstance = jsMap
        val bLat = business.latitude
        val bLng = business.longitude
        js("mapInstance.panTo({ lat: bLat, lng: bLng })")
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
        resetSelectedMarker()
        activeInfoWindow?.close()
        activeInfoWindow = null
    }

    override fun destroy() {
        clearMarkers()
        val uMarker = userLocationMarker
        if (uMarker != null) {
            js("uMarker.setMap(null);")
            userLocationMarker = null
        }
        jsMap = null
    }
}
