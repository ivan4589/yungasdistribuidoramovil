package com.example.yungasdistribuidora.presentation.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.yungasdistribuidora.YungasApplication
import com.example.yungasdistribuidora.domain.model.UserRole
import com.example.yungasdistribuidora.presentation.administrador.InicioAdministradorScreen
import com.example.yungasdistribuidora.presentation.clients.detail.ClientDetailScreen
import com.example.yungasdistribuidora.presentation.clients.detail.ClientDetailViewModel
import com.example.yungasdistribuidora.presentation.clients.form.ClientFormScreen
import com.example.yungasdistribuidora.presentation.clients.form.ClientFormViewModel
import com.example.yungasdistribuidora.presentation.clients.list.ClientsScreen
import com.example.yungasdistribuidora.presentation.clients.list.ClientsViewModel
import com.example.yungasdistribuidora.presentation.components.ConnectionStatusBanner
import com.example.yungasdistribuidora.presentation.delivery.DeliveryControlScreen
import com.example.yungasdistribuidora.presentation.delivery.DeliveryControlViewModel
import com.example.yungasdistribuidora.presentation.factory.*
import com.example.yungasdistribuidora.presentation.lock.AppLockState
import com.example.yungasdistribuidora.presentation.lock.AppUnlockScreen
import com.example.yungasdistribuidora.presentation.login.LoginScreen
import com.example.yungasdistribuidora.presentation.login.LoginViewModel
import com.example.yungasdistribuidora.presentation.presale.NewPresaleScreen
import com.example.yungasdistribuidora.presentation.presale.NewPresaleViewModel
import com.example.yungasdistribuidora.presentation.productdetail.ProductDetailScreen
import com.example.yungasdistribuidora.presentation.productdetail.ProductDetailViewModel
import com.example.yungasdistribuidora.presentation.products.ProductsScreen
import com.example.yungasdistribuidora.presentation.products.ProductsViewModel
import com.example.yungasdistribuidora.presentation.profile.ProfileScreen
import com.example.yungasdistribuidora.presentation.sales.*
import com.example.yungasdistribuidora.presentation.splash.SplashScreen
import com.example.yungasdistribuidora.presentation.splash.SplashViewModel
import com.example.yungasdistribuidora.presentation.twofactor.*
import com.example.yungasdistribuidora.presentation.unauthorized.RolNoDisponibleScreen
import com.example.yungasdistribuidora.presentation.vendedor.InicioVendedorScreen
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun AppNavGraph() {
    val navController = rememberNavController()
    val app = YungasApplication.instance
    val authRepo = app.authRepository
    val clientRepo = app.clientRepository
    val productRepo = app.productRepository
    val presaleRepo = app.presaleRepository
    val bonusRuleRepo = app.bonusRuleRepository
    val salesRepo = app.salesRepository
    val offlineSessionManager = app.offlineSessionManager
    val appLockManager = app.appLockManager
    val biometricAuthManager = app.biometricAuthManager
    val lockState by appLockManager.lockState.collectAsState()
    val activity = LocalContext.current as? FragmentActivity
    val scope = rememberCoroutineScope()

    val initialSession = remember { offlineSessionManager.getSession() }
    var tempRecoveryCodes by remember { mutableStateOf<List<String>>(emptyList()) }
    var tempUserRole by remember { mutableStateOf("") }
    var currentUserEmail by remember { mutableStateOf(initialSession?.email ?: "") }
    var currentUserName by remember { mutableStateOf(initialSession?.name ?: "") }
    var currentUserRole by remember { mutableStateOf(initialSession?.role ?: UserRole.UNKNOWN) }
    var isOfflineMode by remember { mutableStateOf(initialSession != null) }
    var lastValidationTimeStr by remember { mutableStateOf<String?>(initialSession?.let { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(it.lastOnlineValidationAt)) }) }

    val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

    val navigateToTab = { route: String ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val onReconnectAction: () -> Unit = {
        scope.launch {
            authRepo.getCurrentUser().onSuccess {
                isOfflineMode = false
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(navController = navController, startDestination = "splash") {
            composable("splash") {
                val viewModel = remember { SplashViewModel(authRepo, offlineSessionManager) }
                SplashScreen(
                    viewModel = viewModel,
                    onNavigateOnline = { route ->
                        scope.launch {
                            isOfflineMode = false
                            authRepo.getCurrentUser().onSuccess { user ->
                                currentUserName = user.name
                                currentUserEmail = user.email
                                currentUserRole = user.role
                            }
                            appLockManager.requireUnlockAfterSessionRestore()
                            app.realtimeManager.start()
                            navController.navigate(route) {
                                popUpTo("splash") { inclusive = true }
                            }
                        }
                    },
                    onNavigateOffline = { session ->
                        isOfflineMode = true
                        currentUserName = session.name
                        currentUserEmail = session.email
                        currentUserRole = session.role
                        lastValidationTimeStr = dateFormat.format(Date(session.lastOnlineValidationAt))
                        appLockManager.requireUnlockAfterSessionRestore()
                        app.realtimeManager.start()
                        val route = when (session.role) {
                            UserRole.ADMIN -> "admin_home"
                            UserRole.VENDEDOR -> "vendor_home"
                            else -> "role_not_available"
                        }
                        navController.navigate(route) {
                            popUpTo("splash") { inclusive = true }
                        }
                    },
                    onNavigateToLogin = { message ->
                        authRepo.clearLocalSession()
                        appLockManager.clear()
                        navController.navigate("login") {
                            popUpTo("splash") { inclusive = true }
                        }
                    }
                )
            }

            composable("login") {
                val viewModel = remember { LoginViewModel(authRepo) }
                LoginScreen(
                    viewModel = viewModel,
                    onNavigateToTwoFactorVerify = { token ->
                        navController.navigate("two_factor_verify/$token")
                    },
                    onNavigateToTwoFactorSetup = { token ->
                        navController.navigate("two_factor_setup/$token")
                    }
                )
            }

            composable(
                route = "two_factor_setup/{token}",
                arguments = listOf(navArgument("token") { type = NavType.StringType })
            ) { backStackEntry ->
                val token = backStackEntry.arguments?.getString("token") ?: ""
                val viewModel = remember { TwoFactorSetupViewModel(authRepo, token) }
                TwoFactorSetupScreen(
                    viewModel = viewModel,
                    onConfirmed = { codes, role ->
                        tempRecoveryCodes = codes
                        tempUserRole = role
                        currentUserRole = UserRole.fromString(role)
                        appLockManager.onInteractiveAuthenticationCompleted()
                        app.realtimeManager.start()
                        navController.navigate("recovery_codes") {
                            popUpTo("login") { inclusive = true }
                        }
                    },
                    onBackToLogin = {
                        navController.navigate("login") {
                            popUpTo("login") { inclusive = true }
                        }
                    }
                )
            }

            composable("recovery_codes") {
                RecoveryCodesScreen(
                    recoveryCodes = tempRecoveryCodes,
                    userRole = tempUserRole,
                    onNavigateToHome = { route ->
                        scope.launch {
                            authRepo.getCurrentUser().onSuccess { user ->
                                currentUserName = user.name
                                currentUserEmail = user.email
                                currentUserRole = user.role
                            }
                        appLockManager.onInteractiveAuthenticationCompleted()
                        app.realtimeManager.start()
                        navController.navigate(route) {
                            popUpTo("recovery_codes") { inclusive = true }
                        }
                        }
                    }
                )
            }

            composable(
                route = "two_factor_verify/{token}",
                arguments = listOf(navArgument("token") { type = NavType.StringType })
            ) { backStackEntry ->
                val token = backStackEntry.arguments?.getString("token") ?: ""
                val viewModel = remember { TwoFactorVerifyViewModel(authRepo, token) }
                TwoFactorVerifyScreen(
                    viewModel = viewModel,
                    onVerified = { route ->
                        scope.launch {
                            authRepo.getCurrentUser().onSuccess { user ->
                                currentUserName = user.name
                                currentUserEmail = user.email
                                currentUserRole = user.role
                            }
                        appLockManager.onInteractiveAuthenticationCompleted()
                        app.realtimeManager.start()
                        navController.navigate(route) {
                            popUpTo("login") { inclusive = true }
                        }
                        }
                    },
                    onNavigateToRecovery = {
                        navController.navigate("two_factor_recovery/$token")
                    },
                    onBackToLogin = {
                        navController.navigate("login") {
                            popUpTo("login") { inclusive = true }
                        }
                    }
                )
            }

            composable(
                route = "two_factor_recovery/{token}",
                arguments = listOf(navArgument("token") { type = NavType.StringType })
            ) { backStackEntry ->
                val token = backStackEntry.arguments?.getString("token") ?: ""
                val viewModel = remember { TwoFactorRecoveryViewModel(authRepo, token) }
                TwoFactorRecoveryScreen(
                    viewModel = viewModel,
                    onRecovered = { route ->
                        scope.launch {
                            authRepo.getCurrentUser().onSuccess { user ->
                                currentUserName = user.name
                                currentUserEmail = user.email
                                currentUserRole = user.role
                            }
                        appLockManager.onInteractiveAuthenticationCompleted()
                        app.realtimeManager.start()
                        navController.navigate(route) {
                            popUpTo("recovery_codes") { inclusive = true }
                        }
                        }
                    },
                    onBackToVerify = {
                        navController.popBackStack()
                    }
                )
            }

            composable("admin_home") {
                Column(modifier = Modifier.fillMaxSize()) {
                    ConnectionStatusBanner(isOffline = isOfflineMode, lastValidationTime = lastValidationTimeStr)
                    InicioAdministradorScreen(
                        userName = currentUserName.ifBlank { "Administrador" },
                        userEmail = currentUserEmail.ifBlank { "admin@yungasdistribuidora.cc" },
                        isOffline = isOfflineMode,
                        lastValidationTime = lastValidationTimeStr,
                        onNavigateToClients = { navController.navigate("clients") },
                        onNavigateToProducts = { navController.navigate("products") },
                        onNavigateToNewPresale = { navController.navigate("new_presale") },
                        onNavigateToMyPresales = { navController.navigate("my_presales") },
                        onNavigate = navigateToTab,
                        onReconnect = onReconnectAction,
                        onLogout = {
                            scope.launch {
                                try {
                                    authRepo.logout()
                                } finally {
                                    appLockManager.clear()
                                    app.realtimeManager.stop()
                                    isOfflineMode = false
                                    navController.navigate("login") {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                            }
                        }
                    )
                }
            }

            composable("vendor_home") {
                Column(modifier = Modifier.fillMaxSize()) {
                    ConnectionStatusBanner(isOffline = isOfflineMode, lastValidationTime = lastValidationTimeStr)
                    InicioVendedorScreen(
                        userName = currentUserName.ifBlank { "Vendedor" },
                        userEmail = currentUserEmail.ifBlank { "vendedor@yungasdistribuidora.cc" },
                        isOffline = isOfflineMode,
                        lastValidationTime = lastValidationTimeStr,
                        onNavigateToClients = { navController.navigate("clients") },
                        onNavigateToProducts = { navController.navigate("products") },
                        onNavigateToNewPresale = { navController.navigate("new_presale") },
                        onNavigateToMyPresales = { navController.navigate("my_presales") },
                        onNavigate = navigateToTab,
                        onReconnect = onReconnectAction,
                        onLogout = {
                            scope.launch {
                                try {
                                    authRepo.logout()
                                } finally {
                                    appLockManager.clear()
                                    app.realtimeManager.stop()
                                    isOfflineMode = false
                                    navController.navigate("login") {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                            }
                        }
                    )
                }
            }

            composable("profile") {
                ProfileScreen(
                    userName = currentUserName,
                    userEmail = currentUserEmail,
                    userRole = currentUserRole.name,
                    isOffline = isOfflineMode,
                    lastValidationTime = lastValidationTimeStr,
                    onNavigate = navigateToTab,
                    onLogout = {
                        scope.launch {
                        try {
                            authRepo.logout()
                        } finally {
                            appLockManager.clear()
                            app.realtimeManager.stop()
                            isOfflineMode = false
                            navController.navigate("login") {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    }
                    }
                )
            }

            composable("role_not_available") {
                Column(modifier = Modifier.fillMaxSize()) {
                    ConnectionStatusBanner(isOffline = isOfflineMode, lastValidationTime = lastValidationTimeStr)
                    RolNoDisponibleScreen(
                        onLogout = {
                            scope.launch {
                                try {
                                    authRepo.logout()
                                } finally {
                                    appLockManager.clear()
                                    app.realtimeManager.stop()
                                    isOfflineMode = false
                                    navController.navigate("login") {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                            }
                        }
                    )
                }
            }

            // Clients Routes
            composable("clients") {
                val isAdmin = currentUserRole == UserRole.ADMIN
                val viewModel: ClientsViewModel = viewModel(factory = ClientsViewModelFactory(clientRepo, isAdmin))
                ClientsScreen(
                    viewModel = viewModel,
                    isAdmin = isAdmin,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToDetail = { clientId -> navController.navigate("clients/$clientId") },
                    onNavigateToCreate = { navController.navigate("clients/new") },
                    onNavigate = navigateToTab
                )
            }

            composable(
                route = "clients/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { backStackEntry ->
                val clientId = backStackEntry.arguments?.getString("id") ?: ""
                val canEdit = currentUserRole == UserRole.ADMIN
                val canManageStatus = currentUserRole == UserRole.ADMIN
                val viewModel: ClientDetailViewModel = viewModel(factory = ClientDetailViewModelFactory(clientRepo, clientId))
                ClientDetailScreen(
                    viewModel = viewModel,
                    canEdit = canEdit,
                    canManageStatus = canManageStatus,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToEdit = { id ->
                        if (canEdit) {
                            navController.navigate("clients/$id/edit")
                        }
                    }
                )
            }

            composable("clients/new") {
                val viewModel: ClientFormViewModel = viewModel(factory = ClientFormViewModelFactory(clientRepo, null, canEdit = true))
                ClientFormScreen(
                    viewModel = viewModel,
                    isEditing = false,
                    onNavigateBack = { navController.popBackStack() },
                    onSaveSuccess = { navController.popBackStack() }
                )
            }

            composable(
                route = "clients/{id}/edit",
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { backStackEntry ->
                val clientId = backStackEntry.arguments?.getString("id") ?: ""
                val canEdit = currentUserRole == UserRole.ADMIN
                if (!canEdit) {
                    LaunchedEffect(Unit) {
                        navController.popBackStack()
                    }
                } else {
                    val viewModel: ClientFormViewModel = viewModel(factory = ClientFormViewModelFactory(clientRepo, clientId, canEdit = true))
                    ClientFormScreen(
                        viewModel = viewModel,
                        isEditing = true,
                        onNavigateBack = { navController.popBackStack() },
                        onSaveSuccess = { navController.popBackStack() }
                    )
                }
            }

            // Products / Catalog Routes
            composable("products") {
                val canViewCatalog = currentUserRole == UserRole.ADMIN || currentUserRole == UserRole.VENDEDOR
                val isAdmin = currentUserRole == UserRole.ADMIN
                if (!canViewCatalog) {
                    LaunchedEffect(Unit) {
                        navController.popBackStack()
                    }
                } else {
                    val viewModel: ProductsViewModel = viewModel(factory = ProductsViewModelFactory(productRepo))
                    ProductsScreen(
                        viewModel = viewModel,
                        isAdmin = isAdmin,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToDetail = { productId -> navController.navigate("products/$productId") },
                        onNavigate = navigateToTab
                    )
                }
            }

            composable(
                route = "products/{productId}",
                arguments = listOf(navArgument("productId") { type = NavType.StringType })
            ) { backStackEntry ->
                val productId = backStackEntry.arguments?.getString("productId") ?: ""
                val canViewCatalog = currentUserRole == UserRole.ADMIN || currentUserRole == UserRole.VENDEDOR
                if (!canViewCatalog) {
                    LaunchedEffect(Unit) {
                        navController.popBackStack()
                    }
                } else {
                    val viewModel: ProductDetailViewModel = viewModel(factory = ProductDetailViewModelFactory(productRepo, productId))
                    ProductDetailScreen(
                        viewModel = viewModel,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }

            // New Presale Route
            composable("new_presale") {
                val canCreatePresale = currentUserRole == UserRole.ADMIN || currentUserRole == UserRole.VENDEDOR
                val isAdmin = currentUserRole == UserRole.ADMIN
                if (!canCreatePresale) {
                    LaunchedEffect(Unit) {
                        navController.popBackStack()
                    }
                } else {
                    val viewModel: NewPresaleViewModel = viewModel(
                        factory = NewPresaleViewModelFactory(clientRepo, productRepo, presaleRepo, bonusRuleRepo, isAdmin)
                    )
                    NewPresaleScreen(
                        viewModel = viewModel,
                        isAdmin = isAdmin,
                        canCreateClient = true,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }

            // My Presales / Sales Routes
            composable("my_presales") {
                val canViewSales = currentUserRole == UserRole.ADMIN || currentUserRole == UserRole.VENDEDOR
                val isAdmin = currentUserRole == UserRole.ADMIN
                if (!canViewSales) {
                    LaunchedEffect(Unit) {
                        navController.popBackStack()
                    }
                } else {
                    val viewModel: MyPresalesViewModel = viewModel(factory = MyPresalesViewModelFactory(salesRepo))
                    MyPresalesScreen(
                        viewModel = viewModel,
                        isAdmin = isAdmin,
                        onNavigateBack = { navController.popBackStack() },
                        onNavigateToDetail = { saleId -> navController.navigate("sales/$saleId") },
                        onNavigateToNewPresale = { navController.navigate("new_presale") },
                        onNavigate = navigateToTab
                    )
                }
            }

            composable(
                route = "sales/{id}",
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { backStackEntry ->
                val saleId = backStackEntry.arguments?.getString("id") ?: ""
                val canViewSales = currentUserRole == UserRole.ADMIN || currentUserRole == UserRole.VENDEDOR
                val isAdmin = currentUserRole == UserRole.ADMIN
                if (!canViewSales) {
                    LaunchedEffect(Unit) {
                        navController.popBackStack()
                    }
                } else {
                    val viewModel: PresaleDetailViewModel = viewModel(factory = PresaleDetailViewModelFactory(salesRepo, productRepo, clientRepo, saleId, isAdmin))
                    PresaleDetailScreen(
                        viewModel = viewModel,
                        isAdmin = isAdmin,
                        onNavigateBack = { navController.popBackStack() },
                        onEdit = { navController.navigate("sales/$saleId/edit") },
                        onNavigateToDelivery = { navController.navigate("sales/$saleId/delivery") }
                    )
                }
            }

            // Edit Presale Route
            composable(
                route = "sales/{id}/edit",
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { backStackEntry ->
                val saleId = backStackEntry.arguments?.getString("id") ?: ""
                val canEdit = currentUserRole == UserRole.ADMIN || currentUserRole == UserRole.VENDEDOR
                val isAdmin = currentUserRole == UserRole.ADMIN
                if (!canEdit) {
                    LaunchedEffect(Unit) {
                        navController.popBackStack()
                    }
                } else {
                    val viewModel: NewPresaleViewModel = viewModel(
                        factory = NewPresaleViewModelFactory(
                            clientRepo, productRepo, presaleRepo, bonusRuleRepo, isAdmin,
                            editingSaleId = saleId, salesRepository = salesRepo
                        )
                    )
                    NewPresaleScreen(
                        viewModel = viewModel,
                        isAdmin = isAdmin,
                        canCreateClient = true,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }

            // Delivery Control Route
            composable(
                route = "sales/{id}/delivery",
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { backStackEntry ->
                val saleId = backStackEntry.arguments?.getString("id") ?: ""
                val canViewSales = currentUserRole == UserRole.ADMIN || currentUserRole == UserRole.VENDEDOR
                val isAdmin = currentUserRole == UserRole.ADMIN
                if (!canViewSales) {
                    LaunchedEffect(Unit) {
                        navController.popBackStack()
                    }
                } else {
                    val viewModel: DeliveryControlViewModel = viewModel(
                        factory = DeliveryControlViewModelFactory(salesRepo, productRepo, clientRepo, saleId, isAdmin)
                    )
                    DeliveryControlScreen(
                        viewModel = viewModel,
                        isAdmin = isAdmin,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }
        }

        if (activity != null && (lockState is AppLockState.Locked || lockState is AppLockState.Authenticating || lockState is AppLockState.Error)) {
            val userName = remember { offlineSessionManager.getSession()?.name }
            AppUnlockScreen(
                activity = activity,
                biometricAuthManager = biometricAuthManager,
                appLockManager = appLockManager,
                userName = userName,
                onLogout = {
                    authRepo.clearLocalSession()
                    appLockManager.clear()
                    navController.navigate("login") {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
    }
}
