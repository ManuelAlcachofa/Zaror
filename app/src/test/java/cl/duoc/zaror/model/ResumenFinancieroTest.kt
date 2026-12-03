package cl.duoc.zaror.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ResumenFinancieroTest {

    @Test
    fun saldoEsIngresosMenosGastos() {
        val resumen = ResumenFinanciero(ingresos = 40000, gastos = 30800)
        assertEquals(9200, resumen.saldo)
    }

    @Test
    fun saldoPuedeSerNegativoSiLosGastosSuperanALosIngresos() {
        val resumen = ResumenFinanciero(ingresos = 10000, gastos = 25000)
        assertEquals(-15000, resumen.saldo)
    }

    @Test
    fun sinMovimientosElSaldoEsCero() {
        assertEquals(0, ResumenFinanciero(0, 0).saldo)
    }

    @Test
    fun desdeSumaLosIngresosYLosGastosPorSeparado() {
        val movimientos = listOf(
            Movimiento(1, TipoMovimiento.INGRESO, "Arriendo", 40000, "2026-12-05"),
            Movimiento(2, TipoMovimiento.INGRESO, "Arriendo", 25000, "2026-12-12"),
            Movimiento(3, TipoMovimiento.GASTO, "Luz", 18500, "2026-12-03"),
            Movimiento(4, TipoMovimiento.GASTO, "Agua", 12300, "2026-12-04")
        )
        val resumen = ResumenFinanciero.desde(movimientos)
        assertEquals(65000, resumen.ingresos)
        assertEquals(30800, resumen.gastos)
        assertEquals(34200, resumen.saldo)
    }

    @Test
    fun desdeUnaListaVaciaDaTodoEnCero() {
        val resumen = ResumenFinanciero.desde(emptyList())
        assertEquals(0, resumen.ingresos)
        assertEquals(0, resumen.gastos)
    }
}
