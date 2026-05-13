package com.dsd.s2.core

import com.dsd.s1.model.SensorSample
import com.dsd.s1.model.SensorStatus

/**
 * Abstraction over S1 sensor data source.
 * Both real BLE (SensorService) and simulator implement this.
 */
interface S1DataSource {
    fun read(): List<SensorSample>
    fun status(): SensorStatus
}

/**
 * Abstraction over S1 session control.
 * IS §2.2: s1.session.start(sessionMetaData) / s1.session.stop()
 */
interface S1SessionControl {
    fun start(sessionMetaData: Map<String, Any>): Map<String, Any?>
    fun stop(): Map<String, Any?>
}

/**
 * Combined S1 module providing both sensor data and session control.
 */
interface S1Module {
    val sensor: S1DataSource
    val session: S1SessionControl
}
