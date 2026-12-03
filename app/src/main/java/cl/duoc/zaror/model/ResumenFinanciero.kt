package cl.duoc.zaror.model

/** Totales calculados a partir de los movimientos. No se guarda en la base de datos. */
data class ResumenFinanciero(val ingresos: Int, val gastos: Int) {
    val saldo: Int get() = ingresos - gastos

    companion object {
        /** Suma los ingresos y los gastos de una lista de movimientos. */
        fun desde(movimientos: List<Movimiento>): ResumenFinanciero = ResumenFinanciero(
            ingresos = movimientos.filter { it.tipo == TipoMovimiento.INGRESO }.sumOf { it.monto },
            gastos = movimientos.filter { it.tipo == TipoMovimiento.GASTO }.sumOf { it.monto }
        )
    }
}
