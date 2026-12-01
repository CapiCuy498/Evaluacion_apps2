package com.example.myapplication.data

import android.content.Context
import com.example.myapplication.data.remote.ApiClient
import com.example.myapplication.util.NetworkMonitor

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database by lazy { AppDatabase.getDatabase(appContext) }

    val session = SessionManager(appContext)
    val authRepository by lazy {
        AuthRepository(database.usuarioDao(), session, ApiClient.usuariosApi)
    }
    val documentoRepository by lazy {
        DocumentoRepository(appContext, database.documentoDao(), ApiClient.documentosApi)
    }
    val evaluacionRepository: EvaluacionRepository by lazy {
        EvaluacionRepository(database.evaluacionDao())
    }
    val networkMonitor: NetworkMonitor by lazy {
        NetworkMonitor(context)
    }
}