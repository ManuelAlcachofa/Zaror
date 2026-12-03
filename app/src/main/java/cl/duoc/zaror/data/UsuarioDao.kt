package cl.duoc.zaror.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import cl.duoc.zaror.model.Usuario
import kotlinx.coroutines.flow.Flow

@Dao
interface UsuarioDao {

    @Query("SELECT * FROM usuarios ORDER BY rol, nombre")
    fun observarTodos(): Flow<List<Usuario>>

    @Query("SELECT * FROM usuarios WHERE nombreUsuario = :usuario AND clave = :clave LIMIT 1")
    suspend fun autenticar(usuario: String, clave: String): Usuario?

    @Query("SELECT * FROM usuarios WHERE nombreUsuario = :usuario LIMIT 1")
    suspend fun buscarPorNombreUsuario(usuario: String): Usuario?

    @Query("SELECT * FROM usuarios WHERE id = :id")
    suspend fun buscar(id: Int): Usuario?

    @Query("SELECT COUNT(*) FROM usuarios WHERE rol = 'DIRECTIVA'")
    suspend fun contarDirectivos(): Int

    @Insert
    suspend fun insertar(usuario: Usuario)

    @Update
    suspend fun actualizar(usuario: Usuario)

    @Query("DELETE FROM usuarios WHERE id = :id")
    suspend fun eliminar(id: Int)
}
