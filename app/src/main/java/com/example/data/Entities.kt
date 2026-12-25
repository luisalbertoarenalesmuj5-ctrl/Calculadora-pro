package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "calc_history")
data class CalcHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val expression: String,
    val result: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "hidden_apps")
data class HiddenAppEntity(
    @PrimaryKey val packageName: String,
    val hiddenAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "private_apps")
data class PrivateAppEntity(
    @PrimaryKey val packageName: String,
    val addedAt: Long = System.currentTimeMillis(),
    val customLabel: String? = null
)

@Entity(tableName = "app_folders")
data class AppFolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorHex: Long = 0xFF3E68FF,
    val position: Int = 0
)

@Entity(tableName = "app_placements")
data class AppPlacementEntity(
    @PrimaryKey val packageName: String,
    val folderId: Long? = null,
    val screenPosition: Int = 0,
    val customLabel: String? = null,
    val isPinnedHome: Boolean = false,
    val isDock: Boolean = false
)
