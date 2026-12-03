package cl.duoc.zaror.data

import cl.duoc.zaror.model.Rol
import cl.duoc.zaror.model.Usuario
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class RepositorioUsuariosTest {

    private lateinit var usuarioDao: FakeUsuarioDao
    private lateinit var repo: Repositorio

    @Before
    fun preparar() {
        usuarioDao = FakeUsuarioDao()
        repo = Repositorio(usuarioDao, FakeReservaDao(), FakeMovimientoDao())
    }

    private fun crear(nombre: String, usuario: String, clave: String, rol: Rol): String? =
        runBlocking { repo.crearUsuario(nombre, usuario, clave, rol) }

    private fun idDe(nombreUsuario: String): Int =
        usuarioDao.datos.first { it.nombreUsuario == nombreUsuario }.id

    // ---------- crear ----------

    @Test
    fun crearGuardaElUsuarioEnMinusculasYSinEspacios() {
        val error = crear("  Ana Pérez ", "  Ana1 ", "1234", Rol.VECINO)
        assertNull(error)
        val usuario: Usuario = usuarioDao.datos.single()
        assertEquals("ana1", usuario.nombreUsuario)
        assertEquals("Ana Pérez", usuario.nombre)
        assertEquals(Rol.VECINO, usuario.rol)
    }

    @Test
    fun crearConUnNombreDeUsuarioRepetidoDevuelveError() {
        crear("Ana", "ana1", "1234", Rol.VECINO)
        assertNotNull(crear("Otra Ana", "ANA1", "5678", Rol.VECINO))
        assertEquals(1, usuarioDao.datos.size)
    }

    // ---------- autenticar ----------

    @Test
    fun autenticarConCredencialesCorrectasDevuelveElUsuario() {
        crear("Ana", "ana1", "1234", Rol.TESORERIA)
        val usuario = runBlocking { repo.autenticar("ana1", "1234") }
        assertNotNull(usuario)
        assertEquals(Rol.TESORERIA, usuario!!.rol)
    }

    @Test
    fun autenticarIgnoraMayusculasYEspaciosEnElUsuario() {
        crear("Ana", "ana1", "1234", Rol.VECINO)
        assertNotNull(runBlocking { repo.autenticar("  ANA1 ", "1234") })
    }

    @Test
    fun autenticarConClaveIncorrectaDevuelveNull() {
        crear("Ana", "ana1", "1234", Rol.VECINO)
        assertNull(runBlocking { repo.autenticar("ana1", "9999") })
    }

    @Test
    fun laClaveDistingueMayusculas() {
        crear("Ana", "ana1", "Clave1", Rol.VECINO)
        assertNull(runBlocking { repo.autenticar("ana1", "clave1") })
        assertNotNull(runBlocking { repo.autenticar("ana1", "Clave1") })
    }

    @Test
    fun autenticarConUnUsuarioInexistenteDevuelveNull() {
        assertNull(runBlocking { repo.autenticar("nadie", "1234") })
    }

    // ---------- editar ----------

    @Test
    fun editarSinNuevaClaveConservaLaClaveActual() {
        crear("Ana", "ana1", "1234", Rol.VECINO)
        val error = runBlocking { repo.editarUsuario(idDe("ana1"), "Ana María", Rol.VECINO, "") }
        assertNull(error)
        assertEquals("Ana María", usuarioDao.datos[0].nombre)
        assertNotNull(runBlocking { repo.autenticar("ana1", "1234") })
    }

    @Test
    fun editarConNuevaClaveReemplazaLaAnterior() {
        crear("Ana", "ana1", "1234", Rol.VECINO)
        runBlocking { repo.editarUsuario(idDe("ana1"), "Ana", Rol.VECINO, "nueva99") }
        assertNull(runBlocking { repo.autenticar("ana1", "1234") })
        assertNotNull(runBlocking { repo.autenticar("ana1", "nueva99") })
    }

    @Test
    fun editarPuedeCambiarElRol() {
        crear("Ana", "ana1", "1234", Rol.VECINO)
        runBlocking { repo.editarUsuario(idDe("ana1"), "Ana", Rol.TESORERIA, "") }
        assertEquals(Rol.TESORERIA, usuarioDao.datos[0].rol)
    }

    @Test
    fun editarNoCambiaElNombreDeUsuario() {
        crear("Ana", "ana1", "1234", Rol.VECINO)
        runBlocking { repo.editarUsuario(idDe("ana1"), "Otro Nombre", Rol.VECINO, "") }
        assertEquals("ana1", usuarioDao.datos[0].nombreUsuario)
    }

    @Test
    fun noSePuedeDegradarALaUltimaDirectiva() {
        crear("Sec", "secretaria", "1234", Rol.DIRECTIVA)
        val error = runBlocking { repo.editarUsuario(idDe("secretaria"), "Sec", Rol.VECINO, "") }
        assertNotNull(error)
        assertEquals(Rol.DIRECTIVA, usuarioDao.datos[0].rol)
    }

    @Test
    fun sePuedeDegradarUnaDirectivaSiHayOtra() {
        crear("Sec 1", "secretaria", "1234", Rol.DIRECTIVA)
        crear("Sec 2", "presidente", "1234", Rol.DIRECTIVA)
        val error = runBlocking { repo.editarUsuario(idDe("secretaria"), "Sec 1", Rol.VECINO, "") }
        assertNull(error)
        assertEquals(1, runBlocking { usuarioDao.contarDirectivos() })
    }

    @Test
    fun laUltimaDirectivaPuedeEditarSuNombreSiMantieneElRol() {
        crear("Sec", "secretaria", "1234", Rol.DIRECTIVA)
        val error = runBlocking { repo.editarUsuario(idDe("secretaria"), "Secretaria Nueva", Rol.DIRECTIVA, "") }
        assertNull(error)
        assertEquals("Secretaria Nueva", usuarioDao.datos[0].nombre)
    }

    @Test
    fun editarUnUsuarioInexistenteDevuelveError() {
        assertEquals(
            "Usuario no encontrado",
            runBlocking { repo.editarUsuario(99, "Nadie", Rol.VECINO, "") }
        )
    }

    // ---------- eliminar ----------

    @Test
    fun noSePuedeEliminarALaUltimaDirectiva() {
        crear("Sec", "secretaria", "1234", Rol.DIRECTIVA)
        val error = runBlocking { repo.eliminarUsuario(idDe("secretaria")) }
        assertNotNull(error)
        assertEquals(1, usuarioDao.datos.size)
    }

    @Test
    fun sePuedeEliminarUnaDirectivaSiHayOtra() {
        crear("Sec 1", "secretaria", "1234", Rol.DIRECTIVA)
        crear("Sec 2", "presidente", "1234", Rol.DIRECTIVA)
        assertNull(runBlocking { repo.eliminarUsuario(idDe("secretaria")) })
        assertEquals(1, usuarioDao.datos.size)
    }

    @Test
    fun sePuedeEliminarUnVecino() {
        crear("Sec", "secretaria", "1234", Rol.DIRECTIVA)
        crear("Ana", "ana1", "1234", Rol.VECINO)
        assertNull(runBlocking { repo.eliminarUsuario(idDe("ana1")) })
        assertEquals(listOf("secretaria"), usuarioDao.datos.map { it.nombreUsuario })
    }

    @Test
    fun eliminarUnUsuarioInexistenteDevuelveError() {
        assertEquals("Usuario no encontrado", runBlocking { repo.eliminarUsuario(99) })
    }
}
