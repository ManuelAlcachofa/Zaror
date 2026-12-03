package cl.duoc.zaror.util

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import cl.duoc.zaror.model.Movimiento
import cl.duoc.zaror.model.Reserva

/** Muestra notificaciones locales y programa los recordatorios de arriendo. */
class Notificador(contexto: Context) {

    private val contexto = contexto.applicationContext

    fun reservaConfirmada(r: Reserva) {
        mostrar(contexto, r.id, Avisos.reservaConfirmada(r))
        programarRecordatorio(r)
    }

    fun reservaRechazada(r: Reserva) {
        mostrar(contexto, r.id, Avisos.reservaRechazada(r))
        cancelarRecordatorio(r.id)
    }

    fun pagoRegistrado(m: Movimiento) {
        // El movimiento aún no tiene id al registrarse; se usa la hora para no pisar otras notificaciones.
        mostrar(contexto, (System.currentTimeMillis() % 1_000_000).toInt() + BASE_PAGOS, Avisos.pagoRegistrado(m))
    }

    /** Programa el aviso del día anterior; si ese momento ya pasó, no programa nada. */
    fun programarRecordatorio(r: Reserva) {
        val momento = Avisos.momentoRecordatorio(r.fecha, System.currentTimeMillis()) ?: return
        val aviso = Avisos.recordatorio(r)
        val intent = Intent(contexto, RecordatorioReceiver::class.java)
            .putExtra(RecordatorioReceiver.EXTRA_ID, BASE_RECORDATORIOS + r.id)
            .putExtra(RecordatorioReceiver.EXTRA_TITULO, aviso.titulo)
            .putExtra(RecordatorioReceiver.EXTRA_TEXTO, aviso.texto)
        // Alarma inexacta: no requiere el permiso de alarmas exactas.
        alarmas().setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, momento, pendiente(r.id, intent))
    }

    fun cancelarRecordatorio(reservaId: Int) {
        val intent = Intent(contexto, RecordatorioReceiver::class.java)
        alarmas().cancel(pendiente(reservaId, intent))
    }

    private fun alarmas() = contexto.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private fun pendiente(reservaId: Int, intent: Intent): PendingIntent =
        PendingIntent.getBroadcast(
            contexto, reservaId, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    companion object {
        private const val CANAL = "zaror_avisos"
        private const val BASE_RECORDATORIOS = 100_000
        private const val BASE_PAGOS = 200_000

        /** Muestra la notificación si el usuario concedió el permiso (Android 13+). */
        fun mostrar(contexto: Context, id: Int, aviso: Aviso) {
            mostrar(contexto, id, aviso.titulo, aviso.texto)
        }

        fun mostrar(contexto: Context, id: Int, titulo: String, texto: String) {
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(contexto, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) return

            val manager = contexto.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(
                NotificationChannel(CANAL, "Avisos de la Junta", NotificationManager.IMPORTANCE_DEFAULT)
            )
            val notificacion = NotificationCompat.Builder(contexto, CANAL)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(titulo)
                .setContentText(texto)
                .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
                .setAutoCancel(true)
                .build()
            manager.notify(id, notificacion)
        }
    }
}
