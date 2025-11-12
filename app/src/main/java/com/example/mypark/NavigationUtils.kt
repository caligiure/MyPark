package com.example.mypark

import android.content.Context
import android.content.Intent

object NavigationUtils {

    /**
     * Starts the [SecondActivity] with the given latitude and longitude.
     *
     * @param context The context from which to start the activity.
     * @param latitude The latitude to pass to the activity.
     * @param longitude The longitude to pass to the activity.
     */
    fun startSecondActivity(context: Context, latitude: Double, longitude: Double) {
        val intent = Intent(context, SecondActivity::class.java)
        intent.putExtra("latitude", latitude)
        intent.putExtra("longitude", longitude)
        context.startActivity(intent)
    }

    /**
     * Starts the [FavouritesActivity].
     *
     * @param context The context from which to start the activity.
     */
    fun startFavouritesActivity(context: Context) {
        val intent = Intent(context, FavouritesActivity::class.java)
        context.startActivity(intent)
    }
}
