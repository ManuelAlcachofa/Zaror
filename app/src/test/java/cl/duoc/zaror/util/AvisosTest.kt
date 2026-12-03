package cl.duoc.zaror.util

import cl.duoc.zaror.model.EstadoReserva
import cl.duoc.zaror.model.Movimiento
import cl.duoc.zaror.model.Reserva
import cl.duoc.zaror.model.TipoMovimiento
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AvisosTest {

    private val zona = ZoneId.of("UTC")
    private fun millis(texto: String) = LocalDateTime.parse(texto).atZone(zona).toInstant().toEpochMilli()

    private val reserva = Reserva(
        id = 1, usuarioId = 1, vecino = "Vecina Demo 1", fecha = "2026-12-05",
        horaInicio = "15:00", horaFin = "20:00", motivo = "Cumpleaños", estado = EstadoReserva.CONFIRMADA
    )

    @Test
    fun confirmadaMencionaFechaYHorario() {
        val aviso = Avisos.reservaConfirmada(reserva)
        assertEquals("Reserva confirmada", aviso.titulo)
        assertTrue(aviso.texto.contains("2026-12-05"))
        assertTrue(aviso.texto.contains("15:00 a 20:00"))
    }

    @Test
    fun rechazadaTieneTituloPropio() {
        assertEquals("Reserva rechazada", Avisos.reservaRechazada(reserva).titulo)
    }

    @Test
    fun recordatorioIncluyeElMotivo() {
        val aviso = Avisos.recordatorio(reserva)
        assertEquals("Recordatorio de arriendo", aviso.titulo)
        assertTrue(aviso.texto.contains("Cumpleaños"))
    }

    @Test
    fun pagoRegistradoMuestraConceptoYMontoEnPesos() {
        val m = Movimiento(1, TipoMovimiento.INGRESO, "Arriendo sede", 40000, "2026-12-05")
        val aviso = Avisos.pagoRegistrado(m)
        assertEquals("Pago registrado", aviso.titulo)
        assertEquals("Arriendo sede: $40.000 (2026-12-05)", aviso.texto)
    }

    @Test
    fun recordatorioEsElDiaAnteriorALas9() {
        val ahora = millis("2026-12-01T10:00:00")
        assertEquals(millis("2026-12-04T09:00:00"), Avisos.momentoRecordatorio("2026-12-05", ahora, zona))
    }

    @Test
    fun recordatorioCruzaElCambioDeMes() {
        val ahora = millis("2026-12-20T10:00:00")
        assertEquals(millis("2026-12-31T09:00:00"), Avisos.momentoRecordatorio("2027-01-01", ahora, zona))
    }

    @Test
    fun siElMomentoYaPasoNoHayRecordatorio() {
        val ahora = millis("2026-12-04T09:30:00")
        assertNull(Avisos.momentoRecordatorio("2026-12-05", ahora, zona))
    }

    @Test
    fun conLaFechaDeHoyNoHayRecordatorio() {
        val ahora = millis("2026-12-05T08:00:00")
        assertNull(Avisos.momentoRecordatorio("2026-12-05", ahora, zona))
    }

    @Test
    fun unaFechaInvalidaNoFalla() {
        assertNull(Avisos.momentoRecordatorio("hola", 0L, zona))
        assertNull(Avisos.momentoRecordatorio("", 0L, zona))
    }
}
