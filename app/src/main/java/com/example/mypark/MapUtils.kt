package com.example.mypark

import org.osmdroid.api.IMapController
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

object MapUtils {

    /**
     * Initializes a map view with a marker at the specified location.
     *
     * @param mapView The [MapView] to initialize.
     * @param latitude The latitude for the map center and marker.
     * @param longitude The longitude for the map center and marker.
     * @return A pair containing the [IMapController] and the [Marker] for the map.
     */
    fun setupMap(mapView: MapView, latitude: Double, longitude: Double): Pair<IMapController, Marker> {
        mapView.setTileSource(TileSourceFactory.MAPNIK)
        mapView.setMultiTouchControls(true)
        val center = GeoPoint(latitude, longitude)
        val controller = mapView.controller
        controller.setZoom(18.0)
        controller.setCenter(center)
        controller.animateTo(center)
        val marker = Marker(mapView)
        marker.position = center
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
        mapView.overlays.add(marker)
        mapView.invalidate()
        return Pair(controller, marker)
    }
}
