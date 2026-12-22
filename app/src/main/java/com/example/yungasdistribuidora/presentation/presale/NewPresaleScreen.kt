package com.example.yungasdistribuidora.presentation.presale

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.yungasdistribuidora.domain.model.Client
import com.example.yungasdistribuidora.domain.model.ClientType
import com.example.yungasdistribuidora.domain.model.PresaleItem
import com.example.yungasdistribuidora.domain.model.Product
import com.example.yungasdistribuidora.domain.model.SaleModality
import com.example.yungasdistribuidora.util.formatCurrencyBs
import com.example.yungasdistribuidora.util.roundToTwoDecimals

private val DarkBlueHeader = Color(0xFF1A237E)
private val DarkBackground = Color(0xFF071E30)
private val CardBackground = Color(0xFF103B56)
private val TurquoisePrimary = Color(0xFF00ACC1)
private val GreenCompleted = Color(0xFF2E7D32)
private val RedPending = Color(0xFFD32F2F)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewPresaleScreen(
    viewModel: NewPresaleViewModel,
    isAdmin: Boolean,
    canCreateClient: Boolean,
    onNavigateBack: () -> Unit
) {
    val draft by viewModel.draft.collectAsState()
    val filteredClients by viewModel.filteredClients.collectAsState()
    val filteredProducts by viewModel.filteredProducts.collectAsState()
    val locations by viewModel.locations.collectAsState()
    val clientSearchQuery by viewModel.clientSearchQuery.collectAsState()
    val productSearchQuery by viewModel.productSearchQuery.collectAsState()

    val selectedProductForAdd by viewModel.selectedProductForAdd.collectAsState()
    val addQuantityInput by viewModel.addQuantityInput.collectAsState()
    val addPriceInput by viewModel.addPriceInput.collectAsState()

    val paymentMethodInput by viewModel.paymentMethodInput.collectAsState()
    val dueDateInput by viewModel.dueDateInput.collectAsState()

    val isClientFormOpen by viewModel.isClientFormOpen.collectAsState()
    val isConfirmDialogVisible by viewModel.isConfirmDialogVisible.collectAsState()
    val priceConflictState by viewModel.priceConflictState.collectAsState()
    val isSubmitting by viewModel.isSubmitting.collectAsState()
    val registeredSale by viewModel.registeredSale.collectAsState()

    val subtotal by viewModel.subtotal.collectAsState()
    val totalAmount by viewModel.totalAmount.collectAsState()
    val totalUnitsCount by viewModel.totalUnitsCount.collectAsState()
    val earnedBonuses by viewModel.earnedBonuses.collectAsState()
    val allocatedBonuses by viewModel.allocatedBonuses.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    var editingItem by remember { mutableStateOf<PresaleItem?>(null) }
    var paymentMethodExpanded by remember { mutableStateOf(false) }

    val keyboardController = LocalSoftwareKeyboardController.current
    val productSearchFocusRequester = remember { FocusRequester() }
    val quantityInputFocusRequester = remember { FocusRequester() }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (viewModel.isEditing) "Editar Preventa" else "Nueva Preventa",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkBlueHeader)
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 8.dp,
                color = DarkBlueHeader,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Total ${totalAmount.formatCurrencyBs()}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TurquoisePrimary
                        )
                        Text(
                            text = "${draft.items.size} productos | $totalUnitsCount unidades",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }

                    Button(
                        onClick = { viewModel.showConfirmDialog() },
                        enabled = draft.client != null && draft.items.isNotEmpty() && !isSubmitting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TurquoisePrimary,
                            contentColor = Color.White
                        )
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White)
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text("Registrar Preventa", fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(DarkBackground)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Datos de Venta (Modalidades)
            Text("1. Datos de Venta", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
            Card(
                colors = CardDefaults.cardColors(containerColor = CardBackground),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Modalidad de Venta", style = MaterialTheme.typography.labelMedium, color = Color.LightGray)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SaleModality.entries.forEach { modality ->
                            FilterChip(
                                selected = draft.modality == modality,
                                onClick = { viewModel.setModality(modality) },
                                label = { Text(modality.displayName, fontSize = 13.sp) },
                                modifier = Modifier.weight(1f),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = TurquoisePrimary,
                                    selectedLabelColor = Color.White,
                                    containerColor = DarkBackground,
                                    labelColor = Color.LightGray
                                )
                            )
                        }
                    }

                    if (draft.modality == SaleModality.CONTADO) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { paymentMethodExpanded = true },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                            ) {
                                Text("Método de pago: $paymentMethodInput")
                            }
                            DropdownMenu(expanded = paymentMethodExpanded, onDismissRequest = { paymentMethodExpanded = false }) {
                                listOf("CASH", "QR", "BANK_TRANSFER").forEach { method ->
                                    DropdownMenuItem(
                                        text = { Text(method) },
                                        onClick = { viewModel.paymentMethodInput.value = method; paymentMethodExpanded = false }
                                    )
                                }
                            }
                        }
                    } else if (draft.modality == SaleModality.CREDITO) {
                        OutlinedTextField(
                            value = dueDateInput,
                            onValueChange = { viewModel.dueDateInput.value = it },
                            label = { Text("Fecha de Vencimiento (YYYY-MM-DD) *") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            placeholder = { Text("Ej: 2026-10-05") },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = TurquoisePrimary,
                                unfocusedBorderColor = Color.Gray,
                                focusedLabelColor = TurquoisePrimary,
                                unfocusedLabelColor = Color.LightGray,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            )
                        )
                    }
                }
            }

            // 2. Cliente Section
            Text("2. Cliente", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
            Card(
                colors = CardDefaults.cardColors(containerColor = CardBackground),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = if (draft.client != null) draft.client!!.fullName else clientSearchQuery,
                            onValueChange = {
                                if (draft.client != null) {
                                    viewModel.selectClient(null)
                                }
                                viewModel.setClientSearchQuery(it)
                            },
                            label = { Text("Buscar o seleccionar cliente...") },
                            modifier = Modifier.weight(1f),
                            leadingIcon = { Icon(Icons.Default.PersonSearch, contentDescription = null, tint = Color.LightGray) },
                            trailingIcon = {
                                if (draft.client != null || clientSearchQuery.isNotBlank()) {
                                    IconButton(onClick = {
                                        viewModel.selectClient(null)
                                        viewModel.setClientSearchQuery("")
                                    }) {
                                        Icon(Icons.Default.Clear, contentDescription = "Limpiar", tint = Color.White)
                                    }
                                }
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = TurquoisePrimary,
                                unfocusedBorderColor = Color.Gray,
                                focusedLabelColor = TurquoisePrimary,
                                unfocusedLabelColor = Color.LightGray,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            )
                        )

                        if (canCreateClient) {
                            Button(
                                onClick = { viewModel.openClientForm() },
                                colors = ButtonDefaults.buttonColors(containerColor = TurquoisePrimary)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("+ Nuevo")
                            }
                        }
                    }

                    // Compact Selected Client Badge
                    if (draft.client != null) {
                        Surface(
                            color = TurquoisePrimary.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Cliente: ${draft.client?.fullName}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Tipo: ${draft.client?.type?.name ?: "NORMAL"} ${if (!draft.client?.alias.isNullOrBlank()) "| Alias: ${draft.client?.alias}" else ""}",
                                        fontSize = 12.sp,
                                        color = TurquoisePrimary
                                    )
                                }
                            }
                        }
                    }

                    // Compact Search Results List for Clients
                    if (draft.client == null && clientSearchQuery.isNotBlank()) {
                        if (filteredClients.isEmpty()) {
                            Text(
                                text = "No se encontraron clientes.",
                                color = Color.Gray,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 180.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                filteredClients.forEach { client ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                viewModel.selectClient(client)
                                                viewModel.setClientSearchQuery("")
                                                keyboardController?.hide()
                                            },
                                        colors = CardDefaults.cardColors(containerColor = DarkBackground)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(client.fullName, fontWeight = FontWeight.SemiBold, color = Color.White, fontSize = 14.sp)
                                                if (!client.alias.isNullOrBlank()) {
                                                    Text("Alias: ${client.alias}", color = Color.LightGray, fontSize = 12.sp)
                                                }
                                            }
                                            Surface(
                                                color = TurquoisePrimary.copy(alpha = 0.2f),
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = client.type.name,
                                                    color = TurquoisePrimary,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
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

            // 3. Sección Productos
            Text("3. Búsqueda y Selección de Productos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
            Card(
                colors = CardDefaults.cardColors(containerColor = CardBackground),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = if (selectedProductForAdd != null) selectedProductForAdd!!.name else productSearchQuery,
                        onValueChange = {
                            if (selectedProductForAdd != null) {
                                viewModel.selectProductForAdd(null)
                            }
                            viewModel.setProductSearchQuery(it)
                        },
                        label = { Text("Buscar producto para agregar...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(productSearchFocusRequester),
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color.LightGray) },
                        trailingIcon = {
                            if (selectedProductForAdd != null || productSearchQuery.isNotBlank()) {
                                IconButton(onClick = {
                                    viewModel.selectProductForAdd(null)
                                    viewModel.setProductSearchQuery("")
                                }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Limpiar", tint = Color.White)
                                }
                            }
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TurquoisePrimary,
                            unfocusedBorderColor = Color.Gray,
                            focusedLabelColor = TurquoisePrimary,
                            unfocusedLabelColor = Color.LightGray,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )

                    // Search Results List for Products
                    if (selectedProductForAdd == null && productSearchQuery.isNotBlank()) {
                        if (filteredProducts.isEmpty()) {
                            Text(
                                text = "No se encontraron productos.",
                                color = Color.Gray,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 220.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                filteredProducts.forEach { prod ->
                                    val clientType = draft.client?.type?.name
                                    val price = viewModel.calculatePrice(prod, 1.0)
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                viewModel.selectProductForAdd(prod)
                                                viewModel.setProductSearchQuery("")
                                            },
                                        colors = CardDefaults.cardColors(containerColor = DarkBackground)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            if (!prod.imageUrl.isNullOrBlank()) {
                                                AsyncImage(
                                                    model = prod.imageUrl,
                                                    contentDescription = null,
                                                    modifier = Modifier
                                                        .size(44.dp)
                                                        .background(Color.White, RoundedCornerShape(4.dp))
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .size(44.dp)
                                                        .background(CardBackground, RoundedCornerShape(4.dp)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Default.ShoppingCart, contentDescription = null, tint = Color.LightGray)
                                                }
                                            }

                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(prod.name, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                                                Text(
                                                    text = "Cód: ${prod.code} | Presentación: ${prod.unit} | Stock: ${prod.availableStock.toInt()}",
                                                    fontSize = 11.sp,
                                                    color = Color.LightGray
                                                )
                                            }

                                            Text(
                                                text = price.formatCurrencyBs(),
                                                fontWeight = FontWeight.Bold,
                                                color = TurquoisePrimary,
                                                fontSize = 14.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Compact Selected Product Card
                    selectedProductForAdd?.let { prod ->
                        val qtyVal = addQuantityInput.toIntOrNull() ?: 1
                        val priceVal = addPriceInput.toDoubleOrNull() ?: prod.priceNormal
                        val subtotalVal = (qtyVal * priceVal).roundToTwoDecimals()

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = TurquoisePrimary.copy(alpha = 0.12f)),
                            border = BorderStroke(1.dp, TurquoisePrimary)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = prod.name, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
                                        Text(text = "Cód: ${prod.code} | Stock Disp: ${prod.availableStock.toInt()}", fontSize = 11.sp, color = Color.LightGray)
                                    }

                                    IconButton(onClick = { viewModel.selectProductForAdd(null) }) {
                                        Icon(Icons.Default.Close, contentDescription = "Cancelar selección", tint = Color.White)
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = addQuantityInput,
                                        onValueChange = { viewModel.updateAddQuantity(it) },
                                        label = { Text("Cantidad") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .focusRequester(quantityInputFocusRequester),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = TurquoisePrimary,
                                            unfocusedBorderColor = Color.Gray,
                                            focusedLabelColor = TurquoisePrimary,
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White
                                        )
                                    )

                                    if (isAdmin) {
                                        OutlinedTextField(
                                            value = addPriceInput,
                                            onValueChange = { viewModel.addPriceInput.value = it },
                                            label = { Text("Precio (Admin)") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = TurquoisePrimary,
                                                unfocusedBorderColor = Color.Gray,
                                                focusedLabelColor = TurquoisePrimary,
                                                focusedTextColor = Color.White,
                                                unfocusedTextColor = Color.White
                                            )
                                        )
                                    } else {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(text = "Precio Unitario", fontSize = 11.sp, color = Color.LightGray)
                                            Text(text = priceVal.formatCurrencyBs(), fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Subtotal: ${subtotalVal.formatCurrencyBs()}",
                                        fontWeight = FontWeight.Bold,
                                        color = TurquoisePrimary,
                                        fontSize = 15.sp
                                    )

                                    Button(
                                        onClick = {
                                            viewModel.addSelectedProductToPresale()
                                            try {
                                                productSearchFocusRequester.requestFocus()
                                                keyboardController?.show()
                                            } catch (_: Exception) {}
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = TurquoisePrimary)
                                    ) {
                                        Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Añadir", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        LaunchedEffect(prod.id) {
                            try {
                                quantityInputFocusRequester.requestFocus()
                            } catch (_: Exception) {}
                        }
                    }
                }
            }

            // 4. Productos en Preventa List
            Text(
                text = "Productos en preventa (${draft.items.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            if (draft.items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No hay productos agregados a la preventa", color = Color.Gray, fontSize = 13.sp)
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    draft.items.forEach { item ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CardBackground),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.product.name, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
                                    Text(
                                        text = "${item.quantity} x ${item.unitPrice.formatCurrencyBs()} = ${item.subtotal.formatCurrencyBs()}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TurquoisePrimary
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { editingItem = item }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Editar", tint = TurquoisePrimary)
                                    }
                                    IconButton(onClick = { viewModel.removeItem(item.product.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = RedPending)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Bonificaciones Otorgadas (Si aplica)
            if (earnedBonuses.isNotEmpty()) {
                Text("Bonificaciones Ganadas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TurquoisePrimary)
                Card(
                    colors = CardDefaults.cardColors(containerColor = TurquoisePrimary.copy(alpha = 0.1f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        earnedBonuses.forEach { (subCatId, earnedQty) ->
                            Text(
                                text = "• Subcategoría de bonificación: $earnedQty unidad(es) de regalo acumuladas",
                                fontSize = 12.sp,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // 6. Observaciones
            Text("Observaciones", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
            OutlinedTextField(
                value = draft.observations,
                onValueChange = viewModel::setObservations,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Observaciones de la Preventa") },
                minLines = 2,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TurquoisePrimary,
                    unfocusedBorderColor = Color.Gray,
                    focusedLabelColor = TurquoisePrimary,
                    unfocusedLabelColor = Color.LightGray,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )
        }
    }

    // Dialog: Admin Price Conflict Resolution
    priceConflictState?.let { conflict ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissPriceConflict() },
            title = { Text("Conflicto de Precio Manual", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(text = "Producto: ${conflict.product.name}", fontWeight = FontWeight.Bold)
                    Text(text = "Cantidad existente: ${conflict.existingQty} a ${conflict.existingPrice.formatCurrencyBs()}")
                    Text(text = "Cantidad adicional: ${conflict.newQty} a ${conflict.newPrice.formatCurrencyBs()}")
                    Text(text = "Cantidad total consolidada: ${conflict.existingQty + conflict.newQty}")
                    Text(text = "¿Qué precio desea aplicar a la línea consolidada?")
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.resolvePriceConflict(conflict.newPrice) },
                    colors = ButtonDefaults.buttonColors(containerColor = TurquoisePrimary)
                ) {
                    Text("Usar Nuevo (${conflict.newPrice.formatCurrencyBs()})")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { viewModel.resolvePriceConflict(conflict.existingPrice) }
                ) {
                    Text("Usar Existente (${conflict.existingPrice.formatCurrencyBs()})")
                }
            }
        )
    }

    // Dialog: Confirm Presale Registration
    if (isConfirmDialogVisible) {
        AlertDialog(
            onDismissRequest = { viewModel.hideConfirmDialog() },
            title = { Text("¿Registrar esta preventa?", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Cliente: ${draft.client?.fullName ?: "N/D"}")
                    Text("Productos: ${draft.items.size} distintos ($totalUnitsCount unidades)")
                    Text("Total: ${totalAmount.formatCurrencyBs()}", fontWeight = FontWeight.Bold, color = Color(0xFF00ACC1))
                    Text("Modalidad: ${draft.modality.displayName}")
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.registerSale() },
                    colors = ButtonDefaults.buttonColors(containerColor = GreenCompleted)
                ) {
                    Text("Registrar")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.hideConfirmDialog() }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Dialog: Success Result
    registeredSale?.let { sale ->
        AlertDialog(
            onDismissRequest = { viewModel.resetRegisteredSale(); onNavigateBack() },
            title = { Text("Preventa registrada correctamente", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("N.º: ${sale.saleNumber}")
                    Text("Total: ${sale.total.formatCurrencyBs()}", fontWeight = FontWeight.Bold)
                    Text("Estado: ${sale.status}")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetRegisteredSale()
                        onNavigateBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TurquoisePrimary)
                ) {
                    Text("Volver al inicio")
                }
            }
        )
    }

    // Dialog: Edit Item in Presale Draft
    editingItem?.let { item ->
        var qtyText by remember { mutableStateOf(item.quantity.toString()) }
        var priceText by remember { mutableStateOf(item.unitPrice.toString()) }

        AlertDialog(
            onDismissRequest = { editingItem = null },
            title = { Text("Editar Producto en Preventa", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(item.product.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it },
                        label = { Text("Cantidad") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("Precio Unitario (Bs.)") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = isAdmin,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val newQty = qtyText.toIntOrNull() ?: item.quantity
                        val newPrice = priceText.toDoubleOrNull() ?: item.unitPrice
                        viewModel.updateItemDetails(item.product.id, newQty, newPrice)
                        editingItem = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TurquoisePrimary, contentColor = DarkBackground)
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingItem = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Dialog: Create New Client Form
    if (isClientFormOpen) {
        var fullName by remember { mutableStateOf("") }
        var alias by remember { mutableStateOf("") }
        var selectedType by remember { mutableStateOf(ClientType.NORMAL) }
        var selectedLocationId by remember { mutableStateOf(locations.firstOrNull()?.id ?: "") }
        var phone by remember { mutableStateOf("") }
        var whatsappConsent by remember { mutableStateOf(false) }
        var additionalInfo by remember { mutableStateOf("") }
        var formError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { viewModel.closeClientForm() },
            title = { Text("Crear Nuevo Cliente", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Nombre Completo *") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = alias,
                        onValueChange = { alias = it },
                        label = { Text("Alias / Referencia") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Text("Tipo de Cliente *", style = MaterialTheme.typography.labelMedium)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        ClientType.entries.forEach { type ->
                            FilterChip(
                                selected = selectedType == type,
                                onClick = { selectedType = type },
                                label = { Text(type.name, fontSize = 11.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Text("Localidad *", style = MaterialTheme.typography.labelMedium)
                    var locExpanded by remember { mutableStateOf(false) }
                    val locName = locations.find { it.id == selectedLocationId }?.name ?: "Seleccione localidad"
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { locExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(locName)
                        }
                        DropdownMenu(expanded = locExpanded, onDismissRequest = { locExpanded = false }) {
                            locations.forEach { loc ->
                                DropdownMenuItem(
                                    text = { Text(loc.name) },
                                    onClick = { selectedLocationId = loc.id; locExpanded = false }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Teléfono") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Consentimiento WhatsApp", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = whatsappConsent, onCheckedChange = { whatsappConsent = it })
                    }

                    OutlinedTextField(
                        value = additionalInfo,
                        onValueChange = { additionalInfo = it },
                        label = { Text("Información Adicional") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    formError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (fullName.isBlank()) {
                            formError = "El nombre completo es obligatorio"
                            return@Button
                        }
                        if (selectedLocationId.isBlank()) {
                            formError = "Debe seleccionar una localidad"
                            return@Button
                        }
                        viewModel.createNewClient(
                            fullName = fullName.trim(),
                            alias = alias.takeIf { it.isNotBlank() },
                            type = selectedType,
                            locationId = selectedLocationId,
                            phone = phone.takeIf { it.isNotBlank() },
                            whatsappConsent = whatsappConsent,
                            additionalInfo = additionalInfo.takeIf { it.isNotBlank() }
                        ) {
                            // success
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TurquoisePrimary)
                ) {
                    Text("Guardar y Seleccionar")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.closeClientForm() }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
