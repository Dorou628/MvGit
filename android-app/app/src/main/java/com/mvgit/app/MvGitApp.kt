package com.mvgit.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

private const val ROUTE_TODAY = "today"
private const val ROUTE_HISTORY = "history"
private const val ROUTE_HISTORY_DETAIL = "history_detail"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MvGitApp(viewModel: MainViewModel, openDate: String?) {
  val navController = rememberNavController()
  val todaySnapshot by viewModel.todaySnapshot.collectAsStateWithLifecycle()
  val history by viewModel.history.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = backStackEntry?.destination
  val isDetailRoute = currentDestination?.route == "$ROUTE_HISTORY_DETAIL/{date}"
  val showBottomBar = !isDetailRoute

  LaunchedEffect(viewModel.message) {
    val message = viewModel.message ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(message)
    viewModel.consumeMessage()
  }

  LaunchedEffect(openDate) {
    if (!openDate.isNullOrBlank()) {
      navController.navigate("$ROUTE_HISTORY_DETAIL/$openDate")
    }
  }

  Scaffold(
    topBar = {
      TopAppBar(
        navigationIcon = {
          if (isDetailRoute) {
            IconButton(onClick = { navController.popBackStack() }) {
              Icon(
                imageVector = Icons.Filled.ArrowBack,
                contentDescription = "返回"
              )
            }
          }
        },
        title = {
          Text(
            text = when (currentDestination?.route) {
              ROUTE_HISTORY -> "历史榜单"
              "$ROUTE_HISTORY_DETAIL/{date}" -> "榜单详情"
              else -> "今日 GitHub 热门"
            }
          )
        }
      )
    },
    bottomBar = {
      if (showBottomBar) {
        NavigationBar {
          val tabs = listOf(
            ROUTE_TODAY to "今日",
            ROUTE_HISTORY to "历史"
          )
          tabs.forEach { (route, label) ->
            NavigationBarItem(
              selected = currentDestination?.hierarchy?.any { it.route == route } == true,
              onClick = {
                navController.navigate(route) {
                  popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                  }
                  launchSingleTop = true
                  restoreState = true
                }
              },
              icon = {},
              label = { Text(label) }
            )
          }
        }
      }
    },
    snackbarHost = { SnackbarHost(snackbarHostState) }
  ) { innerPadding ->
    NavHost(
      navController = navController,
      startDestination = ROUTE_TODAY,
      modifier = Modifier.padding(innerPadding)
    ) {
      composable(ROUTE_TODAY) {
        TodayScreen(
          snapshot = todaySnapshot,
          isRefreshing = viewModel.isRefreshing,
          onRefresh = viewModel::refresh
        )
      }
      composable(ROUTE_HISTORY) {
        HistoryScreen(
          items = history,
          onOpenDay = { date ->
            navController.navigate("$ROUTE_HISTORY_DETAIL/$date")
          }
        )
      }
      composable("$ROUTE_HISTORY_DETAIL/{date}") { entry ->
        val date = entry.arguments?.getString("date").orEmpty()
        val snapshotFlow = remember(date) { viewModel.observeSnapshot(date) }
        val snapshot by snapshotFlow.collectAsStateWithLifecycle(initialValue = null)

        LaunchedEffect(date) {
          viewModel.ensureDateLoaded(date)
        }

        HistoryDetailScreen(snapshot = snapshot)
      }
    }
  }
}

@OptIn(ExperimentalMaterialApi::class)
@Composable
private fun TodayScreen(
  snapshot: DailySnapshot?,
  isRefreshing: Boolean,
  onRefresh: () -> Unit
) {
  val pullRefreshState = rememberPullRefreshState(
    refreshing = isRefreshing,
    onRefresh = onRefresh
  )

  Box(
    modifier = Modifier
      .fillMaxSize()
      .pullRefresh(pullRefreshState)
  ) {
    SnapshotList(
      snapshot = snapshot,
      emptyMessage = "正在获取今日热门项目..."
    )
    PullRefreshIndicator(
      refreshing = isRefreshing,
      state = pullRefreshState,
      modifier = Modifier.align(Alignment.TopCenter)
    )
  }
}

@Composable
private fun HistoryScreen(
  items: List<HistoryDay>,
  onOpenDay: (String) -> Unit
) {
  if (items.isEmpty()) {
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.Center
    ) {
      Text("暂无历史数据")
    }
    return
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    items(items, key = { it.date }) { item ->
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .clickable { onOpenDay(item.date) }
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Text(item.date, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AssistChip(
              onClick = { onOpenDay(item.date) },
              label = { Text("项目数 ${item.itemCount}") }
            )
            if (item.stale) {
              AssistChip(
                onClick = { onOpenDay(item.date) },
                label = { Text("缓存数据") }
              )
            }
          }
          Text(
            text = "生成时间：${item.generatedAt}",
            style = MaterialTheme.typography.bodySmall
          )
        }
      }
    }
  }
}

@Composable
private fun HistoryDetailScreen(snapshot: DailySnapshot?) {
  SnapshotList(
    snapshot = snapshot,
    emptyMessage = "正在加载历史榜单..."
  )
}

@Composable
private fun SnapshotList(snapshot: DailySnapshot?, emptyMessage: String) {
  if (snapshot == null) {
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.Center
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        CircularProgressIndicator()
        Spacer(modifier = Modifier.height(12.dp))
        Text(emptyMessage)
      }
    }
    return
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "${snapshot.date} · Top ${snapshot.items.size}",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold
        )
        if (snapshot.stale) {
          AssistChip(
            onClick = {},
            label = { Text("当前展示的是最近一次成功同步的缓存数据") }
          )
        }
      }
    }

    items(snapshot.items, key = { it.rank }) { item ->
      ProjectCard(project = item)
    }
  }
}

@Composable
private fun ProjectCard(project: ProjectSummary) {
  val uriHandler = LocalUriHandler.current

  Card(modifier = Modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Text(
        text = "#${project.rank} ${project.repoFullName}",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
      )

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        project.language?.let {
          AssistChip(onClick = {}, label = { Text(it) })
        }
        AssistChip(onClick = {}, label = { Text("Stars ${project.stars}") })
        AssistChip(onClick = {}, label = { Text("Forks ${project.forks}") })
      }

      if (project.description.isNotBlank()) {
        Text(project.description, style = MaterialTheme.typography.bodyMedium)
      }

      Divider()
      SummaryBlock("项目做什么", project.summaryWhat)
      SummaryBlock("为何热门", project.summaryWhyHot)
      SummaryBlock("适合谁关注", project.summaryWhoFor)

      TextButton(onClick = { uriHandler.openUri(project.repoUrl) }) {
        Text("打开 GitHub 仓库")
      }
    }
  }
}

@Composable
private fun SummaryBlock(title: String, content: String) {
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    Text(content, style = MaterialTheme.typography.bodyMedium)
  }
}
