package cl.duoc.zaror.data.remoto

import cl.duoc.zaror.model.Movimiento
import cl.duoc.zaror.model.TipoMovimiento

/** Movimiento tal como lo envía y recibe el microservicio Spring Boot (JSON). */
data class MovimientoDto(
    val id: Long? = null,
    val tipo: String? = null,       // "INGRESO" o "GASTO"
    val concepto: String? = null,
    val monto: Int? = null,
    val fecha: String? = null       // AAAA-MM-DD
) {
    /** Convierte a nuestro modelo; devuelve null si el servidor mandó datos incompletos o inválidos. */
    fun aModelo(): Movimiento? {
        val tipoMov = TipoMovimiento.values().firstOrNull { it.name == tipo } ?: return null
        val texto = concepto?.trim()
        if (texto.isNullOrEmpty()) return null
        val importe = monto ?: return null
        if (importe <= 0) return null
        val dia = fecha ?: return null
        if (!Regex("\\d{4}-\\d{2}-\\d{2}").matches(dia)) return null
        return Movimiento(tipo = tipoMov, concepto = texto, monto = importe, fecha = dia)
    }

    companion object {
        fun desde(m: Movimiento) = MovimientoDto(
            tipo = m.tipo.name, concepto = m.concepto, monto = m.monto, fecha = m.fecha
        )
    }
}
