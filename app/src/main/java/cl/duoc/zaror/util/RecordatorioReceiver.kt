package cl.duoc.zaror.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Recibe la alarma programada y muestra el recordatorio del arriendo. */
class RecordatorioReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val titulo = intent.getStringExtra(EXTRA_TITULO) ?: return
        val texto = intent.getStringExtra(EXTRA_TEXTO) ?: return
        Notificador.mostrar(context, intent.getIntExtra(EXTRA_ID, 0), titulo, texto)
    }

    companion object {
        const val EXTRA_ID = "id"
        const val EXTRA_TITULO = "titulo"
        const val EXTRA_TEXTO = "texto"
    }
}
