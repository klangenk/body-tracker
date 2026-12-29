package com.bodytracker.data

import androidx.annotation.StringRes
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.bodytracker.R

/** Places that can be measured, from top to bottom. The keys are stored: never change them. */
enum class BodySite(val key: String, @StringRes val label: Int) {
    CHEST("chest", R.string.site_chest),
    UPPER_ARM("upper_arm", R.string.site_upper_arm),
    WAIST("waist", R.string.site_waist),
    HIPS("hips", R.string.site_hips),
    THIGH("thigh", R.string.site_thigh);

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
