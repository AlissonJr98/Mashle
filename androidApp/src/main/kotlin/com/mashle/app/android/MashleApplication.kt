package com.mashle.app.android

import android.app.Application
import com.mashle.app.di.initKoin
import org.koin.android.ext.koin.androidContext

/**
 * Classe Application do Android — executada uma única vez quando o processo do app nasce.
 *
 * Usamos este ponto para inicializar o Koin com o contexto global da aplicação
 * (necessário para abrir o banco SQLDelight e as preferências com segurança).
 */
class MashleApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        initKoin {
            androidContext(this@MashleApplication)
        }
    }
}
