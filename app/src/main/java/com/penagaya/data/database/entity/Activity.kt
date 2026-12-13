package com.penagaya.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "activities")
data class Activity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val activityName: String,
    val workDescription: String,
    val quantity: String = "",
    val date: Long
)