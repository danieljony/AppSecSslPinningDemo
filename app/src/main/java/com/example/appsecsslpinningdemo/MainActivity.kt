package com.example.appsecsslpinningdemo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import com.example.appsecsslpinningdemo.presentation.MainViewModel
import com.example.appsecsslpinningdemo.presentation.SslPinningScreen

class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels { MainViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                SslPinningScreen(viewModel = mainViewModel)
            }
        }
    }
}
