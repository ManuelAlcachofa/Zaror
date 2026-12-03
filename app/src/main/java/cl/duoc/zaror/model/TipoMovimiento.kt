package cl.duoc.zaror.model

/** Un movimiento financiero es un ingreso (por ejemplo un arriendo) o un gasto (por ejemplo una cuenta). */
enum class TipoMovimiento(val etiqueta: String) {
    INGRESO("Ingreso"),
    GASTO("Gasto")
}
