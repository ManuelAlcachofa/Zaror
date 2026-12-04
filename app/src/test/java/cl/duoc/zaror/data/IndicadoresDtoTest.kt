package cl.duoc.zaror.data

import cl.duoc.zaror.data.remoto.IndicadorDto
import cl.duoc.zaror.data.remoto.RespuestaIndicadoresDto
import cl.duoc.zaror.util.comoPesosConDecimales
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IndicadoresDtoTest {

    private fun ind(valor: Double?, fecha: String? = "2026-12-03T03:00:00.000Z") = IndicadorDto(valor, fecha)

    @Test
    fun convierteUnaRespuestaCompletaAlModelo() {
        val modelo = RespuestaIndicadoresDto(ind(39123.45), ind(950.5)).aModelo()
        assertNotNull(modelo)
        assertTrue(kotlin.math.abs(modelo!!.uf - 39123.45) < 0.0001)
        assertTrue(kotlin.math.abs(modelo.dolar - 950.5) < 0.0001)
    }

    @Test
    fun laFechaSeRecortaAAnioMesDia() {
        assertEquals("2026-12-03", RespuestaIndicadoresDto(ind(1.0), ind(1.0)).aModelo()!!.fecha)
    }

    @Test
    fun siFaltaLaUfNoHayModelo() {
        assertNull(RespuestaIndicadoresDto(null, ind(950.0)).aModelo())
    }

    @Test
    fun siFaltaElDolarNoHayModelo() {
        assertNull(RespuestaIndicadoresDto(ind(39000.0), null).aModelo())
    }

    @Test
    fun siUnValorVieneNuloNoHayModelo() {
        assertNull(RespuestaIndicadoresDto(ind(null), ind(950.0)).aModelo())
    }

    @Test
    fun losValoresCeroONegativosSeRechazan() {
        assertNull(RespuestaIndicadoresDto(ind(0.0), ind(950.0)).aModelo())
        assertNull(RespuestaIndicadoresDto(ind(39000.0), ind(-1.0)).aModelo())
    }

    @Test
    fun unaRespuestaVaciaNoFalla() {
        assertNull(RespuestaIndicadoresDto().aModelo())
    }

    @Test
    fun sinFechaDaFechaVacia() {
        assertEquals("", RespuestaIndicadoresDto(ind(1.0, null), ind(1.0, null)).aModelo()!!.fecha)
    }

    // ---------- formato con decimales ----------

    @Test
    fun formatoChilenoConMilesYComa() {
        assertEquals("$39.123,46", 39123.456.comoPesosConDecimales())
    }

    @Test
    fun formatoRellenaLosDecimales() {
        assertEquals("$950,50", 950.5.comoPesosConDecimales())
        assertEquals("$1.000,00", 1000.0.comoPesosConDecimales())
        assertEquals("$0,05", 0.05.comoPesosConDecimales())
    }

    @Test
    fun formatoRedondeaAlCentavo() {
        assertEquals("$10,00", 9.999.comoPesosConDecimales())
    }

    @Test
    fun formatoMuestraElSignoNegativo() {
        assertEquals("-$1.500,25", (-1500.25).comoPesosConDecimales())
    }
}
