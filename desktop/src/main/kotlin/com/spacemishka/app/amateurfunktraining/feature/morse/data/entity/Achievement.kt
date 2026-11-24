package com.spacemishka.app.amateurfunktraining.feature.morse.data.entity

import kotlinx.serialization.Serializable

/** MORSE-DESKTOP: Room annotations dropped; the desktop SQLite schema owns the table shape. */
@Serializable
data class Achievement(
    val id: Long = 0,
    val profileId: Long,
    val achievementKey: String,
    val unlockedTimestamp: Long = System.currentTimeMillis()
)
