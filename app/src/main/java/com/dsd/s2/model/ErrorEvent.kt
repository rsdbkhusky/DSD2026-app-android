package com.dsd.s2.model

/**
 * IS §2.4.5 — Error event.
 */
data class ErrorEvent(
    val timestamp: Long,       // Unix timestamp in milliseconds
    val sensorId: String?,
    val errorType: String,     // "sensor_disconnected", "validation_failure", "timeout"
    val message: String
)
