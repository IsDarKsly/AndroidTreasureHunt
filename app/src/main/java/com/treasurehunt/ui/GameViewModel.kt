package com.treasurehunt.ui

/*
Devon Thomas
OSU
CS 492
 */

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.location.Location
import android.util.Log
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.treasurehunt.model.TreasureClue
import kotlin.math.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.treasurehunt.R
import com.treasurehunt.ui.LocationUtils.calculateDistance
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class GameViewModel(application: Application) : AndroidViewModel(application) {

    var clues = mutableStateListOf<TreasureClue>()
        private set

    // Our private variable for permission
    private val permissionGranted = mutableStateOf(false)

    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(application)

    private val _location = mutableStateOf<Location?>(null)

    // Private timer state
    private var timerJob: Job? = null
    private var elapsedSecondsInternal = 0L

    // Exposed state for UI
    private val _elapsedSeconds = mutableLongStateOf(0L)
    val elapsedSeconds: Long get() = _elapsedSeconds.longValue

    /*
    The clue being targeted by UI actions
     */
    var targetClue : TreasureClue = TreasureClue("","","",0.0,0.0)
        private set

    fun getPermission(): Boolean {
        return permissionGranted.value
    }

    /*
    Grants the permission to use location services
     */
    fun setPermission(bool: Boolean = false)
    {
        permissionGranted.value = bool
    }

    /*
    Requests the users current location, double checks permission
     */
    private fun requestLocation() {
        val context = getApplication<Application>().applicationContext

        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                null
            ).addOnSuccessListener { loc: Location? ->
                _location.value = loc
                Log.d("checkClueLocation", "New location set ${_location.value}")
            }
        }
    }

    /*
    User completes a clue, removing it from the clue list
     */
    private fun completeClue(clue: TreasureClue){
        clues.remove(clue)
    }

    /*
    Some extra function that actually calls tryCheckClue
    Called when user clicks the Found It! Button
     */
    fun tryCheckClue(clue: TreasureClue, onFound: () -> Unit, onFailed: () -> Unit) {
        viewModelScope.launch {
            if (checkClueLocation(clue.latitude, clue.longitude)) {
                targetClue = clue
                onFound()
                completeClue(clue)
                Log.d("Location Check","Clue Found!")
            }
            else{
                onFailed()
                Log.d("Location Check","Clue not Found")
            }
        }
    }

    /*
    Will call for the users location using requestLocation(), wait for a response to update _location.value
    then check the users closeness in kilometers using the calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double) function
     If within 10 meters, return True otherwise return false
     */
    private suspend fun checkClueLocation(
        clueLat: Double,
        clueLon: Double
    ): Boolean {
        _location.value = null
        // Request a new location fix
        requestLocation()

        Log.d("checkClueLocation", "Beginning Check for clue location")
        // Wait until location is available (with timeout)
        var currentLocation: Location? = null
        val timeoutMs = 5000L // wait max 5 seconds

        withTimeoutOrNull(timeoutMs) {
            while (_location.value == null) {
                delay(200L)
            }
            currentLocation = _location.value
        }

        // If we failed to get a location, it's automatically false
        if (currentLocation == null) return false

        // Calculate distance in km
        val distanceKm = calculateDistance(
            currentLocation!!.latitude,
            currentLocation!!.longitude,
            clueLat,
            clueLon
        )
        Log.d("checkClueLocation", "User is at lat ${currentLocation!!.latitude}, lon ${currentLocation!!.longitude}")
        Log.d("checkClueLocation", "User is within ${distanceKm} km of location")

        // Return true if within 10 meters
        return distanceKm <= 0.01 // 10 meters = 0.01 km
    }

    /*
    Loads our clues from the raw folder into data and selects three of them.
     */
    fun loadCluesFromResource() {
        val context = getApplication<Application>().applicationContext
        val inputStream = context.resources.openRawResource(R.raw.treasure_hunt)
        val json = inputStream.bufferedReader().use { it.readText() }

        val clueListType = object : TypeToken<List<TreasureClue>>() {}.type
        val allClues: List<TreasureClue> = Gson().fromJson(json, clueListType)

        // Randomly select 3 without repeats
        val randomClues = allClues.shuffled().take(3)

        Log.d("Clues","Clues loaded: ${randomClues[0].clue}, ${randomClues[1].clue}, ${randomClues[2].clue}")

        clues.clear()
        clues.addAll(randomClues)
    }

    // Start the timer
    fun startTimer() {
        if (timerJob?.isActive == true) return // Don't start twice

        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L) // 1 second tick
                elapsedSecondsInternal++
                _elapsedSeconds.longValue = elapsedSecondsInternal
            }
        }
    }

    // Pause the timer (but keep elapsed time)
    fun pauseTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    // resets the timer
    fun resetTimer() {
        pauseTimer()
        elapsedSecondsInternal = 0L
        _elapsedSeconds.longValue = 0L
    }
}

object LocationUtils {

    private const val EARTH_RADIUS_KM = 6371.0

    // Function to calculate the distance between two locations using the Haversine formula
    fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)

        val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2).pow(2)

        val c = 2 * atan2(sqrt(a), sqrt(1 - a))

        // Return distance in kilometers
        return EARTH_RADIUS_KM * c
    }
}