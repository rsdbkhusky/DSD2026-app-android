package com.dsd.s2.model

import com.dsd.s1.model.SensorSample

/**
 * IS §2.4.2 — Output data structure of S2.
 */
data class FormatData(
    val sessionContext: SessionContext,
    val sensorData: List<SensorSample>,
    val targetAngles: List<TargetAngle>,
    val errors: List<ErrorEvent>
)
