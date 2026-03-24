package com.mvgit.app

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "snapshots")
data class SnapshotEntity(
  @PrimaryKey val date: String,
  val generatedAt: String,
  val source: String,
  val stale: Boolean,
  val itemCount: Int
)

@Entity(
  tableName = "projects",
  primaryKeys = ["date", "rank"],
  foreignKeys = [
    ForeignKey(
      entity = SnapshotEntity::class,
      parentColumns = ["date"],
      childColumns = ["date"],
      onDelete = ForeignKey.CASCADE
    )
  ],
  indices = [Index(value = ["date"])]
)
data class ProjectEntity(
  val date: String,
  val rank: Int,
  val repoFullName: String,
  val repoUrl: String,
  val description: String,
  val language: String?,
  val stars: Int,
  val forks: Int,
  val summaryWhat: String,
  val summaryWhyHot: String,
  val summaryWhoFor: String,
  val readmeUrl: String?
)

data class SnapshotWithProjects(
  @Embedded val snapshot: SnapshotEntity,
  @Relation(
    parentColumn = "date",
    entityColumn = "date"
  )
  val projects: List<ProjectEntity>
)

data class DailySnapshot(
  val date: String,
  val generatedAt: String,
  val source: String,
  val stale: Boolean,
  val items: List<ProjectSummary>
)

data class ProjectSummary(
  val rank: Int,
  val repoFullName: String,
  val repoUrl: String,
  val description: String,
  val language: String?,
  val stars: Int,
  val forks: Int,
  val summaryWhat: String,
  val summaryWhyHot: String,
  val summaryWhoFor: String,
  val readmeUrl: String?
)

data class HistoryDay(
  val date: String,
  val generatedAt: String,
  val stale: Boolean,
  val itemCount: Int
)

fun DailySnapshotDto.toEntities(): Pair<SnapshotEntity, List<ProjectEntity>> {
  val snapshot = SnapshotEntity(
    date = date,
    generatedAt = generatedAt,
    source = source,
    stale = stale,
    itemCount = items.size
  )

  val projects = items.map { item ->
    ProjectEntity(
      date = date,
      rank = item.rank,
      repoFullName = item.repoFullName,
      repoUrl = item.repoUrl,
      description = item.description,
      language = item.language,
      stars = item.stars,
      forks = item.forks,
      summaryWhat = item.summaryWhat,
      summaryWhyHot = item.summaryWhyHot,
      summaryWhoFor = item.summaryWhoFor,
      readmeUrl = item.readmeUrl
    )
  }

  return snapshot to projects
}

fun SnapshotWithProjects.toDomain(): DailySnapshot = DailySnapshot(
  date = snapshot.date,
  generatedAt = snapshot.generatedAt,
  source = snapshot.source,
  stale = snapshot.stale,
  items = projects.sortedBy { it.rank }.map { item ->
    ProjectSummary(
      rank = item.rank,
      repoFullName = item.repoFullName,
      repoUrl = item.repoUrl,
      description = item.description,
      language = item.language,
      stars = item.stars,
      forks = item.forks,
      summaryWhat = item.summaryWhat,
      summaryWhyHot = item.summaryWhyHot,
      summaryWhoFor = item.summaryWhoFor,
      readmeUrl = item.readmeUrl
    )
  }
)

fun SnapshotEntity.toHistoryDay(itemCount: Int): HistoryDay = HistoryDay(
  date = date,
  generatedAt = generatedAt,
  stale = stale,
  itemCount = itemCount
)

@Dao
abstract class SnapshotDao {
  @Transaction
  @Query("SELECT * FROM snapshots ORDER BY date DESC LIMIT 1")
  abstract fun observeLatestSnapshot(): Flow<SnapshotWithProjects?>

  @Transaction
  @Query("SELECT * FROM snapshots WHERE date = :date LIMIT 1")
  abstract fun observeSnapshot(date: String): Flow<SnapshotWithProjects?>

  @Query("SELECT * FROM snapshots ORDER BY date DESC LIMIT :limit")
  abstract fun observeHistory(limit: Int): Flow<List<SnapshotEntity>>

  @Query("SELECT date FROM snapshots ORDER BY date DESC")
  abstract suspend fun getStoredDates(): List<String>

  @Query("SELECT COUNT(*) FROM snapshots")
  abstract suspend fun countSnapshots(): Int

  @Query("SELECT COUNT(*) FROM snapshots WHERE date = :date")
  abstract suspend fun countSnapshot(date: String): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  abstract suspend fun upsertSnapshot(snapshot: SnapshotEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  abstract suspend fun insertProjects(projects: List<ProjectEntity>)

  @Query("DELETE FROM projects WHERE date = :date")
  abstract suspend fun deleteProjectsByDate(date: String)

  @Query("DELETE FROM snapshots WHERE date NOT IN (:keepDates)")
  abstract suspend fun deleteSnapshotsNotIn(keepDates: List<String>)

  @Transaction
  open suspend fun replaceSnapshot(snapshot: SnapshotEntity, projects: List<ProjectEntity>) {
    upsertSnapshot(snapshot)
    deleteProjectsByDate(snapshot.date)
    insertProjects(projects)
  }
}

@Database(
  entities = [SnapshotEntity::class, ProjectEntity::class],
  version = 1,
  exportSchema = false
)
abstract class MvGitDatabase : RoomDatabase() {
  abstract fun snapshotDao(): SnapshotDao
}
