package cl.duoc.zaror.data.remoto

import android.content.Context
import android.util.Log
import cl.duoc.zaror.data.Repositorio
import cl.duoc.zaror.util.ResumenSincronizacion
import cl.duoc.zaror.util.Sincronizacion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import retrofit2.HttpException

/** Guarda la dirección del servidor que eligió el usuario. */
class ConfigServidor(contexto: Context) {

    private val prefs = contexto.applicationContext.getSharedPreferences("servidor", Context.MODE_PRIVATE)

    var direccion: String
        get() = prefs.getString("direccion", Sincronizacion.DIRECCION_POR_DEFECTO)
            ?: Sincronizacion.DIRECCION_POR_DEFECTO
        set(valor) {
            prefs.edit().putString("direccion", valor.trim().ifEmpty { Sincronizacion.DIRECCION_POR_DEFECTO }).apply()
        }
}

/**
 * Sincroniza la base local (Room) con el microservicio: sube lo que el servidor no tiene y baja
 * lo que la app no tiene. Orden: usuarios, reservas y movimientos (las reservas necesitan a sus usuarios).
 * Si el servidor no responde, la app sigue funcionando con sus datos locales.
 */
class SincronizadorServidor(
    private val repo: Repositorio,
    private val config: ConfigServidor
) {
    private companion object {
        const val ETIQUETA = "Sincronizacion"
    }

    /** Devuelve un mensaje para mostrar al usuario (éxito o error); nunca lanza excepciones. */
    suspend fun sincronizar(): String {
        return try {
            val api = ServidorApi.crear(Sincronizacion.urlBase(config.direccion))
            var omitidos = 0

            // ---- 1. Usuarios ----
            val usuariosRemotos = api.listarUsuarios().mapNotNull { it.aModelo() }
            val planUsuarios = Sincronizacion.diferencias(
                repo.usuarios.first(), usuariosRemotos, Sincronizacion::claveUsuario
            )
            var usuariosEnviados = 0
            planUsuarios.subir.forEach {
                if (intentar { api.crearUsuario(UsuarioDto.desde(it)) }) usuariosEnviados++ else omitidos++
            }
            var usuariosRecibidos = 0
            planUsuarios.bajar.forEach {
                if (repo.importarUsuario(it) == null) usuariosRecibidos++ else omitidos++
            }

            // ---- 2. Reservas (se identifican por el nombre de usuario del solicitante) ----
            val usuariosLocales = repo.usuarios.first()
            val loginPorId = usuariosLocales.associate { it.id to it.nombreUsuario }
            val idPorLogin = usuariosLocales.associate { it.nombreUsuario to it.id }
            val reservasLocales = repo.reservas.first().mapNotNull { r ->
                loginPorId[r.usuarioId]?.let { ReservaDto.desde(r, it) }   // sin usuario no se puede enviar
            }
            val reservasRemotas = api.listarReservas().filter { it.esValida() }
            val planReservas = Sincronizacion.diferencias(reservasLocales, reservasRemotas, Sincronizacion::claveReserva)
            var reservasEnviadas = 0
            planReservas.subir.forEach {
                if (intentar { api.crearReserva(it) }) reservasEnviadas++ else omitidos++
            }
            var reservasRecibidas = 0
            planReservas.bajar.forEach { dto ->
                val usuarioId = idPorLogin[dto.nombreUsuario?.trim()?.lowercase()]
                val reserva = usuarioId?.let { dto.aModelo(it) }
                if (reserva != null) {
                    repo.importarReserva(reserva)
                    reservasRecibidas++
                } else {
                    omitidos++
                }
            }

            // ---- 3. Movimientos ----
            val movimientosRemotos = api.listarMovimientos().mapNotNull { it.aModelo() }
            val planMovimientos = Sincronizacion.calcular(repo.movimientos.first(), movimientosRemotos)
            var movimientosEnviados = 0
            planMovimientos.subir.forEach {
                if (intentar { api.crearMovimiento(MovimientoDto.desde(it)) }) movimientosEnviados++ else omitidos++
            }
            planMovimientos.bajar.forEach {
                repo.registrarMovimiento(it.tipo, it.concepto, it.monto, it.fecha)
            }

            ResumenSincronizacion(
                usuarios = usuariosEnviados to usuariosRecibidos,
                reservas = reservasEnviadas to reservasRecibidas,
                movimientos = movimientosEnviados to planMovimientos.bajar.size,
                omitidos = omitidos
            ).mensaje()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(ETIQUETA, "Falló la sincronización: ${e.javaClass.simpleName}: ${e.message}")
            "No se pudo conectar con el servidor (${config.direccion}). Revisa que esté encendido y la dirección."
        }
    }

    /** Envía un elemento; si el servidor lo rechaza por una regla (400 o 409) devuelve false y sigue con el resto. */
    private suspend fun intentar(envio: suspend () -> Unit): Boolean =
        try {
            envio()
            true
        } catch (e: HttpException) {
            Log.w(ETIQUETA, "El servidor rechazó un elemento: ${e.code()}")
            false
        }
}
