package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import com.example.data.AppDatabase
import com.example.data.SnnsRepository
import com.example.ui.SnnsApp
import com.example.ui.SnnsViewModel
import com.example.ui.SnnsViewModelFactory
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
  private val viewModel: SnnsViewModel by lazy {
    val database = AppDatabase.getDatabase(applicationContext)
    val repository = SnnsRepository(database)
    val sharedPrefs = getSharedPreferences("snns_prefs", Context.MODE_PRIVATE)
    val factory = SnnsViewModelFactory(repository, sharedPrefs)
    ViewModelProvider(this, factory)[SnnsViewModel::class.java]
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
          Box(modifier = Modifier.padding(innerPadding)) {
            SnnsApp(viewModel = viewModel)
          }
        }
      }
    }
  }
}


