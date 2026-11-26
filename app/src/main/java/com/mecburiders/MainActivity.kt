package com.mecburiders

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.mecburiders.ui.navigation.MecburiDersNavGraph
import com.mecburiders.ui.theme.MecburiDersTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val container = (application as MecburiDersApp).container
        setContent {
            MecburiDersTheme {
                MecburiDersNavGraph(container = container)
            }
        }
    }
}
