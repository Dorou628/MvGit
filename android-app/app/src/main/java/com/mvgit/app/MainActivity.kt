package com.mvgit.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import com.mvgit.app.ui.theme.MvGitTheme

class MainActivity : ComponentActivity() {
  private val viewModel: MainViewModel by viewModels {
    MainViewModelFactory((application as MvGitApplication).container.repository)
  }

  private val notificationPermissionLauncher = registerForActivityResult(
    ActivityResultContracts.RequestPermission()
  ) { }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    requestNotificationPermissionIfNeeded()

    val openDate = intent.getStringExtra("open_date")

    setContent {
      MvGitTheme {
        MvGitApp(
          viewModel = viewModel,
          openDate = openDate
        )
      }
    }
  }

  private fun requestNotificationPermissionIfNeeded() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
      return
    }

    if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
      return
    }

    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
  }
}
