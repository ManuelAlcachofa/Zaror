package cl.duoc.zaror.util

import cl.duoc.zaror.model.Movimiento
import cl.duoc.zaror.model.TipoMovimiento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeneradorInformeTest {

    private fun mov(id: Int, tipo: TipoMovimiento, concepto: String, monto: Int, fecha: String) =
        Movimiento(id = id, tipo = tipo, concepto = concepto, monto = monto, fecha = fecha)

    private val ejemplo = listOf(
        mov(1, TipoMovimiento.INGRESO, "Arriendo sede", 40000, "2026-12-05"),
        mov(2, TipoMovimiento.GASTO, "Cuenta de luz", 18500, "2026-12-03"),
        mov(3, TipoMovimiento.GASTO, "Cuenta de agua", 12300, "2026-11-04"),
        mov(4, TipoMovimiento.INGRESO, "Arriendo sede", 40000, "2026-11-30"),
        mov(5, TipoMovimiento.GASTO, "Reparación", 9000, "2027-12-10")
    )

    // ---------- generar ----------

    @Test
    fun generarIncluyeSoloLosMovimientosDelMes() {
        val informe = GeneradorInforme.generar(ejemplo, "2026-12")
        assertEquals(listOf(2, 1), informe.movimientos.map { it.id })
    }

    @Test
    fun generarNoMezclaElMismoMesDeOtroAnio() {
        val informe = GeneradorInforme.generar(ejemplo, "2026-12")
        assertTrue(informe.movimientos.none { it.id == 5 })
    }

    @Test
    fun generarRespetaLosLimitesDelMes() {
        val noviembre = GeneradorInforme.generar(ejemplo, "2026-11")
        assertEquals(listOf(3, 4), noviembre.movimientos.map { it.id })
    }

    @Test
    fun generarOrdenaPorFechaYLuegoPorId() {
        val lista = listOf(
            mov(3, TipoMovimiento.GASTO, "C", 1, "2026-12-10"),
            mov(2, TipoMovimiento.GASTO, "B", 1, "2026-12-10"),
            mov(1, TipoMovimiento.GASTO, "A", 1, "2026-12-01")
        )
        assertEquals(listOf(1, 2, 3), GeneradorInforme.generar(lista, "2026-12").movimientos.map { it.id })
    }

    @Test
    fun generarCalculaLosTotalesDelMes() {
        val resumen = GeneradorInforme.generar(ejemplo, "2026-12").resumen
        assertEquals(40000, resumen.ingresos)
        assertEquals(18500, resumen.gastos)
        assertEquals(21500, resumen.saldo)
    }

    @Test
    fun generarSeparaIngresosYGastos() {
        val informe = GeneradorInforme.generar(ejemplo, "2026-12")
        assertEquals(listOf("Arriendo sede"), informe.listaIngresos.map { it.concepto })
        assertEquals(listOf("Cuenta de luz"), informe.listaGastos.map { it.concepto })
    }

    @Test
    fun unMesSinMovimientosDaUnInformeVacioConTotalesEnCero() {
        val informe = GeneradorInforme.generar(ejemplo, "2026-01")
        assertTrue(informe.estaVacio)
        assertEquals(0, informe.resumen.saldo)
    }

    @Test
    fun generarSinMovimientosNoFalla() {
        assertTrue(GeneradorInforme.generar(emptyList(), "2026-12").estaVacio)
    }

    // ---------- navegación entre meses ----------

    @Test
    fun mesAnteriorRetrocedeUnMes() {
        assertEquals("2026-11", GeneradorInforme.mesAnterior("2026-12"))
    }

    @Test
    fun mesAnteriorDeEneroPasaAlAnioAnterior() {
        assertEquals("2025-12", GeneradorInforme.mesAnterior("2026-01"))
    }

    @Test
    fun mesSiguienteAvanzaUnMes() {
        assertEquals("2026-12", GeneradorInforme.mesSiguiente("2026-11"))
    }

    @Test
    fun mesSiguienteDeDiciembrePasaAlAnioSiguiente() {
        assertEquals("2027-01", GeneradorInforme.mesSiguiente("2026-12"))
    }

    // ---------- nombre del mes ----------

    @Test
    fun nombreMesEstaEnEspanolConElAnio() {
        assertEquals("Enero 2026", GeneradorInforme.nombreMes("2026-01"))
        assertEquals("Septiembre 2026", GeneradorInforme.nombreMes("2026-09"))
        assertEquals("Diciembre 2026", GeneradorInforme.nombreMes("2026-12"))
    }

    @Test
    fun nombreMesDevuelveElTextoOriginalSiNoEsValido() {
        assertEquals("hola", GeneradorInforme.nombreMes("hola"))
        assertEquals("2026-13", GeneradorInforme.nombreMes("2026-13"))
    }

    // ---------- texto para compartir ----------

    @Test
    fun comoTextoArmaElInformeCompleto() {
        val informe = GeneradorInforme.generar(ejemplo, "2026-12")
        val esperado = listOf(
            "Junta de Vecinos Población Zaror",
            "Informe financiero de Diciembre 2026",
            "",
            "Ingresos: $40.000",
            "Gastos: $18.500",
            "Saldo del mes: $21.500",
            "",
            "Detalle de movimientos:",
            "- 2026-12-03 · Gasto · Cuenta de luz: $18.500",
            "- 2026-12-05 · Ingreso · Arriendo sede: $40.000"
        ).joinToString("\n")
        assertEquals(esperado, GeneradorInforme.comoTexto(informe))
    }

    @Test
    fun comoTextoIndicaCuandoNoHayMovimientos() {
        val texto = GeneradorInforme.comoTexto(GeneradorInforme.generar(ejemplo, "2026-01"))
        assertTrue(texto.contains("Informe financiero de Enero 2026"))
        assertTrue(texto.endsWith("Sin movimientos registrados en este mes."))
    }

    @Test
    fun comoTextoMuestraElSaldoNegativoConSigno() {
        val lista = listOf(mov(1, TipoMovimiento.GASTO, "Reparación", 500000, "2026-12-01"))
        val texto = GeneradorInforme.comoTexto(GeneradorInforme.generar(lista, "2026-12"))
        assertTrue(texto.contains("Saldo del mes: -$500.000"))
    }
}
