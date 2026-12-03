package cl.duoc.zaror.util

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ValidacionesTest {

    // ---------- nombre ----------

    @Test
    fun nombreVacioOSoloEspaciosEsInvalido() {
        assertNotNull(Validaciones.nombre(""))
        assertNotNull(Validaciones.nombre("   "))
    }

    @Test
    fun nombreConTextoEsValido() {
        assertNull(Validaciones.nombre("Ana Pérez"))
    }

    // ---------- nombre de usuario ----------

    @Test
    fun usuarioMuyCortoEsInvalido() {
        assertNotNull(Validaciones.nombreUsuario("abc"))
        assertNotNull(Validaciones.nombreUsuario(""))
    }

    @Test
    fun usuarioMuyLargoEsInvalido() {
        assertNotNull(Validaciones.nombreUsuario("a".repeat(21)))
    }

    @Test
    fun usuarioEnLosLimitesDeLargoEsValido() {
        assertNull(Validaciones.nombreUsuario("abcd"))
        assertNull(Validaciones.nombreUsuario("a".repeat(20)))
    }

    @Test
    fun usuarioConEspaciosEnElMedioEsInvalido() {
        assertNotNull(Validaciones.nombreUsuario("con espacio"))
    }

    @Test
    fun usuarioConCaracteresEspecialesEsInvalido() {
        assertNotNull(Validaciones.nombreUsuario("ñandú1"))
        assertNotNull(Validaciones.nombreUsuario("user@mail"))
        assertNotNull(Validaciones.nombreUsuario("usuario!"))
    }

    @Test
    fun usuarioPermitePuntoGuionYGuionBajo() {
        assertNull(Validaciones.nombreUsuario("a.b-c_1"))
    }

    @Test
    fun usuarioSeValidaSinImportarMayusculasNiEspaciosAlRededor() {
        assertNull(Validaciones.nombreUsuario("Vecina1"))
        assertNull(Validaciones.nombreUsuario("  secretaria  "))
    }

    // ---------- clave ----------

    @Test
    fun claveConMenosDeCuatroCaracteresEsInvalida() {
        assertNotNull(Validaciones.clave(""))
        assertNotNull(Validaciones.clave("123"))
    }

    @Test
    fun claveConCuatroOMasCaracteresEsValida() {
        assertNull(Validaciones.clave("1234"))
        assertNull(Validaciones.clave("una clave larga con espacios"))
    }
}
