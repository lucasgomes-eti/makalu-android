package eti.lucasgomes.features.cart.ui

import eti.lucasgomes.makalu.components.ItemConfigurationUiState
import eti.lucasgomes.makalu.components.dsl.UiText
import eti.lucasgomes.makalu.shared.mapImageUrl
import java.math.BigDecimal

internal sealed interface CartUiState {
    data object Loading : CartUiState
    data class Error(val generalError: UiText = UiText.Empty) : CartUiState
    data object Empty : CartUiState
    data class Data(
        val items: List<CartItemUiState> = emptyList(),
        val address: UiText = UiText.Empty,
        val deliveryFee: BigDecimal = BigDecimal.ZERO,
        val totalPrice: BigDecimal = BigDecimal.ZERO,
        val isMakingOrder: Boolean = false,
        val generalError: UiText = UiText.Empty
    ) : CartUiState {
        val isRemovingAnyItem: Boolean
            get() = items.any { it.isRemoving }

        val isBusy: Boolean
            get() = isMakingOrder || isRemovingAnyItem

        fun canRemove(cartItemId: Long): Boolean =
            !isMakingOrder && items.none { it.id == cartItemId && it.isRemoving }
    }
}

internal data class CartItemUiState(
    val id: Long,
    private val imageId: Long?,
    val name: String,
    val price: BigDecimal,
    val notes: String?,
    val isRemoving: Boolean = false,
    val configurations: List<ItemConfigurationUiState>
) {
    val imageUrl: String?
        get() = mapImageUrl(imageId)
}
