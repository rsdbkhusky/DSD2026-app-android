package com.dsd.s2.model

/**
 * IS §2.4.3 — Session-level info, fixed for the entire session.
 */
data class SessionContext(
    val sessionId: Int,
    val userId: Int,
    val sensorJointMapping: Map<String, String>,
    val payloadStatus: String
)
