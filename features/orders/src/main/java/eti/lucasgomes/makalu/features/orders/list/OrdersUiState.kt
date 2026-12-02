package eti.lucasgomes.makalu.features.orders.list

import eti.lucasgomes.makalu.components.dsl.UiText
import eti.lucasgomes.makalu.features.orders.components.OrderCardUiState
import kotlin.time.Instant

internal data class OrdersUiState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoaded: Boolean = false,
    val generalError: UiText = UiText.Empty,
    val orders: List<Item> = emptyList()
) {
    val isEmpty: Boolean
        get() = isLoaded && orders.isEmpty() && !isLoading

    val isLoadFailed: Boolean
        get() = !isLoaded && !isLoading && !isRefreshing

    data class Item(
        val id: Long,
        val card: OrderCardUiState,
        val createdAt: Instant,
        val updatedAt: Instant
    )
}
