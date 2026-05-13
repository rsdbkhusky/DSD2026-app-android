package com.dsd.s2.model

/**
 * IS §2.4.4 — Computed target angle.
 */
data class TargetAngle(
    val timestamp: Long,   // Unix timestamp in milliseconds
    val angleID: String,
    val angle: Double      // degrees
)
