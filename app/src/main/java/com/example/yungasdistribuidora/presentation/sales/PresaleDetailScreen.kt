package com.example.yungasdistribuidora.presentation.sales

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import com.example.yungasdistribuidora.ui.theme.PresaleColors
import com.example.yungasdistribuidora.ui.theme.PresaleTheme
import com.example.yungasdistribuidora.util.formatCurrencyBs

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
    PresaleTheme {
        PresaleDetailScreenContent(
            viewModel = viewModel,
            isAdmin = isAdmin,
            onNavigateBack = onNavigateBack,
            onEdit = onEdit,
            onNavigateToDelivery = onNavigateToDelivery
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PresaleDetailScreenContent(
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
                            color = PresaleColors.Text,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = sale?.clientName ?: "Cargando...",
                            color = PresaleColors.SecondaryText,
                            fontSize = 13.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver", tint = PresaleColors.Text)
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.loadSale(); viewModel.loadDelivery() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Actualizar", tint = PresaleColors.Text)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PresaleColors.Header)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(PresaleColors.Background)
        ) {
            if (isLoading && sale == null) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = PresaleColors.Action)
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
                        colors = CardDefaults.cardColors(containerColor = PresaleColors.Card),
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
                                    fontSize = 18.sp,
                                    color = PresaleColors.Text,
                                    modifier = Modifier.weight(1f, fill = false)
                                )

                                val (statusText, statusBg, statusFg) = when (currentSale.status) {
                                    "CONFIRMED" -> Triple(translateSaleStatus(currentSale.status), PresaleColors.SuccessContainer, PresaleColors.Success)
                                    "CANCELLED" -> Triple(translateSaleStatus(currentSale.status), PresaleColors.ErrorContainer, PresaleColors.Error)
                                    else -> Triple(translateSaleStatus(currentSale.status), PresaleColors.WarningContainer, PresaleColors.Warning)
                                }

                                Surface(
                                    color = statusBg,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = statusText,
                                        color = statusFg,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            HorizontalDivider(color = PresaleColors.Outline.copy(alpha = 0.3f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(text = "Tipo Cliente", fontSize = 11.sp, color = PresaleColors.SecondaryText)
                                    Text(text = clientType ?: "Normal", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = PresaleColors.Text)
                                }
                                Column {
                                    Text(text = "Modalidad", fontSize = 11.sp, color = PresaleColors.SecondaryText)
                                    Text(text = translateSaleType(currentSale.saleType), fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = PresaleColors.Text)
                                }
                                Column {
                                    Text(text = "Estado Pago", fontSize = 11.sp, color = PresaleColors.SecondaryText)
                                    Text(text = translatePaymentStatus(currentSale.paymentStatus), fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = PresaleColors.Text)
                                }
                            }

                            HorizontalDivider(color = PresaleColors.Outline.copy(alpha = 0.3f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(text = "Total Preventa", fontSize = 12.sp, color = PresaleColors.SecondaryText)
                                    Text(
                                        text = currentSale.total.formatCurrencyBs(),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 22.sp,
                                        color = PresaleColors.Action
                                    )
                                }
                            }

                            HorizontalDivider(color = PresaleColors.Outline.copy(alpha = 0.3f))

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Description,
                                        contentDescription = null,
                                        tint = PresaleColors.Action,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Observaciones",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PresaleColors.SecondaryText
                                    )
                                }
                                Text(
                                    text = if (!currentSale.observations.isNullOrBlank()) currentSale.observations!! else "Sin observaciones",
                                    fontSize = 13.sp,
                                    color = if (!currentSale.observations.isNullOrBlank()) PresaleColors.Text else PresaleColors.SecondaryText.copy(alpha = 0.6f),
                                    style = MaterialTheme.typography.bodyMedium
                                )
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
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PresaleColors.Action,
                                    contentColor = PresaleColors.Background
                                )
                            ) {
                                Icon(Icons.Default.LocalShipping, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (delivery?.deliveryMode == true) "Control Entregas" else "Iniciar Ruta",
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // Button: Editar Pedido
                            if (isPending) {
                                OutlinedButton(
                                    onClick = onEdit,
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PresaleColors.Action),
                                    border = BorderStroke(1.dp, PresaleColors.Action)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Editar Pedido", fontWeight = FontWeight.Bold)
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
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PresaleColors.Success,
                                        contentColor = PresaleColors.Background
                                    )
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Confirmar Venta", fontWeight = FontWeight.Bold)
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
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PresaleColors.Action),
                                    border = BorderStroke(1.dp, PresaleColors.Action)
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Ver PDF", fontWeight = FontWeight.Bold)
                                }
                            }

                            // Button: WhatsApp
                            if (isConfirmed) {
                                OutlinedButton(
                                    onClick = { viewModel.sendWhatsapp(resend = true) },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PresaleColors.Success),
                                    border = BorderStroke(1.dp, PresaleColors.Success)
                                ) {
                                    Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("WhatsApp", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (isAdmin && isPending) {
                            OutlinedButton(
                                onClick = { showCancelDialog = true },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = PresaleColors.Error),
                                border = BorderStroke(1.dp, PresaleColors.Error)
                            ) {
                                Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Cancelar Preventa", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Product Line Items Section
                    Text(
                        text = "Detalle de Productos",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = PresaleColors.Text
                    )

                    val details = currentSale.details.orEmpty()
                    if (details.isEmpty()) {
                        Text(text = "No hay productos registrados.", color = PresaleColors.SecondaryText)
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(details, key = { it.id }) { item ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = PresaleColors.Card),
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
                                                fontSize = 14.sp,
                                                color = PresaleColors.Text
                                            )
                                            Text(
                                                text = "Cant: ${item.quantity} x ${item.unitPrice.formatCurrencyBs()}",
                                                fontSize = 12.sp,
                                                color = PresaleColors.SecondaryText
                                            )
                                        }

                                        Text(
                                            text = item.subtotal.formatCurrencyBs(),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = PresaleColors.Action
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
                                        color = PresaleColors.Action,
                                        modifier = Modifier.padding(top = 8.dp)
                                    )
                                }
                                items(bonuses, key = { it.id }) { bonus ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = PresaleColors.SuccessContainer)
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
                                                fontSize = 13.sp,
                                                color = PresaleColors.Text
                                            )
                                            Text(
                                                text = "Gratis (${bonus.quantity} un.)",
                                                fontWeight = FontWeight.Bold,
                                                color = PresaleColors.Success,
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
            containerColor = PresaleColors.Dialog,
            title = { Text("Confirmar venta", fontWeight = FontWeight.Bold, color = PresaleColors.Text) },
            text = {
                Text(
                    "Al confirmar esta venta, todos los productos pendientes se registrarán como entregados, se descontará el inventario correspondiente y se generará la nota de venta.\n\nEsta operación quedará registrada en el sistema.",
                    color = PresaleColors.SecondaryText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAdminConfirmDialog = false
                        viewModel.confirmSale()
                        showPostConfirmWhatsappDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PresaleColors.Success,
                        contentColor = PresaleColors.Background
                    )
                ) {
                    Text("Confirmar venta", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAdminConfirmDialog = false }) {
                    Text("Cancelar", color = PresaleColors.SecondaryText)
                }
            }
        )
    }

    // Dialog: FASE 5 — Post-Confirmation WhatsApp Dialog
    if (showPostConfirmWhatsappDialog) {
        AlertDialog(
            onDismissRequest = { showPostConfirmWhatsappDialog = false },
            containerColor = PresaleColors.Dialog,
            title = { Text("Venta confirmada correctamente", fontWeight = FontWeight.Bold, color = PresaleColors.Text) },
            text = {
                Text("¿Deseas enviar la nota de venta al cliente por WhatsApp?", color = PresaleColors.SecondaryText)
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPostConfirmWhatsappDialog = false
                        viewModel.sendWhatsapp(resend = false)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PresaleColors.Success,
                        contentColor = PresaleColors.Background
                    )
                ) {
                    Text("Enviar por WhatsApp", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPostConfirmWhatsappDialog = false }) {
                    Text("Ahora no", color = PresaleColors.SecondaryText)
                }
            }
        )
    }

    // Dialog: Cancel Presale
    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            containerColor = PresaleColors.Dialog,
            title = { Text("Cancelar Preventa", fontWeight = FontWeight.Bold, color = PresaleColors.Text) },
            text = {
                Text("¿Está seguro de cancelar esta preventa? Esta acción no se puede deshacer.", color = PresaleColors.SecondaryText)
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCancelDialog = false
                        viewModel.cancelSale()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PresaleColors.Error,
                        contentColor = PresaleColors.Background
                    )
                ) {
                    Text("Confirmar Cancelación", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) {
                    Text("Volver", color = PresaleColors.SecondaryText)
                }
            }
        )
    }
}
