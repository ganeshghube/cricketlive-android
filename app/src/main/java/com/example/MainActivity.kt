package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.navigation.CricketLiveRoot
import com.example.ui.theme.CricketLiveTheme
import com.example.ui.viewmodel.CricketViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CricketLiveTheme {
                val vm: CricketViewModel = viewModel()
                CricketLiveRoot(viewModel = vm)
            }
        }
    }
}
