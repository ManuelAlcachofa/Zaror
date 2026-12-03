package cl.duoc.zaror.model

/** Estados posibles de una solicitud de arriendo. */
enum class EstadoReserva(val etiqueta: String) {
    PENDIENTE("Pendiente"),
    CONFIRMADA("Confirmada"),
    RECHAZADA("Rechazada")
}
