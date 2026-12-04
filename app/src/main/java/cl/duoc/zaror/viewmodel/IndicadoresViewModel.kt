package cl.duoc.zaror.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.zaror.data.remoto.IndicadoresRepositorio
import cl.duoc.zaror.model.Indicadores
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Estado de la tarjeta de indicadores del Inicio. */
data class EstadoIndicadores(
    val cargando: Boolean = true,
    val indicadores: Indicadores? = null,
    val desdeCache: Boolean = false
)

class IndicadoresViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = IndicadoresRepositorio(app)

    private val _estado = MutableStateFlow(EstadoIndicadores())
    val estado: StateFlow<EstadoIndicadores> = _estado.asStateFlow()

    init {
        actualizar()
    }

    fun actualizar() {
        _estado.value = _estado.value.copy(cargando = true)
        viewModelScope.launch {
            val resultado = repo.cargar()
            _estado.value = EstadoIndicadores(
                cargando = false,
                indicadores = resultado.indicadores,
                desdeCache = resultado.desdeCache
            )
        }
    }
}
