package com.example.crocanti_chiken_s5.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.crocanti_chiken_s5.data.local.entities.PedidoAsignado
import com.example.crocanti_chiken_s5.ui.components.EstadoChip
import com.example.crocanti_chiken_s5.viewmodel.PedidoViewModel
import java.util.Locale

private val FILTROS = listOf(
    "ACTIVOS" to "Activos",
    "LISTOS" to "Listos",
    "CAMINO" to "En camino",
    "ENTREGADOS" to "Entregados",
    "TODOS" to "Todos"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: PedidoViewModel,
    obtenerUbicacion: () -> Pair<Double, Double>?,
    onAbrirPedido: (Int) -> Unit,
    onCerrarSesion: () -> Unit
) {
    val uiState = viewModel.uiState
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var filtro by remember { mutableStateOf("ACTIVOS") }
    var confirmarSalida by remember { mutableStateOf(false) }

    val permisoUbicacion = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { resultado ->
        val concedido = resultado.values.any { it }
        viewModel.cambiarTurno(
            activo = true,
            latitud = if (concedido) obtenerUbicacion()?.first else null,
            longitud = if (concedido) obtenerUbicacion()?.second else null
        )
    }

    LaunchedEffect(uiState.mensaje) {
        uiState.mensaje?.let { mensaje ->
            snackbarHostState.showSnackbar(mensaje)
            viewModel.limpiarMensaje()
        }
    }

    val pedidosFiltrados = remember(uiState.pedidos, filtro) {
        when (filtro) {
            "ACTIVOS" -> uiState.pedidos.filter {
                val estado = it.estado.uppercase(Locale.getDefault())
                estado == "LISTO" || estado == "EN_CAMINO"
            }
            "LISTOS" -> uiState.pedidos.filter {
                it.estado.equals("LISTO", ignoreCase = true)
            }
            "CAMINO" -> uiState.pedidos.filter {
                it.estado.equals("EN_CAMINO", ignoreCase = true)
            }
            "ENTREGADOS" -> uiState.pedidos.filter {
                it.estado.uppercase(Locale.getDefault()).startsWith("ENTREGADO")
            }
            else -> uiState.pedidos
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Mis entregas",
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = uiState.perfil?.nombre?.ifBlank { "Repartidor" } ?: "Repartidor",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                actions = {
                    IconButton(onClick = { viewModel.refrescar() }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Actualizar pedidos",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    TextButton(onClick = { confirmarSalida = true }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Cerrar sesión",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Salir",
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            TarjetaTurno(
                turnoActivo = uiState.turnoActivo,
                ocupado = uiState.isSincronizando,
                pendientes = uiState.pendientes,
                onCambiarTurno = { activo ->
                    if (!activo) {
                        viewModel.cambiarTurno(false, null, null)
                    } else {
                        val fino = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        val grueso = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED

                        if (fino || grueso) {
                            val ubicacion = obtenerUbicacion()
                            viewModel.cambiarTurno(
                                true,
                                ubicacion?.first,
                                ubicacion?.second
                            )
                        } else {
                            permisoUbicacion.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    }
                }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FILTROS.forEach { (valor, etiqueta) ->
                    FilterChip(
                        selected = filtro == valor,
                        onClick = { filtro = valor },
                        label = { Text(etiqueta) }
                    )
                }
            }

            if (uiState.isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            when {
                uiState.pedidos.isEmpty() && uiState.isSincronizando -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }

                pedidosFiltrados.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.LocalShipping,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.outline
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = if (uiState.turnoActivo) {
                                    "No tienes entregas en este filtro"
                                } else {
                                    "Inicia tu turno para recibir pedidos"
                                },
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Cuando el administrador te asigne un delivery aparecerá aquí. Pulsa actualizar para consultar de nuevo.",
                                textAlign = TextAlign.Center,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(items = pedidosFiltrados, key = { it.idRemoto }) { pedido ->
                            PedidoAsignadoCard(
                                pedido = pedido,
                                etaMinutos = uiState.etas[pedido.idRemoto],
                                onAbrir = { onAbrirPedido(pedido.idRemoto) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (confirmarSalida) {
        AlertDialog(
            onDismissRequest = { confirmarSalida = false },
            title = { Text("Cerrar sesión") },
            text = { Text("¿Quieres cerrar la sesión de repartidor?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmarSalida = false
                        onCerrarSesion()
                    }
                ) {
                    Text("Sí, salir")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarSalida = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun TarjetaTurno(
    turnoActivo: Boolean,
    ocupado: Boolean,
    pendientes: Int,
    onCambiarTurno: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.DeliveryDining,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (turnoActivo) "Turno activo" else "Turno finalizado",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = if (turnoActivo) {
                            "Recibirás asignaciones de delivery"
                        } else {
                            "Actívalo para comenzar a repartir"
                        },
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = turnoActivo,
                    onCheckedChange = onCambiarTurno,
                    enabled = !ocupado
                )
            }

            if (pendientes > 0) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.PendingActions,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "$pendientes operación(es) pendiente(s) de sincronizar",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PedidoAsignadoCard(
    pedido: PedidoAsignado,
    etaMinutos: Int?,
    onAbrir: () -> Unit
) {
    val esDelivery = pedido.tipoEntrega.equals("DELIVERY", ignoreCase = true)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LocalShipping,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pedido.numeroOrden.ifBlank { "Pedido #${pedido.idRemoto}" },
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = pedido.fecha.ifBlank { "Fecha no registrada" },
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                EstadoChip(estado = pedido.estado)
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(12.dp))

            DatoPedido(Icons.Default.Person, pedido.clienteNombre.ifBlank { "Cliente" })
            DatoPedido(
                icon = if (esDelivery) Icons.Default.LocationOn else Icons.Default.Storefront,
                texto = if (esDelivery) {
                    pedido.direccionEntrega.ifBlank { "Dirección no registrada" }
                } else {
                    "Recojo en tienda"
                }
            )
            if (pedido.telefonoEntrega.isNotBlank()) {
                DatoPedido(Icons.Default.Phone, pedido.telefonoEntrega)
            }
            DatoPedido(
                Icons.Default.Payments,
                "${pedido.tipoPago.ifBlank { "Efectivo" }} · ${formatearMoneda(pedido.total)}"
            )
            if (esDelivery && etaMinutos != null) {
                DatoPedido(
                    Icons.Default.Schedule,
                    "Llegada aprox.: $etaMinutos min"
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onAbrir,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Ver detalle y acciones", fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun DatoPedido(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    texto: String
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = texto, fontSize = 13.sp)
    }
}

fun formatearMoneda(valor: Double): String =
    String.format(Locale.getDefault(), "S/ %.2f", valor)
