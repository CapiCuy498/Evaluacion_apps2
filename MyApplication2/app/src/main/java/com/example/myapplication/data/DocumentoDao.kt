package com.example.myapplication.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentoDao {
    @Insert
    suspend fun insertar(documento: Documento): Long

    @Update
    suspend fun actualizar(documento: Documento)

    @Query("SELECT * FROM documentos WHERE usuarioId = :usuarioId ORDER BY fechaCarga DESC")
    fun observarPorUsuario(usuarioId: Int): Flow<List<Documento>>

    @Query("SELECT * FROM documentos WHERE id = :id LIMIT 1")
    suspend fun buscarPorId(id: Int): Documento?

    @Query("SELECT * FROM documentos WHERE remoteId = :remoteId LIMIT 1")
    suspend fun buscarPorRemoteId(remoteId: Long): Documento?

    @Delete
    suspend fun eliminar(documento: Documento)
}