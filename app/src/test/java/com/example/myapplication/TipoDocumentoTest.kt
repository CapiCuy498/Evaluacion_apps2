package com.example.myapplication

import com.example.myapplication.data.TipoDocumento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TipoDocumentoTest {

    @Test
    fun desde_extension_reconoce_formatos() {
        assertEquals(TipoDocumento.PDF, TipoDocumento.desdeExtension("pdf"))
        assertEquals(TipoDocumento.DOCX, TipoDocumento.desdeExtension("DOCX"))
        assertEquals(TipoDocumento.DOC, TipoDocumento.desdeExtension("doc"))
    }

    @Test
    fun desde_extension_rechaza_otros() {
        assertNull(TipoDocumento.desdeExtension("exe"))
        assertNull(TipoDocumento.desdeExtension(""))
    }

    @Test
    fun desde_mime() {
        assertEquals(TipoDocumento.PDF, TipoDocumento.desdeMime("application/pdf"))
        assertNull(TipoDocumento.desdeMime("image/png"))
        assertNull(TipoDocumento.desdeMime(null))
    }

    @Test
    fun mimes_permitidos_tiene_los_tres() {
        assertEquals(3, TipoDocumento.MIMES_PERMITIDOS.size)
    }
}