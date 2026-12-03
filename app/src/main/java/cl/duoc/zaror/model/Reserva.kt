package cl.duoc.zaror.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Solicitud de arriendo de la sede. */
@Entity(tableName = "reservas")
data class Reserva(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val usuarioId: Int,       // quién la solicitó
    val vecino: String,       // nombre del solicitante al momento de pedirla
    val fecha: String,        // formato AAAA-MM-DD
    val horaInicio: String,   // formato HH:mm
    val horaFin: String,      // formato HH:mm
    val motivo: String,
    val estado: EstadoReserva = EstadoReserva.PENDIENTE
)
