package cl.duoc.zaror.data

import android.content.Context
import cl.duoc.zaror.model.EstadoReserva
import cl.duoc.zaror.model.Movimiento
import cl.duoc.zaror.model.Reserva
import cl.duoc.zaror.model.Rol
import cl.duoc.zaror.model.TipoMovimiento
import cl.duoc.zaror.model.Usuario
import kotlinx.coroutines.flow.Flow

/**
 * Repositorio: único punto de acceso a los datos y lugar de las reglas de negocio.
 * Hoy usa Room (SQLite local); más adelante se le suma Retrofit sin tocar las pantallas.
 * Las funciones que devuelven String? entregan un mensaje de error, o null si todo salió bien.
 */
class Repositorio(
    private val usuarioDao: UsuarioDao,
    private val reservaDao: ReservaDao,
    private val movimientoDao: MovimientoDao
) {
    val usuarios: Flow<List<Usuario>> = usuarioDao.observarTodos()
    val reservas: Flow<List<Reserva>> = reservaDao.observarTodas()
    val movimientos: Flow<List<Movimiento>> = movimientoDao.observarTodos()

    // ---------- Usuarios ----------

    /** Devuelve el usuario si las credenciales son correctas, o null si no. */
    suspend fun autenticar(usuario: String, clave: String): Usuario? =
        usuarioDao.autenticar(usuario.trim().lowercase(), clave)

    suspend fun crearUsuario(nombre: String, nombreUsuario: String, clave: String, rol: Rol): String? {
        val login = nombreUsuario.trim().lowercase()
        if (usuarioDao.buscarPorNombreUsuario(login) != null) {
            return "Ese nombre de usuario ya está en uso"
        }
        usuarioDao.insertar(Usuario(nombreUsuario = login, clave = clave, nombre = nombre.trim(), rol = rol))
        return null
    }

    /** Si [nuevaClave] viene vacía, se mantiene la contraseña actual. */
    suspend fun editarUsuario(id: Int, nombre: String, rol: Rol, nuevaClave: String): String? {
        val actual = usuarioDao.buscar(id) ?: return "Usuario no encontrado"
        if (actual.rol == Rol.DIRECTIVA && rol != Rol.DIRECTIVA && usuarioDao.contarDirectivos() <= 1) {
            return "Debe existir al menos un usuario de la directiva"
        }
        usuarioDao.actualizar(
            actual.copy(
                nombre = nombre.trim(),
                rol = rol,
                clave = if (nuevaClave.isBlank()) actual.clave else nuevaClave
            )
        )
        return null
    }

    suspend fun eliminarUsuario(id: Int): String? {
        val actual = usuarioDao.buscar(id) ?: return "Usuario no encontrado"
        if (actual.rol == Rol.DIRECTIVA && usuarioDao.contarDirectivos() <= 1) {
            return "Debe existir al menos un usuario de la directiva"
        }
        usuarioDao.eliminar(id)
        return null
    }

    /** Guarda un usuario que llegó del servidor (mismas reglas que crearlo a mano). */
    suspend fun importarUsuario(u: Usuario): String? = crearUsuario(u.nombre, u.nombreUsuario, u.clave, u.rol)

    // ---------- Reservas ----------

    /** Guarda una reserva que llegó del servidor, respetando su estado (no pasa por la regla de solapes). */
    suspend fun importarReserva(reserva: Reserva) {
        reservaDao.insertar(reserva.copy(id = 0))
    }

    suspend fun solicitarReserva(
        usuarioId: Int, vecino: String, fecha: String, inicio: String, fin: String, motivo: String
    ): String? {
        if (fin <= inicio) return "La hora de término debe ser posterior a la de inicio"
        if (reservaDao.contarSolapes(fecha, inicio, fin, excluirId = 0) > 0) {
            return "Ya existe un arriendo confirmado en ese horario"
        }
        reservaDao.insertar(
            Reserva(
                usuarioId = usuarioId, vecino = vecino, fecha = fecha,
                horaInicio = inicio, horaFin = fin, motivo = motivo
            )
        )
        return null
    }

    /** Al editar, la reserva vuelve a estado PENDIENTE para que la directiva la confirme de nuevo. */
    suspend fun editarReserva(id: Int, fecha: String, inicio: String, fin: String, motivo: String): String? {
        val reserva = reservaDao.buscar(id) ?: return "Reserva no encontrada"
        if (fin <= inicio) return "La hora de término debe ser posterior a la de inicio"
        if (reservaDao.contarSolapes(fecha, inicio, fin, excluirId = id) > 0) {
            return "Ya existe un arriendo confirmado en ese horario"
        }
        reservaDao.actualizar(
            reserva.copy(
                fecha = fecha, horaInicio = inicio, horaFin = fin, motivo = motivo,
                estado = EstadoReserva.PENDIENTE
            )
        )
        return null
    }

    suspend fun eliminarReserva(id: Int) {
        reservaDao.eliminar(id)
    }

    suspend fun cambiarEstado(id: Int, estado: EstadoReserva): String? {
        val reserva = reservaDao.buscar(id) ?: return "Reserva no encontrada"
        if (estado == EstadoReserva.CONFIRMADA &&
            reservaDao.contarSolapes(reserva.fecha, reserva.horaInicio, reserva.horaFin, excluirId = id) > 0
        ) {
            return "No se puede confirmar: se solapa con otro arriendo confirmado"
        }
        reservaDao.actualizar(reserva.copy(estado = estado))
        return null
    }

    // ---------- Finanzas ----------

    suspend fun registrarMovimiento(
        tipo: TipoMovimiento, concepto: String, monto: Int, fecha: String, comprobante: String? = null
    ) {
        movimientoDao.insertar(
            Movimiento(tipo = tipo, concepto = concepto, monto = monto, fecha = fecha, comprobante = comprobante)
        )
    }

    /** [comprobante] es obligatorio a propósito: null significa "sin foto", así nunca se borra una por olvido. */
    suspend fun editarMovimiento(
        id: Int, tipo: TipoMovimiento, concepto: String, monto: Int, fecha: String, comprobante: String?
    ) {
        movimientoDao.actualizar(
            Movimiento(id = id, tipo = tipo, concepto = concepto, monto = monto, fecha = fecha, comprobante = comprobante)
        )
    }

    suspend fun eliminarMovimiento(id: Int) {
        movimientoDao.eliminar(id)
    }

    companion object {
        fun crear(context: Context): Repositorio {
            val db = AppDatabase.obtener(context)
            return Repositorio(db.usuarioDao(), db.reservaDao(), db.movimientoDao())
        }
    }
}
