package eti.lucasgomes.makalu.features.orders.list

import eti.lucasgomes.makalu.components.dsl.UiText
import eti.lucasgomes.makalu.features.orders.orderSimpleResponse
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OrdersUiStateTest {

    @Test
    fun `is empty when loaded without orders`() {
        assertTrue(OrdersUiState(isLoaded = true).isEmpty)
    }

    @Test
    fun `is not empty before the orders are loaded`() {
        assertFalse(OrdersUiState().isEmpty)
    }

    @Test
    fun `is not empty when a load failed`() {
        assertFalse(OrdersUiState(generalError = UiText.PlainText("x")).isEmpty)
    }

    @Test
    fun `is not empty while loading`() {
        assertFalse(OrdersUiState(isLoaded = true, isLoading = true).isEmpty)
    }

    @Test
    fun `is not empty when there are orders`() {
        val orders = listOf(orderSimpleResponse().toUiItem())

        assertFalse(OrdersUiState(isLoaded = true, orders = orders).isEmpty)
    }

    @Test
    fun `load failed when nothing was loaded and no request is running`() {
        assertTrue(OrdersUiState().isLoadFailed)
    }

    @Test
    fun `load did not fail while loading or refreshing`() {
        assertFalse(OrdersUiState(isLoading = true).isLoadFailed)
        assertFalse(OrdersUiState(isRefreshing = true).isLoadFailed)
    }

    @Test
    fun `load did not fail once orders were loaded`() {
        assertFalse(OrdersUiState(isLoaded = true).isLoadFailed)
    }
}
