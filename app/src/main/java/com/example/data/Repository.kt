package com.example.data

import kotlinx.coroutines.flow.Flow

class BrowserRepository(private val db: AppDatabase) {
    private val bookmarkDao = db.bookmarkDao()
    private val historyDao = db.historyDao()
    private val downloadTaskDao = db.downloadTaskDao()

    // Bookmarks
    val bookmarks: Flow<List<Bookmark>> = bookmarkDao.getAllBookmarks()
    fun isBookmarked(url: String): Flow<Boolean> = bookmarkDao.isBookmarked(url)
    suspend fun insertBookmark(bookmark: Bookmark) = bookmarkDao.insertBookmark(bookmark)
    suspend fun deleteBookmark(id: Long) = bookmarkDao.deleteBookmark(id)
    suspend fun deleteBookmarkByUrl(url: String) = bookmarkDao.deleteBookmarkByUrl(url)

    // History
    val history: Flow<List<HistoryEntry>> = historyDao.getAllHistory()
    suspend fun insertHistory(entry: HistoryEntry) = historyDao.insertHistory(entry)
    suspend fun deleteHistory(id: Long) = historyDao.deleteHistory(id)
    suspend fun clearHistory() = historyDao.clearAllHistory()

    // Download Tasks
    val downloadTasks: Flow<List<DownloadTask>> = downloadTaskDao.getAllTasks()
    fun getTaskFlow(id: String): Flow<DownloadTask?> = downloadTaskDao.getTaskFlowById(id)
    suspend fun getTaskById(id: String): DownloadTask? = downloadTaskDao.getTaskById(id)
    suspend fun insertOrUpdateDownload(task: DownloadTask) = downloadTaskDao.insertOrUpdateTask(task)
    suspend fun deleteDownload(id: String) = downloadTaskDao.deleteTask(id)
}
