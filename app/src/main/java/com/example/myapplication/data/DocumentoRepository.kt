package com.example.myapplication.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.myapplication.data.remote.DocumentoDto
import com.example.myapplication.data.remote.DocumentosApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException

data class ArchivoPendiente(
    val uri: Uri,
    val nombreArchivo: String,
    val tipo: TipoDocumento,
    val tamano: Long
)

class DocumentoRepository(
    private val context: Context,
    private val dao: DocumentoDao,
    private val api: DocumentosApi
) {
    fun observar(usuarioId: Int): Flow<List<Documento>> = dao.observarPorUsuario(usuarioId)

    suspend fun leerMetadatos(uri: Uri): ArchivoPendiente = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        var nombre = "documento"
        var tamano = 0L
        resolver.query(uri, null, null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val iNombre = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val iTamano = c.getColumnIndex(OpenableColumns.SIZE)
                if (iNombre >= 0) nombre = c.getString(iNombre) ?: nombre
                if (iTamano >= 0 && !c.isNull(iTamano)) tamano = c.getLong(iTamano)
            }
        }
        val tipo = TipoDocumento.desdeExtension(nombre.substringAfterLast('.', ""))
            ?: TipoDocumento.desdeMime(resolver.getType(uri))
            ?: throw IllegalArgumentException("Formato no permitido. Solo PDF, DOC o DOCX.")
        require(tamano <= TAMANO_MAXIMO) { "El archivo supera el máximo de 20 MB." }
        ArchivoPendiente(uri, nombre, tipo, tamano)
    }

    /** Guarda el archivo en el celular y envía los datos a Spring. @return true si se sincronizó. */
    suspend fun guardar(usuarioId: Int, archivo: ArchivoPendiente, nombre: String): Boolean {
        val localId = withContext(Dispatchers.IO) {
            val carpeta = File(context.filesDir, "documentos/$usuarioId").apply { mkdirs() }
            val destino = File(carpeta, "${UUID.randomUUID()}.${archivo.tipo.extension}")
            val entrada = context.contentResolver.openInputStream(archivo.uri)
                ?: throw IOException("No se pudo leer el archivo seleccionado.")
            entrada.use { input -> destino.outputStream().use { output -> input.copyTo(output) } }
            dao.insertar(
                Documento(
                    usuarioId = usuarioId,
                    nombre = nombre.trim(),
                    nombreArchivo = archivo.nombreArchivo,
                    tipo = archivo.tipo.extension,
                    mimeType = archivo.tipo.mimeType,
                    tamano = destino.length(),
                    rutaInterna = destino.absolutePath,
                    fechaCarga = System.currentTimeMillis()
                )
            ).toInt()
        }
        return try {
            val creado = api.crear(
                DocumentoDto(
                    titulo = nombre.trim(),
                    descripcion = archivo.nombreArchivo,
                    tipo = archivo.tipo.extension,
                    usuarioId = usuarioId.toLong()
                )
            )
            actualizarRemoteIdPorLocal(localId, creado.id)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
    }

    private suspend fun actualizarRemoteIdPorLocal(localId: Int, remoteId: Long?) {
        if (remoteId == null) return
        withContext(Dispatchers.IO) {
            dao.buscarPorId(localId)?.let { dao.actualizar(it.copy(remoteId = remoteId)) }
        }
    }

    /** Cambia el nombre en el celular y en Spring. @return true si se sincronizó. */
    suspend fun renombrar(documento: Documento, nuevoNombre: String): Boolean {
        val actualizado = documento.copy(nombre = nuevoNombre.trim())
        withContext(Dispatchers.IO) { dao.actualizar(actualizado) }
        val remoteId = documento.remoteId ?: return false
        return try {
            api.actualizar(
                remoteId,
                DocumentoDto(
                    id = remoteId,
                    titulo = actualizado.nombre,
                    descripcion = documento.nombreArchivo,
                    tipo = documento.tipo,
                    usuarioId = documento.usuarioId.toLong()
                )
            )
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
    }

    /** Elimina en el celular y en Spring. @return true si se sincronizó. */
    suspend fun eliminar(documento: Documento): Boolean {
        withContext(Dispatchers.IO) {
            File(documento.rutaInterna).delete()
            dao.eliminar(documento)
        }
        val remoteId = documento.remoteId ?: return false
        return try {
            api.eliminar(remoteId).isSuccessful
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
    }

    /** Descarga los documentos del usuario desde Spring y agrega los que falten en el celular. */
    suspend fun sincronizar(usuarioId: Int) {
        try {
            val remotos = api.listar(usuarioId.toLong())
            withContext(Dispatchers.IO) {
                remotos.forEach { r ->
                    val rid = r.id ?: return@forEach
                    val existente = dao.buscarPorRemoteId(rid)
                    if (existente == null) {
                        dao.insertar(
                            Documento(
                                usuarioId = usuarioId,
                                nombre = r.titulo,
                                nombreArchivo = r.descripcion ?: r.titulo,
                                tipo = r.tipo ?: "pdf",
                                mimeType = TipoDocumento.desdeExtension(r.tipo ?: "pdf")?.mimeType
                                    ?: "application/octet-stream",
                                tamano = 0L,
                                rutaInterna = "",
                                fechaCarga = System.currentTimeMillis(),
                                remoteId = rid
                            )
                        )
                    } else if (existente.nombre != r.titulo) {
                        dao.actualizar(existente.copy(nombre = r.titulo))
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // sin conexión: se muestran los datos locales
        }
    }

    companion object {
        const val TAMANO_MAXIMO = 20L * 1024 * 1024
    }
}