package cl.duoc.zaror.util

import cl.duoc.zaror.model.InformeMensual
import cl.duoc.zaror.model.Movimiento
import java.time.YearMonth

/** Arma los informes mensuales a partir de los movimientos. Lógica pura, sin Android. */
object GeneradorInforme {

    private val meses = listOf(
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    )

    /** Toma solo los movimientos del [mes] (AAAA-MM) y los ordena por fecha. */
    fun generar(movimientos: List<Movimiento>, mes: String): InformeMensual {
        val delMes = movimientos
            .filter { it.fecha.startsWith("$mes-") }
            .sortedWith(compareBy<Movimiento> { it.fecha }.thenBy { it.id })
        return InformeMensual(mes, delMes)
    }

    /** "2026-01" -> "2025-12" */
    fun mesAnterior(mes: String): String = YearMonth.parse(mes).minusMonths(1).toString()

    /** "2026-12" -> "2027-01" */
    fun mesSiguiente(mes: String): String = YearMonth.parse(mes).plusMonths(1).toString()

    /** "2026-12" -> "Diciembre 2026". Si el texto no es un mes válido, lo devuelve tal cual. */
    fun nombreMes(mes: String): String =
        runCatching {
            val anioMes = YearMonth.parse(mes)
            "${meses[anioMes.monthValue - 1]} ${anioMes.year}"
        }.getOrDefault(mes)

    /** Versión en texto plano del informe, pensada para compartirla (rendición de cuentas). */
    fun comoTexto(informe: InformeMensual): String = buildString {
        appendLine("Junta de Vecinos Población Zaror")
        appendLine("Informe financiero de ${nombreMes(informe.mes)}")
        appendLine()
        appendLine("Ingresos: ${informe.resumen.ingresos.comoPesos()}")
        appendLine("Gastos: ${informe.resumen.gastos.comoPesos()}")
        appendLine("Saldo del mes: ${informe.resumen.saldo.comoPesos()}")
        appendLine()
        if (informe.estaVacio) {
            append("Sin movimientos registrados en este mes.")
        } else {
            appendLine("Detalle de movimientos:")
            informe.movimientos.forEach {
                appendLine("- ${it.fecha} · ${it.tipo.etiqueta} · ${it.concepto}: ${it.monto.comoPesos()}")
            }
        }
    }.trimEnd()
}
