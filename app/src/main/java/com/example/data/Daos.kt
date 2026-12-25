package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CalcHistoryDao {
    @Query("SELECT * FROM calc_history ORDER BY timestamp DESC LIMIT 100")
    fun observeHistory(): Flow<List<CalcHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: CalcHistoryEntity)

    @Query("DELETE FROM calc_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM calc_history")
    suspend fun clearAll()
}

@Dao
interface LauncherDao {
    @Query("SELECT * FROM hidden_apps ORDER BY hiddenAt DESC")
    fun observeHiddenApps(): Flow<List<HiddenAppEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun hideApp(entity: HiddenAppEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun hideApps(entities: List<HiddenAppEntity>)

    @Query("DELETE FROM hidden_apps WHERE packageName = :packageName")
    suspend fun unhideApp(packageName: String)

    @Query("DELETE FROM hidden_apps WHERE packageName IN (:packageNames)")
    suspend fun unhideApps(packageNames: List<String>)

    @Query("DELETE FROM hidden_apps")
    suspend fun clearHiddenApps()

    @Query("SELECT * FROM private_apps ORDER BY addedAt DESC")
    fun observePrivateApps(): Flow<List<PrivateAppEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addPrivateApp(entity: PrivateAppEntity)

    @Query("DELETE FROM private_apps WHERE packageName = :packageName")
    suspend fun removePrivateApp(packageName: String)

    @Query("DELETE FROM private_apps")
    suspend fun clearPrivateApps()

    @Query("SELECT * FROM app_folders ORDER BY position ASC, id ASC")
    fun observeFolders(): Flow<List<AppFolderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: AppFolderEntity): Long

    @Update
    suspend fun updateFolder(folder: AppFolderEntity)

    @Query("DELETE FROM app_folders WHERE id = :folderId")
    suspend fun deleteFolder(folderId: Long)

    @Query("UPDATE app_placements SET folderId = NULL WHERE folderId = :folderId")
    suspend fun detachAppsFromFolder(folderId: Long)

    @Query("DELETE FROM app_folders")
    suspend fun clearFolders()

    @Query("SELECT * FROM app_placements ORDER BY screenPosition ASC")
    fun observePlacements(): Flow<List<AppPlacementEntity>>

    @Query("SELECT * FROM app_placements WHERE packageName = :packageName LIMIT 1")
    suspend fun getPlacement(packageName: String): AppPlacementEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlacement(placement: AppPlacementEntity)

    @Query("DELETE FROM app_placements")
    suspend fun clearPlacements()
}
