package cl.duoc.zaror.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

/** 40000 -> "$40.000"; -5000 -> "-$5.000" */
fun Int.comoPesos(): String {
    val signo = if (this < 0) "-" else ""
    // Se pasa a Long para que Int.MIN_VALUE tampoco falle al quitarle el signo.
    val digitos = kotlin.math.abs(this.toLong()).toString()
    return signo + "$" + digitos.reversed().chunked(3).joinToString(".").reversed()
}

/** Convierte los milisegundos (UTC) que entrega el selector de fecha a "AAAA-MM-DD". */
fun Long.comoFechaIso(): String =
    Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate().toString()

/** Convierte "AAAA-MM-DD" a milisegundos (UTC) para precargar el selector de fecha. */
fun String.aMillisUtcOrNull(): Long? =
    runCatching {
        LocalDate.parse(this).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }.getOrNull()

/** (9, 5) -> "09:05" */
fun horaTexto(hora: Int, minuto: Int): String =
    String.format(Locale.US, "%02d:%02d", hora, minuto)
