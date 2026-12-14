package cl.duoc.zaror.util

import cl.duoc.zaror.data.remoto.MovimientoDto
import cl.duoc.zaror.data.remoto.ReservaDto
import cl.duoc.zaror.data.remoto.UsuarioDto
import cl.duoc.zaror.model.EstadoReserva
import cl.duoc.zaror.model.Movimiento
import cl.duoc.zaror.model.Reserva
import cl.duoc.zaror.model.Rol
import cl.duoc.zaror.model.TipoMovimiento
import cl.duoc.zaror.model.Usuario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SincronizacionTest {

    private fun mov(tipo: TipoMovimiento, concepto: String, monto: Int, fecha: String, id: Int = 0) =
        Movimiento(id = id, tipo = tipo, concepto = concepto, monto = monto, fecha = fecha)

    private val luz = mov(TipoMovimiento.GASTO, "Cuenta de luz", 18500, "2026-11-03")
    private val agua = mov(TipoMovimiento.GASTO, "Cuenta de agua", 12300, "2026-11-04")
    private val arriendo = mov(TipoMovimiento.INGRESO, "Arriendo sede", 40000, "2026-12-05")

    // ---------- calcular ----------

    @Test
    fun listasIgualesNoGeneranTrabajo() {
        val plan = Sincronizacion.calcular(listOf(luz, agua), listOf(agua, luz))
        assertTrue(plan.subir.isEmpty())
        assertTrue(plan.bajar.isEmpty())
    }

    @Test
    fun loQueSoloExisteAquiSeSube() {
        val plan = Sincronizacion.calcular(listOf(luz, arriendo), listOf(luz))
        assertEquals(listOf(arriendo), plan.subir)
        assertTrue(plan.bajar.isEmpty())
    }

    @Test
    fun loQueSoloExisteEnElServidorSeBaja() {
        val plan = Sincronizacion.calcular(listOf(luz), listOf(luz, agua))
        assertTrue(plan.subir.isEmpty())
        assertEquals(listOf(agua), plan.bajar)
    }

    @Test
    fun sePuedeSubirYBajarALaVez() {
        val plan = Sincronizacion.calcular(listOf(luz, arriendo), listOf(luz, agua))
        assertEquals(listOf(arriendo), plan.subir)
        assertEquals(listOf(agua), plan.bajar)
    }

    @Test
    fun losIdsNoCuentanParaCompararMovimientos() {
        val plan = Sincronizacion.calcular(listOf(luz.copy(id = 7)), listOf(luz.copy(id = 99)))
        assertTrue(plan.subir.isEmpty() && plan.bajar.isEmpty())
    }

    @Test
    fun elConceptoSeComparaSinMayusculasNiEspaciosSobrantes() {
        val plan = Sincronizacion.calcular(listOf(luz), listOf(luz.copy(concepto = "  CUENTA DE LUZ ")))
        assertTrue(plan.subir.isEmpty() && plan.bajar.isEmpty())
    }

    @Test
    fun uncambioDeMontoLoHaceUnMovimientoDistinto() {
        val plan = Sincronizacion.calcular(listOf(luz), listOf(luz.copy(monto = 19000)))
        assertEquals(1, plan.subir.size)
        assertEquals(1, plan.bajar.size)
    }

    @Test
    fun noSeSuben_ni_BajanDuplicados() {
        val plan = Sincronizacion.calcular(listOf(arriendo, arriendo), listOf(agua, agua))
        assertEquals(1, plan.subir.size)
        assertEquals(1, plan.bajar.size)
    }

    @Test
    fun conAmbosLadosVaciosNoHayTrabajo() {
        val plan = Sincronizacion.calcular(emptyList(), emptyList())
        assertTrue(plan.subir.isEmpty() && plan.bajar.isEmpty())
    }

    // ---------- mensaje ----------

    @Test
    fun mensajeCuandoTodoCoincide() {
        assertEquals("Todo está sincronizado", Sincronizacion.mensaje(PlanSincronizacion(emptyList(), emptyList())))
    }

    @Test
    fun mensajeCuentaLosEnviadosYLosRecibidos() {
        val plan = PlanSincronizacion(listOf(luz, agua), listOf(arriendo))
        assertEquals("Sincronizado: enviados 2, recibidos 1", Sincronizacion.mensaje(plan))
    }

    // ---------- urlBase ----------

    @Test
    fun urlBaseAgregaHttpYBarraFinal() {
        assertEquals("http://192.168.1.5:8080/", Sincronizacion.urlBase("192.168.1.5:8080"))
    }

    @Test
    fun urlBaseNoRepiteElProtocoloNiLaBarra() {
        assertEquals("http://10.0.2.2:8080/", Sincronizacion.urlBase(" http://10.0.2.2:8080/ "))
        assertEquals("http://10.0.2.2:8080/", Sincronizacion.urlBase("HTTP://10.0.2.2:8080"))
    }

    @Test
    fun urlBaseVaciaUsaLaDireccionDelEmulador() {
        assertEquals("http://10.0.2.2:8080/", Sincronizacion.urlBase("   "))
    }

    // ---------- DTO del servidor ----------

    @Test
    fun dtoValidoSeConvierteAlModelo() {
        val m = MovimientoDto(5L, "GASTO", "  Luz ", 18500, "2026-11-03").aModelo()
        assertEquals(mov(TipoMovimiento.GASTO, "Luz", 18500, "2026-11-03"), m)
    }

    @Test
    fun dtoConDatosInvalidosNoSeConvierte() {
        assertNull(MovimientoDto(1L, "OTRO", "Luz", 100, "2026-11-03").aModelo())
        assertNull(MovimientoDto(1L, "GASTO", "  ", 100, "2026-11-03").aModelo())
        assertNull(MovimientoDto(1L, "GASTO", "Luz", 0, "2026-11-03").aModelo())
        assertNull(MovimientoDto(1L, "GASTO", "Luz", 100, "03/11/2026").aModelo())
        assertNull(MovimientoDto().aModelo())
    }

    @Test
    fun dtoParaEnviarNoLlevaId() {
        val dto = MovimientoDto.desde(arriendo.copy(id = 12))
        assertNull(dto.id)
        assertEquals("INGRESO", dto.tipo)
        assertEquals(40000, dto.monto)
    }

    // ---------- usuarios y reservas ----------

    private fun usuario(login: String, rol: Rol = Rol.VECINO) =
        Usuario(nombreUsuario = login, clave = "1234", nombre = "Nombre $login", rol = rol)

    private fun reservaDto(login: String, fecha: String, inicio: String, fin: String, motivo: String) =
        ReservaDto(nombreUsuario = login, vecino = "Vecino", fecha = fecha, horaInicio = inicio,
            horaFin = fin, motivo = motivo, estado = "PENDIENTE")

    @Test
    fun losUsuariosSeCompararPorNombreDeUsuario() {
        val plan = Sincronizacion.diferencias(
            listOf(usuario("vecina1"), usuario("tesorero")),
            listOf(usuario("vecina1"), usuario("secretaria")),
            Sincronizacion::claveUsuario
        )
        assertEquals(listOf("tesorero"), plan.subir.map { it.nombreUsuario })
        assertEquals(listOf("secretaria"), plan.bajar.map { it.nombreUsuario })
    }

    @Test
    fun elNombreDeUsuarioSeComparaSinMayusculas() {
        val plan = Sincronizacion.diferencias(
            listOf(usuario("vecina1")), listOf(usuario("VECINA1")), Sincronizacion::claveUsuario
        )
        assertTrue(plan.subir.isEmpty() && plan.bajar.isEmpty())
    }

    @Test
    fun lasReservasSeCompararPorSolicitanteDiaHorarioYMotivo() {
        val igual = reservaDto("vecina1", "2026-12-05", "15:00", "20:00", "Cumpleaños")
        val plan = Sincronizacion.diferencias(
            listOf(igual, reservaDto("vecina1", "2026-12-06", "10:00", "12:00", "Reunión")),
            listOf(igual.copy(id = 77, motivo = " CUMPLEAÑOS ")),
            Sincronizacion::claveReserva
        )
        assertEquals(1, plan.subir.size)
        assertEquals("Reunión", plan.subir[0].motivo)
        assertTrue(plan.bajar.isEmpty())
    }

    @Test
    fun otraHoraEsOtraReserva() {
        val plan = Sincronizacion.diferencias(
            listOf(reservaDto("vecina1", "2026-12-05", "15:00", "20:00", "X")),
            listOf(reservaDto("vecina1", "2026-12-05", "15:00", "21:00", "X")),
            Sincronizacion::claveReserva
        )
        assertEquals(1, plan.subir.size)
        assertEquals(1, plan.bajar.size)
    }

    // ---------- resumen ----------

    @Test
    fun resumenSinCambiosDiceQueTodoEstaSincronizado() {
        assertEquals("Todo está sincronizado", ResumenSincronizacion().mensaje())
    }

    @Test
    fun resumenDetallaCadaTipoDeDato() {
        val r = ResumenSincronizacion(usuarios = 1 to 0, reservas = 2 to 3, movimientos = 0 to 4)
        assertEquals(
            "Sincronizado. Usuarios: 1 enviados, 0 recibidos. Reservas: 2 enviadas, 3 recibidas. " +
                "Movimientos: 0 enviados, 4 recibidos.",
            r.mensaje()
        )
    }

    @Test
    fun resumenAvisaCuantosSeOmitieron() {
        val r = ResumenSincronizacion(reservas = 1 to 0, omitidos = 2)
        assertTrue(r.mensaje().endsWith("Omitidos: 2 (el servidor los rechazó o no se pudieron traer)."))
    }

    @Test
    fun resumenSoloConOmitidosNoDiceSincronizado() {
        val r = ResumenSincronizacion(omitidos = 1)
        assertTrue(r.mensaje().startsWith("Todo está sincronizado"))
        assertTrue(r.mensaje().contains("Omitidos: 1"))
    }

    // ---------- DTO de usuario ----------

    @Test
    fun usuarioDtoValidoSeConvierte() {
        val u = UsuarioDto(3L, " Vecina1 ", "1234", " Vecina Demo ", "VECINO").aModelo()
        assertEquals(Usuario(nombreUsuario = "vecina1", clave = "1234", nombre = "Vecina Demo", rol = Rol.VECINO), u)
    }

    @Test
    fun usuarioDtoInvalidoNoSeConvierte() {
        assertNull(UsuarioDto(null, "abc", "1234", "Nombre", "VECINO").aModelo())          // usuario muy corto
        assertNull(UsuarioDto(null, "vecina1", "123", "Nombre", "VECINO").aModelo())       // clave corta
        assertNull(UsuarioDto(null, "vecina1", "1234", "  ", "VECINO").aModelo())          // sin nombre
        assertNull(UsuarioDto(null, "vecina1", "1234", "Nombre", "PRESIDENTE").aModelo())  // rol inexistente
        assertNull(UsuarioDto().aModelo())
    }

    @Test
    fun usuarioDtoParaEnviarLlevaRolComoTexto() {
        val dto = UsuarioDto.desde(usuario("secretaria", Rol.DIRECTIVA))
        assertEquals("DIRECTIVA", dto.rol)
        assertNull(dto.id)
    }

    // ---------- DTO de reserva ----------

    @Test
    fun reservaDtoValidaSeConvierteConElIdLocalDelUsuario() {
        val dto = ReservaDto(9L, "vecina1", " Vecina ", "2026-12-05", "15:00", "20:00", " Cumpleaños ", "CONFIRMADA")
        val r = dto.aModelo(usuarioId = 4)
        assertEquals(4, r!!.usuarioId)
        assertEquals("Cumpleaños", r.motivo)
        assertEquals(EstadoReserva.CONFIRMADA, r.estado)
        assertEquals(0, r.id)
    }

    @Test
    fun reservaDtoInvalidaNoSeConvierte() {
        val base = ReservaDto(null, "vecina1", "Vecina", "2026-12-05", "15:00", "20:00", "X", "PENDIENTE")
        assertNull(base.copy(fecha = "05/12/2026").aModelo(1))
        assertNull(base.copy(horaInicio = "25:00").aModelo(1))
        assertNull(base.copy(horaFin = "14:00").aModelo(1))      // termina antes de empezar
        assertNull(base.copy(estado = "ANULADA").aModelo(1))
        assertNull(base.copy(motivo = "  ").aModelo(1))
        assertNull(ReservaDto().aModelo(1))
        assertTrue(base.esValida())
        assertFalse(base.copy(nombreUsuario = null).esValida())
    }

    @Test
    fun reservaDtoParaEnviarUsaElNombreDeUsuario() {
        val local = Reserva(5, 2, "Vecina", "2026-12-05", "15:00", "20:00", "X", EstadoReserva.PENDIENTE)
        val dto = ReservaDto.desde(local, "vecina1")
        assertEquals("vecina1", dto.nombreUsuario)
        assertEquals("PENDIENTE", dto.estado)
        assertNull(dto.id)
    }
}
