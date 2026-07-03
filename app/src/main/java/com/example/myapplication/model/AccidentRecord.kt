package com.example.myapplication.model

import android.net.Uri

enum class AccidentType(val label: String) {
    CHOQUE("Choque"),
    COLISION("Colisión"),
    ATROPELLO("Atropello")
}

data class AccidentRecord(
    val id: Long = System.currentTimeMillis(),
    val type: AccidentType,
    val dateMillis: Long,
    val licensePlate: String,
    val driverName: String,
    val driverId: String,
    val observations: String,
    val photoUris: List<Uri>,
    val latitude: Double?,
    val longitude: Double?
)
