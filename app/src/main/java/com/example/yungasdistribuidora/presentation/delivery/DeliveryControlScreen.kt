package com.example.yungasdistribuidora.presentation.delivery

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.yungasdistribuidora.data.remote.dto.DeliveryProductDto
import com.example.yungasdistribuidora.domain.model.Product
import com.example.yungasdistribuidora.util.formatCurrencyBs
import com.example.yungasdistribuidora.util.roundToTwoDecimals
import java.text.Normalizer

private val DarkBlueHeader = Color(0xFF1A237E)
private val TurquoisePrimary = Color(0xFF00ACC1)
private val GreenCompleted = Color(0xFF2E7D32)
private val OrangePartial = Color(0xFFF57C00)
private val RedPending = Color(0xFFD32F2F)

@Composable
private fun readableAccent(color: Color): Color = if (MaterialTheme.colorScheme.surface.luminance() < 0.3f) {
    when (color) {
        DarkBlueHeader, TurquoisePrimary -> Color(0xFF67E8F9)
        GreenCompleted -> Color(0xFF86EFAC)
        RedPending -> Color(0xFFFCA5A5)
        OrangePartial -> Color(0xFFFCD34D)
        else -> color
    }
} else color

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveryControlScreen(
    viewModel: DeliveryControlViewModel,
    isAdmin: Boolean,
    onNavigateBack: () -> Unit
) {
    val sale by viewModel.sale.collectAsState()
    val delivery by viewModel.delivery.collectAsState()
    val catalogProducts by viewModel.catalogProducts.collectAsState()
    val editDraftLines by viewModel.editDraftLines.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()

    var showPartialDeliveryDialog by rememberSaveable { mutableStateOf(false) }
    var showReturnDialog by rememberSaveable { mutableStateOf(false) }
    var showEditDeliveryDialog by rememberSaveable { mutableStateOf(false) }

    var selectedProductId by rememberSaveable { mutableStateOf("") }
    var eventQtyInput by rememberSaveable { mutableStateOf("") }

    val products = delivery?.products.orEmpty()
    val totalOrdered = products.sumOf { it.ordered ?: 0 }
    val totalDelivered = products.sumOf { it.delivered ?: 0 }
    val totalPending = products.sumOf { it.pending ?: maxOf(0, (it.ordered ?: 0) - (it.delivered ?: 0)) }
    val progressRatio = if (totalOrdered > 0) totalDelivered.toFloat() / totalOrdered.toFloat() else 0f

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
                            text = "Control de Entregas - ${sale?.saleNumber ?: ""}",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = sale?.clientName ?: "Cargando cliente...",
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
                    IconButton(onClick = { viewModel.loadData() }, enabled = !isLoading) {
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
            if (isLoading && delivery == null && sale == null) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    // Header progress card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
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
                                    text = "Progreso de Entregas",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = "${(progressRatio * 100).toInt()}%",
                                    fontWeight = FontWeight.Bold,
                                    color = if (progressRatio >= 1.0f) GreenCompleted else TurquoisePrimary
                                )
                            }

                            LinearProgressIndicator(
                                progress = { progressRatio.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp),
                                color = if (progressRatio >= 1.0f) GreenCompleted else TurquoisePrimary,
                                trackColor = Color.LightGray.copy(alpha = 0.5f)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceAround
                            ) {
                                SummaryBadge(label = "Solicitados", value = "$totalOrdered", color = TurquoisePrimary)
                                SummaryBadge(label = "Entregados", value = "$totalDelivered", color = readableAccent(GreenCompleted))
                                SummaryBadge(label = "Pendientes", value = "$totalPending", color = readableAccent(RedPending))
                            }
                        }
                    }

                    // Action toolbar for logistics
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Productos en Reparto (${products.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                enabled = !isLoading && delivery?.revision != null,
                                onClick = {
                                    val detailsMap = sale?.details.orEmpty().associate { it.productId to it.unitPrice }
                                    viewModel.initEditDraft(products, detailsMap)
                                    showEditDeliveryDialog = true
                                },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = readableAccent(TurquoisePrimary))
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Modificar pedido")
                            }
                        }
                    }

                    // Products List
                    if (products.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "El reparto no ha sido iniciado o no contiene productos.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(products, key = { it.productId ?: it.saleDetailId ?: "" }) { item ->
                                DeliveryProductCard(
                                    item = item,
                                    catalogProducts = catalogProducts,
                                    revision = delivery?.revision ?: 0,
                                    actionsEnabled = !isLoading && delivery?.revision != null && !item.productId.isNullOrBlank(),
                                    onDeliverAll = {
                                        viewModel.deliverAllPending(
                                            productId = item.productId ?: "",
                                            pendingQty = item.quantityPending,
                                            expectedRevision = delivery?.revision ?: 0
                                        )
                                    },
                                    onPartialDeliveryClick = {
                                        selectedProductId = item.productId ?: ""
                                        eventQtyInput = ""
                                        showPartialDeliveryDialog = true
                                    },
                                    onReturnClick = {
                                        selectedProductId = item.productId ?: ""
                                        eventQtyInput = ""
                                        showReturnDialog = true
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialog: Partial Delivery
    if (showPartialDeliveryDialog) {
        val selectedProd = products.find { it.productId == selectedProductId }
        val validQuantity = eventQtyInput.toIntOrNull()?.let { it > 0 && it <= (selectedProd?.quantityPending ?: 0) } == true
        AlertDialog(
            onDismissRequest = { if (!isLoading) showPartialDeliveryDialog = false },
            title = { Text("Registrar Entrega Parcial") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Producto: ${selectedProd?.name ?: ""}",
                        fontWeight = FontWeight.Bold
                    )
                    Text(text = "Cantidad Pendiente: ${selectedProd?.quantityPending ?: 0}")

                    OutlinedTextField(
                        value = eventQtyInput,
                        onValueChange = { eventQtyInput = it },
                        label = { Text("Cantidad a entregar") },
                        singleLine = true,
                        enabled = !isLoading,
                        isError = eventQtyInput.isNotBlank() && !validQuantity,
                        supportingText = { if (eventQtyInput.isNotBlank() && !validQuantity) Text("Cantidad fuera del rango permitido") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isLoading && validQuantity && delivery?.revision != null && !selectedProd?.productId.isNullOrBlank(),
                    onClick = {
                        val qty = eventQtyInput.toIntOrNull() ?: 0
                        if (validQuantity && selectedProd != null) {
                            viewModel.recordDeliveryEvent(
                                productId = selectedProd.productId ?: "",
                                kind = "DELIVER",
                                quantity = qty,
                                expectedRevision = delivery?.revision ?: 0,
                                onComplete = { showPartialDeliveryDialog = false }
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TurquoisePrimary)
                ) {
                    Text("Registrar")
                }
            },
            dismissButton = {
                TextButton(enabled = !isLoading, onClick = { showPartialDeliveryDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Dialog: Return Items
    if (showReturnDialog) {
        val selectedProd = products.find { it.productId == selectedProductId }
        val validQuantity = eventQtyInput.toIntOrNull()?.let { it > 0 && it <= (selectedProd?.quantityDelivered ?: 0) } == true
        AlertDialog(
            onDismissRequest = { if (!isLoading) showReturnDialog = false },
            title = { Text("Registrar Devolución") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Producto: ${selectedProd?.name ?: ""}",
                        fontWeight = FontWeight.Bold
                    )
                    Text(text = "Cantidad Entregada: ${selectedProd?.quantityDelivered ?: 0}")

                    OutlinedTextField(
                        value = eventQtyInput,
                        onValueChange = { eventQtyInput = it },
                        label = { Text("Cantidad devuelta") },
                        singleLine = true,
                        enabled = !isLoading,
                        isError = eventQtyInput.isNotBlank() && !validQuantity,
                        supportingText = { if (eventQtyInput.isNotBlank() && !validQuantity) Text("Cantidad fuera del rango permitido") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isLoading && validQuantity && delivery?.revision != null && !selectedProd?.productId.isNullOrBlank(),
                    onClick = {
                        val qty = eventQtyInput.toIntOrNull() ?: 0
                        if (validQuantity && selectedProd != null) {
                            viewModel.recordDeliveryEvent(
                                productId = selectedProd.productId ?: "",
                                kind = "RETURN",
                                quantity = qty,
                                expectedRevision = delivery?.revision ?: 0,
                                onComplete = { showReturnDialog = false }
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedPending)
                ) {
                    Text("Registrar Devolución")
                }
            },
            dismissButton = {
                TextButton(enabled = !isLoading, onClick = { showReturnDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Dialog: Edit Delivery Items
    if (showEditDeliveryDialog) {
        EditDeliveryItemsDialog(
            isAdmin = isAdmin,
            editDraftLines = editDraftLines,
            catalogProducts = catalogProducts,
            onUpdateItem = { pId, qty, price -> viewModel.updateDraftItem(pId, qty, price) },
            onAddProduct = { prod, qty, price -> viewModel.addProductToDraft(prod, qty, price) },
            onRemoveItem = { pId -> viewModel.removeDraftItem(pId) },
            onDismiss = { showEditDeliveryDialog = false },
            onSave = {
                val origPrices = sale?.details.orEmpty().associate { it.productId to it.unitPrice }
                viewModel.saveEditDraft(
                    originalProducts = products,
                    originalPrices = origPrices,
                    initialRevision = delivery?.revision ?: 0,
                    onComplete = { showEditDeliveryDialog = false }
                )
            }
        )
    }
}

@Composable
private fun SummaryBadge(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = readableAccent(color))
        Text(text = label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DeliveryProductCard(
    item: DeliveryProductDto,
    catalogProducts: List<Product>,
    revision: Int,
    actionsEnabled: Boolean,
    onDeliverAll: () -> Unit,
    onPartialDeliveryClick: () -> Unit,
    onReturnClick: () -> Unit
) {
    val catProd = catalogProducts.find { it.id == item.productId }
    val presentation = catProd?.unit ?: "Unidad"
    val code = catProd?.code ?: ""

    val pending = item.quantityPending
    val delivered = item.quantityDelivered
    val ordered = item.quantityOrdered

    val statusText: String
    val statusColor: Color

    when {
        delivered >= ordered && ordered > 0 -> {
            statusText = "Entregado"
            statusColor = GreenCompleted
        }
        delivered > 0 -> {
            statusText = "Entrega parcial"
            statusColor = OrangePartial
        }
        else -> {
            statusText = "No entregado"
            statusColor = RedPending
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (code.isNotBlank()) {
                        Text(text = "Cód: $code", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        text = item.name ?: "Producto sin nombre",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "Presentación: $presentation | P.U.: ${(item.itemUnitPrice).formatCurrencyBs()}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    color = statusColor.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = statusText,
                        color = readableAccent(statusColor),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "Solicitado: $ordered", fontSize = 13.sp)
                Text(text = "Entregado: $delivered", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = readableAccent(GreenCompleted))
                Text(text = "Pendiente: $pending", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = readableAccent(RedPending))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (pending > 0) {
                    Button(
                        enabled = actionsEnabled,
                        onClick = onDeliverAll,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = GreenCompleted, contentColor = Color.White)
                    ) {
                        Text("Entregar Todo", fontSize = 12.sp)
                    }

                    OutlinedButton(
                        enabled = actionsEnabled,
                        onClick = onPartialDeliveryClick,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = readableAccent(TurquoisePrimary))
                    ) {
                        Text("Parcial", fontSize = 12.sp)
                    }
                }

                if (delivered > 0) {
                    OutlinedButton(
                        enabled = actionsEnabled,
                        onClick = onReturnClick,
                        modifier = Modifier.weight(0.8f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = readableAccent(RedPending))
                    ) {
                        Text("Devolución", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun EditDeliveryItemsDialog(
    isAdmin: Boolean,
    editDraftLines: List<DeliveryEditLine>,
    catalogProducts: List<Product>,
    onUpdateItem: (productId: String, ordered: Int, unitPrice: Double) -> Unit,
    onAddProduct: (product: Product, ordered: Int, unitPrice: Double) -> Unit,
    onRemoveItem: (productId: String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedProductForAdd by remember { mutableStateOf<Product?>(null) }
    var addQtyInput by rememberSaveable { mutableStateOf("1") }
    var addPriceInput by rememberSaveable { mutableStateOf("") }

    val filteredProducts = remember(catalogProducts, searchQuery) {
        if (searchQuery.isBlank()) emptyList()
        else {
            val q = searchQuery.lowercase().trim()
            catalogProducts.filter { it.name.lowercase().contains(q) || it.code.lowercase().contains(q) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Modificar Productos en Reparto", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 450.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Add Product Section
                Text(text = "Agregar Producto", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Buscar por código o nombre") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (filteredProducts.isNotEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            filteredProducts.take(5).forEach { prod ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedProductForAdd = prod
                                            addPriceInput = prod.priceNormal.toString()
                                            searchQuery = ""
                                        }
                                        .padding(vertical = 6.dp, horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = "${prod.code} - ${prod.name}", fontSize = 13.sp)
                                    Text(text = prod.priceNormal.formatCurrencyBs(), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                selectedProductForAdd?.let { prod ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = TurquoisePrimary.copy(alpha = 0.1f))
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(text = "Seleccionado: ${prod.name}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = addQtyInput,
                                    onValueChange = { addQtyInput = it },
                                    label = { Text("Cantidad") },
                                    modifier = Modifier.weight(1f)
                                )
                                if (isAdmin) {
                                    OutlinedTextField(
                                        value = addPriceInput,
                                        onValueChange = { addPriceInput = it },
                                        label = { Text("Precio Admin") },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    val qty = addQtyInput.toIntOrNull() ?: 1
                                    val price = addPriceInput.toDoubleOrNull() ?: prod.priceNormal
                                    onAddProduct(prod, qty, price)
                                    selectedProductForAdd = null
                                    addQtyInput = "1"
                                    addPriceInput = ""
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = TurquoisePrimary),
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text("Añadir al reparto")
                            }
                        }
                    }
                }

                HorizontalDivider()

                // Current Lines List
                Text(text = "Lista Actual de Productos", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                editDraftLines.forEach { line ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1.2f)) {
                                Text(text = line.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(text = "P.U.: ${line.unitPrice.formatCurrencyBs()}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { onUpdateItem(line.productId, maxOf(1, line.ordered - 1), line.unitPrice) }
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "Restar")
                                }

                                Text(
                                    text = "${line.ordered}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )

                                IconButton(
                                    onClick = { onUpdateItem(line.productId, line.ordered + 1, line.unitPrice) }
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Sumar")
                                }

                                IconButton(
                                    onClick = { onRemoveItem(line.productId) }
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = RedPending)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onSave,
                colors = ButtonDefaults.buttonColors(containerColor = TurquoisePrimary, contentColor = Color(0xFF071E30))
            ) {
                Text("Guardar Cambios")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
