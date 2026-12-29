package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.vaani.translate.VaaniApplication
import com.vaani.translate.ui.VaaniAppRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as VaaniApplication).container
        setContent {
            VaaniAppRoot(container = container)
        }
    }
}
