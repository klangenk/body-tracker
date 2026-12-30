package com.bodytracker.data

import androidx.annotation.StringRes
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.bodytracker.R

/** Places that can be measured, from top to bottom. The keys are stored: never change them. */
enum class BodySite(
    val key: String,
    @StringRes val label: Int,
    /** The body part this is one side of; null for the part as a whole. */
    val part: BodySite? = null
) {
    CHEST("chest", R.string.site_chest),
    UPPER_ARM("upper_arm", R.string.site_upper_arm),
    UPPER_ARM_LEFT("upper_arm_left", R.string.site_upper_arm_left, part = UPPER_ARM),
    UPPER_ARM_RIGHT("upper_arm_right", R.string.site_upper_arm_right, part = UPPER_ARM),
    WAIST("waist", R.string.site_waist),
    HIPS("hips", R.string.site_hips),
    THIGH("thigh", R.string.site_thigh),
    THIGH_LEFT("thigh_left", R.string.site_thigh_left, part = THIGH),
    THIGH_RIGHT("thigh_right", R.string.site_thigh_right, part = THIGH);

    val hasSides: Boolean get() = entries.any { it.part == this }

    companion object {
        /** Whole body parts, without their single sides. */
        val parts: List<BodySite> get() = entries.filter { it.part == null }

        fun fromKey(key: String?): BodySite? = entries.find { it.key == key }
    }
}

@Entity(tableName = "measurements")
data class Measurement(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** [BodySite.key] */
    val site: String,
    val millimeters: Int,
    val timestamp: Long = System.currentTimeMillis()
) {
    val centimeters: Float get() = millimeters / 10f
}
