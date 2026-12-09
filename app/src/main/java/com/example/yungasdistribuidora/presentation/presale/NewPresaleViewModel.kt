package com.example.yungasdistribuidora.presentation.presale

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yungasdistribuidora.data.local.bonus.BonusRuleEntity
import com.example.yungasdistribuidora.data.remote.dto.BonusAllocationRequestDto
import com.example.yungasdistribuidora.data.remote.dto.CreateSaleRequestDto
import com.example.yungasdistribuidora.data.remote.dto.SaleResponseDto
import com.example.yungasdistribuidora.data.remote.dto.client.CreateClientRequest
import com.example.yungasdistribuidora.data.remote.dto.forUpdate
import com.example.yungasdistribuidora.domain.model.*
import com.example.yungasdistribuidora.domain.repository.BonusRuleRepository
import com.example.yungasdistribuidora.domain.repository.ClientRepository
import com.example.yungasdistribuidora.domain.repository.PresaleRepository
import com.example.yungasdistribuidora.domain.repository.ProductRepository
import com.example.yungasdistribuidora.domain.repository.SalesRepository
import com.example.yungasdistribuidora.domain.usecase.CalculateBonusUseCase
import com.example.yungasdistribuidora.domain.usecase.CalculateProductPriceUseCase
import com.example.yungasdistribuidora.domain.usecase.RegisterPresaleUseCase
import com.example.yungasdistribuidora.util.ErrorMapper
import com.example.yungasdistribuidora.util.roundToTwoDecimals
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*

data class PriceConflictState(
    val product: Product,
    val existingQty: Int,
    val existingPrice: Double,
    val newQty: Int,
    val newPrice: Double
)

