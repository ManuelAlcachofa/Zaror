package cl.duoc.zaror.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import cl.duoc.zaror.ui.screens.FinanzasScreen
import cl.duoc.zaror.ui.screens.HomeScreen
import cl.duoc.zaror.ui.screens.InformeScreen
import cl.duoc.zaror.ui.screens.LoginScreen
import cl.duoc.zaror.ui.screens.RegistroScreen
import cl.duoc.zaror.ui.screens.ReservasScreen
import cl.duoc.zaror.ui.screens.UsuariosScreen
import cl.duoc.zaror.viewmodel.FinanzasViewModel
import cl.duoc.zaror.viewmodel.IndicadoresViewModel
import cl.duoc.zaror.viewmodel.InformeViewModel
import cl.duoc.zaror.viewmodel.ReservasViewModel
import cl.duoc.zaror.viewmodel.SesionViewModel
import cl.duoc.zaror.viewmodel.SincronizacionViewModel
import cl.duoc.zaror.viewmodel.UsuariosViewModel

@Composable
fun AppNav() {
    val nav = rememberNavController()
    val sesion: SesionViewModel = viewModel()
    val reservasVm: ReservasViewModel = viewModel()
    val finanzasVm: FinanzasViewModel = viewModel()
    val usuariosVm: UsuariosViewModel = viewModel()
    val informeVm: InformeViewModel = viewModel()
    val indicadoresVm: IndicadoresViewModel = viewModel()
    val sincronizacionVm: SincronizacionViewModel = viewModel()

    NavHost(navController = nav, startDestination = "login") {
        composable("login") {
            LoginScreen(
                sesion = sesion,
                onRegistro = { nav.navigate("registro") },
                onIngresoExitoso = {
                    nav.navigate("home") { popUpTo("login") { inclusive = true } }
                }
            )
        }
        composable("registro") {
            RegistroScreen(
                sesion = sesion,
                onVolver = { nav.popBackStack() },
                onRegistroExitoso = {
                    nav.navigate("home") { popUpTo("login") { inclusive = true } }
                }
            )
        }
        composable("home") {
            HomeScreen(
                sesion = sesion,
                indicadores = indicadoresVm,
                sincronizacion = sincronizacionVm,
                onReservas = { nav.navigate("reservas") },
                onFinanzas = { nav.navigate("finanzas") },
                onInforme = { nav.navigate("informe") },
                onUsuarios = { nav.navigate("usuarios") },
                onSalir = {
                    sesion.salir()
                    nav.navigate("login") { popUpTo("home") { inclusive = true } }
                }
            )
        }
        composable("reservas") {
            ReservasScreen(sesion, reservasVm, onVolver = { nav.popBackStack() })
        }
        composable("finanzas") {
            FinanzasScreen(sesion, finanzasVm, onVolver = { nav.popBackStack() })
        }
        composable("informe") {
            InformeScreen(sesion, informeVm, onVolver = { nav.popBackStack() })
        }
        composable("usuarios") {
            UsuariosScreen(sesion, usuariosVm, onVolver = { nav.popBackStack() })
        }
    }
}
