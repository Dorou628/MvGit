package com.mvgit.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

data class RefreshOutcome(
  val syncedDate: String,
  val shouldNotify: Boolean
)

class SnapshotRepository(
  private val apiService: MvGitApiService,
  private val snapshotDao: SnapshotDao
) {
  fun observeToday(): Flow<DailySnapshot?> = snapshotDao.observeLatestSnapshot()
    .map { snapshot -> snapshot?.toDomain() }

  fun observeHistory(limit: Int = 30): Flow<List<HistoryDay>> = snapshotDao.observeHistory(limit)
    .map { snapshots ->
      snapshots.map { entity ->
        entity.toHistoryDay(itemCount = entity.itemCount)
      }
    }

  fun observeSnapshot(date: String): Flow<DailySnapshot?> = snapshotDao.observeSnapshot(date)
    .map { snapshot -> snapshot?.toDomain() }

  suspend fun hasAnySnapshot(): Boolean = snapshotDao.countSnapshots() > 0

  suspend fun ensureDateLoaded(date: String) {
    val snapshot = apiService.getDaily(date)
    persistSnapshot(snapshot)
  }

  suspend fun refreshAll(limit: Int = 30): RefreshOutcome = withContext(Dispatchers.IO) {
    val today = apiService.getDaily()
    persistSnapshot(today)

    val history = apiService.getHistory(limit).items.sortedByDescending { it.date }
    val keepDates = linkedSetOf(today.date)

    for (entry in history) {
      keepDates += entry.date
      if (entry.date != today.date) {
        val snapshot = apiService.getDaily(entry.date)
        persistSnapshot(snapshot)
      } 
    }

    if (keepDates.isNotEmpty()) {
      snapshotDao.deleteSnapshotsNotIn(keepDates.toList())
    }

    RefreshOutcome(
      syncedDate = today.date,
      shouldNotify = !today.stale
    )
  }

  private suspend fun persistSnapshot(snapshot: DailySnapshotDto) {
    val (snapshotEntity, projectEntities) = snapshot.toEntities()
    snapshotDao.replaceSnapshot(snapshotEntity, projectEntities)
  }
}
