package com.mvgit.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
  private val repository: SnapshotRepository
) : ViewModel() {
  val todaySnapshot = repository.observeToday().stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = null
  )

  val history = repository.observeHistory().stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = emptyList()
  )

  var isRefreshing by mutableStateOf(false)
    private set

  var message by mutableStateOf<String?>(null)
    private set

  init {
    viewModelScope.launch {
      if (!repository.hasAnySnapshot()) {
        refresh()
      }
    }
  }

  fun refresh() {
    if (isRefreshing) {
      return
    }

    viewModelScope.launch {
      isRefreshing = true
      try {
        repository.refreshAll()
      } catch (error: Exception) {
        message = "同步失败，已继续展示本地缓存。"
      } finally {
        isRefreshing = false
      }
    }
  }

  fun observeSnapshot(date: String): Flow<DailySnapshot?> = repository.observeSnapshot(date)

  fun ensureDateLoaded(date: String) {
    viewModelScope.launch {
      runCatching { repository.ensureDateLoaded(date) }
        .onFailure { message = "历史数据加载失败，请稍后重试。" }
    }
  }

  fun consumeMessage() {
    message = null
  }
}

class MainViewModelFactory(
  private val repository: SnapshotRepository
) : ViewModelProvider.Factory {
  override fun <T : ViewModel> create(modelClass: Class<T>): T {
    if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
      @Suppress("UNCHECKED_CAST")
      return MainViewModel(repository) as T
    }
    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
  }
}
