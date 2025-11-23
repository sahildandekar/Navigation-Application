package com.example.navigationapplication.model.repo

import android.content.Context
import android.location.Geocoder
import com.example.navigationapplication.model.data.AddressResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

class GeocodeRepository(private val context: Context) {

    suspend fun geocodeAddress(address: String): AddressResult? = withContext(Dispatchers.IO) {
        try {
            val geocoder = Geocoder(context, Locale.getDefault())
            val results = geocoder.getFromLocationName(address, 1)
            val item = results?.firstOrNull() ?: return@withContext null
            AddressResult(
                query = address,
                latitude = item.latitude,
                longitude = item.longitude
            )
        } catch (e: Exception) {
            null
        }
    }
}
