package cl.duoc.zaror.data.remoto

import android.content.Context
import cl.duoc.zaror.model.Indicadores
import kotlinx.coroutines.CancellationException

/** Resultado de consultar los indicadores: [desdeCache] es true si no hubo conexión. */
data class ResultadoIndicadores(val indicadores: Indicadores?, val desdeCache: Boolean)

/** Consulta la API; si falla (sin internet, servidor caído) usa el último valor guardado. */
class IndicadoresRepositorio(
    contexto: Context,
    private val api: MindicadorApi = ClienteApi.mindicador
) {
    private val cache = CacheIndicadores(contexto)

    suspend fun cargar(): ResultadoIndicadores {
        try {
            val actuales = api.obtener().aModelo()
            if (actuales != null) {
                cache.guardar(actuales)
                return ResultadoIndicadores(actuales, desdeCache = false)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Sin conexión o error del servidor: se cae al valor guardado.
        }
        return ResultadoIndicadores(cache.leer(), desdeCache = true)
    }
}
