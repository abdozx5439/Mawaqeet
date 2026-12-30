package com.mawaqeet.prayer.core

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Raw address fields extracted from Android's Geocoder Address.
 */
data class RawGeocodedAddress(
    val subLocality: String? = null,
    val locality: String? = null,
    val subAdminArea: String? = null,
    val adminArea: String? = null,
    val countryName: String? = null,
    val featureName: String? = null,
    val thoroughfare: String? = null
)

data class ResolvedLocationLabel(
    val displayName: String,
    val regionSubtitle: String
)

/**
 * Resolves the most accurate human-readable Arabic location label
 * prioritizing neighborhood/district (حي/منطقة) and city/town (مدينة/مركز)
 * instead of stopping at the governorate (محافظة).
 */
object LocationLabelResolver {

    private val PLUS_CODE_REGEX = Regex("^[A-Z0-9]{2,8}\\+[A-Z0-9]{2,4}$", RegexOption.IGNORE_CASE)
    private val ONLY_DIGITS_OR_PUNCT_REGEX = Regex("^[\\d\\s\\-.,/]+$")
    private val GOVERNORATE_PREFIX_REGEX = Regex("^(محافظة|ولاية|إمارة|منطقة|إقليم)\\s+")
    private val GENERIC_ROAD_REGEX = Regex(
        "^(unnamed road|طريق بدون اسم|شارع بدون اسم|غير مسمى)$",
        RegexOption.IGNORE_CASE
    )
    private val QISM_PREFIX_REGEX = Regex("^(قسم\\s+(أول|اول|ثان|ثاني|ثالث|رابع)?\\s*)", RegexOption.IGNORE_CASE)

    fun resolve(
        candidates: List<RawGeocodedAddress>,
        latitude: Double,
        longitude: Double,
        knownCities: List<CityOption> = CitiesData.cities
    ): ResolvedLocationLabel {
        // Score candidates by specificity (preferring subLocality, then locality, then subAdminArea)
        val bestCandidate = candidates
            .map { cleanAddress(it) }
            .maxByOrNull { specificityScore(it) }

        val nearestKnown = findNearestCity(latitude, longitude, knownCities, maxDistanceKm = 18.0)

        if (bestCandidate != null) {
            val district = bestCandidate.subLocality
            val city = bestCandidate.locality
            val subAdmin = bestCandidate.subAdminArea
            val admin = bestCandidate.adminArea
            val country = bestCandidate.countryName.orEmpty()

            // Prefer neighborhood/district first, then city/town, then subAdminArea (cleaned)
            val primary = when {
                district != null -> district
                city != null && !looksLikeGovernorateOnly(city, admin) -> city
                subAdmin != null && !looksLikeGovernorateOnly(subAdmin, admin) -> cleanSubAdminLabel(subAdmin)
                nearestKnown != null -> nearestKnown.nameAr
                city != null -> city
                subAdmin != null -> cleanSubAdminLabel(subAdmin)
                admin != null -> stripGovernoratePrefix(admin)
                else -> "موقعي الحالي"
            }

            // Build informative secondary label: e.g. "القاهرة، مصر" or "الجيزة، مصر"
            val parentParts = buildList {
                if (city != null && !isSamePlace(city, primary)) {
                    add(stripGovernoratePrefix(city))
                } else if (subAdmin != null && !isSamePlace(cleanSubAdminLabel(subAdmin), primary)) {
                    val cleanedSub = cleanSubAdminLabel(subAdmin)
                    if (!looksLikeGovernorateOnly(cleanedSub, admin)) {
                        add(cleanedSub)
                    }
                }
                if (admin != null) {
                    val cleanAdmin = stripGovernoratePrefix(admin)
                    if (!isSamePlace(cleanAdmin, primary) && none { isSamePlace(it, cleanAdmin) }) {
                        add(cleanAdmin)
                    }
                }
                if (country.isNotBlank() && none { isSamePlace(it, country) }) {
                    add(country)
                }
            }

            val subtitle = if (parentParts.isNotEmpty()) {
                parentParts.take(2).joinToString("، ")
            } else {
                nearestKnown?.let {
                    listOfNotNull(
                        it.areaAr.takeIf { a -> a.isNotBlank() && !isSamePlace(a, primary) },
                        it.countryAr.takeIf { c -> c.isNotBlank() }
                    ).joinToString("، ")
                }.orEmpty()
            }

            return ResolvedLocationLabel(displayName = primary, regionSubtitle = subtitle)
        }

        // Offline fallback using expanded local districts/cities database
        if (nearestKnown != null) {
            val subtitle = listOfNotNull(
                nearestKnown.areaAr.takeIf { it.isNotBlank() && !isSamePlace(it, nearestKnown.nameAr) },
                nearestKnown.countryAr.takeIf { it.isNotBlank() }
            ).joinToString("، ")
            return ResolvedLocationLabel(displayName = nearestKnown.nameAr, regionSubtitle = subtitle)
        }

        return ResolvedLocationLabel(displayName = "موقعي الحالي", regionSubtitle = "")
    }

