package com.example.crocanti_chiken_s5.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.crocanti_chiken_s5.data.session.SessionManager
import com.example.crocanti_chiken_s5.ui.screens.HomeScreen
import com.example.crocanti_chiken_s5.ui.screens.LoginScreen
import com.example.crocanti_chiken_s5.ui.screens.PedidoDetalleScreen
import com.example.crocanti_chiken_s5.ui.screens.RegistroScreen
import com.example.crocanti_chiken_s5.util.UbicacionProvider
import com.example.crocanti_chiken_s5.viewmodel.AuthViewModel
import com.example.crocanti_chiken_s5.viewmodel.PedidoViewModel

object Routes {
    const val LOGIN = "login"
    const val REGISTRO = "registro"
    const val HOME = "home"
    const val PEDIDO = "pedido/{pedidoId}"

    fun pedido(id: Int): String = "pedido/$id"
}

@Composable
fun AppNavigation(
    navController: NavHostController,
    authViewModel: AuthViewModel,
    pedidoViewModel: PedidoViewModel,
    sessionManager: SessionManager,
    ubicacionProvider: UbicacionProvider
) {
    val inicio = remember { if (sessionManager.haySesion()) Routes.HOME else Routes.LOGIN }

    NavHost(navController = navController, startDestination = inicio) {
        composable(Routes.LOGIN) {
            LoginScreen(
                viewModel = authViewModel,
                onLoginSuccess = {
                    authViewModel.resetState()
                    pedidoViewModel.cargarPerfil()
                    pedidoViewModel.refrescar()
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                },
                alRegistro = {
                    authViewModel.resetState()
                    navController.navigate(Routes.REGISTRO)
                }
            )
        }

        composable(Routes.REGISTRO) {
            RegistroScreen(
                viewModel = authViewModel,
                onRegistroSuccess = {
                    authViewModel.resetState()
                    pedidoViewModel.cargarPerfil()
                    pedidoViewModel.refrescar()
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                },
                onVolver = {
                    authViewModel.resetState()
                    navController.popBackStack()
                }
            )
        }

        composable(Routes.HOME) {
            HomeScreen(
                viewModel = pedidoViewModel,
                obtenerUbicacion = { ubicacionProvider.ultimaUbicacion() },
                onAbrirPedido = { id -> navController.navigate(Routes.pedido(id)) },
                onCerrarSesion = {
                    sessionManager.cerrarSesion()
                    authViewModel.resetState()
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(Routes.HOME) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Routes.PEDIDO,
            arguments = listOf(navArgument("pedidoId") { type = NavType.IntType })
        ) { backStackEntry ->
            val pedidoId = backStackEntry.arguments?.getInt("pedidoId") ?: 0
            PedidoDetalleScreen(
                pedidoId = pedidoId,
                viewModel = pedidoViewModel,
                obtenerUbicacion = { ubicacionProvider.ultimaUbicacion() },
                onVolver = { navController.popBackStack() }
            )
        }
    }
}
