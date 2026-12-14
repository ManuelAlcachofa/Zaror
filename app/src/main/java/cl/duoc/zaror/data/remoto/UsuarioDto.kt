package cl.duoc.zaror.data.remoto

import cl.duoc.zaror.model.Rol
import cl.duoc.zaror.model.Usuario
import cl.duoc.zaror.util.Validaciones

/** Usuario tal como lo envía y recibe el microservicio (JSON). */
data class UsuarioDto(
    val id: Long? = null,
    val nombreUsuario: String? = null,
    val clave: String? = null,
    val nombre: String? = null,
    val rol: String? = null     // "VECINO", "TESORERIA" o "DIRECTIVA"
) {
    /** Convierte a nuestro modelo; devuelve null si el servidor mandó datos incompletos o inválidos. */
    fun aModelo(): Usuario? {
        val login = nombreUsuario?.trim()?.lowercase() ?: return null
        val claveUsuario = clave ?: return null
        val nombreVisible = nombre?.trim() ?: return null
        val rolUsuario = Rol.values().firstOrNull { it.name == rol } ?: return null
        if (Validaciones.nombreUsuario(login) != null) return null
        if (Validaciones.clave(claveUsuario) != null) return null
        if (Validaciones.nombre(nombreVisible) != null) return null
        return Usuario(nombreUsuario = login, clave = claveUsuario, nombre = nombreVisible, rol = rolUsuario)
    }

    companion object {
        fun desde(u: Usuario) = UsuarioDto(
            nombreUsuario = u.nombreUsuario, clave = u.clave, nombre = u.nombre, rol = u.rol.name
        )
    }
}
