package com.mvgit.app

import android.app.Application
import androidx.room.Room
import com.google.gson.annotations.SerializedName
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

data class DailySnapshotDto(
  val date: String,
  val generatedAt: String,
  val source: String,
  val stale: Boolean,
  val items: List<ProjectSummaryDto>
)

data class ProjectSummaryDto(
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

data class HistoryResponseDto(
  @SerializedName("items") val items: List<HistoryEntryDto>
)

data class HistoryEntryDto(
  val date: String,
  val generatedAt: String,
  val stale: Boolean,
  val itemCount: Int
)

interface MvGitApiService {
  @GET("api/v1/daily")
  suspend fun getDaily(@Query("date") date: String? = null): DailySnapshotDto

  @GET("api/v1/history")
  suspend fun getHistory(@Query("limit") limit: Int = 30): HistoryResponseDto
}

class AppContainer(application: Application) {
  private val loggingInterceptor = HttpLoggingInterceptor().apply {
    level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
  }

  private val okHttpClient = OkHttpClient.Builder()
    .addInterceptor(loggingInterceptor)
    .build()

  private val retrofit = Retrofit.Builder()
    .baseUrl(BuildConfig.BACKEND_BASE_URL)
    .client(okHttpClient)
    .addConverterFactory(GsonConverterFactory.create())
    .build()

  val apiService: MvGitApiService = retrofit.create(MvGitApiService::class.java)

  val database: MvGitDatabase = Room.databaseBuilder(
    application,
    MvGitDatabase::class.java,
    "mvgit.db"
  ).fallbackToDestructiveMigration().build()

  val notifier = SnapshotNotifier(application)
  val repository = SnapshotRepository(apiService, database.snapshotDao())
}

class MvGitApplication : Application() {
  lateinit var container: AppContainer
    private set

  override fun onCreate() {
    super.onCreate()
    container = AppContainer(this)
    container.notifier.ensureChannel()
    DailySyncWorker.schedule(this)
  }
}
