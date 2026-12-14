package cl.duoc.zaror.data

import cl.duoc.zaror.model.EstadoReserva
import cl.duoc.zaror.model.Reserva
import cl.duoc.zaror.model.Rol
import cl.duoc.zaror.model.Usuario
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/** Lo que usa la sincronización para guardar datos que llegan del servidor. */
class RepositorioImportacionTest {

    private lateinit var usuarioDao: FakeUsuarioDao
    private lateinit var reservaDao: FakeReservaDao
    private lateinit var repo: Repositorio

    @Before
    fun preparar() {
        usuarioDao = FakeUsuarioDao()
        reservaDao = FakeReservaDao()
        repo = Repositorio(usuarioDao, reservaDao, FakeMovimientoDao())
    }

    private fun reserva(estado: EstadoReserva, inicio: String = "15:00", fin: String = "20:00") =
        Reserva(id = 99, usuarioId = 1, vecino = "Vecina", fecha = "2026-12-05",
            horaInicio = inicio, horaFin = fin, motivo = "Cumpleaños", estado = estado)

    @Test
    fun importarUsuarioConservaClaveYRol() {
        val error = runBlocking { repo.importarUsuario(Usuario(0, "secretaria", "abcd", "Secretaría", Rol.DIRECTIVA)) }
        assertNull(error)
        val guardado = usuarioDao.datos.single()
        assertEquals("abcd", guardado.clave)
        assertEquals(Rol.DIRECTIVA, guardado.rol)
    }

    @Test
    fun importarUnUsuarioRepetidoDaError() {
        runBlocking { repo.importarUsuario(Usuario(0, "vecina1", "1234", "Vecina", Rol.VECINO)) }
        val error = runBlocking { repo.importarUsuario(Usuario(0, "vecina1", "9999", "Otra", Rol.VECINO)) }
        assertNotNull(error)
        assertEquals(1, usuarioDao.datos.size)
    }

    @Test
    fun importarReservaRespetaElEstadoQueLlegaDelServidor() {
        runBlocking { repo.importarReserva(reserva(EstadoReserva.CONFIRMADA)) }
        assertEquals(EstadoReserva.CONFIRMADA, reservaDao.datos.single().estado)
    }

    @Test
    fun importarReservaIgnoraElIdQueTraia() {
        runBlocking { repo.importarReserva(reserva(EstadoReserva.PENDIENTE)) }
        assertEquals(1, reservaDao.datos.single().id)
    }

    @Test
    fun importarReservaNoPasaPorLaReglaDeSolapes() {
        runBlocking {
            repo.importarReserva(reserva(EstadoReserva.CONFIRMADA))
            repo.importarReserva(reserva(EstadoReserva.RECHAZADA, inicio = "16:00", fin = "18:00"))
        }
        assertEquals(2, reservaDao.datos.size)
    }
}