class NewPresaleViewModel(
    private val clientRepository: ClientRepository,
    private val productRepository: ProductRepository,
    private val presaleRepository: PresaleRepository,
    private val bonusRuleRepository: BonusRuleRepository,
    val isAdmin: Boolean = false,
    private val calculateProductPriceUseCase: CalculateProductPriceUseCase = CalculateProductPriceUseCase(),
    private val calculateBonusUseCase: CalculateBonusUseCase = CalculateBonusUseCase(),
    private val registerPresaleUseCase: RegisterPresaleUseCase = RegisterPresaleUseCase(),
    private val editingSaleId: String? = null,
    private val salesRepository: SalesRepository? = null
) : ViewModel() {

    private val _draft = MutableStateFlow(PresaleDraft())
    val draft = _draft.asStateFlow()

    private val _clients = MutableStateFlow<List<Client>>(emptyList())
    val clients = _clients.asStateFlow()

    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products = _products.asStateFlow()

    private val _locations = MutableStateFlow<List<Location>>(emptyList())
    val locations = _locations.asStateFlow()

    private val _bonusRules = MutableStateFlow<List<BonusRuleEntity>>(emptyList())
    val bonusRules = _bonusRules.asStateFlow()

    val earnedBonuses: StateFlow<Map<String, Int>> = combine(_bonusRules, _draft) { rules, draft ->
        calculateBonusUseCase.calculate(rules, draft.items)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val _allocatedBonuses = MutableStateFlow<Map<String, Int>>(emptyMap())
    val allocatedBonuses = _allocatedBonuses.asStateFlow()

    private val _clientSearchQuery = MutableStateFlow("")
    val clientSearchQuery = _clientSearchQuery.asStateFlow()

    private val _productSearchQuery = MutableStateFlow("")
    val productSearchQuery = _productSearchQuery.asStateFlow()

    var selectedProductForAdd = MutableStateFlow<Product?>(null)
    var addQuantityInput = MutableStateFlow("1")
    var addPriceInput = MutableStateFlow("")

    var discountInput = MutableStateFlow("0")
    var paymentMethodInput = MutableStateFlow("CASH")
    var paymentReferenceInput = MutableStateFlow("")
    var dueDateInput = MutableStateFlow("")

    private val _isClientFormOpen = MutableStateFlow(false)
    val isClientFormOpen = _isClientFormOpen.asStateFlow()

    private val _isConfirmDialogVisible = MutableStateFlow(false)
    val isConfirmDialogVisible = _isConfirmDialogVisible.asStateFlow()

    private val _priceConflictState = MutableStateFlow<PriceConflictState?>(null)
    val priceConflictState = _priceConflictState.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting = _isSubmitting.asStateFlow()

    private val _registeredSale = MutableStateFlow<SaleResponseDto?>(null)
    val registeredSale = _registeredSale.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    private var idempotencyKey: String = UUID.randomUUID().toString()
    val isEditing: Boolean get() = editingSaleId != null
    private var originalSale: SaleResponseDto? = null
    private var lastSubmittedRequest: CreateSaleRequestDto? = null

    val filteredClients = combine(_clients, _clientSearchQuery) { list, query ->
        if (query.isBlank()) emptyList()
        else {
            val q = query.lowercase().trim()
            list.filter { client ->
                client.fullName.lowercase().contains(q) ||
                (client.alias?.lowercase()?.contains(q) == true) ||
                (client.phone?.contains(q) == true)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredProducts = combine(_products, _productSearchQuery) { list, query ->
        if (query.isBlank()) emptyList()
        else {
            val q = query.lowercase().trim()
            val inStockList = list.filter { it.availableStock > 0.0 }
            inStockList.filter { prod ->
                prod.name.lowercase().contains(q) ||
                prod.code.lowercase().contains(q) ||
                (prod.description?.lowercase()?.contains(q) == true) ||
                prod.unit.lowercase().contains(q) ||
                (prod.weight?.lowercase()?.contains(q) == true) ||
                (prod.categoryName?.lowercase()?.contains(q) == true) ||
                (prod.subCategoryName?.lowercase()?.contains(q) == true)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subtotal: StateFlow<Double> = _draft.map { d ->
        d.items.sumOf { it.subtotal }.roundToTwoDecimals()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val totalAmount: StateFlow<Double> = combine(
        subtotal,
        discountInput
    ) { sub, disc ->
        val discountVal = disc.toDoubleOrNull() ?: 0.0
        maxOf(sub - discountVal, 0.0).roundToTwoDecimals()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val totalUnitsCount: StateFlow<Int> = _draft.map { d ->
        d.items.sumOf { it.quantity }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    init {
        loadInitialData()
        if (isEditing) loadForEditing()
    }

    private fun loadForEditing() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val sale = requireNotNull(salesRepository).getSaleById(requireNotNull(editingSaleId)).getOrThrow()
                require(sale.status == "PENDING") { "Solo se pueden editar preventas pendientes" }
                productRepository.refreshCatalog().getOrThrow()
                val client = clientRepository.getClientById(sale.clientId).getOrThrow()
                val items = sale.details.orEmpty().map { detail ->
                    val product = productRepository.getProductById(detail.productId).getOrThrow()
                        ?: error("No se pudo cargar ${detail.productName ?: detail.productId}")
                    val autoPrice = calculateProductPriceUseCase(product, client.type.name, detail.quantity.toDouble())
                    val isManual = detail.manualPrice || (autoPrice > 0.0 && detail.unitPrice != autoPrice)
                    PresaleItem(product, detail.quantity, detail.unitPrice, isManualPrice = isManual)
                }
                originalSale = sale
                _draft.value = PresaleDraft(client, items,
                    if (sale.saleType == "CREDIT") SaleModality.CREDITO else SaleModality.POR_COBRAR,
                    sale.observations.orEmpty())
                discountInput.value = sale.discount.toString()
                dueDateInput.value = sale.dueDate?.take(10).orEmpty()
                _allocatedBonuses.value = sale.bonuses.orEmpty().associate { it.productId to it.quantity }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "No se pudo cargar la preventa para editar"
            } finally { _isLoading.value = false }
        }
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            _isLoading.value = true
            launch {
                clientRepository.getClients(includeInactive = false, locationId = null, type = null)
                    .catch { error -> _errorMessage.value = ErrorMapper.mapException(error) }.collect {
                    _clients.value = it
                }
            }
            launch {
                productRepository.getProducts(null, null)
                    .catch { error -> _errorMessage.value = ErrorMapper.mapException(error) }.collect {
                    _products.value = it
                }
            }
            launch {
                clientRepository.getLocations().onSuccess {
                    _locations.value = it
                }
            }
            launch {
                bonusRuleRepository.getBonusRules().onSuccess {
                    _bonusRules.value = it
                }
            }
            if (!isEditing) _isLoading.value = false
        }
    }

    fun setClientSearchQuery(query: String) {
        _clientSearchQuery.value = query
    }

    fun setProductSearchQuery(query: String) {
        _productSearchQuery.value = query
    }

    fun calculatePrice(product: Product, quantity: Double = 1.0): Double {
        return calculateProductPriceUseCase(product, _draft.value.client?.type?.name, quantity)
    }

    fun selectClient(client: Client?) {
        val currentDraft = _draft.value
        val updatedItems = currentDraft.items.map { item ->
            if (item.isManualPrice) {
                item
            } else {
                val newPrice = calculateProductPriceUseCase(item.product, client?.type?.name, item.quantity.toDouble())
                item.copy(unitPrice = newPrice)
            }
        }
        _draft.value = currentDraft.copy(client = client, items = updatedItems)
    }

    fun setModality(modality: SaleModality) {
        _draft.value = _draft.value.copy(modality = modality)
    }

    fun setObservations(obs: String) {
        _draft.value = _draft.value.copy(observations = obs)
    }

    fun selectProductForAdd(product: Product?) {
        selectedProductForAdd.value = product
        if (product != null) {
            val clientType = _draft.value.client?.type?.name
            val qty = addQuantityInput.value.toIntOrNull() ?: 1
            val calculatedPrice = calculateProductPriceUseCase(product, clientType, qty.toDouble())
            addPriceInput.value = calculatedPrice.toString()
        } else {
            addPriceInput.value = ""
        }
    }

    fun updateAddQuantity(qtyStr: String) {
        addQuantityInput.value = qtyStr
        val prod = selectedProductForAdd.value
        if (prod != null) {
            val clientType = _draft.value.client?.type?.name
            val qty = qtyStr.toIntOrNull() ?: 1
            val calculatedPrice = calculateProductPriceUseCase(prod, clientType, qty.toDouble())
            addPriceInput.value = calculatedPrice.toString()
        }
    }

    fun addSelectedProductToPresale() {
        val prod = selectedProductForAdd.value ?: return
        val qty = addQuantityInput.value.toIntOrNull() ?: 1
        if (qty < 1) return

        val autoPrice = calculateProductPriceUseCase(prod, _draft.value.client?.type?.name, qty.toDouble())
        val inputPrice = addPriceInput.value.toDoubleOrNull()
        val isManual = isAdmin && inputPrice != null && inputPrice != autoPrice && inputPrice >= 0.0
        val finalPrice = if (isManual && inputPrice != null) inputPrice.roundToTwoDecimals() else autoPrice

        val currentDraft = _draft.value
        val existingItem = currentDraft.items.find { it.product.id == prod.id }

        if (existingItem != null) {
            val accumulatedQty = existingItem.quantity + qty
            if (existingItem.isManualPrice && isManual && existingItem.unitPrice != finalPrice) {
                _priceConflictState.value = PriceConflictState(prod, existingItem.quantity, existingItem.unitPrice, qty, finalPrice)
                return
            }
            val newItems = currentDraft.items.map { item ->
                if (item.product.id == prod.id) {
                    val manual = item.isManualPrice || isManual
                    val updatedPrice = if (manual) {
                        if (isManual && inputPrice != null) inputPrice.roundToTwoDecimals() else item.unitPrice
                    } else {
                        calculateProductPriceUseCase(prod, currentDraft.client?.type?.name, accumulatedQty.toDouble())
                    }
                    item.copy(quantity = accumulatedQty, unitPrice = updatedPrice, isManualPrice = manual)
                } else item
            }
            _draft.value = currentDraft.copy(items = newItems)
        } else {
            val newItems = currentDraft.items + PresaleItem(prod, qty, finalPrice, isManualPrice = isManual)
            _draft.value = currentDraft.copy(items = newItems)
        }

        selectedProductForAdd.value = null
        addQuantityInput.value = "1"
        addPriceInput.value = ""
        _productSearchQuery.value = ""
    }

    fun resolvePriceConflict(chosenPrice: Double) {
        val conflict = _priceConflictState.value ?: return
        val currentDraft = _draft.value
        val accumulatedQty = conflict.existingQty + conflict.newQty
        val newItems = currentDraft.items.map { item ->
            if (item.product.id == conflict.product.id) {
                item.copy(quantity = accumulatedQty, unitPrice = chosenPrice.roundToTwoDecimals(), isManualPrice = true)
            } else item
        }
        _draft.value = currentDraft.copy(items = newItems)
        _priceConflictState.value = null
        selectedProductForAdd.value = null
        addQuantityInput.value = "1"
        addPriceInput.value = ""
        _productSearchQuery.value = ""
    }

    fun dismissPriceConflict() {
        _priceConflictState.value = null
    }

    fun updateItemDetails(productId: String, quantity: Int, unitPrice: Double) {
        if (quantity <= 0) {
            removeItem(productId)
            return
        }
        val currentDraft = _draft.value
        val newItems = currentDraft.items.map { item ->
            if (item.product.id == productId) {
                val autoPrice = calculateProductPriceUseCase(item.product, currentDraft.client?.type?.name, quantity.toDouble())
                val isManualEdit = isAdmin && unitPrice != autoPrice && unitPrice >= 0.0
                val manual = item.isManualPrice || isManualEdit
                val finalPrice = if (isManualEdit) unitPrice.roundToTwoDecimals()
                else if (manual) item.unitPrice
                else if (autoPrice > 0.0) autoPrice
                else item.unitPrice
                item.copy(quantity = quantity.coerceAtLeast(1), unitPrice = finalPrice, isManualPrice = manual)
            } else item
        }
        _draft.value = currentDraft.copy(items = newItems)
    }

    fun removeItem(productId: String) {
        val currentDraft = _draft.value
        val newItems = currentDraft.items.filter { it.product.id != productId }
        _draft.value = currentDraft.copy(items = newItems)
    }

    fun updateBonusAllocation(productId: String, quantity: Int) {
        val current = _allocatedBonuses.value.toMutableMap()
        if (quantity <= 0) {
            current.remove(productId)
        } else {
            current[productId] = quantity
        }
        _allocatedBonuses.value = current
    }

    fun openClientForm() {
        _isClientFormOpen.value = true
    }

    fun closeClientForm() {
        _isClientFormOpen.value = false
    }

    fun showConfirmDialog() {
        if (selectedProductForAdd.value != null) {
            _errorMessage.value = "Tiene un producto seleccionado en la tarjeta temporal sin agregar. Agregue el producto o cancele la selección antes de registrar."
            return
        }
        _isConfirmDialogVisible.value = true
    }

    fun hideConfirmDialog() {
        _isConfirmDialogVisible.value = false
    }

    fun createNewClient(
        fullName: String,
        alias: String?,
        type: ClientType,
        locationId: String,
        phone: String?,
        whatsappConsent: Boolean,
        additionalInfo: String?,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val request = CreateClientRequest(
                fullName = fullName,
                alias = alias,
                type = type.name,
                locationId = locationId,
                phone = phone,
                whatsappConsent = whatsappConsent,
                additionalInfo = additionalInfo
            )
            clientRepository.createClient(request).onSuccess { createdClient ->
                selectClient(createdClient)
                _isClientFormOpen.value = false
                onSuccess()
            }.onFailure {
                _errorMessage.value = it.message ?: "Error al registrar el cliente"
            }
        }
    }

    fun registerSale() {
        if (_isSubmitting.value || _isLoading.value) return
        if (isEditing && originalSale == null) {
            _errorMessage.value = "La preventa no está disponible para editar"
            return
        }
        discountInput.value = "0"

        val allocatedList = _allocatedBonuses.value.map { (prodId, qty) -> BonusAllocationRequestDto(prodId, qty) }
        val productSubCategoryMap = _products.value.associate { it.id to (it.subCategoryId ?: "") }

        val validationResult = registerPresaleUseCase.validateAndBuildRequest(
            draft = _draft.value,
            isAdmin = isAdmin,
            discountInput = 0.0,
            paymentMethod = paymentMethodInput.value,
            paymentReference = paymentReferenceInput.value,
            dueDateStr = dueDateInput.value,
            allocatedBonuses = allocatedList,
            earnedBonusesMap = calculateBonusUseCase.calculate(_bonusRules.value, _draft.value.items),
            productSubCategoryMap = productSubCategoryMap,
            reservedQuantities = originalSale?.details.orEmpty().associate { it.productId to it.quantity },
            existingDiscount = originalSale?.discount,
            existingDueDate = originalSale?.takeIf { it.saleType == "CREDIT" }?.dueDate
        )

        if (validationResult.isFailure) {
            _errorMessage.value = validationResult.exceptionOrNull()?.message ?: "Error de validación"
            _isConfirmDialogVisible.value = false
            return
        }

        val requestDto = validationResult.getOrThrow()
        if (lastSubmittedRequest != null && lastSubmittedRequest != requestDto) idempotencyKey = UUID.randomUUID().toString()
        lastSubmittedRequest = requestDto

        viewModelScope.launch {
            _isSubmitting.value = true
            _isConfirmDialogVisible.value = false
            _errorMessage.value = null

            val result = if (isEditing) {
                requireNotNull(salesRepository).updateSale(idempotencyKey, requireNotNull(editingSaleId), requestDto.forUpdate())
            } else presaleRepository.registerSale(idempotencyKey, requestDto)
            result.onSuccess { saleResponse ->
                _registeredSale.value = saleResponse
                _draft.value = PresaleDraft()
                _allocatedBonuses.value = emptyMap()
                discountInput.value = "0"
                idempotencyKey = UUID.randomUUID().toString()
                productRepository.refreshCatalog()
            }.onFailure {
                _errorMessage.value = it.message ?: "Error al registrar la preventa"
            }
            _isSubmitting.value = false
        }
    }

    fun resetRegisteredSale() {
        _registeredSale.value = null
    }

    fun clearError() {
        _errorMessage.value = null
    }
}