    private fun cleanAddress(raw: RawGeocodedAddress): RawGeocodedAddress = RawGeocodedAddress(
        subLocality = sanitize(raw.subLocality),
        locality = sanitize(raw.locality),
        subAdminArea = sanitize(raw.subAdminArea),
        adminArea = sanitize(raw.adminArea),
        countryName = sanitize(raw.countryName),
        featureName = sanitize(raw.featureName),
        thoroughfare = sanitize(raw.thoroughfare)
    )

    private fun sanitize(value: String?): String? {
        val trimmed = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (PLUS_CODE_REGEX.matches(trimmed)) return null
        if (ONLY_DIGITS_OR_PUNCT_REGEX.matches(trimmed)) return null
        if (GENERIC_ROAD_REGEX.matches(trimmed)) return null
        return trimmed
    }

    private fun specificityScore(addr: RawGeocodedAddress): Int {
        var score = 0
        if (addr.subLocality != null) score += 100
        if (addr.locality != null) score += 40
        if (addr.subAdminArea != null) score += 20
        if (addr.adminArea != null) score += 5
        if (addr.countryName != null) score += 2
        return score
    }

    private fun stripGovernoratePrefix(name: String): String =
        name.replace(GOVERNORATE_PREFIX_REGEX, "").trim().ifEmpty { name.trim() }

    private fun cleanSubAdminLabel(name: String): String {
        val withoutGov = stripGovernoratePrefix(name)
        val withoutQism = withoutGov.replace(QISM_PREFIX_REGEX, "").trim()
        return withoutQism.ifEmpty { withoutGov }
    }

    private fun looksLikeGovernorateOnly(candidate: String, adminArea: String?): Boolean {
        if (adminArea == null) return false
        return isSamePlace(stripGovernoratePrefix(candidate), stripGovernoratePrefix(adminArea))
    }

    private fun isSamePlace(a: String, b: String): Boolean {
        val na = normalizeArabic(stripGovernoratePrefix(a))
        val nb = normalizeArabic(stripGovernoratePrefix(b))
        return na == nb || (na.length >= 4 && nb.length >= 4 && (na.contains(nb) || nb.contains(na)))
    }

    private fun normalizeArabic(text: String): String = text
        .trim()
        .lowercase()
        .replace('أ', 'ا')
        .replace('إ', 'ا')
        .replace('آ', 'ا')
        .replace('ة', 'ه')
        .replace('ى', 'ي')

    fun findNearestCity(
        latitude: Double,
        longitude: Double,
        cities: List<CityOption>,
        maxDistanceKm: Double = 25.0
    ): CityOption? {
        var best: CityOption? = null
        var bestDist = Double.MAX_VALUE
        for (city in cities) {
            val d = haversineKm(latitude, longitude, city.latitude, city.longitude)
            if (d < bestDist) {
                bestDist = d
                best = city
            }
        }
        return if (bestDist <= maxDistanceKm) best else null
    }

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = (lat2 - lat1) * PI / 180.0
        val dLon = (lon2 - lon1) * PI / 180.0
        val a = sin(dLat / 2.0) * sin(dLat / 2.0) +
            cos(lat1 * PI / 180.0) * cos(lat2 * PI / 180.0) *
            sin(dLon / 2.0) * sin(dLon / 2.0)
        val c = 2.0 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
        return r * c
    }
}
