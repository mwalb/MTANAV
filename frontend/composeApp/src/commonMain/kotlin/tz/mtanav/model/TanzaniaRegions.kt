package tz.mtanav.model

data class TzRegion(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val zoom: Float = 12f,
    val districts: List<String> = emptyList()
)

object TanzaniaRegions {
    const val ALL_TANZANIA_LAT = -6.3690
    const val ALL_TANZANIA_LNG = 34.8888
    const val ALL_TANZANIA_ZOOM = 6f

    const val FALLBACK_CENTER_LAT = -6.8182
    const val FALLBACK_CENTER_LNG = 39.2778

    val regions: List<TzRegion> = listOf(
        TzRegion(
            name = "Dar es Salaam",
            latitude = -6.8182,
            longitude = 39.2778,
            zoom = 12f,
            districts = listOf("Ilala", "Kinondoni", "Temeke", "Ubungo", "Kigamboni")
        ),
        TzRegion(
            name = "Arusha",
            latitude = -3.3869,
            longitude = 36.6830,
            zoom = 12f,
            districts = listOf("Arusha City", "Arusha DC", "Meru", "Monduli", "Karatu", "Longido", "Ngorongoro")
        ),
        TzRegion(
            name = "Mwanza",
            latitude = -2.5164,
            longitude = 32.9175,
            zoom = 12f,
            districts = listOf("Nyamagana", "Ilemela", "Magu", "Misungwi", "Sengerema", "Ukerewe", "Kwimba")
        ),
        TzRegion(
            name = "Dodoma",
            latitude = -6.1630,
            longitude = 35.7516,
            zoom = 12f,
            districts = listOf("Dodoma City", "Chamwino", "Kondoa", "Kongwa", "Mpwapwa", "Bahi", "Chemba")
        ),
        TzRegion(
            name = "Mbeya",
            latitude = -8.9094,
            longitude = 33.4608,
            zoom = 12f,
            districts = listOf("Mbeya City", "Mbeya DC", "Rungwe", "Kyela", "Mbarali", "Chunya")
        ),
        TzRegion(
            name = "Morogoro",
            latitude = -6.8278,
            longitude = 37.6591,
            zoom = 12f,
            districts = listOf("Morogoro Municipal", "Kilosa", "Kilombero", "Mvomero", "Ulanga", "Gairo")
        ),
        TzRegion(
            name = "Tanga",
            latitude = -5.0689,
            longitude = 39.0988,
            zoom = 12f,
            districts = listOf("Tanga City", "Muheza", "Korogwe", "Lushoto", "Handeni", "Pangani")
        ),
        TzRegion(
            name = "Zanzibar",
            latitude = -6.1659,
            longitude = 39.2026,
            zoom = 11f,
            districts = listOf("Mjini Magharibi", "Stone Town", "Kaskazini Unguja", "Kusini Unguja", "Pemba")
        ),
        TzRegion(
            name = "Kilimanjaro",
            latitude = -3.3398,
            longitude = 37.3407,
            zoom = 12f,
            districts = listOf("Moshi Municipal", "Moshi DC", "Hai", "Siha", "Rombo", "Mwanga", "Same")
        ),
        TzRegion(
            name = "Iringa",
            latitude = -7.7700,
            longitude = 35.6900,
            zoom = 12f,
            districts = listOf("Iringa Municipal", "Iringa DC", "Kilolo", "Mufindi", "Mafinga")
        ),
        TzRegion(
            name = "Tabora",
            latitude = -5.0162,
            longitude = 32.8266,
            zoom = 12f,
            districts = listOf("Tabora Municipal", "Nzega", "Igunga", "Uyui", "Urambo", "Sikonge")
        ),
        TzRegion(
            name = "Kahama/Shinyanga",
            latitude = -3.8375,
            longitude = 32.6000,
            zoom = 11f,
            districts = listOf("Kahama Municipal", "Shinyanga Municipal", "Shinyanga DC", "Kishapu", "Msalala", "Ushetu")
        ),
        TzRegion(
            name = "Mtwara",
            latitude = -10.2736,
            longitude = 40.1828,
            zoom = 12f,
            districts = listOf("Mtwara Municipal", "Masasi", "Newala", "Tandahimba", "Nanyumbu")
        ),
        TzRegion(
            name = "Kigoma",
            latitude = -4.8769,
            longitude = 29.6267,
            zoom = 12f,
            districts = listOf("Kigoma-Ujiji", "Kasulu", "Kibondo", "Kakonko", "Uvinza", "Buhigwe")
        )
    )

    val regionNames: List<String> = regions.map { it.name }

    fun findByName(name: String?): TzRegion? {
        val raw = name?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val lower = raw.lowercase()
        regions.firstOrNull { it.name.equals(raw, ignoreCase = true) }?.let { return it }
        return when {
            lower.contains("dar") -> regions.firstOrNull { it.name == "Dar es Salaam" }
            lower.contains("kahama") || lower.contains("shinyanga") -> regions.firstOrNull { it.name == "Kahama/Shinyanga" }
            lower.contains("moshi") -> regions.firstOrNull { it.name == "Kilimanjaro" }
            lower.contains("stone town") || lower.contains("unguja") || lower.contains("pemba") ->
                regions.firstOrNull { it.name == "Zanzibar" }
            else -> regions.firstOrNull { r ->
                lower.contains(r.name.lowercase()) || r.name.lowercase().contains(lower)
            }
        }
    }

    fun normalizeRegionName(raw: String?, fallback: String = "Dar es Salaam"): String {
        return findByName(raw)?.name ?: fallback
    }

    fun districtsFor(regionName: String?): List<String> {
        val found = findByName(regionName)
        return found?.districts ?: regions.first().districts
    }

    fun matchesRegion(regionFilter: String?, city: String?, region: String?, address: String?): Boolean {
        val raw = regionFilter?.trim()?.takeIf {
            it.isNotEmpty() && !it.equals("All Regions", ignoreCase = true) && !it.equals("All Tanzania", ignoreCase = true)
        } ?: return true
        val req = raw.lowercase()
        val combined = listOfNotNull(city, region, address).joinToString(" ").lowercase()
        if (combined.contains(req)) return true
        if (req.contains("/")) {
            return req.split("/").map { it.trim() }.any { it.isNotEmpty() && combined.contains(it) }
        }
        return false
    }
}
