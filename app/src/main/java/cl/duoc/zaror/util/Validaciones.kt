package cl.duoc.zaror.util

/** Validaciones de formularios reutilizadas por varios ViewModels. Devuelven un mensaje de error o null. */
object Validaciones {

    private val regexUsuario = Regex("[a-z0-9._-]{4,20}")

    fun nombre(nombre: String): String? =
        if (nombre.isBlank()) "Indica el nombre" else null

    fun nombreUsuario(usuario: String): String? =
        if (!regexUsuario.matches(usuario.trim().lowercase())) {
            "El usuario debe tener entre 4 y 20 caracteres (letras, números, punto, guion)"
        } else null

    fun clave(clave: String): String? =
        if (clave.length < 4) "La contraseña debe tener al menos 4 caracteres" else null
}
