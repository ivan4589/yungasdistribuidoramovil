package com.example.yungasdistribuidora.domain.model

import com.example.yungasdistribuidora.util.roundToTwoDecimals

enum class SaleModality(val displayName: String) {
    POR_COBRAR("Por Cobrar"),
    CONTADO("Contado"),
    CREDITO("Crédito")
}

data class PresaleItem(
    val product: Product,
    val quantity: Int,
    val unitPrice: Double,
    val isManualPrice: Boolean = false
) {
    val subtotal: Double
        get() = (quantity * unitPrice).roundToTwoDecimals()
}

data class PresaleDraft(
    val client: Client? = null,
    val items: List<PresaleItem> = emptyList(),
    val modality: SaleModality = SaleModality.POR_COBRAR,
    val observations: String = ""
)
