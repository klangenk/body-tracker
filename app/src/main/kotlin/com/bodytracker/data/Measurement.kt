package com.bodytracker.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Places that can be measured, from top to bottom. The keys are stored: never change them. */
enum class BodySite(val key: String, val label: String) {
    CHEST("chest", "Chest"),
    UPPER_ARM("upper_arm", "Upper arm"),
    WAIST("waist", "Waist"),
    HIPS("hips", "Hips"),
    THIGH("thigh", "Thigh");

    companion object {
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
