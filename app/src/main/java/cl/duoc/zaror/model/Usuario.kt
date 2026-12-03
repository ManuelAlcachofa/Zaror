package cl.duoc.zaror.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Usuario de la app. Los datos son ficticios.
 * La clave se guarda en texto plano solo porque es una demo académica
 * (en un sistema real se guardaría un hash y la validación iría en el backend).
 */
@Entity(
    tableName = "usuarios",
    indices = [Index(value = ["nombreUsuario"], unique = true)]
)
data class Usuario(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nombreUsuario: String,   // se usa para iniciar sesión (único, en minúsculas)
    val clave: String,
    val nombre: String,          // nombre que se muestra en la app
    val rol: Rol
)
