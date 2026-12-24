package me.kavishdevar.librepods.core.data.headtracking

import me.kavishdevar.librepods.core.data.apple.AppleMotionReport
import me.kavishdevar.librepods.core.devices.AirPodsModel
import kotlin.math.abs
import kotlin.math.sqrt

/** Head rotation rate, split into nod ("yes") and shake ("no") components. */
data class HeadRotation(val nod: Float, val shake: Float)

/**
 * The sensor is mounted differently in AirPods 5, so the fixed axes used for other models mix up
 * nods and shakes there. For AirPods 5 the axes are derived from gravity instead: a shake turns the
 * head around the gravity axis, and a nod turns it around an axis perpendicular to gravity.
 */
fun AppleMotionReport.headRotation(model: AirPodsModel): HeadRotation {
    val (rx, ry, rz) = rotationRate
    val fixed = HeadRotation(nod = rz, shake = rx * 0.78f + ry * 0.62f)
    if (model != AirPodsModel.AIRPODS_5 && model != AirPodsModel.AIRPODS_5_WCC) return fixed

    val (gx, gy, gz) = filteredAcceleration
    val gravity = sqrt(gx * gx + gy * gy + gz * gz)
    // well away from 1 g, the reading isn't gravity alone
    if (gravity !in 0.7f..1.3f) return fixed

    val ux = gx / gravity
    val uy = gy / gravity
    val uz = gz / gravity

    // nod axis: z (or x, if z is nearly parallel to gravity) with its gravity component removed
    val useZ = abs(uz) < 0.9f
    val along = if (useZ) uz else ux
    val ax = (if (useZ) 0f else 1f) - along * ux
    val ay = -along * uy
    val az = (if (useZ) 1f else 0f) - along * uz
    val norm = sqrt(ax * ax + ay * ay + az * az)

    return HeadRotation(
        nod = (rx * ax + ry * ay + rz * az) / norm,
        shake = rx * ux + ry * uy + rz * uz
    )
}
