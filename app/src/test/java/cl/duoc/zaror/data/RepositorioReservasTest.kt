package cl.duoc.zaror.data

import cl.duoc.zaror.model.EstadoReserva
import cl.duoc.zaror.model.Reserva
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class RepositorioReservasTest {

    private lateinit var reservaDao: FakeReservaDao
    private lateinit var repo: Repositorio

    @Before
    fun preparar() {
        reservaDao = FakeReservaDao()
        repo = Repositorio(FakeUsuarioDao(), reservaDao, FakeMovimientoDao())
    }

    /** Deja una reserva ya guardada en el DAO falso, con el estado indicado. */
    private fun reservaExistente(
        id: Int,
        fecha: String,
        inicio: String,
        fin: String,
        estado: EstadoReserva
    ) {
        reservaDao.datos.add(
            Reserva(
                id = id, usuarioId = 1, vecino = "Vecina Demo", fecha = fecha,
                horaInicio = inicio, horaFin = fin, motivo = "Cumpleaños", estado = estado
            )
        )
    }

    private fun solicitar(fecha: String, inicio: String, fin: String): String? = runBlocking {
        repo.solicitarReserva(1, "Vecina Demo", fecha, inicio, fin, "Reunión")
    }

    // ---------- solicitar ----------

    @Test
    fun solicitarConHoraDeTerminoAnteriorDevuelveErrorYNoGuarda() {
        val error = solicitar("2026-12-05", "18:00", "15:00")
        assertNotNull(error)
        assertTrue(reservaDao.datos.isEmpty())
    }

    @Test
    fun solicitarConHorasIgualesDevuelveError() {
        assertNotNull(solicitar("2026-12-05", "15:00", "15:00"))
        assertTrue(reservaDao.datos.isEmpty())
    }

    @Test
    fun solicitarValidaGuardaLaReservaComoPendiente() {
        val error = solicitar("2026-12-05", "15:00", "20:00")
        assertNull(error)
        assertEquals(1, reservaDao.datos.size)
        val reserva = reservaDao.datos[0]
        assertEquals(EstadoReserva.PENDIENTE, reserva.estado)
        assertEquals("2026-12-05", reserva.fecha)
        assertEquals(1, reserva.usuarioId)
    }

    @Test
    fun solicitarQueSeSolapaConUnaConfirmadaDevuelveError() {
        reservaExistente(1, "2026-12-05", "15:00", "20:00", EstadoReserva.CONFIRMADA)
        assertNotNull(solicitar("2026-12-05", "18:00", "22:00"))
        assertEquals(1, reservaDao.datos.size)
    }

    @Test
    fun solicitarDentroDeUnaConfirmadaDevuelveError() {
        reservaExistente(1, "2026-12-05", "10:00", "20:00", EstadoReserva.CONFIRMADA)
        assertNotNull(solicitar("2026-12-05", "12:00", "14:00"))
    }

    @Test
    fun solicitarQueEnvuelveUnaConfirmadaDevuelveError() {
        reservaExistente(1, "2026-12-05", "12:00", "14:00", EstadoReserva.CONFIRMADA)
        assertNotNull(solicitar("2026-12-05", "10:00", "20:00"))
    }

    @Test
    fun solicitarJustoAntesODespuesDeUnaConfirmadaNoSeSolapa() {
        reservaExistente(1, "2026-12-05", "15:00", "20:00", EstadoReserva.CONFIRMADA)
        assertNull(solicitar("2026-12-05", "20:00", "22:00"))
        assertNull(solicitar("2026-12-05", "13:00", "15:00"))
        assertEquals(3, reservaDao.datos.size)
    }

    @Test
    fun solicitarElMismoHorarioOtroDiaNoSeSolapa() {
        reservaExistente(1, "2026-12-05", "15:00", "20:00", EstadoReserva.CONFIRMADA)
        assertNull(solicitar("2026-12-06", "15:00", "20:00"))
    }

    @Test
    fun lasReservasPendientesNoBloqueanNuevasSolicitudes() {
        reservaExistente(1, "2026-12-05", "15:00", "20:00", EstadoReserva.PENDIENTE)
        assertNull(solicitar("2026-12-05", "16:00", "18:00"))
    }

    @Test
    fun lasReservasRechazadasNoBloqueanNuevasSolicitudes() {
        reservaExistente(1, "2026-12-05", "15:00", "20:00", EstadoReserva.RECHAZADA)
        assertNull(solicitar("2026-12-05", "16:00", "18:00"))
    }

    // ---------- confirmar / rechazar ----------

    @Test
    fun confirmarSinSolapeCambiaElEstado() {
        reservaExistente(1, "2026-12-05", "15:00", "20:00", EstadoReserva.PENDIENTE)
        val error = runBlocking { repo.cambiarEstado(1, EstadoReserva.CONFIRMADA) }
        assertNull(error)
        assertEquals(EstadoReserva.CONFIRMADA, reservaDao.datos[0].estado)
    }

    @Test
    fun confirmarConSolapeDevuelveErrorYDejaLaReservaPendiente() {
        reservaExistente(1, "2026-12-05", "15:00", "20:00", EstadoReserva.CONFIRMADA)
        reservaExistente(2, "2026-12-05", "16:00", "18:00", EstadoReserva.PENDIENTE)
        val error = runBlocking { repo.cambiarEstado(2, EstadoReserva.CONFIRMADA) }
        assertNotNull(error)
        assertEquals(EstadoReserva.PENDIENTE, reservaDao.datos[1].estado)
    }

    @Test
    fun siempreSePuedeRechazarAunqueSeSolape() {
        reservaExistente(1, "2026-12-05", "15:00", "20:00", EstadoReserva.CONFIRMADA)
        reservaExistente(2, "2026-12-05", "16:00", "18:00", EstadoReserva.PENDIENTE)
        val error = runBlocking { repo.cambiarEstado(2, EstadoReserva.RECHAZADA) }
        assertNull(error)
        assertEquals(EstadoReserva.RECHAZADA, reservaDao.datos[1].estado)
    }

    @Test
    fun unaReservaConfirmadaNoChocaConsigoMisma() {
        reservaExistente(1, "2026-12-05", "15:00", "20:00", EstadoReserva.CONFIRMADA)
        assertNull(runBlocking { repo.cambiarEstado(1, EstadoReserva.CONFIRMADA) })
    }

    @Test
    fun cambiarEstadoDeUnaReservaInexistenteDevuelveError() {
        assertEquals("Reserva no encontrada", runBlocking { repo.cambiarEstado(99, EstadoReserva.CONFIRMADA) })
    }

    // ---------- editar ----------

    @Test
    fun editarActualizaLosDatosMantieneElSolicitanteYVuelveAPendiente() {
        reservaExistente(1, "2026-12-05", "15:00", "20:00", EstadoReserva.CONFIRMADA)
        val error = runBlocking { repo.editarReserva(1, "2026-12-06", "10:00", "12:00", "Taller") }
        assertNull(error)
        val reserva = reservaDao.datos[0]
        assertEquals(1, reserva.id)
        assertEquals("2026-12-06", reserva.fecha)
        assertEquals("10:00", reserva.horaInicio)
        assertEquals("12:00", reserva.horaFin)
        assertEquals("Taller", reserva.motivo)
        assertEquals(EstadoReserva.PENDIENTE, reserva.estado)
        assertEquals(1, reserva.usuarioId)
        assertEquals("Vecina Demo", reserva.vecino)
    }

    @Test
    fun editarConHorarioInvalidoDevuelveErrorYNoCambiaNada() {
        reservaExistente(1, "2026-12-05", "15:00", "20:00", EstadoReserva.PENDIENTE)
        val error = runBlocking { repo.editarReserva(1, "2026-12-06", "18:00", "10:00", "Taller") }
        assertNotNull(error)
        assertEquals("2026-12-05", reservaDao.datos[0].fecha)
        assertEquals("Cumpleaños", reservaDao.datos[0].motivo)
    }

    @Test
    fun editarSoloElMotivoNoChocaConElMismoHorarioConfirmado() {
        reservaExistente(1, "2026-12-05", "15:00", "20:00", EstadoReserva.CONFIRMADA)
        val error = runBlocking { repo.editarReserva(1, "2026-12-05", "15:00", "20:00", "Otro motivo") }
        assertNull(error)
        assertEquals("Otro motivo", reservaDao.datos[0].motivo)
    }

    @Test
    fun editarHaciaUnHorarioOcupadoPorOtraConfirmadaDevuelveError() {
        reservaExistente(1, "2026-12-05", "15:00", "20:00", EstadoReserva.CONFIRMADA)
        reservaExistente(2, "2026-12-05", "10:00", "12:00", EstadoReserva.PENDIENTE)
        val error = runBlocking { repo.editarReserva(2, "2026-12-05", "16:00", "18:00", "Taller") }
        assertNotNull(error)
        assertEquals("10:00", reservaDao.datos[1].horaInicio)
    }

    @Test
    fun editarUnaReservaInexistenteDevuelveError() {
        assertEquals(
            "Reserva no encontrada",
            runBlocking { repo.editarReserva(99, "2026-12-06", "10:00", "12:00", "Taller") }
        )
    }

    // ---------- eliminar ----------

    @Test
    fun eliminarQuitaSoloLaReservaIndicada() {
        reservaExistente(1, "2026-12-05", "15:00", "20:00", EstadoReserva.PENDIENTE)
        reservaExistente(2, "2026-12-06", "15:00", "20:00", EstadoReserva.PENDIENTE)
        runBlocking { repo.eliminarReserva(1) }
        assertEquals(1, reservaDao.datos.size)
        assertEquals(2, reservaDao.datos[0].id)
    }
}
