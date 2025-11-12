package com.example.mypark

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import org.osmdroid.api.IMapController
import org.osmdroid.config.Configuration
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * The main activity of the application.
 * It displays a map, the user's current location, and provides options to park the car or view favorite parking spots.
 * It also detects a shake gesture to initiate the parking process.
 * This activity implements [LocationListener] to receive location updates and [SensorEventListener] to detect shake gestures.
 */
class MainActivity : AppCompatActivity(), LocationListener, SensorEventListener {

    // A unique code to identify the location permission request.
    private val locationPermissionCode = 2

    // Manages location services.
    private lateinit var locationManager: LocationManager

    // Manages device sensors.
    private lateinit var sensorManager: SensorManager
    // The accelerometer sensor.
    private var accelerometer: Sensor? = null
    // The timestamp of the last shake gesture.
    private var lastShake: Long = 0
    // The minimum time interval between two shake gestures.
    private val minimumWaitShake: Long = 1000

    // UI elements
    private lateinit var mainMap: MapView
    private lateinit var locationTextView: TextView
    private lateinit var parkButton: Button
    private lateinit var favouritesButton: Button

    // Map components
    private lateinit var controller: IMapController
    private lateinit var center: GeoPoint
    private lateinit var mark: Marker

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Load OpenStreetMap preferences.
        Configuration.getInstance().load(applicationContext, getSharedPreferences(getString(R.string.app_name), MODE_PRIVATE))

        // Initialize UI elements.
        locationTextView = findViewById(R.id.mainLocationText)
        mainMap = findViewById(R.id.mainMap)
        val (mapController, mapMarker) = MapUtils.setupMap(mainMap, 39.36456735626405, 16.22573181088389)
        controller = mapController
        mark = mapMarker
        center = GeoPoint(39.36456735626405, 16.22573181088389)


        // Set up button click listeners.
        parkButton = findViewById(R.id.parkButton)
        parkButton.setOnClickListener {
            NavigationUtils.startSecondActivity(this, center.latitude, center.longitude)
        }
        favouritesButton = findViewById(R.id.mainFavouritesButton)
        favouritesButton.setOnClickListener {
            NavigationUtils.startFavouritesActivity(this)
        }
    }

    override fun onStart() {
        super.onStart()
        // Initialize location manager and sensor manager.
        setLocationManager()
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_NORMAL)
    }

    /**
     * Initializes the location manager and requests location updates if permissions are granted.
     */
    private fun setLocationManager() {
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val permissionState = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
        if (permissionState != PackageManager.PERMISSION_GRANTED) {
            // Request location permissions if not granted.
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), locationPermissionCode)
        } else {
            // Request location updates if permissions are already granted.
            myRequestLocationUpdates()
        }
    }

    /**
     * Handles the result of the location permission request.
     */
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == locationPermissionCode) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Location permission granted.
                Toast.makeText(this, getString(R.string.location_permission_allowed), Toast.LENGTH_SHORT).show()
                myRequestLocationUpdates()
            } else {
                // Location permission denied.
                Toast.makeText(this, getString(R.string.location_permission_denied), Toast.LENGTH_SHORT).show()
            }
        }
    }

    /**
     * Requests location updates from the appropriate provider (GPS or Network).
     */
    private fun myRequestLocationUpdates() {
        val provider: String = if (isGpsEnabled()) {
            LocationManager.GPS_PROVIDER
        } else {
            LocationManager.NETWORK_PROVIDER
        }
        try {
            val location = locationManager.getLastKnownLocation(provider)
            if (location != null) {
                showLocation(location)
            }
            // Request location updates every 3 seconds or when the location changes by 1 meter.
            locationManager.requestLocationUpdates(provider, 3000, 1f, this)
        } catch (e: SecurityException) {
            Log.e("MainActivity", "SecurityException: ${e.message}")
        }
    }

    /**
     * Checks if GPS is enabled.
     */
    private fun isGpsEnabled(): Boolean {
        return locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
    }

    /**
     * Called when the location has changed.
     */
    override fun onLocationChanged(location: Location) {
        showLocation(location)
    }

    /**
     * Updates the map and the location text view with the new location.
     * @param location The new location.
     */
    private fun showLocation(location: Location) {
        updateLocationTextView(location)
        // Update the map with the new location.
        center = GeoPoint(location.latitude, location.longitude)
        controller.animateTo(center)
        mark.position = center
        mark.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
        mainMap.invalidate()
    }

    /**
     * Updates the location text view with the new coordinates.
     * @param location The new location.
     */
    private fun updateLocationTextView(location: Location) {
        locationTextView.text = buildString {
            append(getString(R.string.latitude))
            append(String.format("%.3f", location.latitude))
            append(getString(R.string.longitude))
            append(String.format("%.3f", location.longitude))
        }
    }

    /**
     * Called when sensor values have changed.
     * Used to detect a shake gesture.
     */
    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_ACCELEROMETER) {
            val now = System.currentTimeMillis()
            if (now < lastShake + minimumWaitShake) {
                return
            }
            lastShake = now
            val acceleration = event.values
            val magnitude = sqrt(acceleration[0].pow(2) + acceleration[1].pow(2) + acceleration[2].pow(2))
            if (magnitude > 18) {
                // Shake detected, show a dialog to ask the user if they want to park.
                val builder = AlertDialog.Builder(this)
                builder.setMessage(getString(R.string.shake_dialog_message))
                builder.setTitle(getString(R.string.shake_dialog_title))
                builder.setCancelable(true)
                builder.setPositiveButton(getString(R.string.yes)) { _, _ ->
                    NavigationUtils.startSecondActivity(this, center.latitude, center.longitude)
                }
                builder.setNegativeButton(getString(R.string.no)) { dialog, _ ->
                    dialog.cancel()
                }
                val alertDialog = builder.create()
                alertDialog.show()
            }
        }
    }

    /**
     * Called when the accuracy of a sensor has changed.
     * This method is not used in this app.
     */
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    /**
     * Unregisters the sensor listener and removes location updates when the activity is stopped.
     */
    override fun onStop() {
        super.onStop()
        sensorManager.unregisterListener(this)
        locationManager.removeUpdates(this)
    }

    /**
     * Resumes location updates and sensor listener when the activity is restarted.
     */
    override fun onRestart() {
        super.onRestart()
        setLocationManager()
        sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_NORMAL)
    }
}
