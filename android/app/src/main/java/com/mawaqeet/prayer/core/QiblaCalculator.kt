package com.mawaqeet.prayer.core

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object QiblaCalculator {
    private const val KAABA_LAT = 21.422487
    private const val KAABA_LNG = 39.826206
    private const val EARTH_RADIUS_KM = 6371.0

    /**
     * Returns Qibla initial bearing clockwise from true North in degrees [0, 360).
     */
    fun bearingDegrees(latitude: Double, longitude: Double): Double {
        val lat1 = Math.toRadians(latitude)
        val lat2 = Math.toRadians(KAABA_LAT)
        val dLon = Math.toRadians(KAABA_LNG - longitude)

        val y = sin(dLon)
        val x = cos(lat1) * kotlin.math.tan(lat2) - sin(lat1) * cos(dLon)
        var bearing = Math.toDegrees(atan2(y, x))
        bearing = (bearing + 360.0) % 360.0
        return bearing
    }

    /**
     * Returns great-circle distance from given coordinates to the Kaaba in kilometers.
     */
    fun distanceKm(latitude: Double, longitude: Double): Double {
        val dLat = Math.toRadians(KAABA_LAT - latitude)
        val dLon = Math.toRadians(KAABA_LNG - longitude)
        val lat1 = Math.toRadians(latitude)
        val lat2 = Math.toRadians(KAABA_LAT)

        val a = sin(dLat / 2.0) * sin(dLat / 2.0) +
            cos(lat1) * cos(lat2) * sin(dLon / 2.0) * sin(dLon / 2.0)
        val c = 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
        return EARTH_RADIUS_KM * c
    }

    fun cardinalDirectionAr(degrees: Double): String {
        val d = ((degrees % 360.0) + 360.0) % 360.0
        return when {
            d < 22.5 || d >= 337.5 -> "الشمال"
            d < 67.5 -> "الشمال الشرقي"
            d < 112.5 -> "الشرق"
            d < 157.5 -> "الجنوب الشرقي"
            d < 202.5 -> "الجنوب"
            d < 247.5 -> "الجنوب الغربي"
            d < 292.5 -> "الغرب"
            else -> "الشمال الغربي"
        }
    }

    fun shortestAngleDelta(fromDeg: Double, toDeg: Double): Double {
        var delta = (toDeg - fromDeg + 540.0) % 360.0 - 180.0
        if (delta == -180.0) delta = 180.0
        return delta
    }

    @Suppress("unused")
    private const val UNUSED_PI = PI
}
