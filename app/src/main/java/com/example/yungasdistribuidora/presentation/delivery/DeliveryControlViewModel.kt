package com.example.yungasdistribuidora.presentation.delivery

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yungasdistribuidora.data.remote.dto.*
import com.example.yungasdistribuidora.domain.model.Product
import com.example.yungasdistribuidora.domain.repository.ClientRepository
import com.example.yungasdistribuidora.domain.repository.ProductRepository
import com.example.yungasdistribuidora.domain.repository.SalesRepository
import com.example.yungasdistribuidora.domain.usecase.CalculateProductPriceUseCase
import com.example.yungasdistribuidora.util.roundToTwoDecimals
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import java.util.*

data class DeliveryEditLine(
    val productId: String,
    val code: String = "",
    val name: String,
    val ordered: Int,
    val delivered: Int,
    val unitPrice: Double,
    val isNew: Boolean = false
)

class DeliveryControlViewModel(
    private val salesRepository: SalesRepository,
    private val productRepository: ProductRepository?,
    private val clientRepository: ClientRepository,
    val saleId: String,
    val isAdmin: Boolean,
    private val calculateProductPriceUseCase: CalculateProductPriceUseCase = CalculateProductPriceUseCase()
) : ViewModel() {

    private val _sale = MutableStateFlow<SaleResponseDto?>(null)
    val sale = _sale.asStateFlow()

    private val _delivery = MutableStateFlow<DeliveryResponseDto?>(null)
    val delivery = _delivery.asStateFlow()

    private val _clientType = MutableStateFlow<String?>(null)
    val clientType = _clientType.asStateFlow()

    private val _catalogProducts = MutableStateFlow<List<Product>>(emptyList())
    val catalogProducts = _catalogProducts.asStateFlow()

    private val _editDraftLines = MutableStateFlow<List<DeliveryEditLine>>(emptyList())
    val editDraftLines = _editDraftLines.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage = _successMessage.asStateFlow()

    private var idempotencyKey: String = UUID.randomUUID().toString()
    private var lastEventRequest: DeliveryEventRequestDto? = null
    private var eventKey: String = UUID.randomUUID().toString()

    init {
        observeCatalog()
        loadData()
    }

    private fun runOperation(block: suspend () -> Unit) {
        if (_isLoading.value) return
        _isLoading.value = true
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Error en control de entregas"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun loadData() = runOperation {
        loadSaleInternal()
        loadDeliveryInternal()
    }

    private suspend fun loadSaleInternal() {
        salesRepository.getSaleById(saleId).onSuccess { s ->
            _sale.value = s
            clientRepository.getClientById(s.clientId).onSuccess { client ->
                _clientType.value = client.type.name
            }
        }.onFailure { err ->
            _errorMessage.value = err.message ?: "Error al cargar preventa"
        }
    }

    private suspend fun loadDeliveryInternal() {
        salesRepository.getDeliveryDetails(saleId).onSuccess { d ->
            _delivery.value = d
        }.onFailure { err ->
            _errorMessage.value = err.message ?: "No se pudo actualizar el reparto"
        }
    }

    private fun observeCatalog() {
        val repository = productRepository ?: return
        viewModelScope.launch {
            repository.getProducts(null, null)
                .catch { e -> _errorMessage.value = e.message ?: "Error al cargar catálogo" }
                .collect { list -> _catalogProducts.value = list.filter { it.isActive } }
        }
    }

    fun startDelivery() {
        if (_isLoading.value) return
        runOperation {
            salesRepository.startDelivery(idempotencyKey, saleId).onSuccess { d ->
                _delivery.value = d
                _successMessage.value = "Reparto iniciado correctamente"
                idempotencyKey = UUID.randomUUID().toString()
                loadSaleInternal()
            }.onFailure { err ->
                _errorMessage.value = err.message ?: "Error al iniciar reparto"
            }
        }
    }

    fun recordDeliveryEvent(productId: String, kind: String, quantity: Int, expectedRevision: Int, onComplete: () -> Unit = {}) {
        if (_isLoading.value) return
        val current = _delivery.value
        val product = current?.products?.find { it.productId == productId }
        if (productId.isBlank() || product == null || current == null || current.revision == null || current.revision != expectedRevision) {
            _errorMessage.value = "Actualiza el reparto antes de registrar la operación"
            return
        }
        val maximum = when (kind) {
            "DELIVER" -> product.quantityPending
            "RETURN" -> product.quantityDelivered
            else -> 0
        }
        if (quantity <= 0 || quantity > maximum) {
            _errorMessage.value = "Cantidad inválida. Máximo permitido: $maximum"
            return
        }
        runOperation {
            val req = DeliveryEventRequestDto(
                productId = productId,
                kind = kind,
                quantity = quantity,
                expectedRevision = expectedRevision
            )
            if (lastEventRequest != req) {
                eventKey = UUID.randomUUID().toString()
                lastEventRequest = req
            }
            salesRepository.recordDeliveryEvent(eventKey, saleId, req).onSuccess { d ->
                _delivery.value = d
                _successMessage.value = if (kind == "DELIVER") "Entrega registrada" else "Devolución registrada"
                onComplete()
                lastEventRequest = null
                loadSaleInternal()
            }.onFailure { err ->
                if (err.message?.contains("409") == true) {
                    _errorMessage.value = "Conflicto de revisión (409): Otro dispositivo modificó las entregas. Se actualizaron los datos."
                    loadDeliveryInternal()
                    loadSaleInternal()
                } else {
                    _errorMessage.value = err.message ?: "Error al registrar evento de entrega"
                }
            }
        }
    }

    fun deliverAllPending(productId: String, pendingQty: Int, expectedRevision: Int) {
        if (pendingQty <= 0) return
        recordDeliveryEvent(productId, "DELIVER", pendingQty, expectedRevision)
    }

    fun initEditDraft(products: List<DeliveryProductDto>, saleDetailsMap: Map<String, Double>) {
        val lines = products.map { p ->
            val pId = p.productId ?: ""
            val price = (p.unitPrice ?: saleDetailsMap[pId] ?: 0.0).roundToTwoDecimals()
            val catProd = _catalogProducts.value.find { it.id == pId }
            DeliveryEditLine(
                productId = pId,
                code = catProd?.code.orEmpty(),
                name = p.name ?: pId,
                ordered = p.ordered ?: 0,
                delivered = p.delivered ?: 0,
                unitPrice = price,
                isNew = false
            )
        }
        _editDraftLines.value = lines
    }

    fun updateDraftItem(productId: String, ordered: Int, unitPrice: Double) {
        val current = _editDraftLines.value.toMutableList()
        val index = current.indexOfFirst { it.productId == productId }
        if (index >= 0) {
            val item = current[index]
            val catProd = _catalogProducts.value.find { it.id == productId }
            val finalPrice = if (isAdmin) unitPrice.roundToTwoDecimals()
            else if (catProd != null) calculateProductPriceUseCase(catProd, _clientType.value, ordered.toDouble())
            else item.unitPrice
            current[index] = item.copy(ordered = ordered, unitPrice = finalPrice)
            _editDraftLines.value = current
        }
    }

    fun addProductToDraft(product: Product, ordered: Int, unitPrice: Double) {
        val current = _editDraftLines.value.toMutableList()
        val index = current.indexOfFirst { it.productId == product.id }
        val calculatedPrice = calculateProductPriceUseCase(product, _clientType.value, ordered.toDouble())
        val finalPrice = if (isAdmin && unitPrice > 0.0) unitPrice.roundToTwoDecimals() else calculatedPrice

        if (index >= 0) {
            val existing = current[index]
            val newOrdered = existing.ordered + ordered
            val updatedPrice = if (isAdmin && unitPrice > 0.0) unitPrice.roundToTwoDecimals()
            else calculateProductPriceUseCase(product, _clientType.value, newOrdered.toDouble())
            current[index] = existing.copy(ordered = newOrdered, unitPrice = updatedPrice)
        } else {
            current.add(
                DeliveryEditLine(
                    productId = product.id,
                    code = product.code,
                    name = product.name,
                    ordered = ordered,
                    delivered = 0,
                    unitPrice = finalPrice,
                    isNew = true
                )
            )
        }
        _editDraftLines.value = current
    }

    fun removeDraftItem(productId: String) {
        val current = _editDraftLines.value.toMutableList()
        current.removeAll { it.productId == productId }
        _editDraftLines.value = current
    }

    fun saveEditDraft(
        originalProducts: List<DeliveryProductDto>,
        originalPrices: Map<String, Double>,
        initialRevision: Int,
        onComplete: () -> Unit
    ) {
        if (_isLoading.value) return
        val draftLines = _editDraftLines.value
        if (draftLines.isEmpty()) {
            _errorMessage.value = "El reparto no puede quedarse sin productos."
            return
        }

        runOperation {
            var currentRevision = initialRevision
            var success = true
            var appliedChanges = 0

            val originalById = originalProducts.associateBy { it.productId }
            for (line in draftLines) {
                val original = originalById[line.productId]
                if (line.productId.isBlank() || line.ordered <= 0 ||
                    !line.unitPrice.isFinite() || line.unitPrice <= 0.0) {
                    _errorMessage.value = "Cantidad o precio inválido para ${line.name}"
                    success = false
                    break
                }
                val originalPrice = originalPrices[line.productId]
                val priceChanged = originalPrice != null && line.unitPrice != originalPrice
                val quantityChanged = original == null || line.ordered != (original.ordered ?: 0)
                if (!quantityChanged && !priceChanged) continue
                val priceToSend = if (isAdmin && (original == null || priceChanged)) line.unitPrice else null

                val req = UpdateDeliveryQuantityRequestDto(
                    productId = line.productId,
                    quantity = line.ordered,
                    expectedRevision = currentRevision,
                    unitPrice = priceToSend
                )
                val result = salesRepository.updateDeliveryQuantity(idempotencyKey, saleId, req)
                if (result.isSuccess) {
                    val deliveryDto = result.getOrNull()
                    if (deliveryDto?.revision != null) {
                        currentRevision = deliveryDto.revision
                    }
                    _delivery.value = deliveryDto
                    appliedChanges++
                } else {
                    val err = result.exceptionOrNull()
                    _errorMessage.value = err?.message ?: "Error al actualizar producto ${line.name}"
                    success = false
                    if (err?.message?.contains("409") == true) {
                        _errorMessage.value = "Conflicto de revisión (409): La entrega cambió en el servidor. Revisa los cambios."
                        loadDeliveryInternal()
                        loadSaleInternal()
                    }
                    break
                }
                idempotencyKey = UUID.randomUUID().toString()
            }

            if (success) {
                val draftIds = draftLines.map { it.productId }.toSet()
                for (orig in originalProducts) {
                    val pId = orig.productId ?: ""
                    if (!draftIds.contains(pId) && (orig.delivered ?: 0) == 0) {
                        val req = UpdateDeliveryQuantityRequestDto(
                            productId = pId,
                            quantity = 0,
                            expectedRevision = currentRevision,
                            unitPrice = null
                        )
                        val result = salesRepository.updateDeliveryQuantity(idempotencyKey, saleId, req)
                        if (result.isSuccess) {
                            val deliveryDto = result.getOrNull()
                            if (deliveryDto?.revision != null) {
                                currentRevision = deliveryDto.revision
                            }
                            _delivery.value = deliveryDto
                            appliedChanges++
                        } else {
                            val err = result.exceptionOrNull()
                            _errorMessage.value = err?.message ?: "Error al retirar producto de la entrega"
                            success = false
                            break
                        }
                        idempotencyKey = UUID.randomUUID().toString()
                    }
                }
            }

            if (success) {
                _successMessage.value = "Pedido y entregas actualizados correctamente"
                loadSaleInternal()
                loadDeliveryInternal()
                onComplete()
            }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun clearSuccess() {
        _successMessage.value = null
    }
}
