package cl.duoc.zaror.data.remoto

import cl.duoc.zaror.model.EstadoReserva
import cl.duoc.zaror.model.Reserva

/**
 * Reserva tal como la maneja el microservicio. El solicitante se identifica por su nombre de usuario
 * (y no por el id), porque el id local de Room y el del servidor no coinciden.
 */
data class ReservaDto(
    val id: Long? = null,
    val nombreUsuario: String? = null,
    val vecino: String? = null,
    val fecha: String? = null,        // AAAA-MM-DD
    val horaInicio: String? = null,   // HH:mm
    val horaFin: String? = null,      // HH:mm
    val motivo: String? = null,
    val estado: String? = null        // "PENDIENTE", "CONFIRMADA" o "RECHAZADA"
) {
    private fun datosValidos(): Boolean {
        val patronHora = Regex("([01]\\d|2[0-3]):[0-5]\\d")
        return !nombreUsuario.isNullOrBlank() && !vecino.isNullOrBlank() && !motivo.isNullOrBlank() &&
            fecha != null && Regex("\\d{4}-\\d{2}-\\d{2}").matches(fecha) &&
            horaInicio != null && patronHora.matches(horaInicio) &&
            horaFin != null && patronHora.matches(horaFin) &&
            horaFin > horaInicio &&
            EstadoReserva.values().any { it.name == estado }
    }

    /** True si la reserva trae todos los datos y sus horarios tienen sentido. */
    fun esValida(): Boolean = datosValidos()

    /** Convierte a nuestro modelo, asignando el id local del solicitante; null si los datos no sirven. */
    fun aModelo(usuarioId: Int): Reserva? {
        if (!datosValidos()) return null
        return Reserva(
            usuarioId = usuarioId, vecino = vecino!!.trim(), fecha = fecha!!,
            horaInicio = horaInicio!!, horaFin = horaFin!!, motivo = motivo!!.trim(),
            estado = EstadoReserva.valueOf(estado!!)
        )
    }

    companion object {
        fun desde(r: Reserva, nombreUsuario: String) = ReservaDto(
            nombreUsuario = nombreUsuario, vecino = r.vecino, fecha = r.fecha,
            horaInicio = r.horaInicio, horaFin = r.horaFin, motivo = r.motivo, estado = r.estado.name
        )
    }
}
