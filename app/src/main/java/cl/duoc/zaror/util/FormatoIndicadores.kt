package cl.duoc.zaror.util

import kotlin.math.abs

/** Da formato chileno a un valor con decimales: 39123.456 -> "$39.123,46". */
fun Double.comoPesosConDecimales(): String {
    val centavos = Math.round(abs(this) * 100)
    val entero = centavos / 100
    val decimales = (centavos % 100).toString().padStart(2, '0')
    val signo = if (this < 0 && centavos > 0) "-" else ""
    val miles = entero.toString().reversed().chunked(3).joinToString(".").reversed()
    return "$signo$$miles,$decimales"
}
