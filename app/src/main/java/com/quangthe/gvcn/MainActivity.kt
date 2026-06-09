package com.quangthe.gvcn

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.Surface
import androidx.navigation.compose.rememberNavController
import com.quangthe.gvcn.data.ExcelRepository
import com.quangthe.gvcn.ui.navigation.AppNavGraph
import com.quangthe.gvcn.ui.theme.GVCNTheme
import com.quangthe.gvcn.ui.viewmodel.ExcelViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val repository = ExcelRepository(applicationContext)
        val viewModel = ExcelViewModel(repository)

        enableEdgeToEdge()
        setContent {
            GVCNTheme {
                Surface {
                    val navController = rememberNavController()
                    AppNavGraph(
                        navController = navController,
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}
