package eti.lucasgomes.features.cart.ui

import androidx.lifecycle.ViewModel
import eti.lucasgomes.features.cart.CartClient
import eti.lucasgomes.features.cart.R
import eti.lucasgomes.features.cart.model.CreateOrderRequest
import eti.lucasgomes.makalu.components.ItemConfigurationUiState
import eti.lucasgomes.makalu.components.ItemOptionUiState
import eti.lucasgomes.makalu.components.dsl.UiText
import eti.lucasgomes.makalu.components.ext.withViewModelScope
import eti.lucasgomes.makalu.shared.navigation.Destination
import eti.lucasgomes.makalu.shared.navigation.NavOptions
import eti.lucasgomes.makalu.shared.navigation.Navigator
import eti.lucasgomes.makalu.shared.navigation.PopUpToOptions
import eti.lucasgomes.makalu.shared.network.onError
import eti.lucasgomes.makalu.shared.network.onSuccess
import eti.lucasgomes.makalu.shared.tracking.OrderTrackingLauncher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

internal class CartViewModel(
    private val storeId: Long,
    private val cartClient: CartClient,
    private val navigator: Navigator,
    private val orderTracking: OrderTrackingLauncher
) : ViewModel() {
    private val _uiState = MutableStateFlow<CartUiState>(CartUiState.Loading)
    val uiState = _uiState.asStateFlow()

    private var cartId: Long? = null

    init {
        onInitialFetch()
    }

    fun onAction(action: CartAction) {
        when (action) {
            is CartAction.RemoveItemClicked -> onRemoveItemClicked(action.cartItemId)
            CartAction.DeleteAllItemsClicked -> onDeleteAllItemsClicked()
            CartAction.MakeOrderClicked -> onMakeOrderClicked()
            CartAction.DismissError -> onDismissError()
        }
    }

    private fun onInitialFetch() = withViewModelScope {
        _uiState.update { CartUiState.Loading }
        cartClient.getByStore(storeId).onError { error ->
            _uiState.update {
                CartUiState.Error(generalError = UiText.PlainText(error.formatedMessage))
            }
        }.onSuccess { response ->
            if (response.items.isEmpty()) {
                _uiState.update { CartUiState.Empty }
                return@onSuccess
            }
            cartId = response.id
            _uiState.update {
                CartUiState.Data(
                    items = response.items.map { itemResponse ->
                        CartItemUiState(
                            id = itemResponse.id,
                            imageId = itemResponse.imageId,
                            name = itemResponse.name,
                            price = itemResponse.price,
                            notes = itemResponse.notes,
                            configurations = itemResponse.configurations.map { configuration ->
                                ItemConfigurationUiState(
                                    configuration.configurationId,
                                    configuration.name,
                                    configuration.options.map { optionResponse ->
                                        ItemOptionUiState(
                                            optionResponse.id,
                                            optionResponse.name,
                                            optionResponse.additionalPrice,
                                            optionResponse.quantity
                                        )
                                    }
                                )
                            }
                        )
                    },
                    address = response.deliveryAddressLine?.let { text -> UiText.PlainText(text) }
                        ?: UiText.StringResource(R.string.cart_address_not_found),
                    deliveryFee = response.total.deliveryFee,
                    totalPrice = response.total.total
                )
            }
        }
    }

    private fun onRemoveItemClicked(cartItemId: Long) = withViewModelScope {
        val state = uiState.value
        if (state !is CartUiState.Data || !state.canRemove(cartItemId)) return@withViewModelScope
        setItemRemoving(cartItemId, true)
        cartClient.deleteByItem(storeId, cartItemId).onError { error ->
            setItemRemoving(cartItemId, false)
            setGeneralError(UiText.PlainText(error.formatedMessage))
        }.onSuccess { response ->
            _uiState.update { state ->
                if (state is CartUiState.Data) {
                    if (response.items.isEmpty()) {
                        return@update CartUiState.Empty
                    }
                    val index = state.items.indexOfFirst { it.id == cartItemId }.takeIf { it != -1 }
                        ?: return@update state
                    state.copy(
                        items = state.items.toMutableList().apply { removeAt(index) },
                        deliveryFee = response.total.deliveryFee,
                        totalPrice = response.total.total
                    )
                } else {
                    state
                }
            }
        }
    }

    private fun setItemRemoving(cartItemId: Long, isRemoving: Boolean) {
        _uiState.update { state ->
            if (state is CartUiState.Data) {
                state.copy(
                    items = state.items.map { item ->
                        if (item.id == cartItemId) {
                            item.copy(isRemoving = isRemoving)
                        } else {
                            item
                        }
                    },
                    generalError = UiText.Empty
                )
            } else {
                state
            }
        }
    }

    private fun onDeleteAllItemsClicked() = withViewModelScope {
        val cart = uiState.value
        if (cart !is CartUiState.Data || cart.isBusy) return@withViewModelScope
        _uiState.update { CartUiState.Loading }
        cartClient.deleteAllItemsByStore(storeId).onError { error ->
            _uiState.update {
                cart.copy(generalError = UiText.PlainText(error.formatedMessage))
            }
        }.onSuccess {
            _uiState.update { CartUiState.Empty }
        }
    }

    private fun onMakeOrderClicked() = withViewModelScope {
        val state = uiState.value
        if (state !is CartUiState.Data || state.isBusy) return@withViewModelScope
        val request = cartId?.let {
            CreateOrderRequest(storeId = storeId, cartId = it)
        } ?: return@withViewModelScope

        _uiState.update { state.copy(isMakingOrder = true, generalError = UiText.Empty) }

        cartClient.submitOrder(request).onError { error ->
            _uiState.update { current ->
                if (current is CartUiState.Data) {
                    current.copy(
                        isMakingOrder = false,
                        generalError = UiText.PlainText(error.formatedMessage)
                    )
                } else {
                    current
                }
            }
        }.onSuccess { response ->
            orderTracking.onOrderPlaced(response.id)
            navigator.navigate(
                Destination.Screen.OderDetail(response.id),
                navOptions = NavOptions(popUpTo = PopUpToOptions(Destination.Graph.Root))
            )
        }
    }

    private fun onDismissError() = withViewModelScope {
        setGeneralError(UiText.Empty)
    }

    private fun setGeneralError(error: UiText) {
        _uiState.update { state ->
            if (state is CartUiState.Data) state.copy(generalError = error) else state
        }
    }
}
