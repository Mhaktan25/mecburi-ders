package com.mecburiders

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import com.mecburiders.service.FocusPhase
import com.mecburiders.service.FocusStateHolder
import com.mecburiders.ui.navigation.MecburiDersNavGraph
import com.mecburiders.ui.theme.MecburiDersTheme

class MainActivity : ComponentActivity() {

    private val openFocusTrigger = mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        handleIncomingIntent(intent)

        val container = (application as MecburiDersApp).container
        setContent {
            MecburiDersTheme {
                MecburiDersNavGraph(
                    container = container,
                    openFocusTrigger = openFocusTrigger.value
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val phase = FocusStateHolder.state.value.phase
        val shouldOpenFocus = intent?.getBooleanExtra(EXTRA_OPEN_FOCUS, false) == true ||
            phase == FocusPhase.RUNNING ||
            phase == FocusPhase.READY_FOR_QUIZ
        if (shouldOpenFocus) {
            openFocusTrigger.value += 1
        }
    }

    companion object {
        const val EXTRA_OPEN_FOCUS = "extra_open_focus"
    }
}
