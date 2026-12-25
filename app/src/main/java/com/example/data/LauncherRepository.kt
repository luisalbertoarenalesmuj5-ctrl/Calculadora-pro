package com.example.data

import kotlinx.coroutines.flow.Flow

class LauncherRepository(
    private val historyDao: CalcHistoryDao,
    private val launcherDao: LauncherDao
) {
    val history: Flow<List<CalcHistoryEntity>> = historyDao.observeHistory()
    val hiddenApps: Flow<List<HiddenAppEntity>> = launcherDao.observeHiddenApps()
    val privateApps: Flow<List<PrivateAppEntity>> = launcherDao.observePrivateApps()
    val folders: Flow<List<AppFolderEntity>> = launcherDao.observeFolders()
    val placements: Flow<List<AppPlacementEntity>> = launcherDao.observePlacements()

    suspend fun recordCalculation(expression: String, result: String) {
        historyDao.insert(CalcHistoryEntity(expression = expression, result = result))
    }

    suspend fun deleteHistoryItem(id: Long) = historyDao.deleteById(id)
    suspend fun clearHistory() = historyDao.clearAll()

    suspend fun hideApps(packageNames: Collection<String>) {
        if (packageNames.isEmpty()) return
        launcherDao.hideApps(packageNames.map { HiddenAppEntity(it) })
    }

    suspend fun unhideApp(packageName: String) = launcherDao.unhideApp(packageName)
    suspend fun unhideApps(packageNames: Collection<String>) {
        if (packageNames.isEmpty()) return
        launcherDao.unhideApps(packageNames.toList())
    }

    suspend fun addPrivateApp(packageName: String) {
        launcherDao.addPrivateApp(PrivateAppEntity(packageName = packageName))
    }

    suspend fun removePrivateApp(packageName: String) {
        launcherDao.removePrivateApp(packageName)
    }

    suspend fun createFolder(name: String, colorHex: Long): Long {
        return launcherDao.insertFolder(AppFolderEntity(name = name.trim().ifEmpty { "Carpeta" }, colorHex = colorHex))
    }

    suspend fun renameFolder(folder: AppFolderEntity, newName: String) {
        launcherDao.updateFolder(folder.copy(name = newName.trim().ifEmpty { folder.name }))
    }

    suspend fun deleteFolder(folderId: Long) {
        launcherDao.detachAppsFromFolder(folderId)
        launcherDao.deleteFolder(folderId)
    }

    suspend fun moveAppToFolder(packageName: String, folderId: Long?) {
        val current = launcherDao.getPlacement(packageName) ?: AppPlacementEntity(packageName = packageName)
        launcherDao.upsertPlacement(current.copy(folderId = folderId, isPinnedHome = if (folderId != null) false else current.isPinnedHome))
    }

    suspend fun togglePinHome(packageName: String) {
        val current = launcherDao.getPlacement(packageName) ?: AppPlacementEntity(packageName = packageName)
        launcherDao.upsertPlacement(current.copy(isPinnedHome = !current.isPinnedHome))
    }

    suspend fun toggleDock(packageName: String) {
        val current = launcherDao.getPlacement(packageName) ?: AppPlacementEntity(packageName = packageName)
        launcherDao.upsertPlacement(current.copy(isDock = !current.isDock))
    }

    suspend fun setCustomLabel(packageName: String, label: String?) {
        val current = launcherDao.getPlacement(packageName) ?: AppPlacementEntity(packageName = packageName)
        val cleaned = label?.trim()?.takeIf { it.isNotEmpty() }
        launcherDao.upsertPlacement(current.copy(customLabel = cleaned))
    }

    suspend fun resetAllLauncherData() {
        launcherDao.clearHiddenApps()
        launcherDao.clearFolders()
        launcherDao.clearPlacements()
    }
}
