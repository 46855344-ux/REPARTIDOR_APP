package com.example.crocanti_chiken_s5.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.crocanti_chiken_s5.ui.components.EstadoChip
import com.example.crocanti_chiken_s5.ui.components.QrReal
import com.example.crocanti_chiken_s5.ui.components.RutaMapa
import com.example.crocanti_chiken_s5.util.ImagenUtil
import com.example.crocanti_chiken_s5.viewmodel.PedidoViewModel
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PedidoDetalleScreen(
    pedidoId: Int,
    viewModel: PedidoViewModel,
    obtenerUbicacion: () -> Pair<Double, Double>?,
    onVolver: () -> Unit
) {
    val uiState = viewModel.uiState
    val pedido = uiState.pedidos.firstOrNull { it.idRemoto == pedidoId }
    val etaPedido = uiState.eta?.takeIf { it.pedidoId == pedidoId }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(pedidoId) {
        viewModel.cargarEta(pedidoId)
    }

    var fotoBase64 by remember(pedidoId) { mutableStateOf<String?>(null) }
    var fotoPesoKb by remember(pedidoId) { mutableStateOf(0) }
    var fotoBitmap by remember(pedidoId) { mutableStateOf<Bitmap?>(null) }
    var cargandoFoto by remember { mutableStateOf(false) }
    var fotoUri by remember { mutableStateOf<Uri?>(null) }

    fun procesarFoto(uri: Uri) {
        scope.launch {
            cargandoFoto = true
            val base64 = ImagenUtil.uriABase64(context, uri)
            cargandoFoto = false
            if (base64 == null) {
                snackbarHostState.showSnackbar("No se pudo leer la foto de evidencia")
            } else {
                fotoBase64 = base64
                fotoPesoKb = ImagenUtil.pesoAproximadoKb(base64)
                fotoBitmap = ImagenUtil.base64ABitmap(base64)
            }
        }
    }

    val camaraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { exito ->
        val uri = fotoUri
        if (!exito || uri == null) {
            scope.launch {
                snackbarHostState.showSnackbar("No se tomó la foto de evidencia")
            }
        } else {
            procesarFoto(uri)
        }
    }

    val lanzarCamara: () -> Unit = {
        val archivo = crearArchivoEvidencia(context)
        if (archivo == null) {
            scope.launch {
                snackbarHostState.showSnackbar("No se pudo preparar la cámara")
            }
        } else {
            val uri = runCatching {
                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    archivo
                )
            }.getOrNull()
            if (uri == null) {
                scope.launch {
                    snackbarHostState.showSnackbar("No se pudo preparar la cámara")
                }
            } else {
                fotoUri = uri
                camaraLauncher.launch(uri)
            }
        }
    }

    val pedirPermisoCamara = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) {
            lanzarCamara()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar(
                    "Necesitas permitir la cámara para tomar la foto de evidencia"
                )
            }
        }
    }

    val selectorFoto = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) procesarFoto(uri)
    }

    LaunchedEffect(uiState.mensaje) {
        uiState.mensaje?.let { mensaje ->
            snackbarHostState.showSnackbar(mensaje)
            viewModel.limpiarMensaje()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = pedido?.numeroOrden ?: "Pedido #$pedidoId",
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        if (pedido == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Cargando pedido...", fontSize = 14.sp)
                }
            }
            return@Scaffold
        }

        val estado = pedido.estado.uppercase(Locale.getDefault())
        val esDelivery = pedido.tipoEntrega.equals("DELIVERY", ignoreCase = true)
        val esPagoQr = pedido.tipoPago.uppercase(Locale.getDefault()).contains("QR")
        val pagoDelPedido = uiState.pagoActual?.takeIf { it.pedidoId == pedido.idRemoto }
        val pagoConfirmado = pedido.pagoEstado.equals("CONFIRMADO", ignoreCase = true) ||
            pagoDelPedido?.estado.equals("CONFIRMADO", ignoreCase = true)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (uiState.isSincronizando) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pedido.numeroOrden.ifBlank { "Pedido #${pedido.idRemoto}" },
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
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

                    Dato(
                        icon = Icons.Default.Person,
                        texto = pedido.clienteNombre.ifBlank { "Cliente no identificado" }
                    )
                    Dato(
                        icon = if (esDelivery) Icons.Default.DeliveryDining else Icons.Default.Storefront,
                        texto = if (esDelivery) "Delivery a domicilio" else "Recojo en tienda"
                    )
                    if (esDelivery) {
                        Dato(
                            icon = Icons.Default.LocationOn,
                            texto = pedido.direccionEntrega.ifBlank { "Dirección no registrada" }
                        )
                    }
                    if (pedido.telefonoEntrega.isNotBlank()) {
                        Dato(Icons.Default.Phone, pedido.telefonoEntrega)
                    }
                    Dato(
                        icon = Icons.Default.Payments,
                        texto = "${pedido.tipoPago.ifBlank { "Efectivo" }} · ${formatearMoneda(pedido.total)}"
                    )
                    if (pedido.costoDelivery > 0) {
                        Text(
                            text = "Incluye delivery: ${formatearMoneda(pedido.costoDelivery)}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 24.dp, top = 2.dp)
                        )
                    }
                    if (pagoConfirmado) {
                        Dato(Icons.Default.CheckCircle, "Pago confirmado por Banco Andino")
                    } else if (esPagoQr) {
                        Dato(Icons.Default.QrCode2, "Pago QR pendiente de confirmar")
                    }

                    if (pedido.detallesTexto.isNotBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Detalle del pedido",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        pedido.detallesTexto.split("\n").forEach { linea ->
                            Text(
                                text = "• $linea",
                                fontSize = 13.sp,
                                modifier = Modifier.padding(vertical = 1.dp)
                            )
                        }
                    }

                    if (esDelivery && (pedido.latitudEntrega != null || pedido.telefonoEntrega.isNotBlank())) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (pedido.latitudEntrega != null && pedido.longitudEntrega != null) {
                                OutlinedButton(
                                    onClick = {
                                        val lat = pedido.latitudEntrega
                                        val lng = pedido.longitudEntrega
                                        runCatching {
                                            context.startActivity(
                                                Intent(
                                                    Intent.ACTION_VIEW,
                                                    Uri.parse("geo:$lat,$lng?q=$lat,$lng")
                                                )
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Mapa", fontSize = 12.sp)
                                }
                            }
                            if (pedido.telefonoEntrega.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(
                                                    Intent.ACTION_DIAL,
                                                    Uri.parse("tel:${pedido.telefonoEntrega}")
                                                )
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Llamar", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            if (esDelivery) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Ruta y tiempo estimado",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Text(
                                if (etaPedido?.etaMinimo != null && etaPedido?.etaMaximo != null) {
                                    "${etaPedido?.etaMinimo}–${etaPedido?.etaMaximo} min"
                                } else {
                                    "${etaPedido?.etaMinutos ?: "--"} min"
                                },
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (etaPedido != null) {
                            Text(
                                "Distancia aproximada: ${etaPedido.distanciaKm} km",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        RutaMapa(
                            origenLat = etaPedido?.origen?.latitud ?: -6.7714,
                            origenLng = etaPedido?.origen?.longitud ?: -79.8409,
                            destinoLat = pedido.latitudEntrega,
                            destinoLng = pedido.longitudEntrega,
                            origenTitulo = etaPedido?.origen?.nombre ?: "Tienda Crocanti",
                            destinoTitulo = "Entrega",
                            origenSnippet = etaPedido?.origen?.nombre ?: "Tienda de origen",
                            destinoSnippet = pedido.direccionEntrega,
                            mostrarMiUbicacion = true,
                            altura = 280.dp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Naranja: tienda · Rojo: entrega · Azul: tu ubicación",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // -------------------------------------------------
            // ACCIONES SEGÚN EL ESTADO
            // -------------------------------------------------
            when {
                estado == "LISTO" -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                            Text(
                                text = "El pedido está listo en cocina",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Recoge el pedido en la tienda y marca el inicio de la ruta para avisar al cliente.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { viewModel.cambiarEstado(pedido.idRemoto, "EN_CAMINO") },
                                enabled = !uiState.isSincronizando,
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.DeliveryDining, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Iniciar ruta")
                            }
                        }
                    }
                }

                estado == "EN_CAMINO" -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                            Text(
                                text = "Evidencia de entrega",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Adjunta una foto del pedido entregado. Se enviará junto con la ubicación si está disponible.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            fotoBitmap?.let { bitmap ->
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = "Foto de entrega seleccionada",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(190.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Foto lista · aproximadamente $fotoPesoKb KB",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                            }

                            Button(
                                onClick = {
                                    val permiso = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.CAMERA
                                    )
                                    if (permiso == PackageManager.PERMISSION_GRANTED) {
                                        lanzarCamara()
                                    } else {
                                        pedirPermisoCamara.launch(Manifest.permission.CAMERA)
                                    }
                                },
                                enabled = !cargandoFoto && !uiState.isSincronizando,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                if (cargandoFoto) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Icon(
                                        Icons.Default.PhotoCamera,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (fotoBase64 == null) {
                                        "Tomar foto de evidencia"
                                    } else {
                                        "Tomar otra foto"
                                    },
                                    fontSize = 13.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            OutlinedButton(
                                onClick = { selectorFoto.launch("image/*") },
                                enabled = !cargandoFoto && !uiState.isSincronizando,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    Icons.Default.PhotoLibrary,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (fotoBase64 == null) {
                                        "Elegir de la galería"
                                    } else {
                                        "Cambiar desde galería"
                                    },
                                    fontSize = 13.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    val base64 = fotoBase64 ?: return@Button
                                    val ubicacion = obtenerUbicacion()
                                    // El efectivo se cobra al entregar; el QR debe
                                    // confirmarse antes de cerrar el pedido.
                                    val esEfectivo = pedido.tipoPago
                                        .uppercase(Locale.getDefault())
                                        .contains("EFECTIVO")
                                    val estadoFinal = if (pagoConfirmado || esEfectivo) {
                                        "ENTREGADO_PAGADO"
                                    } else {
                                        "ENTREGADO"
                                    }
                                    viewModel.entregar(
                                        pedidoId = pedido.idRemoto,
                                        fotoBase64 = base64,
                                        estadoFinal = estadoFinal,
                                        latitud = ubicacion?.first,
                                        longitud = ubicacion?.second
                                    )
                                    fotoBase64 = null
                                    fotoBitmap = null
                                    fotoPesoKb = 0
                                },
                                enabled = fotoBase64 != null && !uiState.isSincronizando,
                                modifier = Modifier.fillMaxWidth().height(50.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Registrar entrega con foto", fontSize = 14.sp)
                            }
                        }
                    }
                }

                estado == "ENTREGADO" && !pagoConfirmado -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                            Text(
                                text = "Entrega registrada",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Falta confirmar el pago del pedido. Puedes cobrarlo con QR aquí abajo.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                estado.startsWith("ENTREGADO") -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Entrega completada",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = if (pagoConfirmado) {
                                        "Pedido entregado y pagado"
                                    } else {
                                        "Pedido entregado"
                                    },
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                else -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Text(
                            text = "El pedido aún está en cocina. Cuando esté listo podrás iniciar la ruta.",
                            modifier = Modifier.padding(16.dp),
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // -------------------------------------------------
            // COBRO CON QR SIMULADO
            // -------------------------------------------------
            if (esPagoQr && !estado.endsWith("PAGADO")) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Cobro con QR",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "Total a cobrar: ${formatearMoneda(pedido.total)}",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        when {
                            pagoConfirmado -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Abono confirmado por el Banco Andino",
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (estado == "ENTREGADO") {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Button(
                                        onClick = { viewModel.cambiarEstado(pedido.idRemoto, "ENTREGADO_PAGADO") },
                                        enabled = !uiState.isSincronizando,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("Marcar entregado y pagado")
                                    }
                                }
                            }

                            pagoDelPedido == null -> {
                                Button(
                                    onClick = { viewModel.generarQr(pedido) },
                                    enabled = !uiState.isSincronizando,
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.QrCode2, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Generar QR de cobro")
                                }
                            }

                            else -> {
                                QrReal(payload = pagoDelPedido.qrPayload)
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Referencia: ${pagoDelPedido.referencia}",
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = "Monto: ${formatearMoneda(pagoDelPedido.monto)}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "Vence en 10 minutos",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = { viewModel.confirmarPago(pedido.idRemoto) },
                                    enabled = !uiState.isSincronizando,
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Verificar abono en Banco Andino")
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "El pedido solo se marca pagado cuando la API confirma " +
                                        "el abono en el núcleo del banco.",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                TextButton(onClick = { viewModel.cerrarPago() }) {
                                    Text("Cerrar QR")
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Los cambios se guardan en el teléfono y se sincronizan automáticamente cuando hay conexión.",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun crearArchivoEvidencia(context: android.content.Context): File? {
    return try {
        val carpeta = File(context.cacheDir, "evidencias").apply { mkdirs() }
        File.createTempFile("evidencia_", ".jpg", carpeta)
    } catch (_: Exception) {
        null
    }
}

@Composable
private fun Dato(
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
            modifier = Modifier.size(17.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = texto, fontSize = 13.sp)
    }
}
