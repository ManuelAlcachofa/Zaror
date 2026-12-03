package cl.duoc.zaror.data

import cl.duoc.zaror.model.EstadoReserva
import cl.duoc.zaror.model.Movimiento
import cl.duoc.zaror.model.Reserva
import cl.duoc.zaror.model.Rol
import cl.duoc.zaror.model.Usuario
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/*
 * DAOs falsos que guardan los datos en listas en memoria.
 * Permiten probar las reglas del Repositorio sin Android ni base de datos.
 * Las consultas se imitan con la misma lógica que el SQL de los DAOs reales.
 */

class FakeUsuarioDao : UsuarioDao {
    val datos = mutableListOf<Usuario>()
    private val flujo = MutableStateFlow<List<Usuario>>(emptyList())

    override fun observarTodos(): Flow<List<Usuario>> = flujo

    override suspend fun autenticar(usuario: String, clave: String): Usuario? =
        datos.firstOrNull { it.nombreUsuario == usuario && it.clave == clave }

    override suspend fun buscarPorNombreUsuario(usuario: String): Usuario? =
        datos.firstOrNull { it.nombreUsuario == usuario }

    override suspend fun buscar(id: Int): Usuario? = datos.firstOrNull { it.id == id }

    override suspend fun contarDirectivos(): Int = datos.count { it.rol == Rol.DIRECTIVA }

    override suspend fun insertar(usuario: Usuario) {
        val nuevoId = (datos.maxOfOrNull { it.id } ?: 0) + 1
        datos.add(usuario.copy(id = nuevoId))
        publicar()
    }

    override suspend fun actualizar(usuario: Usuario) {
        val i = datos.indexOfFirst { it.id == usuario.id }
        if (i >= 0) datos[i] = usuario
        publicar()
    }

    override suspend fun eliminar(id: Int) {
        datos.removeAll { it.id == id }
        publicar()
    }

    private fun publicar() {
        flujo.value = datos.toList()
    }
}

class FakeReservaDao : ReservaDao {
    val datos = mutableListOf<Reserva>()
    private val flujo = MutableStateFlow<List<Reserva>>(emptyList())

    override fun observarTodas(): Flow<List<Reserva>> = flujo

    override suspend fun buscar(id: Int): Reserva? = datos.firstOrNull { it.id == id }

    /** Misma condición que el SQL real: confirmadas, mismo día, horarios que se cruzan, distinta reserva. */
    override suspend fun contarSolapes(fecha: String, inicio: String, fin: String, excluirId: Int): Int =
        datos.count {
            it.estado == EstadoReserva.CONFIRMADA &&
                it.fecha == fecha &&
                it.horaInicio < fin && it.horaFin > inicio &&
                it.id != excluirId
        }

    override suspend fun insertar(reserva: Reserva) {
        val nuevoId = (datos.maxOfOrNull { it.id } ?: 0) + 1
        datos.add(reserva.copy(id = nuevoId))
        publicar()
    }

    override suspend fun actualizar(reserva: Reserva) {
        val i = datos.indexOfFirst { it.id == reserva.id }
        if (i >= 0) datos[i] = reserva
        publicar()
    }

    override suspend fun eliminar(id: Int) {
        datos.removeAll { it.id == id }
        publicar()
    }

    private fun publicar() {
        flujo.value = datos.toList()
    }
}

class FakeMovimientoDao : MovimientoDao {
    val datos = mutableListOf<Movimiento>()
    private val flujo = MutableStateFlow<List<Movimiento>>(emptyList())

    override fun observarTodos(): Flow<List<Movimiento>> = flujo

    override suspend fun insertar(movimiento: Movimiento) {
        val nuevoId = (datos.maxOfOrNull { it.id } ?: 0) + 1
        datos.add(movimiento.copy(id = nuevoId))
        publicar()
    }

    override suspend fun actualizar(movimiento: Movimiento) {
        val i = datos.indexOfFirst { it.id == movimiento.id }
        if (i >= 0) datos[i] = movimiento
        publicar()
    }

    override suspend fun eliminar(id: Int) {
        datos.removeAll { it.id == id }
        publicar()
    }

    private fun publicar() {
        flujo.value = datos.toList()
    }
}
