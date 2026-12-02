package com.mashle.app.android

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.mashle.app.App
import com.mashle.app.android.update.DebugUpdateDialog

/**
 * Tela principal do Android (porta de entrada do aplicativo).
 *
 * Passamos DebugUpdateDialog() dentro do overlay de App() para que o pop-up
 * de atualização (presente apenas em builds debug) herde o tema Material 3 escolhido.
 */
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            App(
                overlay = { DebugUpdateDialog() }
            )
        }
    }
}
