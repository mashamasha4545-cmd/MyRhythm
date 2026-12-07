package com.example.myrhythm

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sync_state")
data class SyncStateEntity(
    @PrimaryKey val id: Int = 1,
    val baseRevision: String?,
    val localRevision: String,
    val dirty: Boolean
)