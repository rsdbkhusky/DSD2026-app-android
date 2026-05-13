package com.dsd.s2.model

/**
 * IS §2.3.3 — Result of s2.session.start().
 */
data class StartResult(
    val success: Boolean,
    val errorMessage: String?
)
