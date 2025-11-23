package com.example.navigationapplication

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions

import com.example.navigationapplication.viewmodel.MapsViewModel
import android.animation.ValueAnimator
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.viewModels
import androidx.lifecycle.Observer
import com.google.android.gms.maps.model.*
import com.example.navigationapplication.model.data.RoutePoints

class MainActivity : AppCompatActivity() {

    private val viewModel: MapsViewModel by viewModels()

    private var map: GoogleMap? = null
    private var markerA: Marker? = null
    private var markerB: Marker? = null
    private var routePolyline: Polyline? = null
    private var animMarker: Marker? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Add the SupportMapFragment dynamically
        val mapFragment = SupportMapFragment.newInstance()
        supportFragmentManager.beginTransaction()
            .replace(R.id.map_container, mapFragment)
            .commitNow()

        mapFragment.getMapAsync { googleMap ->
            map = googleMap
            setupMap()
        }

        val etA = findViewById<EditText>(R.id.etPointA)
        val etB = findViewById<EditText>(R.id.etPointB)
        val btn = findViewById<Button>(R.id.btnFindRoute)

        // Optional: action on IME search
        etB.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                btn.performClick()
                true
            } else false
        }

        btn.setOnClickListener {
            val aText = etA.text?.toString()?.trim().orEmpty()
            val bText = etB.text?.toString()?.trim().orEmpty()
            if (aText.isEmpty() || bText.isEmpty()) {
                Toast.makeText(this, "Enter both addresses.", Toast.LENGTH_SHORT).show()
            } else {
                viewModel.resolveAddresses(aText, bText)
            }
        }

        viewModel.error.observe(this, Observer { err ->
            err?.let { Toast.makeText(this, it, Toast.LENGTH_SHORT).show() }
        })

        viewModel.routePoints.observe(this, Observer { points ->
            points?.let { renderRoute(it) }
        })
    }

    private fun setupMap() {
        // Center camera over India with zoom 10
        val indiaCenter = LatLng(22.0, 79.0)
        map?.moveCamera(CameraUpdateFactory.newLatLngZoom(indiaCenter, 10f))

        // Optional: Map UI settings
        map?.uiSettings?.isZoomControlsEnabled = true
        map?.isBuildingsEnabled = true
    }

    private fun renderRoute(routePoints: RoutePoints) {
        val a = LatLng(routePoints.pointA.latitude, routePoints.pointA.longitude)
        val b = LatLng(routePoints.pointB.latitude, routePoints.pointB.longitude)

        // Clear previous markers/polyline
        markerA?.remove()
        markerB?.remove()
        animMarker?.remove()
        routePolyline?.remove()

        // Add markers
        markerA = map?.addMarker(
            MarkerOptions()
                .position(a)
                .title("Point A")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_BLUE))
        )
        markerB = map?.addMarker(
            MarkerOptions()
                .position(b)
                .title("Point B")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED))
        )

        // Draw straight polyline between A and B
        routePolyline = map?.addPolyline(
            PolylineOptions()
                .add(a, b)
                .color(0xFF1E88E5.toInt())
                .width(8f)
                .geodesic(true)
        )

        // Fit camera to both markers
        val bounds = LatLngBounds.Builder().include(a).include(b).build()
        map?.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, 120))

        // Animate a traveling marker from A to B
        animateMarkerAlongLine(a, b)
    }

    private fun animateMarkerAlongLine(start: LatLng, end: LatLng) {
        // Create the marker at start
        animMarker = map?.addMarker(
            MarkerOptions()
                .position(start)
                .title("Moving")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN))
        )

        val animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 3500L // 3.5 seconds
            interpolator = android.view.animation.LinearInterpolator()
            addUpdateListener { va ->
                val t = va.animatedValue as Float
                val current = interpolate(t, start, end)
                animMarker?.position = current
                // Optionally rotate based on bearing
                val bearing = bearingBetween(start, end)
                animMarker?.rotation = bearing
            }
        }
        animator.start()
    }

    // Linear interpolation for LatLng
    private fun interpolate(t: Float, a: LatLng, b: LatLng): LatLng {
        val lat = a.latitude + (b.latitude - a.latitude) * t
        val lng = a.longitude + (b.longitude - a.longitude) * t
        return LatLng(lat, lng)
    }

    // Simple bearing computation
    private fun bearingBetween(a: LatLng, b: LatLng): Float {
        val lat1 = Math.toRadians(a.latitude)
        val lon1 = Math.toRadians(a.longitude)
        val lat2 = Math.toRadians(b.latitude)
        val lon2 = Math.toRadians(b.longitude)
        val dLon = lon2 - lon1
        val y = Math.sin(dLon) * Math.cos(lat2)
        val x = Math.cos(lat1) * Math.sin(lat2) -
                Math.sin(lat1) * Math.cos(lat2) * Math.cos(dLon)
        val brng = Math.toDegrees(Math.atan2(y, x))
        return ((brng + 360) % 360).toFloat()
    }
}
