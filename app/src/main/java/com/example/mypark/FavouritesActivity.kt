package com.example.mypark

import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * This activity displays a list of favorite parking spots.
 * The user can select a favorite to view it on the map or long-press to delete it.
 */
class FavouritesActivity : AppCompatActivity() {

    // The Room database instance.
    private lateinit var db: ParkDatabase

    // UI elements
    private lateinit var layout: LinearLayout
    private lateinit var backButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_favourites)

        // Initialize the database.
        db = ParkDatabase.getDatabase(this)

        // Initialize UI elements.
        layout = findViewById(R.id.favouritesLinearLayout)
        backButton = findViewById(R.id.favouritesBackButton)

        // Build the list of favorite parking spots.
        buildParkList()

        backButton.setOnClickListener {
            finish() // Close the activity.
        }
    }

    /**
     * Builds and displays the list of favorite parking spots.
     */
    private fun buildParkList() {
        CoroutineScope(Dispatchers.IO).launch {
            val parks = db.parkDao().getAllParks()
            withContext(Dispatchers.Main) {
                if (parks.isEmpty()) {
                    val tv = TextView(this@FavouritesActivity)
                    tv.text = getString(R.string.favourites_list_empty)
                    layout.addView(tv)
                } else {
                    for (park in parks) {
                        val button = Button(this@FavouritesActivity)
                        button.text = park.name
                        button.setOnClickListener {
                            // Start SecondActivity to view the favorite.
                            NavigationUtils.startSecondActivity(this@FavouritesActivity, park.latitude, park.longitude)
                            finish()
                        }
                        button.isLongClickable = true
                        button.setOnLongClickListener {
                            // Show a dialog to confirm deletion on long-press.
                            removePark(park)
                            true // Consume the long-press event.
                        }
                        layout.addView(button)
                    }
                }
            }
        }
    }

    /**
     * Shows a dialog to confirm the deletion of a favorite parking spot.
     * @param park The park to delete.
     */
    private fun removePark(park: Park) {
        val builder = AlertDialog.Builder(this)
        builder.setTitle(getString(R.string.delete_park_dialog_title))
        builder.setMessage(getString(R.string.delete_park_dialog_message, park.name))
        builder.setCancelable(true)
        builder.setPositiveButton(getString(R.string.yes)) { _, _ ->
            CoroutineScope(Dispatchers.IO).launch {
                db.parkDao().deletePark(park)
                withContext(Dispatchers.Main) {
                    // Show a confirmation message.
                    Toast.makeText(this@FavouritesActivity, getString(R.string.deleted_park_message, park.name), Toast.LENGTH_SHORT).show()
                    // Refresh the activity to show the updated list.
                    NavigationUtils.startFavouritesActivity(this@FavouritesActivity)
                    finish()
                }
            }
        }
        builder.setNegativeButton(getString(R.string.no)) { dialog, _ ->
            dialog.cancel()
        }
        val alertDialog = builder.create()
        alertDialog.show()
    }
}
