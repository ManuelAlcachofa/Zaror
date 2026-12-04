package cl.duoc.zaror.util

import cl.duoc.zaror.model.Movimiento

/** Qué movimientos hay que enviar al servidor y cuáles hay que traer de él. */
data class PlanSincronizacion(val subir: List<Movimiento>, val bajar: List<Movimiento>)

/** Lógica pura (sin Android ni red) de la sincronización con el microservicio. */
object Sincronizacion {

    const val DIRECCION_POR_DEFECTO = "10.0.2.2:8080"   // el emulador ve el PC en 10.0.2.2

    /** Dos movimientos son "el mismo" si coinciden tipo, concepto, monto y fecha. */
    fun clave(m: Movimiento): String =
        "${m.tipo.name}|${m.concepto.trim().lowercase()}|${m.monto}|${m.fecha}"

    /** Compara ambos lados: lo que solo existe aquí se sube y lo que solo existe allá se baja. */
    fun calcular(locales: List<Movimiento>, remotos: List<Movimiento>): PlanSincronizacion {
        val clavesLocales = locales.map { clave(it) }.toSet()
        val clavesRemotas = remotos.map { clave(it) }.toSet()
        return PlanSincronizacion(
            subir = locales.distinctBy { clave(it) }.filter { clave(it) !in clavesRemotas },
            bajar = remotos.distinctBy { clave(it) }.filter { clave(it) !in clavesLocales }
        )
    }

    fun mensaje(plan: PlanSincronizacion): String =
        if (plan.subir.isEmpty() && plan.bajar.isEmpty()) {
            "Todo está sincronizado"
        } else {
            "Sincronizado: enviados ${plan.subir.size}, recibidos ${plan.bajar.size}"
        }

    /** Arma la URL base de Retrofit a partir de lo que escribe el usuario ("192.168.1.5:8080"). */
    fun urlBase(direccion: String): String {
        var d = direccion.trim()
        for (prefijo in listOf("http://", "https://")) {
            if (d.startsWith(prefijo, ignoreCase = true)) d = d.substring(prefijo.length)
        }
        d = d.trimEnd('/')
        if (d.isEmpty()) d = DIRECCION_POR_DEFECTO
        return "http://$d/"
    }
}
