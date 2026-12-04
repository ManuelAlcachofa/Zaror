package cl.duoc.zaror.data.remoto

import cl.duoc.zaror.model.Indicadores

/** Un indicador tal como lo entrega la API (todos los campos pueden venir nulos). */
data class IndicadorDto(
    val valor: Double? = null,
    val fecha: String? = null   // p. ej. "2026-12-03T03:00:00.000Z"
)

/** Respuesta de GET https://mindicador.cl/api (solo los campos que usa la app). */
data class RespuestaIndicadoresDto(
    val uf: IndicadorDto? = null,
    val dolar: IndicadorDto? = null
) {
    /** Convierte a nuestro modelo; devuelve null si falta alguno de los valores o no es válido. */
    fun aModelo(): Indicadores? {
        val valorUf = uf?.valor
        val valorDolar = dolar?.valor
        if (valorUf == null || valorDolar == null || valorUf <= 0.0 || valorDolar <= 0.0) return null
        val fecha = (uf.fecha ?: dolar.fecha ?: "").take(10)
        return Indicadores(uf = valorUf, dolar = valorDolar, fecha = fecha)
    }
}
