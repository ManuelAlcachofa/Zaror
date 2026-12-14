package cl.duoc.zaror.util

import cl.duoc.zaror.data.remoto.ReservaDto
import cl.duoc.zaror.model.Movimiento
import cl.duoc.zaror.model.Usuario

/** Qué elementos hay que enviar al servidor y cuáles hay que traer de él. */
data class Plan<T>(val subir: List<T>, val bajar: List<T>)

/** Plan para los movimientos (se mantiene el nombre original). */
typealias PlanSincronizacion = Plan<Movimiento>

/** Cuántos elementos de cada tipo se enviaron, se recibieron o se omitieron en una sincronización. */
data class ResumenSincronizacion(
    val usuarios: Pair<Int, Int> = 0 to 0,      // (enviados, recibidos)
    val reservas: Pair<Int, Int> = 0 to 0,
    val movimientos: Pair<Int, Int> = 0 to 0,
    val omitidos: Int = 0                       // elementos que el servidor rechazó o que no se pudieron traer
) {
    fun hayCambios(): Boolean =
        listOf(usuarios, reservas, movimientos).any { it.first > 0 || it.second > 0 }

    fun mensaje(): String {
        val base = if (hayCambios()) {
            "Sincronizado. " +
                "Usuarios: ${usuarios.first} enviados, ${usuarios.second} recibidos. " +
                "Reservas: ${reservas.first} enviadas, ${reservas.second} recibidas. " +
                "Movimientos: ${movimientos.first} enviados, ${movimientos.second} recibidos."
        } else {
            "Todo está sincronizado"
        }
        return if (omitidos > 0) "$base Omitidos: $omitidos (el servidor los rechazó o no se pudieron traer)." else base
    }
}

/** Lógica pura (sin Android ni red) de la sincronización con el microservicio. */
object Sincronizacion {

    const val DIRECCION_POR_DEFECTO = "10.0.2.2:8080"   // el emulador ve el PC en 10.0.2.2

    /** Dos movimientos son "el mismo" si coinciden tipo, concepto, monto y fecha. */
    fun clave(m: Movimiento): String =
        "${m.tipo.name}|${m.concepto.trim().lowercase()}|${m.monto}|${m.fecha}"

    /** Un usuario es "el mismo" si tiene el mismo nombre de usuario (es único). */
    fun claveUsuario(u: Usuario): String = u.nombreUsuario.trim().lowercase()

    /** Una reserva es "la misma" si coinciden solicitante, día, horario y motivo. */
    fun claveReserva(r: ReservaDto): String =
        "${r.nombreUsuario?.trim()?.lowercase()}|${r.fecha}|${r.horaInicio}|${r.horaFin}|${r.motivo?.trim()?.lowercase()}"

    /** Compara ambos lados: lo que solo existe aquí se sube y lo que solo existe allá se baja. */
    fun <T> diferencias(locales: List<T>, remotos: List<T>, clave: (T) -> String): Plan<T> {
        val clavesLocales = locales.map(clave).toSet()
        val clavesRemotas = remotos.map(clave).toSet()
        return Plan(
            subir = locales.distinctBy(clave).filter { clave(it) !in clavesRemotas },
            bajar = remotos.distinctBy(clave).filter { clave(it) !in clavesLocales }
        )
    }

    fun calcular(locales: List<Movimiento>, remotos: List<Movimiento>): PlanSincronizacion =
        diferencias(locales, remotos) { clave(it) }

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
