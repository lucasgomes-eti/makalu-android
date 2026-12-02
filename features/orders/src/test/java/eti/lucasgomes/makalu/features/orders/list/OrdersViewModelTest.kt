package eti.lucasgomes.makalu.features.orders.list

import eti.lucasgomes.makalu.components.dsl.UiText
import eti.lucasgomes.makalu.features.orders.OrdersClient
import eti.lucasgomes.makalu.features.orders.orderSimpleResponse
import eti.lucasgomes.makalu.features.orders.tracking.OrderTrackingRepository
import eti.lucasgomes.makalu.shared.model.OrderSimpleResponse
import eti.lucasgomes.makalu.shared.model.OrderStatus
import eti.lucasgomes.makalu.shared.navigation.Destination
import eti.lucasgomes.makalu.shared.navigation.Navigator
import eti.lucasgomes.makalu.shared.network.MakaluError
import eti.lucasgomes.makalu.shared.network.Resource
import eti.lucasgomes.makalu.testing.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class OrdersViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val ordersClient = mockk<OrdersClient>()
    private val navigator = mockk<Navigator>(relaxed = true)
    private val error = MakaluError(404, "Not found", "MK-404")

    private fun givenOrders(result: Resource<List<OrderSimpleResponse>>) {
        coEvery { ordersClient.getOrders() } returns result
    }

    private val statuses = MutableStateFlow<Map<Long, OrderStatus>>(emptyMap())
    private val orderTracking = object : OrderTrackingRepository {
        override val statuses = this@OrdersViewModelTest.statuses
    }

    private fun createViewModel() = OrdersViewModel(ordersClient, navigator, orderTracking)

    @Test
    fun `a change reported by the tracking service reloads the list`() = runTest {
        coEvery { ordersClient.getOrders() } returns Resource.Success(emptyList())
        createViewModel()

        statuses.value = mapOf(1L to OrderStatus.ACCEPTED)

        coVerify(exactly = 2) { ordersClient.getOrders() }
    }

    @Test
    fun `init fetches the orders once`() = runTest {
        givenOrders(Resource.Success(emptyList()))

        createViewModel()

        coVerify(exactly = 1) { ordersClient.getOrders() }
    }

    @Test
    fun `initial fetch shows loading while the request is in flight`() = runTest {
        val gate = CompletableDeferred<Unit>()
        coEvery { ordersClient.getOrders() } coAnswers {
            gate.await()
            Resource.Success(emptyList())
        }

        val viewModel = createViewModel()

        assertTrue(viewModel.uiState.value.isLoading)
        assertEquals(UiText.Empty, viewModel.uiState.value.generalError)

        gate.complete(Unit)

        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `initial fetch success fills the orders and stops loading`() = runTest {
        val responses = listOf(orderSimpleResponse(id = 1), orderSimpleResponse(id = 2))
        givenOrders(Resource.Success(responses))

        val state = createViewModel().uiState.value

        assertEquals(responses.toUiItems(), state.orders)
        assertFalse(state.isLoading)
        assertEquals(UiText.Empty, state.generalError)
    }

    @Test
    fun `initial fetch success with no orders leaves the state empty`() = runTest {
        givenOrders(Resource.Success(emptyList()))

        val state = createViewModel().uiState.value

        assertTrue(state.orders.isEmpty())
        assertFalse(state.isLoading)
        assertTrue(state.isEmpty)
    }

    @Test
    fun `initial fetch failure sets general error and stops loading`() = runTest {
        givenOrders(Resource.Error(error))

        val state = createViewModel().uiState.value

        assertEquals(UiText.PlainText("MK-404 - Not found"), state.generalError)
        assertFalse(state.isLoading)
        assertTrue(state.orders.isEmpty())
    }

    @Test
    fun `dismissing a failed initial load does not claim there are no orders`() = runTest {
        givenOrders(Resource.Error(error))
        val viewModel = createViewModel()

        viewModel.onAction(OrdersAction.OnDismissError)

        val state = viewModel.uiState.value
        assertFalse(state.isEmpty)
        assertTrue(state.isLoadFailed)
    }

    @Test
    fun `refresh refetches and shows refreshing while the request is in flight`() = runTest {
        givenOrders(Resource.Success(emptyList()))
        val viewModel = createViewModel()
        val gate = CompletableDeferred<Unit>()
        val responses = listOf(orderSimpleResponse(id = 1))
        coEvery { ordersClient.getOrders() } coAnswers {
            gate.await()
            Resource.Success(responses)
        }

        viewModel.onAction(OrdersAction.Refresh)

        assertTrue(viewModel.uiState.value.isRefreshing)
        gate.complete(Unit)
        val state = viewModel.uiState.value
        assertFalse(state.isRefreshing)
        assertEquals(responses.toUiItems(), state.orders)
        coVerify(exactly = 2) { ordersClient.getOrders() }
    }

    @Test
    fun `refresh after a failed load fills the list`() = runTest {
        givenOrders(Resource.Error(error))
        val viewModel = createViewModel()
        val responses = listOf(orderSimpleResponse(id = 1))
        givenOrders(Resource.Success(responses))

        viewModel.onAction(OrdersAction.Refresh)

        val state = viewModel.uiState.value
        assertEquals(responses.toUiItems(), state.orders)
        assertEquals(UiText.Empty, state.generalError)
        assertFalse(state.isLoadFailed)
    }

    @Test
    fun `refresh failure keeps the orders and sets the general error`() = runTest {
        val responses = listOf(orderSimpleResponse(id = 1))
        givenOrders(Resource.Success(responses))
        val viewModel = createViewModel()
        givenOrders(Resource.Error(error))

        viewModel.onAction(OrdersAction.Refresh)

        val state = viewModel.uiState.value
        assertEquals(responses.toUiItems(), state.orders)
        assertEquals(UiText.PlainText("MK-404 - Not found"), state.generalError)
        assertFalse(state.isRefreshing)
    }

    @Test
    fun `dismiss error clears the general error`() = runTest {
        givenOrders(Resource.Error(error))
        val viewModel = createViewModel()

        viewModel.onAction(OrdersAction.OnDismissError)

        assertEquals(UiText.Empty, viewModel.uiState.value.generalError)
    }

    @Test
    fun `dismiss error does not refetch`() = runTest {
        givenOrders(Resource.Error(error))
        val viewModel = createViewModel()

        viewModel.onAction(OrdersAction.OnDismissError)

        coVerify(exactly = 1) { ordersClient.getOrders() }
    }

    @Test
    fun `order click navigates to the order detail`() = runTest {
        givenOrders(Resource.Success(emptyList()))
        val viewModel = createViewModel()

        viewModel.onAction(OrdersAction.OnOrderClicked(42))

        coVerify(exactly = 1) { navigator.navigate(Destination.Screen.OderDetail(42), any()) }
    }

    @Test
    fun `order click does not change the ui state`() = runTest {
        givenOrders(Resource.Success(listOf(orderSimpleResponse(id = 42))))
        val viewModel = createViewModel()
        val before = viewModel.uiState.value

        viewModel.onAction(OrdersAction.OnOrderClicked(42))

        assertEquals(before, viewModel.uiState.value)
    }
}
