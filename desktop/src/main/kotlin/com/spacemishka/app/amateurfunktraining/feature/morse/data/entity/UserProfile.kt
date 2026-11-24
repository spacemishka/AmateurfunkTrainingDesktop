package com.spacemishka.app.amateurfunktraining.feature.morse.data.entity

import kotlinx.serialization.Serializable

/** MORSE-DESKTOP: Room annotations dropped; the desktop schema owns the table shape. */
@Serializable
data class UserProfile(
    val id: Long = 0,
    val name: String,
    val currentKochLevel: Int = 1,
    val speedWpm: Int = 20,
    val effectiveSpeedWpm: Int = 10,
    val toneFrequencyHz: Int = 600,
    val volume: Int = 80,
    val customSequence: String = DEFAULT_KOCH_SEQUENCE,
    val audioProfile: String = "SINE",
    val preferredLanguage: String = "SYSTEM",
    val kochWindowSize: Int = 20
) {
    companion object {
        const val DEFAULT_KOCH_SEQUENCE = "KMRSUAPTLOWI.NJEF0YVG5Q9ZH38B?47C1D6X/=2"
    }
}
