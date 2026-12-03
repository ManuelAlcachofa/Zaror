package cl.duoc.zaror.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import android.media.ExifInterface
import java.io.File

/**
 * Guarda las fotos de comprobantes en el almacenamiento privado de la app
 * (filesDir/comprobantes). Se comparten con la cámara mediante FileProvider,
 * por eso no se necesita el permiso CAMERA.
 */
class AlmacenComprobantes(private val contexto: Context) {

    private val carpeta: File
        get() = File(contexto.filesDir, "comprobantes").also { it.mkdirs() }

    /** Crea el nombre de una foto nueva (el archivo lo crea la cámara). */
    fun nombreNuevo(): String = Comprobantes.nombreNuevo(System.currentTimeMillis())

    fun archivo(nombre: String): File = File(carpeta, nombre)

    /** Uri que se le entrega a la cámara para que escriba la foto. */
    fun uriParaCamara(nombre: String): Uri =
        FileProvider.getUriForFile(contexto, "${contexto.packageName}.fileprovider", archivo(nombre))

    fun existe(nombre: String?): Boolean =
        Comprobantes.nombreValido(nombre) && archivo(nombre!!).let { it.exists() && it.length() > 0 }

    fun borrar(nombre: String?) {
        if (Comprobantes.nombreValido(nombre)) archivo(nombre!!).delete()
    }

    /** Carga la foto reducida y girada según su orientación EXIF; null si no existe o falla. */
    fun cargar(nombre: String?): Bitmap? {
        if (!existe(nombre)) return null
        val ruta = archivo(nombre!!).absolutePath
        return try {
            val medidas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(ruta, medidas)
            val opciones = BitmapFactory.Options().apply {
                inSampleSize = Comprobantes.factorMuestreo(medidas.outWidth, medidas.outHeight)
            }
            val bitmap = BitmapFactory.decodeFile(ruta, opciones) ?: return null
            val grados = when (
                ExifInterface(ruta).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            ) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            if (grados == 0f) bitmap
            else Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(grados) }, true)
        } catch (e: Exception) {
            null
        }
    }
}
