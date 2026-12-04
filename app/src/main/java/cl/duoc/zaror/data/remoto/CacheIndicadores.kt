package cl.duoc.zaror.data.remoto

import android.content.Context
import cl.duoc.zaror.model.Indicadores

/** Guarda el último valor recibido para mostrarlo cuando no hay conexión. */
class CacheIndicadores(contexto: Context) {

    private val prefs = contexto.applicationContext.getSharedPreferences("indicadores", Context.MODE_PRIVATE)

    fun guardar(i: Indicadores) {
        prefs.edit()
            .putString("uf", i.uf.toString())
            .putString("dolar", i.dolar.toString())
            .putString("fecha", i.fecha)
            .apply()
    }

    fun leer(): Indicadores? {
        val uf = prefs.getString("uf", null)?.toDoubleOrNull() ?: return null
        val dolar = prefs.getString("dolar", null)?.toDoubleOrNull() ?: return null
        val fecha = prefs.getString("fecha", null) ?: return null
        return Indicadores(uf, dolar, fecha)
    }
}
