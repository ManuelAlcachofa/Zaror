package cl.duoc.zaror.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.zaror.data.Repositorio
import cl.duoc.zaror.model.InformeMensual
import cl.duoc.zaror.util.GeneradorInforme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.YearMonth

/** Muestra el informe del mes elegido y permite moverse entre meses. */
class InformeViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = Repositorio.crear(app)

    private val _mes = MutableStateFlow(YearMonth.now().toString())
    val mes: StateFlow<String> = _mes.asStateFlow()

    /** Se recalcula cuando cambian los movimientos o el mes elegido. */
    val informe: StateFlow<InformeMensual> = combine(repo.movimientos, _mes) { movimientos, mes ->
        GeneradorInforme.generar(movimientos, mes)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        InformeMensual(_mes.value, emptyList())
    )

    fun mesAnterior() {
        _mes.value = GeneradorInforme.mesAnterior(_mes.value)
    }

    fun mesSiguiente() {
        _mes.value = GeneradorInforme.mesSiguiente(_mes.value)
    }

    fun irAlMesActual() {
        _mes.value = YearMonth.now().toString()
    }
}
