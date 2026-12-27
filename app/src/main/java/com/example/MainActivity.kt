package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.CastDeckApp
import com.example.ui.CastDeckViewModel
import com.example.ui.theme.CastDeckTheme

class MainActivity : ComponentActivity() {

    private val viewModel: CastDeckViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.parseColor("#0A111A")),
            navigationBarStyle = SystemBarStyle.dark(Color.parseColor("#0A111A"))
        )
        setContent {
            CastDeckTheme {
                CastDeckApp(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshEnvironment()
    }
}
