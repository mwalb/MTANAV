package tz.mtanav.map

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.widget.LinearLayout
import android.widget.TextView
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import tz.mtanav.config.ApiConfig
import tz.mtanav.model.MapBusiness
import tz.mtanav.model.hasValidCoordinates

private const val MTANAV_MAP_STYLE_JSON = """
[
  {
    "featureType": "poi.business",
    "stylers": [{ "visibility": "off" }]
  },
  {
    "featureType": "poi.medical",
    "stylers": [{ "visibility": "off" }]
  },
  {
    "featureType": "poi.school",
    "stylers": [{ "visibility": "off" }]
  },
  {
    "featureType": "poi.attraction",
    "stylers": [{ "visibility": "off" }]
  },
  {
    "featureType": "poi.sports_complex",
    "stylers": [{ "visibility": "off" }]
  },
  {
    "featureType": "poi.park",
    "elementType": "labels.icon",
    "stylers": [{ "visibility": "off" }]
  },
  {
    "featureType": "poi.place_of_worship",
    "stylers": [{ "visibility": "on" }, { "saturation": -100 }, { "lightness": 20 }]
  },
  {
    "featureType": "transit.station",
    "stylers": [{ "visibility": "on" }, { "saturation": -90 }, { "lightness": 15 }]
  },
  {
    "featureType": "landscape",
    "stylers": [{ "saturation": -85 }, { "lightness": 10 }]
  },
  {
    "featureType": "road",
    "elementType": "geometry",
    "stylers": [{ "saturation": -100 }, { "lightness": 20 }]
  },
  {
    "featureType": "road",
    "elementType": "labels.text.fill",
    "stylers": [{ "color": "#4b5563" }]
  },
  {
    "featureType": "water",
    "stylers": [{ "color": "#a5d8e6" }]
  }
]
"""

