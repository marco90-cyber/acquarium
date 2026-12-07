package com.marco90.mlaquarium

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels

class MainActivity : ComponentActivity() {
    private val vm: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MLTheme {
                App(vm)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.tickNow()
    }

    override fun onStop() {
        super.onStop()
        vm.save()
    }
}
