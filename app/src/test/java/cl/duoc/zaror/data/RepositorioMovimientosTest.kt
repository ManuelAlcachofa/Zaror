package cl.duoc.zaror.data

import cl.duoc.zaror.model.TipoMovimiento
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class RepositorioMovimientosTest {

    private lateinit var movimientoDao: FakeMovimientoDao
    private lateinit var repo: Repositorio

    @Before
    fun preparar() {
        movimientoDao = FakeMovimientoDao()
        repo = Repositorio(FakeUsuarioDao(), FakeReservaDao(), movimientoDao)
    }

    @Test
    fun registrarGuardaElMovimientoConSusDatos() {
        runBlocking { repo.registrarMovimiento(TipoMovimiento.GASTO, "Cuenta de luz", 18500, "2026-11-03") }
        val m = movimientoDao.datos.single()
        assertEquals(TipoMovimiento.GASTO, m.tipo)
        assertEquals("Cuenta de luz", m.concepto)
        assertEquals(18500, m.monto)
        assertEquals("2026-11-03", m.fecha)
    }

    @Test
    fun editarReemplazaLosDatosSinCambiarElId() {
        runBlocking { repo.registrarMovimiento(TipoMovimiento.GASTO, "Cuenta de luz", 18500, "2026-11-03") }
        val id = movimientoDao.datos[0].id
        runBlocking { repo.editarMovimiento(id, TipoMovimiento.INGRESO, "Arriendo", 40000, "2026-12-05", null) }
        val m = movimientoDao.datos.single()
        assertEquals(id, m.id)
        assertEquals(TipoMovimiento.INGRESO, m.tipo)
        assertEquals("Arriendo", m.concepto)
        assertEquals(40000, m.monto)
        assertEquals("2026-12-05", m.fecha)
    }

    @Test
    fun eliminarQuitaSoloElMovimientoIndicado() {
        runBlocking {
            repo.registrarMovimiento(TipoMovimiento.GASTO, "Luz", 18500, "2026-11-03")
            repo.registrarMovimiento(TipoMovimiento.GASTO, "Agua", 12300, "2026-11-04")
        }
        val idLuz = movimientoDao.datos.first { it.concepto == "Luz" }.id
        runBlocking { repo.eliminarMovimiento(idLuz) }
        assertEquals(listOf("Agua"), movimientoDao.datos.map { it.concepto })
    }

    @Test
    fun registrarSinFotoDejaElComprobanteVacio() {
        runBlocking { repo.registrarMovimiento(TipoMovimiento.GASTO, "Luz", 18500, "2026-11-03") }
        assertNull(movimientoDao.datos.single().comprobante)
    }

    @Test
    fun registrarGuardaElNombreDeLaFoto() {
        runBlocking { repo.registrarMovimiento(TipoMovimiento.GASTO, "Luz", 18500, "2026-11-03", "comprobante_1.jpg") }
        assertEquals("comprobante_1.jpg", movimientoDao.datos.single().comprobante)
    }

    @Test
    fun editarPuedeCambiarOQuitarLaFoto() {
        runBlocking { repo.registrarMovimiento(TipoMovimiento.GASTO, "Luz", 18500, "2026-11-03", "comprobante_1.jpg") }
        val id = movimientoDao.datos.single().id
        runBlocking { repo.editarMovimiento(id, TipoMovimiento.GASTO, "Luz", 18500, "2026-11-03", "comprobante_2.jpg") }
        assertEquals("comprobante_2.jpg", movimientoDao.datos.single().comprobante)
        runBlocking { repo.editarMovimiento(id, TipoMovimiento.GASTO, "Luz", 18500, "2026-11-03", null) }
        assertNull(movimientoDao.datos.single().comprobante)
    }
}
