package com.dsd.s2.model

/**
 * IS §2.3.4 — Result of s2.session.stop().
 */
data class SessionSummary(
    val sessionId: Int,
    val sampleCount: Int,
    val errorCount: Int,
    val startTime: String,  // ISO 8601
    val endTime: String     // ISO 8601
)
