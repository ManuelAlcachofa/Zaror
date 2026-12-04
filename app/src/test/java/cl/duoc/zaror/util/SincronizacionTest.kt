package cl.duoc.zaror.util

import cl.duoc.zaror.data.remoto.MovimientoDto
import cl.duoc.zaror.model.Movimiento
import cl.duoc.zaror.model.TipoMovimiento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SincronizacionTest {

    private fun mov(tipo: TipoMovimiento, concepto: String, monto: Int, fecha: String, id: Int = 0) =
        Movimiento(id = id, tipo = tipo, concepto = concepto, monto = monto, fecha = fecha)

    private val luz = mov(TipoMovimiento.GASTO, "Cuenta de luz", 18500, "2026-11-03")
    private val agua = mov(TipoMovimiento.GASTO, "Cuenta de agua", 12300, "2026-11-04")
    private val arriendo = mov(TipoMovimiento.INGRESO, "Arriendo sede", 40000, "2026-12-05")

    // ---------- calcular ----------

    @Test
    fun listasIgualesNoGeneranTrabajo() {
        val plan = Sincronizacion.calcular(listOf(luz, agua), listOf(agua, luz))
        assertTrue(plan.subir.isEmpty())
        assertTrue(plan.bajar.isEmpty())
    }

    @Test
    fun loQueSoloExisteAquiSeSube() {
        val plan = Sincronizacion.calcular(listOf(luz, arriendo), listOf(luz))
        assertEquals(listOf(arriendo), plan.subir)
        assertTrue(plan.bajar.isEmpty())
    }

    @Test
    fun loQueSoloExisteEnElServidorSeBaja() {
        val plan = Sincronizacion.calcular(listOf(luz), listOf(luz, agua))
        assertTrue(plan.subir.isEmpty())
        assertEquals(listOf(agua), plan.bajar)
    }

    @Test
    fun sePuedeSubirYBajarALaVez() {
        val plan = Sincronizacion.calcular(listOf(luz, arriendo), listOf(luz, agua))
        assertEquals(listOf(arriendo), plan.subir)
        assertEquals(listOf(agua), plan.bajar)
    }

    @Test
    fun losIdsNoCuentanParaCompararMovimientos() {
        val plan = Sincronizacion.calcular(listOf(luz.copy(id = 7)), listOf(luz.copy(id = 99)))
        assertTrue(plan.subir.isEmpty() && plan.bajar.isEmpty())
    }

    @Test
    fun elConceptoSeComparaSinMayusculasNiEspaciosSobrantes() {
        val plan = Sincronizacion.calcular(listOf(luz), listOf(luz.copy(concepto = "  CUENTA DE LUZ ")))
        assertTrue(plan.subir.isEmpty() && plan.bajar.isEmpty())
    }

    @Test
    fun uncambioDeMontoLoHaceUnMovimientoDistinto() {
        val plan = Sincronizacion.calcular(listOf(luz), listOf(luz.copy(monto = 19000)))
        assertEquals(1, plan.subir.size)
        assertEquals(1, plan.bajar.size)
    }

    @Test
    fun noSeSuben_ni_BajanDuplicados() {
        val plan = Sincronizacion.calcular(listOf(arriendo, arriendo), listOf(agua, agua))
        assertEquals(1, plan.subir.size)
        assertEquals(1, plan.bajar.size)
    }

    @Test
    fun conAmbosLadosVaciosNoHayTrabajo() {
        val plan = Sincronizacion.calcular(emptyList(), emptyList())
        assertTrue(plan.subir.isEmpty() && plan.bajar.isEmpty())
    }

    // ---------- mensaje ----------

    @Test
    fun mensajeCuandoTodoCoincide() {
        assertEquals("Todo está sincronizado", Sincronizacion.mensaje(PlanSincronizacion(emptyList(), emptyList())))
    }

    @Test
    fun mensajeCuentaLosEnviadosYLosRecibidos() {
        val plan = PlanSincronizacion(listOf(luz, agua), listOf(arriendo))
        assertEquals("Sincronizado: enviados 2, recibidos 1", Sincronizacion.mensaje(plan))
    }

    // ---------- urlBase ----------

    @Test
    fun urlBaseAgregaHttpYBarraFinal() {
        assertEquals("http://192.168.1.5:8080/", Sincronizacion.urlBase("192.168.1.5:8080"))
    }

    @Test
    fun urlBaseNoRepiteElProtocoloNiLaBarra() {
        assertEquals("http://10.0.2.2:8080/", Sincronizacion.urlBase(" http://10.0.2.2:8080/ "))
        assertEquals("http://10.0.2.2:8080/", Sincronizacion.urlBase("HTTP://10.0.2.2:8080"))
    }

    @Test
    fun urlBaseVaciaUsaLaDireccionDelEmulador() {
        assertEquals("http://10.0.2.2:8080/", Sincronizacion.urlBase("   "))
    }

    // ---------- DTO del servidor ----------

    @Test
    fun dtoValidoSeConvierteAlModelo() {
        val m = MovimientoDto(5L, "GASTO", "  Luz ", 18500, "2026-11-03").aModelo()
        assertEquals(mov(TipoMovimiento.GASTO, "Luz", 18500, "2026-11-03"), m)
    }

    @Test
    fun dtoConDatosInvalidosNoSeConvierte() {
        assertNull(MovimientoDto(1L, "OTRO", "Luz", 100, "2026-11-03").aModelo())
        assertNull(MovimientoDto(1L, "GASTO", "  ", 100, "2026-11-03").aModelo())
        assertNull(MovimientoDto(1L, "GASTO", "Luz", 0, "2026-11-03").aModelo())
        assertNull(MovimientoDto(1L, "GASTO", "Luz", 100, "03/11/2026").aModelo())
        assertNull(MovimientoDto().aModelo())
    }

    @Test
    fun dtoParaEnviarNoLlevaId() {
        val dto = MovimientoDto.desde(arriendo.copy(id = 12))
        assertNull(dto.id)
        assertEquals("INGRESO", dto.tipo)
        assertEquals(40000, dto.monto)
    }
}
