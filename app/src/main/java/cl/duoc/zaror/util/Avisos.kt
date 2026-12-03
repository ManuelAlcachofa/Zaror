package cl.duoc.zaror.util

import cl.duoc.zaror.model.Movimiento
import cl.duoc.zaror.model.Reserva
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/** Título y texto de una notificación. */
data class Aviso(val titulo: String, val texto: String)

/** Lógica pura (sin Android) de las notificaciones: textos y momento del recordatorio. */
object Avisos {

    /** Hora del día (hora local) a la que se envía el recordatorio, el día anterior al arriendo. */
    val HORA_RECORDATORIO: LocalTime = LocalTime.of(9, 0)

    private fun detalle(r: Reserva) = "el ${r.fecha} de ${r.horaInicio} a ${r.horaFin}"

    fun reservaConfirmada(r: Reserva) = Aviso(
        "Reserva confirmada",
        "Tu arriendo de la sede ${detalle(r)} fue confirmado."
    )

    fun reservaRechazada(r: Reserva) = Aviso(
        "Reserva rechazada",
        "Tu solicitud de arriendo ${detalle(r)} no pudo ser aceptada."
    )

    fun recordatorio(r: Reserva) = Aviso(
        "Recordatorio de arriendo",
        "Mañana tienes la sede reservada ${detalle(r)} (${r.motivo})."
    )

    fun pagoRegistrado(m: Movimiento) = Aviso(
        "Pago registrado",
        "${m.concepto}: ${m.monto.comoPesos()} (${m.fecha})"
    )

    /**
     * Momento (milisegundos desde 1970) en que se debe recordar un arriendo: el día anterior
     * a las 09:00. Devuelve null si ese momento ya pasó o si la fecha no es válida.
     */
    fun momentoRecordatorio(fecha: String, ahoraMillis: Long, zona: ZoneId = ZoneId.systemDefault()): Long? {
        val dia = try {
            LocalDate.parse(fecha)
        } catch (e: Exception) {
            return null
        }
        val momento = LocalDateTime.of(dia.minusDays(1), HORA_RECORDATORIO)
            .atZone(zona).toInstant().toEpochMilli()
        return if (momento > ahoraMillis) momento else null
    }
}
