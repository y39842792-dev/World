package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.data.assets.AssetBundleManager
import com.example.data.local.SimulationRepository
import com.example.data.local.WorldOrderDatabase
import com.example.ui.WorldOrderScreen
import com.example.ui.WorldOrderViewModel
import com.example.ui.theme.WorldOrderTheme

class MainActivity : ComponentActivity() {

    private val viewModel: WorldOrderViewModel by viewModels {
        val dao = WorldOrderDatabase.getInstance(applicationContext).simulationDao()
        WorldOrderViewModel.Factory(
            SimulationRepository(dao),
            AssetBundleManager(applicationContext)
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            WorldOrderTheme {
                WorldOrderScreen(viewModel = viewModel)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        viewModel.forceSaveNow()
    }
}
