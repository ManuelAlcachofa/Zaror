package cl.duoc.zaror.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ComprobantesTest {

    @Test
    fun nombreNuevoUsaLaHoraYTerminaEnJpg() {
        assertEquals("comprobante_1700000000000.jpg", Comprobantes.nombreNuevo(1700000000000L))
    }

    @Test
    fun nombresDeMomentosDistintosSonDistintos() {
        assertTrue(Comprobantes.nombreNuevo(1L) != Comprobantes.nombreNuevo(2L))
    }

    @Test
    fun elNombreGeneradoEsValido() {
        assertTrue(Comprobantes.nombreValido(Comprobantes.nombreNuevo(123L)))
    }

    @Test
    fun nombreValidoRechazaNullVacioYRutas() {
        assertFalse(Comprobantes.nombreValido(null))
        assertFalse(Comprobantes.nombreValido(""))
        assertFalse(Comprobantes.nombreValido("../comprobante_1.jpg"))
        assertFalse(Comprobantes.nombreValido("otra_cosa.jpg"))
        assertFalse(Comprobantes.nombreValido("comprobante_1.png"))
    }

    @Test
    fun imagenPequenaNoSeReduce() {
        assertEquals(1, Comprobantes.factorMuestreo(800, 600))
        assertEquals(1, Comprobantes.factorMuestreo(1280, 720))
    }

    @Test
    fun fotoGrandeDeCamaraSeReduceEnPotenciasDeDos() {
        assertEquals(2, Comprobantes.factorMuestreo(4000, 3000)) // 2000 >= 1280
        assertEquals(4, Comprobantes.factorMuestreo(6000, 4000)) // 3000 -> 1500 >= 1280 -> 750
        assertEquals(8, Comprobantes.factorMuestreo(12000, 9000))
    }

    @Test
    fun elFactorUsaElLadoMayorEnVerticalYHorizontal() {
        assertEquals(Comprobantes.factorMuestreo(4000, 3000), Comprobantes.factorMuestreo(3000, 4000))
    }

    @Test
    fun medidasInvalidasDanFactorUno() {
        assertEquals(1, Comprobantes.factorMuestreo(0, 0))
        assertEquals(1, Comprobantes.factorMuestreo(-5, 100))
    }

    @Test
    fun sobrantesExcluyeLaFotoQueSeConserva() {
        val lista = Comprobantes.sobrantes(listOf("a", "b", "c"), "b")
        assertEquals(listOf("a", "c"), lista)
    }

    @Test
    fun sobrantesSinFotoElegidaDescartaTodas() {
        assertEquals(listOf("a", "b"), Comprobantes.sobrantes(listOf("a", "b"), null))
    }

    @Test
    fun sobrantesNoRepiteNombres() {
        assertEquals(listOf("a"), Comprobantes.sobrantes(listOf("a", "a"), "z"))
    }

    @Test
    fun sobrantesDeListaVaciaEsVacio() {
        assertTrue(Comprobantes.sobrantes(emptyList(), "x").isEmpty())
    }
}
