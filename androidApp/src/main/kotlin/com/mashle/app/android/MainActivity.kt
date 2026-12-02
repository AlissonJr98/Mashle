package com.mashle.app.android

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.mashle.app.App

/**
 * Tela principal do Android (porta de entrada do aplicativo).
 *
 * Usamos AppCompatActivity (que herda de FragmentActivity) porque ela já deixa
 * o projeto pronto para o bloqueio biométrico nativo (BiometricPrompt) na Etapa 10.
 * Toda a interface real vive no módulo compartilhado (composeApp), dentro de App().
 */
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Permite que o app use a tela inteira de borda a borda com visual moderno
        enableEdgeToEdge()
        setContent {
            App()
        }
    }
}
