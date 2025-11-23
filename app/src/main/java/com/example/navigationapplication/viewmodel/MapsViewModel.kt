package com.example.navigationapplication.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.navigationapplication.model.data.RoutePoints
import com.example.navigationapplication.model.repo.GeocodeRepository
import kotlinx.coroutines.launch

class MapsViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = GeocodeRepository(app)

    private val _routePoints = MutableLiveData<RoutePoints?>()
    val routePoints: LiveData<RoutePoints?> = _routePoints

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    fun resolveAddresses(a: String, b: String) {
        _error.value = null
        _routePoints.value = null

        viewModelScope.launch {
            val aRes = repo.geocodeAddress(a)
            val bRes = repo.geocodeAddress(b)
            if (aRes == null || bRes == null) {
                _error.value = "Could not resolve one or both addresses."
            } else {
                _routePoints.value = RoutePoints(aRes, bRes)
            }
        }
    }
}