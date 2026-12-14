package cl.duoc.zaror.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.zaror.data.Repositorio
import cl.duoc.zaror.data.remoto.ConfigServidor
import cl.duoc.zaror.data.remoto.SincronizadorServidor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Estado de la sincronización con el microservicio (la usan la directiva y tesorería desde el Inicio). */
class SincronizacionViewModel(app: Application) : AndroidViewModel(app) {

    private val config = ConfigServidor(app)
    private val sincronizador = SincronizadorServidor(Repositorio.crear(app), config)

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    private val _sincronizando = MutableStateFlow(false)
    val sincronizando: StateFlow<Boolean> = _sincronizando.asStateFlow()

    val direccion: String get() = config.direccion

    fun guardarDireccion(nueva: String) {
        config.direccion = nueva
        _mensaje.value = null
    }

    fun sincronizar() {
        if (_sincronizando.value) return
        viewModelScope.launch {
            _sincronizando.value = true
            _mensaje.value = sincronizador.sincronizar()
            _sincronizando.value = false
        }
    }
}
