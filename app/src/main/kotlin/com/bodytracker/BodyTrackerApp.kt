package com.bodytracker

import android.app.Application
import com.bodytracker.data.AppDatabase
import com.bodytracker.data.WeightRepository

class BodyTrackerApp : Application() {
    val database by lazy { AppDatabase.getInstance(this) }
    val repository by lazy { WeightRepository(database.weightDao()) }
}
