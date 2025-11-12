package com.example.mypark

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.osmdroid.api.IMapController
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

/**
 * This activity displays the parked location on a map.
 * It provides options to navigate to the parked location or add it to a list of favorite parking spots.
 */
class SecondActivity : AppCompatActivity() {

    // UI elements
    private lateinit var secondMap: MapView
    private lateinit var locationTextView: TextView
    private lateinit var cancelButton: Button
    private lateinit var navigateButton: Button
    private lateinit var addToFavouritesButton: Button

    // Map components
    private lateinit var controller: IMapController
    private lateinit var center: GeoPoint
    private lateinit var mark: Marker

    // The latitude and longitude of the parked location.
    private var latitude = 0.0
    private var longitude = 0.0

    // The Room database instance.
    private lateinit var db: ParkDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_second)

        // Initialize the database.
        db = ParkDatabase.getDatabase(this)

        // Get the latitude and longitude from the intent.
        latitude = intent.getDoubleExtra("latitude", 39.36456735626405)
        longitude = intent.getDoubleExtra("longitude", 16.22573181088389)

        // Initialize the map and location text view.
        secondMap = findViewById(R.id.secondMap)
        val (mapController, mapMarker) = MapUtils.setupMap(secondMap, latitude, longitude)
        controller = mapController
        mark = mapMarker
        center = GeoPoint(latitude, longitude)
        setLocationTextView(center)

        // Set up button click listeners.
        cancelButton = findViewById(R.id.cancelButton)
        cancelButton.setOnClickListener {
            finish() // Close the activity.
        }
        navigateButton = findViewById(R.id.navigateButton)
        navigateButton.setOnClickListener {
            navigate() // Start navigation.
        }
        addToFavouritesButton = findViewById(R.id.addToFavouritesButton)
        addToFavouritesButton.setOnClickListener {
            addFavourite() // Add the location to favorites.
        }
    }

    /**
     * Updates the location text view with the current coordinates.
     * @param location The current location.
     */
    private fun setLocationTextView(location: GeoPoint) {
        locationTextView = findViewById(R.id.secondLocationText)
        locationTextView.text = buildString {
            append(getString(R.string.latitude))
            append(String.format("%.5f", location.latitude))
            append(getString(R.string.longitude))
            append(String.format("%.5f", location.longitude))
        }
    }

    /**
     * Starts navigation to the parked location using Google Maps.
     */
    private fun navigate() {
        val builder = Uri.Builder()
        builder.scheme("https")
            .authority("www.google.com")
            .appendPath("maps")
            .appendPath("dir")
            .appendPath("")
            .appendQueryParameter("api", "1")
            .appendQueryParameter("destination", "$latitude,$longitude")
        val url = builder.build().toString()
        val i = Intent(Intent.ACTION_VIEW)
        i.data = Uri.parse(url)
        startActivity(i)
    }

    /**
     * Shows a dialog to add the current location to the list of favorite parking spots.
     */
    private fun addFavourite() {
        val textEdit = EditText(this)
        val textInput = TextInputLayout(this)
        textInput.hint = getString(R.string.park_name_hint)
        textInput.addView(textEdit)
        val builder = AlertDialog.Builder(this)
        builder.setTitle(getString(R.string.add_favourite_dialog_title))
        builder.setView(textInput)
        builder.setMessage(getString(R.string.add_favourite_dialog_message))
        builder.setCancelable(false)
        builder.setPositiveButton(getString(R.string.submit)) { _, _ ->
            // This button is overridden below to prevent the dialog from closing on click.
        }
        builder.setNegativeButton(getString(R.string.cancel)) { dialog, _ ->
            dialog.cancel()
        }
        val alert = builder.create()
        alert.show()
        alert.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val name = textEdit.text.toString()
            if (name.isBlank()) {
                textInput.error = "Park name cannot be empty"
                return@setOnClickListener
            }
            CoroutineScope(Dispatchers.IO).launch {
                val existingPark = db.parkDao().getParkByName(name)
                if (existingPark == null) {
                    db.parkDao().insertPark(Park(name = name, latitude = latitude, longitude = longitude))
                    runOnUiThread {
                        Toast.makeText(this@SecondActivity, getString(R.string.saved_park_message, name), Toast.LENGTH_SHORT).show()
                        alert.dismiss()
                    }
                } else {
                    runOnUiThread {
                        textInput.error = getString(R.string.invalid_park_name)
                    }
                }
            }
        }
    }
}
