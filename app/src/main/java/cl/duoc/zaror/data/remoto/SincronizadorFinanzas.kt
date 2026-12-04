package cl.duoc.zaror.data.remoto

import android.content.Context
import android.util.Log
import cl.duoc.zaror.data.Repositorio
import cl.duoc.zaror.util.Sincronizacion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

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
 * Sincroniza los movimientos locales (Room) con el microservicio: sube los que el servidor
 * no tiene y baja los que la app no tiene. Si el servidor no responde, la app sigue igual.
 */
class SincronizadorFinanzas(
    private val repo: Repositorio,
    private val config: ConfigServidor
) {
    /** Devuelve un mensaje para mostrar al usuario (éxito o error); nunca lanza excepciones. */
    suspend fun sincronizar(): String {
        return try {
            val api = FinanzasApi.crear(Sincronizacion.urlBase(config.direccion))
            val locales = repo.movimientos.first()
            val remotos = api.listar().mapNotNull { it.aModelo() }
            val plan = Sincronizacion.calcular(locales, remotos)
            plan.subir.forEach { api.crear(MovimientoDto.desde(it)) }
            plan.bajar.forEach { repo.registrarMovimiento(it.tipo, it.concepto, it.monto, it.fecha) }
            Sincronizacion.mensaje(plan)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("Sincronizacion", "Falló la sincronización: ${e.javaClass.simpleName}: ${e.message}")
            "No se pudo conectar con el servidor (${config.direccion}). Revisa que esté encendido y la dirección."
        }
    }
}
