package com.abdulrahman.lahjakey

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.abdulrahman.lahjakey.ui.LahjaCompanionApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as LahjaKeyApplication).container
        setContent {
            LahjaCompanionApp(container = container)
        }
    }
}