class AndroidNativeMapController(
    private val context: Context,
    private val onBusinessSelected: (MapBusiness) -> Unit,
    private val onViewShopClicked: (Long) -> Unit,
    private val onNavigateClicked: (MapBusiness) -> Unit,
    private val onMapClicked: () -> Unit = {},
    private val onHiddenServicesCountChanged: (Int) -> Unit = {}
) : NativeMapController {

    private var googleMap: GoogleMap? = null
    private val markerMap = mutableMapOf<Marker, MapBusiness>()
    private val clusterMarkerTargets = mutableMapOf<Marker, Pair<LatLng, Int>>()
    private val pinBitmapCache = mutableMapOf<String, BitmapDescriptor>()
    private val clusterBitmapCache = mutableMapOf<String, BitmapDescriptor>()
    private var currentBusinesses: List<MapBusiness> = emptyList()
    private var selectedBusinessId: Long? = null
    private var activeListingMode: String = "all"
    private var userLocationMarker: Marker? = null
    private var cachedUserLocation: Pair<Double, Double>? = null
    private var userDotIcon: BitmapDescriptor? = null

    private val serviceCategoryIds = setOf(
        "health", "garage", "salon", "repair", "financial", "delivery", "homelaundry", "printing", "fundi", "education"
    )

    fun setActiveListingMode(mode: String) {
        activeListingMode = mode.lowercase()
    }

    override fun setMapType(isSatellite: Boolean) {
        googleMap?.mapType = if (isSatellite) com.google.android.gms.maps.GoogleMap.MAP_TYPE_HYBRID else com.google.android.gms.maps.GoogleMap.MAP_TYPE_NORMAL
    }

    fun setUserLocation(location: Pair<Double, Double>?) {
        cachedUserLocation = location
        val map = googleMap ?: return
        if (location == null) {
            userLocationMarker?.remove()
            userLocationMarker = null
            return
        }
        val latLng = LatLng(location.first, location.second)
        val icon = userDotIcon ?: createUserDotIcon().also { userDotIcon = it }
        val existing = userLocationMarker
        if (existing == null) {
            userLocationMarker = map.addMarker(
                MarkerOptions()
                    .position(latLng)
                    .title("You are here")
                    .icon(icon)
                    .anchor(0.5f, 0.5f)
                    .zIndex(20f)
            )
        } else {
            existing.position = latLng
        }
    }

    private fun resolvePinKind(business: MapBusiness): String {
        return when (business.type.lowercase()) {
            "service", "services" -> "service"
            "product", "products" -> "product"
            "both" -> when (activeListingMode) {
                "service", "services" -> "service"
                "product", "products" -> "product"
                else -> if (serviceCategoryIds.contains(business.category?.lowercase())) "service" else "product"
            }
            else -> "product"
        }
    }

    private fun getPinIcon(pinKind: String, selected: Boolean): BitmapDescriptor {
        val key = "$pinKind|$selected"
        return pinBitmapCache.getOrPut(key) {
            createTeardropPinIcon(isService = pinKind == "service", selected = selected)
        }
    }

    private fun createTeardropPinIcon(isService: Boolean, selected: Boolean): BitmapDescriptor {
        val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
        val scale = if (selected) 1.22f else 1.0f
        val width = (40f * density * scale).toInt().coerceAtLeast(40)
        val height = (50f * density * scale).toInt().coerceAtLeast(50)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val sx = width / 40f
        val sy = height / 50f

        // Soft drop shadow
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(72, 0, 0, 0)
            style = Paint.Style.FILL
        }
        canvas.drawOval(RectF(13f * sx, 43.5f * sy, 27f * sx, 48.8f * sy), shadowPaint)

        // Teardrop path matching Web SVG
        val pinPath = Path().apply {
            moveTo(20f * sx, 2.5f * sy)
            cubicTo(11.4f * sx, 2.5f * sy, 4.5f * sx, 9.4f * sy, 4.5f * sx, 18f * sy)
            cubicTo(4.5f * sx, 29.4f * sy, 20f * sx, 45.5f * sy, 20f * sx, 45.5f * sy)
            cubicTo(20f * sx, 45.5f * sy, 35.5f * sx, 29.4f * sy, 35.5f * sx, 18f * sy)
            cubicTo(35.5f * sx, 9.4f * sy, 28.6f * sx, 2.5f * sy, 20f * sx, 2.5f * sy)
            close()
        }

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(if (isService) "#D97706" else "#0F4C3A")
            style = Paint.Style.FILL
        }
        canvas.drawPath(pinPath, fillPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 2.5f * sx
            strokeJoin = Paint.Join.ROUND
        }
        canvas.drawPath(pinPath, borderPaint)

        // White outline glyph inside pin
        val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 1.9f * sx
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        if (!isService) {
            // Shopping bag outline
            val bag = Path().apply {
                moveTo(14.5f * sx, 14f * sy)
                lineTo(13f * sx, 16.3f * sy)
                lineTo(13f * sx, 24f * sy)
                quadTo(13f * sx, 25.5f * sy, 14.5f * sx, 25.5f * sy)
                lineTo(25.5f * sx, 25.5f * sy)
                quadTo(27f * sx, 25.5f * sy, 27f * sx, 24f * sy)
                lineTo(27f * sx, 16.3f * sy)
                lineTo(25.5f * sx, 14f * sy)
                close()
            }
            canvas.drawPath(bag, iconPaint)
            canvas.drawLine(13f * sx, 16.3f * sy, 27f * sx, 16.3f * sy, iconPaint)
            canvas.drawArc(RectF(16.6f * sx, 17.5f * sy, 23.4f * sx, 22.3f * sy), 0f, 180f, false, iconPaint)
        } else {
            // Wrench outline
            val wrench = Path().apply {
                moveTo(22.2f * sx, 13.8f * sy)
                lineTo(23.5f * sx, 15.1f * sy)
                lineTo(25.8f * sx, 13f * sy)
                quadTo(27.1f * sx, 16.5f * sy, 24.4f * sx, 19.1f * sy)
                quadTo(22.2f * sx, 20.6f * sy, 19.8f * sx, 19.8f * sy)
                lineTo(15.2f * sx, 24.4f * sy)
                quadTo(13.8f * sx, 25.3f * sy, 13.0f * sx, 24.4f * sy)
                quadTo(12.2f * sx, 23.6f * sy, 13.1f * sx, 22.2f * sy)
                lineTo(17.7f * sx, 17.6f * sy)
                quadTo(16.9f * sx, 15.2f * sy, 18.4f * sx, 13.0f * sy)
                quadTo(21.0f * sx, 10.6f * sy, 24.2f * sx, 11.7f * sy)
                lineTo(22.2f * sx, 13.8f * sy)
                close()
            }
            canvas.drawPath(wrench, iconPaint)
        }

        return BitmapDescriptorFactory.fromBitmap(bitmap)
    }

    private fun createUserDotIcon(): BitmapDescriptor {
        val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
        val size = (36f * density).toInt().coerceAtLeast(36)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val c = size / 2f

        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(56, 59, 130, 246)
            style = Paint.Style.FILL
        }
        canvas.drawCircle(c, c, size * 0.42f, haloPaint)

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2563EB")
            style = Paint.Style.FILL
        }
        canvas.drawCircle(c, c, size * 0.21f, dotPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = size * 0.08f
        }
        canvas.drawCircle(c, c, size * 0.21f, borderPaint)

        return BitmapDescriptorFactory.fromBitmap(bitmap)
    }

    private fun getClusterIcon(count: Int, allServices: Boolean): BitmapDescriptor {
        val key = "$count|$allServices"
        return clusterBitmapCache.getOrPut(key) {
            val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
            val dpSize = when {
                count >= 50 -> 52f
                count >= 10 -> 46f
                else -> 40f
            }
            val size = (dpSize * density).toInt().coerceAtLeast(40)
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val cx = size / 2f
            val cy = size / 2f

            val fillHex = if (allServices) "#D97706" else "#0F4C3A"
            val ringHex = if (allServices) "#FEF3C7" else "#F59E0B"

            val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor(ringHex)
                alpha = 82
                style = Paint.Style.FILL
            }
            canvas.drawCircle(cx, cy, cx - 2f * density, haloPaint)

            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor(fillHex)
                style = Paint.Style.FILL
            }
            canvas.drawCircle(cx, cy, cx - 5f * density, fillPaint)

            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor(ringHex)
                style = Paint.Style.STROKE
                strokeWidth = 2.6f * density
            }
            canvas.drawCircle(cx, cy, cx - 5f * density, strokePaint)

            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
                textSize = (if (count >= 100) 13f else if (count >= 10) 14f else 15f) * density
            }
            val textY = cy - (textPaint.descent() + textPaint.ascent()) / 2f
            canvas.drawText(count.toString(), cx, textY, textPaint)

            BitmapDescriptorFactory.fromBitmap(bitmap)
        }
    }

    private fun updateMarkerSelectionVisual(nextSelectedId: Long?) {
        selectedBusinessId = nextSelectedId
        markerMap.forEach { (marker, biz) ->
            val isSel = nextSelectedId != null && biz.id == nextSelectedId
            val kind = resolvePinKind(biz)
            marker.setIcon(getPinIcon(kind, isSel))
            marker.zIndex = if (isSel) 10f else 1f
        }
    }

    fun attachGoogleMap(map: GoogleMap) {
        this.googleMap = map
        map.setMapStyle(MapStyleOptions(MTANAV_MAP_STYLE_JSON))
        map.setOnPoiClickListener { /* Disable default Google POI clicks */ }
        googleMap?.uiSettings?.apply {
            isZoomControlsEnabled = false
            isMyLocationButtonEnabled = false
            isCompassEnabled = false
            isMapToolbarEnabled = false
        }

        googleMap?.setInfoWindowAdapter(object : GoogleMap.InfoWindowAdapter {
            override fun getInfoWindow(marker: Marker): android.view.View? = null

            @SuppressLint("SetTextI18n")
            override fun getInfoContents(marker: Marker): android.view.View {
                val business = markerMap[marker]

                val layout = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(24, 20, 24, 20)
                    setBackgroundColor(Color.WHITE)
                }

                val titleView = TextView(context).apply {
                    val badge = if (business?.verified == true) "  ✓" else ""
                    val tuma = if (business?.shipsNationwide == true) "  📦 Tuma Mkoani" else ""
                    text = "${business?.name ?: marker.title ?: ""}$badge$tuma"
                    textSize = 14f
                    setTextColor(Color.parseColor("#0F4C3A"))
                    setTypeface(null, android.graphics.Typeface.BOLD)
                }
                layout.addView(titleView)

                val detailsText = if (business != null) {
                    "⭐ ${business.rating} (${business.reviewCount}) • ${business.address}"
                } else {
                    marker.snippet ?: ""
                }
                val subtitleView = TextView(context).apply {
                    text = detailsText
                    textSize = 12f
                    setTextColor(Color.parseColor("#64748B"))
                    setPadding(0, 4, 0, 4)
                }
                layout.addView(subtitleView)

                val itemName = business?.matchingProduct ?: business?.matchingService
                if (!itemName.isNullOrBlank()) {
                    val priceSuffix = business?.price?.let { p ->
                        if (p > 0.0) " • TSh ${p.toLong()}" else ""
                    } ?: ""
                    val itemView = TextView(context).apply {
                        text = "$itemName$priceSuffix"
                        textSize = 11.5f
                        setTextColor(Color.parseColor("#16614B"))
                        setTypeface(null, android.graphics.Typeface.BOLD)
                    }
                    layout.addView(itemView)
                }

                return layout
            }
        })

        googleMap?.setOnMarkerClickListener { marker ->
            val clusterTarget = clusterMarkerTargets[marker]
            if (clusterTarget != null) {
                val map = googleMap
                if (map != null) {
                    val nextZoom = (map.cameraPosition.zoom + 2f).coerceAtMost(15f)
                    map.animateCamera(CameraUpdateFactory.newLatLngZoom(clusterTarget.first, nextZoom))
                }
                return@setOnMarkerClickListener true
            }
            val business = markerMap[marker] ?: return@setOnMarkerClickListener true
            updateMarkerSelectionVisual(business.id)
            onBusinessSelected(business)
            // Compose MapMarkerPopupCard renders the rich interactive popup with WhatsApp/Call/Navigate/View Shop
            true
        }

        googleMap?.setOnInfoWindowClickListener { marker ->
            val business = markerMap[marker]
            if (business != null) {
                onViewShopClicked(business.id)
            }
        }

        googleMap?.setOnMapClickListener {
            clearSelection()
            onMapClicked()
        }

        googleMap?.setOnCameraIdleListener {
            renderClusteredMarkers()
            notifyHiddenServicesCount()
        }

        cachedUserLocation?.let { setUserLocation(it) }
        ApiConfig.log("MAP_ANDROID", "MAP INITIALIZED")
    }

    private fun notifyHiddenServicesCount() {
        val map = googleMap ?: return
        if (activeListingMode == "product" || activeListingMode == "products") {
            onHiddenServicesCountChanged(0)
            return
        }
        val bounds = try {
            map.projection.visibleRegion.latLngBounds
        } catch (_: Throwable) {
            return
        }
        val hiddenCount = markerMap.entries.count { (marker, biz) ->
            val isSrv = biz.type.equals("service", ignoreCase = true) ||
                biz.type.equals("both", ignoreCase = true) ||
                resolvePinKind(biz) == "service"
            isSrv && !bounds.contains(marker.position)
        }
        onHiddenServicesCountChanged(hiddenCount)
    }

    override fun initialize() {
        ApiConfig.log("MAP_ANDROID", "MAP INIT START")
    }

    override fun clearMarkers() {
        // Remove business & cluster markers individually so the blue user GPS dot stays intact.
        markerMap.keys.forEach { it.remove() }
        markerMap.clear()
        clusterMarkerTargets.keys.forEach { it.remove() }
        clusterMarkerTargets.clear()
        currentBusinesses = emptyList()
        selectedBusinessId = null
        ApiConfig.log("MAP_ANDROID", "MAP MARKERS CLEARED")
    }

    private fun clearRenderedPinsOnly() {
        markerMap.keys.forEach { it.remove() }
        markerMap.clear()
        clusterMarkerTargets.keys.forEach { it.remove() }
        clusterMarkerTargets.clear()
    }

    private fun renderClusteredMarkers() {
        val map = googleMap ?: return
        clearRenderedPinsOnly()
        val list = currentBusinesses
        if (list.isEmpty()) return

        val zoom = map.cameraPosition.zoom
        if (zoom >= 14f || list.size <= 1) {
            list.forEach { business ->
                val latLng = LatLng(business.latitude, business.longitude)
                val pinKind = resolvePinKind(business)
                val isSel = selectedBusinessId != null && selectedBusinessId == business.id
                val marker = map.addMarker(
                    MarkerOptions()
                        .position(latLng)
                        .title(business.name)
                        .snippet(business.address)
                        .icon(getPinIcon(pinKind, selected = isSel))
                        .anchor(0.5f, 0.92f)
                        .zIndex(if (isSel) 10f else 1f)
                )
                if (marker != null) {
                    markerMap[marker] = business
                }
            }
            return
        }

        val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
        val clusterPx = 56f * density
        val projection = map.projection
        val points = list.map { b -> projection.toScreenLocation(LatLng(b.latitude, b.longitude)) }
        val used = BooleanArray(list.size)

        for (i in list.indices) {
            if (used[i]) continue
            used[i] = true
            val group = mutableListOf(list[i])
            val p0 = points[i]
            for (j in i + 1 until list.size) {
                if (used[j]) continue
                val pj = points[j]
                val dx = (pj.x - p0.x).toFloat()
                val dy = (pj.y - p0.y).toFloat()
                if (dx * dx + dy * dy <= clusterPx * clusterPx) {
                    used[j] = true
                    group.add(list[j])
                }
            }

            if (group.size == 1) {
                val b = group.first()
                val pinKind = resolvePinKind(b)
                val isSel = selectedBusinessId != null && selectedBusinessId == b.id
                val marker = map.addMarker(
                    MarkerOptions()
                        .position(LatLng(b.latitude, b.longitude))
                        .title(b.name)
                        .snippet(b.address)
                        .icon(getPinIcon(pinKind, selected = isSel))
                        .anchor(0.5f, 0.92f)
                        .zIndex(if (isSel) 10f else 1f)
                )
                if (marker != null) markerMap[marker] = b
            } else {
                val avgLat = group.map { it.latitude }.average()
                val avgLng = group.map { it.longitude }.average()
                val center = LatLng(avgLat, avgLng)
                val allServices = group.all { resolvePinKind(it) == "service" }
                val cMarker = map.addMarker(
                    MarkerOptions()
                        .position(center)
                        .icon(getClusterIcon(group.size, allServices))
                        .anchor(0.5f, 0.5f)
                        .zIndex(15f)
                )
                if (cMarker != null) {
                    clusterMarkerTargets[cMarker] = center to group.size
                }
            }
        }
    }

    override fun showBusinesses(businesses: List<MapBusiness>) {
        showBusinesses(businesses, autoFit = false)
    }

    fun showBusinesses(businesses: List<MapBusiness>, autoFit: Boolean) {
        clearMarkers()

        val validBusinesses = businesses.filter { it.hasValidCoordinates() }
        val map = googleMap ?: return
        if (validBusinesses.isEmpty()) return

        currentBusinesses = validBusinesses
        val builder = LatLngBounds.Builder()
        validBusinesses.forEach { builder.include(LatLng(it.latitude, it.longitude)) }

        renderClusteredMarkers()
        ApiConfig.log("MAP_ANDROID", "MAP MARKERS ADDED: ${validBusinesses.size}")

        if (autoFit) {
            if (validBusinesses.size == 1) {
                val single = validBusinesses.first()
                map.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(single.latitude, single.longitude), 15f))
            } else {
                val bounds = builder.build()
                map.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, 100))
                ApiConfig.log("MAP_ANDROID", "MAP FIT BOUNDS")
            }
        }
        notifyHiddenServicesCount()
    }

    override fun focusBusiness(business: MapBusiness) {
        if (!business.hasValidCoordinates()) return
        val map = googleMap ?: return
        val latLng = LatLng(business.latitude, business.longitude)
        map.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, 16f))
        showBusinessInfo(business)
    }

    override fun fitBusinesses(businesses: List<MapBusiness>) {
        val valid = businesses.filter { it.hasValidCoordinates() }
        val map = googleMap ?: return
        if (valid.isEmpty()) return
        if (valid.size == 1) {
            focusBusiness(valid.first())
            return
        }
        val builder = LatLngBounds.Builder()
        valid.forEach { builder.include(LatLng(it.latitude, it.longitude)) }
        map.animateCamera(CameraUpdateFactory.newLatLngBounds(builder.build(), 100))
    }

    override fun moveCamera(latitude: Double, longitude: Double, zoom: Float) {
        googleMap?.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(latitude, longitude), zoom))
    }

    override fun showBusinessInfo(business: MapBusiness) {
        updateMarkerSelectionVisual(business.id)
        markerMap.entries.firstOrNull { it.value.id == business.id }?.key?.showInfoWindow()
    }

    override fun clearSelection() {
        updateMarkerSelectionVisual(null)
        markerMap.keys.forEach { it.hideInfoWindow() }
    }

    override fun destroy() {
        clearMarkers()
        userLocationMarker?.remove()
        userLocationMarker = null
        googleMap = null
    }
}
