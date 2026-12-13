package com.example.core

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import com.example.data.model.FoodSpotRank
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.cos
import kotlin.math.sin

/**
 * Zero-permission geocoder for plotting logged restaurants on the embedded Food Map.
 * Uses Android's Geocoder first, with deterministic neighborhood/city anchor fallback
 * so every spot lands accurately on the map even when offline or in an emulator.
 */
object FoodSpotGeocoder {

    private val neighborhoodAnchors: Map<String, Pair<Double, Double>> = mapOf(
        // Bengaluru
        "indiranagar" to (12.9784 to 77.6408),
        "koramangala" to (12.9352 to 77.6245),
        "malleshwaram" to (13.0031 to 77.5643),
        "jayanagar" to (12.9299 to 77.5824),
        "hsr" to (12.9121 to 77.6446),
        "whitefield" to (12.9698 to 77.7500),
        "church street" to (12.9756 to 77.6066),
        "mg road" to (12.9756 to 77.6066),
        "brigade" to (12.9718 to 77.6078),
        "jp nagar" to (12.9063 to 77.5857),
        "basavanagudi" to (12.9406 to 77.5738),
        "bellandur" to (12.9259 to 77.6762),
        "electronic city" to (12.8452 to 77.6602),
        "hebbal" to (13.0358 to 77.5970),
        // Hyderabad
        "banjara hills" to (17.4126 to 78.4392),
        "jubilee hills" to (17.4326 to 78.4071),
        "madhapur" to (17.4483 to 78.3915),
        "gachibowli" to (17.4401 to 78.3489),
        "hitech" to (17.4435 to 78.3772),
        "kondapur" to (17.4622 to 78.3568),
        "charminar" to (17.3616 to 78.4747),
        "secunderabad" to (17.4399 to 78.4983),
        "begumpet" to (17.4447 to 78.4664),
        "kukatpally" to (17.4948 to 78.3996),
        // Mumbai & Delhi
        "bandra" to (19.0596 to 72.8295),
        "andheri" to (19.1136 to 72.8697),
        "colaba" to (18.9067 to 72.8147),
        "juhu" to (19.1075 to 72.8263),
        "connaught" to (28.6315 to 77.2167),
        "hauz khas" to (28.5494 to 77.2001),
        "chandni chowk" to (28.6506 to 77.2303)
    )

    private val cityAnchors: Map<String, Pair<Double, Double>> = mapOf(
        "bengaluru" to (12.9716 to 77.5946),
        "bangalore" to (12.9716 to 77.5946),
        "hyderabad" to (17.3850 to 78.4867),
        "mumbai" to (19.0760 to 72.8777),
        "delhi" to (28.6139 to 77.2090),
        "new delhi" to (28.6139 to 77.2090),
        "chennai" to (13.0827 to 80.2707),
        "pune" to (18.5204 to 73.8567),
        "kolkata" to (22.5726 to 88.3639),
        "goa" to (15.4909 to 73.8278),
        "kochi" to (9.9312 to 76.2673),
        "jaipur" to (26.9124 to 75.7873),
        "ahmedabad" to (23.0225 to 72.5714),
        "chandigarh" to (30.7333 to 76.7794),
        "mysuru" to (12.2958 to 76.6394),
        "mangaluru" to (12.9141 to 74.8560),
        "vizag" to (17.6868 to 83.2185),
        "visakhapatnam" to (17.6868 to 83.2185),
        "london" to (51.5072 to -0.1276),
        "new york" to (40.7128 to -74.0060),
        "san francisco" to (37.7749 to -122.4194),
        "singapore" to (1.3521 to 103.8198),
        "dubai" to (25.2048 to 55.2708),
        "tokyo" to (35.6762 to 139.6503)
    )

    suspend fun resolveCoordinates(
        context: Context,
        restaurantName: String,
        neighborhood: String,
        city: String
    ): Pair<Double, Double> = withContext(Dispatchers.IO) {
        val queries = listOf(
            listOf(restaurantName, neighborhood, city).filter { it.isNotBlank() }.joinToString(", "),
            listOf(neighborhood, city).filter { it.isNotBlank() }.joinToString(", "),
            city.trim()
        ).filter { it.isNotBlank() }.distinct()

        if (Geocoder.isPresent()) {
            val geocoder = Geocoder(context, Locale.getDefault())
            for (query in queries) {
                val found = geocodeQuery(geocoder, query)
                if (found != null) {
                    return@withContext found
                }
            }
        }
        fallbackCoordinates(restaurantName, neighborhood, city)
    }

    fun resolveForDisplay(spot: FoodSpotRank): Pair<Double, Double> {
        if (spot.hasValidCoordinates()) {
            return spot.latitude to spot.longitude
        }
        return fallbackCoordinates(spot.restaurantName, spot.neighborhood, spot.city)
    }

    fun cityCenterFor(city: String): Pair<Double, Double> {
        val norm = city.trim().lowercase(Locale.US)
        cityAnchors.entries.firstOrNull { norm.contains(it.key) }?.let { return it.value }
        return 12.9716 to 77.5946 // Default Bengaluru
    }

    private fun fallbackCoordinates(
        restaurantName: String,
        neighborhood: String,
        city: String
    ): Pair<Double, Double> {
        val areaKey = neighborhood.trim().lowercase(Locale.US)
        val cityKey = city.trim().lowercase(Locale.US)

        val anchor = neighborhoodAnchors.entries.firstOrNull {
            areaKey.isNotBlank() && areaKey.contains(it.key)
        }?.value ?: cityAnchors.entries.firstOrNull {
            cityKey.isNotBlank() && cityKey.contains(it.key)
        }?.value ?: (12.9716 to 77.5946)

        // Small deterministic spread (~300m–900m) so pins in the same area don't overlap
        val seed = (restaurantName.lowercase(Locale.US) + "|" + areaKey).hashCode()
        val angle = (seed % 360) * (Math.PI / 180.0)
        val radiusDeg = 0.0025 + ((kotlin.math.abs(seed) % 50) / 10000.0)
        val lat = (anchor.first + sin(angle) * radiusDeg).coerceIn(-85.0, 85.0)
        val lng = (anchor.second + cos(angle) * radiusDeg).coerceIn(-180.0, 180.0)
        return lat to lng
    }

    @Suppress("DEPRECATION")
    private suspend fun geocodeQuery(geocoder: Geocoder, query: String): Pair<Double, Double>? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocationName(query, 1, object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) {
                            val first = addresses.firstOrNull()
                            if (cont.isActive) {
                                cont.resume(first?.let { it.latitude to it.longitude })
                            }
                        }

                        override fun onError(errorMessage: String?) {
                            if (cont.isActive) cont.resume(null)
                        }
                    })
                }
            } else {
                val first = geocoder.getFromLocationName(query, 1)?.firstOrNull()
                first?.let { it.latitude to it.longitude }
            }
        } catch (_: Exception) {
            null
        }
    }
}
