package com.example.yungasdistribuidora.presentation.sales

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.yungasdistribuidora.util.formatCurrencyBs

private val DarkBlueHeader = Color(0xFF1A237E)
private val TurquoisePrimary = Color(0xFF00ACC1)
private val GreenCompleted = Color(0xFF2E7D32)
private val RedCancelled = Color(0xFFD32F2F)

fun translateSaleStatus(status: String?): String {
    return when (status?.uppercase()?.trim()) {
        "PENDING" -> "Pendiente"
        "CONFIRMED" -> "Confirmada"
        "CANCELLED" -> "Cancelada"
        else -> status ?: "Desconocido"
    }
}

fun translatePaymentStatus(status: String?): String {
    return when (status?.uppercase()?.trim()) {
        "UNPAID", "PENDING" -> "Pendiente"
        "PARTIAL" -> "Parcial"
        "PAID" -> "Pagado"
        else -> status ?: "Pendiente"
    }
}

fun translateSaleType(type: String?): String {
    return when (type?.uppercase()?.trim()) {
        "CASH" -> "Contado / Por Cobrar"
        "CREDIT" -> "Crédito"
        else -> type ?: "Por Cobrar"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PresaleDetailScreen(
    viewModel: PresaleDetailViewModel,
    isAdmin: Boolean,
    onNavigateBack: () -> Unit,
    onEdit: () -> Unit,
    onNavigateToDelivery: () -> Unit
) {
    val sale by viewModel.sale.collectAsState()
    val delivery by viewModel.delivery.collectAsState()
    val clientType by viewModel.clientType.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()
    val context = LocalContext.current

    var showAdminConfirmDialog by rememberSaveable { mutableStateOf(false) }
    var showPostConfirmWhatsappDialog by rememberSaveable { mutableStateOf(false) }
    var showCancelDialog by rememberSaveable { mutableStateOf(false) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        uri?.let { viewModel.downloadAndOpenPdf(context, it) }
    }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    LaunchedEffect(successMessage) {
        successMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSuccess()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Detalle de Preventa ${sale?.saleNumber ?: ""}",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = sale?.clientName ?: "Cargando...",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 13.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.loadSale(); viewModel.loadDelivery() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Actualizar", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkBlueHeader)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (isLoading && sale == null) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else if (sale != null) {
                val currentSale = sale!!
                val isConfirmed = currentSale.status == "CONFIRMED"
                val isPending = currentSale.status == "PENDING"
                val isCancelled = currentSale.status == "CANCELLED"
                val isDeliveryComplete = delivery?.complete == true

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Header Commercial Details Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = currentSale.clientName ?: "Cliente",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = DarkBlueHeader
                                )

                                val statusBg = when (currentSale.status) {
                                    "CONFIRMED" -> GreenCompleted
                                    "CANCELLED" -> RedCancelled
                                    else -> TurquoisePrimary
                                }

                                Surface(
                                    color = statusBg.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = translateSaleStatus(currentSale.status),
                                        color = statusBg,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(text = "Tipo Cliente", fontSize = 11.sp, color = Color.Gray)
                                    Text(text = clientType ?: "Normal", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                }
                                Column {
                                    Text(text = "Modalidad", fontSize = 11.sp, color = Color.Gray)
                                    Text(text = translateSaleType(currentSale.saleType), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                }
                                Column {
                                    Text(text = "Estado Pago", fontSize = 11.sp, color = Color.Gray)
                                    Text(text = translatePaymentStatus(currentSale.paymentStatus), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(text = "Total Preventa", fontSize = 12.sp, color = Color.Gray)
                                    Text(
                                        text = currentSale.total.formatCurrencyBs(),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp,
                                        color = DarkBlueHeader
                                    )
                                }

                                if (!currentSale.observations.isNullOrBlank()) {
                                    Text(
                                        text = "Obs: ${currentSale.observations}",
                                        fontSize = 12.sp,
                                        color = Color.DarkGray,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }

                    // Primary Action Buttons Grid
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Button: Iniciar Ruta / Control de Entregas
                            Button(
                                onClick = {
                                    if (delivery == null || delivery?.deliveryMode == false) {
                                        viewModel.startDelivery()
                                    }
                                    onNavigateToDelivery()
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = TurquoisePrimary)
                            ) {
                                Icon(Icons.Default.LocalShipping, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (delivery?.deliveryMode == true) "Control Entregas" else "Iniciar Ruta")
                            }

                            // Button: Editar Pedido
                            if (isPending) {
                                OutlinedButton(
                                    onClick = onEdit,
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DarkBlueHeader)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Editar Pedido")
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Button: Confirmar Venta (Admin early confirm or Vendedor full delivery)
                            val canConfirm = isPending && (isAdmin || isDeliveryComplete)
                            if (canConfirm) {
                                Button(
                                    onClick = {
                                        if (isAdmin && !isDeliveryComplete) {
                                            showAdminConfirmDialog = true
                                        } else {
                                            viewModel.confirmSale()
                                            showPostConfirmWhatsappDialog = true
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = GreenCompleted)
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Confirmar Venta")
                                }
                            }

                            // Button: PDF
                            if (isConfirmed || isCancelled) {
                                OutlinedButton(
                                    onClick = {
                                        val defaultFileName = "NotaVenta_${currentSale.saleNumber}.pdf"
                                        savePdfLauncher.launch(defaultFileName)
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DarkBlueHeader)
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Ver PDF")
                                }
                            }

                            // Button: WhatsApp
                            if (isConfirmed) {
                                OutlinedButton(
                                    onClick = { viewModel.sendWhatsapp(resend = true) },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GreenCompleted)
                                ) {
                                    Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("WhatsApp")
                                }
                            }
                        }

                        if (isAdmin && isPending) {
                            OutlinedButton(
                                onClick = { showCancelDialog = true },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = RedCancelled)
                            ) {
                                Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Cancelar Preventa")
                            }
                        }
                    }

                    // Product Line Items Section
                    Text(
                        text = "Detalle de Productos",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = DarkBlueHeader
                    )

                    val details = currentSale.details.orEmpty()
                    if (details.isEmpty()) {
                        Text(text = "No hay productos registrados.", color = Color.Gray)
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(details, key = { it.id }) { item ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.productName ?: item.productId,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                text = "Cant: ${item.quantity} x ${item.unitPrice.formatCurrencyBs()}",
                                                fontSize = 12.sp,
                                                color = Color.DarkGray
                                            )
                                        }

                                        Text(
                                            text = item.subtotal.formatCurrencyBs(),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = DarkBlueHeader
                                        )
                                    }
                                }
                            }

                            val bonuses = currentSale.bonuses.orEmpty()
                            if (bonuses.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "Bonificaciones Otorgadas",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = TurquoisePrimary,
                                        modifier = Modifier.padding(top = 8.dp)
                                    )
                                }
                                items(bonuses, key = { it.id }) { bonus ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = TurquoisePrimary.copy(alpha = 0.08f))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = bonus.productName ?: "Bonificación",
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp
                                            )
                                            Text(
                                                text = "Gratis (${bonus.quantity} un.)",
                                                fontWeight = FontWeight.Bold,
                                                color = GreenCompleted,
                                                fontSize = 13.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialog: FASE 3 — Admin Early Confirmation Dialog
    if (showAdminConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showAdminConfirmDialog = false },
            title = { Text("Confirmar venta", fontWeight = FontWeight.Bold) },
            text = {
                Text("Al confirmar esta venta, todos los productos pendientes se registrarán como entregados, se descontará el inventario correspondiente y se generará la nota de venta.\n\nEsta operación quedará registrada en el sistema.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAdminConfirmDialog = false
                        viewModel.confirmSale()
                        showPostConfirmWhatsappDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GreenCompleted)
                ) {
                    Text("Confirmar venta")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAdminConfirmDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Dialog: FASE 5 — Post-Confirmation WhatsApp Dialog
    if (showPostConfirmWhatsappDialog) {
        AlertDialog(
            onDismissRequest = { showPostConfirmWhatsappDialog = false },
            title = { Text("Venta confirmada correctamente", fontWeight = FontWeight.Bold) },
            text = {
                Text("¿Deseas enviar la nota de venta al cliente por WhatsApp?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPostConfirmWhatsappDialog = false
                        viewModel.sendWhatsapp(resend = false)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GreenCompleted)
                ) {
                    Text("Enviar por WhatsApp")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPostConfirmWhatsappDialog = false }) {
                    Text("Ahora no")
                }
            }
        )
    }

    // Dialog: Cancel Presale
    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text("Cancelar Preventa", fontWeight = FontWeight.Bold) },
            text = {
                Text("¿Está seguro de cancelar esta preventa? Esta acción no se puede deshacer.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCancelDialog = false
                        viewModel.cancelSale()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedCancelled)
                ) {
                    Text("Confirmar Cancelación")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) {
                    Text("Volver")
                }
            }
        )
    }
}
