package cl.duoc.zaror.model

/** Valores económicos del día obtenidos de la API externa (UF y dólar, en pesos chilenos). */
data class Indicadores(
    val uf: Double,
    val dolar: Double,
    val fecha: String   // formato AAAA-MM-DD
)
