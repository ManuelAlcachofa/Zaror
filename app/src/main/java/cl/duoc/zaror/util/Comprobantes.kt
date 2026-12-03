package cl.duoc.zaror.util

/** Lógica pura (sin Android) de los comprobantes fotográficos; por eso se puede probar con JUnit. */
object Comprobantes {

    const val LADO_MAXIMO_PX = 1280

    /** Nombre único para una foto nueva, según la hora en milisegundos. */
    fun nombreNuevo(ahoraMillis: Long): String = "comprobante_$ahoraMillis.jpg"

    /** Solo se aceptan nombres simples generados por la app (evita rutas como "../x"). */
    fun nombreValido(nombre: String?): Boolean =
        nombre != null && Regex("comprobante_\\d+\\.jpg").matches(nombre)

    /**
     * Factor de reducción (potencia de 2, como pide BitmapFactory.inSampleSize) para que
     * el lado mayor de la imagen no supere [ladoMaximo] y no se agote la memoria.
     */
    fun factorMuestreo(ancho: Int, alto: Int, ladoMaximo: Int = LADO_MAXIMO_PX): Int {
        if (ancho <= 0 || alto <= 0) return 1
        var factor = 1
        var lado = maxOf(ancho, alto)
        while (lado / 2 >= ladoMaximo) {
            lado /= 2
            factor *= 2
        }
        return factor
    }

    /**
     * Archivos que hay que borrar al cerrar el formulario: las fotos tomadas en esta sesión
     * que ya no se usan. Nunca incluye la foto que se va a conservar ([conservar]) ni la
     * que ya tenía guardada el movimiento ([original]) mientras siga siendo la elegida.
     */
    fun sobrantes(tomadas: List<String>, conservar: String?): List<String> =
        tomadas.distinct().filter { it != conservar }
}
