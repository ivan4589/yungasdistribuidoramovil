package com.example.yungasdistribuidora.domain.usecase

import com.example.yungasdistribuidora.domain.model.Product
import com.example.yungasdistribuidora.util.roundToTwoDecimals

class CalculateProductPriceUseCase {
    operator fun invoke(product: Product, clientType: String?, quantity: Double = 1.0): Double {
        val type = clientType?.uppercase()?.trim() ?: "NORMAL"
        val minQty = product.minQuantityWholesale
        val priceMayorista = product.priceMayorista
        val rawPrice = when (type) {
            "CAMINO" -> product.priceCamino
            "ESPECIAL" -> product.priceEspecial
            else -> {
                val hasWholesaleConfig = priceMayorista != null && minQty != null && minQty > 0
                if (hasWholesaleConfig && quantity >= minQty) {
                    priceMayorista
                } else {
                    product.priceNormal
                }
            }
        }
        return rawPrice.roundToTwoDecimals()
    }
}
