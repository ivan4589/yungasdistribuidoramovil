package com.example.yungasdistribuidora.presentation.sales

import com.example.yungasdistribuidora.ui.theme.PresaleColors
import com.example.yungasdistribuidora.ui.theme.PresaleTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.yungasdistribuidora.presentation.components.YungasBottomBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyPresalesScreen(
    viewModel: MyPresalesViewModel,
    isAdmin: Boolean,
    onNavigateBack: () -> Unit,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToNewPresale: () -> Unit,
    onNavigate: (String) -> Unit
) {
    PresaleTheme {
        MyPresalesScreenContent(viewModel, isAdmin, onNavigateBack, onNavigateToDetail, onNavigateToNewPresale, onNavigate)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MyPresalesScreenContent(
    viewModel: MyPresalesViewModel,
    isAdmin: Boolean,
    onNavigateBack: () -> Unit,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToNewPresale: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val sales by viewModel.filteredSales.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val statusFilter by viewModel.statusFilter.collectAsState()
    val paymentStatusFilter by viewModel.paymentStatusFilter.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    var statusExpanded by remember { mutableStateOf(false) }
    var payStatusExpanded by remember { mutableStateOf(false) }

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
                title = { Text("Mis Preventas y Ventas") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PresaleColors.Header,
                    titleContentColor = PresaleColors.Text,
                    navigationIconContentColor = PresaleColors.Text,
                    actionIconContentColor = PresaleColors.Text
                ),
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.loadSales() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Actualizar")
                    }
                }
            )
        },
        bottomBar = {
            YungasBottomBar(
                currentRoute = "my_presales",
                isAdmin = isAdmin,
                onNavigate = onNavigate
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToNewPresale,
                containerColor = PresaleColors.Action,
                contentColor = PresaleColors.Background
            ) {
                Icon(Icons.Default.Add, contentDescription = "Nueva Preventa")
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(PresaleColors.Background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = viewModel::setSearchQuery,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Buscar por N.º, cliente u observaciones...", color = PresaleColors.SecondaryText) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = PresaleColors.SecondaryText) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PresaleColors.Action,
                    unfocusedBorderColor = PresaleColors.Outline,
                    focusedTextColor = PresaleColors.Text,
                    unfocusedTextColor = PresaleColors.Text
                )
            )

            // Filter Chips Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(onClick = { statusExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Estado: ${statusFilter ?: "Todos"}")
                    }
                    DropdownMenu(expanded = statusExpanded, onDismissRequest = { statusExpanded = false }) {
                        DropdownMenuItem(text = { Text("Todos") }, onClick = { viewModel.setStatusFilter(null); statusExpanded = false })
                        listOf("PENDING", "CONFIRMED", "CANCELLED", "DELIVERED").forEach { st ->
                            DropdownMenuItem(text = { Text(st) }, onClick = { viewModel.setStatusFilter(st); statusExpanded = false })
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(onClick = { payStatusExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Pago: ${paymentStatusFilter ?: "Todos"}")
                    }
                    DropdownMenu(expanded = payStatusExpanded, onDismissRequest = { payStatusExpanded = false }) {
                        DropdownMenuItem(text = { Text("Todos") }, onClick = { viewModel.setPaymentStatusFilter(null); payStatusExpanded = false })
                        listOf("PENDING", "PARTIAL", "PAID").forEach { pst ->
                            DropdownMenuItem(text = { Text(pst) }, onClick = { viewModel.setPaymentStatusFilter(pst); payStatusExpanded = false })
                        }
                    }
                }
            }

            if (isLoading && sales.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PresaleColors.Action)
                }
            } else if (sales.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(64.dp), tint = PresaleColors.SecondaryText)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No se encontraron preventas", color = PresaleColors.SecondaryText, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(sales, key = { it.id }) { sale ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigateToDetail(sale.id) },
                            colors = CardDefaults.cardColors(containerColor = PresaleColors.Card),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("N.º ${sale.saleNumber}", style = MaterialTheme.typography.titleMedium, color = PresaleColors.Text)
                                    Text("Bs. ${"%.2f".format(sale.total)}", style = MaterialTheme.typography.titleMedium, color = PresaleColors.Action)
                                }
                                Text("Cliente: ${sale.clientName ?: sale.clientId}", style = MaterialTheme.typography.bodyMedium, color = PresaleColors.SecondaryText)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Surface(
                                        color = when (sale.status) {
                                            "CONFIRMED" -> PresaleColors.SuccessContainer
                                            "PENDING" -> PresaleColors.WarningContainer
                                            "DELIVERED" -> PresaleColors.SuccessContainer
                                            else -> PresaleColors.ErrorContainer
                                        },
                                        shape = MaterialTheme.shapes.extraSmall
                                    ) {
                                        Text(
                                            text = "Estado: ${sale.status}",
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = when (sale.status) {
                                                "CONFIRMED", "DELIVERED" -> PresaleColors.Success
                                                "PENDING" -> PresaleColors.Warning
                                                else -> PresaleColors.Error
                                            }
                                        )
                                    }
                                    Text("Pago: ${sale.paymentStatus}", style = MaterialTheme.typography.bodySmall, color = PresaleColors.SecondaryText)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
