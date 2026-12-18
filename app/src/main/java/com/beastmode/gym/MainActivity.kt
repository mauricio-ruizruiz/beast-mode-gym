package com.beastmode.gym

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.beastmode.gym.ui.navigation.BeastModeNavGraph
import com.beastmode.gym.ui.theme.BeastModeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = (application as BeastModeApp).repository
        setContent {
            BeastModeTheme {
                BeastModeNavGraph(repository = repository)
            }
        }
    }
}
