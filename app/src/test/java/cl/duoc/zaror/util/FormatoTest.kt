package cl.duoc.zaror.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormatoTest {

    // ---------- comoPesos ----------

    @Test
    fun comoPesosFormateaMontosPequenos() {
        assertEquals("$0", 0.comoPesos())
        assertEquals("$5", 5.comoPesos())
        assertEquals("$999", 999.comoPesos())
    }

    @Test
    fun comoPesosSeparaLosMilesConPunto() {
        assertEquals("$1.000", 1000.comoPesos())
        assertEquals("$40.000", 40000.comoPesos())
        assertEquals("$18.500", 18500.comoPesos())
        assertEquals("$1.234.567", 1234567.comoPesos())
    }

    @Test
    fun comoPesosPonaElSignoMenosAntesDelPeso() {
        assertEquals("-$5.000", (-5000).comoPesos())
        assertEquals("-$999", (-999).comoPesos())
    }

    @Test
    fun comoPesosNoDejaPuntoSueltoConNegativosDeSeisDigitos() {
        // Caso límite: la cantidad de dígitos es múltiplo de 3.
        assertEquals("-$500.000", (-500000).comoPesos())
        assertEquals("-$100", (-100).comoPesos())
    }

    // ---------- horaTexto ----------

    @Test
    fun horaTextoRellenaConCeros() {
        assertEquals("09:05", horaTexto(9, 5))
        assertEquals("00:00", horaTexto(0, 0))
    }

    @Test
    fun horaTextoNoAlteraLasHorasDeDosDigitos() {
        assertEquals("15:30", horaTexto(15, 30))
        assertEquals("23:59", horaTexto(23, 59))
    }

    // ---------- fechas ----------

    @Test
    fun comoFechaIsoConvierteMillisUtcAFecha() {
        assertEquals("1970-01-01", 0L.comoFechaIso())
        val dia = 24L * 60 * 60 * 1000
        assertEquals("1970-01-02", dia.comoFechaIso())
    }

    @Test
    fun fechaIdaYVueltaConservaElDia() {
        val millis = "2026-12-05".aMillisUtcOrNull()
        assertEquals("2026-12-05", millis!!.comoFechaIso())
    }

    @Test
    fun cualquierHoraDeEseDiaUtcDaLaMismaFecha() {
        // El selector entrega medianoche UTC; una hora más tarde del mismo día no debe cambiar la fecha.
        val medianoche = "2026-12-05".aMillisUtcOrNull()!!
        val casiFinDeDia = medianoche + 23L * 60 * 60 * 1000
        assertEquals("2026-12-05", casiFinDeDia.comoFechaIso())
    }

    @Test
    fun aMillisUtcOrNullDevuelveNullSiElTextoNoEsUnaFecha() {
        assertNull("".aMillisUtcOrNull())
        assertNull("05/12/2026".aMillisUtcOrNull())
        assertNull("2026-13-45".aMillisUtcOrNull())
        assertNull("hola".aMillisUtcOrNull())
    }
}
