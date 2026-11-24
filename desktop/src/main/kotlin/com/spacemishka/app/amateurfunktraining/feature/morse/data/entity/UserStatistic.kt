package com.spacemishka.app.amateurfunktraining.feature.morse.data.entity

import kotlinx.serialization.Serializable

/** MORSE-DESKTOP: Room annotations dropped; `user_statistics` shape lives in the desktop schema. */
@Serializable
data class UserStatistic(
    val id: Long = 0,
    val profileId: Long,
    val character: String,
    val attempts: Int = 0,
    val correct: Int = 0,
    val lastAccuracy: Float = 0f
)
