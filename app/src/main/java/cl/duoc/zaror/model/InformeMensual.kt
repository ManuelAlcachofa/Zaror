package cl.duoc.zaror.model

/**
 * Informe financiero de un mes. [mes] usa el formato AAAA-MM y [movimientos] son solo los de ese mes,
 * ordenados por fecha. No se guarda en la base de datos: se calcula a partir de los movimientos.
 */
data class InformeMensual(val mes: String, val movimientos: List<Movimiento>) {

    val resumen: ResumenFinanciero = ResumenFinanciero.desde(movimientos)

    val listaIngresos: List<Movimiento>
        get() = movimientos.filter { it.tipo == TipoMovimiento.INGRESO }

    val listaGastos: List<Movimiento>
        get() = movimientos.filter { it.tipo == TipoMovimiento.GASTO }

    val estaVacio: Boolean
        get() = movimientos.isEmpty()
}
